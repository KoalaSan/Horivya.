package com.horivya.app.ui.update

import android.content.Context
import android.content.Intent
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
    ): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                cachedApk(context, versionCode)?.let { return@withContext Result.success(it) }
                require(url.startsWith("https://")) { "Update download URL must be HTTPS" }
                checksumUrl?.let { require(it.startsWith("https://")) { "Checksum URL must be HTTPS" } }
                val target = apkFile(context, versionCode)
                val partial = File(context.cacheDir, "horivya-update-$versionCode.apk.part")
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                }
                try {
                    require(connection.responseCode in 200..299) {
                        "Update download failed with HTTP ${connection.responseCode}"
                    }
                    connection.inputStream.use { input ->
                        partial.outputStream().use { output -> input.copyTo(output) }
                    }
                } finally {
                    connection.disconnect()
                }
                require(partial.length() > 0L && isHorivyaApk(context, partial, versionCode)) {
                    "Downloaded file is not a valid Horivya APK"
                }
                if (checksumUrl != null) {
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
                throw e
            } catch (e: Exception) {
                File(context.cacheDir, "horivya-update-$versionCode.apk.part").delete()
                Result.failure(e)
            }
        }

    private fun apkFile(context: Context, versionCode: Int): File =
        File(context.cacheDir, "horivya-update-$versionCode.apk")

    /** A readable APK whose package is this app, so the installer can only ever be offered a Horivya update. */
    private fun isHorivyaApk(context: Context, file: File, versionCode: Int): Boolean = try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }
        val archiveInfo = info ?: return false
        if (archiveInfo.packageName != context.packageName) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode == versionCode.toLong()
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode == versionCode
        }
    } catch (e: Exception) {
        false
    }

    private fun downloadChecksum(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
        }
        try {
            require(connection.responseCode in 200..299) {
                "Checksum download failed with HTTP ${connection.responseCode}"
            }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            return Regex("""(?i)\b[0-9a-f]{64}\b""").find(text)?.value
                ?: throw IllegalStateException("Release checksum is missing")
        } finally {
            connection.disconnect()
        }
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
