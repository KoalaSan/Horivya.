package com.horivya.app.report

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant

enum class FeedbackType { BUG, IMPROVEMENT, IDEA }

/**
 * Builds the exact text the user previews before sharing a bug/improvement report.
 * Only what the user typed plus non-sensitive technical data (app version, Android
 * version, device model) is included; never tasks, notes, API keys or tokens.
 * A crash log is appended only when the caller passes one, which the UI does only
 * after the user explicitly ticks the include-crash box.
 */
object FeedbackReport {

    fun title(type: FeedbackType, description: String): String {
        val tag = when (type) {
            FeedbackType.BUG -> "[Fallo]"
            FeedbackType.IMPROVEMENT -> "[Mejora]"
            FeedbackType.IDEA -> "[Idea]"
        }
        val firstLine = description.trim().lineSequence().firstOrNull().orEmpty().take(80)
        return if (firstLine.isBlank()) "$tag Horivya" else "$tag $firstLine"
    }

    fun build(
        type: FeedbackType,
        description: String,
        steps: String,
        versionName: String,
        versionCode: Int,
        androidRelease: String,
        sdkInt: Int,
        deviceModel: String,
        includeTechnical: Boolean = true,
        crashLog: String? = null,
    ): String = buildString {
        appendLine(title(type, description))
        appendLine()
        appendLine(description.trim())
        if (steps.isNotBlank()) {
            appendLine()
            appendLine("Pasos para reproducirlo:")
            appendLine(steps.trim())
        }
        if (includeTechnical) {
            appendLine()
            appendLine("Datos técnicos:")
            appendLine("- Horivya $versionName ($versionCode)")
            appendLine("- Android $androidRelease (SDK $sdkInt)")
            appendLine("- Modelo: $deviceModel")
        }
        if (!crashLog.isNullOrBlank()) {
            appendLine()
            appendLine("Último cierre inesperado:")
            appendLine(crashLog.trim().take(MAX_CRASH_CHARS))
        }
    }.trim()

    /** Prefilled GitHub issue URL; opening it needs no token from the user. */
    fun githubIssueUrl(repo: String, title: String, body: String): String {
        fun enc(value: String) = java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
        return "https://github.com/$repo/issues/new?title=${enc(title)}&body=${enc(body.take(MAX_URL_BODY_CHARS))}"
    }

    const val MAX_CRASH_CHARS = 6000
    const val MAX_URL_BODY_CHARS = 6000
}

/**
 * Keeps the last uncaught-exception stack trace in a private file so the user can
 * choose to send it after reopening. Only the exception and its frames are stored:
 * no task data, no keys, nothing leaves the device unless the user shares it.
 */
object CrashLog {
    private const val FILE = "last_crash.txt"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val writer = StringWriter()
                error.printStackTrace(PrintWriter(writer))
                File(appContext.filesDir, FILE).writeText(
                    "${Instant.now()} · ${thread.name}\n${writer.toString().take(FeedbackReport.MAX_CRASH_CHARS)}",
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? =
        File(context.filesDir, FILE).takeIf { it.isFile }?.runCatching { readText() }?.getOrNull()
            ?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE).delete() }
    }
}
