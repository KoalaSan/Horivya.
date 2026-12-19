package com.horivya.app.ui.settings

import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.db.GamificationEventEntity
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.UnfinishedTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReportsTest {
    private val zone: ZoneId = ZoneId.of("Europe/Madrid")
    private val today: LocalDate = LocalDate.of(2026, 12, 19) // Saturday

    private fun millis(day: LocalDate): Long = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun task(
        id: Long,
        due: LocalDate? = null,
        completedDay: LocalDate? = null,
        listId: Long? = null,
        tags: String = "",
    ) = TaskEntity(
        id = id, title = "Task $id", listId = listId, dueDate = due, tags = tags,
        isCompleted = completedDay != null,
        completedAt = completedDay?.let(::millis),
        createdAt = millis(today.minusDays(30)), updatedAt = millis(today.minusDays(30)),
    )

    private fun compute(
        open: List<TaskEntity> = emptyList(),
        completed: List<TaskEntity> = emptyList(),
        period: ReportPeriod = ReportPeriod.WEEK,
    ) = ReportsMath.compute(
        period = period, today = today, weekStartsMonday = true, zone = zone,
        open = open, completed = completed, listNames = mapOf(1L to "Casa"),
        points = listOf(
            GamificationEventEntity(eventKey = "task:1", kind = "task", basePoints = 1, occurredAt = millis(today)),
            GamificationEventEntity(eventKey = "task:2", kind = "task", basePoints = 1, occurredAt = millis(today.minusDays(1))),
        ),
        focus = listOf(
            FocusSessionEntity(startedAt = millis(today), plannedMinutes = 25, focusedSeconds = 1500, completed = true),
        ),
        routines = RoutineWeek(completedDays = 2, scheduledDays = 5),
        shoppingRemaining = 6, shoppingTotal = 9,
    )

    @Test
    fun `week report aggregates real counts`() {
        val report = compute(
            open = listOf(
                task(1, due = today.minusDays(3), listId = 1L), // overdue
                task(2, due = today.plusDays(1), tags = UnfinishedTask.withMark(emptyList())),
                task(3, listId = 1L),
            ),
            completed = listOf(
                task(4, due = today.minusDays(1), completedDay = today), // late
                task(5, due = today, completedDay = today),
                task(6, due = today.minusDays(20), completedDay = today.minusDays(20)), // outside week
            ),
        )
        assertEquals(2, report.completed)
        assertEquals(3, report.pending)
        assertEquals(1, report.overdue)
        assertEquals(1, report.unfinished)
        assertEquals(25, report.focusMinutes)
        assertEquals(1, report.focusSessions)
        assertEquals(2, report.points)
        assertEquals(today, report.bestDay)
        assertEquals(2, report.bestDayCount)
        assertEquals(1, report.lateCompletions)
        assertEquals(listOf("Task 1"), report.overdueTitles)
        assertEquals("Casa" to 2, report.topLists.first())
        assertEquals(3, report.plan.size)
        assertEquals(ReportAction.OVERDUE, report.plan.first().action)
    }

    @Test
    fun `completion percent only counts dated tasks in period`() {
        val report = compute(
            open = listOf(task(1, due = today)),
            completed = listOf(task(2, due = today, completedDay = today)),
        )
        assertEquals(50, report.completionPercent)
        assertNull(compute(open = listOf(task(3))).completionPercent)
    }

    @Test
    fun `month covers the whole month and empty data is empty`() {
        val month = ReportsMath.daysFor(ReportPeriod.MONTH, today, weekStartsMonday = true)
        assertEquals(31, month.size)
        assertEquals(LocalDate.of(2026, 12, 1), month.first())
        val empty = ReportsMath.compute(
            period = ReportPeriod.WEEK, today = today, weekStartsMonday = true, zone = zone,
            open = emptyList(), completed = emptyList(), listNames = emptyMap(),
            points = emptyList(), focus = emptyList(), routines = RoutineWeek(0, 0),
            shoppingRemaining = 0, shoppingTotal = 0,
        )
        assertTrue(empty.isEmpty)
        assertEquals(3, empty.plan.size)
    }
}
