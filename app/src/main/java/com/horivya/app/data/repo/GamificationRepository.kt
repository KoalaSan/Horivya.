package com.horivya.app.data.repo

import com.horivya.app.data.db.GamificationEventEntity
import com.horivya.app.data.db.GamificationDao
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.data.db.FocusDao
import com.horivya.app.domain.GamificationRules
import com.horivya.app.domain.LogicalDay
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
class GamificationRepository(private val dao: GamificationDao, private val focus: FocusDao) {
    fun observeSummary(plannedTasks: Flow<Int>, today: LocalDate, weekStart: LocalDate): Flow<GamificationSummary> =
        combine(dao.observeAll(), plannedTasks) { events, planned ->
        fun start(day: LocalDate) = LogicalDay.startMillis(day)
        fun points(rows: List<GamificationEventEntity>) = rows.sumOf { it.basePoints + it.bonusPoints }
        val day = events.filter { it.occurredAt in start(today) until start(today.plusDays(1)) }
        val week = events.filter { it.occurredAt in start(weekStart) until start(weekStart.plusDays(7)) }
        val monthStart = today.withDayOfMonth(1)
        val month = events.filter { it.occurredAt in start(monthStart) until start(monthStart.plusMonths(1)) }
        val record = events.groupBy { event ->
            val date = java.time.Instant.ofEpochMilli(event.occurredAt).atZone(ZoneId.systemDefault()).toLocalDate()
            if (event.occurredAt < start(date)) date.minusDays(1) else date
        }.values.maxOfOrNull(::points) ?: 0
        GamificationSummary(events.sumOf { it.basePoints }, events.sumOf { it.bonusPoints }, points(events), points(day), points(week), points(month), record, GamificationRules.weeklyGoal(planned))
    }

    suspend fun recordTaskCompletion(task: TaskEntity, now: Long = System.currentTimeMillis()) {
        val taskId = task.sourceTaskId ?: task.id
        val occurrence = task.dueDate.takeIf { task.recurrence != null || task.sourceTaskId != null }
        val key = GamificationRules.taskKey(taskId, occurrence)
        dao.insert(GamificationEventEntity(eventKey = key, kind = "task", basePoints = 1, occurredAt = now))
        if (focus.hasValidSession(taskId, occurrence, now)) recordVerifiedBonus(taskId, occurrence, now)
    }

    internal suspend fun recordVerifiedBonus(taskId: Long, occurrence: LocalDate?, now: Long) {
        if (occurrence == null && dao.findByPrefix("focus:$taskId:").isNotEmpty()) return
        val key = GamificationRules.taskKey(taskId, occurrence)
        dao.insert(GamificationEventEntity(eventKey = "bonus:$key", kind = "focus_bonus", bonusPoints = 1, occurredAt = now))
    }

    suspend fun recordRoutineCompletion(routineId: Long, date: LocalDate, now: Long = System.currentTimeMillis()) {
        dao.insert(GamificationEventEntity(eventKey = GamificationRules.routineKey(routineId, date), kind = "routine", basePoints = 1, occurredAt = now))
    }

    fun observeAll(): Flow<List<GamificationEventEntity>> = dao.observeAll()
}
