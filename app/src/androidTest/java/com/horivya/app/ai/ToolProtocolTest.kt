package com.horivya.app.ai

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ToolProtocolTest {
    @Test fun localLimitIsCheckedBeforeEveryNetworkRound() = runBlocking {
        var allowed = true
        var requests = 0
        val provider = Fixture {
            requests++
            val args = JSONObject().put("date", LocalDate.now().toString())
            GeminiTurn(listOf(GeminiFunctionCall("get_day", args)), JSONArray(), tokens = 12)
        }
        val result = AiOrchestrator(provider).run("model", "es", emptyList(), "Consulta mi agenda", AiMode.BALANCED,
            { allowed = false }, {}, { error("No confirmation expected") }, { AiActionResult("Actual local data") },
            beforeRequest = { allowed })
        assertEquals(1, requests)
        assertEquals(GeminiResult.Error("LOCAL_LIMIT"), result)
    }
    @Test fun incompleteMixedWritesAreCorrectedBeforeAnyConfirmationOrExecution() = runBlocking {
        val date = LocalDate.now().plusDays(1).toString()
        val shopping = GeminiFunctionCall("add_shopping_items", JSONObject().put("items",
            JSONArray().put(JSONObject().put("name", "aguacate"))))
        val tasks = GeminiFunctionCall("create_tasks", JSONObject().put("date", date).put("tasks",
            JSONArray().put(JSONObject().put("title", "Inglés")).put(JSONObject().put("title", "Ir a comprar"))))
        var confirmations = 0
        var executions = 0
        val provider = Fixture { wire ->
            val calls = when (wire.size) {
                0 -> listOf(shopping)
                2 -> {
                    val rejection = wire[1].getJSONArray("parts").getJSONObject(0).getJSONObject("functionResponse")
                    assertTrue(rejection.getJSONObject("response").getString("result").startsWith("NOT_EXECUTED"))
                    assertEquals(0, confirmations)
                    assertEquals(0, executions)
                    listOf(tasks, shopping)
                }
                else -> emptyList()
            }
            GeminiTurn(calls, JSONArray(calls.map { JSONObject().put("functionCall",
                JSONObject().put("name", it.name).put("args", it.args)) }))
        }
        val prompt = "Mañana tengo que estudiar inglés y comprar aguacate"
        val result = AiOrchestrator(provider).run("model", "es", listOf(GeminiChatMessage("user", prompt)), prompt,
            AiMode.BALANCED, {}, {}, { proposal -> confirmations++; assertEquals(2, proposal.children.size); proposal },
            { executions++; AiActionResult("all-written") })
        assertTrue(result is GeminiResult.Ok)
        assertEquals(1, confirmations)
        assertEquals(1, executions)
    }
    @Test fun distinctCompoundsAndDurationEditsHaveDistinctOperationPayloads() {
        fun compound(title: String) = AiActionRequest("compound_actions", JSONObject(), children = listOf(
            AiActionRequest("create_task", JSONObject().put("title", title))))
        assertNotEquals(compound("First").journalPayload(), compound("Second").journalPayload())
        val first = AiActionRequest("create_tasks", JSONObject(), plan = listOf(PlanItemPreview("Study", 30)))
        assertNotEquals(first.journalPayload(), first.copy(plan = listOf(PlanItemPreview("Study", 60))).journalPayload())
        assertEquals(first.journalPayload(), first.copy().journalPayload())
    }
    private val request = listOf(GeminiChatMessage("user", "Crea una tarea"))
    private val args = JSONObject().put("title", "Protocolo")
    private val part = JSONObject().put("thoughtSignature", "opaque-sample")
        .put("functionCall", JSONObject().put("id", "sample-1").put("name", "create_task").put("args", args))
    private fun call() = GeminiTurn(listOf(GeminiFunctionCall("create_task", args, "sample-1")), JSONArray().put(part), 21)

    private class Fixture(private val respond: (List<JSONObject>) -> GeminiTurn) : AiProvider {
        override suspend fun chat(model: String, language: String, messages: List<GeminiChatMessage>,
            protocol: List<JSONObject>, tools: JSONArray, outputLimit: Int, systemContext: String, onText: suspend (String) -> Unit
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
            { usage.add(it) }, {}, { it }, { calls++; AiActionResult("actual-local-id") })
        assertTrue(result is GeminiResult.Ok)
        assertEquals(1, calls)
        assertEquals(listOf(21, 32), usage)
    }

    @Test fun refusedActionNeverRuns() = runBlocking {
        var calls = 0
        val result = AiOrchestrator(Fixture { call() }).run("model", "en", request, "Create a task", AiMode.SAVER,
            {}, {}, { null }, { calls++; AiActionResult("unexpected") })
        assertEquals(0, calls)
        assertEquals(GeminiResult.Error("CANCELLED"), result)
    }

    @Test fun repeatedFunctionStopsAfterOneWrite() = runBlocking {
        var calls = 0
        val result = AiOrchestrator(Fixture { call() }).run("model", "es", request, "Crea una tarea", AiMode.BALANCED,
            {}, {}, { it }, { calls++; AiActionResult("one-write") })
        assertEquals(GeminiResult.Error("TOOL_LIMIT"), result)
        assertEquals(1, calls)
    }

    /** The reported failure: two homework items for tomorrow afternoon must become one confirmed plan. */
    @Test fun twoUntimedCreationsAreMergedIntoOneConfirmedPlan() = runBlocking {
        val tomorrow = LocalDate.now().plusDays(1).toString()
        fun creation(title: String) = GeminiFunctionCall(
            "create_task",
            JSONObject().put("title", title).put("dueDate", tomorrow).put("startTime", "15:00"),
            null
        )
        val calls = listOf(creation("Tecnología informática"), creation("Matemáticas"))
        val provider = Fixture { wire ->
            if (wire.isEmpty()) GeminiTurn(calls, JSONArray().put(JSONObject().put("text", "planning")), 10)
            else GeminiTurn(emptyList(), JSONArray(), 12)
        }
        val prompt = "Tengo deberes de tecnología informática y matemáticas, organízamelo para la tarde de mañana"
        var confirms = 0
        var executed: AiActionRequest? = null
        val result = AiOrchestrator(provider).run(
            "model", "es", listOf(GeminiChatMessage("user", prompt)), prompt, AiMode.BALANCED,
            {}, {}, { request -> confirms++; request },
            { request ->
                executed = request
                AiActionResult("TASKS_CREATED:2:0:0\n1|Tecnología informática|16:00|16:45|45\n2|Matemáticas|17:00|17:45|45")
            }
        )
        assertTrue(result is GeminiResult.Ok)
        assertEquals(1, confirms)
        assertEquals("create_tasks", executed?.name)
        assertEquals(tomorrow, executed?.args?.optString("date"))
        assertEquals(true, executed?.args?.optBoolean("afternoon"))
        val tasks = requireNotNull(executed?.args?.optJSONArray("tasks"))
        assertEquals(2, tasks.length())
        assertEquals("Tecnología informática", tasks.getJSONObject(0).optString("title"))
        assertEquals("Matemáticas", tasks.getJSONObject(1).optString("title"))
        // Clock times invented by the model never reach the plan.
        assertFalse(tasks.getJSONObject(0).has("startTime"))
    }

    @Test fun mixedStudyAndShoppingWritesShareOneConfirmation() = runBlocking {
        val today = LocalDate.now().toString()
        val study = GeminiFunctionCall("create_tasks", JSONObject()
            .put("date", today).put("afternoon", true)
            .put("tasks", JSONArray().put(JSONObject().put("title", "Matemáticas").put("estimatedMinutes", 45))
                .put(JSONObject().put("title", "Ir a comprar").put("estimatedMinutes", 30))), null)
        val shopping = GeminiFunctionCall("add_shopping_item", JSONObject()
            .put("listId", 1).put("name", "aguacate"), null)
        var confirmations = 0
        var confirmed: AiActionRequest? = null
        val result = AiOrchestrator(Fixture { wire ->
            if (wire.isEmpty()) GeminiTurn(listOf(study, shopping), JSONArray(), 12) else GeminiTurn(emptyList(), JSONArray(), 8)
        }).run(
            "model", "es", emptyList(),
            "Esta tarde estudiar matemáticas y además ir de compras por aguacate", AiMode.BALANCED,
            {}, {}, { request -> confirmations++; confirmed = request; request },
            { AiActionResult("mixed-ok") }
        )
        assertTrue(result is GeminiResult.Ok)
        assertEquals(1, confirmations)
        assertEquals("compound_actions", confirmed?.name)
        assertEquals(2, confirmed?.children?.size)
    }
}
