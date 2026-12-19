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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.horivya.app.R
import com.horivya.app.ui.common.IconMedallion
import kotlinx.coroutines.delay

private enum class VoiceState { LISTENING, PROCESSING, EDITING, ERROR }

/** In-app dictation with partial text, provider diagnostics and safe recovery. */
@Composable
fun VoiceInputOverlay(
    visible: Boolean,
    autoSend: Boolean,
    timeoutSeconds: Int,
    preferOffline: Boolean,
    languageTag: String,
    onDismiss: () -> Unit,
    onResult: (String) -> Unit
) {
    // Leaving the overlay disposes this session, including its text and listener.
    if (!visible) return
    val context = LocalContext.current
    var state by remember { mutableStateOf(VoiceState.LISTENING) }
    var text by remember { mutableStateOf("") }
    var audioLevel by remember { mutableFloatStateOf(0f) }
    var errorCode by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var finalResult by remember { mutableStateOf(false) }
    var baseText by remember { mutableStateOf("") }
    val recognizer = remember(context, preferOffline, retry) {
        runCatching {
            if (preferOffline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else null
        }.getOrNull()
    }
    var sessionActive by remember(recognizer) { mutableStateOf(true) }
    DisposableEffect(recognizer) { onDispose { sessionActive = false; recognizer?.cancel(); recognizer?.destroy() } }

    LaunchedEffect(visible, retry, recognizer, languageTag, timeoutSeconds) {
        if (!visible) { recognizer?.cancel(); return@LaunchedEffect }
        if (recognizer == null) { state = VoiceState.ERROR; errorCode = 0; return@LaunchedEffect }
        state = VoiceState.LISTENING; errorCode = 0; audioLevel = 0f; finalResult = false
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle) { state = VoiceState.LISTENING }
            override fun onBeginningOfSpeech() { state = VoiceState.LISTENING }
            override fun onRmsChanged(rmsdB: Float) { audioLevel = SpeechRecognitionSupport.rmsToLevel(rmsdB) }
            override fun onBufferReceived(buffer: ByteArray) {}
            override fun onEndOfSpeech() { state = VoiceState.PROCESSING }
            override fun onError(error: Int) { if (sessionActive) { errorCode = error; state = VoiceState.ERROR; audioLevel = 0f } }
            override fun onResults(results: Bundle) {
                if (!sessionActive || finalResult) return
                val heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                val finalText = SpeechRecognitionSupport.mergeTranscript(baseText, heard)
                if (heard.isBlank() && finalText.isBlank()) { errorCode = SpeechRecognizer.ERROR_NO_MATCH; state = VoiceState.ERROR }
                else if (heard.isBlank()) { errorCode = SpeechRecognizer.ERROR_NO_MATCH; state = VoiceState.ERROR }
                else { text = finalText; finalResult = true; state = VoiceState.EDITING; if (autoSend) onResult(finalText) }
            }
            override fun onPartialResults(partialResults: Bundle) {
                if (!sessionActive) return
                val partial = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotBlank() && !finalResult) {
                    text = SpeechRecognitionSupport.mergeTranscript(baseText, partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle) {}
        })
        val language = java.util.Locale.forLanguageTag(languageTag).toLanguageTag()
        try {
        recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            if (SpeechRecognitionSupport.supportsFormatting(Build.VERSION.SDK_INT)) {
                // Automatic punctuation where the platform recognizer supports it (API 33+).
                putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY)
            }
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
        })
        } catch (_: SecurityException) {
            errorCode = SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS; state = VoiceState.ERROR
            return@LaunchedEffect
        } catch (_: Exception) {
            errorCode = SpeechRecognizer.ERROR_CLIENT; state = VoiceState.ERROR
            return@LaunchedEffect
        }
        delay(timeoutSeconds.coerceIn(15, 180) * 1000L)
        if (state == VoiceState.LISTENING || state == VoiceState.PROCESSING) recognizer.stopListening()
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IconMedallion(
                    Icons.Filled.Mic,
                    toneIndex = if (state == VoiceState.LISTENING) 0 else 1,
                    size = 64.dp,
                    iconSize = 32.dp,
                )
                Text(
                    stringResource(statusText(state, errorCode, recognizer == null)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (state == VoiceState.LISTENING || state == VoiceState.PROCESSING) {
                    VoiceWave(level = audioLevel)
                    if (text.isBlank()) {
                        Text(
                            stringResource(R.string.voice109_listening_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (text.isNotBlank()) OutlinedTextField(text, { text = it; baseText = it }, label = { Text(stringResource(R.string.ai_voice_transcription)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (state == VoiceState.ERROR && text.isNotBlank()) Text(stringResource(R.string.ai_voice_recovered_text), color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state == VoiceState.ERROR && SpeechRecognitionSupport.canRetry(errorCode)) TextButton(onClick = { baseText = text; retry++ }) { Text(stringResource(R.string.ai_voice_retry)) }
                    if (text.isNotBlank() && (state == VoiceState.EDITING || state == VoiceState.ERROR)) Button(onClick = { onResult(text.trim()) }) { Text(stringResource(R.string.ai_voice_send)) }
                    TextButton(onClick = { recognizer?.cancel(); onDismiss() }) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        }
    }
}

private fun statusText(state: VoiceState, error: Int, unavailable: Boolean): Int = when {
    unavailable -> R.string.ai_voice_unavailable
    state == VoiceState.LISTENING -> R.string.ai_voice_listening
    state == VoiceState.PROCESSING -> R.string.ai_voice_processing
    state == VoiceState.EDITING -> R.string.ai_voice_editing
    error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.ai_voice_error_permission
    error == SpeechRecognizer.ERROR_AUDIO -> R.string.ai_voice_error_microphone
    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> R.string.ai_voice_error_silence
    error == SpeechRecognizer.ERROR_NO_MATCH -> R.string.ai_voice_error_no_match
    error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> R.string.ai_voice_error_network
    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> R.string.ai_voice_error_busy
    error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> R.string.ai_voice_error_language
    error == SpeechRecognizer.ERROR_SERVER || error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED || error == SpeechRecognizer.ERROR_CLIENT -> R.string.ai_voice_error_service
    else -> R.string.ai_voice_error_unknown
}

/** Seven bars that follow the recognizer RMS level, so speaking visibly moves the wave. */
@Composable
private fun VoiceWave(level: Float) {
    val weights = listOf(0.45f, 0.7f, 1f, 0.8f, 1f, 0.7f, 0.45f)
    Row(
        Modifier.height(36.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        weights.forEach { weight ->
            val fraction = (0.18f + level * weight * 0.82f).coerceIn(0.18f, 1f)
            Box(
                Modifier
                    .width(6.dp)
                    .height((36f * fraction).dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
