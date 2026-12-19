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

    @Test fun rmsLevelIsClamped() {
        assertEquals(0f, SpeechRecognitionSupport.rmsToLevel(-10f), 0.001f)
        assertEquals(0.5f, SpeechRecognitionSupport.rmsToLevel(4f), 0.001f)
        assertEquals(1f, SpeechRecognitionSupport.rmsToLevel(30f), 0.001f)
    }

    @Test fun languageTagFollowsAppLanguage() {
        assertEquals("es-ES", SpeechRecognitionSupport.languageTagFor("es"))
        assertEquals("en-US", SpeechRecognitionSupport.languageTagFor("en"))
        assertEquals("es-ES", SpeechRecognitionSupport.languageTagFor(""))
    }

    @Test fun formattingOnlyClaimedFromApi33() {
        assertFalse(SpeechRecognitionSupport.supportsFormatting(32))
        assertTrue(SpeechRecognitionSupport.supportsFormatting(33))
    }

    @Test fun retryNeverLosesDictatedText() {
        assertEquals("hola mundo", SpeechRecognitionSupport.mergeTranscript("hola", "hola mundo"))
        assertEquals("hola mundo otra vez", SpeechRecognitionSupport.mergeTranscript("hola mundo", "otra vez"))
        assertEquals("hola", SpeechRecognitionSupport.mergeTranscript("hola", ""))
        assertEquals("hola", SpeechRecognitionSupport.mergeTranscript("", "hola"))
    }

    @Test fun permissionAndLanguageNeedUserActionButTransientErrorsCanRetry() {
        assertFalse(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        assertFalse(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED))
        assertTrue(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_NO_MATCH))
        assertTrue(SpeechRecognitionSupport.canRetry(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
    }
}
