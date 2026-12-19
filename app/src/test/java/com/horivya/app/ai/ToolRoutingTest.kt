package com.horivya.app.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class ToolRoutingTest {
    @Test fun mixedCreationGetsCompactToolsWithoutDroppingAvailabilityChanges() {
        val tools = ToolRegistry.relevant("Mañana tengo que comprar aguacate, queso y pan y estudiar inglés y matemáticas")
        assertTrue(tools.size <= 14)
        assertTrue(tools.any { it.name == "create_tasks" })
        assertTrue(tools.any { it.name == "add_shopping_item" })
        val changes = ToolRegistry.relevant("Mañana trabajo hasta las seis y tengo que estudiar y comprar pan")
        assertTrue(changes.any { it.name == "set_availability_block" })
    }
    @Test fun datedErrandsKeepSchedulingAndShoppingToolsTogether() {
        for (text in listOf("Mañana voy a entrenar y a comprar pan", "Tomorrow I train and buy bread")) {
            val names = ToolRegistry.relevant(text).map { it.name }
            assertTrue(text, "create_tasks" in names)
            assertTrue(text, "get_availability" in names)
            assertTrue(text, "add_shopping_item" in names)
        }
    }
    @Test fun toolIsAvailableForSixtyBilingualRequests() {
        val pairs = listOf(
            Triple("create_task", "Crea una tarea", "Create a task"),
            Triple("create_tasks", "Tengo deberes de tecnología informática y matemáticas, organízamelo para la tarde de mañana", "I have computer science and maths homework, organize it for tomorrow afternoon"),
            Triple("create_task", "Tengo deberes de tecnología informática y matemáticas, organízamelo para la tarde de mañana", "I have computer science and maths homework, organize it for tomorrow afternoon"),
            Triple("create_task", "Mañana tengo un cumpleaños", "I have a birthday tomorrow"),
            Triple("create_task", "Añade una cita a las cinco", "Add an appointment at five"),
            Triple("complete_task", "Completa la tarea 4", "Complete task 4"),
            Triple("reopen_task", "Reabre mi tarea de ayer", "Reopen my task from yesterday"),
            Triple("move_task", "Mueve la tarea al viernes", "Move the task to Friday"),
            Triple("rename_task", "Cambia el título de la tarea", "Rename the task"),
            Triple("trash_task", "Envía la tarea a la papelera", "Trash the task"),
            Triple("duplicate_task", "Duplica la tarea de hoy", "Duplicate today's task"),
            Triple("create_subtask", "Añade una subtarea", "Add a subtask"),
            Triple("set_task_priority", "Sube la prioridad", "Raise the priority"),
            Triple("set_task_duration", "La duración de la tarea es una hora", "Set task duration to one hour"),
            Triple("search_tasks", "Busca mi tarea de guitarra", "Find my guitar task"),
            Triple("get_task_details", "¿Cuándo vence esta tarea?", "When is this task due?"),
            Triple("plan_tasks", "Organiza mi semana", "Organize my week"),
            Triple("plan_tasks", "Planifica el mes", "Plan the month"),
            Triple("get_day", "Consulta mi agenda", "Check my calendar"),
            Triple("get_availability", "¿Tengo algún hueco mañana?", "Am I available tomorrow?"),
            Triple("find_available_slots", "¿Cuándo tengo libre mañana para estudiar una hora?", "When am I free tomorrow for one hour of study?"),
            Triple("set_availability_block", "Mañana trabajo de diez a seis", "I work tomorrow from ten to six"),
            Triple("set_recurring_availability_block", "Trabajo de lunes a viernes de diez a seis", "I work Monday to Friday from ten to six"),
            Triple("availability_summary", "¿Qué horario tengo?", "What is my schedule?"),
            Triple("list_routines", "Muestra mis rutinas", "Show my routines"),
            Triple("create_routine", "Crea una rutina de estudio", "Create a study routine"),
            Triple("complete_routine", "Completa la rutina de hoy", "Complete today's routine"),
            Triple("list_shopping_lists", "Mis listas de compras", "Show my shopping lists"),
            Triple("add_shopping_item", "Añade leche", "Add milk"),
            Triple("create_shopping_list", "Crea una lista de compras", "Create a shopping list"),
            Triple("check_item", "Marca el pan como comprado", "Mark bread as purchased"),
            Triple("list_items", "¿Qué falta por comprar?", "What groceries remain?"),
            Triple("shopping_summary", "Enséñame todas mis listas de la compra", "Show me all my shopping lists"),
            Triple("prepare_focus", "Prepara un Pomodoro", "Prepare a focus session"),
            Triple("focus_history", "Consulta mis sesiones de concentración", "Check focus history"),
            Triple("gamification_stats", "¿Cuántos puntos llevo?", "How many points do I have?")
        )
        for ((tool, es, en) in pairs) for (text in listOf(es, en)) {
            val names = ToolRegistry.relevant(text).map { it.name }
            assertTrue(text, tool in names)
            assertTrue(text, names.size == names.distinct().size)
        }
    }

    @Test fun lifeOverviewAndReportAreRouted() {
        for (text in listOf("Hazme un reporte de mi semana", "Give me a report of my month",
            "¿Qué tengo sin terminar?", "What do I have unfinished?",
            "¿Cuándo fue mi última copia en Drive?", "When was my last Drive backup?",
            "Organiza mi semana", "Organize my week")) {
            val names = ToolRegistry.relevant(text).map { it.name }
            assertTrue(text, "get_life_overview" in names)
            assertTrue(text, "get_report" in names)
        }
        // Read-only: neither tool writes, so neither needs confirmation.
        assertTrue(ToolRegistry.get("get_life_overview")?.writes == false)
        assertTrue(ToolRegistry.get("get_report")?.writes == false)
        // Schema only: org.json is stubbed in unit tests (returnDefaultValues),
        // so JSONObject.put() returns null there and valid() cannot be exercised.
        val report = ToolRegistry.get("get_report")!!
        assertTrue(report.fields["period"] == "STRING")
        assertTrue("period" in report.required)
    }

    @Test fun deleteAndRescheduleByNameAreRouted() {
        // Koala's examples: existing task referred to by name, by voice or text.
        for ((text, tool) in listOf(
            "Borra limpiar en casa" to "trash_task",
            "Delete cleaning at home" to "trash_task",
            "Limpiar en casa lo hago mañana" to "move_task",
            "Cleaning at home I'll do tomorrow" to "move_task",
            "Casa para la semana que viene" to "move_task",
            "Home for next week" to "move_task",
            "Reprograma limpiar en casa para el viernes" to "move_task",
            "Reschedule cleaning at home to Friday" to "move_task",
        )) {
            val names = ToolRegistry.relevant(text).map { it.name }
            assertTrue(text, tool in names)
            // Finding it by name first is part of the flow.
            assertTrue(text, "search_tasks" in names)
        }
        // Both write, so both go through the confirmation proposal and can be undone.
        assertTrue(ToolRegistry.get("trash_task")?.writes == true)
        assertTrue(ToolRegistry.get("move_task")?.writes == true)
    }

    @Test fun routineGuardToolsAreRoutedAndWrite() {
        for ((text, tool) in listOf(
            "Pausa la rutina de gimnasio" to "pause_routine",
            "Pause my gym routine" to "pause_routine",
            "Borra la rutina de gimnasio" to "delete_routine",
            "Salta limpiar en casa solo esta vez" to "skip_task_occurrence",
            "Skip cleaning at home just this once" to "skip_task_occurrence",
            "Pausa limpiar en casa" to "pause_task_series",
        )) {
            val names = ToolRegistry.relevant(text).map { it.name }
            assertTrue(text, tool in names)
        }
        // All four write, so all go through the reinforced confirmation and can be undone.
        for (tool in listOf("skip_task_occurrence", "pause_task_series", "pause_routine", "delete_routine")) {
            assertTrue(tool, ToolRegistry.get(tool)?.writes == true)
        }
    }
}
