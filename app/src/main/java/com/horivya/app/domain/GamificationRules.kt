package com.horivya.app.domain

import java.time.LocalDate

object GamificationRules {
    fun taskKey(id: Long, recurringDate: LocalDate?): String = if (recurringDate == null) "task:$id" else "task:$id:$recurringDate"
    fun routineKey(id: Long, date: LocalDate): String = "routine:$id:$date"
    fun focusKey(taskId: Long, sessionId: Long): String = "focus:$taskId:$sessionId"
    fun weeklyGoal(plannedTasks: Int): Int = plannedTasks.coerceAtLeast(1)
}

object FocusRestorationPolicy {
    fun shouldRestore(current: Int, altered: Int): Boolean = current == altered
}
