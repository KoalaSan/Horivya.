package com.horivya.app.ai

import org.json.JSONArray
import org.json.JSONObject

internal data class ToolSpec(
    val name: String,
    val description: String,
    val fields: Map<String, String> = emptyMap(),
    val required: Set<String> = emptySet(),
    val writes: Boolean = false,
    /** Item schema for an "ARRAY" field: item field name to JSON type (STRING/INTEGER/BOOLEAN). */
    val itemFields: Map<String, String> = emptyMap(),
    val itemRequired: Set<String> = emptySet()
) {
    fun declaration() = JSONObject().put("name", name).put("description", description).apply {
        if (fields.isNotEmpty()) put("parameters", JSONObject().put("type", "OBJECT")
            .put("properties", JSONObject().apply {
                fields.forEach { (key, type) ->
                    if (type == "ARRAY") put(key, JSONObject().put("type", "ARRAY")
                        .put("items", JSONObject().put("type", "OBJECT")
                            .put("properties", JSONObject().apply { itemFields.forEach { (k, t) -> put(k, JSONObject().put("type", t)) } })
                            .put("required", JSONArray(itemRequired.toList()))))
                    else put(key, JSONObject().put("type", type))
                }
            })
            .put("required", JSONArray(required.toList())))
    }

    private fun scalarValid(type: String?, value: Any?): Boolean = when (type) {
        "STRING" -> value is String && value.isNotBlank() && value.length <= 200
        "INTEGER" -> value is Int || value is Long
        "BOOLEAN" -> value is Boolean
        else -> false
    }

    fun valid(args: JSONObject): Boolean = required.all { args.has(it) } && args.keys().asSequence().all { key ->
        val value = args.opt(key)
        if (fields[key] == "ARRAY") {
            value is JSONArray && value.length() in 1..12 && (0 until value.length()).all { i ->
                val item = value.optJSONObject(i)
                item != null && itemRequired.all { item.has(it) } &&
                    item.keys().asSequence().all { scalarValid(itemFields[it], item.opt(it)) }
            }
        } else scalarValid(fields[key], value)
    }
}

