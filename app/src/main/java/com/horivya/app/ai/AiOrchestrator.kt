package com.horivya.app.ai

import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val ROUTINE_TOOLS = setOf("create_routine", "list_routines", "complete_routine")

/** All protocol state belongs to this user turn and is discarded on cancellation. */
internal class AiOrchestrator(private val gateway: AiProvider) {
    suspend fun run(
        model: String, language: String, history: List<GeminiChatMessage>, userText: String, mode: AiMode,
        onUsage: suspend (Int?) -> Unit,
        onText: suspend (String) -> Unit,
        /** Shows the exact action (with its computed plan preview) and returns the approved, possibly edited, request; null = refused. */
        confirm: suspend (AiActionRequest) -> AiActionRequest?,
        execute: suspend (AiActionRequest) -> AiActionResult,
        /** Computes the local preview for task-creation requests without writing. */
        prepare: suspend (AiActionRequest) -> AiActionRequest = { it },
        systemContext: String = "",
        blockedTools: Set<String> = emptySet(),
        allowWrites: Boolean = true,
        maxRounds: Int = 5,
        outputLimit: Int = mode.outputLimit,
        onProgress: suspend (String) -> Unit = {},
        beforeRequest: suspend () -> Boolean = { true }
    ): GeminiResult<Unit> {
        val intentAnalysis = AiIntentClassifier.analyze(userText)
        val selected = ToolRegistry.relevant(userText).filterNot { it.name in blockedTools }
        val declarations = JSONArray(selected.map { it.declaration() })
        val allowed = selected.associateBy { it.name }
        val protocol = mutableListOf<JSONObject>()
        val seen = mutableSetOf<String>()
        var mixedProposalApplied = false
        var incompleteProposal = false
        val mixedStudyShopping = AiIntentClassifier.Kind.STUDY in intentAnalysis.kinds &&
            AiIntentClassifier.Kind.SHOPPING in intentAnalysis.kinds &&
            !Regex("\\b(crea|create|nueva|new)\\b.{0,30}\\b(lista|list)\\b", RegexOption.IGNORE_CASE).containsMatchIn(userText)
        val explicitTime = RequestedSchedule.hasExplicitTime(userText)
        val requiresShoppingErrand = intentAnalysis.requiresShoppingErrand
        val roundLimit = maxRounds.coerceIn(1, 8)
        repeat(roundLimit) { round ->
            if (!beforeRequest()) return GeminiResult.Error("LOCAL_LIMIT")
            onProgress("request:$round")
            val started = System.nanoTime()
            val response = withTimeout(90_000) {
                gateway.chat(model, language, history, protocol, declarations, outputLimit,
                    systemContext + intentAnalysis.systemHint(language), onText)
            }
            onUsage((response as? GeminiResult.Ok)?.value?.tokens)
            if (response is GeminiResult.Error) return response
            val turn = (response as GeminiResult.Ok).value
            onProgress("response:$round:${(System.nanoTime() - started) / 1_000_000}:${turn.functionCalls.size}")
            if (turn.functionCalls.isEmpty()) return if (incompleteProposal && !mixedProposalApplied) {
                GeminiResult.Error("INCOMPLETE_PROPOSAL")
            } else GeminiResult.Ok(Unit)
            if (round == roundLimit - 1 || turn.functionCalls.size > 12) return GeminiResult.Error("TOOL_LIMIT")

            // Validate every call before anything runs; drop clock times the user never stated
            // so the local planner (not the model) assigns them.
            val actions = mutableListOf<PendingAction>()
            val writeSignatures = mutableSetOf<String>()
            for (call in turn.functionCalls) {
                val tool = allowed[call.name] ?: return GeminiResult.Error("REQUEST")
                if (!allowWrites && tool.writes) return GeminiResult.Error("AI_READ_ONLY")
                if (!tool.valid(call.args)) return GeminiResult.Error("REQUEST")
                var args = call.args
                when (call.name) {
                    "create_task", "move_task" -> {
                        val schedule = runCatching {
                            AiDateParser.schedule(
                                args.optString("dueDate").ifBlank { null },
                                args.optString("startTime").ifBlank { null },
                                args.optString("endTime").ifBlank { null },
                                if (args.has("estimatedMinutes")) args.getInt("estimatedMinutes") else null
                            )
                        }.getOrNull() ?: return GeminiResult.Error("CHECK_SCHEDULE")
                        if (!RequestedSchedule.check(userText, LocalDate.now(), schedule, args.has("endTime"))) {
                            return GeminiResult.Error("CHECK_SCHEDULE")
                        }
                        if (call.name == "create_task" && !explicitTime) {
                            args = JSONObject().apply {
                                args.keys().forEach { key ->
                                    if (key != "startTime" && key != "endTime") put(key, args.get(key))
                                }
                            }
                        }
                    }
                    "create_tasks" -> {
                        val date = runCatching {
                            AiDateParser.parse(args.optString("date").ifBlank { null } ?: "")
                        }.getOrNull() ?: return GeminiResult.Error("CHECK_SCHEDULE")
                        if (!RequestedSchedule.checkBatch(userText, LocalDate.now(), date)) {
                            return GeminiResult.Error("CHECK_SCHEDULE")
                        }
                        args = withWindows(args, userText)
                    }
                }
                val signature = JSONArray().put(call.name).apply {
                    args.keys().asSequence().sorted().forEach { put(it); put(args.get(it)) }
                }.toString()
                if (tool.writes && (signature in seen || !writeSignatures.add(signature))) return GeminiResult.Error("TOOL_LIMIT")
                actions += PendingAction(listOf(call), AiActionRequest(call.name, args))
            }

            val routineRequested = AiIntentClassifier.Kind.ROUTINE in intentAnalysis.kinds
            val timedReminderRequested = AiIntentClassifier.Kind.REMINDER in intentAnalysis.kinds && explicitTime
            if ((mixedStudyShopping || requiresShoppingErrand || routineRequested || timedReminderRequested) && !mixedProposalApplied && actions.any { it.request.sensitive }) {
                val names = actions.map { it.request.name }.toSet()
                val titles = actions.flatMap { action -> when (action.request.name) {
                    "create_task" -> listOf(action.request.args.optString("title"))
                    "create_tasks" -> action.request.args.optJSONArray("tasks")?.let { tasks ->
                        (0 until tasks.length()).map { tasks.getJSONObject(it).optString("title") }
                    }.orEmpty()
                    "create_routine" -> listOf(action.request.args.optString("title"))
                    else -> emptyList()
                } }
                val missingRoutine = routineRequested && !names.any { it in ROUTINE_TOOLS } &&
                    !titles.any { title -> listOf("rutin", "routin", "habit", "habito").any { title.contains(it, true) } }
                val missingTimedReminder = timedReminderRequested && !actions.any {
                    it.request.name == "create_task" && it.request.args.optString("startTime").isNotBlank()
                }
                val complete = (!mixedStudyShopping || names.any { it == "create_tasks" || it == "create_task" } &&
                    names.any { it == "add_shopping_items" || it == "add_shopping_item" }) &&
                    (!requiresShoppingErrand || titles.any(AiIntentClassifier::isShoppingActivity)) &&
                    !missingRoutine && !missingTimedReminder
                if (!complete) {
                    incompleteProposal = true
                    // Report the truth: writes were not executed. Let Gemini repair the proposal,
                    // while still returning any read results needed to construct the complete batch.
                    val replies = JSONArray()
                    for (action in actions) {
                        val result = if (action.request.sensitive) {
                            "NOT_EXECUTED_INCOMPLETE_PROPOSAL: Return create_tasks for all activities AND add_shopping_items for all requested products together in the next response. " +
                                (if (requiresShoppingErrand) "MISSING_SHOPPING_ERRAND: Include ONE shopping errand in tasks, in addition to the study/other activities. Products in a list do not schedule the shopping trip. " else "") +
                                (if (missingRoutine) "MISSING_ROUTINE: Include the routine or habit the user asked to organize, as a create_routine call or as a task in create_tasks. " else "") +
                                (if (missingTimedReminder) "MISSING_TIMED_REMINDER: The user asked to be reminded at a stated clock time. Emit that reminder as a separate create_task with its 24-hour startTime (and endTime for a range), not as an item in create_tasks. " else "") +
                                "No writes from this proposal were applied."
                        } else {
                            onProgress("reading:${action.request.name}")
                            currentCoroutineContext().ensureActive()
                            executeOrError(execute, action.request)?.message ?: return GeminiResult.Error("ACTION_FAILED")
                        }
                        for (call in action.calls) {
                            val reply = JSONObject().put("name", call.name).put("response", JSONObject().put("result", result.take(4000)))
                            call.id?.let { reply.put("id", it) }
                            replies.put(JSONObject().put("functionResponse", reply))
                        }
                    }
                    protocol += JSONObject().put("role", "model").put("parts", turn.modelParts)
                    protocol += JSONObject().put("role", "user").put("parts", replies)
                    onProgress("incomplete")
                    return@repeat
                }
            }
            seen += writeSignatures

            // Several untimed create_task calls for the same day are one plan: merge them so the
            // user confirms the complete, locally scheduled plan exactly once.
            val merged = mergeUntimedCreations(actions, explicitTime, userText)
            val grouped = groupSensitiveActions(merged)
            val results = mutableMapOf<GeminiFunctionCall, String>()
            for (action in grouped) {
                onProgress(if (action.request.sensitive) "preparing" else "reading:${action.request.name}")
                val prepared = try {
                    if (action.request.sensitive) prepare(action.request) else action.request
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    return GeminiResult.Error(error.message?.takeIf { it in setOf("SHOPPING_LIST_AMBIGUOUS", "AI_TOOL_DISABLED") } ?: "ACTION_FAILED")
                }
                if (prepared.sensitive) {
                    onProgress("confirmation")
                    val approved = confirm(prepared) ?: return GeminiResult.Error("CANCELLED")
                    onProgress("applying")
                    currentCoroutineContext().ensureActive()
                    val result = executeOrError(execute, approved) ?: return GeminiResult.Error("ACTION_FAILED")
                    // A confirmed, applied repair resolves the earlier omission: the next
                    // text-only turn must finish as Ok, not as a stale INCOMPLETE_PROPOSAL.
                    incompleteProposal = false
                    if (mixedStudyShopping || requiresShoppingErrand) mixedProposalApplied = true
                    action.calls.forEach { call -> results[call] = resultFor(call, action, result) }
                } else {
                    currentCoroutineContext().ensureActive()
                    val result = executeOrError(execute, prepared) ?: return GeminiResult.Error("ACTION_FAILED")
                    action.calls.forEach { call -> results[call] = result.message }
                }
            }

            val responses = JSONArray()
            for (call in turn.functionCalls) {
                val responsePart = JSONObject().put("name", call.name)
                    .put("response", JSONObject().put("result", (results[call] ?: "ACTION_FAILED").take(4000)))
                call.id?.let { responsePart.put("id", it) }
                responses.put(JSONObject().put("functionResponse", responsePart))
            }
            protocol += JSONObject().put("role", "model").put("parts", turn.modelParts)
            protocol += JSONObject().put("role", "user").put("parts", responses)
        }
        return GeminiResult.Error("TOOL_LIMIT")
    }

