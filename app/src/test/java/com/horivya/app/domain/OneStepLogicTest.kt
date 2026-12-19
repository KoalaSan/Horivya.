package com.horivya.app.domain

import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.recurrence.RecurrenceRule
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OneStepLogicTest {
    private val today = LocalDate.of(2026, 12, 19)
    private fun task(id: Long, due: LocalDate?, priority: Int = 0, time: LocalTime? = null) =
        TaskEntity(id = id, title = "t$id", priority = priority, dueDate = due, dueTime = time, createdAt = 0, updatedAt = 0)

    @Test fun overdueFirstThenTodayByTimeThenUpcomingThenUndated() {
        val tasks = listOf(
            task(1, null, priority = 3),
            task(2, today.plusDays(2)),
            task(3, today, time = LocalTime.of(18, 0)),
            task(4, today.minusDays(1)),
            task(5, today, time = LocalTime.of(9, 0)),
        )
        assertEquals(listOf(4L, 5L, 3L, 2L, 1L), OneStepLogic.ordered(tasks, today).map { it.id })
    }

    @Test fun skipShowsAnotherAndWrapsWhenAllSkipped() {
        val tasks = listOf(task(1, today), task(2, today))
        assertEquals(2L, OneStepLogic.next(tasks, today, setOf(1L))?.id)
        assertEquals(1L, OneStepLogic.next(tasks, today, setOf(1L, 2L))?.id)
    }

    @Test fun completedDeletedAndPausedNeverAppear() {
        val done = task(1, today).copy(isCompleted = true)
        val deleted = task(2, today).copy(deletedAt = 1)
        val paused = task(3, today).copy(recurrence = RecurrenceRule.daily().copy(paused = true))
        assertNull(OneStepLogic.next(listOf(done, deleted, paused), today))
    }
}
