package com.horivya.app.backup

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val Context.googleDriveDataStore: DataStore<Preferences> by preferencesDataStore(name = "google_drive_backup")

/**
 * Direct Google Drive backups, WhatsApp style: the user connects their Google
 * account once (AuthorizationClient, scope `drive.appdata`) and Horivya uploads
 * the regular backup file to the app's hidden `appDataFolder` through Drive
 * REST v3. No Horivya server, no Drive SDK, and **no token is ever stored**:
 * a short-lived access token is requested on demand for each operation and
 * dropped afterwards. Only connection state (connected, account email shown to
 * the user, last backup, last error) is persisted.
 *
 * The SAF folder backup ([DriveBackup]) coexists with this: visible files the
 * Drive app uploads, versus this hidden folder only Horivya can see.
 */
class GoogleDriveBackup(private val context: Context) {

    data class State(
        val connected: Boolean = false,
        val accountEmail: String = "",
        val lastBackupAt: Long = 0,
        val lastBackupSize: Long = 0,
        val lastFileId: String = "",
        val lastError: String = "",
        val lastErrorAt: Long = 0,
        /** Consent is missing/expired: background backups pause until the user reconnects in the UI. */
        val needsReconnect: Boolean = false,
        val playServicesAvailable: Boolean = true,
    )

    data class RemoteFile(val id: String, val name: String, val modifiedAt: Long, val sizeBytes: Long)

    enum class ErrorKind { NO_PLAY_SERVICES, DENIED, CANCELLED, NETWORK, QUOTA, AUTH, GENERIC }

    class DriveException(val kind: ErrorKind, detail: String) : IOException(detail)

    /** Authorization needs the account picker / consent screen: the UI launches [pendingIntent]. */
    class NeedsResolution(val pendingIntent: PendingIntent) : Exception("resolution")

    private object Keys {
        val connected = booleanPreferencesKey("connected")
        val email = stringPreferencesKey("account_email")
        val lastAt = longPreferencesKey("last_backup_at")
        val lastSize = longPreferencesKey("last_backup_size")
        val lastFileId = stringPreferencesKey("last_file_id")
        val lastError = stringPreferencesKey("last_error")
        val lastErrorAt = longPreferencesKey("last_error_at")
        val needsReconnect = booleanPreferencesKey("needs_reconnect")
    }

    private val client get() = Identity.getAuthorizationClient(context)

    fun playServicesAvailable(): Boolean =
        GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    suspend fun state(): State {
        val stored = context.googleDriveDataStore.data.map { p ->
            State(
                connected = p[Keys.connected] ?: false,
                accountEmail = p[Keys.email].orEmpty(),
                lastBackupAt = p[Keys.lastAt] ?: 0L,
                lastBackupSize = p[Keys.lastSize] ?: 0L,
                lastFileId = p[Keys.lastFileId].orEmpty(),
                lastError = p[Keys.lastError].orEmpty(),
                lastErrorAt = p[Keys.lastErrorAt] ?: 0L,
                needsReconnect = p[Keys.needsReconnect] ?: false,
            )
        }.first()
        return stored.copy(playServicesAvailable = playServicesAvailable())
    }

    private fun scopes(): List<Scope> = listOf(Scope(SCOPE_APPDATA), Scope(SCOPE_EMAIL))

    /**
     * Starts connecting. Returns normally when consent already exists (and marks
     * the account connected); throws [NeedsResolution] when Google must show the
     * account picker/consent, or [DriveException] with a user-facing kind.
     */
    suspend fun beginConnect() {
        val token = authorize(interactive = true)
        finishConnect(token)
    }

    /** Completes connecting after the consent screen returns its result intent. */
    suspend fun finishConnectFromIntent(data: Intent?) {
        val result = try {
            client.getAuthorizationResultFromIntent(data)
        } catch (e: ApiException) {
            throw mapApiException(e)
        }
        val token = result.accessToken ?: throw DriveException(ErrorKind.AUTH, "no token")
        finishConnect(token)
    }