internal object ToolRegistry {
    private val id = mapOf("taskId" to "INTEGER")
    private val title = mapOf("title" to "STRING")
    private val duration = mapOf("estimatedMinutes" to "INTEGER")
    private val schedule = mapOf("dueDate" to "STRING", "startTime" to "STRING", "endTime" to "STRING")
    private val groups = linkedMapOf(
        "tasks" to listOf(
            ToolSpec("create_task", "Create ONE task at an explicit date/time the user stated. Include the requested ISO date, 24-hour start and end times. This is the tool for any single activity or reminder with a stated clock time, even inside a request to organize several activities: emit it here with startTime (and endTime for a range) rather than as an item in create_tasks. To organize several items without fixed times, use create_tasks instead. An appointment the user already has is occupied time, not a new task.", title + schedule + duration + mapOf("priority" to "INTEGER", "reminderMinutesBefore" to "INTEGER", "notes" to "STRING"), title.keys, true),
            ToolSpec(
                "create_tasks",
                "Create AND schedule several new tasks in ONE call, only for items whose clock time the user did NOT state. Give the target ISO date and EVERY untimed item the user mentioned in tasks as {title, estimatedMinutes, priority?, notes?}; estimate minutes when the user gave none (homework/study usually 45), set priority 0-3 only when the user stated urgency/importance, and put details the user mentioned in notes. Do NOT invent clock times: the local planner assigns real times from availability with breaks. An activity or reminder with a user-stated clock time must be a separate create_task with that startTime (and endTime when the user gave a range) instead of an item here. An appointment the user already has is occupied time, not a new task. Set afternoon=true only when the user asks for the afternoon; afternoon plans start at 14:00 or later. The user reviews the whole plan once before anything is saved.",
                mapOf("date" to "STRING", "tasks" to "ARRAY", "afternoon" to "BOOLEAN", "morning" to "BOOLEAN"),
                setOf("date", "tasks"), true,
                itemFields = mapOf("title" to "STRING", "estimatedMinutes" to "INTEGER", "priority" to "INTEGER", "notes" to "STRING"),
                itemRequired = setOf("title")
            ),
            ToolSpec("search_tasks", "Find existing tasks by part of their title. ALWAYS call this first when the user refers to an existing task by name (delete, move, complete, rename...): search the distinctive words, then act on the returned id. If several similar tasks match, ask the user which one (title and date) instead of guessing; if none match, say so and never create a replacement.", mapOf("query" to "STRING"), setOf("query")),
            ToolSpec("get_task_details", "Read one task by local id.", id, id.keys),
            ToolSpec("complete_task", "Complete an existing task.", id, id.keys, true),
            ToolSpec("set_task_duration", "Change estimated minutes.", id + duration, id.keys + duration.keys, true),
            ToolSpec("reopen_task", "Reopen a completed task.", id, id.keys, true),
            ToolSpec("move_task", "Reschedule ONE existing task (found by search_tasks) to a new ISO date and optional time: this is the tool for \"X lo hago mañana\", \"X para la semana que viene\" or \"move X to Friday\" — never create a new task for that. Next week with no weekday named means next Monday. If the task is recurring, moving shifts only this occurrence and the series keeps its rhythm: say so. The confirmation warns locally if the new slot clashes with a routine or fixed block and proposes the next free start; mention that clash to the user.", id + schedule.filterKeys { it != "endTime" }, id.keys + "dueDate", true),
            ToolSpec("rename_task", "Rename one existing task.", id + title, id.keys + title.keys, true),
            ToolSpec("trash_task", "Delete ONE existing task (found by search_tasks) by moving it to the recoverable trash: this is the tool for \"borra X\" / \"delete X\". The user confirms the proposal first and can undo; never delete without that confirmation, and ask which one when several similar tasks match. WARNING: if search_tasks says the task is recurring, trash_task deletes the WHOLE series: tell the user it repeats (how often) and ask whether they want only this once (skip_task_occurrence), pausing the series (pause_task_series) or deleting it all; only call trash_task when they clearly chose deleting everything.", id, id.keys, true),
            ToolSpec("skip_task_occurrence", "Skip ONLY the next occurrence of a recurring task (found by search_tasks): the series keeps repeating afterwards. This is 'borra/salta solo esta vez' / 'skip just this once'. Confirmation first, undo available.", id, id.keys, true),
            ToolSpec("pause_task_series", "Pause or resume a recurring task series (found by search_tasks) without deleting it: paused=true stops it appearing/reminding until resumed. This is 'pausa X' for a repeating task. Confirmation first, undo available.", id + ("paused" to "BOOLEAN"), id.keys + "paused", true),
            ToolSpec("duplicate_task", "Duplicate one local task.", id, id.keys, true),
            ToolSpec("create_subtask", "Add a subtask.", id + title, id.keys + title.keys, true),
            ToolSpec("set_task_priority", "Set priority from zero to three.", id + ("priority" to "INTEGER"), id.keys + "priority", true)
        ),
        "planning" to listOf(
            ToolSpec("plan_tasks", "Preview the local plan for a day, week or month.", mapOf("days" to "INTEGER","date" to "STRING")),
            ToolSpec("get_day", "Read calendar commitments and tasks for one ISO date.", mapOf("date" to "STRING"), setOf("date")),
            ToolSpec("get_availability", "Read effective local availability blocks for one ISO date.", mapOf("date" to "STRING"), setOf("date")),
            ToolSpec("find_available_slots", "Find real free slots for a requested duration, excluding work, study and commitments.", mapOf("date" to "STRING", "durationMinutes" to "INTEGER", "afternoon" to "BOOLEAN"), setOf("date", "durationMinutes")),
            ToolSpec("set_availability_block", "Record a date-specific work, study, free or protected time block. The user must confirm this change.", mapOf("date" to "STRING", "startTime" to "STRING", "endTime" to "STRING", "kind" to "STRING", "category" to "STRING", "label" to "STRING"), setOf("date", "startTime", "endTime", "kind"), true),
            ToolSpec("set_recurring_availability_block", "Record a weekly recurring work, study, free or protected time block. The user must confirm this change.", mapOf("weekday" to "INTEGER", "startTime" to "STRING", "endTime" to "STRING", "kind" to "STRING", "category" to "STRING", "label" to "STRING"), setOf("weekday", "startTime", "endTime", "kind"), true),
            ToolSpec("availability_summary", "Read local availability settings.")
        ),
        "routines" to listOf(
            ToolSpec("list_routines", "Read local routines with id, name, weekday mask (Monday=1), time and paused state. Call this first when the user names a routine to pause or delete; if several match, ask which; routines are constant, so never delete one without clearly confirming it is the whole routine."),
            ToolSpec("create_routine", "Create a routine with one initial checklist step and ISO weekday mask (Monday=1).", title + mapOf("step" to "STRING","weekdays" to "INTEGER"), setOf("title","step","weekdays"), true),
            ToolSpec("complete_routine", "Complete all routine steps for one date.", mapOf("routineId" to "INTEGER","date" to "STRING"), setOf("routineId","date"), true),
            ToolSpec("pause_routine", "Pause or resume a whole routine (found by list_routines) without deleting it: paused=true stops it until resumed. This is 'pausa la rutina X'. Confirmation first, undo available.", mapOf("routineId" to "INTEGER","paused" to "BOOLEAN"), setOf("routineId","paused"), true),
            ToolSpec("delete_routine", "Delete a WHOLE routine and its steps (found by list_routines). Only when the user clearly wants the routine gone for good, not just paused or skipped today: say it repeats on its weekdays and confirm. Undo recreates it.", mapOf("routineId" to "INTEGER"), setOf("routineId"), true)
        ),
        "focus" to listOf(
            ToolSpec("search_tasks", "Find tasks by title.", mapOf("query" to "STRING"), setOf("query")),
            ToolSpec("prepare_focus", "Prepare a focus session for a task. User starts it on the preparation screen.", id, id.keys, true),
            ToolSpec("focus_history", "Read recent local focus session durations and completion.")
        ),
        "shopping" to listOf(
            ToolSpec("add_shopping_items", "Propose all shopping products in ONE call, including with a task plan. The local executor reuses the requested/only list or creates a list if none exists, only after confirmation. No list-creation call or invented listId is needed. Omit listId/title unless the user named a specific list. Put every product in items as {name, quantity?, category}; omit unknown quantities. Always set category to the supermarket aisle, exactly one of: Produce, Bakery, Dairy & eggs, Meat & fish, Pantry, Frozen, Drinks, Snacks, Household, Personal care, Baby & pet, Other.",
                mapOf("listId" to "INTEGER", "title" to "STRING", "items" to "ARRAY"), setOf("items"), true,
                itemFields = mapOf("name" to "STRING", "quantity" to "STRING", "category" to "STRING"), itemRequired = setOf("name")),
            ToolSpec("create_shopping_list", "Create an empty shopping list only when explicitly requested. To add products, use add_shopping_items, which handles a missing list in the same confirmation.", title, title.keys, true),
            ToolSpec("list_items", "Read shopping items and checked status.", mapOf("listId" to "INTEGER"), setOf("listId")),
            ToolSpec("check_item", "Mark an existing shopping item purchased.", mapOf("listId" to "INTEGER","itemId" to "INTEGER"), setOf("listId","itemId"), true),
            ToolSpec("list_shopping_lists", "Read shopping list names and ids."),
            ToolSpec("shopping_summary", "Read every shopping list and its unchecked items in one local result."),
            ToolSpec("set_shopping_categories", "Group existing shopping items by supermarket aisle: set the category of items already on a list (read list_items or shopping_summary first for item ids and current categories). Send every item that needs an aisle in ONE call as items {itemId, category}; category exactly one of: Produce, Bakery, Dairy & eggs, Meat & fish, Pantry, Frozen, Drinks, Snacks, Household, Personal care, Baby & pet, Other.",
                mapOf("listId" to "INTEGER", "items" to "ARRAY"), setOf("listId", "items"), true,
                itemFields = mapOf("itemId" to "INTEGER", "category" to "STRING"), itemRequired = setOf("itemId", "category")),
            ToolSpec("add_shopping_item", "Add a product to a shopping list. Always set category to the supermarket aisle, exactly one of: Produce, Bakery, Dairy & eggs, Meat & fish, Pantry, Frozen, Drinks, Snacks, Household, Personal care, Baby & pet, Other.", mapOf("listId" to "INTEGER","name" to "STRING","quantity" to "STRING","category" to "STRING"), setOf("listId","name"), true)
        ),
        "stats" to listOf(ToolSpec("statistics", "Count pending and overdue tasks."), ToolSpec("gamification_stats", "Read verified base and bonus points.")),
        "overview" to listOf(
            ToolSpec("get_life_overview", "Read a bounded snapshot of the user's whole Horivya life: open/overdue/unfinished/today/upcoming tasks (titles capped, no notes), routines, shopping remaining, focus/Pomodoro history summary, points/achievements/streak, goals/profile/availability and protected hours, Google Calendar events for the next 7 days (title/time/calendar only, no description, location or account) and sync status, and backup/Drive-folder status (dates and state only, never keys or tokens). Call this FIRST when organizing, reporting, or answering what is pending/unfinished, how the user is doing, or backup/sync questions."),
            ToolSpec("get_report", "Read the real week or month life report (same aggregation as the Reportes screen): completed/pending/overdue/unfinished, completion percent, points and weekly goal, focus minutes/sessions, routines done/scheduled, shopping remaining, best day, streak, load per day, top lists, productive weekday, late completions and the improvement plan. period must be week or month.", mapOf("period" to "STRING"), setOf("period"))
        )
    )
    private val byName = groups.values.flatten().associateBy { it.name }
    fun get(name: String) = byName[name]
    fun all(): List<ToolSpec> = byName.values.toList()

