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
}