    private suspend fun finishConnect(token: String) {
        val email = runCatching { fetchEmail(token) }.getOrDefault("")
        context.googleDriveDataStore.edit {
            it[Keys.connected] = true
            if (email.isNotEmpty()) it[Keys.email] = email
            it[Keys.needsReconnect] = false
            it.remove(Keys.lastError)
            it.remove(Keys.lastErrorAt)
        }
    }

    /** Revokes Horivya's access and forgets the connection. Backups in Drive stay until deleted. */
    suspend fun disconnect() {
        val current = state()
        if (current.playServicesAvailable) {
            val builder = RevokeAccessRequest.builder().setScopes(scopes())
            if (current.accountEmail.isNotEmpty()) {
                builder.setAccount(Account(current.accountEmail, "com.google"))
            }
            runCatching { client.revokeAccess(builder.build()).awaitTask() }
        }
        context.googleDriveDataStore.edit { it.clear() }
    }

    /**
     * Uploads [bytes] as a new dated backup and prunes older Horivya backups
     * beyond [retention]. Never throws for the automatic path: callers decide.
     * Throws [DriveException] (or [NeedsResolution] when [interactive]).
     */
    suspend fun upload(bytes: ByteArray, prefix: String, retention: Int, interactive: Boolean): RemoteFile {
        return try {
            val now = System.currentTimeMillis()
            val name = "horivya-$prefix-$now.json"
            val uploaded = withToken(interactive) { token -> uploadMultipart(token, name, bytes, now) }
            runCatching {
                withToken(interactive = false) { token -> prune(token, retention.coerceIn(1, 30)) }
            }
            context.googleDriveDataStore.edit {
                it[Keys.connected] = true
                it[Keys.lastAt] = now
                it[Keys.lastSize] = bytes.size.toLong()
                it[Keys.lastFileId] = uploaded.id
                it[Keys.needsReconnect] = false
                it.remove(Keys.lastError)
                it.remove(Keys.lastErrorAt)
            }
            uploaded
        } catch (e: NeedsResolution) {
            markNeedsReconnect()
            throw e
        } catch (e: DriveException) {
            recordError(e)
            throw e
        }
    }

    suspend fun list(interactive: Boolean): List<RemoteFile> = try {
        withToken(interactive) { token -> listFiles(token) }
    } catch (e: NeedsResolution) {
        markNeedsReconnect(); throw e
    } catch (e: DriveException) {
        recordError(e); throw e
    }

    suspend fun download(fileId: String, interactive: Boolean): ByteArray = try {
        withToken(interactive) { token -> downloadFile(token, fileId) }
    } catch (e: NeedsResolution) {
        markNeedsReconnect(); throw e
    } catch (e: DriveException) {
        recordError(e); throw e
    }

    suspend fun delete(fileId: String, interactive: Boolean) {
        try {
            withToken(interactive) { token -> deleteFile(token, fileId) }
        } catch (e: NeedsResolution) {
            markNeedsReconnect(); throw e
        } catch (e: DriveException) {
            recordError(e); throw e
        }
    }

    /** Deletes every Horivya backup in appDataFolder. Returns how many were deleted. */
    suspend fun deleteAll(interactive: Boolean): Int {
        val files = list(interactive)
        files.forEach { delete(it.id, interactive = false) }
        context.googleDriveDataStore.edit {
            it.remove(Keys.lastAt)
            it.remove(Keys.lastSize)
            it.remove(Keys.lastFileId)
        }
        return files.size
    }

    // ---- Authorization -----------------------------------------------------

