package com.horivya.app.focus

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import com.horivya.app.domain.FocusRestorationPolicy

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

    fun restore() {
        if (!prefs.getBoolean("active", false)) return
        val beforeRinger = prefs.getInt("ringer_before", -1)
        if (beforeRinger >= 0 && FocusRestorationPolicy.shouldRestore(audio.ringerMode, AudioManager.RINGER_MODE_SILENT)) runCatching { audio.ringerMode = beforeRinger }
        val beforeFilter = prefs.getInt("filter_before", -1)
        if (beforeFilter >= 0 && notification.isNotificationPolicyAccessGranted && FocusRestorationPolicy.shouldRestore(notification.currentInterruptionFilter, NotificationManager.INTERRUPTION_FILTER_NONE)) {
            runCatching { notification.setInterruptionFilter(beforeFilter) }
        }
        prefs.edit().clear().apply()
    }

    fun openDoNotDisturbSettings() = context.startActivity(android.content.Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}
