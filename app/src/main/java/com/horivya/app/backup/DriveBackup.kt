package com.horivya.app.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.driveBackupDataStore: DataStore<Preferences> by preferencesDataStore(name = "drive_backup")

/**
 * Backups in a folder the user picks once with the system folder picker
 * (Storage Access Framework). If they pick a Google Drive folder, the Drive
 * app uploads the files itself: Horivya never signs in to Google, has no
 * OAuth and talks to no server. The persisted URI permission lets automatic
 * backups keep writing there across restarts until the user removes the
 * folder or Android/the provider revokes access.
 */
class DriveBackup(private val context: Context) {

    data class State(
        val treeUri: String = "",
        val folderName: String = "",
        val lastBackupAt: Long = 0,
        val lastBackupSize: Long = 0,
        val lastError: String = "",
        val lastErrorAt: Long = 0,
        /** True when a folder is chosen but Android no longer holds a persisted read/write grant for it. */
        val permissionLost: Boolean = false,
    ) {
        val configured: Boolean get() = treeUri.isNotEmpty()
    }

    /** One backup file found in the chosen folder, newest first when listed. */
    data class DriveFile(val name: String, val uri: String, val modifiedAt: Long, val sizeBytes: Long)

    sealed interface WriteResult {
        data object NotConfigured : WriteResult
        data class Written(val name: String) : WriteResult
        data class Failed(val detail: String) : WriteResult
    }

    private object Keys {
        val treeUri = stringPreferencesKey("tree_uri")
        val folderName = stringPreferencesKey("folder_name")
        val lastAt = longPreferencesKey("last_backup_at")
        val lastSize = longPreferencesKey("last_backup_size")
        val lastError = stringPreferencesKey("last_error")
        val lastErrorAt = longPreferencesKey("last_error_at")
    }

    suspend fun state(): State {
        val stored = context.driveBackupDataStore.data.map { p ->
            State(
                treeUri = p[Keys.treeUri].orEmpty(),
                folderName = p[Keys.folderName].orEmpty(),
                lastBackupAt = p[Keys.lastAt] ?: 0L,
                lastBackupSize = p[Keys.lastSize] ?: 0L,
                lastError = p[Keys.lastError].orEmpty(),
                lastErrorAt = p[Keys.lastErrorAt] ?: 0L,
            )
        }.first()
        if (!stored.configured) return stored
        return stored.copy(permissionLost = !hasPersistedPermission(Uri.parse(stored.treeUri)))
    }

    private fun hasPersistedPermission(treeUri: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission && it.isWritePermission
        }

