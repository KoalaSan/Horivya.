package com.horivya.app.ui.availability

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.horivya.app.R
import com.horivya.app.calendar.GoogleCalendarLink
import com.horivya.app.calendar.CalendarSyncResult
import kotlinx.coroutines.launch

@Composable
internal fun GoogleCalendarSettings(calendar: GoogleCalendarLink, onSync: (suspend () -> CalendarSyncResult)? = null) {
    var enabled by remember(calendar) { mutableStateOf(calendar.enabled) }
    var available by remember(calendar) { mutableStateOf<Boolean?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var syncMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val writeRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { calendar.enabled = true; enabled = true }
        revision++
    }
    val readRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (calendar.hasWritePermission()) { calendar.enabled = true; enabled = true }
            else writeRequest.launch(Manifest.permission.WRITE_CALENDAR)
        }
        revision++
    }
    LifecycleResumeEffect(calendar) { revision++; onPauseOrDispose {} }
    LaunchedEffect(enabled, revision) { available = if (enabled) calendar.isAvailable() else null }
    Column {
        Text(stringResource(R.string.google_calendar_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.google_calendar_info))
        if (enabled && available != null) {
            Text(stringResource(if (available == true) R.string.google_calendar_linked else R.string.google_calendar_unavailable))
        }
        if (enabled && available == false && (!calendar.hasPermission() || !calendar.hasWritePermission())) {
            TextButton(onClick = {
                if (!calendar.hasPermission()) readRequest.launch(Manifest.permission.READ_CALENDAR)
                else writeRequest.launch(Manifest.permission.WRITE_CALENDAR)
            }) {
                Text(stringResource(R.string.google_calendar_connect))
            }
        }
        TextButton(onClick = {
            when {
                enabled -> { calendar.enabled = false; enabled = false }
                !calendar.hasPermission() -> readRequest.launch(Manifest.permission.READ_CALENDAR)
                !calendar.hasWritePermission() -> writeRequest.launch(Manifest.permission.WRITE_CALENDAR)
                else -> { calendar.enabled = true; enabled = true }
            }
        }) {
            Text(stringResource(if (enabled) R.string.google_calendar_disconnect else R.string.google_calendar_connect))
        }
        if (enabled && calendar.hasPermission() && calendar.hasWritePermission() && onSync != null) {
            TextButton(onClick = {
                scope.launch {
                    syncMessage = null
                    val result = runCatching { onSync() }.getOrElse { CalendarSyncResult(0, 0, "ERROR") }
                    syncMessage = if (result.error == null) {
                        "${result.exported}|${result.skipped}"
                    } else result.error
                }
            }) { Text(stringResource(R.string.google_calendar_sync)) }
            syncMessage?.let { message ->
                val text = when {
                    message == "PERMISSION" -> stringResource(R.string.google_calendar_permission)
                    message == "NO_WRITABLE_CALENDAR" -> stringResource(R.string.google_calendar_no_writable)
                    message.contains("|") -> {
                        val values = message.split('|')
                        stringResource(R.string.google_calendar_synced, values[0].toIntOrNull() ?: 0, values.getOrNull(1)?.toIntOrNull() ?: 0)
                    }
                    else -> stringResource(R.string.google_calendar_sync_failed)
                }
                Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
