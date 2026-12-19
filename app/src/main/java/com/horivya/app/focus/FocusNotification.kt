package com.horivya.app.focus

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.reminders.Notifications
import kotlinx.coroutines.launch

/**
 * The ongoing focus notification (countdown + pause/resume/finish controls) and the end-of-phase
 * alert. No foreground service: the end is still the existing alarm, this only mirrors the state
 * the controller persists, so it can be rebuilt after process death.
 */
object FocusNotification {
    private const val ONGOING_ID = 5

    fun showOngoing(context: Context, state: FocusState) {
        if (!state.isActive || !Notifications.canPost(context)) return
        val title = context.getString(
            when {
                state.isPaused -> R.string.f101_notif_paused
                state.phase == FocusPhase.WORK -> R.string.f101_notif_work
                else -> R.string.f101_notif_break
            },
        )
        val text = when {
            // Private mode: the ongoing notification never carries the task title.
            state.phase == FocusPhase.WORK && state.taskTitle.isNotEmpty() &&
                com.horivya.app.reminders.PrivacyMode.isOn(context) ->
                context.getString(R.string.c105_private_task)
            state.phase == FocusPhase.WORK && state.taskTitle.isNotEmpty() -> state.taskTitle
            state.phase == FocusPhase.SHORT_BREAK -> context.getString(R.string.f101_phase_short_break)
            state.phase == FocusPhase.LONG_BREAK -> context.getString(R.string.f101_phase_long_break)
            else -> context.getString(R.string.f101_cycle, state.cycle, state.plan.cyclesBeforeLongBreak)
        }
        val builder = NotificationCompat.Builder(context, Notifications.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(state.isRunning)
            .setContentIntent(Notifications.openIntent(context, "horivya://focus", ONGOING_ID))
        state.endsAt?.let { ends ->
            builder.setWhen(ends).setUsesChronometer(true).setChronometerCountDown(true)
        }
        if (state.isRunning) {
            builder.addAction(R.drawable.ic_stat_horivya, context.getString(R.string.focus_pause), action(context, FocusActionReceiver.ACTION_PAUSE))
        } else {
            builder.addAction(R.drawable.ic_stat_horivya, context.getString(R.string.focus_resume), action(context, FocusActionReceiver.ACTION_RESUME))
        }
        builder.addAction(R.drawable.ic_stat_horivya, context.getString(R.string.f101_finish), action(context, FocusActionReceiver.ACTION_FINISH))
        post(context, ONGOING_ID, builder)
    }

    fun cancelOngoing(context: Context) = NotificationManagerCompat.from(context).cancel(ONGOING_ID)

    /** End-of-phase notice. Sound and vibration are played by [alert] so the user's toggles always win. */
    fun showPhaseDone(context: Context, title: String, text: String) {
        if (!Notifications.canPost(context)) return
        val builder = NotificationCompat.Builder(context, Notifications.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_horivya)
            .setColor(0xFF245C43.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(Notifications.openIntent(context, "horivya://focus", Notifications.FOCUS_NOTIFICATION_ID))
        post(context, Notifications.FOCUS_NOTIFICATION_ID, builder)
    }

    /** Optional end-of-phase sound and/or vibration, per the user's focus settings. */
    fun alert(context: Context, sound: Boolean, vibration: Boolean) {
        if (vibration) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
                }
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 220), -1))
            }
        }
        if (sound) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
        }
    }

    private fun action(context: Context, action: String): PendingIntent {
        val intent = Intent(context, FocusActionReceiver::class.java)
            .setAction(action)
            .setData("horivya://focus-action/$action".toUri())
        return PendingIntent.getBroadcast(
            context, action.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun post(context: Context, id: Int, builder: NotificationCompat.Builder) {
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post; nothing else to do.
        }
    }
}

/** Buttons on the ongoing focus notification: pause, resume, finish. */
class FocusActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = (context.applicationContext as HorivyaApp).container
        when (intent.action) {
            ACTION_PAUSE -> c.focus.pause()
            ACTION_RESUME -> c.focus.resume()
            ACTION_FINISH -> c.appScope.launch { c.focus.stop(completed = false) }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.horivya.app.action.FOCUS_PAUSE"
        const val ACTION_RESUME = "com.horivya.app.action.FOCUS_RESUME"
        const val ACTION_FINISH = "com.horivya.app.action.FOCUS_FINISH"
    }
}
