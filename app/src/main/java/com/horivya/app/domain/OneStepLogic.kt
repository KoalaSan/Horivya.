package com.horivya.app.domain

import com.horivya.app.data.db.TaskEntity
import java.time.LocalDate

/**
 * «Un paso cada vez»: which single task to show next. Overdue first (oldest, then
 * priority), then today's (by time, then priority), then the nearest upcoming,
 * then undated by priority. Completed/deleted/paused-series tasks never appear.
 */
object OneStepLogic {

    fun ordered(tasks: List<TaskEntity>, today: LocalDate): List<TaskEntity> =
        tasks.filter { !it.isCompleted && it.deletedAt == null && it.recurrence?.paused != true }
            .sortedWith(
                compareBy<TaskEntity> { rank(it, today) }
                    .thenBy { it.dueDate ?: LocalDate.MAX }
                    .thenBy { it.dueTime ?: java.time.LocalTime.MAX }
                    .thenByDescending { it.priority }
                    .thenBy { it.position },
            )

    fun next(tasks: List<TaskEntity>, today: LocalDate, skipIds: Set<Long> = emptySet()): TaskEntity? =
        ordered(tasks, today).firstOrNull { it.id !in skipIds }
            ?: ordered(tasks, today).firstOrNull()

    private fun rank(task: TaskEntity, today: LocalDate): Int = when {
        task.dueDate == null -> 3
        task.dueDate.isBefore(today) -> 0
        task.dueDate == today -> 1
        else -> 2
    }
}
