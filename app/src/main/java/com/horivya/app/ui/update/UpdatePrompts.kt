package com.horivya.app.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.BuildConfig
import com.horivya.app.R
import com.horivya.app.ui.common.LocalSnackbarHost
import com.horivya.app.ui.common.showMessage
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.update.ReleaseInfo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UpdatePromptsViewModel(private val c: AppContainer) : ViewModel() {
    val settings = c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val offer = c.updates.offer

    /** Written in the app scope so the answer is stored even if the activity goes away right after the tap. */
    fun setUpdateCheck(enabled: Boolean) {
        c.appScope.launch { c.settings.setUpdateCheck(enabled) }
    }

    fun checkAutomaticallyIfDue() = c.updates.checkAutomaticallyIfDue()
    fun later() = c.updates.dismiss()
    fun skip(info: ReleaseInfo) = c.updates.skip(info)
}

/**
 * Hosted once by the root UI: asks the one-time update question on release builds, runs the automatic check on open
 * when the user agreed, and shows the update popup (also opened by "Check now" in Settings).
 */
@Composable
fun UpdatePrompts() {
    val vm = horivyaViewModel { c, _ -> UpdatePromptsViewModel(c) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val offer by vm.offer.collectAsStateWithLifecycle()
    // Back on the question means "not now": it is asked again on the next start, not answered for the user.
    var consentPostponed by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    var downloading by rememberSaveable { mutableStateOf(false) }
    val downloadError = stringResource(R.string.update_download_error)
    val s = settings ?: return

    LaunchedEffect(s.updateCheck) {
        if (s.updateCheck == true) vm.checkAutomaticallyIfDue()
    }

    val release = offer
    when {
        release != null -> UpdateAvailableDialog(
            release = release,
            downloading = downloading,
            onDownload = {
                if (!downloading) {
                    downloading = true
                    scope.launch {
                        UpdateInstaller.download(context, release.downloadUrl, release.versionCode)
                            .onSuccess { context.startActivity(it); vm.later() }
                            .onFailure { scope.showMessage(snackbar, downloadError) }
                        downloading = false
                    }
                }
            },
            onLater = vm::later,
            onSkip = { vm.skip(release) },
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
        icon = { DialogIcon(Icons.Outlined.Update) },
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
private fun ReleaseNotes(notes: String, versionName: String) {
    val lines = notes.lineSequence().map { it.trim() }
        .filter { it.isNotEmpty() && !it.contains(versionName) }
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
private fun UpdateAvailableDialog(
    release: ReleaseInfo,
    downloading: Boolean,
    onDownload: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLater,
        shape = MaterialTheme.shapes.extraLarge,
        icon = { DialogIcon(Icons.Outlined.SystemUpdate) },
        title = { Text(stringResource(R.string.update_available_title, release.versionName)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.update_available_installed, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (release.notes.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    ReleaseNotes(release.notes, release.versionName)
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.update_available_install_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDownload, enabled = !downloading) {
                if (downloading) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_downloading))
                } else {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_download))
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onSkip, enabled = !downloading) { Text(stringResource(R.string.update_skip)) }
                TextButton(onClick = onLater, enabled = !downloading) { Text(stringResource(R.string.update_later)) }
            }
        },
    )
}
