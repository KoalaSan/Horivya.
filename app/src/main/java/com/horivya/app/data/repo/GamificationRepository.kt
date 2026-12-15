package com.horivya.app.data.repo

import com.horivya.app.data.db.GamificationEventEntity
import com.horivya.app.data.db.GamificationDao
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.GamificationRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class GamificationSummary(
    val basePoints: Int,
    val bonusPoints: Int,
    val totalPoints: Int,
    val todayPoints: Int,
    val weekPoints: Int,
    val monthPoints: Int,
    val recordDay: Int,
    val weeklyGoal: Int,
)

/** Local, deterministic reward ledger. All writes are idempotent by event key. */
class GamificationRepository(private val dao: GamificationDao) {
    fun observeSummary(plannedTasks: Flow<Int>): Flow<GamificationSummary> = combine(dao.observeAll(), plannedTasks) { events, planned ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
        fun points(rows: List<GamificationEventEntity>) = rows.sumOf { it.basePoints + it.bonusPoints }
        val day = events.filter { it.occurredAt >= start(today) }
        val week = events.filter { it.occurredAt >= start(today.minusDays(6)) }
        val month = events.filter { it.occurredAt >= start(today.withDayOfMonth(1)) }
        val record = events.groupBy { Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate() }.values.maxOfOrNull(::points) ?: 0
        GamificationSummary(events.sumOf { it.basePoints }, events.sumOf { it.bonusPoints }, points(events), points(day), points(week), points(month), record, GamificationRules.weeklyGoal(planned))
    }

    suspend fun recordTaskCompletion(task: TaskEntity, now: Long = System.currentTimeMillis()) {
        val key = GamificationRules.taskKey(task.id, task.dueDate.takeIf { task.recurrence != null })
        dao.insert(GamificationEventEntity(eventKey = key, kind = "task", basePoints = 1, occurredAt = now))
    }

    suspend fun recordRoutineCompletion(routineId: Long, date: LocalDate, now: Long = System.currentTimeMillis()) {
        dao.insert(GamificationEventEntity(eventKey = GamificationRules.routineKey(routineId, date), kind = "routine", basePoints = 1, occurredAt = now))
    }

    suspend fun recordFocusBonus(sessionId: Long, taskId: Long?, taskCompleted: Boolean, valid: Boolean, now: Long = System.currentTimeMillis()) {
        if (taskId != null && taskCompleted && valid) dao.insert(
            GamificationEventEntity(eventKey = GamificationRules.focusKey(taskId, sessionId), kind = "focus_bonus", bonusPoints = 1, occurredAt = now),
        )
    }

    fun observeAll(): Flow<List<GamificationEventEntity>> = dao.observeAll()
}
