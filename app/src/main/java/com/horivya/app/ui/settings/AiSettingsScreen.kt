package com.horivya.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsVoice
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.ai.GeminiGateway
import com.horivya.app.ai.AutomaticModelSelection
import com.horivya.app.ai.GeminiModel
import com.horivya.app.ai.GeminiResult
import com.horivya.app.ai.localized
import com.horivya.app.domain.LocalPlanningGateway
import com.horivya.app.domain.PlanningHorizon
import java.time.LocalDate
import com.horivya.app.data.prefs.Settings
import com.horivya.app.data.prefs.SettingsRepository
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.launch

private enum class AiSettingsPage { HOME, GEMINI, BEHAVIOR, VOICE, MEMORY, PLANNING, LIMITS, TOOLS, PRIVACY }

private val AI_TOOL_NAMES = com.horivya.app.ai.ToolRegistry.all().map { it.name }

@Composable
fun AiSettingsScreen(nav: AppNavigator) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val app = context.applicationContext as HorivyaApp
    val settings by app.container.settings.settings.collectAsStateWithLifecycle(Settings())
    val scope = rememberCoroutineScope()
    var pageName by rememberSaveable { mutableStateOf(AiSettingsPage.HOME.name) }
    var showKey by remember { mutableStateOf(false) }
    var revealKey by remember { mutableStateOf(false) }
    var geminiKeyLinkError by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf("") }
    var hasKey by remember { mutableStateOf(com.horivya.app.ai.GeminiSecureStore(context).read() != null) }
    var models by remember { mutableStateOf<List<GeminiModel>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var restore by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(false) }
    val secure = remember { com.horivya.app.ai.GeminiSecureStore(context) }
    val gateway = remember { GeminiGateway(secure) }
    var authorizedModels by remember { mutableStateOf(secure.automaticModels()) }
    var verifyModels by remember { mutableStateOf(false) }
    val page = runCatching { AiSettingsPage.valueOf(pageName) }.getOrDefault(AiSettingsPage.HOME)
    fun write(block: suspend SettingsRepository.() -> Unit) { scope.launch { app.container.settings.block() } }
    fun open(next: AiSettingsPage) { message = null; pageName = next.name }
    val title = if (page == AiSettingsPage.HOME) stringResource(R.string.ai_settings_title) else when (page) {
        AiSettingsPage.GEMINI -> stringResource(R.string.ai_settings_gemini)
        AiSettingsPage.BEHAVIOR -> stringResource(R.string.ai_settings_behavior)
        AiSettingsPage.VOICE -> stringResource(R.string.ai_settings_voice)
        AiSettingsPage.MEMORY -> stringResource(R.string.ai_settings_memory)
        AiSettingsPage.PLANNING -> stringResource(R.string.ai_settings_planning)
        AiSettingsPage.LIMITS -> stringResource(R.string.ai_settings_limits)
        AiSettingsPage.TOOLS -> stringResource(R.string.ai_settings_tools)
        AiSettingsPage.PRIVACY -> stringResource(R.string.ai_settings_privacy)
        AiSettingsPage.HOME -> stringResource(R.string.ai_settings_title)
    }
    SettingsScaffold(title = title, onBack = { if (page == AiSettingsPage.HOME) nav.back() else open(AiSettingsPage.HOME) }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (page == AiSettingsPage.HOME) {
                item { Text(stringResource(R.string.ai_settings_intro), Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item { AiCategory(R.string.ai_settings_gemini, R.string.ai_settings_gemini_summary, Icons.Outlined.AutoAwesome) { open(AiSettingsPage.GEMINI) } }
                item { AiCategory(R.string.ai_settings_behavior, R.string.ai_settings_behavior_summary, Icons.Outlined.Psychology) { open(AiSettingsPage.BEHAVIOR) } }
                item { AiCategory(R.string.ai_settings_voice, R.string.ai_settings_voice_summary, Icons.Outlined.SettingsVoice) { open(AiSettingsPage.VOICE) } }
                item { AiCategory(R.string.ai_settings_memory, R.string.ai_settings_memory_summary, Icons.Outlined.Memory) { open(AiSettingsPage.MEMORY) } }
                item { AiCategory(R.string.ai_settings_planning, R.string.ai_settings_planning_summary, Icons.Outlined.Schedule) { open(AiSettingsPage.PLANNING) } }
                item { AiCategory(R.string.ai_settings_limits, R.string.ai_settings_limits_summary, Icons.Outlined.DataUsage) { open(AiSettingsPage.LIMITS) } }
                item { AiCategory(R.string.ai_settings_tools, R.string.ai_settings_tools_summary, Icons.Outlined.Build) { open(AiSettingsPage.TOOLS) } }
                item { AiCategory(R.string.ai_settings_privacy, R.string.ai_settings_privacy_summary, Icons.Outlined.Security) { open(AiSettingsPage.PRIVACY) } }
                item { SettingsGroup(stringResource(R.string.ai_settings_restore), icon = Icons.Outlined.Refresh) { SettingsItem(stringResource(R.string.ai_settings_restore), stringResource(R.string.ai_settings_restore_summary), Icons.Outlined.Refresh, onClick = { restore = true }) } }
            } else when (page) {
                AiSettingsPage.GEMINI -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_gemini)) {
                        Text(stringResource(if (hasKey) R.string.ai_settings_key_saved else R.string.ai_settings_key_missing), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.gemini_key_steps_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.gemini_key_step_sign_in), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.gemini_key_step_create), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.gemini_key_step_copy), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.gemini_key_step_paste), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(enabled = !busy, onClick = { geminiKeyLinkError = !openGeminiKeyPage(context) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                            Text(stringResource(R.string.gemini_key_get_free))
                        }
                        if (geminiKeyLinkError) Text(stringResource(R.string.gemini_key_open_failed), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.error)
                        OutlinedButton(enabled = !busy, onClick = { showKey = true; keyDraft = ""; revealKey = false }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.ai_settings_key)) }
                        if (hasKey) TextButton(enabled = !busy, onClick = { secure.clear(); hasKey = false; authorizedModels = emptySet(); models = emptyList(); write { setGeminiEnabled(false); setAiAutomaticModel(false) } }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.ai_settings_remove_key)) }
                        SettingsItem(stringResource(R.string.ai_settings_load_models), message ?: stringResource(R.string.ai_settings_no_models), Icons.Outlined.Refresh, enabled = !busy, onClick = {
                            busy = true; message = null; scope.launch { when (val result = gateway.models()) { is GeminiResult.Ok -> { models = result.value; message = resources.getString(R.string.ai_settings_models_count, models.size) }; is GeminiResult.Error -> message = result.localized(context) }; busy = false }
                        })
                        if (busy) CircularProgressIndicator(Modifier.padding(16.dp))
                        SettingsItem(stringResource(R.string.ai_settings_model_selected, settings.geminiModel.removePrefix("models/").ifBlank { stringResource(R.string.ai_settings_no_models) }), settings.geminiModel.removePrefix("models/").ifBlank { stringResource(R.string.ai_settings_no_models) }, Icons.Outlined.AutoAwesome)
                        SettingsSwitch(stringResource(R.string.ai_auto_model), settings.aiAutomaticModel, { enabled ->
                            if (enabled && secure.automaticModel() == null) message = resources.getString(R.string.ai_auto_model_required)
                            else write { setAiAutomaticModel(enabled) }
                        }, summary = stringResource(R.string.ai_auto_model_summary), enabled = !busy && hasKey, icon = Icons.Outlined.AutoAwesome)
                        Text(stringResource(R.string.ai_auto_model_authorize), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        models.forEach { model ->
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(!settings.aiAutomaticModel && settings.geminiModel == model.name, enabled = !busy, onClick = { write { setGeminiModel(model.name); setGeminiEnabled(true); setAiAutomaticModel(false) } })
                                Text(model.displayName.ifBlank { model.name.removePrefix("models/") }, Modifier.weight(1f).padding(start = 8.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Checkbox(model.name in authorizedModels, enabled = !busy && (authorizedModels.size < 3 || model.name in authorizedModels), onCheckedChange = {
                                        secure.authorizeAutomaticModel(model.name, it); authorizedModels = secure.automaticModels()
                                    })
                                    Text(stringResource(R.string.ai_auto_model_allow), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Button(enabled = hasKey && !busy && models.any { it.name in authorizedModels }, onClick = { verifyModels = true }, modifier = Modifier.padding(16.dp)) { Text(stringResource(R.string.ai_auto_model_verify)) }
                        Button(enabled = hasKey && settings.geminiModel.isNotBlank() && !busy, onClick = { busy = true; scope.launch { when (val result = gateway.test(settings.geminiModel, com.horivya.app.ui.common.savedAppLanguage(context))) { is GeminiResult.Ok -> message = resources.getString(R.string.ai_settings_ready); is GeminiResult.Error -> message = result.localized(context) }; busy = false } }, modifier = Modifier.padding(16.dp)) { Text(stringResource(R.string.ai_settings_test)) }
                        message?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                    }
                }
                AiSettingsPage.BEHAVIOR -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_behavior)) {
                        ChoiceRow(R.string.ai_settings_personality, listOf("friendly" to R.string.ai_settings_personality_friendly, "direct" to R.string.ai_settings_personality_direct, "coach" to R.string.ai_settings_personality_coach), settings.aiPersonality) { write { setAiPersonality(it) } }
                        ChoiceRow(R.string.ai_settings_style, listOf("concise" to R.string.ai_settings_style_concise, "explanatory" to R.string.ai_settings_style_explanatory, "bullets" to R.string.ai_settings_style_bullets), settings.aiResponseStyle) { write { setAiResponseStyle(it) } }
                        ChoiceRow(R.string.ai_settings_length, listOf("1" to R.string.ai_settings_length_short, "2" to R.string.ai_settings_length_normal, "3" to R.string.ai_settings_length_long), settings.aiResponseLength.toString()) { write { setAiResponseLength(it.toInt()) } }
                        ChoiceRow(R.string.ai_settings_mode, listOf("QUICK" to R.string.ai_quick, "BALANCED" to R.string.ai_balanced, "SAVER" to R.string.ai_saver), settings.aiMode) { write { setAiMode(com.horivya.app.ai.AiMode.valueOf(it)) } }
                        SettingsItem(stringResource(R.string.ai_settings_custom), settings.aiCustomInstructions.ifBlank { stringResource(R.string.ai_settings_custom_hint) }, Icons.Outlined.Tune, onClick = { custom = true })
                    }
                }
                AiSettingsPage.VOICE -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_voice)) {
                        SettingsSwitch(stringResource(R.string.ai_settings_auto_send), settings.aiAutoSendVoice, { write { setAiAutoSendVoice(it) } }, icon = Icons.Outlined.GraphicEq)
                        SettingsSwitch(stringResource(R.string.ai_settings_auto_read), settings.aiReadAloud, { write { setAiReadAloud(it) } }, icon = Icons.Outlined.SettingsVoice)
                        SettingsSwitch(stringResource(R.string.ai_settings_voice_offline), settings.aiVoiceOfflinePreferred, { write { setAiVoiceOfflinePreferred(it) } }, summary = stringResource(R.string.ai_settings_voice_offline_summary), icon = Icons.Outlined.Lock)
                        SettingsItem(stringResource(R.string.ai_settings_voice_timeout, settings.aiVoiceTimeoutSeconds), stringResource(R.string.ai_settings_voice_timeout_summary), Icons.Outlined.Schedule, onClick = { write { setAiVoiceTimeoutSeconds(when (settings.aiVoiceTimeoutSeconds) { 15 -> 30; 30 -> 60; 60 -> 120; 120 -> 180; else -> 15 }) } })
                        ChoiceRow(R.string.voice109_tts_rate, listOf("0.8" to R.string.voice109_tts_rate_slow, "1.0" to R.string.voice109_tts_rate_normal, "1.25" to R.string.voice109_tts_rate_fast), settings.aiTtsRate.toString()) { write { setAiTtsRate(it.toFloat()) } }
                        Text(stringResource(R.string.ai_settings_tts_info), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                AiSettingsPage.MEMORY -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_memory)) {
                        SettingsSwitch(stringResource(R.string.ai_settings_memory_enabled), settings.aiMemoryEnabled, { write { setAiMemoryEnabled(it) } }, summary = stringResource(R.string.ai_settings_memory_enabled_summary), icon = Icons.Outlined.Memory)
                        SettingsSwitch(stringResource(R.string.ai_settings_send_memory), settings.aiSendMemory, { write { setAiSendMemory(it) } }, summary = stringResource(R.string.ai_settings_send_memory_summary), icon = Icons.Outlined.Lock)
                        SettingsItem(stringResource(R.string.ai_settings_context, settings.aiContextTurns), null, Icons.Outlined.Memory, onClick = { write { setAiContextTurns(if (settings.aiContextTurns >= 20) 4 else settings.aiContextTurns + 2) } })
                    }
                }
                AiSettingsPage.PLANNING -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_planning)) {
                        SettingsItem(stringResource(R.string.ai_settings_default_duration, settings.aiDefaultTaskMinutes), null, Icons.Outlined.Schedule, onClick = { write { setAiDefaultTaskMinutes(if (settings.aiDefaultTaskMinutes >= 120) 15 else settings.aiDefaultTaskMinutes + 15) } })
                        SettingsItem(stringResource(R.string.ai_settings_breaks, settings.aiBreakMinutes), null, Icons.Outlined.Schedule, onClick = { write { setAiBreakMinutes(if (settings.aiBreakMinutes >= 45) 0 else settings.aiBreakMinutes + 5) } })
                        SettingsSwitch(stringResource(R.string.ai_settings_auto_replan), settings.aiAutoReplan, { write { setAiAutoReplan(it) } }, icon = Icons.Outlined.Refresh)
                        SettingsItem(stringResource(R.string.ai_settings_protected, Formatters.minutesOfDay(context, settings.aiProtectedStart), Formatters.minutesOfDay(context, settings.aiProtectedEnd)), null, Icons.Outlined.Lock)
                    }
                }
                AiSettingsPage.LIMITS -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_limits)) {
                        SettingsItem(stringResource(R.string.ai_settings_requests, settings.aiRequestLimit), null, Icons.Outlined.DataUsage, onClick = { write { setAiRequestLimit(if (settings.aiRequestLimit >= 100) 10 else settings.aiRequestLimit + 10) } })
                        SettingsItem(stringResource(R.string.ai_settings_tokens, settings.aiTokenLimit), null, Icons.Outlined.DataUsage, onClick = { write { setAiTokenLimit(if (settings.aiTokenLimit >= 100000) 10000 else settings.aiTokenLimit + 10000) } })
                        Text(stringResource(R.string.ai_settings_usage, settings.aiCompletedCalls, settings.aiReportedTokens), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { write { resetAiUsage() } }, Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.ai_settings_reset_usage)) }
                    }
                }
                AiSettingsPage.TOOLS -> item {
                    val disabled = settings.aiDisabledTools.split(',').filter(String::isNotBlank).toMutableSet()
                    SettingsGroup(stringResource(R.string.ai_settings_tools)) {
                        ChoiceRow(R.string.ai_settings_autonomy, listOf("CONSULTIVE" to R.string.ai_settings_consultive, "ASSISTED" to R.string.ai_settings_assisted, "PLANNER" to R.string.ai_settings_planner), settings.aiAutonomy) { write { setAiAutonomy(it) } }
                        SettingsSwitch(stringResource(R.string.ai_settings_confirm), true, {}, icon = Icons.Outlined.Security, enabled = false)
                        AI_TOOL_NAMES.forEach { tool ->
                            SettingsSwitch(stringResource(R.string.ai_settings_tools_disabled, tool), tool !in disabled, { enabled -> if (enabled) disabled.remove(tool) else disabled.add(tool); write { setAiDisabledTools(disabled) } }, icon = Icons.Outlined.Build)
                        }
                    }
                }
                AiSettingsPage.PRIVACY -> item {
                    SettingsGroup(stringResource(R.string.ai_settings_privacy)) {
                        Text(stringResource(R.string.ai_settings_data), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SettingsSwitch(stringResource(R.string.ai_settings_error_logs), settings.aiErrorLogging, { write { setAiErrorLogging(it) } }, icon = Icons.Outlined.Security)
                        Text(stringResource(R.string.ai_settings_diagnostic), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(enabled = hasKey && settings.geminiModel.isNotBlank() && !busy, onClick = {
                            busy = true
                            scope.launch {
                                message = when (val result = gateway.test(settings.geminiModel, com.horivya.app.ui.common.savedAppLanguage(context))) {
                                    is GeminiResult.Ok -> resources.getString(R.string.ai_diag_text_ok)
                                    is GeminiResult.Error -> result.localized(context)
                                }
                                busy = false
                            }
                        }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.ai_diag_text)) }
                        Button(enabled = hasKey && settings.geminiModel.isNotBlank() && !busy, onClick = {
                            busy = true
                            scope.launch {
                                message = when (val result = gateway.testFunctionCalling(settings.geminiModel, com.horivya.app.ui.common.savedAppLanguage(context))) {
                                    is GeminiResult.Ok -> resources.getString(R.string.ai_diag_tools_ok)
                                    is GeminiResult.Error -> result.localized(context)
                                }
                                busy = false
                            }
                        }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.ai_diag_tools)) }
                        Button(enabled = !busy, onClick = {
                            busy = true
                            scope.launch {
                                val preview = LocalPlanningGateway().preview(app.container.planningRequest(LocalDate.now(), PlanningHorizon.DAY))
                                message = resources.getString(R.string.ai_diag_planning_ok, preview.capacityMinutes, preview.unplanned.size)
                                busy = false
                            }
                        }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.ai_diag_planning)) }
                        if (busy) CircularProgressIndicator(Modifier.padding(16.dp))
                        message?.let { Text(it, Modifier.padding(16.dp)) }
                    }
                }
                AiSettingsPage.HOME -> Unit
            }
        }
    }
    if (showKey) {
        AlertDialog(onDismissRequest = { showKey = false; keyDraft = ""; revealKey = false }, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.ai_settings_key)) }, text = { OutlinedTextField(keyDraft, { keyDraft = it }, label = { Text(stringResource(R.string.ai_settings_key_label)) }, trailingIcon = { TextButton(onClick = { revealKey = !revealKey }) { Text(stringResource(if (revealKey) R.string.ai_hide_key else R.string.ai_show_key)) } }, visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(), singleLine = true) }, confirmButton = { TextButton(enabled = keyDraft.isNotBlank(), onClick = { secure.save(keyDraft.trim()); keyDraft = ""; revealKey = false; hasKey = true; authorizedModels = secure.automaticModels(); models = emptyList(); write { setGeminiEnabled(true); setAiAutomaticModel(false) }; showKey = false }) { Text(stringResource(R.string.ai_settings_save_key)) } }, dismissButton = { TextButton(onClick = { showKey = false; keyDraft = ""; revealKey = false }) { Text(stringResource(R.string.action_cancel)) } })
    }
    if (verifyModels) {
        AlertDialog(onDismissRequest = { verifyModels = false }, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.ai_auto_model_verify)) }, text = {
            Text(stringResource(R.string.ai_auto_model_verify_summary) + "\n\n" + models.filter { it.name in authorizedModels }.joinToString("\n") { it.displayName })
        }, confirmButton = { TextButton(onClick = {
            verifyModels = false; busy = true; message = null
            scope.launch {
                try {
                    val results = AutomaticModelSelection.verify(authorizedModels, models,
                        beforeRequest = { val current = app.container.settings.current(); current.aiCompletedCalls < current.aiRequestLimit && current.aiReportedTokens < current.aiTokenLimit },
                        invalidate = secure::invalidateAutomaticModel,
                        probe = { model, tools ->
                            if (tools) gateway.testFunctionCalling(model, com.horivya.app.ui.common.savedAppLanguage(context), app.container.settings::recordAiUsage)
                            else gateway.test(model, com.horivya.app.ui.common.savedAppLanguage(context), app.container.settings::recordAiUsage)
                        }, verified = { secure.verifyAutomaticModel(it) })
                    message = results.joinToString("\n") { (model, result) -> model.removePrefix("models/") + ": " + when (result) {
                        is GeminiResult.Ok -> resources.getString(R.string.ai_settings_ready)
                        is GeminiResult.Error -> result.localized(context)
                    } }
                    secure.automaticModel()?.let { model ->
                        app.container.settings.setGeminiModel(model)
                        app.container.settings.setGeminiEnabled(true)
                        app.container.settings.setAiAutomaticModel(true)
                    }
                } finally { busy = false }
            }
        }) { Text(stringResource(R.string.action_confirm)) } }, dismissButton = { TextButton(onClick = { verifyModels = false }) { Text(stringResource(R.string.action_cancel)) } })
    }
    if (custom) {
        AlertDialog(onDismissRequest = { custom = false }, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.ai_settings_custom)) }, text = { OutlinedTextField(settings.aiCustomInstructions, { write { setAiCustomInstructions(it) } }, label = { Text(stringResource(R.string.ai_settings_custom_hint)) }, minLines = 3) }, confirmButton = { TextButton(onClick = { custom = false }) { Text(stringResource(R.string.action_done)) } })
    }
    if (restore) {
        AlertDialog(onDismissRequest = { restore = false }, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.ai_settings_restore_confirm)) }, text = { Text(stringResource(R.string.ai_settings_restore_text)) }, confirmButton = { TextButton(onClick = { write { resetAiSettings() }; restore = false }) { Text(stringResource(R.string.action_confirm)) } }, dismissButton = { TextButton(onClick = { restore = false }) { Text(stringResource(R.string.action_cancel)) } })
    }
}

@Composable
private fun AiCategory(title: Int, summary: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    SettingsGroup("") { SettingsItem(stringResource(title), stringResource(summary), icon, onClick = onClick, trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null) }) }
}

@Composable
private fun ChoiceRow(title: Int, options: List<Pair<String, Int>>, selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, label) -> TextButton(onClick = { onSelect(value) }) { Text(stringResource(label), color = if (value == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) } }
        }
    }
}

/** Opens Google AI Studio so the user can create a free Gemini API key. Returns false when no app can handle the link. */
private fun openGeminiKeyPage(context: Context): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
    true
} catch (e: ActivityNotFoundException) {
    false
} catch (e: SecurityException) {
    false
}
