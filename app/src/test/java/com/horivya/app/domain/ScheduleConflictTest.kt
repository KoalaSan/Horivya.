package com.horivya.app.domain

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleConflictTest {
    private fun t(id: Long, h: Int, m: Int = 0, minutes: Int? = null) =
        ScheduleConflict.Timed(id, "t$id", LocalTime.of(h, m), minutes)

    @Test fun overlappingTasksClash() {
        assertTrue(ScheduleConflict.overlaps(LocalTime.of(10, 0), 60, LocalTime.of(10, 30), 30))
        assertTrue(ScheduleConflict.overlaps(LocalTime.of(10, 30), 30, LocalTime.of(10, 0), 60))
    }

    @Test fun touchingEndToStartIsNotAClash() {
        assertFalse(ScheduleConflict.overlaps(LocalTime.of(10, 0), 60, LocalTime.of(11, 0), 30))
        assertFalse(ScheduleConflict.overlaps(LocalTime.of(9, 0), 60, LocalTime.of(10, 0), 30))
    }

    @Test fun missingEstimateCountsAsThirtyMinutes() {
        assertTrue(ScheduleConflict.overlaps(LocalTime.of(10, 0), null, LocalTime.of(10, 29), null))
        assertFalse(ScheduleConflict.overlaps(LocalTime.of(10, 0), null, LocalTime.of(10, 30), null))
    }

    @Test fun conflictsExcludeSelfAndUntimedCandidate() {
        val day = listOf(t(1, 10, minutes = 60), t(2, 10, 30), t(3, 12))
        assertEquals(listOf(2L), ScheduleConflict.conflicts(1, LocalTime.of(10, 0), 60, day).map { it.id })
        assertEquals(emptyList<Long>(), ScheduleConflict.conflicts(0, null, 60, day).map { it.id })
        assertEquals(emptyList<Long>(), ScheduleConflict.conflicts(0, LocalTime.of(13, 0), 30, day).map { it.id })
    }
}
