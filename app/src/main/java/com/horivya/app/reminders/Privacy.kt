package com.horivya.app.reminders

import android.content.Context

/**
 * Private mode (1.0.5): widgets and notifications show generic text instead of the
 * user's own titles. The preference lives in Settings (DataStore) and is mirrored
 * synchronously in [NotificationPrefs] so receivers and widget updates, which cannot
 * wait for DataStore, honour it immediately.
 */
object PrivacyMask {
    /** The real title, or [generic] when private mode is on. Blank stays blank. */
    fun title(privateMode: Boolean, real: String, generic: String): String =
        if (privateMode && real.isNotBlank()) generic else real

    fun titleOrNull(privateMode: Boolean, real: String?, generic: String): String? =
        real?.let { title(privateMode, it, generic) }

    /** Notes/details are dropped entirely in private mode, never truncated into view. */
    fun detail(privateMode: Boolean, real: String?): String? =
        if (privateMode) null else real?.takeIf { it.isNotBlank() }
}

object PrivacyMode {
    fun isOn(context: Context): Boolean = NotificationPrefs.privateMode(context)
}
