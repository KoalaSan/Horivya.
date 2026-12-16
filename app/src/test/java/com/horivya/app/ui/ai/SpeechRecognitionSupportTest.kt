package com.horivya.app.ui.ai

import android.speech.SpeechRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechRecognitionSupportTest {
    @Test fun mapsAndroidErrorsToActionableCauses() {
        assertEquals(SpeechRecognitionSupport.Cause.SILENCE, SpeechRecognitionSupport.cause(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
        assertEquals(SpeechRecognitionSupport.Cause.MICROPHONE, SpeechRecognitionSupport.cause(SpeechRecognizer.ERROR_AUDIO))
        assertEquals(SpeechRecognitionSupport.Cause.NETWORK, SpeechRecognitionSupport.cause(SpeechRecognizer.ERROR_NETWORK_TIMEOUT))
        assertEquals(SpeechRecognitionSupport.Cause.LANGUAGE, SpeechRecognitionSupport.cause(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE))
    }

    @Test fun permissionAndLanguageNeedUserActionButTransientErrorsCanRetry() {
        assertFalse(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertFalse(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED))
        assertTrue(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_NO_MATCH))
        assertTrue(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
    }
}