    /**
     * Fresh short-lived token for one operation. Interactive calls surface
     * [NeedsResolution] so the UI can show Google's picker; background calls
     * never launch UI and fail as AUTH + needsReconnect instead.
     */
    private suspend fun authorize(interactive: Boolean): String {
        if (!playServicesAvailable()) {
            throw DriveException(ErrorKind.NO_PLAY_SERVICES, "play services unavailable")
        }
        val request = AuthorizationRequest.builder().setRequestedScopes(scopes()).build()
        val result: AuthorizationResult = try {
            client.authorize(request).awaitTask()
        } catch (e: ApiException) {
            throw mapApiException(e)
        }
        if (result.hasResolution()) {
            val pending = result.pendingIntent
            if (interactive && pending != null) throw NeedsResolution(pending)
            markNeedsReconnect()
            throw DriveException(ErrorKind.AUTH, "consent needed")
        }
        return result.accessToken ?: throw DriveException(ErrorKind.AUTH, "no token")
    }

    /** Runs [block] with a token; on 401 clears the cached token and retries once with a fresh one. */
    private suspend fun <T> withToken(interactive: Boolean, block: suspend (String) -> T): T {
        val token = authorize(interactive)
        return try {
            block(token)
        } catch (e: DriveException) {
            if (e.kind != ErrorKind.AUTH) throw e
            runCatching {
                client.clearToken(ClearTokenRequest.builder().setToken(token).build()).awaitTask()
            }
            block(authorize(interactive))
        }
    }

    private fun mapApiException(e: ApiException): DriveException = when (e.statusCode) {
        CommonStatusCodes.CANCELED -> DriveException(ErrorKind.CANCELLED, "cancelled")
        CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT ->
            DriveException(ErrorKind.NETWORK, e.message ?: "network")
        CommonStatusCodes.SIGN_IN_REQUIRED, CommonStatusCodes.INVALID_ACCOUNT ->
            DriveException(ErrorKind.AUTH, e.message ?: "sign in required")
        // 10 = DEVELOPER_ERROR (package/SHA-1 not registered), 12501 cancelled in some flows.
        else -> DriveException(ErrorKind.DENIED, "code ${e.statusCode}: ${e.message.orEmpty()}")
    }

    private suspend fun markNeedsReconnect() {
        runCatching {
            context.googleDriveDataStore.edit { it[Keys.needsReconnect] = true }
        }
    }

    private suspend fun recordError(e: DriveException) {
        if (e.kind == ErrorKind.AUTH) markNeedsReconnect()
        runCatching {
            context.googleDriveDataStore.edit {
                it[Keys.lastError] = (e.message ?: e.kind.name).take(300)
                it[Keys.lastErrorAt] = System.currentTimeMillis()
            }
        }
    }

    // ---- Drive REST v3 ------------------------------------------------------

    private suspend fun fetchEmail(token: String): String = withContext(Dispatchers.IO) {
        val body = request(token, "GET", "https://www.googleapis.com/oauth2/v3/userinfo", null, null)
        JSONObject(body.toString(Charsets.UTF_8)).optString("email")
    }

    private suspend fun uploadMultipart(token: String, name: String, bytes: ByteArray, now: Long): RemoteFile =
        withContext(Dispatchers.IO) {
            val boundary = "horivya-${now}-${bytes.size}"
            val metadata = JSONObject()
                .put("name", name)
                .put("parents", org.json.JSONArray().put("appDataFolder"))
                .put("mimeType", "application/json")
                .put(
                    "appProperties",
                    JSONObject()
                        .put("app", "horivya")
                        .put("createdAt", now.toString()),
                )
            val head = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
                metadata.toString() +
                "\r\n--$boundary\r\nContent-Type: application/json\r\n\r\n"
            val tail = "\r\n--$boundary--\r\n"
            val payload = head.toByteArray(Charsets.UTF_8) + bytes + tail.toByteArray(Charsets.UTF_8)
            val body = request(
                token, "POST",
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime,size",
                payload, "multipart/related; boundary=$boundary",
            )
            parseFile(JSONObject(body.toString(Charsets.UTF_8)), now, bytes.size.toLong())
        }

