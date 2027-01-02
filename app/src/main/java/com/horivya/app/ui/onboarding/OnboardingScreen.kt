package com.horivya.app.ui.onboarding

import com.horivya.app.ui.common.HorivyaGlyphs

import android.Manifest
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Surface
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.ai.GeminiModel
import com.horivya.app.ai.GeminiResult
import com.horivya.app.ai.localized
import com.horivya.app.ai.GeminiSecureStore
import com.horivya.app.ai.GeminiGateway
import com.horivya.app.data.prefs.Accent
import com.horivya.app.data.prefs.Settings
import com.horivya.app.data.prefs.ThemeMode
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.FlowRow
import com.horivya.app.ui.availability.WeeklyScheduleEditor
import com.horivya.app.ui.availability.GoogleCalendarSettings
import com.horivya.app.ui.availability.DAYS
import com.horivya.app.ui.availability.scheduleBlockLabel
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.horivya.app.reminders.Notifications
import com.horivya.app.ui.common.applyAppLanguage
import com.horivya.app.ui.update.UpdateInstaller
import kotlinx.coroutines.launch

private const val LAST_STEP = 7

@Composable
fun OnboardingScreen(initial: Settings, onFinished: () -> Unit) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val app = context.applicationContext as HorivyaApp
    val scope = rememberCoroutineScope()
    var step by remember(initial.onboardingStep) { mutableIntStateOf(initial.onboardingStep.coerceIn(0, LAST_STEP)) }
    var name by rememberSaveable { mutableStateOf(initial.userName) }
    var goals by rememberSaveable { mutableStateOf(initial.personalGoals) }
    var language by rememberSaveable { mutableStateOf(initial.preferredLanguage) }
    var theme by rememberSaveable { mutableStateOf(initial.themeMode) }
    var accent by rememberSaveable { mutableStateOf(initial.accent) }
    var energy by remember { mutableIntStateOf(3) }
    var rest by remember { mutableIntStateOf(15) }
    var apiKey by remember { mutableStateOf("") }
    var models by remember { mutableStateOf<List<GeminiModel>>(emptyList()) }
    var model by remember { mutableStateOf(initial.geminiModel) }
    var geminiMessage by remember { mutableStateOf<String?>(null) }
    var geminiBusy by remember { mutableStateOf(false) }
    val secure = remember { GeminiSecureStore(context) }
    var hasGeminiKey by remember { mutableStateOf(!secure.read().isNullOrBlank()) }
    val gateway = remember { GeminiGateway(secure) }

    // Persist appearance as soon as it is selected. Locale changes and activity recreation
    // during onboarding must not restore an older theme from DataStore.
    LaunchedEffect(theme, accent) {
        app.container.settings.setThemeMode(theme)
        app.container.settings.setAccent(accent)
        if (accent != initial.accent) app.container.settings.setDynamicColor(false)
    }

    fun saveProgress(next: Int) {
        scope.launch {
            app.container.settings.setUserName(name)
            app.container.settings.setPersonalGoals(goals)
            app.container.settings.setPreferredLanguage(language)
            app.container.settings.setThemeMode(theme)
            app.container.settings.setAccent(accent)
            app.container.settings.setOnboardingStep(next)
            step = next
            applyAppLanguage(context, language)
        }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp).verticalScroll(rememberScrollState()).animateContentSize()) {
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.onboarding_progress, step + 1, LAST_STEP + 1), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { (step + 1f) / (LAST_STEP + 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            AnimatedContent(targetState = step, label = "onboarding_step") { current ->
                Column(Modifier.fillMaxWidth()) {
                    when (current) {
                        0 -> WelcomeStep()
                        1 -> BasicsStep(name, { name = it }, language, { language = it }, theme, { theme = it }, accent, { accent = it })
                        2 -> GoalsStep(goals, { goals = it })
                        3 -> ScheduleStep(app, onCreated = { saveProgress(4) })
                        4 -> PreferencesStep(energy, { energy = it }, rest, { rest = it }, onSave = {
                            scope.launch {
                                val previous = app.container.availability.preferences()
                                app.container.availability.savePreferences(previous.copy(setupCompleted = true, minimumBreakMinutes = rest))
                                saveProgress(5)
                            }
                        })
                        5 -> {
                            GeminiStep(
                                apiKey, { apiKey = it }, model, { model = it }, models, geminiBusy, geminiMessage,
                                hasGeminiKey = hasGeminiKey,
                                onRemoveKey = {
                                    secure.clear()
                                    hasGeminiKey = false
                                    apiKey = ""
                                    models = emptyList()
                                    model = ""
                                    geminiMessage = null
                                    scope.launch {
                                        app.container.settings.setGeminiEnabled(false)
                                        app.container.settings.setGeminiModel("")
                                    }
                                },
                                onSaveKey = {
                                    secure.save(apiKey.trim())
                                    hasGeminiKey = true
                                    apiKey = ""
                                    geminiMessage = resources.getString(R.string.onboarding_key_saved)
                                },
                                onModels = {
                                    if (apiKey.isNotBlank()) {
                                        secure.save(apiKey.trim())
                                        apiKey = ""
                                        hasGeminiKey = true
                                    }
                                    geminiBusy = true
                                    scope.launch {
                                        when (val result = gateway.models()) {
                                            is GeminiResult.Ok -> {
                                                models = result.value
                                                if (models.none { it.name == model } || !GeminiGateway.isChatCapableModel(model)) model = GeminiGateway.preferredModel(models)?.name.orEmpty()
                                                geminiMessage = resources.getString(R.string.onboarding_models_found, models.size)
                                            }
                                            is GeminiResult.Error -> geminiMessage = result.localized(context)
                                        }
                                        geminiBusy = false
                                    }
                                },
                                onTest = {
                                    if (apiKey.isNotBlank()) {
                                        secure.save(apiKey.trim())
                                        apiKey = ""
                                        hasGeminiKey = true
                                    }
                                    geminiBusy = true
                                    scope.launch {
                                        geminiMessage = when (val result = gateway.test(model, language)) {
                                            is GeminiResult.Ok -> resources.getString(R.string.onboarding_connection_ok)
                                            is GeminiResult.Error -> result.localized(context)
                                        }
                                        geminiBusy = false
                                    }
                                },
                                onSkip = {
                                    scope.launch {
                                        model = ""
                                        app.container.settings.setGeminiModel("")
                                        app.container.settings.setGeminiEnabled(false)
                                        saveProgress(6)
                                    }
                                },
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        app.container.settings.setGeminiModel(model)
                                        app.container.settings.setGeminiEnabled(true)
                                        saveProgress(6)
                                    }
                                },
                                enabled = GeminiGateway.isChatCapableModel(model) && hasGeminiKey && !geminiBusy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.onboarding_with_ai)) }
                        }
                        6 -> PermissionsStep(onContinue = { saveProgress(7) })
                        else -> SummaryStep(name, goals, model, onFinish = { scope.launch { app.container.settings.setOnboardingDone(true); onFinished() } })
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            if (step != 0 && step != 3 && step != 5 && step != 6) OutlinedButton(onClick = { saveProgress(step - 1) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_back)) }
            if (step == 0) Button(onClick = { saveProgress(1) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(R.string.onboarding_start)) }
            TextButton(onClick = { scope.launch { app.container.settings.setOnboardingDone(true); onFinished() } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.suite_skip_setup)) }
            if (step in listOf(1, 2)) Button(onClick = { saveProgress(step + 1) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_continue)) }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable private fun WelcomeStep() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(Modifier.size(176.dp), shape = RoundedCornerShape(40.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.horivya_nocturne_art), null, modifier = Modifier.size(148.dp))
            }
        }
        Text(stringResource(R.string.onboarding_welcome_title), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Text(stringResource(R.string.onboarding_welcome_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BasicsStep(
    name: String,
    onName: (String) -> Unit,
    language: String,
    onLanguage: (String) -> Unit,
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    accent: Accent,
    onAccent: (Accent) -> Unit,
) {
    Text(stringResource(R.string.onboarding_basics_title), style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(name, onName, label = { Text(stringResource(R.string.onboarding_name_label)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.onboarding_language))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf("" to R.string.language_system, "es" to R.string.language_spanish, "en" to R.string.language_english).forEachIndexed { i, pair ->
            SegmentedButton(language == pair.first, { onLanguage(pair.first) }, shape = SegmentedButtonDefaults.itemShape(i, 3)) {
                Text(stringResource(pair.second))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.onboarding_theme))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { i, value ->
            SegmentedButton(theme == value, { onTheme(value) }, shape = SegmentedButtonDefaults.itemShape(i, 3)) {
                Text(stringResource(if (value == ThemeMode.SYSTEM) R.string.theme_system else if (value == ThemeMode.LIGHT) R.string.theme_light else R.string.theme_dark))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.onboarding_colour))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Accent.entries.filter { it != Accent.CUSTOM }.forEach { value ->
            FilterChip(accent == value, { onAccent(value) }, label = { Text(stringResource(accentResource(value))) })
        }
    }
}

private fun accentResource(accent: Accent): Int = when (accent) {
    Accent.FERN -> R.string.settings_accent_fern
    Accent.MOSS -> R.string.settings_accent_moss
    Accent.OCEAN -> R.string.settings_accent_ocean
    Accent.DUSK -> R.string.settings_accent_dusk
    Accent.CLAY -> R.string.settings_accent_clay
    Accent.TOMI_ROSE -> R.string.theme102_accent_tomi
    Accent.LAVENDER -> R.string.theme102_accent_lavender
    Accent.CUSTOM -> R.string.theme102_accent_custom
}

@Composable private fun GoalsStep(goals: String, onGoals: (String) -> Unit) { Text(stringResource(R.string.onboarding_goals_title), style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.onboarding_goals_text)); Spacer(Modifier.height(12.dp)); OutlinedTextField(goals, onGoals, label = { Text(stringResource(R.string.onboarding_goals_label)) }, placeholder = { Text(stringResource(R.string.onboarding_goals_hint)) }, modifier = Modifier.fillMaxWidth().height(150.dp)) }

@Composable
private fun ScheduleStep(app: HorivyaApp, onCreated: () -> Unit) {
    val scope = rememberCoroutineScope()
    val repository = app.container.availability
    val blocks by remember(repository) { repository.observeBlocks() }.collectAsState(emptyList())
    Text(stringResource(R.string.onboarding_week_title), style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    WeeklyScheduleEditor { newBlocks -> scope.launch { repository.addAll(newBlocks) } }
    blocks.filter { it.date == null && it.category in setOf("work", "study", "day_off") }.forEach { block ->
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${stringResource(DAYS[block.weekday - 1])} · ${scheduleBlockLabel(block)}", Modifier.weight(1f))
            TextButton(onClick = { scope.launch { repository.delete(block.id) } }) {
                Text(stringResource(R.string.availability_delete))
            }
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    GoogleCalendarSettings(app.container.googleCalendar, app.container::syncGoogleCalendarNow)
    Button(onClick = onCreated, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.onboarding_continue))
    }
}

@Composable private fun PreferencesStep(energy: Int, onEnergy: (Int) -> Unit, rest: Int, onRest: (Int) -> Unit, onSave: () -> Unit) { Text(stringResource(R.string.onboarding_preferences_title), style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.onboarding_preferences_text)); Text(stringResource(R.string.onboarding_energy, energy)); Slider(energy.toFloat(), { onEnergy(it.toInt().coerceIn(1, 5)) }, valueRange = 1f..5f, steps = 3); Text(stringResource(R.string.onboarding_minimum_break, rest)); Slider(rest.toFloat(), { onRest(it.toInt()) }, valueRange = 0f..60f, steps = 11); Button(onClick = onSave, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_save_preferences)) } }

