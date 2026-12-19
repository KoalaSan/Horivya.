package com.horivya.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GamificationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: GamificationEventEntity): Long

    @Query("SELECT * FROM gamification_events ORDER BY occurred_at DESC")
    fun observeAll(): Flow<List<GamificationEventEntity>>

    @Query("SELECT * FROM gamification_events WHERE event_key LIKE :prefix || '%' ORDER BY occurred_at")
    suspend fun findByPrefix(prefix: String): List<GamificationEventEntity>

    @Query("SELECT * FROM gamification_events ORDER BY occurred_at, id")
    suspend fun all(): List<GamificationEventEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(events: List<GamificationEventEntity>)

    @Query("DELETE FROM gamification_events")
    suspend fun clearAll()
}
