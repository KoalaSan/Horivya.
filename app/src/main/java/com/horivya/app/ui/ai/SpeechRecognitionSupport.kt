package com.horivya.app.ui.ai

import android.speech.SpeechRecognizer

/** Stable, testable interpretation of Android recognition errors. */
internal object SpeechRecognitionSupport {
    enum class Cause { PERMISSION, MICROPHONE, SILENCE, NO_MATCH, NETWORK, BUSY, LANGUAGE, SERVICE, UNKNOWN }

    fun cause(error: Int): Cause = when (error) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> Cause.PERMISSION
        SpeechRecognizer.ERROR_AUDIO -> Cause.MICROPHONE
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> Cause.SILENCE
        SpeechRecognizer.ERROR_NO_MATCH -> Cause.NO_MATCH
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> Cause.NETWORK
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> Cause.BUSY
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> Cause.LANGUAGE
        SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED,
        SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT -> Cause.SERVICE
        else -> Cause.UNKNOWN
    }

    fun canRetry(error: Int): Boolean = cause(error) !in setOf(Cause.PERMISSION, Cause.LANGUAGE)

    /** RMS dB from the recognizer (roughly -2..10) as a 0..1 level for the voice wave. */
    fun rmsToLevel(rmsDb: Float): Float = ((rmsDb + 2f) / 12f).coerceIn(0f, 1f)

    /** Dictation/TTS locale for the app language: Spanish defaults to es-ES, English to en-US. */
    fun languageTagFor(appLanguage: String): String =
        if (appLanguage.startsWith("en", ignoreCase = true)) "en-US" else "es-ES"

    /**
     * Automatic punctuation/formatting is a recognizer extra only from API 33
     * (RecognizerIntent.EXTRA_ENABLE_FORMATTING); older devices simply ignore it,
     * so we only claim it where the platform supports it.
     */
    fun supportsFormatting(sdkInt: Int): Boolean = sdkInt >= 33

    /** Keep already-dictated text when a retry produces a fresh partial: never lose words. */
    fun mergeTranscript(previous: String, next: String): String {
        val cleanNext = next.trim()
        if (cleanNext.isBlank()) return previous.trim()
        val cleanPrevious = previous.trim()
        if (cleanPrevious.isBlank() || cleanNext.startsWith(cleanPrevious)) return cleanNext
        if (cleanPrevious.startsWith(cleanNext)) return cleanPrevious
        return "$cleanPrevious $cleanNext"
    }
}
