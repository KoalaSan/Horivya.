package com.horivya.app.ai

import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

/** All protocol state belongs to this user turn and is discarded on cancellation. */
internal class AiOrchestrator(private val gateway: AiProvider, private val executor: AiActionExecutor) {
    suspend fun run(
        model: String, language: String, history: List<GeminiChatMessage>, userText: String, mode: AiMode, onUsage: suspend (Int?) -> Unit,
        onText: suspend (String) -> Unit, confirm: suspend (AiActionRequest) -> Boolean,
        onExecuted: suspend (AiActionRequest, AiActionResult) -> Unit
    ): GeminiResult<Unit> {
        val selected = ToolRegistry.relevant(history.takeLast(3).filter { it.role == "user" }.joinToString(" ") { it.text })
        val declarations = JSONArray(selected.map { it.declaration() })
        val allowed = selected.associateBy { it.name }
        val protocol = mutableListOf<JSONObject>()
        val seen = mutableSetOf<String>()
        repeat(5) { round ->
            val response = withTimeout(60_000) { gateway.chat(model, language, history, protocol, declarations, mode.outputLimit, onText) }
            if (response is GeminiResult.Error) return response
            val turn = (response as GeminiResult.Ok).value
            onUsage(turn.tokens)
            if (turn.functionCalls.isEmpty()) return GeminiResult.Ok(Unit)
            if (round == 4 || turn.functionCalls.size > 6) return GeminiResult.Error("TOOL_LIMIT")
            val responses = JSONArray()
            for (call in turn.functionCalls) {
                val tool = allowed[call.name] ?: return GeminiResult.Error("REQUEST")
                if (!tool.valid(call.args)) return GeminiResult.Error("REQUEST")
                if (call.name == "create_task" || call.name == "move_task") {
                    val args = call.args
                    val schedule = runCatching { AiDateParser.schedule(args.optString("dueDate").ifBlank { null },
                        args.optString("startTime").ifBlank { null }, args.optString("endTime").ifBlank { null },
                        if (args.has("estimatedMinutes")) args.getInt("estimatedMinutes") else null) }.getOrNull()
                    if (schedule == null || !RequestedSchedule.check(userText, java.time.LocalDate.now(), schedule, args.has("endTime")))
                        return GeminiResult.Error("CHECK_SCHEDULE")
                }
                val signature = JSONArray().put(call.name).apply {
                    call.args.keys().asSequence().sorted().forEach { put(it); put(call.args.get(it)) }
                }.toString()
                if (!seen.add(signature)) return GeminiResult.Error("TOOL_LIMIT")
                val action = AiActionRequest(call.name, call.args)
                if (action.sensitive && !confirm(action)) return GeminiResult.Ok(Unit)
                currentCoroutineContext().ensureActive()
                val result = executor.execute(action).getOrElse { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    return GeminiResult.Error("ACTION_FAILED")
                }
                onExecuted(action, result)
                val responsePart = JSONObject().put("name", call.name)
                    .put("response", JSONObject().put("result", result.message.take(4000)))
                call.id?.let { responsePart.put("id", it) }
                responses.put(JSONObject().put("functionResponse", responsePart))
            }
            protocol += JSONObject().put("role", "model").put("parts", turn.modelParts)
            protocol += JSONObject().put("role", "user").put("parts", responses)
        }
        return GeminiResult.Error("TOOL_LIMIT")
    }
}
