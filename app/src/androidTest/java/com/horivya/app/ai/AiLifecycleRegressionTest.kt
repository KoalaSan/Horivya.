package com.horivya.app.ai

import androidx.test.core.app.ApplicationProvider
import com.horivya.app.HorivyaApp
import com.horivya.app.data.repo.TaskDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AiLifecycleRegressionTest {
    private val app get() = ApplicationProvider.getApplicationContext<HorivyaApp>().container

    @Test fun interruptionWithoutWritesIsRecordedOnce() = runBlocking {
        val repo = app.aiConversations
        val id = repo.create("Interruption audit")
        try {
            val turn = repo.addMessage(id, "user", "Request")
            repo.recordInterruption(id, turn, "No changes", "Applied changes remain")
            repo.recordInterruption(id, turn, "No changes", "Applied changes remain")
            val messages = repo.recent(id)
            assertEquals(2, messages.size)
            assertEquals("No changes", messages.last().content)
            assertEquals("interrupted:$turn", messages.last().status)
        } finally { repo.observeConversations().first().firstOrNull { it.id == id }?.let { repo.delete(it) } }
    }

    @Test fun interruptionDoesNotClaimCommittedChangesWereRolledBack() = runBlocking {
        val repo = app.aiConversations
        val id = repo.create("Committed interruption audit")
        var taskId: Long? = null
        try {
            val turn = repo.addMessage(id, "user", "Request")
            repo.recordAction(id, turn, "create_task", "audit", execute = {
                val created = app.tasks.create(TaskDraft(title = "Committed interruption task"))
                taskId = created
                AiActionResult("TASK_CREATED:$created")
            }, describe = { "Actual task receipt" })
            repo.recordInterruption(id, turn, "No changes", "Applied changes remain")
            val result = repo.recent(id).last().content
            assertEquals("Actual task receipt\nApplied changes remain", result)
            assertNotNull(app.tasks.get(requireNotNull(taskId)))
        } finally {
            taskId?.let { app.tasks.deleteForever(listOf(it)) }
            repo.observeConversations().first().firstOrNull { it.id == id }?.let { repo.delete(it) }
        }
    }

    @Test fun resettingAiPreferencesRestoresModeButPreservesTheConnection() = runBlocking {
        val settings = app.settings
        val saved = settings.current()
        try {
            settings.setAiMode(AiMode.SAVER)
            settings.setAiAutomaticModel(true)
            settings.setGeminiModel("models/test-connection")
            settings.setGeminiEnabled(true)
            settings.resetAiSettings()
            val reset = settings.current()
            assertEquals(AiMode.BALANCED.name, reset.aiMode)
            assertFalse(reset.aiAutomaticModel)
            assertEquals("models/test-connection", reset.geminiModel)
            assertTrue(reset.geminiEnabled)
            assertEquals(saved.aiCompletedCalls, reset.aiCompletedCalls)
            assertEquals(saved.aiReportedTokens, reset.aiReportedTokens)
        } finally {
            settings.setAiMode(AiMode.valueOf(saved.aiMode))
            settings.setAiAutomaticModel(saved.aiAutomaticModel)
            settings.setGeminiModel(saved.geminiModel)
            settings.setGeminiEnabled(saved.geminiEnabled)
        }
    }
}
