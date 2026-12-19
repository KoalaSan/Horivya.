package com.horivya.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.horivya.app.BuildConfig
import com.horivya.app.R
import com.horivya.app.report.CrashLog
import com.horivya.app.report.FeedbackReport
import com.horivya.app.report.FeedbackType

/**
 * «Enviar reporte»: type, description, steps, optional screenshot, non-sensitive
 * technical data and (only if ticked) the last crash log. The preview shows the
 * exact text; sending is share sheet, email or a prefilled GitHub issue, none of
 * which needs a token or includes tasks/notes/keys.
 */
@Composable
internal fun ReportDialog(onDismiss: () -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(FeedbackType.BUG) }
    var description by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var includeTechnical by remember { mutableStateOf(true) }
    val crash = remember { CrashLog.read(context) }
    var includeCrash by remember { mutableStateOf(false) }
    var screenshot by remember { mutableStateOf<Uri?>(null) }
    val pickScreenshot = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) screenshot = uri
    }
    val needDescription = stringResource(R.string.rep104_need_description)
    val noApp = stringResource(R.string.rep104_no_app)
    val title = FeedbackReport.title(type, description)
    val body = FeedbackReport.build(
        type = type,
        description = description,
        steps = steps,
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        androidRelease = Build.VERSION.RELEASE ?: "?",
        sdkInt = Build.VERSION.SDK_INT,
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        includeTechnical = includeTechnical,
        crashLog = if (includeCrash) crash else null,
    )

    fun send(intent: Intent) {
        if (description.isBlank()) {
            onError(needDescription)
            return
        }
        try {
            context.startActivity(intent)
            if (includeCrash) CrashLog.clear(context)
            onDismiss()
        } catch (_: ActivityNotFoundException) {
            onError(noApp)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(stringResource(R.string.rep104_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        FeedbackType.BUG to R.string.rep104_type_bug,
                        FeedbackType.IMPROVEMENT to R.string.rep104_type_improvement,
                        FeedbackType.IDEA to R.string.rep104_type_idea,
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = type == value,
                            onClick = { type = value },
                            label = { Text(stringResource(label)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                                .selectable(selected = type == value, role = Role.RadioButton) { type = value },
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(2000) },
                    label = { Text(stringResource(R.string.rep104_description)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = steps,
                    onValueChange = { steps = it.take(2000) },
                    label = { Text(stringResource(R.string.rep104_steps)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickScreenshot.launch("image/*") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(if (screenshot == null) R.string.rep104_attach else R.string.rep104_attached))
                    }
                    if (screenshot != null) {
                        TextButton(onClick = { screenshot = null }) {
                            Text(stringResource(R.string.rep104_remove_attach))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().selectable(selected = includeTechnical, role = Role.Checkbox) {
                        includeTechnical = !includeTechnical
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = includeTechnical, onCheckedChange = { includeTechnical = it })
                    Text(stringResource(R.string.rep104_technical), style = MaterialTheme.typography.bodyMedium)
                }
                if (crash != null) {
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = includeCrash, role = Role.Checkbox) {
                            includeCrash = !includeCrash
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = includeCrash, onCheckedChange = { includeCrash = it })
                        Text(stringResource(R.string.rep104_crash), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    stringResource(R.string.rep104_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(R.string.rep104_preview), style = MaterialTheme.typography.titleSmall)
                Text(body, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        if (screenshot != null) {
                            setType("image/*")
                            putExtra(Intent.EXTRA_STREAM, screenshot)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } else {
                            setType("text/plain")
                        }
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(REPORT_EMAIL))
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, body)
                    }
                    send(Intent.createChooser(share, title))
                }) { Text(stringResource(R.string.rep104_share)) }
                TextButton(onClick = {
                    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$REPORT_EMAIL")).apply {
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, body)
                    }
                    send(mail)
                }) { Text(stringResource(R.string.rep104_email)) }
                TextButton(onClick = {
                    val url = FeedbackReport.githubIssueUrl(BuildConfig.UPDATE_REPO, title, body)
                    send(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }) { Text(stringResource(R.string.rep104_github)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Where reports go; kept out of release notes on purpose. */
private const val REPORT_EMAIL = "nicriv18@gmail.com"
