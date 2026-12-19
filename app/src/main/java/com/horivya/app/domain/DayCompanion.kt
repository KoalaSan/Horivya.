package com.horivya.app.domain

import com.horivya.app.data.db.TaskEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * Pure, honest day maths for Hoy (1.0.5): how much is really left today, how the
 * week is going, and how the chosen companion should react. Nothing here invents
 * a duration, a percentage or a goal the user never set: tasks without an
 * estimated duration are counted as unknown, and free-text goals never get a
 * made-up per-goal progress.
 */

/** How the companion feels about the day so far, derived only from real counts. */
enum class DayCompanionState {
    /** Nothing pending and nothing done yet: a clean slate. */
    CLEAR,

    /** Things pending, nothing finished yet. */
    STARTING,

    /** Some done, a manageable amount left. */
    ON_TRACK,

    /** Most of the day done, just a little left. */
    ALMOST,

    /** Everything for today finished. */
    DONE,

    /** A lot pending and/or overdue: time for a gentler plan, not pressure. */
    OVERLOADED,
}

/**
 * What is left today, from the pending tasks themselves.
 *
 * [knownMinutes] only sums durations the user (or the AI, with their approval)
 * actually stored; [unknownCount] tasks have no duration, so any finish time is
 * a lower bound ("at least"), never a promise. [finishAt] also respects tasks
 * scheduled later today: a task starting at 19:00 cannot be finished before it
 * starts, so the finish is pushed to its scheduled end even if chaining the
 * known durations from now would end earlier.
 */
data class RemainingEstimate(
    val pendingCount: Int,
    val knownMinutes: Int,
    val unknownCount: Int,
    /** Pending tasks whose moment already passed (overdue, or timed earlier today). */
    val lateCount: Int,
    /** Minutes from now until the earliest honest finish; null when nothing is pending. */
    val minutesFromNow: Int?,
    /** Clock time of that finish; null when nothing is pending. */
    val finishAt: LocalTime?,
    /** True when [finishAt] falls after midnight. */
    val finishNextDay: Boolean,
) {
    /** True when every pending task has a stored duration, so the estimate is whole. */
    val isComplete: Boolean get() = pendingCount > 0 && unknownCount == 0
}

/** Real week progress: points earned vs the weekly points goal, plus where today sits in the week. */
data class WeekProgress(
    val weekPoints: Int,
    val weeklyGoal: Int,
    /** 1..7, today included. */
    val dayOfWeekIndex: Int,
    /** Points fraction of the goal, 0..1. */
    val pointsFraction: Float,
)

object DayCompanion {

    /** Pending day tasks due today or earlier; plans, paused series and finished work never count. */
    fun pendingToday(tasks: List<TaskEntity>, today: LocalDate): List<TaskEntity> =
        tasks.filter {
            !it.isCompleted && it.deletedAt == null && !it.isPlan &&
                it.recurrence?.paused != true &&
                it.dueDate != null && !it.dueDate.isAfter(today)
        }

    fun remaining(tasks: List<TaskEntity>, today: LocalDate, now: LocalTime): RemainingEstimate {
        val pending = pendingToday(tasks, today)
        if (pending.isEmpty()) {
            return RemainingEstimate(0, 0, 0, 0, null, null, false)
        }
        var known = 0
        var unknown = 0
        var late = 0
        // Latest scheduled end among tasks still to start today, in minutes from now.
        var scheduledEndFromNow = 0
        for (task in pending) {
            val minutes = task.estimatedMinutes?.takeIf { it in 1..1440 }
            if (minutes == null) unknown++ else known += minutes
            val due = task.dueDate!!
            val time = task.dueTime
            when {
                due.isBefore(today) -> late++
                time != null && time.isBefore(now) -> late++
                time != null -> {
                    val startFromNow = ChronoUnit.MINUTES.between(now, time).toInt()
                    scheduledEndFromNow = maxOf(scheduledEndFromNow, startFromNow + (minutes ?: 0))
                }
            }
        }
        val fromNow = maxOf(known, scheduledEndFromNow)
        val finishMinuteOfDay = now.hour * 60 + now.minute + fromNow
        return RemainingEstimate(
            pendingCount = pending.size,
            knownMinutes = known,
            unknownCount = unknown,
            lateCount = late,
            minutesFromNow = fromNow,
            finishAt = LocalTime.of((finishMinuteOfDay / 60) % 24, finishMinuteOfDay % 60),
            finishNextDay = finishMinuteOfDay >= 24 * 60,
        )
    }

    /**
     * The candidates a «día flojo» keeps: pinned first, then priority, then the
     * most overdue / earliest timed. The AI still proposes and the user confirms;
     * this only grounds the request in the real list.
     */
    fun topImportant(tasks: List<TaskEntity>, today: LocalDate, limit: Int = 3): List<TaskEntity> =
        pendingToday(tasks, today)
            .sortedWith(
                compareByDescending<TaskEntity> { it.pinned }
                    .thenByDescending { it.priority }
                    .thenBy { it.dueDate }
                    .thenBy { it.dueTime ?: LocalTime.MAX }
                    .thenBy { it.position },
            )
            .take(limit.coerceAtLeast(0))

    fun state(remaining: Int, completedToday: Int, overdue: Int): DayCompanionState = when {
        remaining <= 0 && completedToday > 0 -> DayCompanionState.DONE
        remaining <= 0 -> DayCompanionState.CLEAR
        overdue >= 3 || remaining >= 8 -> DayCompanionState.OVERLOADED
        completedToday > 0 && remaining <= 2 -> DayCompanionState.ALMOST
        completedToday > 0 -> DayCompanionState.ON_TRACK
        else -> DayCompanionState.STARTING
    }

    fun week(weekPoints: Int, weeklyGoal: Int, today: LocalDate, weekStart: LocalDate): WeekProgress {
        val goal = weeklyGoal.coerceAtLeast(1)
        val index = (ChronoUnit.DAYS.between(weekStart, today).toInt() + 1).coerceIn(1, 7)
        return WeekProgress(
            weekPoints = weekPoints.coerceAtLeast(0),
            weeklyGoal = goal,
            dayOfWeekIndex = index,
            pointsFraction = (weekPoints.toFloat() / goal).coerceIn(0f, 1f),
        )
    }
}
