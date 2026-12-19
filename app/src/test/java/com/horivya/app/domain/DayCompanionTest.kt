package com.horivya.app.domain

import com.horivya.app.data.db.DueScope
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.recurrence.RecurrenceRule
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayCompanionTest {
    private val today = LocalDate.of(2026, 12, 19) // Saturday
    private val now = LocalTime.of(10, 0)

    private fun task(
        id: Long,
        due: LocalDate? = today,
        time: LocalTime? = null,
        minutes: Int? = null,
        priority: Int = 0,
        pinned: Boolean = false,
    ) = TaskEntity(
        id = id, title = "t$id", priority = priority, dueDate = due, dueTime = time,
        estimatedMinutes = minutes, pinned = pinned, createdAt = 0, updatedAt = 0,
    )

    @Test fun nothingPendingHasNoFinishTime() {
        val estimate = DayCompanion.remaining(
            listOf(task(1, minutes = 30).copy(isCompleted = true), task(2, due = today.plusDays(1), minutes = 30)),
            today, now,
        )
        assertEquals(0, estimate.pendingCount)
        assertNull(estimate.finishAt)
        assertNull(estimate.minutesFromNow)
    }

    @Test fun knownDurationsChainFromNowAndUnknownAreCountedNotInvented() {
        val estimate = DayCompanion.remaining(
            listOf(task(1, minutes = 30), task(2, minutes = 45), task(3)),
            today, now,
        )
        assertEquals(3, estimate.pendingCount)
        assertEquals(75, estimate.knownMinutes)
        assertEquals(1, estimate.unknownCount)
        assertFalse(estimate.isComplete)
        assertEquals(LocalTime.of(11, 15), estimate.finishAt)
        assertFalse(estimate.finishNextDay)
    }

    @Test fun taskScheduledLaterPushesTheFinishToItsScheduledEnd() {
        // 30 known minutes chained from 10:00 would end 10:30, but the timed
        // task starts at 19:00 and takes 60, so nothing honest ends before 20:00.
        val estimate = DayCompanion.remaining(
            listOf(task(1, time = LocalTime.of(19, 0), minutes = 60), task(2, minutes = 30)),
            today, now,
        )
        assertEquals(90, estimate.knownMinutes)
        assertEquals(600, estimate.minutesFromNow)
        assertEquals(LocalTime.of(20, 0), estimate.finishAt)
        assertTrue(estimate.isComplete)
    }

    @Test fun overdueAndPastTimedCountAsLateAndPlansPausedDeletedNeverCount() {
        val estimate = DayCompanion.remaining(
            listOf(
                task(1, due = today.minusDays(2), minutes = 10),
                task(2, time = LocalTime.of(8, 0), minutes = 10),
                task(3, minutes = 10).copy(dueScope = DueScope.WEEK),
                task(4, minutes = 10).copy(recurrence = RecurrenceRule.daily().copy(paused = true)),
                task(5, minutes = 10).copy(deletedAt = 1),
                task(6, minutes = 0), // invalid duration: unknown, not zero effort
            ),
            today, now,
        )
        assertEquals(3, estimate.pendingCount)
        assertEquals(2, estimate.lateCount)
        assertEquals(20, estimate.knownMinutes)
        assertEquals(1, estimate.unknownCount)
    }

    @Test fun finishCanCrossMidnight() {
        val estimate = DayCompanion.remaining(
            listOf(task(1, minutes = 180)),
            today, LocalTime.of(23, 0),
        )
        assertEquals(LocalTime.of(2, 0), estimate.finishAt)
        assertTrue(estimate.finishNextDay)
    }

    @Test fun topImportantPrefersPinnedThenPriorityThenEarliest() {
        val tasks = listOf(
            task(1, priority = 3, time = LocalTime.of(18, 0)),
            task(2, priority = 1, pinned = true),
            task(3, priority = 3, due = today.minusDays(1)),
            task(4, priority = 0),
            task(5, priority = 3, due = today.plusDays(1)),
        )
        assertEquals(listOf(2L, 3L, 1L), DayCompanion.topImportant(tasks, today).map { it.id })
    }

    @Test fun companionStateFollowsRealCounts() {
        assertEquals(DayCompanionState.CLEAR, DayCompanion.state(0, 0, 0))
        assertEquals(DayCompanionState.DONE, DayCompanion.state(0, 4, 0))
        assertEquals(DayCompanionState.STARTING, DayCompanion.state(3, 0, 0))
        assertEquals(DayCompanionState.ON_TRACK, DayCompanion.state(4, 2, 0))
        assertEquals(DayCompanionState.ALMOST, DayCompanion.state(1, 5, 0))
        assertEquals(DayCompanionState.OVERLOADED, DayCompanion.state(9, 1, 0))
        assertEquals(DayCompanionState.OVERLOADED, DayCompanion.state(4, 0, 3))
    }

    @Test fun weekProgressIsPointsVsGoalAndRealDayIndex() {
        val monday = LocalDate.of(2026, 12, 14)
        val week = DayCompanion.week(weekPoints = 6, weeklyGoal = 12, today = today, weekStart = monday)
        assertEquals(6, week.dayOfWeekIndex) // Saturday is day 6 of a Monday week
        assertEquals(0.5f, week.pointsFraction, 0.001f)
        // Over the goal caps at full; a zero goal never divides by zero.
        assertEquals(1f, DayCompanion.week(30, 12, today, monday).pointsFraction, 0.001f)
        assertEquals(1, DayCompanion.week(0, 0, monday, monday).weeklyGoal)
    }
}
