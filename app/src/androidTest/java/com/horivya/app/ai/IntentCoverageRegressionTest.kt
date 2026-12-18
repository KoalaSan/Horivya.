package com.horivya.app.ai

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Protocol fixtures reproduce omissions seen in the live API; they do not prove NLP quality. */
class IntentCoverageRegressionTest {
    private class Fixture(private val respond: (List<JSONObject>) -> List<GeminiFunctionCall>) : AiProvider {
        override suspend fun chat(model: String, language: String, messages: List<GeminiChatMessage>,
            protocol: List<JSONObject>, tools: JSONArray, outputLimit: Int, systemContext: String,
            onText: suspend (String) -> Unit): GeminiResult<GeminiTurn> {
            val calls = respond(protocol)
            return GeminiResult.Ok(GeminiTurn(calls, JSONArray(calls.map { call -> JSONObject().put("functionCall",
                JSONObject().put("name", call.name).put("args", call.args)) })))
        }
    }
    private fun tasks(vararg titles: String) = GeminiFunctionCall("create_tasks", JSONObject()
        .put("date", LocalDate.now().plusDays(1).toString())
        .put("tasks", JSONArray(titles.map { JSONObject().put("title", it).put("estimatedMinutes", 30) })))
    private fun products() = GeminiFunctionCall("add_shopping_items", JSONObject().put("items",
        JSONArray(listOf("aguacate", "queso", "pan").map { JSONObject().put("name", it) })))

    @Test fun listAndStudiesAreIncompleteWithoutTheRequestedShoppingTrip() = runBlocking {
        for (prompt in listOf(
            "Mañana tengo que comprar aguacate, queso y pan y tengo que estudiar inglés y matemáticas",
            "Tomorrow I need to buy avocado, cheese and bread and study English and maths",
            "Tengo que estudiar matemáticas, ciencias e inglés y además tengo que ir de compresa por aguacate"
        )) {
            var confirmations = 0
            var writes = 0
            val provider = Fixture { wire -> when (wire.size) {
                0 -> listOf(tasks("Estudiar inglés", "Estudiar matemáticas"), products())
                2 -> {
                    assertEquals(0, confirmations)
                    assertEquals(0, writes)
                    val replies = wire[1].getJSONArray("parts")
                    assertTrue(replies.getJSONObject(0).toString().contains("MISSING_SHOPPING_ERRAND"))
                    listOf(tasks("Estudiar inglés", "Estudiar matemáticas", "Ir a comprar"), products())
                }
                else -> emptyList()
            } }
            val result = AiOrchestrator(provider).run("model", "es", emptyList(), prompt, AiMode.BALANCED,
                {}, {}, { proposal ->
                    confirmations++
                    assertEquals(2, proposal.children.size)
                    assertEquals(3, proposal.children.first { it.name == "create_tasks" }.args.getJSONArray("tasks").length())
                    proposal
                }, { writes++; AiActionResult("actual-local-receipts") })
            assertTrue(result is GeminiResult.Ok)
            assertEquals(1, confirmations)
            assertEquals(1, writes)
        }
    }

    @Test fun unresolvedOmissionCannotFinishAsSuccess() = runBlocking {
        val provider = Fixture { wire -> if (wire.isEmpty()) listOf(tasks("Estudiar inglés"), products()) else emptyList() }
        val result = AiOrchestrator(provider).run("model", "es", emptyList(),
            "Mañana estudiar inglés y comprar pan", AiMode.BALANCED, {}, {},
            { fail("Incomplete proposal must not reach confirmation"); null },
            { fail("Incomplete proposal must not execute"); AiActionResult("unreachable") })
        assertEquals(GeminiResult.Error("INCOMPLETE_PROPOSAL"), result)
    }

    @Test fun listOnlyRequestsDoNotRequireAShoppingTrip() = runBlocking {
        var confirmations = 0
        val provider = Fixture { wire -> if (wire.isEmpty()) listOf(tasks("Estudiar inglés"), products()) else emptyList() }
        val result = AiOrchestrator(provider).run("model", "es", emptyList(),
            "Mañana estudiar inglés y añade aguacate, queso y pan a la lista", AiMode.BALANCED, {}, {},
            { confirmations++; it }, { AiActionResult("actual-local-receipts") })
        assertTrue(result is GeminiResult.Ok)
        assertEquals(1, confirmations)
    }

    @Test fun dayPartComesFromCurrentRequestInsteadOfModelOrHistory() = runBlocking {
        for ((prompt, morning, afternoon) in listOf(
            Triple("Mañana estudiar inglés", false, false),
            Triple("Mañana por la tarde estudiar inglés", false, true),
            Triple("Mañana por la mañana estudiar inglés", true, false)
        )) {
            val call = tasks("Estudiar inglés")
            call.args.put("afternoon", !afternoon).put("morning", !morning)
            val provider = Fixture { wire -> if (wire.isEmpty()) listOf(call) else emptyList() }
            val result = AiOrchestrator(provider).run("model", "es", listOf(GeminiChatMessage("user", "Esta tarde estudiar ciencias")),
                prompt, AiMode.BALANCED, {}, {}, { proposal ->
                    assertEquals(morning, proposal.args.optBoolean("morning"))
                    assertEquals(afternoon, proposal.args.optBoolean("afternoon"))
                    proposal
                }, { AiActionResult("actual-local-receipts") })
            assertTrue(result is GeminiResult.Ok)
        }
    }
}
