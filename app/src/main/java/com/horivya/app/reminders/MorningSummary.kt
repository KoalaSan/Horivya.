package com.horivya.app.reminders

/**
 * The wake-up summary in at most three real lines (1.0.5):
 *  1. how many things are due today,
 *  2. the first one and at what time (or that today is clear),
 *  3. overdue / unfinished, only when there are any.
 * Pure and label-injected so it is unit-tested without Android resources; the worker
 * passes the localised plurals. Counts are disjoint: [unfinishedCount] excludes the
 * overdue ones, so line 3 never counts the same task twice.
 */
object MorningSummary {

    /** Localised pieces, supplied by the caller from string resources. */
    data class Labels(
        val today: (Int) -> String,
        val firstAt: (time: String, title: String) -> String,
        val firstNoTime: (title: String) -> String,
        val empty: String,
        val overdue: (Int) -> String,
        val unfinished: (Int) -> String,
        val joinPending: (String, String) -> String,
        /** Generic title shown instead of the real one in private mode. */
        val privateTitle: String,
    )

    data class Input(
        val todayCount: Int,
        val firstTitle: String?,
        /** Already formatted local time of the first task, null when it has no time. */
        val firstTimeLabel: String?,
        val overdueCount: Int,
        /** Unfinished tasks that are not already counted as overdue. */
        val unfinishedCount: Int,
        val privateMode: Boolean = false,
    )

    fun build(input: Input, labels: Labels): List<String> {
        val today = input.todayCount.coerceAtLeast(0)
        val overdue = input.overdueCount.coerceAtLeast(0)
        val unfinished = input.unfinishedCount.coerceAtLeast(0)
        val lines = mutableListOf<String>()
        lines += labels.today(today)
        val first = input.firstTitle?.takeIf { it.isNotBlank() }
        lines += when {
            first == null -> labels.empty
            else -> {
                val title = PrivacyMask.title(input.privateMode, first, labels.privateTitle)
                val time = input.firstTimeLabel?.takeIf { it.isNotBlank() }
                if (time != null) labels.firstAt(time, title) else labels.firstNoTime(title)
            }
        }
        val pending = listOfNotNull(
            if (overdue > 0) labels.overdue(overdue) else null,
            if (unfinished > 0) labels.unfinished(unfinished) else null,
        )
        if (pending.isNotEmpty()) {
            lines += if (pending.size == 2) labels.joinPending(pending[0], pending[1]) else pending[0]
        }
        return lines.take(3)
    }
}
