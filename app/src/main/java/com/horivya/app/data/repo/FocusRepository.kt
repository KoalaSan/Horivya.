package com.horivya.app.data.repo

import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.db.HorivyaDatabase

/** Local history of focus-timer sessions. */
class FocusRepository(private val db: HorivyaDatabase) {
    private val dao = db.focusDao()

    fun observeRecent(limit: Int = 20) = dao.observeRecent(limit)
    fun observeFocusedSecondsSince(since: Long) = dao.observeFocusedSecondsSince(since)
    suspend fun start(taskId: Long?, startedAt: Long, plannedMinutes: Int): Long {
        // A task deleted while the timer screen was open is simply not linked.
        val linked = taskId?.takeIf { db.taskDao().get(it) != null }
        return dao.insert(FocusSessionEntity(taskId = linked, startedAt = startedAt, plannedMinutes = plannedMinutes))
    }

    suspend fun finish(id: Long, focusedSeconds: Long, completed: Boolean) {
        val s = dao.get(id) ?: return
        dao.update(s.copy(focusedSeconds = focusedSeconds.coerceAtLeast(0), completed = completed))
    }

    suspend fun taskCompleted(taskId: Long): Boolean = db.taskDao().get(taskId)?.isCompleted == true
}
