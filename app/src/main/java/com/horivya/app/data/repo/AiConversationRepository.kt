package com.horivya.app.data.repo

import com.horivya.app.data.db.AiConversationEntity
import com.horivya.app.data.db.AiMessageEntity
import com.horivya.app.data.db.HorivyaDatabase
import kotlinx.coroutines.flow.Flow

/** Local-only conversation store. Gemini never receives this repository or a database handle. */
class AiConversationRepository(private val db: HorivyaDatabase) {
    private val dao = db.aiDao()
    fun observeConversations(): Flow<List<AiConversationEntity>> = dao.observeConversations()
    fun observeMessages(id: Long): Flow<List<AiMessageEntity>> = dao.observeMessages(id)
    suspend fun create(title: String = ""): Long {
        val now = System.currentTimeMillis()
        return dao.insertConversation(AiConversationEntity(title = title.take(120), createdAt = now, updatedAt = now))
    }
    suspend fun addMessage(conversationId: Long, role: String, content: String, status: String = "complete", toolName: String? = null, toolArgs: String? = null, toolResult: String? = null) {
        val now = System.currentTimeMillis()
        dao.insertMessage(AiMessageEntity(conversationId = conversationId, role = role, content = content.take(12000), createdAt = now, status = status, toolName = toolName?.take(80), toolArgs = toolArgs?.take(4000), toolResult = toolResult?.take(4000)))
    }
    suspend fun recent(id: Long) = dao.recentMessages(id, 16).asReversed()
    suspend fun touch(id: Long, title: String, summary: String = "") = dao.updateConversation(id, title.take(120), summary.take(1000), System.currentTimeMillis())
    suspend fun archive(id: Long) = dao.archiveConversation(id, System.currentTimeMillis())
}