@Composable private fun GeminiStep(apiKey: String, onKey: (String) -> Unit, model: String, onModel: (String) -> Unit, models: List<GeminiModel>, busy: Boolean, message: String?, hasGeminiKey: Boolean, onRemoveKey: () -> Unit, onSaveKey: () -> Unit, onModels: () -> Unit, onTest: () -> Unit, onSkip: () -> Unit) { val context = LocalContext.current
    val window = androidx.activity.compose.LocalActivity.current?.window
    androidx.compose.runtime.DisposableEffect(window) {
        val flag = android.view.WindowManager.LayoutParams.FLAG_SECURE
        val alreadySecure = window != null && window.attributes.flags and flag != 0
        window?.addFlags(flag)
        onDispose { if (!alreadySecure) window?.clearFlags(flag) }
    }
    var reveal by remember { mutableStateOf(false) }
    var geminiKeyLinkError by remember { mutableStateOf(false) }
     Text(stringResource(R.string.onboarding_gemini_title), style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.onboarding_gemini_text)); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.gemini_key_steps_intro), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(stringResource(R.string.gemini_key_step_sign_in), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(stringResource(R.string.gemini_key_step_create), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(stringResource(R.string.gemini_key_step_copy), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(stringResource(R.string.gemini_key_step_paste), color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(8.dp)); Button(onClick = { geminiKeyLinkError = !openGeminiKeyPage(context) }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.gemini_key_get_free)) }; if (geminiKeyLinkError) Text(stringResource(R.string.gemini_key_open_failed), color = MaterialTheme.colorScheme.error); Spacer(Modifier.height(8.dp)); OutlinedTextField(apiKey, onKey, label = { Text(stringResource(R.string.onboarding_api_key)) }, trailingIcon = {
        TextButton(onClick = { reveal = !reveal }) { Text(stringResource(if (reveal) R.string.ai_hide_key else R.string.ai_show_key)) }
    }, visualTransformation = if (reveal) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true); Button(onClick = onSaveKey, enabled = apiKey.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_save_securely)) }; if (hasGeminiKey) TextButton(onClick = onRemoveKey, enabled = !busy) { Text(stringResource(R.string.ai_remove_key)) }
    Text(stringResource(R.string.ai_byok_info))
    Button(onClick = onModels, enabled = (hasGeminiKey || apiKey.isNotBlank()) && !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_detect_models)) }; if (models.isNotEmpty()) { Text(stringResource(R.string.onboarding_model)); models.forEach { item -> FilterChip(model == item.name, { onModel(item.name) }, label = { Text(item.displayName) }) }; Button(onClick = onTest, enabled = model.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_test_connection)) } }; if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp)); if (message != null) Text(message, color = if (message == stringResource(R.string.onboarding_connection_ok)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant); HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)); OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_without_ai)) } }

