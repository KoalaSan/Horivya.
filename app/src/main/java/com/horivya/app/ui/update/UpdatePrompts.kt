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
    AlertDialog(
        onDismissRequest = { if (!downloading && !backingUp) onLater() },
        properties = DialogProperties(dismissOnClickOutside = !downloading && !backingUp, dismissOnBackPress = !downloading && !backingUp),
        shape = MaterialTheme.shapes.extraLarge,
        icon = { DialogIcon(HorivyaGlyphs.Outlined.SystemUpdate) },
        title = { Text(stringResource(R.string.update_available_title, release.versionName)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.update_panel_versions, BuildConfig.VERSION_NAME, release.versionName),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        release.sizeBytes?.let {
                            Text(stringResource(R.string.update_panel_size, Formatter.formatFileSize(LocalContext.current, it)))
                        }
                    }
                }
                if (downloading) {
                    Spacer(Modifier.height(16.dp))
                    DownloadProgressContent(progress)
                }
                if (release.notes.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    ReleaseNotes(release.notes)
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.update_available_install_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val problem = when {
                    backingUp -> R.string.c105_preupdate_making to false
                    phase == UpdatePhase.BACKUP_FAILED -> R.string.c105_preupdate_failed to true
                    phase == UpdatePhase.NEEDS_INSTALL_PERMISSION ->
                        R.string.update_install_permission_text to false
                    phase == UpdatePhase.DOWNLOAD_FAILED -> R.string.update_download_error to true
                    phase == UpdatePhase.INSTALLER_UNAVAILABLE -> R.string.update_installer_error to true
                    readyToInstall -> R.string.update_ready_to_install to false
                    backupDone -> R.string.c105_preupdate_done to false
                    else -> null
                }
                if (problem != null) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                            .background(
                                if (problem.second) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                            )
                            .padding(12.dp),
                    ) {
                        Text(
                            stringResource(problem.first),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (problem.second) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = !downloading && !backingUp) {
                if (downloading || backingUp) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(
                            if (backingUp) R.string.c105_preupdate_making
                            else if (progress.verifying) R.string.update_panel_verifying else R.string.update_downloading,
                        ),
                    )
                } else {
                    Icon(HorivyaGlyphs.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(
                            when (phase) {
                                UpdatePhase.NEEDS_INSTALL_PERMISSION -> R.string.update_install_permission_button
                                UpdatePhase.BACKUP_FAILED -> R.string.c105_preupdate_retry
                                UpdatePhase.DOWNLOAD_FAILED -> R.string.update_retry_download
                                UpdatePhase.INSTALLER_UNAVAILABLE -> R.string.update_retry_install
                                UpdatePhase.READY -> if (readyToInstall) {
                                    R.string.update_install
                                } else {
                                    R.string.update_download
                                }
                            },
                        ),
                    )
                }
            }
        },
        dismissButton = {
            Row {
                if (phase == UpdatePhase.BACKUP_FAILED) {
                    TextButton(onClick = onContinueWithoutBackup, enabled = !backingUp) {
                        Text(stringResource(R.string.c105_preupdate_continue))
                    }
                } else {
                    TextButton(onClick = onSkip, enabled = !downloading && !backingUp) { Text(stringResource(R.string.update_skip)) }
                    TextButton(onClick = onLater, enabled = !downloading && !backingUp) { Text(stringResource(R.string.update_later)) }
                }
            }
        },
    )
}

/** Same status surface for manual checks; automatic checks stay silent until an actual offer. */
@Composable
private fun ManualCheckDialog(
    checking: Boolean,
    result: UpdateResult?,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val message = when {
        checking -> R.string.settings_update_checking
        result is UpdateResult.Failed -> R.string.update_failed
        result == UpdateResult.NoReleaseYet -> R.string.update_no_release
        else -> R.string.update_up_to_date
    }
    AlertDialog(
        onDismissRequest = { if (!checking) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !checking, dismissOnClickOutside = !checking),
        icon = { DialogIcon(HorivyaGlyphs.Outlined.SystemUpdate) },
        title = { Text(stringResource(R.string.settings_section_updates)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.update_available_installed, BuildConfig.VERSION_NAME))
                Text(stringResource(message))
                if (checking) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            if (!checking) {
                Button(onClick = if (result is UpdateResult.Failed) onRetry else onDismiss) {
                    Text(stringResource(if (result is UpdateResult.Failed) R.string.update_panel_retry else R.string.update_panel_close))
                }
            }
        },
        dismissButton = {
            if (!checking && result is UpdateResult.Failed) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) }
            }
        },
    )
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
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(progress = { animated }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.update_panel_percent, (fraction * 100).toInt()))
        }
        Text(
            progress.total?.let {
                stringResource(R.string.update_panel_bytes, Formatter.formatFileSize(context, progress.bytes), Formatter.formatFileSize(context, it))
            } ?: stringResource(R.string.update_panel_size, Formatter.formatFileSize(context, progress.bytes)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
