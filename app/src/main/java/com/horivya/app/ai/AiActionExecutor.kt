package com.horivya.app.ai

import com.horivya.app.AppContainer
import com.horivya.app.data.repo.ItemInput
import com.horivya.app.data.repo.TaskDraft
import com.horivya.app.domain.LocalPlanningGateway
import com.horivya.app.domain.PlanningHorizon
import java.time.LocalDate
import kotlinx.coroutines.flow.first

data class AiActionRequest(val name: String, val args: org.json.JSONObject) {
    val sensitive get() = ToolRegistry.get(name)?.writes != false || name == "plan_tasks"
}

data class AiActionResult(val message: String, val undo: (suspend () -> Unit)? = null)

/** The only bridge from Gemini to app data. Every argument is bounded and validated before a repository call. */
class AiActionExecutor(private val app: AppContainer) {
    suspend fun execute(request: AiActionRequest): Result<AiActionResult> = runCatching {
        require(ToolRegistry.get(request.name)?.valid(request.args) == true) { "INVALID_ACTION" }
        suspend fun task() = app.tasks.get(request.args.getLong("taskId"))
            ?.takeIf { it.deletedAt == null } ?: error("TASK_NOT_FOUND")
        when (request.name) {
            "search_tasks" -> {
                val matches = app.tasks.search(request.args.getString("query")).first().take(8)
                AiActionResult(org.json.JSONArray(matches.map { row -> org.json.JSONObject()
                    .put("id", row.task.id).put("title", row.task.title.take(100)).put("date", row.task.dueDate?.toString()) }).toString())
            }
            "list_shopping_lists" -> AiActionResult(org.json.JSONArray(app.shopping.getLists().take(20).map {
                org.json.JSONObject().put("id", it.id).put("name", it.name.take(100))
            }).toString())
            "move_task" -> {
                val old = task()
                val schedule = AiDateParser.schedule(request.args.getString("dueDate"), request.args.optString("startTime").ifBlank { null }, null, null)
                app.tasks.setDueDate(listOf(old.id), schedule.date, schedule.start)
                AiActionResult("TASK_MOVED:${old.id}:${schedule.date}:${schedule.start ?: old.dueTime ?: ""}")
            }
            "reopen_task" -> {
                val old = task()
                require(old.isCompleted)
                app.tasks.reopen(old.id)
                AiActionResult("TASK_REOPENED:${old.id}")
            }
            "set_task_priority" -> {
                val old = task()
                val priority = request.args.getInt("priority").also { require(it in 0..3) }
                app.tasks.setPriority(listOf(old.id), priority)
                AiActionResult("TASK_PRIORITY:${old.id}:$priority")
            }
            "create_subtask" -> {
                val parent = task()
                val id = app.tasks.addSubtask(parent.id, request.args.getString("title")) ?: error("ACTION_FAILED")
                AiActionResult("SUBTASK_CREATED:$id")
            }
            "create_task" -> {
                val title = request.args.optString("title").trim().take(200).also { require(it.isNotBlank()) }
                fun optionalText(name: String) = if (request.args.isNull(name)) null else request.args.getString(name)
                val schedule = AiDateParser.schedule(
                    optionalText("dueDate"), optionalText("startTime"), optionalText("endTime"),
                    if (request.args.isNull("estimatedMinutes")) null else request.args.getInt("estimatedMinutes")
                )
                val priority = request.args.optInt("priority", 0).also { require(it in 0..3) }
                val id = app.tasks.create(TaskDraft(title = title, dueDate = schedule.date, dueTime = schedule.start, priority = priority, estimatedMinutes = schedule.minutes))
                val saved = app.tasks.get(id) ?: error("ACTION_FAILED")
                AiActionResult("TASK_CREATED:$id:${saved.title}:${saved.dueDate ?: ""}:${saved.dueTime ?: ""}:${saved.estimatedMinutes ?: ""}") {
                    if (app.tasks.get(id) == saved) app.tasks.moveToTrash(listOf(id))
                }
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