    /**
     * Takes the persisted grant for the folder the user just picked and remembers it.
     * Throws [SecurityException] if Android refuses the grant.
     */
    suspend fun setFolder(treeUri: Uri) = withContext(Dispatchers.IO) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(treeUri, flags)
        val name = folderDisplayName(treeUri)
        context.driveBackupDataStore.edit {
            it[Keys.treeUri] = treeUri.toString()
            it[Keys.folderName] = name
            it.remove(Keys.lastError)
            it.remove(Keys.lastErrorAt)
        }
    }

    /** Forgets the folder and releases the grant. Files already written there stay untouched. */
    suspend fun clearFolder() = withContext(Dispatchers.IO) {
        val current = state()
        if (current.configured) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.releasePersistableUriPermission(Uri.parse(current.treeUri), flags)
            }
        }
        context.driveBackupDataStore.edit { it.clear() }
    }

    private fun folderDisplayName(treeUri: Uri): String {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(
            treeUri, DocumentsContract.getTreeDocumentId(treeUri),
        )
        return runCatching {
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null,
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: treeUri.lastPathSegment.orEmpty()
    }

    /**
     * Writes [bytes] as `horivya-<prefix>-<now>.json` in the chosen folder and prunes
     * older copies of the same kind beyond [retention]. Never throws: the outcome is
     * returned and also recorded so the backup screen can show it.
     */
    suspend fun writeIfConfigured(bytes: ByteArray, prefix: String, retention: Int): WriteResult =
        withContext(Dispatchers.IO) {
            val current = state()
            if (!current.configured) return@withContext WriteResult.NotConfigured
            val treeUri = Uri.parse(current.treeUri)
            try {
                if (!hasPersistedPermission(treeUri)) {
                    throw SecurityException("Folder permission is no longer granted.")
                }
                val parent = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri, DocumentsContract.getTreeDocumentId(treeUri),
                )
                val now = System.currentTimeMillis()
                val name = "horivya-$prefix-$now.json"
                val docUri = DocumentsContract.createDocument(
                    context.contentResolver, parent, "application/json", name,
                ) ?: throw IOException("The folder provider did not create the file.")
                openOutput(docUri).use { it.write(bytes) }
                prune(treeUri, prefix, retention.coerceIn(1, 30))
                context.driveBackupDataStore.edit {
                    it[Keys.lastAt] = now
                    it[Keys.lastSize] = bytes.size.toLong()
                    it.remove(Keys.lastError)
                    it.remove(Keys.lastErrorAt)
                }
                WriteResult.Written(name)
            } catch (e: Exception) {
                val detail = e.message ?: e.javaClass.simpleName
                runCatching {
                    context.driveBackupDataStore.edit {
                        it[Keys.lastError] = detail.take(300)
                        it[Keys.lastErrorAt] = System.currentTimeMillis()
                    }
                }
                WriteResult.Failed(detail)
            }
        }

    /** Backup files in the chosen folder, newest first. Empty when not configured or unreadable. */
    suspend fun listBackups(): List<DriveFile> = withContext(Dispatchers.IO) {
        val current = state()
        if (!current.configured || current.permissionLost) return@withContext emptyList()
        val treeUri = Uri.parse(current.treeUri)
        runCatching { children(treeUri) }.getOrDefault(emptyList())
            .filter { isBackupName(it.name) }
            .map {
                DriveFile(
                    name = it.name,
                    uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, it.documentId).toString(),
                    modifiedAt = timestampOf(it.name) ?: it.modifiedAt,
                    sizeBytes = it.sizeBytes,
                )
            }
            .sortedByDescending { it.modifiedAt }
    }

    private data class Child(val name: String, val documentId: String, val modifiedAt: Long, val sizeBytes: Long)

    private fun children(treeUri: Uri): List<Child> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri, DocumentsContract.getTreeDocumentId(treeUri),
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val out = mutableListOf<Child>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                out += Child(
                    name = name,
                    documentId = id,
                    modifiedAt = if (c.isNull(2)) 0L else c.getLong(2),
                    sizeBytes = if (c.isNull(3)) 0L else c.getLong(3),
                )
            }
        }
        return out
    }

    private fun prune(treeUri: Uri, prefix: String, retention: Int) {
        val sameKind = children(treeUri).filter { it.name.startsWith("horivya-$prefix-") && it.name.endsWith(".json") }
        val excess = excessNames(sameKind.map { it.name }, retention).toSet()
        sameKind.filter { it.name in excess }.forEach { child ->
            runCatching {
                DocumentsContract.deleteDocument(
                    context.contentResolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, child.documentId),
                )
            }
        }
    }

    private fun openOutput(uri: Uri): java.io.OutputStream {
        val resolver = context.contentResolver
        val stream = try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: IllegalArgumentException) {
            resolver.openOutputStream(uri, "w")
        } catch (_: java.io.FileNotFoundException) {
            resolver.openOutputStream(uri, "w")
        }
        return stream ?: throw IOException("The file could not be opened for writing.")
    }

    companion object {
        fun isBackupName(name: String): Boolean =
            name.startsWith("horivya-") && name.endsWith(".json")

        /** Epoch millis embedded in `horivya-<kind>-<millis>.json`, or null for other names. */
        fun timestampOf(name: String): Long? =
            name.removePrefix("horivya-").substringAfter('-', "").substringBefore('.').toLongOrNull()

        /** Names beyond the newest [retention], newest kept. Pure, for tests. */
        fun excessNames(names: List<String>, retention: Int): List<String> =
            names.sortedByDescending { timestampOf(it) ?: 0L }.drop(retention.coerceAtLeast(1))
    }
}
