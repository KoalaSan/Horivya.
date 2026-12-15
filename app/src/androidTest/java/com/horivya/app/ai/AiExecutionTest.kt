package com.horivya.app.ai

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.horivya.app.HorivyaApp
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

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

    @Test fun rejectsUnknownToolsAndUnexpectedFields() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HorivyaApp>().container
        val executor = AiActionExecutor(app)
        assertTrue(executor.execute(AiActionRequest("unregistered", JSONObject())).isFailure)
        val unexpected = JSONObject().put("title", "Should not exist").put("admin", true)
        assertTrue(executor.execute(AiActionRequest("create_task", unexpected)).isFailure)
    }
}
