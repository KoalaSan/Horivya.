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
}