/**
 * Every permission Horivya actually declares and can ask for, explained one by one. Nothing blocks:
 * each row can be granted, left for later, and the whole step can be skipped. Statuses are re-read
 * on every resume, so coming back from a system settings screen updates the rows in place.
 * (INTERNET, VIBRATE and RECEIVE_BOOT_COMPLETED need no runtime grant, so they are not listed.)
 */
@Composable
private fun PermissionsStep(onContinue: () -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose { }
    }
    // Rows the user chose to leave for later, and rows Android refused (so we offer system settings instead).
    var later by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var denied by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var pendingKey by rememberSaveable { mutableStateOf("") }

    fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    // Keyed on revision, so every status is re-read after a resume or a permission result.
    val notificationsOk = remember(revision) { Notifications.canPost(context) }
    val exactOk = remember(revision) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }
    val calendarRead = remember(revision) { granted(Manifest.permission.READ_CALENDAR) }
    val calendarWrite = remember(revision) { granted(Manifest.permission.WRITE_CALENDAR) }
    val micOk = remember(revision) { granted(Manifest.permission.RECORD_AUDIO) }
    val installOk = remember(revision) { UpdateInstaller.canInstallPackages(context) }

    val singleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok && pendingKey.isNotEmpty()) denied = (denied + pendingKey).distinct()
        revision++
    }
    val calendarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { !it }) denied = (denied + "calendar").distinct()
        revision++
    }

    fun openSafely(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            openAppDetails(context)
        } catch (_: SecurityException) {
            openAppDetails(context)
        }
    }

    Text(stringResource(R.string.perm101_onboarding_title), style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.perm101_onboarding_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))

    PermissionCard(
        icon = { Icon(HorivyaGlyphs.Outlined.NotificationsActive, contentDescription = null) },
        title = stringResource(R.string.perm101_notifications_title),
        description = stringResource(R.string.perm101_notifications_desc),
        granted = notificationsOk,
        later = "notifications" in later,
        denied = "notifications" in denied,
        onGrant = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
                pendingKey = "notifications"
                singleLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                // Permission granted (or not needed) but notifications are switched off in system settings.
                openSafely(
                    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        },
        onLater = { later = (later + "notifications").distinct() },
        onOpenSettings = {
            openSafely(
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PermissionCard(
            icon = { Icon(HorivyaGlyphs.Outlined.AccessAlarm, contentDescription = null) },
            title = stringResource(R.string.perm101_exact_title),
            description = stringResource(R.string.perm101_exact_desc),
            granted = exactOk,
            later = "exact" in later,
            denied = false,
            onGrant = {
                openSafely(
                    Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                )
            },
            onLater = { later = (later + "exact").distinct() },
            onOpenSettings = { openAppDetails(context) },
        )
    }
    PermissionCard(
        icon = { Icon(HorivyaGlyphs.Outlined.Event, contentDescription = null) },
        title = stringResource(R.string.perm101_calendar_title),
        description = stringResource(R.string.perm101_calendar_desc),
        granted = calendarRead && calendarWrite,
        partial = calendarRead != calendarWrite,
        later = "calendar" in later,
        denied = "calendar" in denied,
        onGrant = {
            val missing = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                .filter { !granted(it) }
            if (missing.isNotEmpty()) calendarLauncher.launch(missing.toTypedArray())
        },
        onLater = { later = (later + "calendar").distinct() },
        onOpenSettings = { openAppDetails(context) },
    )
    PermissionCard(
        icon = { Icon(HorivyaGlyphs.Outlined.Mic, contentDescription = null) },
        title = stringResource(R.string.perm101_mic_title),
        description = stringResource(R.string.perm101_mic_desc),
        granted = micOk,
        later = "mic" in later,
        denied = "mic" in denied,
        onGrant = {
            pendingKey = "mic"
            singleLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onLater = { later = (later + "mic").distinct() },
        onOpenSettings = { openAppDetails(context) },
    )
    PermissionCard(
        icon = { Icon(HorivyaGlyphs.Outlined.SystemUpdate, contentDescription = null) },
        title = stringResource(R.string.perm101_install_title),
        description = stringResource(R.string.perm101_install_desc),
        granted = installOk,
        later = "install" in later,
        denied = false,
        onGrant = { openSafely(UpdateInstaller.unknownAppSourcesIntent(context)) },
        onLater = { later = (later + "install").distinct() },
        onOpenSettings = { openAppDetails(context) },
    )

    val allGranted = notificationsOk && exactOk && calendarRead && calendarWrite && micOk && installOk
    if (allGranted) {
        Text(
            stringResource(R.string.perm101_all_granted),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
    }
    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(stringResource(R.string.onboarding_continue))
    }
    if (!allGranted) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.perm101_skip_all))
        }
    }
}

