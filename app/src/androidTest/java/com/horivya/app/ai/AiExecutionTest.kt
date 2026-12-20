package com.horivya.app.ai

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.horivya.app.HorivyaApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AiExecutionTest {
    @Test fun mixedMissingListAndStudyAreOneConfirmedRoomOperation() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val title = "Joint missing list audit"
        val prompt = "Mañana tengo que comprar aguacate, queso y pan y tengo que estudiar inglés y matemáticas"
        val date = LocalDate.now().plusDays(1).toString()
        val calls = listOf(
            GeminiFunctionCall("create_tasks", JSONObject().put("date", date).put("tasks", JSONArray(
                listOf("Joint audit shopping", "Joint audit English", "Joint audit Mathematics").map {
                    JSONObject().put("title", it).put("estimatedMinutes", 30)
                }))),
            GeminiFunctionCall("add_shopping_items", JSONObject().put("title", title).put("items", JSONArray(
                listOf("aguacate", "queso", "pan").map { JSONObject().put("name", it) })))
        )
        val provider = object : AiProvider {
            override suspend fun chat(model: String, language: String, messages: List<GeminiChatMessage>, protocol: List<JSONObject>,
                tools: JSONArray, outputLimit: Int, systemContext: String, onText: suspend (String) -> Unit): GeminiResult<GeminiTurn> {
                return GeminiResult.Ok(if (protocol.isEmpty()) GeminiTurn(calls, JSONArray(calls.map {
                    JSONObject().put("functionCall", JSONObject().put("name", it.name).put("args", it.args))
                })) else GeminiTurn(emptyList(), JSONArray()))
            }
        }
        val conversation = app.aiConversations.create("Joint audit")
        val turn = app.aiConversations.addMessage(conversation, "user", prompt)
        var confirmations = 0
        var outcome: AiActionResult? = null
        val createdIds = mutableListOf<Long>()
        try {
            val result = AiOrchestrator(provider).run("model", "es", listOf(GeminiChatMessage("user", prompt)), prompt, AiMode.BALANCED,
                {}, {}, { proposal ->
                    confirmations++
                    assertEquals(3, proposal.plan?.size)
                    assertFalse(app.shopping.getLists().any { it.name == title })
                    proposal
                }, { approved ->
                    app.aiConversations.recordAction(conversation, turn, approved.name, approved.journalPayload(),
                        execute = { executor.executePrepared(approved).getOrThrow() }, describe = { it }).also { outcome = it }
                }, prepare = { executor.prepare(it) })
            assertTrue(result is GeminiResult.Ok)
            assertEquals(1, confirmations)
            val list = app.shopping.getLists().single { it.name == title }
            assertEquals(3, app.shopping.getItems(list.id).size)
            createdIds += app.tasks.search("Joint audit").first().map { it.task.id }
            assertEquals(3, createdIds.size)
            requireNotNull(outcome?.undo).invoke()
            assertNull(app.shopping.getList(list.id))
            assertTrue(app.tasks.search("Joint audit").first().isEmpty())
        } finally {
            app.tasks.deleteForever(createdIds)
            app.shopping.getLists().filter { it.name == title }.forEach { app.shopping.deleteList(it.id) }
            app.aiConversations.observeConversations().first().firstOrNull { it.id == conversation }?.let { app.aiConversations.delete(it) }
        }
    }

    @Test fun missingShoppingListIsPreparedWithoutWritesAndBatchUndoIsComplete() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val title = "Batch missing list audit"
        val request = AiActionRequest("add_shopping_items", JSONObject().put("title", title)
            .put("items", JSONArray(listOf("aguacate", "queso", "pan").map { JSONObject().put("name", it) })))
        try {
            val prepared = executor.prepare(request)
            assertFalse(app.shopping.getLists().any { it.name == title })
            val first = executor.executePrepared(prepared).getOrThrow()
            val list = app.shopping.getLists().single { it.name == title }
            assertEquals(setOf("aguacate", "queso", "pan"), app.shopping.getItems(list.id).map { it.name }.toSet())
            executor.executePrepared(executor.prepare(request)).getOrThrow()
            assertEquals(3, app.shopping.getItems(list.id).size)
            requireNotNull(first.undo).invoke()
            assertNull(app.shopping.getList(list.id))
        } finally {
            app.shopping.getLists().filter { it.name == title }.forEach { app.shopping.deleteList(it.id) }
        }
    }

    @Test fun batchCannotBypassDisabledListCreation() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val original = app.settings.current().aiDisabledTools
        val title = "Disabled batch audit"
        try {
            app.settings.setAiDisabledTools(setOf("create_shopping_list"))
            val request = AiActionRequest("add_shopping_items", JSONObject().put("title", title)
                .put("items", JSONArray().put(JSONObject().put("name", "aguacate"))))
            val result = AiActionExecutor(app).executePrepared(request)
            assertTrue(result.isFailure)
            assertFalse(app.shopping.getLists().any { it.name == title })
        } finally { app.settings.setAiDisabledTools(original.split(',').filter { it.isNotBlank() }.toSet()) }
    }

    @Test fun mixedPlanPersistsAllFiveNeedsOnceAndUndoesTogether() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val list = app.shopping.createList("Mixed audit list")
        val conversation = app.aiConversations.create("Mixed request audit")
        val turn = app.aiConversations.addMessage(conversation, "user",
            "Mañana tengo que comprar aguacate, queso y pan y tengo que estudiar inglés y matemáticas")
        val date = LocalDate.now().plusDays(3).toString()
        val taskArgs = JSONObject().put("date", date).put("afternoon", true).put("tasks", JSONArray()
            .put(JSONObject().put("title", "Mixed audit shopping errand").put("estimatedMinutes", 30))
            .put(JSONObject().put("title", "Mixed audit English").put("estimatedMinutes", 45))
            .put(JSONObject().put("title", "Mixed audit Mathematics").put("estimatedMinutes", 45)))
        val children = listOf(AiActionRequest("create_tasks", taskArgs)) + listOf("aguacate", "queso", "pan").map {
            AiActionRequest("add_shopping_item", JSONObject().put("listId", list).put("name", it))
        }
        val prepared = executor.prepare(AiActionRequest("compound_actions", JSONObject(), children = children))
        var executions = 0
        val createdIds = mutableListOf<Long>()
        suspend fun apply() = app.aiConversations.recordAction(conversation, turn, "compound_actions", prepared.journalPayload(),
            execute = { executions++; executor.executePrepared(prepared).getOrThrow() }, describe = { it })
        try {
            val first = apply()
            val repeated = apply()
            assertEquals(first.message, repeated.message)
            assertEquals(1, executions)
            assertEquals(setOf("aguacate", "queso", "pan"), app.shopping.getItems(list).map { it.name }.toSet())
            val tasks = app.tasks.search("Mixed audit").first()
            createdIds += tasks.map { it.task.id }
            assertEquals(3, tasks.size)
            assertTrue(tasks.all { it.task.dueTime != null && it.task.dueDate.toString() == date })
            requireNotNull(first.undo).invoke()
            assertTrue(app.shopping.getItems(list).isEmpty())
            assertTrue(app.tasks.search("Mixed audit").first().isEmpty())
        } finally {
            app.tasks.deleteForever(createdIds)
            app.shopping.deleteList(list)
            app.aiConversations.observeConversations().first().firstOrNull { it.id == conversation }?.let { app.aiConversations.delete(it) }
        }
    }

    @Test fun durationEditsAndFreeSlotsRespectExistingAppointments() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val date = LocalDate.now().plusDays(2)
        val appointment = executor.execute(AiActionRequest("create_task", JSONObject()
            .put("title", "Fixed appointment audit").put("dueDate", date.toString())
            .put("startTime", "15:00").put("endTime", "17:00"))).getOrThrow()
        val id = appointment.message.split(':')[1].toLong()
        try {
            val request = AiActionRequest("create_tasks", JSONObject().put("date", date.toString()).put("afternoon", true)
                .put("tasks", JSONArray().put(JSONObject().put("title", "Study around appointment").put("estimatedMinutes", 30))))
            val initial = executor.prepare(request)
            val edited = executor.replan(initial, requireNotNull(initial.plan).map { it.copy(minutes = 90) })
            val study = requireNotNull(edited.plan).single()
            if (study.scheduled) {
                assertTrue(study.endMinute!! <= 15 * 60 || study.startMinute!! >= 17 * 60)
                assertEquals(90, study.endMinute!! - study.startMinute!!)
            }
            val result = executor.execute(AiActionRequest("find_available_slots", JSONObject()
                .put("date", date.toString()).put("afternoon", true).put("durationMinutes", 90))).getOrThrow()
            val slots = JSONArray(result.message)
            for (i in 0 until slots.length()) {
                val slot = slots.getJSONObject(i)
                assertTrue(slot.getInt("endMinute") <= 15 * 60 || slot.getInt("startMinute") >= 17 * 60)
            }
            assertEquals("15:00", app.tasks.get(id)?.dueTime.toString())
        } finally { app.tasks.deleteForever(listOf(id)) }
    }

    @Test fun shoppingUndoRemovesOnlyTheNewUnchangedProduct() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val list = app.shopping.createList("Audit groceries")
        try {
            val request = AiActionRequest("add_shopping_item", JSONObject().put("listId", list).put("name", "aguacate"))
            val first = executor.execute(request).getOrThrow()
            assertEquals(1, app.shopping.getItems(list).size)
            val repeated = executor.execute(request).getOrThrow()
            assertEquals("SHOPPING_NOT_CHANGED", repeated.message)
            assertEquals(1, app.shopping.getItems(list).size)
            requireNotNull(first.undo).invoke()
            assertTrue(app.shopping.getItems(list).isEmpty())
        } finally { app.shopping.deleteList(list) }
    }

    @Test fun scheduledTaskAcrossMidnightAndReversibleTrash() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val args = JSONObject().put("title", "Prueba de medianoche")
            .put("dueDate", "2026-12-16T23:30:00").put("endTime", "01:00")
        val created = executor.execute(AiActionRequest("create_task", args)).getOrThrow()
        val id = created.message.split(':')[1].toLong()
        try {
            val task = requireNotNull(app.tasks.get(id))
            assertEquals("23:30", task.dueTime.toString())
            assertEquals("2026-12-16", task.dueDate.toString())
            assertEquals(90, task.estimatedMinutes)
            val trashed = executor.execute(AiActionRequest("trash_task", JSONObject().put("taskId", id))).getOrThrow()
            assertNotNull(app.tasks.get(id)?.deletedAt)
            requireNotNull(trashed.undo).invoke()
            assertNull(app.tasks.get(id)?.deletedAt)
        } finally {
            app.tasks.deleteForever(listOf(id))
        }
    }

    /** The reported failure, end to end: both homework items are planned for tomorrow afternoon, once. */
    @Test fun createTasksSchedulesEveryItemInTheAfternoonAndSkipsDuplicates() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val date = LocalDate.now().plusDays(1)
        val args = JSONObject().put("date", date.toString()).put("afternoon", true)
            .put("tasks", JSONArray()
                .put(JSONObject().put("title", "Deberes IA tecnologia").put("estimatedMinutes", 45))
                .put(JSONObject().put("title", "Deberes IA matematicas").put("estimatedMinutes", 60)))
        val prepared = executor.prepare(AiActionRequest("create_tasks", args))
        val plan = requireNotNull(prepared.plan)
        assertEquals(2, plan.size)
        assertTrue(plan.all { it.scheduled && !it.duplicate })
        assertTrue(plan.all { (it.startMinute ?: 0) >= 12 * 60 })
        assertTrue(plan[0].endMinute!! <= plan[1].startMinute!!)
        assertEquals(setOf(45, 60), plan.map { it.minutes }.toSet())
        assertEquals("Deberes IA tecnologia", plan[0].title)
        val createdIds = mutableListOf<Long>()
        try {
            val first = executor.executePrepared(prepared).getOrThrow()
            assertTrue(first.message, first.message.startsWith("TASKS_CREATED:2:0:"))
            val rows = app.tasks.search("Deberes IA").first()
            createdIds += rows.map { it.task.id }
            assertEquals(2, rows.size)
            rows.forEach { row ->
                assertEquals(date, row.task.dueDate)
                assertNotNull(row.task.dueTime)
                assertNotNull(row.task.estimatedMinutes)
            }
            val second = executor.executePrepared(executor.prepare(AiActionRequest("create_tasks", args))).getOrThrow()
            assertTrue(second.message, second.message.startsWith("TASKS_CREATED:0:2:"))
            assertEquals(2, app.tasks.search("Deberes IA").first().size)
        } finally {
            app.tasks.deleteForever(createdIds)
        }
    }

    @Test fun rejectsUnknownToolsAndUnexpectedFields() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        assertTrue(executor.execute(AiActionRequest("unregistered", JSONObject())).isFailure)
        val unexpected = JSONObject().put("title", "Should not exist").put("admin", true)
        assertTrue(executor.execute(AiActionRequest("create_task", unexpected)).isFailure)
    }

    @Test fun repeatingTheSameScheduledTaskDoesNotCreateAnotherRow() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val args = JSONObject().put("title", "Entrenamiento estable")
            .put("dueDate", "2026-12-17").put("startTime", "17:00").put("endTime", "18:00")
        val first = executor.execute(AiActionRequest("create_task", args)).getOrThrow()
        val id = first.message.split(':').getOrNull(1)?.toLongOrNull() ?: error("missing id")
        try {
            val second = executor.execute(AiActionRequest("create_task", args)).getOrThrow()
            assertTrue(second.message.startsWith("TASK_ALREADY_EXISTS:"))
            assertEquals(1, app.tasks.search("Entrenamiento estable").first().size)
        } finally {
            app.tasks.deleteForever(listOf(id))
        }
    }

    /** Compound siblings see each other: planned blocks avoid the fixed sibling and each other,
     *  and priority/notes survive the planner into the saved tasks. */
    @Test fun compoundSiblingsDoNotOverlapAndKeepPriorityAndNotes() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        val date = LocalDate.now().plusDays(4)
        val children = listOf(
            AiActionRequest("create_tasks", JSONObject().put("date", date.toString()).put("afternoon", true)
                .put("tasks", JSONArray().put(JSONObject().put("title", "Sibling audit maths")
                    .put("estimatedMinutes", 20).put("priority", 3).put("notes", "Tema 4")))),
            AiActionRequest("create_task", JSONObject().put("title", "Sibling audit fixed")
                .put("dueDate", date.toString()).put("startTime", "15:00").put("endTime", "16:00")),
            AiActionRequest("create_tasks", JSONObject().put("date", date.toString()).put("afternoon", true)
                .put("tasks", JSONArray().put(JSONObject().put("title", "Sibling audit english")
                    .put("estimatedMinutes", 20).put("priority", 2).put("notes", "Vocabulario"))))
        )
        val prepared = executor.prepare(AiActionRequest("compound_actions", JSONObject(), children = children))
        val planned = requireNotNull(prepared.plan).filter { it.scheduled && !it.duplicate }
        assertEquals(setOf("Sibling audit maths", "Sibling audit english"), planned.map { it.title }.toSet())
        planned.forEach { item ->
            assertTrue(item.endMinute!! <= 15 * 60 || item.startMinute!! >= 16 * 60)
        }
        val sorted = planned.sortedBy { it.startMinute }
        for (i in 1 until sorted.size) assertTrue(sorted[i - 1].endMinute!! <= sorted[i].startMinute!!)
        assertEquals(3, planned.first { it.title == "Sibling audit maths" }.priority)
        val createdIds = mutableListOf<Long>()
        try {
            executor.executePrepared(prepared).getOrThrow()
            val rows = app.tasks.search("Sibling audit").first()
            createdIds += rows.map { it.task.id }
            assertEquals(3, rows.size)
            val maths = rows.single { it.task.title == "Sibling audit maths" }.task
            assertEquals(3, maths.priority)
            assertEquals("Tema 4", maths.notes)
            val english = rows.single { it.task.title == "Sibling audit english" }.task
            assertEquals(2, english.priority)
            assertEquals("Vocabulario", english.notes)
            val timed = rows.mapNotNull { row -> row.task.dueTime?.let { it.hour * 60 + it.minute to (row.task.estimatedMinutes ?: 0) } }
                .sortedBy { it.first }
            for (i in 1 until timed.size) {
                assertTrue(timed[i - 1].first + timed[i - 1].second <= timed[i].first)
            }
        } finally {
            app.tasks.deleteForever(createdIds)
        }
    }
}
