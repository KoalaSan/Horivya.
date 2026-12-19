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
import com.horivya.app.domain.GroceryCategories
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
    val duplicate: Boolean = false,
    /** The user dropped this row from the preview: it is shown struck through and never created. */
    val excluded: Boolean = false,
    val priority: Int = 0,
    val notes: String = ""
)

data class AiActionRequest(
    val name: String,
    val args: org.json.JSONObject,
    /** Locally computed (and possibly user-edited) preview for task-creation plans; null = no preview. */
    val plan: List<PlanItemPreview>? = null,
    val breakMinutes: Int = 15,
    /** Internal compound request used to show one confirmation for mixed categories. */
    val children: List<AiActionRequest> = emptyList(),
    /** Locally computed guardrail warnings (AiRoutineGuard codes) shown in the confirmation. */
    val warning: String? = null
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
                    .put("duplicate", it.duplicate).put("excluded", it.excluded).put("scheduled", it.scheduled)
                    .put("priority", it.priority).put("notes", it.notes)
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
    suspend fun prepare(request: AiActionRequest): AiActionRequest = prepare(request, emptyList(), emptySet())

    /**
     * [extraOccupied] and [siblingTitles] carry what sibling actions of a compound plan already claim, so
     * children are planned seeing each other instead of all against the same database snapshot.
     */
    private suspend fun prepare(
        request: AiActionRequest,
        extraOccupied: List<ManualPlanBlock>,
        siblingTitles: Set<Pair<LocalDate, String>>
    ): AiActionRequest {
        if (request.name == "compound_actions") {
            // Fixed-time siblings claim their slots first, wherever they sit in the list; plannable
            // children are then prepared in order, each adding its blocks for the next ones.
            val occupied = (extraOccupied + request.children.flatMap { fixedSiblingBlocks(it) }).toMutableList()
            val titles = siblingTitles.toMutableSet()
            request.children.forEach { child ->
                fixedSiblingBlocks(child).forEach { titles += it.date to child.args.optString("title").trim().lowercase(Locale.ROOT) }
            }
            val prepared = request.children.map { child ->
                prepare(child, occupied, titles).also { done ->
                    done.plan.orEmpty().filter { !it.duplicate && !it.excluded }.forEach { item ->
                        val date = item.date ?: return@forEach
                        titles += date to item.title.trim().lowercase(Locale.ROOT)
                        if (item.scheduled && item.startMinute != null && item.endMinute != null) {
                            occupied += ManualPlanBlock(
                                "sibling-${item.title}", date, item.startMinute, item.endMinute, item.title
                            )
                        }
                    }
                }
            }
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
                    request.args.optBoolean("afternoon"), request.args.optBoolean("morning"),
                    extraOccupied, siblingTitles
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
                        date, listOf(PlanInput(
                            request.args.optString("title").trim(),
                            schedule.minutes ?: app.settings.current().aiDefaultTaskMinutes,
                            request.args.optInt("priority", 0).also { require(it in 0..3) },
                            request.args.optString("notes").take(2000)
                        )), false, false, extraOccupied, siblingTitles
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
            "trash_task", "move_task", "skip_task_occurrence", "pause_task_series" -> {
                val task = app.tasks.get(request.args.optLong("taskId"))?.takeIf { it.deletedAt == null }
                val codes = mutableListOf<String>()
                task?.recurrence?.let { codes += AiRoutineGuard.recurringCode(it) }
                if (request.name == "move_task" && task != null) {
                    clashWarning(task, request)?.let { codes += it }
                }
                if (codes.isEmpty()) request else request.copy(warning = codes.joinToString("\n"))
            }
            "pause_routine", "delete_routine" -> {
                val routine = app.routines.getRoutine(request.args.optLong("routineId"))
                if (routine == null) request
                else request.copy(warning = AiRoutineGuard.routineCode(routine.weekdays, routine.paused))
            }
            else -> request
        }
    }

    /**
     * When a reschedule lands on a routine or a fixed block, warn in the confirmation and
     * propose the next free start. Sources: routines that run that weekday at a set time,
     * occupied/protected availability, Google Calendar commitments and other timed tasks.
     */
    private suspend fun clashWarning(task: TaskEntity, request: AiActionRequest): String? {
        val schedule = runCatching {
            AiDateParser.schedule(request.args.getString("dueDate"), request.args.optString("startTime").ifBlank { null }, null, null)
        }.getOrNull() ?: return null
        val date = schedule.date ?: return null
        val start = schedule.start ?: task.dueTime ?: return null
        val duration = (task.estimatedMinutes ?: 30).coerceIn(5, 1440)
        val blocks = mutableListOf<AiRoutineGuard.Block>()
        app.routines.getRoutines().filter { !it.paused && it.timeMinutes != null &&
            it.weekdays and (1 shl (date.dayOfWeek.value - 1)) != 0
        }.forEach { blocks += AiRoutineGuard.Block(it.name, it.timeMinutes!!, it.timeMinutes + 30) }
        val day = app.planningRequest(date, PlanningHorizon.DAY)
        day.manualBlocks.filter { it.date == date }.forEach {
            blocks += AiRoutineGuard.Block(it.label, it.startMinute, it.endMinute)
        }
        com.horivya.app.domain.AvailabilityLogic.dayBlocks(day.availability, date)
            .filter { it.kind == AvailabilityKinds.OCCUPIED || it.kind == AvailabilityKinds.PROTECTED }
            .forEach { blocks += AiRoutineGuard.Block(it.label.ifBlank { it.category }, it.startMinute, it.endMinute) }
        day.tasks.filter { it.id != task.id && it.dueDate == date && it.dueTime != null }.forEach {
            val from = it.dueTime!!.hour * 60 + it.dueTime.minute
            blocks += AiRoutineGuard.Block(it.title, from, from + it.durationMinutes)
        }
        val clash = AiRoutineGuard.clash(start.hour * 60 + start.minute, duration, blocks) ?: return null
        return AiRoutineGuard.clashCode(clash)
    }

    /** Executes a confirmed request, using its edited preview when one is attached. */
    suspend fun executePrepared(request: AiActionRequest): Result<AiActionResult> =
        executePrepared(request, emptyList(), emptySet())

    private suspend fun executePrepared(
        request: AiActionRequest,
        extraOccupied: List<ManualPlanBlock>,
        siblingTitles: Set<Pair<LocalDate, String>>
    ): Result<AiActionResult> = runCatching {
        if (request.name == "compound_actions") return@runCatching executeCompound(request)
        require(ToolRegistry.get(request.name)?.valid(request.args) == true) { "INVALID_ACTION" }
        val effective = when {
            request.plan != null -> request
            request.name == "create_tasks" || (request.name == "create_task" && plannableCreate(request)) ->
                prepare(request, extraOccupied, siblingTitles)
            else -> request
        }
        executeInternal(effective, extraOccupied, siblingTitles)
    }

    /** Duration edits go back through availability, commitments and protected hours. */
    suspend fun replan(request: AiActionRequest, items: List<PlanItemPreview>): AiActionRequest =
        replan(request, items, emptyList(), emptySet())

    private suspend fun replan(
        request: AiActionRequest,
        items: List<PlanItemPreview>,
        extraOccupied: List<ManualPlanBlock>,
        siblingTitles: Set<Pair<LocalDate, String>>
    ): AiActionRequest {
        if (request.children.isNotEmpty()) {
            val occupied = (extraOccupied + request.children.flatMap { fixedSiblingBlocks(it) }).toMutableList()
            val titles = siblingTitles.toMutableSet()
            request.children.forEach { child ->
                fixedSiblingBlocks(child).forEach { titles += it.date to child.args.optString("title").trim().lowercase(Locale.ROOT) }
            }
            val children = request.children.map { child ->
                replan(child, items, occupied, titles).also { done ->
                    done.plan.orEmpty().filter { !it.duplicate && !it.excluded }.forEach { item ->
                        val date = item.date ?: return@forEach
                        titles += date to item.title.trim().lowercase(Locale.ROOT)
                        if (item.scheduled && item.startMinute != null && item.endMinute != null) {
                            occupied += ManualPlanBlock(
                                "sibling-${item.title}", date, item.startMinute, item.endMinute, item.title
                            )
                        }
                    }
                }
            }
            return request.copy(children = children, plan = children.flatMap { it.plan.orEmpty() }.takeIf { it.isNotEmpty() })
        }
        if (request.plan == null) return request
        // Only this child's own rows (same day, same titles) steer its replan; a compound
        // preview carries every sibling's rows, including same titles on other days.
        val ownTitles = request.plan.map { it.title.trim().lowercase(Locale.ROOT) }.toSet()
        val ownDates = request.plan.mapNotNull { it.date }.toSet()
        val scoped = items.filter {
            it.title.trim().lowercase(Locale.ROOT) in ownTitles &&
                (it.date == null || ownDates.isEmpty() || it.date in ownDates)
        }
        val excluded = scoped.filter { it.excluded }
            .map { it.copy(scheduled = false, startMinute = null, endMinute = null) }
        val excludedTitles = excluded.map { it.title.trim().lowercase(Locale.ROOT) }.toSet()
        val minutes = scoped.filter { !it.excluded }.associate { it.title to it.minutes }
        val args = org.json.JSONObject(request.args.toString())
        when (request.name) {
            "create_tasks" -> {
                val tasks = args.getJSONArray("tasks")
                val kept = org.json.JSONArray()
                for (i in 0 until tasks.length()) {
                    val task = tasks.getJSONObject(i)
                    if (task.getString("title").trim().lowercase(Locale.ROOT) in excludedTitles) continue
                    minutes[task.getString("title")]?.let { task.put("estimatedMinutes", it) }
                    kept.put(task)
                }
                // A row excluded in an earlier edit was dropped from args; including it
                // again must put it back, with its edited duration, priority and notes.
                val present = (0 until kept.length()).map {
                    kept.getJSONObject(it).getString("title").trim().lowercase(Locale.ROOT)
                }.toSet()
                scoped.filter {
                    !it.excluded && !it.duplicate &&
                        it.title.trim().lowercase(Locale.ROOT) !in present
                }.forEach { item ->
                    kept.put(
                        org.json.JSONObject().put("title", item.title)
                            .put("estimatedMinutes", item.minutes)
                            .put("priority", item.priority)
                            .put("notes", item.notes)
                    )
                }
                // Everything excluded: keep the rows visible as excluded, create nothing.
                if (kept.length() == 0) return request.copy(plan = excluded)
                args.put("tasks", kept)
            }
            "create_task" -> {
                if (args.getString("title").trim().lowercase(Locale.ROOT) in excludedTitles) {
                    return request.copy(plan = excluded)
                }
                minutes[args.getString("title")]?.let { args.put("estimatedMinutes", it) }
            }
        }
        val prepared = prepare(request.copy(args = args, plan = null), extraOccupied, siblingTitles)
        // Excluded rows ride along (unscheduled) so the user can bring them back; the planner
        // never saw them, so their time is genuinely free for the rest.
        return if (excluded.isEmpty()) prepared
        else prepared.copy(plan = prepared.plan.orEmpty() + excluded)
    }

    private suspend fun executeCompound(request: AiActionRequest): AiActionResult {
        require(request.children.isNotEmpty()) { "INVALID_ACTION" }
        val undone = mutableListOf<suspend () -> Unit>()
        val messages = mutableListOf<String>()
        try {
            val fixed = request.children.flatMap { fixedSiblingBlocks(it) }
            val fixedTitles = request.children.flatMap { child ->
                fixedSiblingBlocks(child).map { it.date to child.args.optString("title").trim().lowercase(Locale.ROOT) }
            }.toSet()
            request.children.forEach { child ->
                val edited = if (request.plan != null && child.plan != null) {
                    // Same title on two days is two rows: key edits by day + title, not title alone.
                    fun key(item: PlanItemPreview) =
                        (item.date?.toString() ?: "") + "|" + item.title.trim().lowercase(Locale.ROOT)
                    val byDayAndTitle = request.plan.associateBy(::key)
                    child.copy(plan = child.plan.map { byDayAndTitle[key(it)] ?: it })
                } else child
                // Earlier siblings are already in the database; fixed-time ones may not be yet,
                // so their slots are passed along for validation instead of being rediscovered.
                val result = executePrepared(edited, fixed, fixedTitles).getOrThrow()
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

    private suspend fun executeInternal(
        request: AiActionRequest,
        extraOccupied: List<ManualPlanBlock> = emptyList(),
        siblingTitles: Set<Pair<LocalDate, String>> = emptySet()
    ): AiActionResult {
        if (request.name == "create_tasks" || (request.name == "create_task" && request.plan != null)) {
            return commitPlan(request, extraOccupied, siblingTitles)
        }
        suspend fun task() = app.tasks.get(request.args.getLong("taskId"))
            ?.takeIf { it.deletedAt == null } ?: error("TASK_NOT_FOUND")
        return when (request.name) {
            "rename_task" -> {
                val old = task()
                app.tasks.rename(old.id, request.args.getString("title"))
                AiActionResult("TASK_RENAMED:${old.id}") { app.tasks.rename(old.id, old.title) }
            }
            "duplicate_task" -> {
                val copyId = requireNotNull(app.tasks.duplicate(task().id))
                AiActionResult("TASK_DUPLICATED:$copyId") { app.tasks.moveToTrash(listOf(copyId)) }
            }
            "trash_task" -> {
                val old = task()
                app.tasks.moveToTrash(listOf(old.id))
                AiActionResult("TASK_TRASHED:${old.id}:${old.title}") { app.tasks.restoreFromTrash(listOf(old.id)) }
            }
            "skip_task_occurrence" -> {
                val old = task()
                require(old.recurrence != null) { "NOT_RECURRING" }
                val undo = app.tasks.skipOccurrence(old.id) ?: error("ACTION_FAILED")
                AiActionResult("TASK_OCCURRENCE_SKIPPED:${old.id}:${old.title}") { app.tasks.undoCompletion(undo) }
            }
            "pause_task_series" -> {
                val old = task()
                require(old.recurrence != null) { "NOT_RECURRING" }
                val paused = request.args.getBoolean("paused")
                app.tasks.setSeriesPaused(old.id, paused)
                AiActionResult("TASK_SERIES_${if (paused) "PAUSED" else "RESUMED"}:${old.id}:${old.title}") {
                    app.tasks.setSeriesPaused(old.id, !paused)
                }
            }
            "pause_routine" -> {
                val routine = requireNotNull(app.routines.getRoutine(request.args.getLong("routineId"))) { "ROUTINE_NOT_FOUND" }
                val paused = request.args.getBoolean("paused")
                app.routines.setPaused(routine.id, paused)
                AiActionResult("ROUTINE_${if (paused) "PAUSED" else "RESUMED"}:${routine.id}:${routine.name}") {
                    app.routines.setPaused(routine.id, !paused)
                }
            }
            "delete_routine" -> {
                val routine = requireNotNull(app.routines.getRoutine(request.args.getLong("routineId"))) { "ROUTINE_NOT_FOUND" }
                val steps = app.routines.getSteps(routine.id)
                app.routines.delete(routine.id)
                AiActionResult("ROUTINE_DELETED:${routine.id}:${routine.name}") {
                    app.routines.create(com.horivya.app.data.repo.RoutineDraft(
                        name = routine.name, emoji = routine.emoji, color = routine.color,
                        weekdays = routine.weekdays, timeMinutes = routine.timeMinutes,
                        steps = steps.map { com.horivya.app.data.repo.StepDraft(title = it.title) },
                    ))
                }
            }
            "create_routine" -> {
                val days = request.args.getInt("weekdays").also { require(it in 1..127) }
                val step = com.horivya.app.data.repo.StepDraft(title = request.args.getString("step"))
                val draft = com.horivya.app.data.repo.RoutineDraft(request.args.getString("title"), weekdays = days, steps = listOf(step))
                val routineId = app.routines.create(draft)
                AiActionResult("ROUTINE_CREATED:$routineId") { app.routines.delete(routineId) }
            }
            "complete_routine" -> {
                val date = AiDateParser.parse(request.args.getString("date"))
                val routine = requireNotNull(app.routines.getRoutine(request.args.getLong("routineId")))
                require(!date.isAfter(LocalDate.now()) && routine.weekdays and (1 shl (date.dayOfWeek.value - 1)) != 0)
                require(app.routines.getSteps(routine.id).isNotEmpty())
                app.routines.checkAll(routine.id, date)
                AiActionResult("ROUTINE_COMPLETED:${routine.id}:$date") { app.routines.resetDay(routine.id, date) }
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
                    AiActionResult("ITEM_CHECKED:${item.id}") { app.shopping.setChecked(item.id, item.checked) }
                } else AiActionResult(org.json.JSONArray(items.take(20).map {
                    org.json.JSONObject().put("id", it.id).put("name", it.name.take(80)).put("quantity", it.quantity).put("checked", it.checked).put("category", it.category)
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
                        .put("unfinished", it.unfinished)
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
                val slots = computePlan(date, listOf(PlanInput("horivya-slot-probe", duration)),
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
                    .put("id", row.task.id).put("title", row.task.title.take(100)).put("date", row.task.dueDate?.toString())
                        .put("time", row.task.dueTime?.toString()).put("completed", row.task.isCompleted)
                        .put("unfinished", com.horivya.app.domain.UnfinishedTask.isUnfinished(row.task))
                        .put("recurring", row.task.recurrence?.let { rule -> org.json.JSONObject()
                            .put("frequency", rule.frequency.name).put("interval", rule.interval)
                            .put("weekdays", rule.weekdays).put("paused", rule.paused) }) }).toString())
            }
            "list_shopping_lists" -> AiActionResult(org.json.JSONArray(app.shopping.getLists().take(20).map {
                org.json.JSONObject().put("id", it.id).put("name", it.name.take(100))
            }).toString())
            "shopping_summary" -> AiActionResult(org.json.JSONArray(app.shopping.getLists().take(20).map { list ->
                org.json.JSONObject().put("id", list.id).put("name", list.name.take(100)).put("items", org.json.JSONArray(
                    app.shopping.getItems(list.id).filterNot { it.checked }.take(50).map { item ->
                        org.json.JSONObject().put("id", item.id).put("name", item.name.take(100)).put("quantity", item.quantity).put("category", item.category)
                    }
                ))
            }).toString())
            "move_task" -> {
                val old = task()
                val schedule = AiDateParser.schedule(request.args.getString("dueDate"), request.args.optString("startTime").ifBlank { null }, null, null)
                app.tasks.setDueDate(listOf(old.id), schedule.date, schedule.start)
                AiActionResult("TASK_MOVED:${old.id}:${old.title}:${schedule.date}:${schedule.start ?: old.dueTime ?: ""}") {
                    app.tasks.setDueDate(listOf(old.id), old.dueDate, old.dueTime, keepTime = false)
                }
            }
            "reopen_task" -> {
                val old = task()
                require(old.isCompleted)
                app.tasks.reopen(old.id)
                AiActionResult("TASK_REOPENED:${old.id}") { app.tasks.complete(old.id) }
            }
            "set_task_priority" -> {
                val old = task()
                val priority = request.args.getInt("priority").also { require(it in 0..3) }
                app.tasks.setPriority(listOf(old.id), priority)
                AiActionResult("TASK_PRIORITY:${old.id}:$priority") { app.tasks.setPriority(listOf(old.id), old.priority) }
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
            "set_shopping_categories" -> {
                val listId = request.args.optLong("listId").also { require(it > 0) }
                require(app.shopping.getList(listId) != null)
                val existing = app.shopping.getItems(listId).associateBy { it.id }
                val items = request.args.getJSONArray("items")
                val changes = (0 until items.length()).map { i ->
                    val entry = items.getJSONObject(i)
                    val item = requireNotNull(existing[entry.optLong("itemId")]) { "ITEM_NOT_FOUND" }
                    val category = requireNotNull(shoppingCategory(entry.optString("category"))) { "INVALID_CATEGORY" }
                    item to category
                }
                changes.forEach { (item, category) ->
                    if (item.category != category) app.shopping.updateItem(item.copy(category = category))
                }
                AiActionResult("SHOPPING_CATEGORIES_SET:${changes.size}") {
                    changes.forEach { (item, _) ->
                        app.shopping.getItems(listId).firstOrNull { it.id == item.id }
                            ?.let { app.shopping.updateItem(it.copy(category = item.category)) }
                    }
                }
            }
            "add_shopping_item" -> {
                val listId = request.args.optLong("listId").also { require(it > 0) }
                require(app.shopping.getList(listId) != null)
                val name = request.args.optString("name").trim().take(120).also { require(it.isNotBlank()) }
                val quantity = request.args.optString("quantity").trim().take(40)
                val category = shoppingCategory(request.args.optString("category"))
                val result = app.shopping.addItem(listId, ItemInput(name, quantity), category = category, allowDuplicate = false)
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
                    if (item.has("category")) args.put("category", item.getString("category"))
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
                val base = app.planningRequest(start, horizon)
                val result = LocalPlanningGateway().preview(
                    base.copy(manualBlocks = base.manualBlocks + pastBlockToday(start))
                )
                AiActionResult(org.json.JSONObject().put("capacityMinutes", result.capacityMinutes)
                    .put("unplannedCount", result.unplanned.size)
                    .put("preview", org.json.JSONArray(result.blocks.take(16).map {
                        org.json.JSONObject().put("taskId", it.taskId).put("date", it.date.toString())
                            .put("startMinute", it.startMinute).put("endMinute", it.endMinute)
                    })).toString())
            }
            "list_routines" -> AiActionResult(org.json.JSONArray(app.routines.getRoutines().take(20).map {
                org.json.JSONObject().put("id", it.id).put("name", it.name.take(100))
                    .put("weekdays", it.weekdays).put("timeMinutes", it.timeMinutes).put("paused", it.paused)
            }).toString())
            "availability_summary" -> AiActionResult("AVAILABILITY:${app.availability.allBlocks().size}:${app.availability.preferences().minimumBreakMinutes}")
            "statistics" -> AiActionResult("STATISTICS:${app.tasks.observeOpenCount().first()}:${app.tasks.observeOverdueCount(LocalDate.now()).first()}")
            "get_task_details" -> {
                val task = app.tasks.get(request.args.optLong("taskId").also { require(it > 0) }) ?: error("TASK_NOT_FOUND")
                AiActionResult(org.json.JSONObject().put("id", task.id).put("title", task.title.take(100))
                    .put("date", task.dueDate?.toString()).put("time", task.dueTime?.toString())
                    .put("estimatedMinutes", task.estimatedMinutes).put("priority", task.priority)
                    .put("completed", task.isCompleted)
                    .put("unfinished", com.horivya.app.domain.UnfinishedTask.isUnfinished(task))
                    .put("recurring", task.recurrence?.let { rule -> org.json.JSONObject()
                        .put("frequency", rule.frequency.name).put("interval", rule.interval)
                        .put("weekdays", rule.weekdays).put("paused", rule.paused) }).toString())
            }
            "set_task_duration" -> {
                val id = request.args.optLong("taskId").also { require(it > 0) }
                val minutes = request.args.optInt("estimatedMinutes").also { require(it in 1..1440) }
                val before = requireNotNull(app.tasks.get(id))
                app.tasks.setEstimatedMinutes(id, minutes)
                AiActionResult("TASK_DURATION_SET:$id:$minutes") { app.tasks.setEstimatedMinutes(id, before.estimatedMinutes) }
            }
            "gamification_stats" -> {
                val events = app.gamification.observeAll().first()
                AiActionResult("GAMIFICATION:${events.sumOf { it.basePoints }}:${events.sumOf { it.bonusPoints }}:${events.sumOf { it.basePoints + it.bonusPoints }}")
            }
            "get_life_overview" -> AiActionResult(lifeOverview().toString())
            "get_report" -> {
                val period = when (request.args.getString("period").lowercase(Locale.ROOT)) {
                    "week", "semana" -> com.horivya.app.ui.settings.ReportPeriod.WEEK
                    "month", "mes" -> com.horivya.app.ui.settings.ReportPeriod.MONTH
                    else -> error("INVALID_PERIOD")
                }
                AiActionResult(reportJson(period).toString())
            }
            else -> error("UNKNOWN_ACTION")
        }
    }

    /**
     * Bounded, read-only snapshot for organizing/reporting. Titles and names are capped and
     * notes, Google event descriptions/locations/accounts, API keys and tokens never leave
     * the device through here; backup/Drive and sync expose dates and state only.
     */
    private suspend fun lifeOverview(): org.json.JSONObject {
        val today = com.horivya.app.domain.LogicalDay.today()
        val zone = java.time.ZoneId.systemDefault()
        val settings = app.settings.current()
        val open = app.tasks.observeOpenRows().first().map { it.task }
        val week = report(period = com.horivya.app.ui.settings.ReportPeriod.WEEK)
        fun taskJson(task: TaskEntity) = org.json.JSONObject()
            .put("id", task.id).put("title", task.title.take(100))
            .put("date", task.dueDate?.toString()).put("time", task.dueTime?.toString())
            .put("priority", task.priority)
            .put("unfinished", com.horivya.app.domain.UnfinishedTask.isUnfinished(task))
        fun taskArray(tasks: List<TaskEntity>, cap: Int) =
            org.json.JSONArray(tasks.take(cap).map(::taskJson))
        val overdue = open.filter { it.dueDate?.isBefore(today) == true }.sortedBy { it.dueDate }
        val unfinished = open.filter { com.horivya.app.domain.UnfinishedTask.isUnfinished(it) }
        val routines = app.routines.getRoutines()
        val progressToday = app.routines.observeProgressBetween(today, today).first()
            .associate { it.routineId to it.done }
        val shoppingLists = app.shopping.observeLists().first()
        val shoppingItems = app.shopping.getLists().flatMap { list ->
            app.shopping.getItems(list.id).filterNot { it.checked }
                .map { org.json.JSONObject().put("name", it.name.take(80)).put("quantity", it.quantity.take(40)).put("list", list.name.take(60)) }
        }
        val focus = app.focusRepository.observeAllSessions().first()
        val weekAgo = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val recentFocus = focus.filter { it.startedAt >= weekAgo }
        val points = app.gamification.observeAll().first()
        val totalPoints = points.sumOf { it.basePoints + it.bonusPoints }
        val bonusPoints = points.sumOf { it.bonusPoints }
        val recordDay = points.groupBy {
            com.horivya.app.domain.LogicalDay.dateAt(
                java.time.Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDateTime()
            )
        }.values.maxOfOrNull { day -> day.sumOf { it.basePoints + it.bonusPoints } } ?: 0
        val prefs = app.availability.preferences()
        val blocks = app.availability.allBlocks().filter { block ->
            block.date?.let { !it.isBefore(today) && it.isBefore(today.plusDays(7)) } ?: true
        }
        val google = app.googleCalendar
        val calendars = runCatching { google.calendars() }.getOrDefault(emptyList())
        val events = runCatching { google.events(today, today.plusDays(7)) }.getOrDefault(emptyList())
        val drive = runCatching { app.driveBackup.state() }.getOrNull()
        fun dateOf(millis: Long): String? = millis.takeIf { it > 0 }
            ?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toString() }
        return org.json.JSONObject()
            .put("today", today.toString())
            .put("profile", org.json.JSONObject()
                .put("name", settings.userName.take(40))
                .put("goals", settings.personalGoals.take(300))
                .put("focusMinutesPreference", settings.focusMinutes)
                .put("defaultTaskMinutes", settings.aiDefaultTaskMinutes)
                .put("breakMinutes", settings.aiBreakMinutes)
                .put("protectedStartMinute", settings.aiProtectedStart)
                .put("protectedEndMinute", settings.aiProtectedEnd))
            .put("tasks", org.json.JSONObject()
                .put("open", open.size).put("overdueCount", overdue.size)
                .put("unfinishedCount", unfinished.size)
                .put("overdue", taskArray(overdue, 8))
                .put("unfinished", taskArray(unfinished, 8))
                .put("today", taskArray(open.filter { it.dueDate == today }, 10))
                .put("next7Days", taskArray(
                    open.filter { it.dueDate?.let { d -> d.isAfter(today) && d.isBefore(today.plusDays(8)) } == true }
                        .sortedBy { it.dueDate }, 10)))
            .put("routines", org.json.JSONArray(routines.take(10).map { routine ->
                org.json.JSONObject().put("id", routine.id).put("name", routine.name.take(80))
                    .put("weekdaysMask", routine.weekdays).put("timeMinutes", routine.timeMinutes)
                    .put("paused", routine.paused)
                    .put("stepsDoneToday", progressToday[routine.id] ?: 0)
            }))
            .put("shopping", org.json.JSONObject()
                .put("remaining", shoppingLists.sumOf { it.remaining })
                .put("total", shoppingLists.sumOf { it.total })
                .put("items", org.json.JSONArray(shoppingItems.take(20))))
            .put("focus", org.json.JSONObject()
                .put("last7DaysMinutes", recentFocus.sumOf { it.focusedSeconds }.coerceAtLeast(0) / 60)
                .put("last7DaysSessions", recentFocus.size)
                .put("last7DaysCompleted", recentFocus.count { it.completed })
                .put("recent", org.json.JSONArray(focus.take(5).map {
                    org.json.JSONObject().put("date", dateOf(it.startedAt))
                        .put("plannedMinutes", it.plannedMinutes)
                        .put("focusedMinutes", it.focusedSeconds.coerceAtLeast(0) / 60)
                        .put("completed", it.completed)
                })))
            .put("points", org.json.JSONObject()
                .put("total", totalPoints).put("bonus", bonusPoints)
                .put("thisWeek", week.points).put("weeklyGoal", week.weeklyGoal)
                .put("streakDays", week.streakDays).put("recordDay", recordDay)
                .put("achievements", org.json.JSONArray(buildList {
                    if (totalPoints > 0) add("first_points")
                    if (week.weeklyGoal > 0 && week.points >= week.weeklyGoal) add("week_goal")
                    if (bonusPoints > 0) add("focus_bonus")
                    if (recordDay > 0) add("record_day")
                    if (totalPoints >= 25) add("total_25")
                    if (recordDay >= 5) add("record_5")
                })))
            .put("availability", org.json.JSONObject()
                .put("preferredStartMinute", prefs.preferredStartMinute)
                .put("preferredEndMinute", prefs.preferredEndMinute)
                .put("minimumBreakMinutes", prefs.minimumBreakMinutes)
                .put("blocks", org.json.JSONArray(blocks.take(14).map {
                    org.json.JSONObject().put("kind", it.kind).put("category", it.category)
                        .put("label", it.label.take(60)).put("date", it.date?.toString())
                        .put("weekday", it.weekday).put("startMinute", it.startMinute)
                        .put("endMinute", it.endMinute)
                })))
            .put("googleCalendar", org.json.JSONObject()
                .put("connected", google.enabled)
                .put("hasReadPermission", google.hasPermission())
                .put("hasWritePermission", google.hasWritePermission())
                .put("autoSync", google.autoSync)
                .put("calendarsRead", calendars.count { it.selectedForRead })
                .put("calendarsTotal", calendars.size)
                .put("writeTarget", calendars.firstOrNull { it.isWriteTarget }?.name?.take(60))
                .put("lastSyncDate", dateOf(google.lastSyncAt))
                .put("lastSyncExported", google.lastSyncExported)
                .put("lastSyncRemoved", google.lastSyncRemoved)
                .put("lastSyncSkipped", google.lastSyncSkipped)
                .put("lastSyncHasError", google.lastSyncError != null)
                .put("eventsNext7Days", org.json.JSONArray(events.take(12).map {
                    org.json.JSONObject().put("title", it.title.take(80))
                        .put("date", it.date.toString()).put("allDay", it.allDay)
                        .put("startMinute", it.startMinute).put("endMinute", it.endMinute)
                        .put("calendar", it.calendarName.take(60))
                        .put("recurring", it.recurring).put("free", it.isFree)
                })))
            .put("backup", org.json.JSONObject()
                .put("autoFrequency", settings.backupAutoFrequency)
                .put("lastBackupDate", dateOf(settings.lastBackupAt))
                .put("driveFolderConfigured", drive?.configured == true)
                .put("driveFolderName", drive?.folderName?.take(60))
                .put("driveLastBackupDate", drive?.let { dateOf(it.lastBackupAt) })
                .put("drivePermissionLost", drive?.permissionLost == true)
                .put("driveHasError", drive?.lastError?.isNotEmpty() == true))
    }

    /** Same aggregation as the Reportes screen; no second, divergent calculation. */
    private suspend fun report(
        period: com.horivya.app.ui.settings.ReportPeriod
    ): com.horivya.app.ui.settings.LifeReport {
        val today = com.horivya.app.domain.LogicalDay.today()
        val zone = java.time.ZoneId.systemDefault()
        val settings = app.settings.current()
        val days = com.horivya.app.ui.settings.ReportsMath.daysFor(period, today, settings.weekStartsMonday)
        val routines = app.routines.observeRoutines().first()
        val stepCounts = app.routines.observeAllSteps().first().groupingBy { it.routineId }.eachCount()
        val progress = app.routines.observeProgressBetween(days.first(), days.last()).first()
        val shopping = app.shopping.observeLists().first()
        return com.horivya.app.ui.settings.ReportsMath.compute(
            period = period, today = today, weekStartsMonday = settings.weekStartsMonday, zone = zone,
            open = app.tasks.observeOpenRows().first().map { it.task },
            completed = app.tasks.observeCompleted(1000).first().map { it.task },
            listNames = app.tasks.observeLists().first().associate { it.id to it.name },
            points = app.gamification.observeAll().first(),
            focus = app.focusRepository.observeAllSessions().first(),
            routines = com.horivya.app.ui.settings.InsightsMath.routineWeek(
                routines, stepCounts, progress, days, today, zone
            ),
            shoppingRemaining = shopping.sumOf { it.remaining },
            shoppingTotal = shopping.sumOf { it.total },
        )
    }

    private suspend fun reportJson(
        period: com.horivya.app.ui.settings.ReportPeriod
    ): org.json.JSONObject {
        val r = report(period)
        return org.json.JSONObject()
            .put("period", period.name.lowercase(Locale.ROOT))
            .put("from", r.days.first().toString()).put("to", r.days.last().toString())
            .put("completed", r.completed).put("pending", r.pending)
            .put("overdue", r.overdue).put("unfinished", r.unfinished)
            .put("completionPercent", r.completionPercent)
            .put("points", r.points).put("weeklyGoal", r.weeklyGoal)
            .put("focusMinutes", r.focusMinutes).put("focusSessions", r.focusSessions)
            .put("routinesCompletedDays", r.routines.completedDays)
            .put("routinesScheduledDays", r.routines.scheduledDays)
            .put("shoppingRemaining", r.shoppingRemaining).put("shoppingTotal", r.shoppingTotal)
            .put("bestDay", r.bestDay?.toString()).put("bestDayCount", r.bestDayCount)
            .put("streakDays", r.streakDays)
            .put("loadPerDay", org.json.JSONArray(r.loadPerDay))
            .put("completedPerDay", org.json.JSONArray(r.completedPerDay))
            .put("topLists", org.json.JSONArray(r.topLists.map {
                org.json.JSONObject().put("name", it.first?.take(60)).put("open", it.second)
            }))
            .put("productiveWeekday", r.productiveWeekday?.name)
            .put("lateCompletions", r.lateCompletions)
            .put("overdueTitles", org.json.JSONArray(r.overdueTitles.map { it.take(100) }))
            .put("plan", org.json.JSONArray(r.plan.map {
                org.json.JSONObject().put("action", it.action.name.lowercase(Locale.ROOT))
                    .put("count", it.count).put("name", it.name?.take(60))
            }))
            .put("isEmpty", r.isEmpty)
    }

    private fun plannableCreate(request: AiActionRequest): Boolean =
        request.args.optString("startTime").isBlank() && request.args.optString("endTime").isBlank() &&
            request.args.optString("dueDate").isNotBlank()

    private data class PlanInput(val title: String, val minutes: Int, val priority: Int = 0, val notes: String = "")

    private fun parseBatchItems(args: org.json.JSONObject, defaultMinutes: Int): List<PlanInput> {
        val tasks = args.getJSONArray("tasks")
        return (0 until tasks.length()).map { i ->
            val item = tasks.getJSONObject(i)
            PlanInput(
                title = item.optString("title").trim(),
                minutes = item.optInt("estimatedMinutes", defaultMinutes),
                priority = item.optInt("priority", 0).also { require(it in 0..3) },
                notes = item.optString("notes").take(2000)
            )
        }
    }

    /**
     * Slots a sibling action claims at a fixed clock time (a timed create_task or move_task), so
     * plannable siblings are scheduled around them instead of on top of them.
     */
    private fun fixedSiblingBlocks(child: AiActionRequest): List<ManualPlanBlock> {
        if (child.name == "compound_actions") return child.children.flatMap { fixedSiblingBlocks(it) }
        if (child.name != "create_task" && child.name != "move_task") return emptyList()
        val schedule = runCatching {
            AiDateParser.schedule(
                child.args.optString("dueDate").ifBlank { null },
                child.args.optString("startTime").ifBlank { null },
                child.args.optString("endTime").ifBlank { null },
                if (child.args.isNull("estimatedMinutes")) null else child.args.getInt("estimatedMinutes")
            )
        }.getOrNull() ?: return emptyList()
        val date = schedule.date ?: return emptyList()
        val start = schedule.start ?: return emptyList()
        val startMinute = start.hour * 60 + start.minute
        val minutes = (schedule.minutes ?: DEFAULT_MINUTES).coerceIn(1, 1440)
        return listOf(ManualPlanBlock(
            "sibling-fixed-${child.args.optString("title")}", date,
            startMinute, (startMinute + minutes).coerceAtMost(1440),
            child.args.optString("title").ifBlank { "Horivya" }
        ))
    }

    /**
     * Today is already partly gone: nothing new may be planned before the current time.
     * Other days are untouched. Fixed blocks the user already has stay where they are.
     */
    private fun pastBlockToday(date: LocalDate): List<ManualPlanBlock> {
        if (date != LocalDate.now()) return emptyList()
        val now = LocalTime.now()
        val minute = (now.hour * 60 + now.minute + 1).coerceAtMost(1440)
        return if (minute <= 0) emptyList()
        else listOf(ManualPlanBlock("ai-past", date, 0, minute, "Horivya past"))
    }

    private data class ComputedPlan(val items: List<PlanItemPreview>, val breakMinutes: Int)

    /** Runs the offline planner over real availability. Writes nothing; duplicates are flagged, never planned. */
    private suspend fun computePlan(
        date: LocalDate, raw: List<PlanInput>, afternoon: Boolean, morning: Boolean,
        extraOccupied: List<ManualPlanBlock> = emptyList(),
        siblingTitles: Set<Pair<LocalDate, String>> = emptySet()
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
        val siblingBlocks = extraOccupied.filter { it.date == date }.map { block ->
            block.copy(
                startMinute = (block.startMinute - preferences.minimumBreakMinutes).coerceAtLeast(0),
                endMinute = (block.endMinute + preferences.minimumBreakMinutes).coerceAtMost(1440)
            )
        }
        val baseWithProtected = base.copy(
            tasks = base.tasks - fixed.toSet(),
            manualBlocks = base.manualBlocks + protected + fixedBlocks + siblingBlocks + pastBlockToday(date)
        )
        if (afternoon) preferences = preferences.copy(
            preferredStartMinute = maxOf(preferences.preferredStartMinute, RequestedSchedule.AFTERNOON_START_MINUTE)
        )
        if (morning) preferences = preferences.copy(preferredEndMinute = minOf(preferences.preferredEndMinute, 12 * 60))
        val existing = baseWithProtected.tasks.filter { it.dueDate == date }
            .map { it.title.trim().lowercase(Locale.ROOT) }.toSet()
        val seen = mutableSetOf<String>()
        val decorated = raw.map { input ->
            val item = PlanItemPreview(
                input.title.trim(), input.minutes.coerceIn(5, 1440),
                priority = input.priority, notes = input.notes
            )
            val key = item.title.lowercase(Locale.ROOT)
            item.copy(
                date = date,
                duplicate = key in existing || (date to key) in siblingTitles || !seen.add(key)
            )
        }
        val fresh = decorated.filter { !it.duplicate }
        // Negative placeholder ids keep the user's order: the planner tries earlier items first.
        val pseudo = fresh.mapIndexed { i, item ->
            PlanningTask(
                id = (i - fresh.size).toLong(), title = item.title, durationMinutes = item.minutes,
                dueDate = date, dueTime = null, priority = item.priority, splittable = false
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
    private suspend fun commitPlan(
        request: AiActionRequest,
        extraOccupied: List<ManualPlanBlock> = emptyList(),
        siblingTitles: Set<Pair<LocalDate, String>> = emptySet()
    ): AiActionResult {
        val targetDate = if (request.name == "create_tasks") {
            AiDateParser.parse(request.args.getString("date"))
        } else {
            requireNotNull(request.plan?.firstOrNull()?.date) { "INVALID_ACTION" }
        }
        val items = request.plan ?: computePlan(
            targetDate, parseBatchItems(request.args, app.settings.current().aiDefaultTaskMinutes),
            request.args.optBoolean("afternoon"), request.args.optBoolean("morning"),
            extraOccupied, siblingTitles
        ).items
        require(items.isNotEmpty() && items.all {
            it.title.isNotBlank() && it.minutes in 1..1440 && it.priority in 0..3
        }) { "INVALID_ACTION" }
        if (request.plan != null) {
            val current = replan(request, items, extraOccupied, siblingTitles).plan.orEmpty()
            require(items.filter { it.scheduled && !it.duplicate && !it.excluded }.all { item ->
                current.any { fresh -> fresh.title == item.title && (fresh.duplicate ||
                    fresh.scheduled && fresh.date == item.date && fresh.startMinute == item.startMinute &&
                    fresh.minutes == item.minutes && fresh.priority == item.priority && fresh.notes == item.notes) }
            }) { "PLAN_CHANGED" }
        }
        var previousDate: LocalDate? = null
        var previousEnd = -1
        items.filter { it.scheduled && !it.duplicate && !it.excluded }
            .sortedWith(compareBy<PlanItemPreview> { it.date }.thenBy { it.startMinute ?: Int.MAX_VALUE })
            .forEach { item ->
                if (item.date != previousDate) { previousDate = item.date; previousEnd = -1 }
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
            val already = !item.duplicate && !item.excluded && app.tasks.search(item.title).first().any { row ->
                val task = row.task
                    task.deletedAt == null && task.dueDate == itemDate &&
                    task.title.trim().equals(item.title.trim(), ignoreCase = true)
            }
            if (item.excluded || item.duplicate || already) {
                skipped++
                continue
            }
            val startTime = if (item.scheduled && item.startMinute != null) {
                LocalTime.of(item.startMinute / 60, item.startMinute % 60)
            } else null
            if (startTime == null) unscheduled++
            val id = app.tasks.create(
                TaskDraft(
                    title = item.title, notes = item.notes, dueDate = itemDate, dueTime = startTime,
                    priority = item.priority, estimatedMinutes = item.minutes.coerceIn(1, 1440)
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

/**
 * Normalises an AI-supplied aisle to the canonical [GroceryCategories] names persisted on the item
 * (the UI localises those). Spanish labels are accepted too; anything unknown returns null so the
 * repository falls back to the remembered/guessed category instead of storing free text.
 */
internal fun shoppingCategory(raw: String): String? {
    val value = raw.trim().lowercase(Locale.ROOT)
    if (value.isEmpty()) return null
    GroceryCategories.ordered.firstOrNull { it.lowercase(Locale.ROOT) == value }?.let { return it }
    return when (value) {
        "fruta", "fruta y verdura", "verdura", "verduras", "frescos", "produce" -> GroceryCategories.PRODUCE
        "panadería", "panaderia", "pan", "bollería", "bolleria" -> GroceryCategories.BAKERY
        "lácteos", "lacteos", "lácteos y huevos", "lacteos y huevos", "huevos", "quesos" -> GroceryCategories.DAIRY
        "carne", "carne y pescado", "pescado", "carnicería", "carniceria", "pescadería", "pescaderia" -> GroceryCategories.MEAT
        "despensa", "alimentación", "alimentacion", "conservas", "pasta y arroz" -> GroceryCategories.PANTRY
        "congelados", "congelado" -> GroceryCategories.FROZEN
        "bebidas", "bebida" -> GroceryCategories.DRINKS
        "aperitivos", "snacks", "dulces", "chucherías", "chucherias" -> GroceryCategories.SNACKS
        "hogar", "limpieza", "droguería", "drogueria" -> GroceryCategories.HOUSEHOLD
        "cuidado personal", "higiene", "perfumería", "perfumeria" -> GroceryCategories.PERSONAL
        "bebé y mascotas", "bebe y mascotas", "bebé", "bebe", "mascotas" -> GroceryCategories.BABY_PET
        "otros", "otro" -> GroceryCategories.OTHER
        else -> null
    }
}