    private data class PendingAction(val calls: List<GeminiFunctionCall>, val request: AiActionRequest)

    /** One approval covers a mixed plan (for example study blocks plus a shopping item). */
    private fun groupSensitiveActions(actions: List<PendingAction>): List<PendingAction> {
        val sensitive = actions.filter { it.request.sensitive }
        if (sensitive.size < 2) return actions
        val first = actions.indexOf(sensitive.first())
        val compound = PendingAction(
            sensitive.flatMap { it.calls },
            AiActionRequest(
                name = "compound_actions",
                args = JSONObject(),
                plan = sensitive.flatMap { it.request.plan.orEmpty() }.takeIf { it.isNotEmpty() },
                breakMinutes = sensitive.first().request.breakMinutes,
                children = sensitive.map { it.request }
            )
        )
        return actions.filterNot { it in sensitive }.toMutableList().apply { add(first, compound) }
    }

    private suspend fun executeOrError(
        execute: suspend (AiActionRequest) -> AiActionResult, request: AiActionRequest
    ): AiActionResult? = try {
        execute(request)
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (error: Exception) {
        null
    }

    /** Only the current request can impose a day-part window; history/model guesses cannot. */
    private fun withWindows(args: JSONObject, userText: String): JSONObject = JSONObject().apply {
        args.keys().forEach { if (it != "afternoon" && it != "morning") put(it, args.get(it)) }
        if (RequestedSchedule.asksAfternoon(userText)) put("afternoon", true)
        if (RequestedSchedule.asksMorning(userText)) put("morning", true)
    }

    private fun mergeUntimedCreations(
        actions: List<PendingAction>, explicitTime: Boolean, userText: String
    ): List<PendingAction> {
        if (explicitTime) return actions
        val creations = actions.filter { it.request.name == "create_task" }
        if (creations.size < 2) return actions
        val parsed = creations.map { pending ->
            runCatching { AiDateParser.parse(pending.request.args.optString("dueDate")) }.getOrNull()
        }
        if (parsed.any { it == null }) return actions
        val dates = parsed.filterNotNull().distinct()
        if (dates.size != 1) return actions
        val tasks = JSONArray()
        creations.forEach { pending ->
            val item = JSONObject().put("title", pending.request.args.optString("title"))
            if (!pending.request.args.isNull("estimatedMinutes")) {
                item.put("estimatedMinutes", pending.request.args.getInt("estimatedMinutes"))
            }
            if (!pending.request.args.isNull("priority")) {
                item.put("priority", pending.request.args.getInt("priority"))
            }
            if (!pending.request.args.isNull("notes")) {
                item.put("notes", pending.request.args.getString("notes"))
            }
            tasks.put(item)
        }
        val batchArgs = withWindows(JSONObject().put("date", dates.single().toString()).put("tasks", tasks), userText)
        val merged = PendingAction(creations.flatMap { it.calls }, AiActionRequest("create_tasks", batchArgs))
        val insertAt = actions.indexOfFirst { it === creations.first() }
        return actions.filter { pending -> creations.none { it === pending } }
            .toMutableList().apply { add(insertAt, merged) }
    }

    /** Per-call result text: the created task's own line for merged calls, the full result otherwise. */
    private fun resultFor(call: GeminiFunctionCall, action: PendingAction, result: AiActionResult): String {
        if (action.calls.size <= 1 || action.request.name != "create_tasks") return result.message
        val title = call.args.optString("title").trim()
        val line = result.message.lineSequence().firstOrNull { line ->
            line.split("|").getOrNull(1)?.equals(title, ignoreCase = true) == true
        }
        return line ?: result.message.lineSequence().firstOrNull().orEmpty()
    }
}
