package com.horivya.app.ai

import com.horivya.app.AppContainer
import com.horivya.app.data.repo.ItemInput
import com.horivya.app.data.repo.TaskDraft
import com.horivya.app.domain.LocalPlanningGateway
import com.horivya.app.domain.PlanningHorizon
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first

data class AiActionRequest(val name: String, val args: org.json.JSONObject) {
    val sensitive: Boolean get() = name in setOf("create_task", "complete_task", "add_shopping_item", "plan_tasks", "set_task_duration")
}

data class AiActionResult(val message: String, val undo: (suspend () -> Unit)? = null)

/** The only bridge from Gemini to app data. Every argument is bounded and validated before a repository call. */
class AiActionExecutor(private val app: AppContainer) {
    suspend fun execute(request: AiActionRequest): Result<AiActionResult> = runCatching {
        when (request.name) {
            "create_task" -> {
                val title = request.args.optString("title").trim().take(200).also { require(it.isNotBlank()) }
                val due = request.args.optString("dueDate").takeIf { it.isNotBlank() }?.let(AiDateParser::parse)
                val startTime = request.args.optString("startTime").takeIf { it.isNotBlank() }?.let(AiDateParser::parseTime)
                val endTime = request.args.optString("endTime").takeIf { it.isNotBlank() }?.let(AiDateParser::parseTime)
                val priority = request.args.optInt("priority", 0).coerceIn(0, 3)
                val estimated = request.args.optInt("estimatedMinutes", 0).takeIf { it > 0 }?.coerceIn(1, 1440)
                    ?: if (startTime != null && endTime != null) ((endTime.toSecondOfDay() - startTime.toSecondOfDay()) / 60).let { if (it <= 0) it + 1440 else it }.coerceIn(1, 1440) else null
                val id = app.tasks.create(TaskDraft(title = title, dueDate = due, dueTime = startTime, priority = priority, estimatedMinutes = estimated))
                AiActionResult("TASK_CREATED:$id")
            }
            "complete_task" -> {
                val id = request.args.optLong("taskId").also { require(it > 0) }
                val task = app.tasks.get(id) ?: error("TASK_NOT_FOUND")
                val undo = app.tasks.complete(id) ?: error("TASK_ALREADY_DONE")
                AiActionResult("TASK_COMPLETED:${task.title}") { app.tasks.undoCompletion(undo) }
            }
            "add_shopping_item" -> {
                val listId = request.args.optLong("listId").also { require(it > 0) }
                require(app.shopping.getList(listId) != null)
                val name = request.args.optString("name").trim().take(120).also { require(it.isNotBlank()) }
                val quantity = request.args.optString("quantity").trim().take(40)
                val result = app.shopping.addItem(listId, ItemInput(name, quantity), allowDuplicate = false)
                AiActionResult(if (result is com.horivya.app.data.repo.AddItemResult.Added) "SHOPPING_ADDED:$name" else "SHOPPING_NOT_CHANGED")
            }
            "plan_tasks" -> {
                val days = request.args.optInt("days", 1).coerceIn(1, 31)
                val start = LocalDate.now()
                val horizon = when { days <= 1 -> PlanningHorizon.DAY; days <= 7 -> PlanningHorizon.WEEK; else -> PlanningHorizon.MONTH }
                val result = LocalPlanningGateway().preview(app.planningRequest(start, horizon))
                AiActionResult("PLAN_PREVIEW:${result.blocks.size}:${result.unplanned.size}:${result.capacityMinutes}")
            }
            "list_routines" -> AiActionResult("ROUTINES:" + app.routines.getRoutines().take(20).joinToString("; ") { "${it.id}:${it.name}" })
            "availability_summary" -> AiActionResult("AVAILABILITY:${app.availability.allBlocks().size}:${app.availability.preferences().minimumBreakMinutes}")
            "statistics" -> AiActionResult("STATISTICS:${app.tasks.observeOpenCount().first()}:${app.tasks.observeOverdueCount(LocalDate.now()).first()}")
            "get_task_details" -> {
                val task = app.tasks.get(request.args.optLong("taskId").also { require(it > 0) }) ?: error("TASK_NOT_FOUND")
                AiActionResult("TASK_DETAILS:${task.id}:${task.estimatedMinutes ?: 0}:${task.dueDate ?: "none"}")
            }
            "set_task_duration" -> {
                val id = request.args.optLong("taskId").also { require(it > 0) }
                val minutes = request.args.optInt("estimatedMinutes").also { require(it in 1..1440) }
                require(app.tasks.get(id) != null)
                app.tasks.setEstimatedMinutes(id, minutes)
                AiActionResult("TASK_DURATION_SET:$id:$minutes")
            }
            "gamification_stats" -> {
                val events = app.gamification.observeAll().first()
                AiActionResult("GAMIFICATION:${events.sumOf { it.basePoints }}:${events.sumOf { it.bonusPoints }}:${events.sumOf { it.basePoints + it.bonusPoints }}")
            }
            else -> error("UNKNOWN_ACTION")
        }
    }
}
