package com.horivya.app.domain

import com.horivya.app.data.db.TaskEntity
import java.time.LocalDate

/**
 * "Sin terminar": a task the user could not finish in its time and pushed to the next day.
 *
 * Stored as a reserved internal tag, so no Room migration is needed and the mark travels in
 * backups with the task. It is never shown as a user tag: rows render a localised badge instead,
 * tag pickers/search filters hide it, and completing the task clears it.
 */
object UnfinishedTask {
    const val TAG = "horivya:unfinished"

    fun isUnfinished(task: TaskEntity): Boolean = !task.isCompleted && TAG in task.tagList

    /** User-visible tags (the reserved mark removed). */
    fun visibleTags(task: TaskEntity): List<String> = task.tagList.filterNot { it == TAG }

    fun withMark(tags: Collection<String>): String =
        TaskEntity.tagsToColumn(tags.filterNot { it == TAG } + TAG)

    fun withoutMark(tags: Collection<String>): String =
        TaskEntity.tagsToColumn(tags.filterNot { it == TAG })

    /**
     * Where "seguir mañana" lands: tomorrow when the task was due today, earlier or had no date;
     * the day after its date when it was planned ahead, so postponing never pulls it closer.
     */
    fun postponeDate(dueDate: LocalDate?, today: LocalDate): LocalDate =
        maxOf(dueDate ?: today, today).plusDays(1)

    /** Language-neutral focus record appended to the notes, e.g. "⏱ 25 min · 2026-12-19". */
    fun focusNote(minutes: Int, day: LocalDate): String = "\u23F1 $minutes min \u00B7 $day"

    fun appendFocusNote(notes: String, minutes: Int, day: LocalDate): String {
        if (minutes <= 0) return notes
        val line = focusNote(minutes, day)
        return if (notes.isBlank()) line else "$notes\n$line"
    }
}
