package com.horivya.app.ui.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Downloads an update APK into Horivya's private cache and hands it to Android's package installer.
 *
 * Android 8+ only lets an app start an install when the user has allowed that app to install unknown apps.
 * Declaring REQUEST_INSTALL_PACKAGES is not enough on its own: [canInstallPackages] must be checked and, when it is
 * false, the user has to grant the allowance on the system screen returned by [unknownAppSourcesIntent].
 */
internal const val MAX_APK_BYTES = 256L * 1024L * 1024L

/** Actual streamed bytes, optional trustworthy total, and separate validation phase. */
data class DownloadProgress(val bytes: Long, val total: Long?, val verifying: Boolean = false, val bytesPerSecond: Long = 0) {
    val fraction: Float? get() = total?.takeIf { it > 0L }?.let { (bytes.toDouble() / it).coerceIn(0.0, 1.0).toFloat() }
}

object UpdateInstaller {

    /** True when Android will let Horivya open the installer for a downloaded update. */
    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    /** System screen where the user allows Horivya (and only Horivya) to install unknown apps. */
    fun unknownAppSourcesIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * The already-downloaded APK for [versionCode], when a complete, valid copy is still in the cache. Lets the
     * install be retried after granting the install allowance (or after cancelling the installer) with no
     * re-download. A partial file left by an interrupted download is not a valid APK and is ignored.
     */
    fun cachedApk(context: Context, versionCode: Int): File? =
        apkFile(context, versionCode).takeIf {
            it.isFile && it.length() > 0L && isHorivyaApk(context, it, versionCode)
        }

    /** Intent that opens Android's installer for [file]; the caller still has to start it and handle failures. */
    fun installIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Downloads [url] to the cache (reusing a valid cached copy) and returns the APK file. The download lands in a
     * temporary file first and is only moved into place once complete and verified as a Horivya APK, so a failed
     * or interrupted download never leaves a broken file that a later retry would mistake for a ready update.
     */
    suspend fun download(
        context: Context,
        url: String,
        versionCode: Int,
        checksumUrl: String? = null,
        expectedSize: Long? = null,
        onProgress: (DownloadProgress) -> Unit = {},
    ): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                cachedApk(context, versionCode)?.let { return@withContext Result.success(it) }
                require(trustedAsset(url, false)) { "Update must originate in KoalaSan/Horivya." }
                require(checksumUrl != null && checksumUrl == "$url.sha256" && trustedAsset(checksumUrl, true)) { "Missing trusted checksum" }
                require(expectedSize == null || expectedSize in 1..MAX_APK_BYTES)
                val target = apkFile(context, versionCode)
                val partial = File(context.cacheDir, "horivya-update-$versionCode.apk.part")
                val connection = openGitHub(url)
                try {
                    require(connection.responseCode in 200..299) {
                        "Update download failed with HTTP ${connection.responseCode}"
                    }
                    val headerSize = connection.contentLengthLong.takeIf { it > 0L }
                    require(headerSize == null || headerSize <= MAX_APK_BYTES)
                    require(expectedSize == null || headerSize == null || expectedSize == headerSize)
                    val size = expectedSize ?: headerSize
                    var lastProgress = 0L
                    val started = android.os.SystemClock.elapsedRealtime()
                    onProgress(DownloadProgress(0, size))
                    connection.inputStream.use { input ->
                        partial.outputStream().use { output ->
                            var total = 0L
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= MAX_APK_BYTES && (size == null || total <= size)) { "APK exceeds size limit" }
                                output.write(buffer, 0, count)
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (now - lastProgress >= 100 || total == size) {
                                    onProgress(DownloadProgress(total, size, bytesPerSecond = total * 1000 / (now - started).coerceAtLeast(1L)))
                                    lastProgress = now
                                }
                            }
                            require(size == null || total == size) { "APK download is incomplete" }
                            onProgress(DownloadProgress(total, size, verifying = true))
                        }
                    }
                } finally {
                    connection.disconnect()
                }
                require(partial.length() > 0L && isHorivyaApk(context, partial, versionCode)) {
                    "Downloaded file is not a valid Horivya APK"
                }
                run {
                    val expected = downloadChecksum(checksumUrl)
                    val actual = sha256(partial)
                    require(actual.equals(expected, ignoreCase = true)) {
                        "Downloaded update failed its SHA-256 verification"
                    }
                }
                if (target.exists()) target.delete()
                require(partial.renameTo(target)) { "Could not store the downloaded update" }
                Result.success(target)
            } catch (e: CancellationException) {
                File(context.cacheDir, "horivya-update-$versionCode.apk.part").delete()
                throw e
            } catch (e: Exception) {
                File(context.cacheDir, "horivya-update-$versionCode.apk.part").delete()
                Result.failure(e)
            }
        }

    private fun apkFile(context: Context, versionCode: Int): File =
        File(context.cacheDir, "horivya-update-$versionCode.apk")

    /** A readable APK whose package is this app, so the installer can only ever be offered a Horivya update. */
    @Suppress("DEPRECATION")
    private fun isHorivyaApk(context: Context, file: File, versionCode: Int): Boolean {
        return try {
            val pm = context.packageManager
            val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
            val archive = pm.getPackageArchiveInfo(file.absolutePath, flag) ?: return false
            val current = pm.getPackageInfo(context.packageName, flag)
            fun code(info: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            fun signers(info: PackageInfo): Set<List<Byte>> =
                (if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures)
                    ?.map { it.toByteArray().toList() }?.toSet().orEmpty()
            val installed = signers(current)
            archive.packageName == context.packageName && code(archive) == versionCode.toLong() &&
                code(archive) > code(current) && installed.isNotEmpty() && signers(archive) == installed
        } catch (_: Exception) { false }
    }

    private fun trustedAsset(value: String, checksum: Boolean): Boolean {
        val suffix = if (checksum) "\\.apk\\.sha256" else "\\.apk"
        return Regex("https://github\\.com/KoalaSan/Horivya\\./releases/download/v?[0-9]+\\.[0-9]+\\.[0-9]+(?:-alpha)?/[A-Za-z0-9._-]+$suffix").matches(value)
    }

    private fun openGitHub(value: String): HttpURLConnection {
        var next = URL(value)
        repeat(6) {
            require(next.protocol == "https" && next.userInfo == null && (next.port == -1 || next.port == 443))
            require(next.host in setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com", "github-releases.githubusercontent.com"))
            if (next.host == "github.com") require(trustedAsset(next.toString(), next.path.endsWith(".sha256")))
            val connection = (next.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = false
            }
            if (connection.responseCode in setOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                require(location != null)
                next = URL(next, location)
            } else return connection
        }
        error("Too many redirects")
    }

    private fun downloadChecksum(url: String): String {
        val connection = openGitHub(url)
        try {
            require(connection.responseCode in 200..299) { "Checksum download failed" }
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(out.size() + count <= 8192)
                    out.write(buffer, 0, count)
                }
                out.toString("UTF-8")
            }
            return Regex("""(?i)\b[0-9a-f]{64}\b""").find(bytes)?.value
                ?: throw IllegalStateException("Release checksum is missing")
        } finally { connection.disconnect() }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
