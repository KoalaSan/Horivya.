package com.horivya.app.data.repo

import com.horivya.app.data.db.AiConversationEntity
import com.horivya.app.data.db.AiMessageEntity
import com.horivya.app.data.db.HorivyaDatabase
import kotlinx.coroutines.flow.Flow
import androidx.room.withTransaction
import com.horivya.app.ai.AiActionResult

/** Local-only conversation store. Gemini never receives this repository or a database handle. */
class AiConversationRepository(private val db: HorivyaDatabase) {
    private val dao = db.aiDao()
    fun observeConversations(): Flow<List<AiConversationEntity>> = dao.observeConversations()
    fun observeMessages(id: Long): Flow<List<AiMessageEntity>> = dao.observeMessages(id)
    suspend fun create(title: String = ""): Long {
        val now = System.currentTimeMillis()
        return dao.insertConversation(AiConversationEntity(title = title.take(120), createdAt = now, updatedAt = now))
    }
    suspend fun addMessage(conversationId: Long, role: String, content: String, status: String = "complete", toolName: String? = null, toolArgs: String? = null, toolResult: String? = null): Long {
        val now = System.currentTimeMillis()
        return dao.insertMessage(AiMessageEntity(conversationId = conversationId, role = role, content = content.take(12000), createdAt = now, status = status, toolName = toolName?.take(80), toolArgs = toolArgs?.take(4000), toolResult = toolResult?.take(4000)))
    }
    /** Journal a Room mutation and its visible receipt atomically, including after process death. */
    suspend fun recordAction(
        conversation: Long, turn: Long, name: String, args: String,
        execute: suspend () -> AiActionResult, describe: (String) -> String
    ): AiActionResult = db.withTransaction {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest((name + "\n" + args).toByteArray()).joinToString("") { "%02x".format(it) }
        val operation = "action:$turn:$digest"
        val recorded = dao.actionRecord(conversation, operation)
        if (recorded != null) return@withTransaction AiActionResult(requireNotNull(recorded.toolResult))
        val result = execute()
        addMessage(conversation, "tool", describe(result.message), status = operation, toolName = name,
            toolArgs = args, toolResult = result.message)
        result
    }

    suspend fun recent(id: Long) = dao.recentMessages(id, 16).asReversed()
    /** Cancellation may race a committed write. The atomic action journal decides what really happened. */
    suspend fun recordInterruption(conversation: Long, turn: Long, noChanges: String, afterChanges: String): Unit = db.withTransaction {
        val messages = dao.recentMessages(conversation, 32)
        val status = "interrupted:$turn"
        if (messages.any { it.status == status }) return@withTransaction
        val receipts = messages.filter { it.role == "tool" && it.status.startsWith("action:$turn:") }
            .sortedBy { it.id }.map { it.content }
        val content = if (receipts.isEmpty()) noChanges else (receipts + afterChanges).joinToString("\n")
        addMessage(conversation, "model", content, status = status)
        Unit
    }
    suspend fun touch(id: Long, title: String) = dao.updateConversation(id, title.take(120), System.currentTimeMillis())
    fun library() = dao.observeLibrary()
    suspend fun rename(id: Long, title: String) = dao.rename(id, title.trim().take(120))
    suspend fun setMemory(id: Long, memory: String) = dao.setMemory(id, memory.trim().take(500))
    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)
    suspend fun delete(conversation: AiConversationEntity) = dao.deleteConversation(conversation)
    suspend fun archive(id: Long) = dao.archiveConversation(id, System.currentTimeMillis())
}
