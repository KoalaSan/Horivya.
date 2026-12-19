package com.horivya.app.ui.settings

import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.AppContainer
import com.horivya.app.R
import com.horivya.app.backup.BackupCounts
import com.horivya.app.backup.BackupError
import com.horivya.app.backup.BackupFile
import com.horivya.app.backup.BackupReadResult
import com.horivya.app.backup.BackupService
import com.horivya.app.backup.DriveBackup
import com.horivya.app.backup.GoogleDriveBackup
import com.horivya.app.backup.IcsExporter
import com.horivya.app.backup.counts
import com.horivya.app.ui.common.LocalSnackbarHost
import com.horivya.app.ui.common.showMessage
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** What the backup screen is showing. */
sealed interface BackupUiState {
    data object Idle : BackupUiState
    data class Working(val what: Work) : BackupUiState
    data class Preview(val file: BackupFile, val current: BackupCounts, val restoreSettings: Boolean) : BackupUiState
    data class ReadFailed(val error: BackupError) : BackupUiState
    data class WriteFailed(val detail: String) : BackupUiState
    data class ImportFailed(val detail: String) : BackupUiState
    data class Exported(val counts: BackupCounts) : BackupUiState
    data class Created(val name: String, val driveWritten: Boolean = false, val driveError: String? = null) : BackupUiState
    data class Merged(val added: BackupCounts, val skipped: BackupCounts, val safetyName: String) : BackupUiState
    data class Replaced(val counts: BackupCounts, val safetyName: String) : BackupUiState
    data object Undone : BackupUiState

    enum class Work { EXPORTING, CALENDAR, READING, IMPORTING, CREATING }
}

