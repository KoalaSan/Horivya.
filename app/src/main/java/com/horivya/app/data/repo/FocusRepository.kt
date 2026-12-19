package com.horivya.app.data.repo

import androidx.room.withTransaction
import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.db.GamificationEventEntity
import com.horivya.app.data.db.HorivyaDatabase
import com.horivya.app.domain.GamificationRules
import com.horivya.app.focus.FocusPoints

/** Local history of focus-timer sessions. */
class FocusRepository(private val db: HorivyaDatabase, private val gamification: GamificationRepository? = null) {
    private val dao = db.focusDao()

    fun observeRecent(limit: Int = 20) = dao.observeRecent(limit)
    fun observeFocusedSecondsSince(since: Long) = dao.observeFocusedSecondsSince(since)

    /** Every stored session, newest first, for real focus totals in Progreso. */
    fun observeAllSessions() = dao.observeRecent(Int.MAX_VALUE)
    suspend fun start(taskId: Long?, startedAt: Long, plannedMinutes: Int): Long {
        // A task deleted while the timer screen was open is simply not linked.
        val task = taskId?.let { db.taskDao().get(it) }?.takeUnless { it.isCompleted || it.deletedAt != null }
        return dao.insert(FocusSessionEntity(
            taskId = task?.id, startedAt = startedAt, plannedMinutes = plannedMinutes,
            occurrenceDate = task?.dueDate?.takeIf { task.recurrence != null },
        ))
    }

    /**
     * Closes a session once. [completed] means the timer reached its natural end; ending early by
     * hand records the focused time but never earns the bonus point. A qualifying session earns
     * exactly one extra point: the ledger insert is idempotent by event key, and for a linked
     * non-recurring task the key is the focus key the task-completion bonus already checks, so
     * completing the task afterwards cannot award a second point for the same session. Recurring
     * occurrences keep the existing verified-bonus path instead of this one, for the same reason.
     */
    suspend fun finish(id: Long, focusedSeconds: Long, completed: Boolean) {
        db.withTransaction {
            val s = dao.get(id) ?: return@withTransaction
            // A session is closed exactly once: in-progress rows still have no focused time.
            if (s.completed || s.focusedSeconds > 0) return@withTransaction
            val focused = focusedSeconds.coerceAtLeast(0)
            val valid = completed && s.plannedMinutes > 0 && focused >= s.plannedMinutes * 60L
            dao.update(s.copy(focusedSeconds = focused, completed = valid))
            if (s.occurrenceDate == null && FocusPoints.qualifies(s.plannedMinutes, focused, completed)) {
                val key = s.taskId?.let { GamificationRules.focusKey(it, s.id) } ?: "focus-session:${s.id}"
                db.gamificationDao().insert(
                    GamificationEventEntity(
                        eventKey = key, kind = "focus_bonus", bonusPoints = 1,
                        occurredAt = System.currentTimeMillis(),
                    ),
                )
            }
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
