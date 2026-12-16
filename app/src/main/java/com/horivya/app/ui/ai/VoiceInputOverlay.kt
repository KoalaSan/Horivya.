package com.horivya.app.ui.ai

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.horivya.app.R
import com.horivya.app.ui.common.savedAppLanguage

/**
 * In-app speech overlay. Recognition runs through SpeechRecognizer, so no system activity
 * (the ugly Google recognizer dialog) is opened. The recognized text is shown editable;
 * [onResult] receives it when the user sends or when [autoSend] is enabled.
 */
@Composable
fun VoiceInputOverlay(
    visible: Boolean,
    autoSend: Boolean,
    onDismiss: () -> Unit,
    onResult: (String) -> Unit
) {
    val context = LocalContext.current
    var listening by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<String?>(null) }
    var noResult by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var partialText by remember { mutableStateOf("") }
    var retry by remember { mutableStateOf(0) }
    val recognizer = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }
    DisposableEffect(recognizer) { onDispose { recognizer?.destroy() } }
    LaunchedEffect(visible, retry, recognizer) {
        if (!visible || recognizer == null) {
            if (visible && recognizer == null) { listening = false; noResult = true }
            return@LaunchedEffect
        }
        listening = true
        noResult = false
        partialText = ""
        recognizer.cancel()
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                listening = false
                if (partialText.isNotBlank()) {
                    result = partialText
                    text = partialText
                    if (autoSend) onResult(partialText)
                } else {
                    noResult = true
                }
            }
            override fun onResults(results: Bundle) {
                val parts = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (parts != null && parts.isNotEmpty() && parts[0].isNotBlank()) {
                    result = parts[0].trim()
                    text = parts[0].trim()
                    partialText = text
                    listening = false
                    if (autoSend) onResult(result!!)
                }
            }
            override fun onPartialResults(partialResults: Bundle) {
                val partial = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotBlank() && result == null) {
                    partialText = partial
                    text = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle) {}
        }
        recognizer.setRecognitionListener(listener)
        val language = java.util.Locale.forLanguageTag(savedAppLanguage(context)).toLanguageTag()
        recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            // Do not force offline mode when the fallback recognizer has no
            // downloaded language pack; that otherwise produces false empty results.
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        })
    }
    LaunchedEffect(visible) {
        if (!visible) recognizer?.cancel()
    }
    if (!visible) return
    if (autoSend && result != null) return
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().padding(32.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (listening) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(stringResource(R.string.ai_voice_listening))
                } else if (noResult) {
                    Text(stringResource(R.string.ai_voice_no_result))
                    TextButton(onClick = { retry++ }) { Text(stringResource(R.string.ai_voice_retry)) }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                } else if (result != null) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(stringResource(R.string.ai_arg_title)) },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onResult(text) }) {
                            Text(stringResource(R.string.ai_voice_send))
                        }
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    }
                }
            }
        }
    }
}
