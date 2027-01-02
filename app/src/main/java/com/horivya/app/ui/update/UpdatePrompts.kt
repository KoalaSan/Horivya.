package com.horivya.app.ui.update

import com.horivya.app.ui.common.HorivyaGlyphs

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.Surface
import android.text.format.Formatter
import com.horivya.app.update.UpdateResult
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.BuildConfig
import com.horivya.app.R
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.update.ReleaseInfo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class UpdatePromptsViewModel(private val c: AppContainer) : ViewModel() {
    val settings = c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val offer = c.updates.offer
    val manualChecking = c.updates.manualChecking
    val manualResult = c.updates.manualResult
    fun dismissManualResult() = c.updates.dismissManualResult()
    fun checkNow() { c.appScope.launch { c.updates.checkNow() } }

    /** Written in the app scope so the answer is stored even if the activity goes away right after the tap. */
    fun setUpdateCheck(enabled: Boolean) {
        c.appScope.launch { c.settings.setUpdateCheck(enabled) }
    }

    fun checkAutomaticallyIfDue() = c.updates.checkAutomaticallyIfDue()

    /** Automatic safety copy before an update; failure is reported, never hidden. */
    suspend fun createPreUpdateBackup(context: android.content.Context): Result<String> = try {
        val created = com.horivya.app.backup.BackupService(context.applicationContext, c)
            .createPreUpdateBackup()
        Result.success(created.name)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
    fun later() = c.updates.dismiss()
    fun skip(info: ReleaseInfo) = c.updates.skip(info)
}

/** Where the download/install flow stands; each state has its own explanation and next action in the dialog. */
internal enum class UpdatePhase { READY, NEEDS_INSTALL_PERMISSION, DOWNLOAD_FAILED, INSTALLER_UNAVAILABLE, BACKUP_FAILED }

/**
 * Hosted once by the root UI: asks the one-time update question on release builds, runs the automatic check on open
 * when the user agreed, and shows the update popup (also opened by "Check now" in Settings).
 *
 * Installing from inside the app needs Android's per-app "install unknown apps" allowance. When it is missing the
 * dialog explains it first and only then opens the system screen; coming back with the allowance granted retries
 * the install straight away, reusing the APK already in the cache instead of downloading it again. Download and
 * installer failures stay visible in the dialog with a retry, never as a passing snackbar.
 */
@Composable
fun UpdatePrompts() {
    val vm = horivyaViewModel { c, _ -> UpdatePromptsViewModel(c) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val offer by vm.offer.collectAsStateWithLifecycle()
    val manualChecking by vm.manualChecking.collectAsStateWithLifecycle()
    val manualResult by vm.manualResult.collectAsStateWithLifecycle()
    // Back on the question means "not now": it is asked again on the next start, not answered for the user.
    var consentPostponed by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(DownloadProgress(0, null)) }
    // Pre-update backup state for this release: done once, or explicitly waived after a failure.
    var backingUp by remember { mutableStateOf(false) }
    var backupDoneFor by rememberSaveable { mutableStateOf(0) }
    var backupWaivedFor by rememberSaveable { mutableStateOf(0) }
    var phaseName by rememberSaveable { mutableStateOf(UpdatePhase.READY.name) }
    val phase = UpdatePhase.valueOf(phaseName)
    // Set while the user is on the system "install unknown apps" screen, so returning can retry automatically.
    var awaitingInstallPermission by rememberSaveable { mutableStateOf(false) }

    // Automatic check on every app open (once per process in the controller), as soon as consent is known/on.
    LifecycleResumeEffect(settings?.updateCheck) {
        if (settings?.updateCheck == true) vm.checkAutomaticallyIfDue()
        onPauseOrDispose { }
    }
    val s = settings ?: return
    val release = offer

    // A different release starts clean; the cached-APK check below decides whether it is install-ready.
    LaunchedEffect(release?.versionCode) {
        if (!downloading) phaseName = UpdatePhase.READY.name
    }

    fun launchInstaller(file: File) {
        try {
            context.startActivity(UpdateInstaller.installIntent(context, file))
            phaseName = UpdatePhase.READY.name
            vm.later()
        } catch (e: ActivityNotFoundException) {
            phaseName = UpdatePhase.INSTALLER_UNAVAILABLE.name
        } catch (e: SecurityException) {
            phaseName = UpdatePhase.NEEDS_INSTALL_PERMISSION.name
        }
    }

    fun installOrDownload(info: ReleaseInfo) {
        if (downloading || backingUp) return
        // 1.0.5: a labelled pre-update backup first. If it fails the dialog warns
        // and only an explicit "continue without backup" tap proceeds.
        if (backupDoneFor != info.versionCode && backupWaivedFor != info.versionCode) {
            backingUp = true
            scope.launch {
                vm.createPreUpdateBackup(context)
                    .onSuccess {
                        backupDoneFor = info.versionCode
                        backingUp = false
                        installOrDownload(info)
                    }
                    .onFailure {
                        backingUp = false
                        phaseName = UpdatePhase.BACKUP_FAILED.name
                    }
            }
            return
        }
        val cached = UpdateInstaller.cachedApk(context, info.versionCode)
        if (cached != null) {
            if (UpdateInstaller.canInstallPackages(context)) {
                launchInstaller(cached)
            } else {
                phaseName = UpdatePhase.NEEDS_INSTALL_PERMISSION.name
            }
            return
        }
        downloading = true
        downloadProgress = DownloadProgress(0, info.sizeBytes)
        scope.launch {
            UpdateInstaller.download(
                context = context,
                url = info.downloadUrl,
                versionCode = info.versionCode,
                checksumUrl = info.checksumUrl,
                expectedSize = info.sizeBytes,
                onProgress = { downloadProgress = it },
            )
                .onSuccess { phaseName = UpdatePhase.READY.name }
                .onFailure { phaseName = UpdatePhase.DOWNLOAD_FAILED.name }
            downloading = false
        }
    }

    fun openInstallPermissionSettings() {
        awaitingInstallPermission = true
        try {
            context.startActivity(UpdateInstaller.unknownAppSourcesIntent(context))
        } catch (e: ActivityNotFoundException) {
            awaitingInstallPermission = false
            phaseName = UpdatePhase.INSTALLER_UNAVAILABLE.name
        } catch (e: SecurityException) {
            awaitingInstallPermission = false
            phaseName = UpdatePhase.INSTALLER_UNAVAILABLE.name
        }
    }

    // Back from the system allowance screen: install right away if it was granted, otherwise keep the
    // explanation (and the ready cached APK) in the dialog so the user can try again.
    LifecycleResumeEffect(release?.versionCode) {
        if (awaitingInstallPermission && release != null) {
            awaitingInstallPermission = false
            if (UpdateInstaller.canInstallPackages(context)) {
                installOrDownload(release)
            } else {
                phaseName = UpdatePhase.NEEDS_INSTALL_PERMISSION.name
            }
        }
        onPauseOrDispose { }
    }

    when {
        release != null -> {
            val readyToInstall = remember(release.versionCode, downloading, phase) {
                UpdateInstaller.cachedApk(context, release.versionCode) != null
            }
            UpdateAvailableDialog(
                release = release,
                downloading = downloading,
                progress = downloadProgress,
                backingUp = backingUp,
                backupDone = backupDoneFor == release.versionCode,
                phase = phase,
                readyToInstall = readyToInstall,
                onConfirm = {
                    when (phase) {
                        UpdatePhase.NEEDS_INSTALL_PERMISSION -> openInstallPermissionSettings()
                        // Retry the backup first; waiving it is the separate explicit button.
                        UpdatePhase.BACKUP_FAILED -> {
                            phaseName = UpdatePhase.READY.name
                            installOrDownload(release)
                        }
                        else -> installOrDownload(release)
                    }
                },
                onContinueWithoutBackup = {
                    backupWaivedFor = release.versionCode
                    phaseName = UpdatePhase.READY.name
                    installOrDownload(release)
                },
                onLater = vm::later,
                onSkip = { vm.skip(release) },
            )
        }
        manualChecking || manualResult != null -> ManualCheckDialog(
            checking = manualChecking,
            result = manualResult,
            onDismiss = vm::dismissManualResult,
            onRetry = vm::checkNow,
        )
        s.updateCheck == null && !consentPostponed -> UpdateConsentDialog(
            onAnswer = vm::setUpdateCheck,
            onPostpone = { consentPostponed = true },
        )
    }
}

@Composable
private fun UpdateConsentDialog(onAnswer: (Boolean) -> Unit, onPostpone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onPostpone,
        shape = MaterialTheme.shapes.extraLarge,
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = { DialogIcon(HorivyaGlyphs.Outlined.Update) },
        title = { Text(stringResource(R.string.update_consent_title)) },
        text = {
            Column {
                Text(stringResource(R.string.update_consent_text))
                Text(
                    stringResource(R.string.update_consent_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = { Button(onClick = { onAnswer(true) }) { Text(stringResource(R.string.update_consent_on)) } },
        dismissButton = { TextButton(onClick = { onAnswer(false) }) { Text(stringResource(R.string.update_consent_off)) } },
    )
}

/** Round tinted medallion behind a dialog icon, matching the empty-state illustration. */
@Composable
private fun DialogIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
    }
}

/**
 * Release notes as readable lines: the redundant "Horivya X.Y.Z" heading is dropped, "- item" lines become
 * bullets with a primary dot, and any other line stays as a paragraph.
 */
@Composable
private fun ReleaseNotes(notes: String) {
    val lines = notes.lineSequence().map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    if (lines.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.update_whats_new),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        lines.forEach { line ->
            val bullet = line.removePrefix("- ").removePrefix("• ").removePrefix("* ")
            if (bullet != line) {
                Row {
                    Box(
                        Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(bullet, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            } else {
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Unified Velunara-style status hero. The state label is visible even without color or motion. */
@Composable
private fun UpdateSheetHero(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, title: String, error: Boolean = false) {
    val compact = LocalConfiguration.current.screenHeightDp < 500
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(Modifier.size(if (compact) 56.dp else 96.dp), shape = RoundedCornerShape(if (compact) 20.dp else 32.dp),
            color = if (error) scheme.errorContainer else scheme.primaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (error) scheme.onErrorContainer else scheme.onPrimaryContainer, modifier = Modifier.size(if (compact) 28.dp else 48.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (error) scheme.error else scheme.primary, textAlign = TextAlign.Center)
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateAvailableDialog(
    release: ReleaseInfo,
    downloading: Boolean,
    progress: DownloadProgress,
    backingUp: Boolean,
    backupDone: Boolean,
    phase: UpdatePhase,
    readyToInstall: Boolean,
    onConfirm: () -> Unit,
    onContinueWithoutBackup: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
) {
    val busy = downloading || backingUp
    val currentBusy by rememberUpdatedState(busy)
    val error = phase == UpdatePhase.BACKUP_FAILED || phase == UpdatePhase.DOWNLOAD_FAILED || phase == UpdatePhase.INSTALLER_UNAVAILABLE
    val status = when {
        backingUp -> R.string.c105_preupdate_making
        downloading && progress.verifying -> R.string.update_panel_verifying
        downloading -> R.string.update_downloading
        phase == UpdatePhase.BACKUP_FAILED -> R.string.c105_preupdate_failed
        phase == UpdatePhase.NEEDS_INSTALL_PERMISSION -> R.string.update_install_permission_text
        phase == UpdatePhase.DOWNLOAD_FAILED -> R.string.update_download_error
        phase == UpdatePhase.INSTALLER_UNAVAILABLE -> R.string.update_installer_error
        readyToInstall -> R.string.update_ready_to_install
        else -> R.string.suite_update_available
    }
    val icon = when {
        error -> HorivyaGlyphs.Outlined.ErrorOutline
        readyToInstall -> HorivyaGlyphs.Outlined.CheckCircle
        backingUp || progress.verifying -> HorivyaGlyphs.Outlined.ShieldLeaf
        downloading -> HorivyaGlyphs.Outlined.Download
        else -> HorivyaGlyphs.Outlined.SystemUpdate
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { target -> target != SheetValue.Hidden || !currentBusy })
    ModalBottomSheet(onDismissRequest = { if (!busy) onLater() }, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            UpdateSheetHero(icon, stringResource(status), stringResource(R.string.update_available_title, release.versionName), error)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.update_panel_versions, BuildConfig.VERSION_NAME, release.versionName), style = MaterialTheme.typography.titleMedium)
                    release.sizeBytes?.let { Text(stringResource(R.string.update_panel_size, Formatter.formatFileSize(LocalContext.current, it)), style = MaterialTheme.typography.bodyMedium) }
                }
            }
            if (downloading || backingUp) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(16.dp)) {
                        if (downloading) DownloadProgressContent(progress)
                        else LinearProgressIndicator(Modifier.fillMaxWidth().height(10.dp))
                    }
                }
            }
            val problem = when {
                backingUp -> R.string.c105_preupdate_making to false
                phase == UpdatePhase.BACKUP_FAILED -> R.string.c105_preupdate_failed to true
                phase == UpdatePhase.NEEDS_INSTALL_PERMISSION -> R.string.update_install_permission_text to false
                phase == UpdatePhase.DOWNLOAD_FAILED -> R.string.update_download_error to true
                phase == UpdatePhase.INSTALLER_UNAVAILABLE -> R.string.update_installer_error to true
                readyToInstall -> R.string.update_ready_to_install to false
                backupDone -> R.string.c105_preupdate_done to false
                else -> null
            }
            if (problem != null) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
                    color = if (problem.second) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer) {
                    Text(stringResource(problem.first), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium,
                        color = if (problem.second) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            if (!busy) {
                Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(when (phase) {
                        UpdatePhase.NEEDS_INSTALL_PERMISSION -> R.string.update_install_permission_button
                        UpdatePhase.BACKUP_FAILED -> R.string.c105_preupdate_retry
                        UpdatePhase.DOWNLOAD_FAILED -> R.string.update_retry_download
                        UpdatePhase.INSTALLER_UNAVAILABLE -> R.string.update_retry_install
                        UpdatePhase.READY -> if (readyToInstall) R.string.update_install else R.string.update_download
                    }))
                }
                if (phase == UpdatePhase.BACKUP_FAILED) {
                    OutlinedButton(onClick = onContinueWithoutBackup, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.c105_preupdate_continue))
                    }
                }
                OutlinedButton(onClick = onLater, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.update_later))
                }
            }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (release.notes.isNotBlank()) ReleaseNotes(release.notes)
                    else {
                        Text(stringResource(R.string.update_whats_new), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.suite_update_no_notes))
                    }
                }
            }
            Text(stringResource(R.string.update_available_install_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Manual checks use the same anchored sheet; automatic checks stay silent until an actual offer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManualCheckDialog(checking: Boolean, result: UpdateResult?, onDismiss: () -> Unit, onRetry: () -> Unit) {
    val message = when {
        checking -> R.string.settings_update_checking
        result is UpdateResult.Failed -> R.string.update_failed
        result == UpdateResult.NoReleaseYet -> R.string.update_no_release
        else -> R.string.update_up_to_date
    }
    val failed = result is UpdateResult.Failed
    val busy by rememberUpdatedState(checking)
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || !busy })
    ModalBottomSheet(onDismissRequest = { if (!checking) onDismiss() }, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            UpdateSheetHero(if (failed) HorivyaGlyphs.Outlined.ErrorOutline else if (checking) HorivyaGlyphs.Outlined.SystemUpdate else HorivyaGlyphs.Outlined.CheckCircle,
                stringResource(message), stringResource(R.string.settings_section_updates), failed)
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(stringResource(R.string.update_available_installed, BuildConfig.VERSION_NAME), Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            }
            if (checking) LinearProgressIndicator(Modifier.fillMaxWidth().height(10.dp))
            else {
                if (result is UpdateResult.Failed) {
                    Text(stringResource(if (result.reachedServer) R.string.suite_update_metadata_failed else R.string.suite_update_network_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.update_panel_retry)) }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.update_panel_close)) }
            }
        }
    }
}

@Composable
internal fun DownloadProgressContent(progress: DownloadProgress) {
    val context = LocalContext.current
    val fraction = progress.fraction
    val animated by animateFloatAsState(fraction ?: 0f, label = "downloadProgress")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(if (progress.verifying) R.string.update_panel_verifying else R.string.update_downloading),
            style = MaterialTheme.typography.titleSmall,
        )
        if (progress.verifying || fraction == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth().height(10.dp))
        } else {
            LinearProgressIndicator(progress = { animated }, modifier = Modifier.fillMaxWidth().height(10.dp))
            Text(stringResource(R.string.update_panel_percent, (fraction * 100).toInt()))
        }
        if (!progress.verifying && progress.bytesPerSecond > 0) Text("${Formatter.formatFileSize(context, progress.bytesPerSecond)}/s", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            progress.total?.let {
                stringResource(R.string.update_panel_bytes, Formatter.formatFileSize(context, progress.bytes), Formatter.formatFileSize(context, it))
            } ?: stringResource(R.string.update_panel_size, Formatter.formatFileSize(context, progress.bytes)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