class BackupViewModel(
    private val container: AppContainer,
    private val service: BackupService,
    private val appContext: android.content.Context,
) : ViewModel() {
    private val _state = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    /** Last-backup info, local copies and current counts shown at the top of the screen. */
    data class Info(
        val lastBackupAt: Long = 0,
        val lastBackupSize: Long = 0,
        val current: BackupCounts = BackupCounts(),
        val local: List<BackupService.LocalBackup> = emptyList(),
        val autoFrequency: String = "OFF",
        val retention: Int = 5,
        val drive: DriveBackup.State = DriveBackup.State(),
        val driveFiles: List<DriveBackup.DriveFile> = emptyList(),
        val google: GoogleDriveBackup.State = GoogleDriveBackup.State(),
        val googleFiles: List<GoogleDriveBackup.RemoteFile> = emptyList(),
    )

    private val _info = MutableStateFlow(Info())
    val info: StateFlow<Info> = _info.asStateFlow()

    init { refresh() }

    fun refresh() {
        container.appScope.launch {
            val s = container.settings.current()
            _info.value = Info(
                lastBackupAt = s.lastBackupAt,
                lastBackupSize = s.lastBackupSize,
                current = runCatching { service.currentCounts() }.getOrDefault(BackupCounts()),
                local = service.localBackups(),
                autoFrequency = s.backupAutoFrequency,
                retention = s.backupRetention,
                drive = runCatching { service.driveState() }.getOrDefault(DriveBackup.State()),
                driveFiles = runCatching { service.driveBackups() }.getOrDefault(emptyList()),
                google = runCatching { service.googleDriveState() }.getOrDefault(GoogleDriveBackup.State()),
                googleFiles = runCatching {
                    if (service.googleDriveState().connected) service.googleDriveBackups(interactive = false)
                    else emptyList()
                }.getOrDefault(emptyList()),
            )
        }
    }

    /** Work runs in the app scope: leaving the screen must not stop an import halfway through its follow-up steps. */
    private fun run(work: BackupUiState.Work, block: suspend () -> BackupUiState) {
        if (_state.value is BackupUiState.Working) return
        _state.value = BackupUiState.Working(work)
        container.appScope.launch {
            _state.value = try {
                block().also { refresh() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detail = e.message ?: e.javaClass.simpleName
                when (work) {
                    BackupUiState.Work.EXPORTING, BackupUiState.Work.CALENDAR, BackupUiState.Work.CREATING ->
                        BackupUiState.WriteFailed(detail)
                    BackupUiState.Work.READING -> BackupUiState.ReadFailed(BackupError.Unreadable(detail))
                    BackupUiState.Work.IMPORTING -> BackupUiState.ImportFailed(detail)
                }
            }
        }
    }

    fun export(uri: Uri) = run(BackupUiState.Work.EXPORTING) { BackupUiState.Exported(service.export(uri)) }

    fun createNow() = run(BackupUiState.Work.CREATING) {
        val retention = container.settings.current().backupRetention
        val created = service.createLocalBackup(BackupService.LocalBackup.Kind.MANUAL, retention)
        BackupUiState.Created(created.name, created.driveWritten, created.driveError)
    }

    /** Remembers the picked Drive folder, then writes the first copy there right away. */
    fun setDriveFolder(uri: Uri) = run(BackupUiState.Work.CREATING) {
        service.setDriveFolder(uri)
        val retention = container.settings.current().backupRetention
        val created = service.createLocalBackup(BackupService.LocalBackup.Kind.MANUAL, retention)
        BackupUiState.Created(created.name, created.driveWritten, created.driveError)
    }

    /** [onResolution] receives Google's picker intent; [onDone] gets null on success or an error kind name. */
    fun googleConnect(
        onResolution: (android.app.PendingIntent) -> Unit,
        onDone: (String?) -> Unit,
    ) {
        container.appScope.launch {
            try {
                service.googleDriveBeginConnect()
                runCatching { service.googleDriveBackupNow(interactive = false) }
                refresh()
                onDone(null)
            } catch (e: GoogleDriveBackup.NeedsResolution) {
                onResolution(e.pendingIntent)
            } catch (e: GoogleDriveBackup.DriveException) {
                refresh()
                onDone(e.kind.name)
            }
        }
    }

    fun googleFinishConnect(data: Intent?, onDone: (String?) -> Unit) {
        container.appScope.launch {
            try {
                service.googleDriveFinishConnect(data)
                runCatching { service.googleDriveBackupNow(interactive = false) }
                refresh()
                onDone(null)
            } catch (e: GoogleDriveBackup.DriveException) {
                refresh()
                onDone(e.kind.name)
            }
        }
    }

    fun googleBackupNow(onDone: (String?) -> Unit) = run(BackupUiState.Work.CREATING) {
        try {
            service.googleDriveBackupNow(interactive = true)
            onDone(null)
        } catch (e: GoogleDriveBackup.DriveException) {
            onDone(e.kind.name)
        }
        BackupUiState.Idle
    }

    fun googleDisconnect() {
        container.appScope.launch {
            runCatching { service.googleDriveDisconnect() }
            refresh()
        }
    }

    fun googleDeleteAll(onDone: (String?) -> Unit) {
        container.appScope.launch {
            try {
                service.googleDriveDeleteAll()
                refresh()
                onDone(null)
            } catch (e: GoogleDriveBackup.DriveException) {
                refresh()
                onDone(e.kind.name)
            }
        }
    }

    fun googleDelete(fileId: String) {
        container.appScope.launch {
            runCatching { service.googleDriveDelete(fileId) }
            refresh()
        }
    }

    fun googleOpen(fileId: String) = run(BackupUiState.Work.READING) {
        when (val result = service.readGoogleDrive(fileId)) {
            is BackupReadResult.Failure -> BackupUiState.ReadFailed(result.error)
            is BackupReadResult.Success -> BackupUiState.Preview(
                file = result.file,
                current = service.currentCounts(),
                restoreSettings = result.file.settings != null,
            )
        }
    }

    fun clearDriveFolder() {
        container.appScope.launch {
            runCatching { service.clearDriveFolder() }
            refresh()
        }
    }

    fun openLocal(name: String) = run(BackupUiState.Work.READING) {
        when (val result = service.readLocal(name)) {
            is BackupReadResult.Failure -> BackupUiState.ReadFailed(result.error)
            is BackupReadResult.Success -> BackupUiState.Preview(
                file = result.file,
                current = service.currentCounts(),
                restoreSettings = result.file.settings != null,
            )
        }
    }

    fun deleteLocal(name: String) {
        container.appScope.launch {
            service.deleteLocalBackup(name)
            refresh()
        }
    }

    fun setAutoFrequency(value: String) {
        _info.update { it.copy(autoFrequency = value) }
        container.appScope.launch {
            container.settings.setBackupAutoFrequency(value)
            com.horivya.app.backup.AutoBackupWork.schedule(appContext)
            refresh()
        }
    }

    fun setRetention(value: Int) {
        _info.update { it.copy(retention = value) }
        container.appScope.launch {
            container.settings.setBackupRetention(value)
            refresh()
        }
    }


    /** Calendar export reports through [onDone] (a count) instead of replacing the screen state. */
    fun exportCalendar(uri: Uri, onDone: (Int) -> Unit) = run(BackupUiState.Work.CALENDAR) {
        val n = service.exportCalendar(uri)
        onDone(n)
        BackupUiState.Idle
    }

    fun open(uri: Uri) = run(BackupUiState.Work.READING) {
        when (val result = service.read(uri)) {
            is BackupReadResult.Failure -> BackupUiState.ReadFailed(result.error)
            is BackupReadResult.Success -> BackupUiState.Preview(
                file = result.file,
                current = service.currentCounts(),
                restoreSettings = result.file.settings != null,
            )
        }
    }

    fun setRestoreSettings(value: Boolean) {
        val s = _state.value as? BackupUiState.Preview ?: return
        _state.value = s.copy(restoreSettings = value && s.file.settings != null)
    }

    fun merge() {
        val p = _state.value as? BackupUiState.Preview ?: return
        run(BackupUiState.Work.IMPORTING) {
            val (plan, safety) = service.merge(p.file, p.restoreSettings)
            BackupUiState.Merged(plan.added, plan.skipped, safety)
        }
    }

    fun replace() {
        val p = _state.value as? BackupUiState.Preview ?: return
        run(BackupUiState.Work.IMPORTING) {
            val (counts, safety) = service.replace(p.file, p.restoreSettings)
            BackupUiState.Replaced(counts, safety)
        }
    }

    fun undoImport(safetyName: String) = run(BackupUiState.Work.IMPORTING) {
        service.undoImport(safetyName)
        BackupUiState.Undone
    }

    fun dismiss() {
        if (_state.value !is BackupUiState.Working) _state.value = BackupUiState.Idle
    }
}

@Composable
fun BackupScreen(nav: AppNavigator) {
    val appContext = LocalContext.current.applicationContext
    val resources = LocalResources.current
    val vm = horivyaViewModel { c, _ -> BackupViewModel(c, BackupService(appContext, c), appContext) }
    val state by vm.state.collectAsStateWithLifecycle()
    val info by vm.info.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    var confirmReplace by rememberSaveable { mutableStateOf(false) }
    var confirmDeleteLocal by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmGoogleDisconnect by rememberSaveable { mutableStateOf(false) }
    var confirmGoogleDeleteAll by rememberSaveable { mutableStateOf(false) }
    var showDeniedHelp by rememberSaveable { mutableStateOf(false) }

    fun googleErrorMessage(kind: String?): String = when (kind) {
        null -> resources.getString(R.string.gdrive_uploaded)
        "NO_PLAY_SERVICES" -> resources.getString(R.string.gdrive_err_no_play_services)
        "DENIED" -> resources.getString(R.string.gdrive_err_denied)
        "CANCELLED" -> resources.getString(R.string.gdrive_err_cancelled)
        "NETWORK" -> resources.getString(R.string.gdrive_err_network)
        "QUOTA" -> resources.getString(R.string.gdrive_err_quota)
        "AUTH" -> resources.getString(R.string.gdrive_err_auth)
        else -> resources.getString(R.string.gdrive_err_generic, kind)
    }

    fun shareLocal(name: String) {
        val file = java.io.File(java.io.File(appContext.filesDir, "backups"), name)
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        appContext.startActivity(
            Intent.createChooser(intent, resources.getString(R.string.backup_share_title))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(uri)
    }
    val calendarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri != null) {
            vm.exportCalendar(uri) { n ->
                val message = if (n == 0) resources.getString(R.string.backup_calendar_empty)
                else resources.getQuantityString(R.plurals.backup_calendar_done, n, n)
                scope.showMessage(snackbar, message)
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.open(uri)
    }
    val driveFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setDriveFolder(uri)
    }
    val googleAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        vm.googleFinishConnect(result.data) { kind ->
            if (kind == "DENIED") showDeniedHelp = true
            scope.showMessage(snackbar, googleErrorMessage(kind))
        }
    }
    fun startGoogleConnect() {
        vm.googleConnect(
            onResolution = { pending ->
                googleAuthLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
            },
            onDone = { kind ->
                if (kind == "DENIED") showDeniedHelp = true
                scope.showMessage(snackbar, googleErrorMessage(kind))
            },
        )
    }

    val busy = state is BackupUiState.Working
    SettingsScaffold(title = stringResource(R.string.backup_title), onBack = nav::back) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(bottom = 24.dp),
        ) {
            Row(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp))
                Text(
                    stringResource(R.string.backup_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }

            StatusCard(
                state = state,
                onDismiss = vm::dismiss,
                onToggleSettings = vm::setRestoreSettings,
                onMerge = vm::merge,
                onReplace = { confirmReplace = true },
                onUndo = vm::undoImport,
                onShare = ::shareLocal,
            )

            LastBackupCard(info = info, busy = busy, onCreateNow = vm::createNow)

            SettingsGroup(stringResource(R.string.backup_section_auto)) {
                Text(
                    stringResource(R.string.backup_auto_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "OFF" to R.string.backup_auto_off,
                        "DAILY" to R.string.backup_auto_daily,
                        "WEEKLY" to R.string.backup_auto_weekly,
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = info.autoFrequency == value,
                            onClick = { vm.setAutoFrequency(value) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.backup_retention), modifier = Modifier.weight(1f))
                    listOf(3, 5, 10).forEach { n ->
                        FilterChip(
                            selected = info.retention == n,
                            onClick = { vm.setRetention(n) },
                            label = { Text(n.toString()) },
                        )
                    }
                }
            }

            SettingsGroup(stringResource(R.string.gdrive_title)) {
                ActionBlock(
                    icon = Icons.Outlined.CloudUpload,
                    title = stringResource(R.string.gdrive_title),
                    text = stringResource(R.string.gdrive_summary),
                ) {
                    val google = info.google
                    when {
                        !google.playServicesAvailable -> Text(
                            stringResource(R.string.gdrive_err_no_play_services),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        google.connected -> {
                            Text(
                                if (google.accountEmail.isNotEmpty()) {
                                    stringResource(R.string.gdrive_connected_as, google.accountEmail)
                                } else {
                                    stringResource(R.string.gdrive_connected)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                when {
                                    google.needsReconnect -> stringResource(R.string.gdrive_needs_reconnect)
                                    google.lastBackupAt > 0 -> stringResource(
                                        R.string.gdrive_last,
                                        formatInstant(google.lastBackupAt),
                                        formatSize(google.lastBackupSize),
                                    )
                                    else -> stringResource(R.string.gdrive_never)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (google.needsReconnect) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            if (!google.needsReconnect && google.lastError.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.gdrive_error, google.lastError),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        when {
                            !info.google.connected -> Button(
                                onClick = { startGoogleConnect() },
                                enabled = !busy && info.google.playServicesAvailable,
                            ) { Text(stringResource(R.string.gdrive_connect)) }
                            info.google.needsReconnect -> Button(
                                onClick = { startGoogleConnect() },
                                enabled = !busy,
                            ) { Text(stringResource(R.string.gdrive_reconnect)) }
                            else -> Button(
                                onClick = {
                                    vm.googleBackupNow { kind ->
                                        scope.showMessage(snackbar, googleErrorMessage(kind))
                                    }
                                },
                                enabled = !busy,
                            ) { Text(stringResource(R.string.gdrive_backup_now)) }
                        }
                        if (info.google.connected) {
                            TextButton(onClick = { confirmGoogleDisconnect = true }, enabled = !busy) {
                                Text(stringResource(R.string.gdrive_disconnect), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    if (showDeniedHelp) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.gdrive103_denied_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            stringResource(R.string.gdrive103_denied_body),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            stringResource(R.string.gdrive103_denied_steps),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                runCatching {
                                    appContext.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://console.cloud.google.com/auth/audience"),
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                        ) { Text(stringResource(R.string.gdrive103_denied_open_console)) }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { driveFolderLauncher.launch(null) }) {
                            Text(stringResource(R.string.gdrive103_denied_use_folder))
                        }
                        Text(
                            stringResource(R.string.gdrive103_denied_folder_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        TextButton(onClick = { showDeniedHelp = false }) {
                            Text(stringResource(R.string.gdrive103_denied_dismiss))
                        }
                    }
                    if (info.google.connected) {
                        TextButton(onClick = { confirmGoogleDeleteAll = true }, enabled = !busy) {
                            Text(stringResource(R.string.gdrive_delete_all), color = MaterialTheme.colorScheme.error)
                        }
                        Text(
                            stringResource(R.string.gdrive_hidden_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                if (info.google.connected && info.googleFiles.isNotEmpty()) {
                    SettingsDivider()
                    Text(
                        stringResource(R.string.gdrive_files),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    info.googleFiles.forEach { file ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(formatInstant(file.modifiedAt), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${file.name} · ${formatSize(file.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(onClick = { vm.googleOpen(file.id) }, enabled = !busy) {
                                Text(stringResource(R.string.gdrive_restore))
                            }
                            TextButton(onClick = { vm.googleDelete(file.id) }, enabled = !busy) {
                                Text(stringResource(R.string.gdrive_delete_one), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            SettingsGroup(stringResource(R.string.backup_drive_section)) {
                ActionBlock(
                    icon = Icons.Outlined.CloudUpload,
                    title = stringResource(R.string.backup_drive_section),
                    text = stringResource(R.string.backup_drive_summary),
                ) {
                    val drive = info.drive
                    if (drive.configured) {
                        Text(
                            stringResource(R.string.backup_drive_folder, drive.folderName.ifEmpty { drive.treeUri }),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            when {
                                drive.permissionLost -> stringResource(R.string.backup_drive_permission_lost)
                                drive.lastBackupAt > 0 -> stringResource(
                                    R.string.backup_drive_last,
                                    formatInstant(drive.lastBackupAt),
                                    formatSize(drive.lastBackupSize),
                                )
                                else -> stringResource(R.string.backup_drive_never)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (drive.permissionLost) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        if (!drive.permissionLost && drive.lastError.isNotEmpty()) {
                            Text(
                                stringResource(R.string.backup_drive_error, drive.lastError),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { driveFolderLauncher.launch(null) }, enabled = !busy) {
                            Text(
                                stringResource(
                                    if (info.drive.configured) R.string.backup_drive_change
                                    else R.string.backup_drive_pick,
                                ),
                            )
                        }
                        if (info.drive.configured) {
                            TextButton(onClick = vm::clearDriveFolder, enabled = !busy) {
                                Text(stringResource(R.string.backup_drive_remove), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                if (info.drive.configured && !info.drive.permissionLost && info.driveFiles.isNotEmpty()) {
                    SettingsDivider()
                    Text(
                        stringResource(R.string.backup_drive_files),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    info.driveFiles.forEach { file ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(formatInstant(file.modifiedAt), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${file.name} · ${formatSize(file.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(onClick = { vm.open(Uri.parse(file.uri)) }, enabled = !busy) {
                                Text(stringResource(R.string.backup_drive_restore))
                            }
                        }
                    }
                }
            }

            SettingsGroup(stringResource(R.string.backup_section_local)) {
                if (info.local.isEmpty()) {
                    Text(
                        stringResource(R.string.backup_local_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                } else {
                    info.local.forEachIndexed { index, local ->
                        if (index > 0) SettingsDivider()
                        LocalBackupRow(
                            local = local,
                            busy = busy,
                            onRestore = { vm.openLocal(local.name) },
                            onShare = { shareLocal(local.name) },
                            onDelete = { confirmDeleteLocal = local.name },
                        )
                    }
                }
            }

            SettingsGroup(stringResource(R.string.backup_section_export)) {
                ActionBlock(
                    icon = Icons.Outlined.FileDownload,
                    title = stringResource(R.string.backup_export),
                    text = stringResource(R.string.backup_export_summary),
                ) {
                    Button(onClick = { exportLauncher.launch(BackupService.fileName(LocalDate.now())) }, enabled = !busy) {
                        Text(stringResource(R.string.backup_export_button))
                    }
                }
                Text(
                    stringResource(R.string.backup_no_key),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                SettingsDivider()
                ActionBlock(
                    icon = Icons.Outlined.CalendarMonth,
                    title = stringResource(R.string.backup_calendar),
                    text = stringResource(R.string.backup_calendar_summary),
                ) {
                    OutlinedButton(onClick = { calendarLauncher.launch(IcsExporter.fileName(LocalDate.now())) }, enabled = !busy) {
                        Text(stringResource(R.string.backup_calendar_button))
                    }
                }
            }

            SettingsGroup(stringResource(R.string.backup_section_restore)) {
                ActionBlock(
                    icon = Icons.Outlined.FileUpload,
                    title = stringResource(R.string.backup_import),
                    text = stringResource(R.string.backup_import_summary),
                ) {
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                        enabled = !busy,
                    ) { Text(stringResource(R.string.backup_import_button)) }
                }
            }
        }
    }

    val preview = state as? BackupUiState.Preview
    if (confirmReplace && preview != null) {
        val current = preview.current
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            shape = MaterialTheme.shapes.extraLarge,
            icon = { Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.backup_replace_title)) },
            text = {
                Column {
                    Text(
                        if (current.isEmpty) stringResource(R.string.backup_replace_nothing)
                        else stringResource(R.string.backup_replace_message, countsSummary(resources, current, Int.MAX_VALUE)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.backup_replace_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmReplace = false; vm.replace() }) {
                    Text(stringResource(R.string.backup_replace_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReplace = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    if (confirmGoogleDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmGoogleDisconnect = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.gdrive_disconnect_title)) },
            text = { Text(stringResource(R.string.gdrive_disconnect_message)) },
            confirmButton = {
                TextButton(onClick = { confirmGoogleDisconnect = false; vm.googleDisconnect() }) {
                    Text(stringResource(R.string.gdrive_disconnect), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmGoogleDisconnect = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (confirmGoogleDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmGoogleDeleteAll = false },
            shape = MaterialTheme.shapes.extraLarge,
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.gdrive_delete_title)) },
            text = { Text(stringResource(R.string.gdrive_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmGoogleDeleteAll = false
                    vm.googleDeleteAll { kind ->
                        scope.showMessage(
                            snackbar,
                            if (kind == null) resources.getString(R.string.gdrive_deleted)
                            else googleErrorMessage(kind),
                        )
                    }
                }) { Text(stringResource(R.string.gdrive_delete_all), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmGoogleDeleteAll = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    confirmDeleteLocal?.let { name ->
        val local = info.local.firstOrNull { it.name == name }
        AlertDialog(
            onDismissRequest = { confirmDeleteLocal = null },
            shape = MaterialTheme.shapes.extraLarge,
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.backup_delete_local_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_delete_local_message,
                        local?.let { formatInstant(it.createdAt) } ?: name,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteLocal = null
                    vm.deleteLocal(name)
                    scope.showMessage(snackbar, resources.getString(R.string.backup_deleted))
                }) { Text(stringResource(R.string.backup_delete_local), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteLocal = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun LastBackupCard(info: BackupViewModel.Info, busy: Boolean, onCreateNow: () -> Unit) {
    val resources = LocalResources.current
    val stale = info.lastBackupAt > 0 &&
        System.currentTimeMillis() - info.lastBackupAt >= 14L * 24 * 60 * 60 * 1000
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Header(
                Icons.Outlined.SettingsBackupRestore,
                stringResource(R.string.backup_last_title),
                MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                when {
                    info.lastBackupAt <= 0L -> stringResource(R.string.backup_last_never)
                    else -> stringResource(
                        R.string.backup_last_detail,
                        formatInstant(info.lastBackupAt),
                        formatSize(info.lastBackupSize),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (stale) {
                Text(
                    stringResource(R.string.backup_last_stale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (!info.current.isEmpty) {
                Text(
                    stringResource(R.string.backup_current_data, countsSummary(resources, info.current, 5)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onCreateNow, enabled = !busy) {
                Text(stringResource(R.string.backup_create_now))
            }
            Text(
                stringResource(R.string.backup_create_now_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun LocalBackupRow(
    local: BackupService.LocalBackup,
    busy: Boolean,
    onRestore: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val kind = stringResource(
        when (local.kind) {
            BackupService.LocalBackup.Kind.AUTO -> R.string.backup_kind_auto
            BackupService.LocalBackup.Kind.MANUAL -> R.string.backup_kind_manual
            BackupService.LocalBackup.Kind.PRE_IMPORT -> R.string.backup_kind_pre_import
        },
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(formatInstant(local.createdAt), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.backup_local_detail, kind, formatSize(local.sizeBytes), local.name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onRestore, enabled = !busy) {
                Text(stringResource(R.string.backup_restore_local))
            }
            OutlinedButton(onClick = onShare, enabled = !busy) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.backup_share))
            }
            TextButton(onClick = onDelete, enabled = !busy) {
                Text(stringResource(R.string.backup_delete_local), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

@Composable
private fun ActionBlock(icon: ImageVector, title: String, text: String, button: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(10.dp))
            button()
        }
    }
}

@Composable
private fun StatusCard(
    state: BackupUiState,
    onDismiss: () -> Unit,
    onToggleSettings: (Boolean) -> Unit,
    onMerge: () -> Unit,
    onReplace: () -> Unit,
    onUndo: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    if (state is BackupUiState.Idle) return
    val resources = LocalResources.current
    val error = state is BackupUiState.ReadFailed || state is BackupUiState.WriteFailed || state is BackupUiState.ImportFailed
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        val onColor = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
        Column(Modifier.padding(20.dp)) {
            when (state) {
                is BackupUiState.Working -> {
                    Text(
                        stringResource(
                            when (state.what) {
                                BackupUiState.Work.EXPORTING -> R.string.backup_working_export
                                BackupUiState.Work.CALENDAR -> R.string.backup_working_calendar
                                BackupUiState.Work.READING -> R.string.backup_working_read
                                BackupUiState.Work.IMPORTING -> R.string.backup_working_import
                                BackupUiState.Work.CREATING -> R.string.backup_working_create
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = onColor,
                    )
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }

                is BackupUiState.Preview -> {
                    val file = state.file
                    Header(Icons.Outlined.FileUpload, stringResource(R.string.backup_preview_title), onColor)
                    Text(
                        stringResource(R.string.backup_preview_from, formatInstant(file.exportedAt), file.appVersion.ifEmpty { "?" }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onColor,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        stringResource(R.string.backup_preview_version, file.version),
                        style = MaterialTheme.typography.bodySmall,
                        color = onColor,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    CountsList(file.counts, onColor)
                    if (!state.current.isEmpty) {
                        Text(
                            stringResource(
                                R.string.backup_preview_current,
                                countsSummary(resources, state.current, Int.MAX_VALUE),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = onColor,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.backup_safety_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = onColor,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        stringResource(R.string.backup_no_key),
                        style = MaterialTheme.typography.bodySmall,
                        color = onColor,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (file.settings != null) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .toggleable(value = state.restoreSettings, role = Role.Switch, onValueChange = onToggleSettings),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.backup_restore_settings), color = onColor, modifier = Modifier.weight(1f))
                            Switch(checked = state.restoreSettings, onCheckedChange = null)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.backup_merge_explain), style = MaterialTheme.typography.bodySmall, color = onColor)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.backup_replace_explain), style = MaterialTheme.typography.bodySmall, color = onColor)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onMerge) { Text(stringResource(R.string.backup_merge)) }
                        OutlinedButton(
                            onClick = onReplace,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) { Text(stringResource(R.string.backup_replace)) }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = onColor) }
                    }
                }

                is BackupUiState.ReadFailed -> {
                    val (title, message) = when (val e = state.error) {
                        BackupError.NotJson -> stringResource(R.string.backup_error_not_json_title) to stringResource(R.string.backup_error_not_json)
                        BackupError.WrongFormat -> stringResource(R.string.backup_error_format_title) to stringResource(R.string.backup_error_format)
                        is BackupError.NewerVersion -> stringResource(R.string.backup_error_newer_title) to
                            stringResource(R.string.backup_error_newer, e.version, BackupFile.VERSION)
                        is BackupError.Invalid -> stringResource(R.string.backup_error_invalid_title) to stringResource(R.string.backup_error_invalid)
                        is BackupError.Unreadable -> stringResource(R.string.backup_error_unreadable_title) to stringResource(R.string.backup_error_unreadable)
                    }
                    Header(Icons.Outlined.ErrorOutline, title, onColor)
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp))
                    val details = when (val e = state.error) {
                        is BackupError.Invalid -> e.problems
                        is BackupError.Unreadable -> listOf(e.detail).filter { it.isNotBlank() }
                        else -> emptyList()
                    }
                    Details(details, onColor)
                    DismissRow(onDismiss, onColor)
                }

                is BackupUiState.WriteFailed -> {
                    Header(Icons.Outlined.ErrorOutline, stringResource(R.string.backup_error_write_title), onColor)
                    Text(stringResource(R.string.backup_error_write), style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp))
                    Details(listOf(state.detail), onColor)
                    DismissRow(onDismiss, onColor)
                }

                is BackupUiState.ImportFailed -> {
                    Header(Icons.Outlined.ErrorOutline, stringResource(R.string.backup_error_import_title), onColor)
                    Text(stringResource(R.string.backup_error_import), style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp))
                    Details(listOf(state.detail), onColor)
                    DismissRow(onDismiss, onColor)
                }

                is BackupUiState.Exported -> {
                    Header(Icons.Outlined.CheckCircle, stringResource(R.string.backup_exported_title), onColor)
                    Text(
                        if (state.counts.isEmpty) stringResource(R.string.backup_exported_empty)
                        else stringResource(R.string.backup_exported, countsSummary(resources, state.counts, 4)),
                        style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp),
                    )
                    DismissRow(onDismiss, onColor)
                }

                is BackupUiState.Created -> {
                    Header(Icons.Outlined.CheckCircle, stringResource(R.string.backup_created), onColor)
                    if (state.driveWritten) {
                        Text(
                            stringResource(R.string.backup_drive_saved),
                            style = MaterialTheme.typography.bodyMedium, color = onColor,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    } else if (state.driveError != null) {
                        Text(
                            stringResource(R.string.backup_drive_failed, state.driveError),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(onClick = { onShare(state.name) }) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.backup_share))
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close), color = onColor) }
                    }
                }

                is BackupUiState.Undone -> {
                    Header(Icons.Outlined.CheckCircle, stringResource(R.string.backup_undone_title), onColor)
                    Text(
                        stringResource(R.string.backup_undone),
                        style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp),
                    )
                    DismissRow(onDismiss, onColor)
                }

                is BackupUiState.Merged -> {
                    Header(Icons.Outlined.CheckCircle, stringResource(R.string.backup_merged_title), onColor)
                    Text(
                        if (state.added.isEmpty) stringResource(R.string.backup_merged_nothing)
                        else stringResource(R.string.backup_merged_added, countsSummary(resources, state.added, Int.MAX_VALUE)),
                        style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp),
                    )
                    if (!state.skipped.isEmpty) {
                        Text(
                            stringResource(R.string.backup_merged_skipped, countsSummary(resources, state.skipped, Int.MAX_VALUE)),
                            style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    UndoRow(onUndo = { onUndo(state.safetyName) }, onDismiss = onDismiss, color = onColor)
                }

                is BackupUiState.Replaced -> {
                    Header(Icons.Outlined.CheckCircle, stringResource(R.string.backup_replaced_title), onColor)
                    Text(
                        if (state.counts.isEmpty) stringResource(R.string.backup_replaced_empty)
                        else stringResource(R.string.backup_replaced, countsSummary(resources, state.counts, Int.MAX_VALUE)),
                        style = MaterialTheme.typography.bodyMedium, color = onColor, modifier = Modifier.padding(top = 6.dp),
                    )
                    UndoRow(onUndo = { onUndo(state.safetyName) }, onDismiss = onDismiss, color = onColor)
                }

                BackupUiState.Idle -> {}
            }
        }
    }
}

@Composable
private fun Header(icon: ImageVector, title: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = color, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun Details(lines: List<String>, color: Color) {
    if (lines.isEmpty()) return
    Column(Modifier.padding(top = 10.dp)) {
        lines.forEach {
            Text("• $it", style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun DismissRow(onDismiss: () -> Unit, color: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close), color = color) }
    }
}

@Composable
private fun UndoRow(onUndo: () -> Unit, onDismiss: () -> Unit, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(onClick = onUndo) { Text(stringResource(R.string.backup_undo_import)) }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close), color = color) }
    }
}

@Composable
private fun CountsList(counts: BackupCounts, color: Color) {
    val lines = countLines(LocalResources.current, counts)
    if (lines.isEmpty()) {
        Text(stringResource(R.string.backup_preview_empty), style = MaterialTheme.typography.bodyMedium, color = color)
        return
    }
    Column {
        lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = color) }
    }
}

/** One localized line per non-empty kind of data, most important first. */
private fun countLines(r: Resources, c: BackupCounts): List<String> {
    fun line(id: Int, n: Int) = if (n > 0) r.getQuantityString(id, n, n) else null
    return listOfNotNull(
        line(R.plurals.backup_count_tasks, c.tasks),
        line(R.plurals.backup_count_lists, c.taskLists),
        line(R.plurals.backup_count_subtasks, c.subtasks),
        line(R.plurals.backup_count_reminders, c.reminders),
        line(R.plurals.backup_count_shopping_lists, c.shoppingLists),
        line(R.plurals.backup_count_shopping_items, c.shoppingItems),
        line(R.plurals.backup_count_routines, c.routines),
        line(R.plurals.backup_count_routine_steps, c.routineSteps),
        line(R.plurals.backup_count_templates, c.templates),
        line(R.plurals.backup_count_focus, c.focusSessions),
        line(R.plurals.backup_count_points, c.points),
        line(R.plurals.backup_count_availability, c.availabilityBlocks),
        line(R.plurals.backup_count_history, c.occurrenceLog + c.routineChecks),
        line(R.plurals.backup_count_suggestions, c.itemMemory),
    )
}

private fun countsSummary(resources: Resources, counts: BackupCounts, max: Int): String =
    countLines(resources, counts).take(max).joinToString(", ")

private fun formatInstant(millis: Long): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
