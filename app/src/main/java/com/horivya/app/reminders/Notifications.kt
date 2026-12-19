package com.horivya.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.horivya.app.MainActivity
import com.horivya.app.R
import com.horivya.app.data.db.RoutineEntity
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.UnfinishedTask
import com.horivya.app.ui.common.Formatters

/** Notification channels and builders. Every notification is plain and local; nothing leaves the device. */
object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_ROUTINES = "routines"
    const val CHANNEL_AGENDA = "daily_agenda"
    const val CHANNEL_FOCUS = "focus"
    const val CHANNEL_UPDATES = "updates"
    const val CHANNEL_BACKUPS = "backups"

    const val AGENDA_NOTIFICATION_ID = 1
    const val FOCUS_NOTIFICATION_ID = 2
    const val UPDATE_NOTIFICATION_ID = 3
    const val BACKUP_NOTIFICATION_ID = 4
    const val GROUP_SUMMARY_ID = 6
    const val TEST_NOTIFICATION_ID = 7
    private const val GROUP_TASKS = "horivya_tasks"

    // Ids for task and routine notifications are derived from their database ids in separate ranges.
    fun taskNotificationId(taskId: Long): Int = (1_000_000 + (taskId % 900_000_000)).toInt()
    fun routineNotificationId(routineId: Long): Int = (100 + (routineId % 900_000)).toInt()

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_reminders_desc)
                },
                NotificationChannel(CHANNEL_ROUTINES, context.getString(R.string.channel_routines), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_routines_desc)
                },
                NotificationChannel(CHANNEL_AGENDA, context.getString(R.string.channel_agenda), NotificationManager.IMPORTANCE_LOW).apply {
                    description = context.getString(R.string.channel_agenda_desc)
                },
                NotificationChannel(CHANNEL_FOCUS, context.getString(R.string.channel_focus), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_focus_desc)
                },
                NotificationChannel(CHANNEL_UPDATES, context.getString(R.string.channel_updates), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_updates_desc)
                },
                NotificationChannel(CHANNEL_BACKUPS, context.getString(R.string.channel_backups), NotificationManager.IMPORTANCE_LOW).apply {
                    description = context.getString(R.string.channel_backups_desc)
                },
            ),
        )
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Opens the app on a deep link such as horivya://task/12. */
    fun openIntent(context: Context, uri: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun actionIntent(context: Context, action: String, taskId: Long, expectedDue: Long?): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(action)
            .setData("horivya://task/$taskId/$action".toUri())
            .putExtra(NotificationActionReceiver.EXTRA_TASK_ID, taskId)
            .putExtra(NotificationActionReceiver.EXTRA_EXPECTED_DUE, expectedDue ?: Long.MIN_VALUE)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun routineActionIntent(context: Context, action: String, routineId: Long): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(action)
            .setData("horivya://routine/$routineId/$action".toUri())
            .putExtra(NotificationActionReceiver.EXTRA_ROUTINE_ID, routineId)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /**
     * Quiet hours and smart focus Do Not Disturb: the alert is still visible, but
     * silent and without heads-up. System Do Not Disturb always wins. Focus phase
     * alerts do not pass through here, so the end of a session still sounds.
     */
    private fun applyQuiet(context: Context, builder: NotificationCompat.Builder): NotificationCompat.Builder =
        if (NotificationPrefs.isQuietNow(context) || NotificationPrefs.focusSilent(context)) {
            builder.setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
        } else builder

    fun showTaskReminder(context: Context, task: TaskEntity, alertAgain: Boolean = false) {
        if (!canPost(context)) return
        val id = taskNotificationId(task.id)
        val due = task.dueDate?.let { Formatters.dueLabel(context, it, task.dueTime) }
        val privateMode = PrivacyMode.isOn(context)
        val unfinished = if (UnfinishedTask.isUnfinished(task)) context.getString(R.string.alerts102_unfinished) else null
        val notes = PrivacyMask.detail(privateMode, task.notes.lineSequence().firstOrNull())
        val text = listOfNotNull(unfinished, due, notes).joinToString(" · ")
        val snooze = NotificationPrefs.snoozeMinutes(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(PrivacyMask.title(privateMode, task.title, context.getString(R.string.c105_private_task)))
            .setContentText(text.ifEmpty { context.getString(R.string.notification_reminder_fallback) })
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(unfinished, due, PrivacyMask.detail(privateMode, task.notes)).joinToString("\n")))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setGroup(GROUP_TASKS)
            .setContentIntent(openIntent(context, "horivya://task/${task.id}", id))
            .setDeleteIntent(actionIntent(context, NotificationActionReceiver.ACTION_DISMISS, task.id, task.dueDate?.toEpochDay()))
            .setAutoCancel(true)
            .setOnlyAlertOnce(!alertAgain)
            .addAction(R.drawable.ic_check, context.getString(R.string.action_complete),
                actionIntent(context, NotificationActionReceiver.ACTION_COMPLETE, task.id, task.dueDate?.toEpochDay()))
            .addAction(R.drawable.ic_snooze, context.getString(R.string.alerts102_snooze_minutes, snooze),
                actionIntent(context, NotificationActionReceiver.ACTION_SNOOZE, task.id, task.dueDate?.toEpochDay()))
            .addAction(R.drawable.ic_event, context.getString(R.string.alerts102_unfinished_tomorrow),
                actionIntent(context, NotificationActionReceiver.ACTION_TOMORROW, task.id, task.dueDate?.toEpochDay()))
        post(context, id, applyQuiet(context, builder))
        refreshGroupSummary(context)
    }

    fun showRoutineReminder(context: Context, routine: RoutineEntity, stepCount: Int) {
        if (!canPost(context)) return
        val id = routineNotificationId(routine.id)
        val snooze = NotificationPrefs.snoozeMinutes(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ROUTINES)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(
                if (PrivacyMode.isOn(context)) context.getString(R.string.c105_private_routine)
                else "${routine.emoji} ${routine.name}",
            )
            .setContentText(context.resources.getQuantityString(R.plurals.routine_steps_count, stepCount, stepCount))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(GROUP_TASKS)
            .setContentIntent(openIntent(context, "horivya://routine/${routine.id}", id))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .addAction(R.drawable.ic_check, context.getString(R.string.alerts102_routine_done),
                routineActionIntent(context, NotificationActionReceiver.ACTION_ROUTINE_DONE, routine.id))
            .addAction(R.drawable.ic_snooze, context.getString(R.string.alerts102_snooze_minutes, snooze),
                routineActionIntent(context, NotificationActionReceiver.ACTION_ROUTINE_SNOOZE, routine.id))
        post(context, id, applyQuiet(context, builder))
        refreshGroupSummary(context)
    }

    /** Morning summary: at most three real lines, never a truncated task list. */
    fun showAgenda(context: Context, title: String, lines: List<String>) {
        if (!canPost(context)) return
        val style = NotificationCompat.InboxStyle()
        lines.take(3).forEach { style.addLine(it) }
        val builder = NotificationCompat.Builder(context, CHANNEL_AGENDA)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "")
            .setStyle(style)
            .setContentIntent(openIntent(context, "horivya://today", AGENDA_NOTIFICATION_ID))
            .setAutoCancel(true)
        post(context, AGENDA_NOTIFICATION_ID, applyQuiet(context, builder))
    }

    fun showFocusDone(context: Context, title: String, text: String) {
        if (!canPost(context)) return
        val builder = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent(context, "horivya://focus", FOCUS_NOTIFICATION_ID))
            .setAutoCancel(true)
        post(context, FOCUS_NOTIFICATION_ID, builder)
    }

    /** Announces a new Horivya version found by the background check; tapping it opens the app, where the update popup shows the notes. */
    fun showUpdateAvailable(context: Context, versionName: String, notes: String) {
        if (!canPost(context)) return
        val text = notes.lineSequence().firstOrNull { it.isNotBlank() }
            ?: context.getString(R.string.update_notification_text)
        val builder = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(context.getString(R.string.update_available_title, versionName))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notes.ifBlank { text }))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openIntent(context, "horivya://today", UPDATE_NOTIFICATION_ID))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
        post(context, UPDATE_NOTIFICATION_ID, applyQuiet(context, builder))
    }

    /** Gentle nudge when no backup has been made for a long time; tapping opens the backup screen. */
    fun showBackupReminder(context: Context, lastBackupAt: Long) {
        if (!canPost(context)) return
        val text = if (lastBackupAt <= 0L) context.getString(R.string.backup_reminder_never)
        else context.getString(
            R.string.backup_reminder_stale,
            ((System.currentTimeMillis() - lastBackupAt) / (24 * 60 * 60 * 1000L)).toInt(),
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_BACKUPS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(context.getString(R.string.backup_reminder_title))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent(context, "horivya://backup", BACKUP_NOTIFICATION_ID))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
        post(context, BACKUP_NOTIFICATION_ID, applyQuiet(context, builder))
    }

    /** Evening look-back/look-ahead: overdue, unfinished and tomorrow in one quiet summary. */
    fun showEveningSummary(context: Context, title: String, lines: List<String>) {
        if (!canPost(context) || lines.isEmpty()) return
        val style = NotificationCompat.InboxStyle()
        lines.take(6).forEach { style.addLine(it) }
        if (lines.size > 6) style.setSummaryText(context.getString(R.string.agenda_more, lines.size - 6))
        val builder = NotificationCompat.Builder(context, CHANNEL_AGENDA)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openIntent(context, "horivya://today", AGENDA_NOTIFICATION_ID + 10))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
        post(context, AGENDA_NOTIFICATION_ID + 10, applyQuiet(context, builder))
    }

    /** Settings diagnostic: proves permission, channel and sound/vibration exactly as Android will deliver them. */
    fun showTest(context: Context): Boolean {
        if (!canPost(context)) return false
        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(context.getString(R.string.alerts102_test_title))
            .setContentText(context.getString(R.string.alerts102_test_text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent(context, "horivya://today", TEST_NOTIFICATION_ID))
            .setAutoCancel(true)
        post(context, TEST_NOTIFICATION_ID, builder)
        return true
    }

    fun isActive(context: Context, notificationId: Int): Boolean = runCatching {
        context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == notificationId }
    }.getOrDefault(false)

    /** Channel importance as the user left it in Android settings (null before Android 8 / if deleted). */
    fun channelImportance(context: Context, channelId: String): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return context.getSystemService(NotificationManager::class.java).getNotificationChannel(channelId)?.importance
    }

    fun cancelRoutine(context: Context, routineId: Long) {
        NotificationManagerCompat.from(context).cancel(routineNotificationId(routineId))
        refreshGroupSummary(context)
    }

    private fun refreshGroupSummary(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val children = runCatching {
            nm.activeNotifications.count { it.notification.group == GROUP_TASKS && it.id != GROUP_SUMMARY_ID }
        }.getOrDefault(0)
        if (children < 2) {
            NotificationManagerCompat.from(context).cancel(GROUP_SUMMARY_ID)
            return
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(context.resources.getQuantityString(R.plurals.alerts102_group_title, children, children))
            .setContentText(context.getString(R.string.alerts102_group_text))
            .setGroup(GROUP_TASKS)
            .setGroupSummary(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent(context, "horivya://today", GROUP_SUMMARY_ID))
            .setAutoCancel(true)
        post(context, GROUP_SUMMARY_ID, builder)
    }

    fun cancelUpdate(context: Context) = NotificationManagerCompat.from(context).cancel(UPDATE_NOTIFICATION_ID)

    fun cancelTask(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(taskNotificationId(taskId))
        refreshGroupSummary(context)
    }

    private fun post(context: Context, id: Int, builder: NotificationCompat.Builder) {
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post; nothing else to do.
        }
    }
}
