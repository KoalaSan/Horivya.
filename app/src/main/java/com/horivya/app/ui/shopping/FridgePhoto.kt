package com.horivya.app.ui.shopping

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.ai.GeminiChatMessage
import com.horivya.app.ai.GeminiGateway
import com.horivya.app.ai.GeminiResult
import com.horivya.app.ai.GeminiSecureStore
import com.horivya.app.data.prefs.Settings
import com.horivya.app.ui.common.savedAppLanguage
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface FridgeStep {
    data object Intro : FridgeStep
    data class Consent(val bitmap: Bitmap) : FridgeStep
    data object Manual : FridgeStep
    data object Working : FridgeStep
    data class Proposal(val items: List<String>, val note: Int? = null) : FridgeStep
    data class Failed(val message: Int) : FridgeStep
}

/** Parses the model's one-product-per-line answer (also used for manual lines). */
internal fun parseFridgeItems(text: String): List<String> = text.lines()
    .map { it.trim().trimStart('-', '•', '*', ' ').replace(Regex("^\\d+[.)]\\s*"), "").trim() }
    .filter { it.length in 2..60 }
    .distinctBy { it.lowercase() }
    .take(30)

/**
 * Fridge photo → shopping proposal (1.0.5). The photo is only ever sent to Gemini
 * after the explicit consent dialog, every single time; nothing is added to the
 * list until the user confirms the editable proposal.
 */