/** One permission: what it is for, its live status, and Grant / Not now (never a dead end). */
@Composable
private fun PermissionCard(
    icon: @Composable () -> Unit,
    title: String,
    description: String,
    granted: Boolean,
    later: Boolean,
    denied: Boolean,
    onGrant: () -> Unit,
    onLater: () -> Unit,
    onOpenSettings: () -> Unit,
    partial: Boolean = false,
) {
    Card(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                )
                Icon(
                    if (granted) HorivyaGlyphs.Outlined.CheckCircle else HorivyaGlyphs.Outlined.Schedule,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    stringResource(
                        when {
                            granted -> R.string.perm101_granted
                            partial -> R.string.perm101_partial
                            later -> R.string.perm101_later
                            else -> R.string.perm101_pending
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!granted) {
                if (denied) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.perm101_denied_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = if (denied) onOpenSettings else onGrant) {
                        Text(stringResource(if (denied) R.string.perm101_open_settings else R.string.perm101_grant))
                    }
                    if (!later) {
                        TextButton(onClick = onLater) { Text(stringResource(R.string.perm101_not_now)) }
                    }
                }
            }
        }
    }
}

private fun openAppDetails(context: Context) {
    try {
        context.startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    } catch (_: ActivityNotFoundException) {
        // Nothing else to try; the user can still finish onboarding.
    } catch (_: SecurityException) {
    }
}

@Composable private fun SummaryStep(name: String, goals: String, model: String, onFinish: () -> Unit) { Text(stringResource(R.string.onboarding_summary_title, if (name.isBlank()) "" else ", $name"), style = MaterialTheme.typography.headlineSmall); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.onboarding_summary_text)); Spacer(Modifier.height(12.dp)); Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(stringResource(R.string.onboarding_weekly_availability), style = MaterialTheme.typography.titleMedium); Text(stringResource(R.string.onboarding_energy_preferences)); Text(stringResource(if (goals.isBlank()) R.string.onboarding_no_goals else R.string.onboarding_goals_saved)); Text(stringResource(if (model.isBlank()) R.string.onboarding_gemini_unconfigured else R.string.onboarding_gemini_model, model)) } }; Spacer(Modifier.height(16.dp)); Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.onboarding_finish)) } }

/** Opens Google AI Studio so the user can create a free Gemini API key. Returns false when no app can handle the link. */
private fun openGeminiKeyPage(context: Context): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
    true
} catch (e: ActivityNotFoundException) {
    false
} catch (e: SecurityException) {
    false
}
