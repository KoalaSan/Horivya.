package com.horivya.app.focus

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import com.horivya.app.domain.FocusRestorationPolicy
import com.horivya.app.reminders.NotificationPrefs

data class FocusOptions(val silenceSounds: Boolean = false, val muteVibration: Boolean = false, val doNotDisturb: Boolean = false)

/** Applies optional focus interruptions and restores only values that the user has not changed meanwhile. */
class FocusInterruptionController(private val context: Context) {
    private val prefs = context.getSharedPreferences("focus_interruptions", Context.MODE_PRIVATE)
    private val audio get() = context.getSystemService(AudioManager::class.java)
    private val notification get() = context.getSystemService(NotificationManager::class.java)

    fun apply(options: FocusOptions) {
        if (options.silenceSounds || options.muteVibration) {
            prefs.edit().putInt("ringer_before", audio.ringerMode).apply()
            runCatching { audio.ringerMode = AudioManager.RINGER_MODE_SILENT }
        }
        if (options.doNotDisturb && notification.isNotificationPolicyAccessGranted) {
            prefs.edit().putInt("filter_before", notification.currentInterruptionFilter).apply()
            runCatching { notification.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE) }
        }
        prefs.edit().putBoolean("active", true).apply()
    }

    fun canUseDoNotDisturb(): Boolean = notification.isNotificationPolicyAccessGranted

    /**
     * Smart Do Not Disturb (1.0.5), applied while a focus work session runs and
     * restored on pause/break/finish by [FocusController]:
     *  - always: Horivya's own alerts are posted silently (internal mirror read by
     *    Notifications), which needs no permission at all;
     *  - only with notification-policy access: the system interruption filter is set
     *    to PRIORITY (priority calls/alarms still get through) and restored after,
     *    unless the user changed it meanwhile.
     * Without that access other apps can still notify; the UI says so honestly and
     * offers [openDoNotDisturbSettings]. Idempotent: re-applying never overwrites
     * the remembered "before" values.
     */
    fun applySmart() {
        if (prefs.getBoolean("smart_active", false)) {
            NotificationPrefs.setFocusSilent(context, true)
            return
        }
        NotificationPrefs.setFocusSilent(context, true)
        if (notification.isNotificationPolicyAccessGranted) {
            prefs.edit().putInt("smart_filter_before", notification.currentInterruptionFilter).apply()
            runCatching { notification.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }
        }
        prefs.edit().putBoolean("smart_active", true).apply()
    }

    fun restoreSmart() {
        NotificationPrefs.setFocusSilent(context, false)
        if (!prefs.getBoolean("smart_active", false)) return
        val beforeFilter = prefs.getInt("smart_filter_before", -1)
        if (beforeFilter >= 0 && notification.isNotificationPolicyAccessGranted &&
            FocusRestorationPolicy.shouldRestore(
                notification.currentInterruptionFilter,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            )
        ) {
            runCatching { notification.setInterruptionFilter(beforeFilter) }
        }
        prefs.edit().remove("smart_active").remove("smart_filter_before").apply()
    }

    fun smartActive(): Boolean = prefs.getBoolean("smart_active", false)

    fun restore() {
        if (!prefs.getBoolean("active", false)) return
        val beforeRinger = prefs.getInt("ringer_before", -1)
        if (beforeRinger >= 0 && FocusRestorationPolicy.shouldRestore(audio.ringerMode, AudioManager.RINGER_MODE_SILENT)) runCatching { audio.ringerMode = beforeRinger }
        val beforeFilter = prefs.getInt("filter_before", -1)
        if (beforeFilter >= 0 && notification.isNotificationPolicyAccessGranted && FocusRestorationPolicy.shouldRestore(notification.currentInterruptionFilter, NotificationManager.INTERRUPTION_FILTER_NONE)) {
            runCatching { notification.setInterruptionFilter(beforeFilter) }
        }
        // Only the legacy keys: smart-DND state is owned by applySmart/restoreSmart.
        prefs.edit().remove("active").remove("ringer_before").remove("filter_before").apply()
    }

    fun openDoNotDisturbSettings() = context.startActivity(android.content.Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}
