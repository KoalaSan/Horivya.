package com.riyadmondol2006.taskfern.focus

import com.horivya.app.focus.FocusCycles
import com.horivya.app.focus.FocusHistoryEntry
import com.horivya.app.focus.FocusPhase
import com.horivya.app.focus.FocusPlan
import com.horivya.app.focus.FocusPoints
import com.horivya.app.focus.FocusRestore
import com.horivya.app.focus.FocusStatsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusPomodoroTest {

    private val plan = FocusPlan(workMinutes = 25, shortBreakMinutes = 5, longBreakMinutes = 15, cyclesBeforeLongBreak = 4)

    @Test
    fun `short breaks follow cycles before the long break`() {
        assertEquals(FocusPhase.SHORT_BREAK to 1, FocusCycles.next(FocusPhase.WORK, 1, plan))
        assertEquals(FocusPhase.SHORT_BREAK to 3, FocusCycles.next(FocusPhase.WORK, 3, plan))
        assertEquals(FocusPhase.LONG_BREAK to 4, FocusCycles.next(FocusPhase.WORK, 4, plan))
    }

    @Test
    fun `breaks lead back to work and the long break resets the set`() {
        assertEquals(FocusPhase.WORK to 2, FocusCycles.next(FocusPhase.SHORT_BREAK, 1, plan))
        assertEquals(FocusPhase.WORK to 4, FocusCycles.next(FocusPhase.SHORT_BREAK, 3, plan))
        assertEquals(FocusPhase.WORK to 1, FocusCycles.next(FocusPhase.LONG_BREAK, 4, plan))
    }

    @Test
    fun `plan values are clamped to sane ranges`() {
        val wild = FocusPlan(workMinutes = 999, shortBreakMinutes = 0, longBreakMinutes = -3, cyclesBeforeLongBreak = 99).normalized
        assertEquals(180, wild.workMinutes)
        assertEquals(1, wild.shortBreakMinutes)
        assertEquals(1, wild.longBreakMinutes)
        assertEquals(12, wild.cyclesBeforeLongBreak)
        assertEquals(5, plan.minutesFor(FocusPhase.SHORT_BREAK))
        assertEquals(15, plan.minutesFor(FocusPhase.LONG_BREAK))
    }

    @Test
    fun `bonus point needs a natural end with real concentration`() {
        // Full preset, timer ran out: earns it.
        assertTrue(FocusPoints.qualifies(25, 25 * 60L, naturalCompletion = true))
        assertTrue(FocusPoints.qualifies(10, 10 * 60L, naturalCompletion = true))
        assertTrue(FocusPoints.qualifies(50, 50 * 60L, naturalCompletion = true))
        // Ending early by hand never earns it, even one minute from the end.
        assertFalse(FocusPoints.qualifies(25, 24 * 60L, naturalCompletion = false))
        assertFalse(FocusPoints.qualifies(25, 25 * 60L, naturalCompletion = false))
        // Short presets under ten real minutes never earn it.
        assertFalse(FocusPoints.qualifies(5, 5 * 60L, naturalCompletion = true))
        assertFalse(FocusPoints.qualifies(9, 9 * 60L, naturalCompletion = true))
        // Less than 80 percent of the planned length does not earn it.
        assertFalse(FocusPoints.qualifies(50, 39 * 60L, naturalCompletion = true))
        assertTrue(FocusPoints.qualifies(50, 40 * 60L, naturalCompletion = true))
    }

    @Test
    fun `remaining time is restored from the persisted end`() {
        val now = 1_000_000L
        // Running: derived from the end timestamp, so leaving the screen loses nothing.
        assertEquals(10 * 60_000L, FocusRestore.remainingMs(now + 10 * 60_000L, null, 25, now))
        // End already passed (process was dead): nothing left, and it is due to close.
        assertEquals(0L, FocusRestore.remainingMs(now - 5_000L, null, 25, now))
        assertTrue(FocusRestore.isDue(now - 5_000L, now))
        assertFalse(FocusRestore.isDue(now + 5_000L, now))
        assertFalse(FocusRestore.isDue(null, now))
        // Paused: the stored remainder wins over the clock.
        assertEquals(7 * 60_000L, FocusRestore.remainingMs(null, 7 * 60_000L, 25, now + 999_999L))
        // Idle: the full planned length.
        assertEquals(25 * 60_000L, FocusRestore.remainingMs(null, null, 25, now))
    }

    @Test
    fun `focused time excludes pauses`() {
        val now = 1_000_000L
        // 25 planned, 10 left on the clock: 15 focused.
        assertEquals(15 * 60_000L, FocusRestore.focusedMs(25, now + 10 * 60_000L, null, now))
        // Paused with 10 left, however long the pause lasts: still 15 focused.
        assertEquals(15 * 60_000L, FocusRestore.focusedMs(25, null, 10 * 60_000L, now + 86_400_000L))
    }

    @Test
    fun `stats count only sessions with real focused time`() {
        val todayStart = 10_000_000L
        val weekStart = todayStart - 3 * 86_400_000L
        val entries = listOf(
            FocusHistoryEntry(todayStart + 1_000, 25 * 60L, completed = true),
            FocusHistoryEntry(todayStart + 2_000, 10 * 60L, completed = false),
            FocusHistoryEntry(weekStart + 1_000, 50 * 60L, completed = true),
            FocusHistoryEntry(weekStart - 86_400_000L, 25 * 60L, completed = true),
            // Still running or stopped instantly: never counted.
            FocusHistoryEntry(todayStart + 3_000, 0L, completed = false),
        )
        val stats = FocusStatsMath.compute(entries, todayStart, weekStart)
        assertEquals(2, stats.today.sessions)
        assertEquals(35L, stats.today.minutes)
        assertEquals(3, stats.week.sessions)
        assertEquals(85L, stats.week.minutes)
        assertEquals(4, stats.total.sessions)
        assertEquals(110L, stats.total.minutes)
    }
}
