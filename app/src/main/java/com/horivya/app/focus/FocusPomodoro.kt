package com.horivya.app.focus

/** Pure Pomodoro logic: phases, cycle progression, bonus-point eligibility and history stats. No Android types. */
enum class FocusPhase { WORK, SHORT_BREAK, LONG_BREAK }

data class FocusPlan(
    val workMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    /** Work sessions in a set before the long break. */
    val cyclesBeforeLongBreak: Int = 4,
    val autoAdvance: Boolean = true,
) {
    val normalized: FocusPlan
        get() = copy(
            workMinutes = workMinutes.coerceIn(1, 180),
            shortBreakMinutes = shortBreakMinutes.coerceIn(1, 60),
            longBreakMinutes = longBreakMinutes.coerceIn(1, 90),
            cyclesBeforeLongBreak = cyclesBeforeLongBreak.coerceIn(1, 12),
        )

    fun minutesFor(phase: FocusPhase): Int = when (phase) {
        FocusPhase.WORK -> normalized.workMinutes
        FocusPhase.SHORT_BREAK -> normalized.shortBreakMinutes
        FocusPhase.LONG_BREAK -> normalized.longBreakMinutes
    }
}

object FocusCycles {
    /** The break that follows work cycle [cycle] (1-based) within a set. */
    fun breakAfter(cycle: Int, plan: FocusPlan): FocusPhase =
        if (cycle.coerceAtLeast(1) % plan.normalized.cyclesBeforeLongBreak == 0) FocusPhase.LONG_BREAK
        else FocusPhase.SHORT_BREAK

    /** Next phase and the cycle number it belongs to, after [phase] of cycle [cycle] ends. */
    fun next(phase: FocusPhase, cycle: Int, plan: FocusPlan): Pair<FocusPhase, Int> = when (phase) {
        FocusPhase.WORK -> breakAfter(cycle, plan) to cycle.coerceAtLeast(1)
        FocusPhase.SHORT_BREAK -> FocusPhase.WORK to cycle.coerceAtLeast(1) + 1
        // A long break closes the set; the next work session starts a fresh set at cycle 1.
        FocusPhase.LONG_BREAK -> FocusPhase.WORK to 1
    }
}

object FocusPoints {
    /** Minimum real concentration before any bonus point can be earned. */
    const val MIN_FOCUSED_SECONDS = 600L

    /**
     * One extra point per work session, only when the timer ran to its natural end with at least
     * [MIN_FOCUSED_SECONDS] of real focused time and at least 80% of the planned length. Ending
     * early by hand never earns it, however close to the end, and breaks never earn it.
     */
    fun qualifies(plannedMinutes: Int, focusedSeconds: Long, naturalCompletion: Boolean): Boolean {
        if (!naturalCompletion || plannedMinutes <= 0) return false
        val plannedSeconds = plannedMinutes * 60L
        return focusedSeconds >= MIN_FOCUSED_SECONDS && focusedSeconds * 5 >= plannedSeconds * 4
    }
}

/** Remaining-time restoration from persisted timestamps, so a session survives leaving the screen or process death. */
object FocusRestore {
    fun remainingMs(endsAt: Long?, pausedRemainingMs: Long?, plannedMinutes: Int, now: Long): Long = when {
        endsAt != null -> (endsAt - now).coerceAtLeast(0)
        pausedRemainingMs != null -> pausedRemainingMs.coerceAtLeast(0)
        else -> plannedMinutes.coerceAtLeast(0) * 60_000L
    }

    /** True when a running phase's end has passed and it must be closed (alarm missed, process was dead). */
    fun isDue(endsAt: Long?, now: Long): Boolean = endsAt != null && endsAt <= now

    /** Focused time actually spent in a phase, pauses excluded because remaining time already excludes them. */
    fun focusedMs(plannedMinutes: Int, endsAt: Long?, pausedRemainingMs: Long?, now: Long): Long =
        (plannedMinutes * 60_000L - remainingMs(endsAt, pausedRemainingMs, plannedMinutes, now)).coerceAtLeast(0)
}

data class FocusPeriodStats(val sessions: Int = 0, val minutes: Long = 0)

data class FocusStats(
    val today: FocusPeriodStats = FocusPeriodStats(),
    val week: FocusPeriodStats = FocusPeriodStats(),
    val total: FocusPeriodStats = FocusPeriodStats(),
)

/** One finished (or in-progress) work session as stored in the local history. */
data class FocusHistoryEntry(val startedAt: Long, val focusedSeconds: Long, val completed: Boolean)

object FocusStatsMath {
    /**
     * Real totals from stored sessions. Sessions with no focused time yet (the one still running,
     * or one stopped instantly) are not counted, so the numbers never invent concentration.
     */
    fun compute(entries: List<FocusHistoryEntry>, todayStartMs: Long, weekStartMs: Long): FocusStats {
        fun period(since: Long): FocusPeriodStats {
            val rows = entries.filter { it.startedAt >= since && it.focusedSeconds > 0 }
            return FocusPeriodStats(rows.size, rows.sumOf { it.focusedSeconds } / 60)
        }
        return FocusStats(today = period(todayStartMs), week = period(weekStartMs), total = period(Long.MIN_VALUE))
    }
}

/** One gentle stretch suggestion shown during a guided break. */
enum class GuidedStretch { NECK, SHOULDERS, BACK, EYES, WRISTS, WATER }

/**
 * Guided break (1.0.5): a slow breathing rhythm plus a rotating stretch suggestion,
 * derived purely from elapsed break time so it survives leaving/returning to the
 * screen and needs no timer of its own. Breathing is 4 s in / 4 s out; the stretch
 * changes every [STRETCH_SECONDS] and cycles through all suggestions.
 */
object GuidedBreak {
    const val BREATH_HALF_SECONDS = 4L
    const val STRETCH_SECONDS = 30L

    /** True while the circle should grow (breathe in), false while it shrinks. */
    fun breathingIn(elapsedSeconds: Long): Boolean =
        (elapsedSeconds.coerceAtLeast(0) / BREATH_HALF_SECONDS) % 2L == 0L

    /** 0..1 progress inside the current half-breath, for the circle's scale. */
    fun breathProgress(elapsedSeconds: Long, elapsedMillisInSecond: Long = 0L): Float {
        val within = (elapsedSeconds.coerceAtLeast(0) % BREATH_HALF_SECONDS) * 1_000L +
            elapsedMillisInSecond.coerceIn(0L, 999L)
        return (within.toFloat() / (BREATH_HALF_SECONDS * 1_000L)).coerceIn(0f, 1f)
    }

    fun stretchAt(elapsedSeconds: Long): GuidedStretch {
        val steps = GuidedStretch.entries
        val index = (elapsedSeconds.coerceAtLeast(0) / STRETCH_SECONDS) % steps.size
        return steps[index.toInt()]
    }
}
