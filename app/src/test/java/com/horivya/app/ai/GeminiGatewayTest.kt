package com.horivya.app.ai

import org.junit.Assert.*
import org.junit.Test

class GeminiGatewayTest {
    @Test fun excludesSpecializedModels() {
        for (suffix in listOf("preview-tts", "image", "native-audio", "live", "lite-image")) {
            assertFalse(GeminiGateway.isChatCapableModel("models/gemini-3.5-flash-$suffix"))
        }
        val options = listOf("models/gemini-3.1-flash-lite", GeminiGateway.LITE).map { GeminiModel(it, it) }
        assertEquals(GeminiGateway.LITE, GeminiGateway.preferredModel(options)?.name)
    }

    @Test fun distinguishesAccessAndQuota() {
        assertEquals("TIER", GeminiGateway.errorCode(403, "The Gemini API free tier is not available"))
        assertEquals("DENIED", GeminiGateway.errorCode(403, "restricted"))
        assertEquals("QUOTA", GeminiGateway.errorCode(429, ""))
        assertEquals("INVALID_KEY", GeminiGateway.errorCode(400, "API_KEY_INVALID"))
    }
}
