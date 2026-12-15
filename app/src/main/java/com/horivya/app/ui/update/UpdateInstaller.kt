package com.horivya.app.ui.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object UpdateInstaller {
    suspend fun download(context: Context, url: String, versionCode: Int): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            require(url.startsWith("https://"))
            val file = File(context.cacheDir, "horivya-update-$versionCode.apk")
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000; readTimeout = 60_000; instanceFollowRedirects = true
            }
            try {
                require(connection.responseCode in 200..299)
                connection.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            } finally { connection.disconnect() }
            require(file.length() > 0L)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
