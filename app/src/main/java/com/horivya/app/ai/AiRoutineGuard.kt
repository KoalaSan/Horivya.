package com.horivya.app.ai

import com.horivya.app.domain.recurrence.RecurrenceRule

/**
 * Guardrails so the AI never silently breaks something constant: a recurring task series or a
 * routine. [prepare][AiActionExecutor.prepare] attaches these warning codes to the confirmation
 * request and the preview renders them in the user's language, distinguishing "only this time"
 * (skip one occurrence) from pausing or deleting the whole series/routine. Rescheduling also
 * checks clashes against routines and fixed blocks and proposes the next free start.
 *
 * Codes are pipe-separated and language-neutral; labels are sanitised so they cannot forge fields.
 */
object AiRoutineGuard {

    /** One occupied stretch of the target day (routine, fixed block, calendar event, timed task). */
    data class Block(val label: String, val startMinute: Int, val endMinute: Int)

    data class Clash(val block: Block, val alternativeStartMinute: Int?)

    fun recurringCode(rule: RecurrenceRule): String =
        "RECURRING|${rule.frequency.name}|${rule.interval}|${rule.weekdays}|${if (rule.paused) 1 else 0}"

    fun routineCode(weekdays: Int, paused: Boolean): String =
        "ROUTINE|$weekdays|${if (paused) 1 else 0}"

    fun clashCode(clash: Clash): String =
        "CLASH|${sanitize(clash.block.label)}|${clash.block.startMinute}|${clash.block.endMinute}|" +
            (clash.alternativeStartMinute?.toString() ?: "")

    private fun sanitize(label: String): String =
        label.replace('|', ' ').replace('\n', ' ').trim().take(60).ifEmpty { "—" }

    /**
     * First block overlapping [startMinute, startMinute+duration), plus the earliest later start
     * of the same duration that fits before 22:00 without overlapping any block; null alternative
     * when the rest of the day has no room. Back-to-back (end == start) is not a clash.
     */
    fun clash(startMinute: Int, durationMinutes: Int, blocks: List<Block>): Clash? {
        val duration = durationMinutes.coerceIn(5, 24 * 60)
        val end = startMinute + duration
        val sorted = blocks.filter { it.endMinute > it.startMinute }.sortedBy { it.startMinute }
        val hit = sorted.firstOrNull { it.startMinute < end && startMinute < it.endMinute } ?: return null
        var candidate = hit.endMinute
        val dayLimit = 22 * 60
        while (candidate + duration <= dayLimit) {
            val overlapping = sorted.firstOrNull {
                it.startMinute < candidate + duration && candidate < it.endMinute
            } ?: return Clash(hit, candidate)
            candidate = overlapping.endMinute
        }
        return Clash(hit, null)
    }
}
