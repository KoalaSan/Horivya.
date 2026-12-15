package com.horivya.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AiDao {
    @Query("SELECT * FROM ai_conversations WHERE archived = 0 ORDER BY updated_at DESC")
    fun observeConversations(): Flow<List<AiConversationEntity>>

    @Query("SELECT * FROM ai_messages WHERE conversation_id = :conversationId ORDER BY created_at, id")
    fun observeMessages(conversationId: Long): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE conversation_id = :conversationId ORDER BY created_at DESC, id DESC LIMIT :limit")
    suspend fun recentMessages(conversationId: Long, limit: Int): List<AiMessageEntity>

    @Insert suspend fun insertConversation(conversation: AiConversationEntity): Long
    @Insert suspend fun insertMessage(message: AiMessageEntity): Long

    @Query("UPDATE ai_conversations SET title = CASE WHEN title = '' THEN :title ELSE title END, summary = :summary, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateConversation(id: Long, title: String, summary: String, updatedAt: Long)

    @Query("UPDATE ai_conversations SET archived = 1, updated_at = :updatedAt WHERE id = :id")
    suspend fun archiveConversation(id: Long, updatedAt: Long)

    @Delete suspend fun deleteConversation(conversation: AiConversationEntity)
}
