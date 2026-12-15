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
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.horivya.app.R
import com.horivya.app.calendar.GoogleCalendarLink

@Composable
internal fun GoogleCalendarSettings(calendar: GoogleCalendarLink) {
    var enabled by remember(calendar) { mutableStateOf(calendar.enabled) }
    var available by remember(calendar) { mutableStateOf<Boolean?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            calendar.enabled = true
            enabled = true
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
        if (enabled && available == false && !calendar.hasPermission()) {
            TextButton(onClick = { request.launch(Manifest.permission.READ_CALENDAR) }) {
                Text(stringResource(R.string.google_calendar_connect))
            }
        }
        TextButton(onClick = {
            when {
                enabled -> { calendar.enabled = false; enabled = false }
                calendar.hasPermission() -> { calendar.enabled = true; enabled = true }
                else -> request.launch(Manifest.permission.READ_CALENDAR)
            }
        }) {
            Text(stringResource(if (enabled) R.string.google_calendar_disconnect else R.string.google_calendar_connect))
        }
    }
}
