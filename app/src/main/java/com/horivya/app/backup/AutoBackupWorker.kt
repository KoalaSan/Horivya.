package com.horivya.app.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.horivya.app.HorivyaApp
import com.horivya.app.reminders.Notifications
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Daily local-backup check. When automatic backups are on (daily/weekly) and one is due, it writes a
 * local copy inside the app and prunes old ones to the user's retention. When they are off and the
 * last backup is more than [STALE_DAYS] old (or never happened and there is data), it nudges at most
 * once a week. Deliberately no network constraint: Horivya strips ACCESS_NETWORK_STATE from the
 * manifest, and scheduling a network-constrained job without it crashed 0.0.49-alpha on startup.
 */
object AutoBackupWork {
    private const val WORK = "auto_backup_check"
    const val STALE_DAYS = 14L
    private const val REMINDER_EVERY_DAYS = 7L

    /** Cheap and idempotent; safe to call on every app start. Never throws. */
    fun schedule(context: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }

    /** Whether an automatic backup is due, given the frequency and the last backup time. Pure, for tests. */
    fun isDue(frequency: String, lastBackupAt: Long, now: Long): Boolean {
        val intervalDays = when (frequency) {
            "DAILY" -> 1L
            "WEEKLY" -> 7L
            else -> return false
        }
        return lastBackupAt <= 0L || now - lastBackupAt >= intervalDays * 24 * 60 * 60 * 1000L
    }

    /** Whether to nudge about a stale backup. Pure, for tests. */
    fun shouldRemind(lastBackupAt: Long, lastReminderAt: Long, now: Long, hasData: Boolean): Boolean {
        if (!hasData) return false
        val day = 24 * 60 * 60 * 1000L
        val stale = lastBackupAt <= 0L || now - lastBackupAt >= STALE_DAYS * day
        val remindedRecently = lastReminderAt > 0L && now - lastReminderAt < REMINDER_EVERY_DAYS * day
        return stale && !remindedRecently
    }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val c = (applicationContext as HorivyaApp).container
            val settings = c.settings.current()
            val now = System.currentTimeMillis()
            val service = BackupService(applicationContext, c)
            if (AutoBackupWork.isDue(settings.backupAutoFrequency, settings.lastBackupAt, now)) {
                service.createLocalBackup(BackupService.LocalBackup.Kind.AUTO, settings.backupRetention)
            } else if (settings.backupAutoFrequency == "OFF" &&
                AutoBackupWork.shouldRemind(
                    settings.lastBackupAt, settings.lastBackupReminderAt, now,
                    hasData = !service.currentCounts().isEmpty,
                )
            ) {
                Notifications.createChannels(applicationContext)
                Notifications.showBackupReminder(applicationContext, settings.lastBackupAt)
                c.settings.setLastBackupReminderAt(now)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A backup check must never crash the app; the next run tries again.
            Result.success()
        }
    }
}
