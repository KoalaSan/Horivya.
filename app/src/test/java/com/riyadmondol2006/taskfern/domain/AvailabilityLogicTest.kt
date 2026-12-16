package com.riyadmondol2006.taskfern.domain

import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.domain.AvailabilityKinds
import com.horivya.app.domain.AvailabilityLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AvailabilityLogicTest {
    @Test fun changingOneWorkdayKeepsOtherCommitmentsAndProtectedHours() {
        val date = LocalDate.of(2026, 1, 5)
        val work = block(540, 1020, AvailabilityKinds.OCCUPIED).copy(category = "work")
        val study = block(1080, 1140, AvailabilityKinds.OCCUPIED).copy(category = "study")
        val sleep = block(0, 420, AvailabilityKinds.PROTECTED)
        val exception = work.copy(id = 9, date = date, startMinute = 600, endMinute = 1080)
        val result = AvailabilityLogic.effectiveBlocks(listOf(work, study, sleep, exception), date)
        assertTrue(exception in result)
        assertTrue(work !in result)
        assertTrue(study in result)
        assertTrue(sleep in result)
    }

    private fun block(start: Int, end: Int, kind: String = AvailabilityKinds.FREE, day: Int = 1) =
        AvailabilityBlockEntity(weekday = day, startMinute = start, endMinute = end, kind = kind)

    @Test fun midnightBlockSplitsIntoTwoIntervals() {
        val intervals = AvailabilityLogic.intervals(block(23 * 60, 60))
        assertEquals(listOf(1380, 1440, 0, 60), intervals.flatMap { listOf(it.start, it.end) })
    }

    @Test fun occupiedTimeIsRemovedFromFreeTime() {
        val result = AvailabilityLogic.realAvailability(listOf(block(480, 1080), block(600, 660, AvailabilityKinds.OCCUPIED)))
        assertEquals(listOf(480, 600, 660, 1080), result.flatMap { listOf(it.start, it.end) })
    }

    @Test fun conflictsAreDetected() {
        assertEquals(1, AvailabilityLogic.conflicts(listOf(block(480, 600), block(570, 660))).size)
    }

    @Test fun dateExceptionOverridesRecurringDay() {
        val date = LocalDate.of(2026, 1, 5)
        val recurring = block(480, 600)
        val exception = recurring.copy(id = 9, date = date, startMinute = 720, endMinute = 780)
        val result = AvailabilityLogic.effectiveBlocks(listOf(recurring, exception), date)
        assertEquals(listOf(exception), result)
        assertTrue(result.none { it.startMinute == 480 })
    }

    @Test fun duplicateMovesToAnotherDayAndBecomesRecurring() {
        val copy = AvailabilityLogic.duplicateForDay(block(480, 600), 5)
        assertEquals(5, copy.weekday)
        assertEquals(null, copy.date)
        assertEquals(0, copy.id)
    }
}
