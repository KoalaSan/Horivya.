package com.horivya.app.ai

import org.json.JSONArray
import org.json.JSONObject

internal data class ToolSpec(
    val name: String,
    val description: String,
    val fields: Map<String, String> = emptyMap(),
    val required: Set<String> = emptySet(),
    val writes: Boolean = false
) {
    fun declaration() = JSONObject().put("name", name).put("description", description).apply {
        if (fields.isNotEmpty()) put("parameters", JSONObject().put("type", "OBJECT")
            .put("properties", JSONObject().apply { fields.forEach { (key, type) -> put(key, JSONObject().put("type", type)) } })
            .put("required", JSONArray(required.toList())))
    }

    fun valid(args: JSONObject): Boolean = required.all { args.has(it) } && args.keys().asSequence().all { key ->
        val value = args.opt(key)
        when (fields[key]) {
            "STRING" -> value is String && value.isNotBlank() && value.length <= 200
            "INTEGER" -> value is Int || value is Long
            else -> false
        }
    }
}

internal object ToolRegistry {
    private val id = mapOf("taskId" to "INTEGER")
    private val title = mapOf("title" to "STRING")
    private val duration = mapOf("estimatedMinutes" to "INTEGER")
    private val schedule = mapOf("dueDate" to "STRING", "startTime" to "STRING", "endTime" to "STRING")
    private val groups = linkedMapOf(
        "tasks" to listOf(
            ToolSpec("create_task", "Create one task. Include the requested ISO date, 24-hour start and end times.", title + schedule + duration + ("priority" to "INTEGER"), title.keys, true),
            ToolSpec("search_tasks", "Find tasks by part of their title.", mapOf("query" to "STRING"), setOf("query")),
            ToolSpec("get_task_details", "Read one task by local id.", id, id.keys),
            ToolSpec("complete_task", "Complete an existing task.", id, id.keys, true),
            ToolSpec("set_task_duration", "Change estimated minutes.", id + duration, id.keys + duration.keys, true),
            ToolSpec("reopen_task", "Reopen a completed task.", id, id.keys, true),
            ToolSpec("move_task", "Change scheduled date and optional time.", id + schedule.filterKeys { it != "endTime" }, id.keys + "dueDate", true),
            ToolSpec("create_subtask", "Add a subtask.", id + title, id.keys + title.keys, true),
            ToolSpec("set_task_priority", "Set priority from zero to three.", id + ("priority" to "INTEGER"), id.keys + "priority", true)
        ),
        "planning" to listOf(
            ToolSpec("plan_tasks", "Preview the local plan for a day, week or month.", mapOf("days" to "INTEGER")),
            ToolSpec("availability_summary", "Read local availability settings.")
        ),
        "routines" to listOf(ToolSpec("list_routines", "Read local routine names and ids.")),
        "shopping" to listOf(
            ToolSpec("list_shopping_lists", "Read shopping list names and ids."),
            ToolSpec("add_shopping_item", "Add a product to a shopping list.", mapOf("listId" to "INTEGER","name" to "STRING","quantity" to "STRING"), setOf("listId","name"), true)
        ),
        "stats" to listOf(ToolSpec("statistics", "Count pending and overdue tasks."), ToolSpec("gamification_stats", "Read verified base and bonus points."))
    )
    private val byName = groups.values.flatten().associateBy { it.name }
    fun get(name: String) = byName[name]

    fun relevant(text: String): List<ToolSpec> {
        val query = text.lowercase()
        val keywords = mapOf(
            "shopping" to listOf("compr", "supermerc", "leche", "pan ", "shop", "grocer", "milk", "bread"),
            "planning" to listOf("plan", "organiz", "horario", "hueco", "libre", "availab", "free time", "schedule"),
            "routines" to listOf("rutin", "routin", "habit"),
            "stats" to listOf("punto", "racha", "estad", "progreso", "point", "streak", "stat", "progress"),
            "tasks" to listOf("tarea", "task", "pendiente", "cumple", "birthday", "cita", "appoint", "priori", "duraci", "duration")
        )
        val selected = keywords.filterValues { words -> words.any { it in query } }.keys
        return (if (selected.isEmpty()) groups.getValue("tasks") else selected.flatMap(groups::getValue)).distinct()
    }
}
