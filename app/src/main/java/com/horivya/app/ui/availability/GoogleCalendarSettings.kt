package com.horivya.app.ui.availability

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.horivya.app.R
import com.horivya.app.calendar.CalendarSyncResult
import com.horivya.app.calendar.GoogleCalendarInfo
import com.horivya.app.calendar.GoogleCalendarLink
import com.horivya.app.calendar.openGoogleCalendarApp
import com.horivya.app.calendar.openNewGoogleEvent
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Google Calendar settings: connect/disconnect with a permission explanation, which Google calendars to read,
 * which one tasks are published to, automatic-sync options, sync state and "sync now".
 *
 * Read-only is a valid connected state: events show and block planning even when write permission is denied;
 * only publishing tasks needs it. Without any Google account/calendar on the device the section explains that
 * instead of failing. [onSync] runs a full reconciliation (AppContainer.syncGoogleCalendarNow).
 */
@Composable
internal fun GoogleCalendarSettings(
    calendar: GoogleCalendarLink,
    onSync: (suspend () -> CalendarSyncResult)? = null,
    taskLists: List<Pair<Long, String>> = emptyList(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember(calendar) { mutableStateOf(calendar.enabled) }
    var autoSync by remember(calendar) { mutableStateOf(calendar.autoSync) }
    var removeWhenDone by remember(calendar) { mutableStateOf(calendar.removeWhenDone) }
    var calendars by remember(calendar) { mutableStateOf<List<GoogleCalendarInfo>?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var permissionDenied by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var syncResult by remember { mutableStateOf<CalendarSyncResult?>(null) }
    var lastSyncAt by remember(calendar) { mutableStateOf(calendar.lastSyncAt) }
    var excludedLists by remember(calendar) { mutableStateOf(calendar.excludedListIds()) }

    val writeRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { revision++ }
    val readRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDenied = false
            calendar.enabled = true
            enabled = true
            if (!calendar.hasWritePermission()) writeRequest.launch(Manifest.permission.WRITE_CALENDAR)
        } else {
            permissionDenied = true
        }
        revision++
    }
    LifecycleResumeEffect(calendar) { revision++; onPauseOrDispose {} }
    LaunchedEffect(enabled, revision) {
        calendars = if (enabled && calendar.hasPermission()) calendar.calendars() else null
        lastSyncAt = calendar.lastSyncAt
    }

    fun connect() {
        when {
            !calendar.hasPermission() -> readRequest.launch(Manifest.permission.READ_CALENDAR)
            else -> {
                permissionDenied = false
                calendar.enabled = true
                enabled = true
                if (!calendar.hasWritePermission()) writeRequest.launch(Manifest.permission.WRITE_CALENDAR)
                revision++
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.google_calendar_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.google_calendar_info), style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.gcal_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))

        if (!enabled) {
            Text(stringResource(R.string.gcal_connect_explain), style = MaterialTheme.typography.bodyMedium)
            if (permissionDenied) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.gcal_permission_denied), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { openAppSettings(context) }) {
                    Text(stringResource(R.string.gcal_open_app_settings))
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = ::connect, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.google_calendar_connect))
            }
            return@Column
        }

        // Connected (possibly read-only, possibly with permissions revoked since).
        when {
            !calendar.hasPermission() -> {
                Text(stringResource(R.string.google_calendar_unavailable), color = MaterialTheme.colorScheme.error)
                Row {
                    TextButton(onClick = { readRequest.launch(Manifest.permission.READ_CALENDAR) }) {
                        Text(stringResource(R.string.gcal_grant_read))
                    }
                    TextButton(onClick = { openAppSettings(context) }) {
                        Text(stringResource(R.string.gcal_open_app_settings))
                    }
                }
            }
            calendars == null -> CircularProgressIndicator(Modifier.padding(vertical = 8.dp))
            calendars!!.isEmpty() -> Text(stringResource(R.string.gcal_no_calendars))
            else -> {
                val list = calendars!!
                Text(stringResource(R.string.google_calendar_linked), color = MaterialTheme.colorScheme.primary)
                val accounts = list.map { it.accountName }.filter { it.isNotBlank() }.distinct()
                if (accounts.isNotEmpty()) {
                    Text(
                        stringResource(R.string.gcal_accounts, accounts.joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(
                        R.string.gcal_status_summary,
                        list.count { it.selectedForRead }, list.size,
                        list.firstOrNull { it.isWriteTarget }?.name ?: stringResource(R.string.gcal_status_no_target),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    TextButton(onClick = { openGoogleCalendarApp(context) }) {
                        Text(stringResource(R.string.gcal_open_calendar))
                    }
                    TextButton(onClick = { openNewGoogleEvent(context) }) {
                        Text(stringResource(R.string.gcal_new_event))
                    }
                }
                if (!calendar.hasWritePermission()) {
                    Text(stringResource(R.string.gcal_read_only_note), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { writeRequest.launch(Manifest.permission.WRITE_CALENDAR) }) {
                        Text(stringResource(R.string.gcal_grant_write))
                    }
                } else if (list.none { it.writable }) {
                    Text(stringResource(R.string.gcal_no_writable), style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.gcal_read_section), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.gcal_read_section_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                list.forEach { info ->
                    GoogleCalendarRow(
                        info = info,
                        canWrite = calendar.hasWritePermission(),
                        onReadSelected = { selected ->
                            scope.launch {
                                calendar.setReadSelected(info.id, selected)
                                revision++
                            }
                        },
                        onWriteTarget = {
                            calendar.setWriteTarget(info.id)
                            revision++
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.gcal_what_syncs_title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.gcal_what_syncs_info),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (taskLists.isNotEmpty()) {
            Text(
                stringResource(R.string.gcal_lists_info),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            taskLists.forEach { (listId, name) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = listId !in excludedLists,
                        onCheckedChange = { publish ->
                            calendar.setListExcluded(listId, !publish)
                            excludedLists = calendar.excludedListIds()
                        },
                    )
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        SwitchRow(
            title = stringResource(R.string.gcal_auto_sync),
            info = stringResource(R.string.gcal_auto_sync_info),
            checked = autoSync,
            onCheckedChange = { calendar.autoSync = it; autoSync = it },
        )
        SwitchRow(
            title = stringResource(R.string.gcal_remove_on_done),
            info = stringResource(R.string.gcal_remove_on_done_info),
            checked = removeWhenDone,
            onCheckedChange = { calendar.removeWhenDone = it; removeWhenDone = it },
        )

        if (onSync != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                enabled = !syncing && calendar.hasPermission() && calendar.hasWritePermission(),
                onClick = {
                    syncing = true
                    syncResult = null
                    scope.launch {
                        syncResult = runCatching { onSync() }.getOrElse { CalendarSyncResult(0, 0, 0, "ERROR") }
                        lastSyncAt = calendar.lastSyncAt
                        syncing = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (syncing) R.string.gcal_syncing else R.string.gcal_sync_now))
            }
            syncResult?.let { result ->
                Text(
                    when (result.error) {
                        null -> stringResource(R.string.gcal_synced_detail, result.exported, result.removed, result.skipped)
                        "PERMISSION" -> stringResource(R.string.google_calendar_permission)
                        "NO_WRITABLE_CALENDAR" -> stringResource(R.string.google_calendar_no_writable)
                        else -> stringResource(R.string.google_calendar_sync_failed)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (syncResult == null && lastSyncAt > 0 && calendar.lastSyncError == null) {
                Text(
                    stringResource(
                        R.string.gcal_synced_detail,
                        calendar.lastSyncExported, calendar.lastSyncRemoved, calendar.lastSyncSkipped,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (syncResult == null && calendar.lastSyncError != null && calendar.lastSyncError != "DISABLED") {
                Text(
                    stringResource(R.string.gcal_last_sync_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                if (lastSyncAt > 0) {
                    stringResource(
                        R.string.gcal_last_sync,
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(lastSyncAt)),
                    )
                } else {
                    stringResource(R.string.gcal_never_synced)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.gcal_disconnect_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = {
            calendar.enabled = false
            enabled = false
            syncResult = null
            revision++
        }) {
            Text(stringResource(R.string.google_calendar_disconnect))
        }
    }
}

@Composable
private fun GoogleCalendarRow(
    info: GoogleCalendarInfo,
    canWrite: Boolean,
    onReadSelected: (Boolean) -> Unit,
    onWriteTarget: () -> Unit,
) {
    val notes = listOfNotNull(
        info.accountName.ifBlank { null },
        if (!info.visible) stringResource(R.string.gcal_calendar_hidden) else null,
        if (!info.syncsToGoogle) stringResource(R.string.gcal_calendar_not_synced) else null,
        if (!info.writable) stringResource(R.string.gcal_calendar_read_only) else null,
    ).joinToString(" · ")
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = info.selectedForRead, onCheckedChange = onReadSelected)
        Box(
            Modifier.size(14.dp).clip(CircleShape).background(
                info.colorArgb?.let { Color(it or 0xFF000000.toInt()) } ?: MaterialTheme.colorScheme.tertiary,
            ),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(info.name.ifBlank { info.accountName }, style = MaterialTheme.typography.bodyLarge)
            if (notes.isNotEmpty()) {
                Text(
                    notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (info.writable && canWrite) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RadioButton(selected = info.isWriteTarget, onClick = onWriteTarget)
                Text(
                    stringResource(R.string.gcal_write_here),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, info: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openAppSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