@Composable
fun FridgePhotoDialog(
    settings: Settings,
    onDismiss: () -> Unit,
    onAdd: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val secure = remember { GeminiSecureStore(context) }
    val gateway = remember { GeminiGateway(secure) }
    var step by remember { mutableStateOf<FridgeStep>(FridgeStep.Intro) }
    var manualText by remember { mutableStateOf("") }
    val proposalNames = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val proposalChecked = remember { androidx.compose.runtime.mutableStateListOf<Boolean>() }
    fun showProposal(items: List<String>, note: Int? = null) {
        proposalNames.clear(); proposalNames.addAll(items)
        proposalChecked.clear(); proposalChecked.addAll(items.map { true })
        step = FridgeStep.Proposal(items, note)
    }

    fun model(): String? {
        if (!settings.geminiEnabled || secure.read().isNullOrBlank()) return null
        val m = if (settings.aiAutomaticModel) secure.automaticModel().orEmpty() else settings.geminiModel
        return m.takeIf { GeminiGateway.isChatCapableModel(it) }
    }

    fun prompt(manual: String?): String {
        val lang = savedAppLanguage(context)
        return if (lang == "en") {
            "Look at this fridge/pantry" + (manual?.let { " description: $it" } ?: " photo") +
                ". Suggest basic groceries that are missing or running low and should go on a shopping list. " +
                "Reply ONLY with one product name per line, no numbering, no explanations, at most 15 products. " +
                "If nothing is clearly missing, reply with an empty line."
        } else {
            "Mira esta " + (manual?.let { "descripción de nevera/despensa: $it" } ?: "foto de nevera/despensa") +
                ". Propón productos básicos que falten o se estén acabando para añadir a la lista de la compra. " +
                "Responde SOLO con un producto por línea, sin números ni explicaciones, máximo 15 productos. " +
                "Si no falta nada claro, responde con una línea vacía."
        }
    }

    fun sendPhoto(bitmap: Bitmap) {
        val m = model()
        if (m == null) { step = FridgeStep.Failed(R.string.b105_fridge_no_ai); return }
        step = FridgeStep.Working
        scope.launch {
            val base64 = withContext(Dispatchers.Default) {
                val side = maxOf(bitmap.width, bitmap.height)
                val scaled = if (side <= 1024) bitmap else Bitmap.createScaledBitmap(
                    bitmap, (bitmap.width * 1024f / side).toInt().coerceAtLeast(1),
                    (bitmap.height * 1024f / side).toInt().coerceAtLeast(1), true,
                )
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
            when (val r = gateway.describeImage(m, prompt(null), base64)) {
                is GeminiResult.Ok -> {
                    val items = parseFridgeItems(r.value)
                    if (items.isEmpty()) step = FridgeStep.Failed(R.string.b105_fridge_empty)
                    else showProposal(items)
                }
                is GeminiResult.Error -> step = FridgeStep.Failed(R.string.b105_fridge_error)
            }
        }
    }

    fun sendManual() {
        val text = manualText.trim()
        if (text.isEmpty()) return
        val m = model()
        if (m == null) {
            // Honest fallback without AI: the typed lines themselves become the editable proposal.
            val items = parseFridgeItems(text.replace(',', '\n'))
            if (items.isEmpty()) step = FridgeStep.Failed(R.string.b105_fridge_empty)
            else showProposal(items, R.string.b105_fridge_no_ai)
            return
        }
        step = FridgeStep.Working
        scope.launch {
            var answer = ""
            val r = gateway.chat(m, savedAppLanguage(context), listOf(GeminiChatMessage("user", prompt(text))), outputLimit = 1024) { answer += it }
            when (r) {
                is GeminiResult.Ok -> {
                    val items = parseFridgeItems(answer.ifBlank { r.value.text })
                    if (items.isEmpty()) step = FridgeStep.Failed(R.string.b105_fridge_empty)
                    else showProposal(items)
                }
                is GeminiResult.Error -> step = FridgeStep.Failed(R.string.b105_fridge_error)
            }
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) step = FridgeStep.Consent(bitmap)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
            }
            if (bitmap != null) step = FridgeStep.Consent(bitmap) else step = FridgeStep.Failed(R.string.b105_fridge_error)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(when (step) {
                is FridgeStep.Consent -> R.string.b105_fridge_consent_title
                is FridgeStep.Manual -> R.string.b105_fridge_manual_title
                is FridgeStep.Proposal -> R.string.b105_fridge_proposal_title
                else -> R.string.b105_fridge_title
            }))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (val s = step) {
                    FridgeStep.Intro -> {
                        Text(stringResource(R.string.b105_fridge_intro))
                        TextButton(onClick = { camera.launch(null) }) { Text(stringResource(R.string.b105_fridge_take)) }
                        TextButton(onClick = { gallery.launch("image/*") }) { Text(stringResource(R.string.b105_fridge_pick)) }
                        TextButton(onClick = { step = FridgeStep.Manual }) { Text(stringResource(R.string.b105_fridge_manual)) }
                    }
                    is FridgeStep.Consent -> {
                        Image(
                            s.bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        )
                        Text(stringResource(R.string.b105_fridge_consent_message))
                    }
                    FridgeStep.Manual -> {
                        OutlinedTextField(
                            value = manualText, onValueChange = { manualText = it.take(1000) },
                            placeholder = { Text(stringResource(R.string.b105_fridge_manual_hint)) },
                            minLines = 3, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FridgeStep.Working -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.padding(end = 12.dp))
                        Text(stringResource(R.string.b105_fridge_working))
                    }
                    is FridgeStep.Proposal -> ProposalEditor(s, proposalNames, proposalChecked)
                    is FridgeStep.Failed -> {
                        Text(stringResource(s.message))
                        TextButton(onClick = { step = FridgeStep.Manual }) { Text(stringResource(R.string.b105_fridge_manual)) }
                    }
                }
            }
        },
        confirmButton = {
            when (val s = step) {
                is FridgeStep.Consent -> TextButton(onClick = { sendPhoto(s.bitmap) }) {
                    Text(stringResource(R.string.b105_fridge_consent_send))
                }
                FridgeStep.Manual -> TextButton(onClick = ::sendManual, enabled = manualText.isNotBlank()) {
                    Text(stringResource(R.string.b105_fridge_manual_send))
                }
                is FridgeStep.Proposal -> {
                    val selected = proposalNames.filterIndexed { i, name -> proposalChecked.getOrElse(i) { true } && name.isNotBlank() }
                        .map { it.trim() }.distinctBy { it.lowercase() }
                    TextButton(onClick = { onAdd(selected) }, enabled = selected.isNotEmpty()) {
                        Text(stringResource(R.string.b105_fridge_add_selected))
                    }
                }
                else -> {}
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun ProposalEditor(
    step: FridgeStep.Proposal,
    names: androidx.compose.runtime.snapshots.SnapshotStateList<String>,
    checked: androidx.compose.runtime.snapshots.SnapshotStateList<Boolean>,
) {
    step.note?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
    Text(stringResource(R.string.b105_fridge_proposal_hint), style = MaterialTheme.typography.bodySmall)
    names.indices.forEach { i ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked.getOrElse(i) { true }, onCheckedChange = { if (i in checked.indices) checked[i] = it })
            OutlinedTextField(
                value = names[i],
                onValueChange = { names[i] = it.take(60) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
