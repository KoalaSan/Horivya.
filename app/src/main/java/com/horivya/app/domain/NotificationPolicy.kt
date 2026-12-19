package com.horivya.app.domain

/** Pure decisions for alerts, kept separate so they can be unit-tested without Android. */
object NotificationPolicy {
    val snoozeChoices = listOf(5, 10, 15, 30, 60)
    val repeatChoices = listOf(0, 10, 30, 60)
    const val MAX_REPEATS = 3

    fun cleanSnooze(minutes: Int): Int = minutes.takeIf { it in snoozeChoices } ?: 15
    fun cleanRepeat(minutes: Int): Int = minutes.takeIf { it in repeatChoices } ?: 0

    /** Quiet window may cross midnight (22:00-07:00). Equal start/end means no quiet window. */
    fun isQuiet(minuteOfDay: Int, enabled: Boolean, startMinute: Int, endMinute: Int): Boolean {
        if (!enabled || startMinute == endMinute) return false
        val minute = minuteOfDay.mod(24 * 60)
        val start = startMinute.mod(24 * 60)
        val end = endMinute.mod(24 * 60)
        return if (start < end) minute in start until end else minute >= start || minute < end
    }

    /** Repeat only while the original notification is still unattended, and never endlessly. */
    fun shouldRepeat(repeatMinutes: Int, alreadyRepeated: Int, notificationStillActive: Boolean, taskStillOpen: Boolean): Boolean =
        cleanRepeat(repeatMinutes) > 0 && alreadyRepeated in 0 until MAX_REPEATS && notificationStillActive && taskStillOpen
}
