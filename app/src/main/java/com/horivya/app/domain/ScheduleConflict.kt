package com.horivya.app.domain

import java.time.LocalTime

/**
 * Pure overlap check for hand-created/edited tasks (1.0.5): a task occupies
 * [start, start + duration); without an estimate it counts as [DEFAULT_MINUTES],
 * the same fallback the planner uses. Touching end-to-start is not a clash.
 */
object ScheduleConflict {
    const val DEFAULT_MINUTES = 30

    data class Timed(val id: Long, val title: String, val start: LocalTime, val minutes: Int?)

    fun overlaps(aStart: LocalTime, aMinutes: Int?, bStart: LocalTime, bMinutes: Int?): Boolean {
        val a0 = aStart.toSecondOfDay() / 60
        val b0 = bStart.toSecondOfDay() / 60
        val a1 = a0 + (aMinutes ?: DEFAULT_MINUTES).coerceIn(1, 1440)
        val b1 = b0 + (bMinutes ?: DEFAULT_MINUTES).coerceIn(1, 1440)
        return a0 < b1 && b0 < a1
    }

    /** Same-day tasks clashing with the candidate, excluding itself, earliest first. */
    fun conflicts(
        candidateId: Long,
        start: LocalTime?,
        minutes: Int?,
        sameDay: List<Timed>,
    ): List<Timed> {
        if (start == null) return emptyList()
        return sameDay
            .filter { it.id != candidateId && overlaps(start, minutes, it.start, it.minutes) }
            .sortedBy { it.start }
    }
}
