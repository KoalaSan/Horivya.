package com.horivya.app.reminders

import android.content.Context
import androidx.core.content.edit
import com.horivya.app.domain.NotificationPolicy
import java.time.LocalTime

/**
 * Synchronous mirror of the few alert settings receivers need before DataStore can be read.
 * SettingsRepository remains the source of truth and updates this mirror on every change.
 */
object NotificationPrefs {
    private const val PREFS = "notification_prefs"

    fun snoozeMinutes(context: Context): Int = NotificationPolicy.cleanSnooze(prefs(context).getInt("snooze", 15))
    fun repeatMinutes(context: Context): Int = NotificationPolicy.cleanRepeat(prefs(context).getInt("repeat", 0))

    fun isQuietNow(context: Context, time: LocalTime = LocalTime.now()): Boolean {
        val p = prefs(context)
        return NotificationPolicy.isQuiet(
            minuteOfDay = time.hour * 60 + time.minute,
            enabled = p.getBoolean("quiet_enabled", false),
            startMinute = p.getInt("quiet_start", 22 * 60),
            endMinute = p.getInt("quiet_end", 7 * 60),
        )
    }

    fun save(context: Context, snooze: Int? = null, repeat: Int? = null, quietEnabled: Boolean? = null, quietStart: Int? = null, quietEnd: Int? = null) {
        prefs(context).edit {
            snooze?.let { putInt("snooze", NotificationPolicy.cleanSnooze(it)) }
            repeat?.let { putInt("repeat", NotificationPolicy.cleanRepeat(it)) }
            quietEnabled?.let { putBoolean("quiet_enabled", it) }
            quietStart?.let { putInt("quiet_start", it.coerceIn(0, 1439)) }
            quietEnd?.let { putInt("quiet_end", it.coerceIn(0, 1439)) }
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
