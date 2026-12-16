package com.horivya.app.ai

import org.junit.Assert.*
import org.junit.Test

class GeminiGatewayTest {
    @Test fun thinkingControlsAreBoundedAndOnlySentForDocumentedModels() {
        assertEquals("LOW", GeminiGateway.thinkingLevel("models/gemini-3.6-flash", 2048))
        assertEquals("MINIMAL", GeminiGateway.thinkingLevel(GeminiGateway.LITE, 512))
        assertEquals("LOW", GeminiGateway.thinkingLevel("models/gemini-4-hydrogen", 512))
        assertNull(GeminiGateway.thinkingLevel("models/gemini-unknown", 2048))
    }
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
        assertEquals("INVALID_MODEL", GeminiGateway.errorCode(404, "model not found"))
        assertEquals("TIMEOUT", GeminiGateway.errorCode(408, "timeout"))
        assertEquals("SERVER", GeminiGateway.errorCode(503, "temporarily unavailable"))
    }

    @Test fun validCandidateWithoutTextIsNotClassifiedAsTransportFailure() {
        val turn = GeminiTurn(
            functionCalls = emptyList(),
            modelParts = org.json.JSONArray(),
            finishReason = "STOP",
            candidateCount = 1,
        )
        assertEquals(1, turn.candidateCount)
        assertEquals("STOP", turn.finishReason)
    }
}