    private suspend fun listFiles(token: String): List<RemoteFile> = withContext(Dispatchers.IO) {
        val query = "spaces=appDataFolder" +
            "&fields=" + URLEncoder.encode("files(id,name,modifiedTime,size,appProperties)", "UTF-8") +
            "&orderBy=" + URLEncoder.encode("modifiedTime desc", "UTF-8") +
            "&pageSize=100"
        val body = request(token, "GET", "https://www.googleapis.com/drive/v3/files?$query", null, null)
        val files = JSONObject(body.toString(Charsets.UTF_8)).optJSONArray("files")
        val out = mutableListOf<RemoteFile>()
        if (files != null) {
            for (i in 0 until files.length()) {
                val item = files.optJSONObject(i) ?: continue
                val name = item.optString("name")
                if (!isBackupName(name)) continue
                out += parseFile(item, 0, 0)
            }
        }
        out.sortedByDescending { it.modifiedAt }
    }

    private suspend fun downloadFile(token: String, fileId: String): ByteArray = withContext(Dispatchers.IO) {
        val bytes = request(
            token, "GET",
            "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(fileId, "UTF-8")}?alt=media",
            null, null,
        )
        if (bytes.size > BackupService.MAX_BYTES) {
            throw DriveException(ErrorKind.GENERIC, "backup too large")
        }
        bytes
    }

    private suspend fun deleteFile(token: String, fileId: String) {
        withContext(Dispatchers.IO) {
            request(
                token, "DELETE",
                "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(fileId, "UTF-8")}",
                null, null,
            )
        }
    }

    private suspend fun prune(token: String, retention: Int) {
        listFiles(token).drop(retention).forEach { runCatching { deleteFile(token, it.id) } }
    }

    private fun parseFile(item: JSONObject, fallbackAt: Long, fallbackSize: Long): RemoteFile {
        val modified = item.optString("modifiedTime")
            .takeIf { it.isNotEmpty() }
            ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            ?: fallbackAt
        return RemoteFile(
            id = item.optString("id"),
            name = item.optString("name"),
            modifiedAt = modified,
            sizeBytes = item.optString("size").toLongOrNull() ?: fallbackSize,
        )
    }

    private fun isBackupName(name: String): Boolean =
        name.startsWith("horivya-") && name.endsWith(".json")

    /** One HTTPS call. Error bodies are mapped to user-facing kinds; the token is never logged or stored. */
    private fun request(
        token: String,
        method: String,
        url: String,
        payload: ByteArray?,
        contentType: String?,
    ): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            if (payload != null) {
                doOutput = true
                if (contentType != null) setRequestProperty("Content-Type", contentType)
                setFixedLengthStreamingMode(payload.size)
            }
        }
        try {
            if (payload != null) connection.outputStream.use { it.write(payload) }
            val code = connection.responseCode
            if (code in 200..299) {
                return connection.inputStream?.use { it.readBytes() } ?: ByteArray(0)
            }
            val errorBody = runCatching {
                connection.errorStream?.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull().orEmpty()
            throw when {
                code == 401 || code == 403 && errorBody.contains("insufficient", ignoreCase = true) ->
                    DriveException(ErrorKind.AUTH, "http $code")
                code == 403 && (errorBody.contains("quota", ignoreCase = true) ||
                    errorBody.contains("storage", ignoreCase = true)) ->
                    DriveException(ErrorKind.QUOTA, "http $code")
                code == 403 -> DriveException(ErrorKind.DENIED, "http $code")
                else -> DriveException(ErrorKind.GENERIC, "http $code")
            }
        } catch (e: DriveException) {
            throw e
        } catch (e: IOException) {
            throw DriveException(ErrorKind.NETWORK, e.message ?: "network")
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val SCOPE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
        const val SCOPE_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { value -> if (cont.isActive) cont.resume(value) }
    addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }
    addOnCanceledListener {
        if (cont.isActive) {
            cont.resumeWithException(
                GoogleDriveBackup.DriveException(
                    GoogleDriveBackup.ErrorKind.CANCELLED, "cancelled",
                ),
            )
        }
    }
}
