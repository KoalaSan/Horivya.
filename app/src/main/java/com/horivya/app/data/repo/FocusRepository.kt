package com.horivya.app.data.repo

import androidx.room.withTransaction
import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.db.HorivyaDatabase

/** Local history of focus-timer sessions. */
class FocusRepository(private val db: HorivyaDatabase, private val gamification: GamificationRepository? = null) {
    private val dao = db.focusDao()

    fun observeRecent(limit: Int = 20) = dao.observeRecent(limit)
    fun observeFocusedSecondsSince(since: Long) = dao.observeFocusedSecondsSince(since)
    suspend fun start(taskId: Long?, startedAt: Long, plannedMinutes: Int): Long {
        // A task deleted while the timer screen was open is simply not linked.
        val task = taskId?.let { db.taskDao().get(it) }?.takeUnless { it.isCompleted || it.deletedAt != null }
        return dao.insert(FocusSessionEntity(
            taskId = task?.id, startedAt = startedAt, plannedMinutes = plannedMinutes,
            occurrenceDate = task?.dueDate?.takeIf { task.recurrence != null },
        ))
    }

    suspend fun finish(id: Long, focusedSeconds: Long, completed: Boolean) {
        db.withTransaction {
            val s = dao.get(id) ?: return@withTransaction
            if (s.completed) return@withTransaction
            val valid = completed && s.plannedMinutes > 0 && focusedSeconds >= s.plannedMinutes * 60L
            dao.update(s.copy(focusedSeconds = focusedSeconds.coerceAtLeast(0), completed = valid))
            val taskId = s.taskId ?: return@withTransaction
            if (!valid) return@withTransaction
            val tasks = db.taskDao()
            val occurrence = s.occurrenceDate
            val taskCompleted = if (occurrence != null) {
                tasks.occurrenceCompletedSince(taskId, occurrence, s.startedAt)
            } else {
                val task = tasks.get(taskId)
                task != null && !task.isRecurring && task.isCompleted && task.deletedAt == null &&
                    (task.completedAt ?: 0) >= s.startedAt
            }
            if (taskCompleted) gamification?.recordVerifiedBonus(taskId, occurrence, System.currentTimeMillis())
        }
    }

}
