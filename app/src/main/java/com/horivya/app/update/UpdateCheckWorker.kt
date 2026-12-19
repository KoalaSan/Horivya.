package com.horivya.app.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.horivya.app.HorivyaApp
import com.horivya.app.reminders.Notifications
import java.util.concurrent.TimeUnit

/**
 * Background update check: every few hours, when there is a connection, asks GitHub for the newest version and
 * announces a new one with a notification, so the user hears about an update without opening the app. It does
 * nothing until the user turns automatic checks on, and each version is announced once (see
 * [UpdatePolicy.notifyFor]). Tapping the notification opens the app, where the on-open check shows the update
 * popup with the release notes.
 */
object UpdateCheckWork {
    private const val WORK = "update_check"

    /** Cheap and idempotent; safe to call on every app start. */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            UpdatePolicy.BACKGROUND_CHECK_HOURS, TimeUnit.HOURS,
        )
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as HorivyaApp).container
        val settings = c.settings.current()
        if (!UpdatePolicy.isCheckDue(settings.updateCheck)) return Result.success()
        val result = UpdateChecker().check()
        if (result !is UpdateResult.Failed || result.reachedServer) {
            c.settings.setLastUpdateCheckAt(System.currentTimeMillis())
        }
        val info = UpdatePolicy.notifyFor(result, settings.skippedUpdateCode, settings.notifiedUpdateCode)
        if (info != null) {
            Notifications.createChannels(applicationContext)
            Notifications.showUpdateAvailable(applicationContext, info.versionName, info.notes)
            c.settings.setNotifiedUpdateCode(info.versionCode)
        } else if (result is UpdateResult.UpToDate) {
            // Already updated (or nothing newer): drop any announcement still sitting in the shade.
            Notifications.cancelUpdate(applicationContext)
        }
        return Result.success()
    }
}
