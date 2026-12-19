package com.horivya.app.reminders

import com.horivya.app.domain.LogicalDay
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.horivya.app.HorivyaApp
import com.horivya.app.data.repo.RoutineRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Runs [block] off the main thread while keeping the receiver alive (goAsync gives us ~10 s). */
internal fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

/** Fires when a reminder alarm goes off. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as HorivyaApp
        val c = app.container
        runAsync {
            when (intent.action) {
                ACTION_TASK -> {
                    val id = intent.getLongExtra(EXTRA_ID, -1)
                    val task = c.tasks.get(id) ?: return@runAsync
                    val now = System.currentTimeMillis()
                    val expected = task.nextReminderAt
                    // Stale or early alarm (e.g. the task was edited after the alarm was set): just re-arm.
                    val due = expected != null && expected <= now + EARLY_TOLERANCE_MS
                    val live = !task.isCompleted && task.deletedAt == null && !task.archived && task.recurrence?.paused != true
                    if (due && live) {
                        Notifications.showTaskReminder(context, task)
                        c.reminders.scheduleTaskRepeat(id, 0)
                        if (task.snoozeUntil != null && task.snoozeUntil <= now + EARLY_TOLERANCE_MS) c.tasks.clearSnooze(id)
                    }
                    c.reminders.rescheduleTasks(listOf(id))
                }
                ACTION_ROUTINE -> {
                    val id = intent.getLongExtra(EXTRA_ID, -1)
                    val routine = c.routines.getRoutine(id) ?: return@runAsync
                    val today = LogicalDay.today()
                    if (!routine.paused && RoutineRepository.runsOn(routine, today)) {
                        val steps = c.routines.getStepsWithChecks(id, today)
                        val left = steps.count { !it.checked }
                        if (left > 0) Notifications.showRoutineReminder(context, routine, left)
                    }
                    c.reminders.rescheduleRoutines(listOf(id))
                }
                ACTION_TASK_REPEAT -> {
                    val id = intent.getLongExtra(EXTRA_ID, -1)
                    val repeated = intent.getIntExtra(EXTRA_REPEAT_COUNT, 0)
                    val task = c.tasks.get(id) ?: return@runAsync
                    val live = !task.isCompleted && task.deletedAt == null && !task.archived && task.recurrence?.paused != true
                    val stillThere = Notifications.isActive(context, Notifications.taskNotificationId(id))
                    if (com.horivya.app.domain.NotificationPolicy.shouldRepeat(
                            NotificationPrefs.repeatMinutes(context), repeated, stillThere, live,
                        )
                    ) {
                        Notifications.showTaskReminder(context, task, alertAgain = true)
                        c.reminders.scheduleTaskRepeat(id, repeated + 1)
                    }
                }
                ACTION_ROUTINE_SNOOZE -> {
                    val id = intent.getLongExtra(EXTRA_ID, -1)
                    val routine = c.routines.getRoutine(id) ?: return@runAsync
                    val today = LogicalDay.today()
                    if (!routine.paused && RoutineRepository.runsOn(routine, today)) {
                        val left = c.routines.getStepsWithChecks(id, today).count { !it.checked }
                        if (left > 0) Notifications.showRoutineReminder(context, routine, left)
                    }
                }
                ACTION_FOCUS -> c.focus.onTimerAlarm()
            }
        }
    }

    companion object {
        const val ACTION_TASK = "com.horivya.app.action.TASK_REMINDER"
        const val ACTION_ROUTINE = "com.horivya.app.action.ROUTINE_REMINDER"
        const val ACTION_FOCUS = "com.horivya.app.action.FOCUS_DONE"
        const val ACTION_TASK_REPEAT = "com.horivya.app.action.TASK_REMINDER_REPEAT"
        const val ACTION_ROUTINE_SNOOZE = "com.horivya.app.action.ROUTINE_SNOOZE"
        const val EXTRA_ID = "id"
        const val EXTRA_REPEAT_COUNT = "repeat_count"
        private const val EARLY_TOLERANCE_MS = 60_000L
    }
}

/** Buttons on task/routine notifications: complete, snooze, unfinished-tomorrow, routine done. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = (context.applicationContext as HorivyaApp).container
        val id = intent.getLongExtra(EXTRA_TASK_ID, -1)
        val routineId = intent.getLongExtra(EXTRA_ROUTINE_ID, -1)
        val expected = intent.getLongExtra(EXTRA_EXPECTED_DUE, Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE }?.let(LocalDate::ofEpochDay)
        if (id >= 0) {
            Notifications.cancelTask(context, id)
            c.reminders.cancelTaskRepeat(id)
        }
        if (routineId >= 0) Notifications.cancelRoutine(context, routineId)
        runAsync {
            when (intent.action) {
                // expectedDue makes a second tap (or a stale notification) unable to complete the next occurrence.
                ACTION_COMPLETE -> c.tasks.complete(id, expectedDue = expected, checkExpected = true)
                ACTION_SNOOZE -> {
                    val task = c.tasks.get(id) ?: return@runAsync
                    if (!task.isCompleted && task.deletedAt == null && (expected == null || task.dueDate == expected)) {
                        c.tasks.snooze(id, System.currentTimeMillis() + NotificationPrefs.snoozeMinutes(context) * 60_000L)
                    }
                }
                // "Sin terminar: seguir mañana" — same use case as the in-app menu, mark included.
                ACTION_TOMORROW -> {
                    val task = c.tasks.get(id) ?: return@runAsync
                    if (!task.isCompleted && task.deletedAt == null && task.dueDate == expected) c.tasks.postponeUnfinished(id)
                }
                ACTION_ROUTINE_DONE -> c.routines.checkAll(routineId, LogicalDay.today())
                ACTION_ROUTINE_SNOOZE -> c.reminders.scheduleRoutineSnooze(routineId)
                ACTION_DISMISS -> Unit // repeat already cancelled above; dismissing means "seen"
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE = "complete"
        const val ACTION_SNOOZE = "snooze"
        const val ACTION_TOMORROW = "tomorrow"
        const val ACTION_DISMISS = "dismiss"
        const val ACTION_ROUTINE_DONE = "routine_done"
        const val ACTION_ROUTINE_SNOOZE = "routine_snooze"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_ROUTINE_ID = "routine_id"
        const val EXTRA_EXPECTED_DUE = "expected_due"
    }
}

/**
 * Re-arms everything when alarms were lost or moved: reboot, app update, clock or time-zone change, and when the user
 * grants or revokes the exact-alarm permission.
 */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED) return
        val c = (context.applicationContext as HorivyaApp).container
        runAsync {
            val catchUp = action == Intent.ACTION_BOOT_COMPLETED ||
                action == Intent.ACTION_MY_PACKAGE_REPLACED
            c.reminders.rescheduleAll(catchUp = catchUp)
            // A running Pomodoro loses its alarm on reboot/clock change too: re-arm or finish it.
            runCatching { c.focus.restoreAfterSystemChange() }
            c.scheduleDailyWork()
            c.widgets.refreshAll()
        }
    }

    companion object {
        private val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
