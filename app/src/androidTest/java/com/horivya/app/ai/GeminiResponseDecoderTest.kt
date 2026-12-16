package com.horivya.app.ai

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class GeminiResponseDecoderTest {
    @Test fun multilineSseAndJsonBodyDecodeTheSameResponse() = runBlocking {
        val json = """{"candidates":[{"content":{"parts":[{"text":"Respuesta real"}]},"finishReason":"STOP"}]}"""
        val sse = "event: message\ndata: {\ndata: \"candidates\": [{\"content\":{\"parts\":[{\"text\":\"Respuesta real\"}]},\"finishReason\":\"STOP\"}]}\n\n"
        val received = mutableListOf<String>()
        val stream = readGeminiResponse(sse.reader().buffered()) { received += it }
        val plain = readGeminiResponse(json.reader().buffered()) {}
        assertEquals("Respuesta real", (stream as GeminiResult.Ok).value.text)
        assertEquals("Respuesta real", (plain as GeminiResult.Ok).value.text)
        assertEquals(listOf("Respuesta real"), received)
    }

    @Test fun sseFlushesLastEventWithoutTrailingNewline() = runBlocking {
        val raw = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"fin\"}]}}]}"
        val result = readGeminiResponse(raw.reader().buffered()) {}
        assertEquals("fin", (result as GeminiResult.Ok).value.text)
    }

    @Test fun toolOnlyResponsePreservesSignatureAndCallId() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"candidates":[{"index":0,"content":{"parts":[{"thoughtSignature":"opaque","functionCall":{"name":"get_day","id":"call-1","args":{"date":"2026-12-17"}}}]},"finishReason":"STOP"}]}"""))
        val turn = (decoder.result() as GeminiResult.Ok).value
        assertEquals("call-1", turn.functionCalls.single().id)
        assertEquals("opaque", turn.modelParts.getJSONObject(0).getString("thoughtSignature"))
        assertEquals("", turn.text)
    }

    @Test fun joinsTextChunksAndReadsFinalUsage() {
        val decoder = GeminiResponseDecoder()
        assertEquals("Hola", decoder.accept(JSONObject("""{"candidates":[{"content":{"parts":[{"text":"Hola"}]}}]}""")))
        assertEquals(" mundo", decoder.accept(JSONObject("""{"candidates":[{"content":{"parts":[{"text":" mundo"}]},"finishReason":"STOP"}],"usageMetadata":{"totalTokenCount":42}}""")))
        val turn = (decoder.result() as GeminiResult.Ok).value
        assertEquals("Hola mundo", turn.text)
        assertEquals(42, turn.tokens)
    }

    @Test fun neverExecutesAlternativeCandidates() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"candidates":[{"index":0,"content":{"parts":[{"text":"Pregunta"}]}},{"index":1,"content":{"parts":[{"functionCall":{"name":"trash_task","args":{"taskId":1}}}]}}]}"""))
        val turn = (decoder.result() as GeminiResult.Ok).value
        assertTrue(turn.functionCalls.isEmpty())
        assertEquals("Pregunta", turn.text)
    }

    @Test fun truncatedCallsAreNotExecutable() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"candidates":[{"content":{"parts":[{"functionCall":{"name":"create_task","args":{"title":"partial"}}}]},"finishReason":"MAX_TOKENS"}]}"""))
        assertEquals(GeminiResult.Error("INCOMPLETE"), decoder.result())
    }

    @Test fun blockedCandidatesAreReportedEvenWithoutText() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"candidates":[{"finishReason":"SAFETY"}]}"""))
        assertEquals(GeminiResult.Error("BLOCKED"), decoder.result())
    }

    @Test fun thoughtsAloneAreNotASuccessfulAnswer() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"candidates":[{"content":{"parts":[{"thought":true,"text":"private reasoning"}]},"finishReason":"STOP"}]}"""))
        assertEquals(GeminiResult.Error("EMPTY_TEXT"), decoder.result())
    }

    @Test fun serverErrorsNeverRetainEchoedSecrets() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"error":{"code":403,"message":"Denied: secret-test-key and private task"}}"""))
        assertEquals(GeminiResult.Error("DENIED", httpStatus = 403), decoder.result())
    }

    @Test fun mixedTextAndFunctionsAreBothPreserved() {
        val decoder = GeminiResponseDecoder()
        decoder.accept(JSONObject("""{"candidates":[{"content":{"parts":[{"text":"Consulto la agenda"},{"functionCall":{"name":"get_day","args":{"date":"2026-12-17"}}}]}}]}"""))
        val turn = (decoder.result() as GeminiResult.Ok).value
        assertEquals("Consulto la agenda", turn.text)
        assertEquals("get_day", turn.functionCalls.single().name)
    }
}
