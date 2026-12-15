package com.horivya.app.ai

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ToolProtocolTest {
    private val request = listOf(GeminiChatMessage("user", "Crea una tarea"))
    private val args = JSONObject().put("title", "Protocolo")
    private val part = JSONObject().put("thoughtSignature", "opaque-sample")
        .put("functionCall", JSONObject().put("id", "sample-1").put("name", "create_task").put("args", args))
    private fun call() = GeminiTurn(listOf(GeminiFunctionCall("create_task", args, "sample-1")), JSONArray().put(part), 21)

    private class Fixture(private val respond: (List<JSONObject>) -> GeminiTurn) : AiProvider {
        override suspend fun chat(model: String, language: String, messages: List<GeminiChatMessage>,
            protocol: List<JSONObject>, tools: JSONArray, outputLimit: Int, onText: suspend (String) -> Unit
        ): GeminiResult<GeminiTurn> = GeminiResult.Ok(respond(protocol))
    }

    @Test fun resultUsesOriginalSignatureAndId() = runBlocking {
        var calls = 0
        val provider = Fixture { wire ->
            if (wire.isEmpty()) call() else {
                assertEquals(part.toString(), wire[0].getJSONArray("parts").getJSONObject(0).toString())
                val result = wire[1].getJSONArray("parts").getJSONObject(0).getJSONObject("functionResponse")
                assertEquals("sample-1", result.getString("id"))
                assertEquals("actual-local-id", result.getJSONObject("response").getString("result"))
                GeminiTurn(emptyList(), JSONArray(), 32)
            }
        }
        val usage = mutableListOf<Int?>()
        val result = AiOrchestrator(provider).run("model", "es", request, request.single().text, AiMode.QUICK,
            { usage.add(it) }, {}, { true }, { calls++; AiActionResult("actual-local-id") })
        assertTrue(result is GeminiResult.Ok)
        assertEquals(1, calls)
        assertEquals(listOf(21, 32), usage)
    }

    @Test fun refusedActionNeverRuns() = runBlocking {
        var calls = 0
        AiOrchestrator(Fixture { call() }).run("model", "en", request, "Create a task", AiMode.SAVER,
            {}, {}, { false }, { calls++; AiActionResult("unexpected") })
        assertEquals(0, calls)
    }

    @Test fun repeatedFunctionStopsAfterOneWrite() = runBlocking {
        var calls = 0
        val result = AiOrchestrator(Fixture { call() }).run("model", "es", request, "Crea una tarea", AiMode.BALANCED,
            {}, {}, { true }, { calls++; AiActionResult("one-write") })
        assertEquals(GeminiResult.Error("TOOL_LIMIT"), result)
        assertEquals(1, calls)
    }
}
