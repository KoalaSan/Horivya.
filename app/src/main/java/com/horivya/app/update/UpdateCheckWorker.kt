package com.horivya.app.update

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
 * Background update check: every few hours asks GitHub for the newest version and announces a new one with a
 * notification, so the user hears about an update without opening the app. It does nothing until the user turns
 * automatic checks on, and each version is announced once (see [UpdatePolicy.notifyFor]). Tapping the
 * notification opens the app, where the on-open check shows the update popup with the release notes.
 *
 * Deliberately no network constraint: Horivya strips ACCESS_NETWORK_STATE from the manifest (and the build
 * forbids it), and since Android 14 scheduling a job with a network constraint without that permission throws
 * SecurityException — which crashed 0.0.49-alpha on startup. Offline, the check simply fails quietly and the
 * next run tries again.
 */
object UpdateCheckWork {
    private const val WORK = "update_check_v2"

    /** The 0.0.49-alpha work name, whose persisted network-constrained spec must be dropped. */
    private const val LEGACY_WORK = "update_check"

    /**
     * Cheap and idempotent; safe to call on every app start. Never throws: a failure to schedule the update
     * check must not take the app down with it.
     */
    fun schedule(context: Context) {
        runCatching {
            val workManager = WorkManager.getInstance(context)
            // Replace any spec persisted by 0.0.49-alpha before WorkManager tries to schedule it again.
            runCatching { workManager.cancelUniqueWork(LEGACY_WORK) }
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
                UpdatePolicy.BACKGROUND_CHECK_HOURS, TimeUnit.HOURS,
            ).build()
            workManager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}

class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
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
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // An update check must never crash the app; the next scheduled run tries again.
            Result.success()
        }
    }
}
