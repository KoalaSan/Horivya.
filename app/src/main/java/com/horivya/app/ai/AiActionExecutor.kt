package com.horivya.app.ai

import com.horivya.app.AppContainer
import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.data.repo.ItemInput
import com.horivya.app.data.repo.TaskDraft
import com.horivya.app.domain.LocalPlanningGateway
import com.horivya.app.domain.AvailabilityKinds
import com.horivya.app.domain.AvailabilityLogic
import com.horivya.app.domain.OfflinePlanner
import com.horivya.app.domain.PlanningHorizon
import com.horivya.app.domain.PlanningTask
import com.horivya.app.domain.ManualPlanBlock
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first
import androidx.room.withTransaction

/** One row of a locally computed plan preview: real task, real date and duration, planner-assigned times. */
data class PlanItemPreview(
    val title: String,
    val minutes: Int,
    val date: LocalDate? = null,
    val startMinute: Int? = null,
    val endMinute: Int? = null,
    val scheduled: Boolean = false,
    val duplicate: Boolean = false
)

data class AiActionRequest(
    val name: String,
    val args: org.json.JSONObject,
    /** Locally computed (and possibly user-edited) preview for task-creation plans; null = no preview. */
    val plan: List<PlanItemPreview>? = null,
    val breakMinutes: Int = 15,
    /** Internal compound request used to show one confirmation for mixed categories. */
    val children: List<AiActionRequest> = emptyList()
) {
    val sensitive get() = children.isNotEmpty() || ToolRegistry.get(name)?.writes != false || name == "plan_tasks"

    /** Journal the exact approved compound and edited plan, not just its usually-empty root args. */
    fun journalPayload(): String {
        fun canonical(value: Any?): Any? = when (value) {
            is org.json.JSONObject -> org.json.JSONObject().apply {
                value.keys().asSequence().sorted().forEach { put(it, canonical(value.get(it))) }
            }
            is org.json.JSONArray -> org.json.JSONArray().apply { for (i in 0 until value.length()) put(canonical(value.get(i))) }
            else -> value
        }
        return org.json.JSONObject().put("args", canonical(args))
            .put("children", org.json.JSONArray(children.map { org.json.JSONObject(it.journalPayload()).put("name", it.name) }))
            .put("plan", org.json.JSONArray(plan.orEmpty().map {
                org.json.JSONObject().put("title", it.title).put("date", it.date?.toString())
                    .put("minutes", it.minutes).put("start", it.startMinute).put("end", it.endMinute)
                    .put("duplicate", it.duplicate).put("scheduled", it.scheduled)
            })).toString()
    }
}

data class AiActionResult(val message: String, val undo: (suspend () -> Unit)? = null)

/** The only bridge from Gemini to app data. Every argument is bounded and validated before a repository call. */
class AiActionExecutor(private val app: AppContainer) {
    suspend fun execute(request: AiActionRequest): Result<AiActionResult> = runCatching {
        if (request.name == "compound_actions") return@runCatching executeCompound(request)
        require(ToolRegistry.get(request.name)?.valid(request.args) == true) { "INVALID_ACTION" }
        executeInternal(request)
    }

