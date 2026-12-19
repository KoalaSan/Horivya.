package com.horivya.app.reminders

import com.horivya.app.domain.LogicalDay
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.horivya.app.R
import com.horivya.app.HorivyaApp
import com.horivya.app.domain.UnfinishedTask
import com.horivya.app.ui.common.Formatters
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Two small once-a-day jobs, each re-enqueued for the next day when it runs. WorkManager keeps them across reboots and
 * lets Android batch them, which is fine because neither needs to-the-minute precision:
 *  - [DayRolloverWorker] just after midnight: refreshes widgets so "Today" means today, and empties old trash.
 *  - [DailyAgendaWorker] at the user's chosen time, when enabled: one quiet summary notification.
 */
object DailyWork {
    private const val ROLLOVER = "day_rollover"
    private const val AGENDA = "daily_agenda"
    private const val EVENING = "evening_summary"

    fun scheduleRollover(context: Context) {
        val now = LocalDateTime.now()
        // One minute after the user's day start (midnight by default).
        val next = LogicalDay.nextStart(now).plusMinutes(1)
        val request = OneTimeWorkRequestBuilder<DayRolloverWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis().coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(ROLLOVER, ExistingWorkPolicy.REPLACE, request)
    }

    fun scheduleAgenda(context: Context, enabled: Boolean, minuteOfDay: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(AGENDA)
            return
        }
        val now = LocalDateTime.now()
        var next = LogicalDay.today().atTime(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = OneTimeWorkRequestBuilder<DailyAgendaWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniqueWork(AGENDA, ExistingWorkPolicy.REPLACE, request)
    }

    fun scheduleEvening(context: Context, enabled: Boolean, minuteOfDay: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(EVENING)
            return
        }
        val now = LocalDateTime.now()
        var next = LogicalDay.today().atTime(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = OneTimeWorkRequestBuilder<EveningSummaryWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniqueWork(EVENING, ExistingWorkPolicy.REPLACE, request)
    }
}

class DayRolloverWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as HorivyaApp).container
        c.tasks.purgeTrashOlderThan(c.settings.current().trashRetentionDays)
        c.widgets.refreshAll()
        DailyWork.scheduleRollover(applicationContext)
        return Result.success()
    }
}

class DailyAgendaWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as HorivyaApp).container
        val settings = c.settings.current()
        if (settings.dailyAgendaEnabled) {
            val today = LogicalDay.today()
            val rows = c.tasks.observeDueOnOrBefore(today).first()
            val ctx = applicationContext
            if (rows.isNotEmpty()) {
                val overdue = rows.count { it.task.dueDate!!.isBefore(today) }
                val unfinished = rows.count { UnfinishedTask.isUnfinished(it.task) }
                val title = ctx.resources.getQuantityString(R.plurals.agenda_title, rows.size, rows.size) +
                    (if (overdue > 0) " · " + ctx.resources.getQuantityString(R.plurals.agenda_overdue, overdue, overdue) else "") +
                    (if (unfinished > 0) " · " + ctx.resources.getQuantityString(R.plurals.alerts102_unfinished_count, unfinished, unfinished) else "")
                val lines = rows.map { r ->
                    val time = r.task.dueTime?.let { Formatters.time(ctx, it) + "  " } ?: ""
                    val mark = if (UnfinishedTask.isUnfinished(r.task)) ctx.getString(R.string.alerts102_unfinished_prefix) else ""
                    mark + time + r.task.title
                }
                Notifications.showAgenda(ctx, title, lines)
            }
            DailyWork.scheduleAgenda(ctx, true, settings.dailyAgendaMinutes)
        }
        return Result.success()
    }
}

/** Evening summary: what is overdue/unfinished and what tomorrow brings. Quiet channel, no network constraint. */
class EveningSummaryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as HorivyaApp).container
        val settings = c.settings.current()
        if (settings.eveningSummaryEnabled) {
            val today = LogicalDay.today()
            val tomorrow = today.plusDays(1)
            val rows = c.tasks.observeDueOnOrBefore(tomorrow).first()
            val ctx = applicationContext
            val overdue = rows.filter { it.task.dueDate!!.isBefore(today) }
            val unfinished = rows.filter { UnfinishedTask.isUnfinished(it.task) }
            val tomorrowRows = rows.filter { it.task.dueDate == tomorrow }
            val lines = buildList {
                overdue.take(3).forEach { add(ctx.getString(R.string.alerts102_evening_overdue_line, it.task.title)) }
                unfinished.filter { it !in overdue }.take(3).forEach {
                    add(ctx.getString(R.string.alerts102_evening_unfinished_line, it.task.title))
                }
                tomorrowRows.take(4).forEach { r ->
                    val time = r.task.dueTime?.let { Formatters.time(ctx, it) + "  " } ?: ""
                    add(ctx.getString(R.string.alerts102_evening_tomorrow_line, time + r.task.title))
                }
            }
            if (lines.isNotEmpty()) {
                val title = ctx.getString(
                    R.string.alerts102_evening_title,
                    overdue.size, unfinished.size, tomorrowRows.size,
                )
                Notifications.showEveningSummary(ctx, title, lines)
            }
            DailyWork.scheduleEvening(ctx, true, settings.eveningSummaryMinutes)
        }
        return Result.success()
    }
}