    fun relevant(text: String): List<ToolSpec> {
        val query = text.lowercase()
        val intentAnalysis = AiIntentClassifier.analyze(text)
        val keywords = mapOf(
            "focus" to listOf("focus","concentr","pomodoro"),
            "shopping" to listOf("compr", "supermerc", "leche", "pan ", "shop", "grocer", "milk", "bread"),
            "planning" to listOf("plan", "organiz", "horario", "hueco","agenda","calendar","compromiso", "libre", "availab", "free time", "schedule", "trabaj", "work", "estudi", "study"),
            "routines" to listOf("rutin", "routin", "habit", "pausa", "pause", "salta", "skip", "solo esta vez", "just this once", "cada semana", "every week", "recurrente", "recurring"),
            "stats" to listOf("punto", "racha", "estad", "progreso", "point", "streak", "stat", "progress"),
            "overview" to listOf("reporte", "report", "resumen", "overview", "sin terminar", "unfinished", "copia", "backup", "drive", "sincroniz", "sync", "objetivo", "goal", "mi vida", "my life", "cómo voy", "como voy", "how am i", "logro", "achievement"),
            "tasks" to listOf("tarea", "task", "pendiente", "cumple", "birthday", "cita", "appoint", "priori", "duraci", "duration", "deber", "homework", "estudi", "study", "examen", "exam", "borra", "elimina", "quita", "mueve", "reprograma", "pospone", "aplaza", "delete", "remove", "reschedule", "postpone", "lo hago", "semana que viene", "semana próxima", "semana proxima", "next week", "pausa", "pause", "salta", "skip", "solo esta vez", "just this once")
        )
        val selected = keywords.filterValues { words -> words.any { it in query } }.keys.toMutableSet()
        if (AiIntentClassifier.Kind.SHOPPING in intentAnalysis.kinds) selected += "shopping"
        // A dated errand, appointment or routine can require scheduling even without
        // words such as "task" or "plan" (for example training plus groceries).
        if (RequestedSchedule.expectedDate(text, java.time.LocalDate.now()) != null ||
            RequestedSchedule.hasExplicitTime(text) || RequestedSchedule.asksAfternoon(text) || RequestedSchedule.asksMorning(text) ||
            intentAnalysis.kinds.any { it in setOf(AiIntentClassifier.Kind.STUDY, AiIntentClassifier.Kind.CALENDAR, AiIntentClassifier.Kind.REMINDER) }) {
            selected += "planning"
        }
        // Organizing options are usually new work items: planning without tasks cannot create them.
        if ("planning" in selected) selected += "tasks"
        // Organizing or reporting must see the whole picture, not one silo.
        if ("planning" in selected || "stats" in selected) selected += "overview"
        val tools = (if (selected.isEmpty()) groups.getValue("tasks") else selected.flatMap(groups::getValue)).distinctBy { it.name }
        val changesExisting = listOf("cambia", "mueve", "elimina", "borra", "quita", "reprograma", "pospone", "aplaza", "lo hago", "semana que viene", "modifica", "completa", "reabre", "duplica", "horario", "trabaj", "libre", "disponib", "priori", "duraci", "pendiente", "mis tareas", "change", "move", "delete", "remove", "reschedule", "postpone", "next week", "pausa", "pause", "salta", "skip", "solo esta vez", "just this once", "update", "complete", "reopen", "duplicate", "work", "free", "availability", "existing", "my tasks").any { it in query }
        if (intentAnalysis.kinds.size < 2 || changesExisting) return tools
        val creationTools = setOf("create_task", "create_tasks", "search_tasks", "get_task_details", "get_day", "get_availability",
            "find_available_slots", "list_shopping_lists", "list_items", "shopping_summary", "add_shopping_item", "add_shopping_items",
            "create_routine", "list_routines", "prepare_focus", "focus_history", "statistics", "gamification_stats", "get_life_overview", "get_report")
        val explicitList = Regex("\\b(crea|create|nueva|new)\\b.{0,30}\\b(lista|list)\\b").containsMatchIn(query)
        return tools.filter { it.name in creationTools || explicitList && it.name == "create_shopping_list" }
    }
}