    /**
     * Computes the local plan preview for task creation without writing anything.
     * Times come from [OfflinePlanner] over real availability; the user edits and confirms this preview.
     */
    suspend fun prepare(request: AiActionRequest): AiActionRequest {
        if (request.name == "compound_actions") {
            val prepared = request.children.map { prepare(it) }
            return request.copy(
                children = prepared,
                plan = prepared.flatMap { it.plan.orEmpty() }.takeIf { it.isNotEmpty() },
                breakMinutes = prepared.firstOrNull()?.breakMinutes ?: request.breakMinutes
            )
        }
        return when (request.name) {
            "create_tasks" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val computed = computePlan(
                    date, parseBatchItems(request.args, app.settings.current().aiDefaultTaskMinutes),
                    request.args.optBoolean("afternoon"), request.args.optBoolean("morning")
                )
                request.copy(plan = computed.items, breakMinutes = computed.breakMinutes)
            }
            "create_task" -> {
                if (!plannableCreate(request)) request else {
                    val schedule = AiDateParser.schedule(
                        request.args.optString("dueDate"), null, null,
                        if (request.args.isNull("estimatedMinutes")) null else request.args.getInt("estimatedMinutes")
                    )
                    val date = requireNotNull(schedule.date)
                    val computed = computePlan(
                        date, listOf(request.args.optString("title").trim() to (schedule.minutes ?: app.settings.current().aiDefaultTaskMinutes)), false, false
                    )
                    request.copy(plan = computed.items, breakMinutes = computed.breakMinutes)
                }
            }
            "add_shopping_items" -> {
                require(ToolRegistry.get(request.name)?.valid(request.args) == true) { "INVALID_ACTION" }
                val args = org.json.JSONObject(request.args.toString())
                require(!args.has("listId") || args.getLong("listId") > 0) { "INVALID_ACTION" }
                val lists = app.shopping.getLists()
                val explicitId = args.optLong("listId").takeIf { it > 0 }
                val title = args.optString("title").trim()
                val named = lists.filter { it.name.trim().equals(title, ignoreCase = true) }
                require(title.isBlank() || named.size <= 1) { "SHOPPING_LIST_AMBIGUOUS" }
                val list = when {
                    explicitId != null -> requireNotNull(lists.firstOrNull { it.id == explicitId }) { "LIST_NOT_FOUND" }
                    title.isNotEmpty() -> named.singleOrNull()
                    lists.size == 1 -> lists.single()
                    lists.size > 1 -> error("SHOPPING_LIST_AMBIGUOUS")
                    else -> null
                }
                if (list != null) args.put("listId", list.id).put("title", list.name)
                else {
                    args.remove("listId")
                    if (title.isBlank()) args.put("title", app.defaultShoppingListName)
                }
                val disabled = app.settings.current().aiDisabledTools.split(',').toSet()
                require("add_shopping_item" !in disabled && "add_shopping_items" !in disabled &&
                    (list != null || "create_shopping_list" !in disabled)) { "AI_TOOL_DISABLED" }
                request.copy(args = args)
            }
            else -> request
        }
    }

    /** Executes a confirmed request, using its edited preview when one is attached. */
    suspend fun executePrepared(request: AiActionRequest): Result<AiActionResult> = runCatching {
        if (request.name == "compound_actions") return@runCatching executeCompound(request)
        require(ToolRegistry.get(request.name)?.valid(request.args) == true) { "INVALID_ACTION" }
        val effective = when {
            request.plan != null -> request
            request.name == "create_tasks" || (request.name == "create_task" && plannableCreate(request)) -> prepare(request)
            else -> request
        }
        executeInternal(effective)
    }

    /** Duration edits go back through availability, commitments and protected hours. */
    suspend fun replan(request: AiActionRequest, items: List<PlanItemPreview>): AiActionRequest {
        if (request.children.isNotEmpty()) {
            val children = request.children.map { replan(it, items) }
            return request.copy(children = children, plan = children.flatMap { it.plan.orEmpty() }.takeIf { it.isNotEmpty() })
        }
        if (request.plan == null) return request
        val minutes = items.associate { it.title to it.minutes }
        val args = org.json.JSONObject(request.args.toString())
        when (request.name) {
            "create_tasks" -> {
                val tasks = args.getJSONArray("tasks")
                for (i in 0 until tasks.length()) {
                    val task = tasks.getJSONObject(i)
                    minutes[task.getString("title")]?.let { task.put("estimatedMinutes", it) }
                }
            }
            "create_task" -> minutes[args.getString("title")]?.let { args.put("estimatedMinutes", it) }
        }
        return prepare(request.copy(args = args, plan = null))
    }

    private suspend fun executeCompound(request: AiActionRequest): AiActionResult {
        require(request.children.isNotEmpty()) { "INVALID_ACTION" }
        val undone = mutableListOf<suspend () -> Unit>()
        val messages = mutableListOf<String>()
        try {
            request.children.forEach { child ->
                val edited = if (request.plan != null && child.plan != null) {
                    val byTitle = request.plan.associateBy { it.title.trim().lowercase(Locale.ROOT) }
                    child.copy(plan = child.plan.map { byTitle[it.title.trim().lowercase(Locale.ROOT)] ?: it })
                } else child
                val result = executePrepared(edited).getOrThrow()
                messages += result.message
                result.undo?.let { undone += it }
            }
        } catch (error: Exception) {
            undone.asReversed().forEach { runCatching { it() } }
            throw error
        }
        return AiActionResult(messages.joinToString("\n")) {
            undone.asReversed().forEach { it() }
        }
    }

    private suspend fun executeInternal(request: AiActionRequest): AiActionResult {
        if (request.name == "create_tasks" || (request.name == "create_task" && request.plan != null)) {
            return commitPlan(request)
        }
        suspend fun task() = app.tasks.get(request.args.getLong("taskId"))
            ?.takeIf { it.deletedAt == null } ?: error("TASK_NOT_FOUND")
        return when (request.name) {
            "rename_task" -> {
                val old = task()
                app.tasks.rename(old.id, request.args.getString("title"))
                AiActionResult("TASK_RENAMED:${old.id}")
            }
            "duplicate_task" -> AiActionResult("TASK_DUPLICATED:" + requireNotNull(app.tasks.duplicate(task().id)))
            "trash_task" -> {
                val id = task().id
                app.tasks.moveToTrash(listOf(id))
                AiActionResult("TASK_TRASHED:$id") { app.tasks.restoreFromTrash(listOf(id)) }
            }
            "create_routine" -> {
                val days = request.args.getInt("weekdays").also { require(it in 1..127) }
                val step = com.horivya.app.data.repo.StepDraft(title = request.args.getString("step"))
                val draft = com.horivya.app.data.repo.RoutineDraft(request.args.getString("title"), weekdays = days, steps = listOf(step))
                AiActionResult("ROUTINE_CREATED:" + app.routines.create(draft))
            }
            "complete_routine" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val routine = requireNotNull(app.routines.getRoutine(request.args.getLong("routineId")))
                require(!date.isAfter(LocalDate.now()) && routine.weekdays and (1 shl (date.dayOfWeek.value - 1)) != 0)
                require(app.routines.getSteps(routine.id).isNotEmpty())
                app.routines.checkAll(routine.id, date)
                AiActionResult("ROUTINE_COMPLETED:${routine.id}:$date")
            }
            "create_shopping_list" -> {
                val title = request.args.getString("title").trim()
                val existing = app.shopping.getLists().firstOrNull { it.name.trim().equals(title, ignoreCase = true) }
                if (existing != null) AiActionResult("LIST_ALREADY_EXISTS:${existing.id}") else {
                    val id = app.shopping.createList(title)
                    val created = requireNotNull(app.shopping.getList(id))
                    AiActionResult("LIST_CREATED:$id:$title") {
                        require(app.shopping.getList(id) == created && app.shopping.getItems(id).isEmpty()) { "LIST_CHANGED" }
                        app.shopping.deleteList(id)
                    }
                }
            }
            "list_items", "check_item" -> {
                val listId = request.args.getLong("listId")
                require(app.shopping.getList(listId) != null)
                val items = app.shopping.getItems(listId)
                if (request.name == "check_item") {
                    val item = items.single { it.id == request.args.getLong("itemId") }
                    app.shopping.setChecked(item.id, true)
                    AiActionResult("ITEM_CHECKED:${item.id}")
                } else AiActionResult(org.json.JSONArray(items.take(20).map {
                    org.json.JSONObject().put("id", it.id).put("name", it.name.take(80)).put("quantity", it.quantity).put("checked", it.checked)
                }).toString())
            }
            "prepare_focus" -> {
                val target = task()
                require(!target.isCompleted)
                AiActionResult("FOCUS_PREPARE:${target.id}")
            }
            "focus_history" -> AiActionResult(org.json.JSONArray(app.focusRepository.observeRecent(8).first().map {
                org.json.JSONObject().put("plannedMinutes", it.plannedMinutes).put("focusedSeconds", it.focusedSeconds).put("completed", it.completed)
            }).toString())
            "get_day" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val day = app.planningRequest(date, PlanningHorizon.DAY)
                val result = org.json.JSONObject().put("date", date.toString())
                result.put("tasks", org.json.JSONArray(day.tasks.filter { it.dueDate == date }.take(12).map {
                    org.json.JSONObject().put("id", it.id).put("title", it.title.take(100)).put("time", it.dueTime?.toString())
                }))
                result.put("commitments", org.json.JSONArray(day.manualBlocks.take(12).map {
                    org.json.JSONObject().put("label", it.label.take(80)).put("startMinute", it.startMinute).put("endMinute", it.endMinute)
                }))
                AiActionResult(result.toString())
            }
            "get_availability" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val blocks = com.horivya.app.domain.AvailabilityLogic.dayBlocks(app.availability.allBlocks(), date)
                AiActionResult(org.json.JSONArray(blocks.take(25).map {
                    org.json.JSONObject().put("kind", it.kind).put("category", it.category).put("label", it.label)
                        .put("startMinute", it.startMinute).put("endMinute", it.endMinute)
                }).toString())
            }
            "find_available_slots" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val duration = request.args.getInt("durationMinutes").also { require(it in 5..1440) }
                val slots = computePlan(date, listOf("horivya-slot-probe" to duration),
                    request.args.optBoolean("afternoon"), false).items.filter { it.scheduled }
                AiActionResult(org.json.JSONArray(slots.map {
                    org.json.JSONObject().put("date", date.toString())
                        .put("startMinute", it.startMinute).put("endMinute", it.endMinute)
                }).toString())
            }
            "set_availability_block" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val start = AiDateParser.parseTime(request.args.getString("startTime"))
                val end = AiDateParser.parseTime(request.args.getString("endTime"))
                require(end.isAfter(start))
                val kind = request.args.getString("kind").lowercase(Locale.ROOT).also {
                    require(it in setOf(AvailabilityKinds.OCCUPIED, AvailabilityKinds.FREE, AvailabilityKinds.FLEXIBLE, AvailabilityKinds.PROTECTED))
                }
                val category = request.args.optString("category", "other").lowercase(Locale.ROOT)
                require(category in setOf("work", "study", "other", "day_off"))
                val block = AvailabilityBlockEntity(
                    date = date, weekday = date.dayOfWeek.value,
                    startMinute = start.hour * 60 + start.minute, endMinute = end.hour * 60 + end.minute,
                    kind = kind, category = category, label = request.args.optString("label").trim().take(120)
                )
                val id = app.availability.add(block)
                AiActionResult("AVAILABILITY_BLOCK_SET:$id:$date:$start:$end") { app.availability.delete(id) }
            }
            "set_recurring_availability_block" -> {
                val weekday = request.args.getInt("weekday").also { require(it in 1..7) }
                val start = AiDateParser.parseTime(request.args.getString("startTime"))
                val end = AiDateParser.parseTime(request.args.getString("endTime"))
                require(end.isAfter(start))
                val kind = request.args.getString("kind").lowercase(Locale.ROOT).also {
                    require(it in setOf(AvailabilityKinds.OCCUPIED, AvailabilityKinds.FREE, AvailabilityKinds.FLEXIBLE, AvailabilityKinds.PROTECTED))
                }
                val category = request.args.optString("category", "other").lowercase(Locale.ROOT)
                require(category in setOf("work", "study", "other", "day_off"))
                val block = AvailabilityBlockEntity(
                    weekday = weekday, startMinute = start.hour * 60 + start.minute,
                    endMinute = end.hour * 60 + end.minute, kind = kind, category = category,
                    label = request.args.optString("label").trim().take(120)
                )
                val id = app.availability.add(block)
                AiActionResult("AVAILABILITY_RECURRING_SET:$id:$weekday:$start:$end") { app.availability.delete(id) }
            }
            "search_tasks" -> {
                val matches = app.tasks.search(request.args.getString("query")).first().take(8)
                AiActionResult(org.json.JSONArray(matches.map { row -> org.json.JSONObject()
                    .put("id", row.task.id).put("title", row.task.title.take(100)).put("date", row.task.dueDate?.toString()) }).toString())
            }
            "list_shopping_lists" -> AiActionResult(org.json.JSONArray(app.shopping.getLists().take(20).map {
                org.json.JSONObject().put("id", it.id).put("name", it.name.take(100))
            }).toString())
            "shopping_summary" -> AiActionResult(org.json.JSONArray(app.shopping.getLists().take(20).map { list ->
                org.json.JSONObject().put("id", list.id).put("name", list.name.take(100)).put("items", org.json.JSONArray(
                    app.shopping.getItems(list.id).filterNot { it.checked }.take(50).map { item ->
                        org.json.JSONObject().put("id", item.id).put("name", item.name.take(100)).put("quantity", item.quantity)
                    }
                ))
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
                val equivalent = app.tasks.search(title).first().firstOrNull { row ->
                    val task = row.task
                    task.deletedAt == null && task.title.trim().equals(title, ignoreCase = true) &&
                        task.dueDate == schedule.date && task.dueTime == schedule.start
                }
                if (equivalent != null) {
                    return AiActionResult("TASK_ALREADY_EXISTS:${equivalent.task.id}:${equivalent.task.title}:${equivalent.task.dueDate ?: ""}:${equivalent.task.dueTime ?: ""}")
                }
                val priority = request.args.optInt("priority", 0).also { require(it in 0..3) }
                val reminder = if (request.args.has("reminderMinutesBefore")) request.args.getInt("reminderMinutesBefore").also {
                    require(it in 0..10080 && schedule.date != null && schedule.start != null)
                } else null
                val id = app.tasks.create(TaskDraft(title = title, notes = request.args.optString("notes"), reminderOffsets = listOfNotNull(reminder), dueDate = schedule.date, dueTime = schedule.start, priority = priority, estimatedMinutes = schedule.minutes))
                val saved = app.tasks.get(id) ?: error("ACTION_FAILED")
                AiActionResult("TASK_CREATED:$id:${saved.title}:${saved.dueDate ?: ""}:${saved.dueTime ?: ""}:${saved.estimatedMinutes ?: ""}") {
                    require(app.tasks.get(id) == saved) { "TASK_CHANGED" }
                    app.tasks.moveToTrash(listOf(id))
                }
            }
            "complete_task" -> {
                val id = request.args.optLong("taskId").also { require(it > 0) }
                val task = task()
                val undo = app.tasks.complete(id) ?: error("TASK_ALREADY_DONE")
                AiActionResult("TASK_COMPLETED:${task.title}") { app.tasks.undoCompletion(undo) }
            }
            "add_shopping_item" -> {
                val listId = request.args.optLong("listId").also { require(it > 0) }
                require(app.shopping.getList(listId) != null)
                val name = request.args.optString("name").trim().take(120).also { require(it.isNotBlank()) }
                val quantity = request.args.optString("quantity").trim().take(40)
                val result = app.shopping.addItem(listId, ItemInput(name, quantity), allowDuplicate = false)
                when (result) {
                    is com.horivya.app.data.repo.AddItemResult.Added -> {
                        val added = app.shopping.getItems(listId).single { it.id == result.id }
                        AiActionResult("SHOPPING_ADDED:$name") {
                            require(app.shopping.getItems(listId).firstOrNull { it.id == added.id } == added) { "ITEM_CHANGED" }
                            app.shopping.deleteItem(added)
                        }
                    }
                    is com.horivya.app.data.repo.AddItemResult.AlreadyOnList -> AiActionResult("SHOPPING_NOT_CHANGED")
                    else -> error("LIST_NOT_FOUND")
                }
            }
            "add_shopping_items" -> app.database.withTransaction {
                val resolved = prepare(request)
                val lists = app.shopping.getLists()
                val existing = resolved.args.optLong("listId").takeIf { it > 0 }?.let { app.shopping.getList(it) }
                    ?: lists.firstOrNull { it.name.equals(resolved.args.optString("title"), ignoreCase = true) }
                val listId = existing?.id ?: app.shopping.createList(resolved.args.getString("title"))
                val created = if (existing == null) requireNotNull(app.shopping.getList(listId)) else null
                val undone = mutableListOf<suspend () -> Unit>()
                val messages = mutableListOf<String>()
                if (created != null) messages += "LIST_CREATED:$listId:${created.name}"
                val items = resolved.args.getJSONArray("items")
                for (i in 0 until items.length()) {
                    val item = items.getJSONObject(i)
                    val args = org.json.JSONObject().put("listId", listId).put("name", item.getString("name"))
                    if (item.has("quantity")) args.put("quantity", item.getString("quantity"))
                    val result = executeInternal(AiActionRequest("add_shopping_item", args))
                    messages += result.message
                    result.undo?.let { undone += it }
                }
                AiActionResult(messages.joinToString("\n")) {
                    app.database.withTransaction {
                        if (created != null) require(app.shopping.getList(listId) == created) { "LIST_CHANGED" }
                        undone.asReversed().forEach { it() }
                        if (created != null) {
                            require(app.shopping.getItems(listId).isEmpty()) { "LIST_CHANGED" }
                            app.shopping.deleteList(listId)
                        }
                    }
                }
            }
            "plan_tasks" -> {
                val days = request.args.optInt("days", 1).coerceIn(1, 31)
                val start = request.args.optString("date").ifBlank { null }?.let(AiDateParser::parse) ?: LocalDate.now()
                val horizon = when { days <= 1 -> PlanningHorizon.DAY; days <= 7 -> PlanningHorizon.WEEK; else -> PlanningHorizon.MONTH }
                val result = LocalPlanningGateway().preview(app.planningRequest(start, horizon))
                AiActionResult(org.json.JSONObject().put("capacityMinutes", result.capacityMinutes)
                    .put("unplannedCount", result.unplanned.size)
                    .put("preview", org.json.JSONArray(result.blocks.take(16).map {
                        org.json.JSONObject().put("taskId", it.taskId).put("date", it.date.toString())
                            .put("startMinute", it.startMinute).put("endMinute", it.endMinute)
                    })).toString())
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

    private fun plannableCreate(request: AiActionRequest): Boolean =
        request.args.optString("startTime").isBlank() && request.args.optString("endTime").isBlank() &&
            request.args.optString("dueDate").isNotBlank()

    private fun parseBatchItems(args: org.json.JSONObject, defaultMinutes: Int): List<Pair<String, Int>> {
        val tasks = args.getJSONArray("tasks")
        return (0 until tasks.length()).map { i ->
            val item = tasks.getJSONObject(i)
            item.optString("title").trim() to item.optInt("estimatedMinutes", defaultMinutes)
        }
    }

    private data class ComputedPlan(val items: List<PlanItemPreview>, val breakMinutes: Int)

    /** Runs the offline planner over real availability. Writes nothing; duplicates are flagged, never planned. */
    private suspend fun computePlan(
        date: LocalDate, raw: List<Pair<String, Int>>, afternoon: Boolean, morning: Boolean
    ): ComputedPlan {
        val base = app.planningRequest(date, PlanningHorizon.DAY)
        val aiSettings = app.settings.current()
        var preferences = base.preferences.copy(minimumBreakMinutes = aiSettings.aiBreakMinutes)
        val protected = buildList {
            if (aiSettings.aiProtectedStart > aiSettings.aiProtectedEnd) {
                add(ManualPlanBlock("ai-protected-start", date, aiSettings.aiProtectedStart, 1440, "Horivya protected hours"))
                add(ManualPlanBlock("ai-protected-end", date, 0, aiSettings.aiProtectedEnd, "Horivya protected hours"))
            } else if (aiSettings.aiProtectedStart < aiSettings.aiProtectedEnd) {
                add(ManualPlanBlock("ai-protected", date, aiSettings.aiProtectedStart, aiSettings.aiProtectedEnd, "Horivya protected hours"))
            }
        }
        // Existing scheduled tasks are commitments, not movable deadline-only tasks.
        val fixed = base.tasks.filter { it.dueDate == date && it.dueTime != null }
        val fixedBlocks = fixed.flatMap { task ->
            val start = requireNotNull(task.dueTime).toSecondOfDay() / 60
            val end = start + task.durationMinutes
            buildList {
                add(ManualPlanBlock("task-${task.id}", date, (start - preferences.minimumBreakMinutes).coerceAtLeast(0),
                    (end + preferences.minimumBreakMinutes).coerceAtMost(1440), task.title))
            }
        }
        val baseWithProtected = base.copy(tasks = base.tasks - fixed.toSet(), manualBlocks = base.manualBlocks + protected + fixedBlocks)
        if (afternoon) preferences = preferences.copy(
            preferredStartMinute = maxOf(preferences.preferredStartMinute, RequestedSchedule.AFTERNOON_START_MINUTE)
        )
        if (morning) preferences = preferences.copy(preferredEndMinute = minOf(preferences.preferredEndMinute, 12 * 60))
        val existing = baseWithProtected.tasks.filter { it.dueDate == date }
            .map { it.title.trim().lowercase(Locale.ROOT) }.toSet()
        val seen = mutableSetOf<String>()
        val decorated = raw.map { (title, minutes) ->
            val item = PlanItemPreview(title.trim(), minutes.coerceIn(5, 1440))
            val key = item.title.lowercase(Locale.ROOT)
            item.copy(date = date, duplicate = key in existing || !seen.add(key))
        }
        val fresh = decorated.filter { !it.duplicate }
        // Negative placeholder ids keep the user's order: the planner tries earlier items first.
        val pseudo = fresh.mapIndexed { i, item ->
            PlanningTask(
                id = (i - fresh.size).toLong(), title = item.title, durationMinutes = item.minutes,
                dueDate = date, dueTime = null, priority = 0, splittable = false
            )
        }
        val result = OfflinePlanner.plan(baseWithProtected.copy(tasks = baseWithProtected.tasks + pseudo, preferences = preferences))
        val blocks = result.blocks.filter { it.taskId < 0 }.associateBy { it.taskId }
        var next = 0
        val all = decorated.map { item ->
            if (item.duplicate) item else {
                val block = blocks[(next - fresh.size).toLong()]
                next++
                if (block != null) item.copy(
                    date = block.date, startMinute = block.startMinute,
                    endMinute = block.endMinute, scheduled = true
                ) else item
            }
        }
        val ordered = all.sortedWith(
            compareBy<PlanItemPreview> { !it.scheduled }.thenBy { it.duplicate }
                .thenBy { it.startMinute ?: Int.MAX_VALUE }
        )
        return ComputedPlan(ordered, preferences.minimumBreakMinutes)
    }

    /** Creates every confirmed preview item once. Returns "TASKS_CREATED:n:skipped:unscheduled" plus one line per task. */
    private suspend fun commitPlan(request: AiActionRequest): AiActionResult {
        val targetDate = if (request.name == "create_tasks") {
            AiDateParser.parse(request.args.getString("date"))
        } else {
            requireNotNull(request.plan?.firstOrNull()?.date) { "INVALID_ACTION" }
        }
        val items = request.plan ?: computePlan(
            targetDate, parseBatchItems(request.args, app.settings.current().aiDefaultTaskMinutes),
            request.args.optBoolean("afternoon"), request.args.optBoolean("morning")
        ).items
        require(items.isNotEmpty() && items.all { it.title.isNotBlank() && it.minutes in 1..1440 }) { "INVALID_ACTION" }
        if (request.plan != null) {
            val current = replan(request, items).plan.orEmpty()
            require(items.filter { it.scheduled && !it.duplicate }.all { item ->
                current.any { fresh -> fresh.title == item.title && (fresh.duplicate ||
                    fresh.scheduled && fresh.date == item.date && fresh.startMinute == item.startMinute && fresh.minutes == item.minutes) }
            }) { "PLAN_CHANGED" }
        }
        var previousEnd = -1
        items.filter { it.scheduled && !it.duplicate }.sortedBy { it.startMinute ?: Int.MAX_VALUE }.forEach { item ->
            val start = requireNotNull(item.startMinute) { "INVALID_ACTION" }
            require(start in 0..1439 && start + item.minutes <= 1440 && start >= previousEnd) { "INVALID_ACTION" }
            previousEnd = start + item.minutes
        }
        val created = mutableListOf<TaskEntity>()
        val lines = mutableListOf<String>()
        var skipped = 0
        var unscheduled = 0
        for (item in items) {
            val itemDate = item.date ?: targetDate
            val already = !item.duplicate && app.tasks.search(item.title).first().any { row ->
                val task = row.task
                    task.deletedAt == null && task.dueDate == itemDate &&
                    task.title.trim().equals(item.title.trim(), ignoreCase = true)
            }
            if (item.duplicate || already) {
                skipped++
                continue
            }
            val startTime = if (item.scheduled && item.startMinute != null) {
                LocalTime.of(item.startMinute / 60, item.startMinute % 60)
            } else null
            if (startTime == null) unscheduled++
            val id = app.tasks.create(
                TaskDraft(
                    title = item.title, dueDate = itemDate, dueTime = startTime,
                    estimatedMinutes = item.minutes.coerceIn(1, 1440)
                )
            )
            val saved = requireNotNull(app.tasks.get(id))
            created += saved
            val safeTitle = saved.title.replace("|", "/").replace("\n", " ")
            val startText = startTime?.format(TIME_FORMAT).orEmpty()
            val endText = startTime?.plusMinutes((saved.estimatedMinutes ?: item.minutes).toLong())?.format(TIME_FORMAT).orEmpty()
            lines += "${saved.id}|$safeTitle|$startText|$endText|${saved.estimatedMinutes ?: item.minutes}"
        }
        val message = buildString {
            append("TASKS_CREATED:${created.size}:$skipped:$unscheduled")
            lines.forEach { append('\n'); append(it) }
        }
        return AiActionResult(message) {
            val unchanged = created.filter { app.tasks.get(it.id) == it }.map { it.id }
            require(unchanged.isNotEmpty() || created.isEmpty()) { "TASK_CHANGED" }
            if (unchanged.isNotEmpty()) app.tasks.moveToTrash(unchanged)
        }
    }

    companion object {
        const val DEFAULT_MINUTES = 45
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    }
}
