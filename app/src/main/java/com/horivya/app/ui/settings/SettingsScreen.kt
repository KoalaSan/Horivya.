package com.horivya.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.BuildConfig
import com.horivya.app.R
import com.horivya.app.ai.GeminiSecureStore
import com.horivya.app.data.prefs.Accent
import com.horivya.app.data.prefs.ContrastLevel
import com.horivya.app.data.prefs.DensityMode
import com.horivya.app.data.prefs.FocusCharacter
import com.horivya.app.data.prefs.TextSize
import com.horivya.app.data.prefs.SettingsRepository
import com.horivya.app.data.prefs.ThemeMode
import com.horivya.app.reminders.Notifications
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.LocalSnackbarHost
import com.horivya.app.ui.common.LocalAnimationsEnabled
import com.horivya.app.ui.common.TimePickerDialog
import com.horivya.app.ui.common.applyAppLanguage
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.showMessage
import com.horivya.app.ui.navigation.AppNavigator
import com.horivya.app.ui.focus.FocusMascot
import com.horivya.app.ui.focus.TomatoMood
import com.horivya.app.ui.focus.nameRes
import com.horivya.app.ui.focus.traitRes
import com.horivya.app.ui.navigation.SmartViewKey
import com.horivya.app.ui.theme.customSeed
import com.horivya.app.ui.theme.seedFor
import com.horivya.app.ui.update.UpdateInstaller
import com.horivya.app.update.UpdateResult
import com.horivya.app.widget.WidgetPinning
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalTime

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings = c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Writes run in the app scope so leaving the screen never cancels a half-applied change. */
    private fun write(block: suspend SettingsRepository.() -> Unit) {
        c.appScope.launch { c.settings.block() }
    }

    fun setThemeMode(mode: ThemeMode) = write { setThemeMode(mode) }
    fun setAmoledBlack(value: Boolean) = write { setAmoledBlack(value) }
    fun setDynamicColor(value: Boolean) = write { setDynamicColor(value) }
    fun setAnimationsEnabled(value: Boolean) = write { setAnimationsEnabled(value) }
    fun setAccent(accent: Accent) = write { setAccent(accent); c.widgets.refreshAll() }

    /** One-tap style: accent + light/dark (+AMOLED) with dynamic colour off, widgets included. */
    fun applyStyle(accent: Accent, mode: ThemeMode, amoled: Boolean) = write {
        setDynamicColor(false); setAccent(accent); setThemeMode(mode); setAmoledBlack(amoled)
        c.widgets.refreshAll()
    }
    fun setCustomSeed(hue: Int, saturation: Int) = write { setCustomSeed(hue, saturation); c.widgets.refreshAll() }
    fun setContrast(value: ContrastLevel) = write { setContrast(value); c.widgets.refreshAll() }
    fun setTextSize(value: TextSize) = write { setTextSize(value) }
    fun setDensityMode(value: DensityMode) = write { setDensityMode(value) }
    fun setPreferredLanguage(value: String) = write { setPreferredLanguage(value); c.widgets.refreshAll() }
    fun setUserName(name: String) = write { setUserName(name) }
    fun setPersonalGoals(goals: String) = write { setPersonalGoals(goals) }
    fun setAutoReminder(value: Boolean) = write { setAutoReminder(value) }
    fun setWeekStartsMonday(value: Boolean) = write { setWeekStartsMonday(value) }
    fun setShowCompletedToday(value: Boolean) = write { setShowCompletedToday(value) }
    fun setTrashRetentionDays(days: Int) = write { setTrashRetentionDays(days) }
    fun setShowShoppingPrices(value: Boolean) = write { setShowShoppingPrices(value) }
    fun setCurrencySymbol(value: String) = write { setCurrencySymbol(value) }
    fun setFocusMinutes(value: Int) = write { setFocusMinutes(value) }
    fun setFocusCharacter(value: FocusCharacter) = write { setFocusCharacter(value) }
    fun setDayStartMinutes(value: Int) = write { setDayStartMinutes(value) }
    fun restartOnboarding() = write { setOnboardingDone(false) }

    /** Tasks without a time remind at this time, so every alarm is rebuilt. */
    fun setDefaultReminderMinutes(minutes: Int) = write {
        setDefaultReminderMinutes(minutes)
        c.reminders.rescheduleAll(catchUp = false)
    }

    fun setDailyAgendaEnabled(value: Boolean) = write {
        setDailyAgendaEnabled(value)
        c.scheduleDailyWork()
    }

    fun setDailyAgendaMinutes(minutes: Int) = write {
        setDailyAgendaMinutes(minutes)
        c.scheduleDailyWork()
    }

    fun setNotificationSnoozeMinutes(value: Int) = write { setNotificationSnoozeMinutes(value) }
    fun setNotificationRepeatMinutes(value: Int) = write { setNotificationRepeatMinutes(value) }
    fun setQuietHoursEnabled(value: Boolean) = write { setQuietHoursEnabled(value) }
    /** Private mode: generic titles outside the app; widgets redraw at once. */
    fun setPrivateMode(value: Boolean) = write { setPrivateMode(value); c.widgets.refreshAll() }

    /** Habilidades de la IA (1.0.6): solo las activas se ofrecen en la pantalla de IA. */
    fun setAiSkillEnabled(skill: com.horivya.app.domain.AiSkill, enabled: Boolean) = write {
        setAiDisabledSkills(
            com.horivya.app.domain.AiSkills.withEnabled(current().aiDisabledSkills, skill, enabled),
        )
    }
    fun setQuietStartMinutes(value: Int) = write { setQuietStartMinutes(value) }
    fun setQuietEndMinutes(value: Int) = write { setQuietEndMinutes(value) }
    fun setEveningSummaryEnabled(value: Boolean) = write {
        setEveningSummaryEnabled(value)
        c.scheduleDailyWork()
    }
    fun setEveningSummaryMinutes(value: Int) = write {
        setEveningSummaryMinutes(value)
        c.scheduleDailyWork()
    }

    fun canScheduleExact(): Boolean = c.reminders.canScheduleExact()
    suspend fun nextAlarmAt(): Long? = c.reminders.nextAlarmAt()

    /** Real Google Calendar link state, read fresh each time the screen resumes. */
    fun googleCalendarEnabled(): Boolean = c.googleCalendar.enabled
    fun googleCalendarHasPermission(): Boolean = c.googleCalendar.hasPermission()
    fun googleCalendarLastSyncAt(): Long = c.googleCalendar.lastSyncAt

    val checkingForUpdate = c.updates.checking
    fun setUpdateCheck(value: Boolean) = write { setUpdateCheck(value) }

    /** A newer version opens the update popup (hosted by the root UI); other results are for a short message. */
    suspend fun checkForUpdateNow(): UpdateResult = c.updates.checkNow()

    /** Turning consent on from Settings also checks straight away, so one gesture does both. */
    suspend fun enableUpdateCheckAndCheckNow(): UpdateResult {
        c.settings.setUpdateCheck(true)
        return c.updates.checkNow()
    }
}

/** What Android currently allows; re-read every time the screen resumes. */
private data class SystemAccess(
    val notificationsAllowed: Boolean,
    /** Android 13+: the runtime permission was refused for good, so only system settings can turn it on. */
    val notificationsBlocked: Boolean,
    val exactAlarms: Boolean,
    val batteryUnrestricted: Boolean,
    val calendarRead: Boolean,
    val calendarWrite: Boolean,
    val microphone: Boolean,
    val installUpdates: Boolean,
)

/** Real connection states shown at the top of Settings; re-read on every resume. */
private data class ConnectionState(
    val hasGeminiKey: Boolean,
    val googleEnabled: Boolean,
    val googleHasPermission: Boolean,
    val googleLastSyncAt: Long,
)

private const val UI_PREFS = "settings_screen"
private const val KEY_ASKED_NOTIFICATIONS = "asked_notifications"
private const val GEMINI_KEY_URL = "https://aistudio.google.com/apikey"

private fun readAccess(context: Context, activity: android.app.Activity?, exact: Boolean): SystemAccess {
    val allowed = Notifications.canPost(context)
    val blocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val asked = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ASKED_NOTIFICATIONS, false)
        val rationale = activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
        !granted && asked && !rationale
    } else {
        false
    }
    val power = context.getSystemService(PowerManager::class.java)
    fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    return SystemAccess(
        notificationsAllowed = allowed,
        notificationsBlocked = blocked,
        exactAlarms = exact,
        batteryUnrestricted = power?.isIgnoringBatteryOptimizations(context.packageName) == true,
        calendarRead = granted(Manifest.permission.READ_CALENDAR),
        calendarWrite = granted(Manifest.permission.WRITE_CALENDAR),
        microphone = granted(Manifest.permission.RECORD_AUDIO),
        installUpdates = UpdateInstaller.canInstallPackages(context),
    )
}

private fun readConnections(context: Context, vm: SettingsViewModel): ConnectionState = ConnectionState(
    // Only whether a key exists is read for display; the key itself is never shown.
    hasGeminiKey = !GeminiSecureStore(context).read().isNullOrBlank(),
    googleEnabled = vm.googleCalendarEnabled(),
    googleHasPermission = vm.googleCalendarHasPermission(),
    googleLastSyncAt = vm.googleCalendarLastSyncAt(),
)

/** Lowercase without accents, so "bateria" finds "Batería" and "copia" finds "Copias". */
private fun normalize(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

private fun relativeTime(millis: Long): String = DateUtils.getRelativeTimeSpanString(
    millis,
    System.currentTimeMillis(),
    DateUtils.MINUTE_IN_MILLIS,
).toString()

private enum class SettingsDialog { NAME, GOALS, REMINDER_TIME, AGENDA_TIME, CURRENCY, FOCUS, CHARACTER, DAY_START, SNOOZE, REPEAT, QUIET_START, QUIET_END, EVENING_TIME }

@Composable
fun SettingsScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> SettingsViewModel(c) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val activity = LocalActivity.current
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()

    var access by remember { mutableStateOf(readAccess(context, activity, vm.canScheduleExact())) }
    var nextAlarmAt by remember { mutableStateOf<Long?>(null) }
    var connections by remember { mutableStateOf(readConnections(context, vm)) }
    LifecycleResumeEffect(Unit) {
        access = readAccess(context, activity, vm.canScheduleExact())
        connections = readConnections(context, vm)
        scope.launch { nextAlarmAt = runCatching { vm.nextAlarmAt() }.getOrNull() }
        onPauseOrDispose { }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        access = readAccess(context, activity, vm.canScheduleExact())
        if (!granted) scope.showMessage(snackbar, resources.getString(R.string.settings_notifications_denied))
    }
    // Runtime permissions refused from the Permissions section: Android may not ask again,
    // so those rows then offer system settings instead of a request that would silently fail.
    var permDenied by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val microphoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        access = readAccess(context, activity, vm.canScheduleExact())
        if (!granted) {
            permDenied = (permDenied + "mic").distinct()
            scope.showMessage(snackbar, resources.getString(R.string.perm101_denied))
        }
    }
    val calendarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        access = readAccess(context, activity, vm.canScheduleExact())
        if (result.values.any { !it }) {
            permDenied = (permDenied + "calendar").distinct()
            scope.showMessage(snackbar, resources.getString(R.string.perm101_denied))
        }
    }
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    var showReport by rememberSaveable { mutableStateOf(false) }
    val crashPending = remember { com.horivya.app.report.CrashLog.read(context) != null }
    var crashOffered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(crashPending) {
        // Reopening after a crash offers sending the log once, from Settings.
        if (crashPending && !crashOffered) {
            crashOffered = true
            showReport = true
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val checkingForUpdate by vm.checkingForUpdate.collectAsStateWithLifecycle()
    fun checkForUpdate(enableFirst: Boolean = false) {
        if (checkingForUpdate) return
        scope.launch {
            val result = if (enableFirst) vm.enableUpdateCheckAndCheckNow() else vm.checkForUpdateNow()
            val message = when (result) {
                is UpdateResult.Available -> null
                UpdateResult.UpToDate -> R.string.update_up_to_date
                UpdateResult.NoReleaseYet -> R.string.update_no_release
                is UpdateResult.Failed -> R.string.update_failed
            }
            if (message != null) showMessage(snackbar, resources.getString(message))
        }
    }

    SettingsScaffold(title = stringResource(R.string.nav_settings), onBack = nav::back) { padding ->
        val s = settings ?: return@SettingsScaffold
        val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val dynamicOn = dynamicAvailable && s.dynamicColor
        val goalsSavedMessage = stringResource(R.string.onboarding_goals_saved)

        // ---- Search index: every row registers its section, title, summary and extra keywords.
        // The query filters rows for real; a section only renders while one of its rows matches.
        val haystacks = mutableMapOf<String, String>()
        fun reg(key: String, section: String, vararg texts: String) {
            haystacks[key] = normalize((listOf(section) + texts).joinToString(" "))
        }
        val secProfile = stringResource(R.string.settings101_section_profile) + " " + stringResource(R.string.settings101_kw_profile)
        val secAppearance = stringResource(R.string.settings_section_appearance) + " " + stringResource(R.string.settings101_kw_appearance)
        val secAi = stringResource(R.string.settings101_section_ai) + " " + stringResource(R.string.settings101_kw_ai)
        val secCalendar = stringResource(R.string.google_calendar_title) + " " + stringResource(R.string.settings101_kw_calendar)
        val secReminders = stringResource(R.string.settings_section_reminders) + " " + stringResource(R.string.settings101_kw_notifications)
        val secTasks = stringResource(R.string.settings_section_tasks) + " " + stringResource(R.string.settings101_kw_tasks)
        val secShoppingFocus = stringResource(R.string.settings101_section_shopping_focus) + " " + stringResource(R.string.settings101_kw_shopping_focus)
        val secWidgets = stringResource(R.string.settings_section_widgets) + " " + stringResource(R.string.settings101_kw_widgets)
        val secBackup = stringResource(R.string.backup_title) + " " + stringResource(R.string.settings101_kw_backup)
        val secData = stringResource(R.string.settings_section_data) + " " + stringResource(R.string.settings101_kw_data)
        val secUpdates = stringResource(R.string.settings_section_updates) + " " + stringResource(R.string.settings101_kw_updates)
        val secAbout = stringResource(R.string.about_title) + " " + stringResource(R.string.settings101_kw_about)
        val secPermissions = stringResource(R.string.perm101_section) + " " + stringResource(R.string.perm101_kw)

        reg("name", secProfile, stringResource(R.string.settings_name), s.userName)
        reg("goals", secProfile, stringResource(R.string.onboarding_goals_label), s.personalGoals)
        reg("reopen", secProfile, stringResource(R.string.onboarding_edit), stringResource(R.string.onboarding_edit_summary))
        reg("theme", secAppearance, stringResource(R.string.settings_theme), "color oscuro claro noche dark light colour")
        reg("amoled", secAppearance, stringResource(R.string.settings_amoled), stringResource(R.string.settings_amoled_summary))
        reg("dynamic", secAppearance, stringResource(R.string.settings_dynamic_color), stringResource(R.string.settings_dynamic_color_summary))
        reg("accent", secAppearance, stringResource(R.string.settings_accent), stringResource(R.string.settings_accent_summary))
        reg("language", secAppearance, stringResource(R.string.settings_language), stringResource(R.string.settings_language_summary))
        reg("animations", secAppearance, stringResource(R.string.settings_animations), stringResource(R.string.settings_animations_summary))
        reg("styles", secAppearance, stringResource(R.string.design107_styles), stringResource(R.string.design107_kw))
        reg("preview", secAppearance, stringResource(R.string.theme102_preview), stringResource(R.string.theme102_kw))
        reg("custom_color", secAppearance, stringResource(R.string.theme102_custom_title), stringResource(R.string.theme102_kw))
        reg("contrast", secAppearance, stringResource(R.string.theme102_contrast), stringResource(R.string.theme102_kw))
        reg("text_size", secAppearance, stringResource(R.string.theme102_text_size), stringResource(R.string.theme102_kw))
        reg("density", secAppearance, stringResource(R.string.theme102_density), stringResource(R.string.theme102_kw))
        reg("ai_key", secAi, stringResource(R.string.settings101_ai_key_on), stringResource(R.string.settings101_ai_key_off), "gemini clave api key token")
        reg("ai_free_key", secAi, stringResource(R.string.gemini_key_get_free))
        reg("ai_manage", secAi, stringResource(R.string.ai_settings), stringResource(R.string.settings101_ai_manage_summary))
        reg("ai_skills", secAi, stringResource(R.string.skill106_settings_title), stringResource(R.string.skill106_settings_summary), stringResource(R.string.skill106_kw))
        com.horivya.app.domain.AiSkills.all.forEach { skill ->
            reg(
                "ai_skill_" + skill.id, secAi,
                stringResource(com.horivya.app.ui.ai.aiSkillTitleRes(skill)),
                stringResource(com.horivya.app.ui.ai.aiSkillDescRes(skill)),
                stringResource(R.string.skill106_kw),
            )
        }
        reg("calendar", secCalendar, stringResource(R.string.google_calendar_title))
        reg("notifications", secReminders, stringResource(R.string.settings_notifications))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            reg("exact_alarms", secReminders, stringResource(R.string.settings_exact_alarms))
        }
        reg("battery", secReminders, stringResource(R.string.settings_battery))
        reg("default_reminder", secReminders, stringResource(R.string.settings_default_reminder))
        reg("auto_reminder", secReminders, stringResource(R.string.settings_auto_reminder), stringResource(R.string.settings_auto_reminder_summary))
        reg("agenda", secReminders, stringResource(R.string.settings_agenda), stringResource(R.string.settings_agenda_summary))
        reg("agenda_time", secReminders, stringResource(R.string.settings_agenda_time))
        val secAlerts = secReminders + " " + stringResource(R.string.alerts102_kw)
        reg("alert_snooze", secAlerts, stringResource(R.string.alerts102_snooze_title), stringResource(R.string.alerts102_snooze_summary))
        reg("alert_repeat", secAlerts, stringResource(R.string.alerts102_repeat_title), stringResource(R.string.alerts102_repeat_summary))
        reg("alert_quiet", secAlerts, stringResource(R.string.alerts102_quiet_title), stringResource(R.string.alerts102_quiet_summary))
        reg("alert_quiet_start", secAlerts, stringResource(R.string.alerts102_quiet_start))
        reg("alert_quiet_end", secAlerts, stringResource(R.string.alerts102_quiet_end))
        reg("alert_evening", secAlerts, stringResource(R.string.alerts102_evening_title_setting), stringResource(R.string.alerts102_evening_summary))
        reg("alert_evening_time", secAlerts, stringResource(R.string.alerts102_evening_time))
        reg("alert_diagnostic", secAlerts, stringResource(R.string.alerts102_diagnostic_title), stringResource(R.string.alerts102_test_button))
        reg("alert_channels", secAlerts, stringResource(R.string.alerts102_channel_settings), stringResource(R.string.alerts102_channel_settings_summary))
        reg("private_mode", secAlerts, stringResource(R.string.c105_private_title), stringResource(R.string.c105_private_desc), stringResource(R.string.c105_private_kw))
        reg("week_start", secTasks, stringResource(R.string.settings_week_start))
        reg("day_start", secTasks, stringResource(R.string.settings_day_start))
        reg("show_completed", secTasks, stringResource(R.string.settings_show_completed_today), stringResource(R.string.settings_show_completed_today_summary))
        reg("trash_retention", secTasks, stringResource(R.string.settings_trash_retention), stringResource(R.string.settings_trash_retention_summary))
        reg("prices", secShoppingFocus, stringResource(R.string.settings_prices), stringResource(R.string.settings_prices_summary))
        reg("currency", secShoppingFocus, stringResource(R.string.settings_currency), s.currencySymbol)
        reg("focus_length", secShoppingFocus, stringResource(R.string.settings_focus_length))
        reg("focus_character", secShoppingFocus, stringResource(R.string.settings103_character_title), stringResource(R.string.settings103_character_kw), "personaje mascota compañero tomi nubi buho koala gato pomodoro character companion mascot")
        reg("focus_open", secShoppingFocus, stringResource(R.string.focus_title), stringResource(R.string.settings_focus_summary))
        reg("widgets_intro", secWidgets, stringResource(R.string.settings_section_widgets))
        WidgetPinning.entries.forEachIndexed { i, w ->
            reg("widget_$i", secWidgets, stringResource(w.label), stringResource(w.description))
        }
        reg("backup", secBackup, stringResource(R.string.backup_title), stringResource(R.string.settings_backup_summary), "drive google copia restaurar exportar importar restore export import")
        reg("availability", secData, stringResource(R.string.availability_title), stringResource(R.string.availability_settings_summary))
        reg("planning", secData, stringResource(R.string.planning_title), stringResource(R.string.settings_planning_summary))
        reg("templates", secData, stringResource(R.string.templates_title), stringResource(R.string.settings_templates_summary))
        reg("insights", secData, stringResource(R.string.insights_title), stringResource(R.string.settings_insights_summary))
        reg("trash", secData, stringResource(R.string.view_trash))
        reg("archived", secData, stringResource(R.string.view_archived), stringResource(R.string.settings_archived_summary))
        reg("update_auto", secUpdates, stringResource(R.string.settings_update_auto))
        reg("update_check", secUpdates, stringResource(R.string.settings_update_check_now), "actualizar version nueva update upgrade")
        reg("update_installed", secUpdates, stringResource(R.string.settings_update_installed), BuildConfig.VERSION_NAME)
        reg("update_releases", secUpdates, stringResource(R.string.update_open_releases))
        reg("about", secAbout, stringResource(R.string.about_name), stringResource(R.string.about_title))
        reg("tutorial", secAbout, stringResource(R.string.tut109_title), stringResource(R.string.tut109_subtitle), "tutorial guia aprender ayuda guide learn help")
        reg("report", secAbout, stringResource(R.string.rep104_title), stringResource(R.string.rep104_summary), stringResource(R.string.rep104_kw))
        reg("support", secAbout, stringResource(R.string.sup105_title), stringResource(R.string.sup105_summary), stringResource(R.string.sup105_kw))
        reg("perm_notifications", secPermissions, stringResource(R.string.perm101_notifications_title), stringResource(R.string.perm101_notifications_desc))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            reg("perm_exact", secPermissions, stringResource(R.string.perm101_exact_title), stringResource(R.string.perm101_exact_desc))
        }
        reg("perm_calendar", secPermissions, stringResource(R.string.perm101_calendar_title), stringResource(R.string.perm101_calendar_desc))
        reg("perm_mic", secPermissions, stringResource(R.string.perm101_mic_title), stringResource(R.string.perm101_mic_desc))
        reg("perm_install", secPermissions, stringResource(R.string.perm101_install_title), stringResource(R.string.perm101_install_desc))

        val tokens = normalize(query).split(Regex("\\s+")).filter { it.isNotBlank() }
        val visibleKeys: Set<String> = if (tokens.isEmpty()) {
            haystacks.keys
        } else {
            haystacks.filterValues { haystack -> tokens.all { it in haystack } }.keys
        }
        fun show(key: String): Boolean = key in visibleKeys
        fun sectionShow(vararg keys: String): Boolean = keys.any { show(it) }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            // ---- Search ----------------------------------------------------------------------------------------------
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.settings101_search_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings101_search_clear))
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (tokens.isNotEmpty() && visibleKeys.isNotEmpty()) item {
                Text(
                    stringResource(R.string.set104_search_results, visibleKeys.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                )
            }
            if (tokens.isNotEmpty() && visibleKeys.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            stringResource(R.string.settings101_search_no_results_title, query.trim()),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                        Text(
                            stringResource(R.string.settings101_search_no_results_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        FilledTonalButton(onClick = { query = "" }, modifier = Modifier.padding(top = 20.dp)) {
                            Text(stringResource(R.string.settings101_search_clear))
                        }
                    }
                }
            }

            // ---- Profile & goals -------------------------------------------------------------------------------------
            if (sectionShow("name", "goals", "reopen")) item {
                SettingsGroup(
                    stringResource(R.string.settings101_section_profile), icon = Icons.Filled.Person, toneIndex = 0,
                    subtitle = stringResource(R.string.set104_sub_profile), collapsible = true,
                    initiallyExpanded = true, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("name")) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .clickable { dialog = SettingsDialog.NAME }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                val initial = s.userName.trim().firstOrNull()?.uppercase()
                                if (initial != null) {
                                    Text(
                                        initial,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(
                                    s.userName.ifEmpty { stringResource(R.string.settings_name) },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    if (s.userName.isEmpty()) {
                                        stringResource(R.string.settings_name_empty) + " · " + stringResource(R.string.settings_name_hint)
                                    } else {
                                        stringResource(R.string.settings_name_hint)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (show("goals")) {
                        val goalLines = s.personalGoals.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        SettingsItem(
                            title = stringResource(R.string.onboarding_goals_label),
                            summary = when {
                                goalLines.isEmpty() -> stringResource(R.string.settings101_goals_empty)
                                goalLines.size == 1 -> goalLines.first()
                                else -> goalLines.first() + " …"
                            },
                            icon = Icons.Outlined.Flag,
                            onClick = { dialog = SettingsDialog.GOALS },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("reopen")) {
                        SettingsItem(
                            title = stringResource(R.string.onboarding_edit),
                            summary = stringResource(R.string.onboarding_edit_summary),
                            icon = Icons.Outlined.Replay,
                            onClick = vm::restartOnboarding,
                        )
                    }
                }
            }

            // ---- Appearance ------------------------------------------------------------------------------------------
            if (sectionShow("preview", "styles", "theme", "amoled", "dynamic", "accent", "custom_color", "contrast", "text_size", "density", "language", "animations")) item {
                SettingsGroup(
                    stringResource(R.string.settings_section_appearance), icon = Icons.Filled.Palette, toneIndex = 1,
                    subtitle = stringResource(R.string.set104_sub_appearance), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("preview")) ThemePreview()
                    if (show("styles")) {
                        SettingsItem(
                            title = stringResource(R.string.design107_styles),
                            summary = stringResource(R.string.design107_styles_summary),
                            icon = Icons.Outlined.Palette,
                        )
                        StylePicker(settings = s, onApply = vm::applyStyle)
                    }
                    if (show("theme")) {
                        LabeledSegments(
                            label = stringResource(R.string.settings_theme),
                            icon = Icons.Outlined.Contrast,
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                                ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                                ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                            ),
                            selected = s.themeMode,
                            onSelect = vm::setThemeMode,
                        )
                    }
                    if (show("amoled")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_amoled),
                            summary = stringResource(
                                if (s.themeMode == ThemeMode.LIGHT) R.string.settings_amoled_light_hint else R.string.settings_amoled_summary,
                            ),
                            icon = Icons.Outlined.DarkMode,
                            checked = s.amoledBlack,
                            enabled = s.themeMode != ThemeMode.LIGHT,
                            onCheckedChange = vm::setAmoledBlack,
                        )
                    }
                    if (show("dynamic")) {
                        if (dynamicAvailable) {
                            SettingsSwitch(
                                title = stringResource(R.string.settings_dynamic_color),
                                summary = stringResource(R.string.settings_dynamic_color_summary),
                                icon = Icons.Outlined.Wallpaper,
                                checked = s.dynamicColor,
                                onCheckedChange = vm::setDynamicColor,
                            )
                        } else {
                            SettingsItem(
                                title = stringResource(R.string.settings_dynamic_color),
                                summary = stringResource(R.string.settings_dynamic_color_unavailable),
                                icon = Icons.Outlined.Wallpaper,
                                enabled = false,
                            )
                        }
                    }
                    if (show("accent")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_accent),
                            summary = stringResource(if (dynamicOn) R.string.settings_accent_dynamic_hint else R.string.settings_accent_summary),
                            icon = Icons.Outlined.Palette,
                            enabled = !dynamicOn,
                        )
                        AccentPicker(
                            selected = s.accent, enabled = !dynamicOn,
                            customHue = s.customHue, customSaturation = s.customSaturation,
                            onSelect = vm::setAccent,
                        )
                    }
                    if (show("custom_color") && !dynamicOn && s.accent == Accent.CUSTOM) {
                        CustomColorPicker(
                            hue = s.customHue, saturation = s.customSaturation,
                            onChange = vm::setCustomSeed,
                        )
                    }
                    if (show("contrast")) {
                        LabeledSegments(
                            label = stringResource(R.string.theme102_contrast),
                            icon = Icons.Outlined.Contrast,
                            options = listOf(
                                ContrastLevel.NORMAL to stringResource(R.string.theme102_contrast_normal),
                                ContrastLevel.HIGH to stringResource(R.string.theme102_contrast_high),
                            ),
                            selected = s.contrast,
                            onSelect = vm::setContrast,
                        )
                    }
                    if (show("text_size")) {
                        LabeledSegments(
                            label = stringResource(R.string.theme102_text_size),
                            icon = Icons.Outlined.Language,
                            options = listOf(
                                TextSize.SMALL to stringResource(R.string.theme102_text_small),
                                TextSize.NORMAL to stringResource(R.string.theme102_text_normal),
                                TextSize.LARGE to stringResource(R.string.theme102_text_large),
                                TextSize.EXTRA_LARGE to stringResource(R.string.theme102_text_xl),
                            ),
                            selected = s.textSize,
                            onSelect = vm::setTextSize,
                        )
                    }
                    if (show("density")) {
                        LabeledSegments(
                            label = stringResource(R.string.theme102_density),
                            icon = Icons.Outlined.Palette,
                            options = listOf(
                                DensityMode.COMPACT to stringResource(R.string.theme102_density_compact),
                                DensityMode.NORMAL to stringResource(R.string.theme102_density_normal),
                                DensityMode.COMFORTABLE to stringResource(R.string.theme102_density_comfortable),
                            ),
                            selected = s.densityMode,
                            onSelect = vm::setDensityMode,
                        )
                    }
                    if (show("animations")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_animations),
                            summary = stringResource(R.string.settings_animations_summary),
                            icon = Icons.Outlined.AutoAwesome,
                            checked = s.animationsEnabled,
                            onCheckedChange = vm::setAnimationsEnabled,
                        )
                    }
                    if (show("language")) {
                        LabeledSegments(
                            label = stringResource(R.string.settings_language),
                            supporting = stringResource(R.string.settings_language_summary),
                            icon = Icons.Outlined.Language,
                            options = listOf(
                                "" to stringResource(R.string.language_system),
                                "es" to stringResource(R.string.language_spanish),
                                "en" to stringResource(R.string.language_english),
                            ),
                            selected = s.preferredLanguage,
                            onSelect = { code ->
                                vm.setPreferredLanguage(code)
                                applyAppLanguage(context, code)
                                activity?.recreate()
                            },
                        )
                    }
                }
            }

            // ---- AI & Gemini -----------------------------------------------------------------------------------------
            if (sectionShow("ai_key", "ai_free_key", "ai_manage", "ai_skills", *com.horivya.app.domain.AiSkills.all.map { "ai_skill_" + it.id }.toTypedArray())) item {
                SettingsGroup(
                    stringResource(R.string.settings101_section_ai), icon = Icons.Filled.AutoAwesome, toneIndex = 2,
                    subtitle = stringResource(R.string.set104_sub_ai), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("ai_key")) {
                        val model = s.geminiModel.removePrefix("models/").trim()
                        SettingsItem(
                            title = stringResource(
                                if (connections.hasGeminiKey) R.string.settings101_ai_key_on else R.string.settings101_ai_key_off,
                            ),
                            summary = if (connections.hasGeminiKey) {
                                stringResource(R.string.settings101_ai_key_on_summary) +
                                    (if (model.isNotEmpty()) "\n" + stringResource(R.string.settings101_ai_model, model) else "")
                            } else {
                                stringResource(R.string.settings101_ai_key_off_summary)
                            },
                            icon = Icons.Outlined.Key,
                            trailing = {
                                Icon(
                                    if (connections.hasGeminiKey) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (connections.hasGeminiKey) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            },
                        )
                    }
                    if (show("ai_free_key")) {
                        SettingsItem(
                            title = stringResource(R.string.gemini_key_get_free),
                            summary = stringResource(R.string.settings101_ai_free_key_summary),
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            onClick = {
                                if (!context.openWebPage(GEMINI_KEY_URL)) {
                                    scope.showMessage(snackbar, resources.getString(R.string.gemini_key_open_failed))
                                }
                            },
                        )
                    }
                    if (show("ai_manage")) {
                        NavRow(
                            Icons.Outlined.AutoAwesome,
                            stringResource(R.string.ai_settings),
                            stringResource(R.string.settings101_ai_manage_summary),
                        ) { nav.openAiSettings() }
                    }
                    if (show("ai_skills")) {
                        SettingsItem(
                            title = stringResource(R.string.skill106_settings_title),
                            summary = stringResource(R.string.skill106_settings_summary),
                            icon = Icons.Outlined.AutoAwesome,
                        )
                    }
                    com.horivya.app.domain.AiSkills.all.forEach { skill ->
                        if (show("ai_skill_" + skill.id)) {
                            SettingsSwitch(
                                title = stringResource(com.horivya.app.ui.ai.aiSkillTitleRes(skill)),
                                summary = stringResource(com.horivya.app.ui.ai.aiSkillDescRes(skill)),
                                icon = com.horivya.app.ui.ai.aiSkillIcon(skill),
                                checked = com.horivya.app.domain.AiSkills.isEnabled(skill, s.aiDisabledSkills),
                                onCheckedChange = { enabled -> vm.setAiSkillEnabled(skill, enabled) },
                            )
                        }
                    }
                }
            }

            // ---- Google Calendar -------------------------------------------------------------------------------------
            if (show("calendar")) item {
                SettingsGroup(
                    stringResource(R.string.google_calendar_title), icon = Icons.Filled.Event, toneIndex = 3,
                    subtitle = stringResource(R.string.set104_sub_calendar), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    val status = when {
                        !connections.googleEnabled -> stringResource(R.string.settings101_calendar_off)
                        !connections.googleHasPermission -> stringResource(R.string.settings101_calendar_no_permission)
                        else -> stringResource(R.string.settings101_calendar_on)
                    }
                    val detail = when {
                        !connections.googleEnabled -> stringResource(R.string.settings101_calendar_off_summary)
                        !connections.googleHasPermission -> stringResource(R.string.settings101_calendar_no_permission_summary)
                        else -> stringResource(R.string.settings101_calendar_on_summary) +
                            (if (connections.googleLastSyncAt > 0L) {
                                "\n" + stringResource(R.string.settings101_calendar_last_sync, relativeTime(connections.googleLastSyncAt))
                            } else {
                                ""
                            })
                    }
                    NavRow(
                        Icons.Outlined.Event,
                        stringResource(R.string.google_calendar_title),
                        status + " · " + detail,
                    ) { nav.openAvailability() }
                }
            }

            // ---- Reminders & notifications ---------------------------------------------------------------------------
            if (sectionShow("notifications", "exact_alarms", "battery", "default_reminder", "auto_reminder", "agenda", "agenda_time", "alert_snooze", "alert_repeat", "alert_quiet", "alert_quiet_start", "alert_quiet_end", "alert_evening", "alert_evening_time", "alert_diagnostic", "alert_channels", "private_mode")) item {
                SettingsGroup(
                    stringResource(R.string.settings_section_reminders), icon = Icons.Filled.NotificationsActive, toneIndex = 4,
                    subtitle = stringResource(R.string.set104_sub_reminders), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("notifications")) {
                        PermissionRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = stringResource(R.string.settings_notifications),
                            ok = access.notificationsAllowed,
                            okText = stringResource(R.string.settings_status_allowed),
                            notOkText = stringResource(R.string.settings_status_off),
                            explanation = stringResource(
                                if (access.notificationsAllowed) R.string.settings_notifications_on_summary
                                else R.string.settings_notifications_off_summary,
                            ),
                            action = if (access.notificationsAllowed) null else {
                                val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !access.notificationsBlocked &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                if (canAsk) {
                                    stringResource(R.string.settings_allow) to {
                                        context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ASKED_NOTIFICATIONS, true) }
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    stringResource(R.string.settings_open_settings) to { context.openNotificationSettings() }
                                }
                            },
                        )
                    }
                    if (show("exact_alarms") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PermissionRow(
                            icon = Icons.Outlined.AccessAlarm,
                            title = stringResource(R.string.settings_exact_alarms),
                            ok = access.exactAlarms,
                            okText = stringResource(R.string.settings_status_allowed),
                            notOkText = stringResource(R.string.settings_status_not_allowed),
                            explanation = stringResource(
                                if (access.exactAlarms) R.string.settings_exact_alarms_on_summary
                                else R.string.settings_exact_alarms_off_summary,
                            ),
                            action = if (access.exactAlarms) null else stringResource(R.string.settings_allow) to {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
                                if (!context.startSafely(intent)) context.openAppDetails()
                            },
                        )
                    }
                    if (show("battery")) {
                        PermissionRow(
                            icon = Icons.Outlined.BatterySaver,
                            title = stringResource(R.string.settings_battery),
                            ok = access.batteryUnrestricted,
                            okText = stringResource(R.string.settings_status_unrestricted),
                            notOkText = stringResource(R.string.settings_status_optimised),
                            explanation = stringResource(R.string.settings_battery_summary) + " " +
                                stringResource(R.string.alerts102_battery_brand, Build.MANUFACTURER.replaceFirstChar { it.uppercase() }),
                            neutralWhenNotOk = true,
                            action = stringResource(R.string.settings_battery_open) to {
                                if (!context.startSafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) context.openAppDetails()
                            },
                        )
                    }
                    if (show("default_reminder")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_default_reminder),
                            summary = stringResource(
                                R.string.settings_default_reminder_summary,
                                Formatters.minutesOfDay(context, s.defaultReminderMinutes),
                            ),
                            icon = Icons.Outlined.Alarm,
                            onClick = { dialog = SettingsDialog.REMINDER_TIME },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("auto_reminder")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_auto_reminder),
                            summary = stringResource(R.string.settings_auto_reminder_summary),
                            icon = Icons.Outlined.AlarmAdd,
                            checked = s.autoReminder,
                            onCheckedChange = vm::setAutoReminder,
                        )
                    }
                    if (show("agenda")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_agenda),
                            summary = stringResource(R.string.settings_agenda_summary),
                            icon = Icons.Outlined.ViewAgenda,
                            checked = s.dailyAgendaEnabled,
                            onCheckedChange = vm::setDailyAgendaEnabled,
                        )
                    }
                    if (show("agenda_time")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_agenda_time),
                            summary = Formatters.minutesOfDay(context, s.dailyAgendaMinutes),
                            icon = Icons.Outlined.Today,
                            enabled = s.dailyAgendaEnabled,
                            onClick = { dialog = SettingsDialog.AGENDA_TIME },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("alert_snooze")) {
                        SettingsItem(
                            title = stringResource(R.string.alerts102_snooze_title),
                            summary = stringResource(R.string.alerts102_snooze_summary) + " · " +
                                stringResource(R.string.alerts102_minutes_short, s.notificationSnoozeMinutes),
                            icon = Icons.Outlined.Timer,
                            onClick = { dialog = SettingsDialog.SNOOZE },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("alert_repeat")) {
                        SettingsItem(
                            title = stringResource(R.string.alerts102_repeat_title),
                            summary = stringResource(R.string.alerts102_repeat_summary) + " · " +
                                if (s.notificationRepeatMinutes == 0) stringResource(R.string.alerts102_repeat_off)
                                else stringResource(R.string.alerts102_minutes_short, s.notificationRepeatMinutes),
                            icon = Icons.Outlined.Replay,
                            onClick = { dialog = SettingsDialog.REPEAT },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("alert_quiet")) {
                        SettingsSwitch(
                            title = stringResource(R.string.alerts102_quiet_title),
                            summary = stringResource(R.string.alerts102_quiet_summary),
                            icon = Icons.Outlined.Bedtime,
                            checked = s.quietHoursEnabled,
                            onCheckedChange = vm::setQuietHoursEnabled,
                        )
                    }
                    if (show("alert_quiet_start")) {
                        SettingsItem(
                            title = stringResource(R.string.alerts102_quiet_start),
                            summary = Formatters.minutesOfDay(context, s.quietStartMinutes),
                            icon = Icons.Outlined.Bedtime,
                            enabled = s.quietHoursEnabled,
                            onClick = { dialog = SettingsDialog.QUIET_START },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("alert_quiet_end")) {
                        SettingsItem(
                            title = stringResource(R.string.alerts102_quiet_end),
                            summary = Formatters.minutesOfDay(context, s.quietEndMinutes),
                            icon = Icons.Outlined.Bedtime,
                            enabled = s.quietHoursEnabled,
                            onClick = { dialog = SettingsDialog.QUIET_END },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("private_mode")) {
                        SettingsSwitch(
                            title = stringResource(R.string.c105_private_title),
                            summary = stringResource(R.string.c105_private_desc),
                            icon = Icons.Outlined.VisibilityOff,
                            checked = s.privateMode,
                            onCheckedChange = vm::setPrivateMode,
                        )
                    }
                    if (show("alert_evening")) {
                        SettingsSwitch(
                            title = stringResource(R.string.alerts102_evening_title_setting),
                            summary = stringResource(R.string.alerts102_evening_summary),
                            icon = Icons.Outlined.ViewAgenda,
                            checked = s.eveningSummaryEnabled,
                            onCheckedChange = vm::setEveningSummaryEnabled,
                        )
                    }
                    if (show("alert_evening_time")) {
                        SettingsItem(
                            title = stringResource(R.string.alerts102_evening_time),
                            summary = Formatters.minutesOfDay(context, s.eveningSummaryMinutes),
                            icon = Icons.Outlined.Today,
                            enabled = s.eveningSummaryEnabled,
                            onClick = { dialog = SettingsDialog.EVENING_TIME },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("alert_diagnostic")) {
                        val nextText = nextAlarmAt?.let {
                            stringResource(
                                R.string.alerts102_diagnostic_next,
                                DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
                            )
                        } ?: stringResource(R.string.alerts102_diagnostic_none)
                        val channelOn = stringResource(R.string.alerts102_channel_on)
                        val channelOff = stringResource(R.string.alerts102_channel_off)
                        val channelSilent = stringResource(R.string.alerts102_channel_silent)
                        val channelText = listOf(
                            Notifications.CHANNEL_REMINDERS to stringResource(R.string.channel_reminders),
                            Notifications.CHANNEL_ROUTINES to stringResource(R.string.channel_routines),
                            Notifications.CHANNEL_AGENDA to stringResource(R.string.channel_agenda),
                            Notifications.CHANNEL_FOCUS to stringResource(R.string.channel_focus),
                            Notifications.CHANNEL_UPDATES to stringResource(R.string.channel_updates),
                            Notifications.CHANNEL_BACKUPS to stringResource(R.string.channel_backups),
                        ).joinToString(" · ") { (id, label) ->
                            val importance = Notifications.channelImportance(context, id)
                            val state = when {
                                importance == null -> channelOn
                                importance <= android.app.NotificationManager.IMPORTANCE_NONE -> channelOff
                                importance <= android.app.NotificationManager.IMPORTANCE_LOW -> channelSilent
                                else -> channelOn
                            }
                            label + ": " + state
                        }
                        SettingsItem(
                            title = stringResource(R.string.alerts102_diagnostic_title),
                            summary = nextText + "\n" + stringResource(R.string.alerts102_diagnostic_channels, channelText),
                            icon = Icons.Outlined.NotificationsActive,
                            onClick = {
                                val sent = Notifications.showTest(context)
                                scope.showMessage(
                                    snackbar,
                                    resources.getString(if (sent) R.string.alerts102_test_sent else R.string.alerts102_test_blocked),
                                )
                            },
                            trailing = { Text(stringResource(R.string.alerts102_test_button), style = MaterialTheme.typography.labelLarge) },
                        )
                    }
                    if (show("alert_channels")) {
                        SettingsItem(
                            title = stringResource(R.string.alerts102_channel_settings),
                            summary = stringResource(R.string.alerts102_channel_settings_summary),
                            icon = Icons.Outlined.NotificationsActive,
                            onClick = { context.openNotificationSettings() },
                            trailing = { Chevron() },
                        )
                    }
                }
            }


            // ---- Permissions -----------------------------------------------------------------------------------------
            // Every permission Horivya declares that the user can grant or revoke, with its real current state.
            // (Notifications and exact alarms also appear under Reminders, where they belong contextually.)
            if (sectionShow("perm_notifications", "perm_exact", "perm_calendar", "perm_mic", "perm_install")) item {
                SettingsGroup(
                    stringResource(R.string.perm101_section), icon = Icons.Filled.Shield, toneIndex = 5,
                    subtitle = stringResource(R.string.set104_sub_permissions), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    Text(
                        stringResource(R.string.perm101_section_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    if (show("perm_notifications")) {
                        PermissionRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = stringResource(R.string.perm101_notifications_title),
                            ok = access.notificationsAllowed,
                            okText = stringResource(R.string.perm101_granted),
                            notOkText = stringResource(R.string.perm101_pending),
                            explanation = stringResource(R.string.perm101_notifications_desc),
                            neutralWhenNotOk = true,
                            action = if (access.notificationsAllowed) null else {
                                val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !access.notificationsBlocked &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                if (canAsk) {
                                    stringResource(R.string.perm101_grant) to {
                                        context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ASKED_NOTIFICATIONS, true) }
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    stringResource(R.string.perm101_open_settings) to { context.openNotificationSettings() }
                                }
                            },
                        )
                    }
                    if (show("perm_exact") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PermissionRow(
                            icon = Icons.Outlined.AccessAlarm,
                            title = stringResource(R.string.perm101_exact_title),
                            ok = access.exactAlarms,
                            okText = stringResource(R.string.perm101_granted),
                            notOkText = stringResource(R.string.perm101_pending),
                            explanation = stringResource(R.string.perm101_exact_desc),
                            neutralWhenNotOk = true,
                            action = if (access.exactAlarms) null else stringResource(R.string.perm101_grant) to {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
                                if (!context.startSafely(intent)) context.openAppDetails()
                            },
                        )
                    }
                    if (show("perm_calendar")) {
                        val calendarOk = access.calendarRead && access.calendarWrite
                        PermissionRow(
                            icon = Icons.Outlined.Event,
                            title = stringResource(R.string.perm101_calendar_title),
                            ok = calendarOk,
                            okText = stringResource(R.string.perm101_granted),
                            notOkText = stringResource(
                                if (access.calendarRead != access.calendarWrite) R.string.perm101_partial else R.string.perm101_pending,
                            ),
                            explanation = stringResource(R.string.perm101_calendar_desc),
                            neutralWhenNotOk = true,
                            action = if (calendarOk) null else if ("calendar" in permDenied) {
                                stringResource(R.string.perm101_open_settings) to { context.openAppDetails() }
                            } else {
                                stringResource(R.string.perm101_grant) to {
                                    val missing = buildList {
                                        if (!access.calendarRead) add(Manifest.permission.READ_CALENDAR)
                                        if (!access.calendarWrite) add(Manifest.permission.WRITE_CALENDAR)
                                    }
                                    calendarLauncher.launch(missing.toTypedArray())
                                }
                            },
                        )
                    }
                    if (show("perm_mic")) {
                        PermissionRow(
                            icon = Icons.Outlined.Mic,
                            title = stringResource(R.string.perm101_mic_title),
                            ok = access.microphone,
                            okText = stringResource(R.string.perm101_granted),
                            notOkText = stringResource(R.string.perm101_pending),
                            explanation = stringResource(R.string.perm101_mic_desc),
                            neutralWhenNotOk = true,
                            action = if (access.microphone) null else if ("mic" in permDenied) {
                                stringResource(R.string.perm101_open_settings) to { context.openAppDetails() }
                            } else {
                                stringResource(R.string.perm101_grant) to {
                                    microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                        )
                    }
                    if (show("perm_install")) {
                        PermissionRow(
                            icon = Icons.Outlined.SystemUpdate,
                            title = stringResource(R.string.perm101_install_title),
                            ok = access.installUpdates,
                            okText = stringResource(R.string.perm101_granted),
                            notOkText = stringResource(R.string.perm101_pending),
                            explanation = stringResource(R.string.perm101_install_desc),
                            neutralWhenNotOk = true,
                            action = if (access.installUpdates) null else stringResource(R.string.perm101_grant) to {
                                if (!context.startSafely(UpdateInstaller.unknownAppSourcesIntent(context))) context.openAppDetails()
                            },
                        )
                    }
                }
            }

            // ---- Tasks -----------------------------------------------------------------------------------------------
            if (sectionShow("week_start", "day_start", "show_completed", "trash_retention")) item {
                SettingsGroup(
                    stringResource(R.string.settings_section_tasks), icon = Icons.Filled.TaskAlt, toneIndex = 6,
                    subtitle = stringResource(R.string.set104_sub_tasks), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("week_start")) {
                        LabeledSegments(
                            label = stringResource(R.string.settings_week_start),
                            icon = Icons.Outlined.CalendarViewWeek,
                            options = listOf(true to stringResource(R.string.settings_monday), false to stringResource(R.string.settings_sunday)),
                            selected = s.weekStartsMonday,
                            onSelect = vm::setWeekStartsMonday,
                        )
                    }
                    if (show("day_start")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_day_start),
                            summary = if (s.dayStartMinutes == 0) stringResource(R.string.settings_day_start_midnight)
                            else stringResource(R.string.settings_day_start_summary, Formatters.minutesOfDay(context, s.dayStartMinutes)),
                            icon = Icons.Outlined.Bedtime,
                            onClick = { dialog = SettingsDialog.DAY_START },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("show_completed")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_show_completed_today),
                            summary = stringResource(R.string.settings_show_completed_today_summary),
                            icon = Icons.Outlined.CheckCircle,
                            checked = s.showCompletedToday,
                            onCheckedChange = vm::setShowCompletedToday,
                        )
                    }
                    if (show("trash_retention")) {
                        LabeledSegments(
                            label = stringResource(R.string.settings_trash_retention),
                            supporting = stringResource(R.string.settings_trash_retention_summary),
                            icon = Icons.Outlined.DeleteSweep,
                            options = listOf(7, 30, 90).map { it to resources.getQuantityString(R.plurals.settings_days, it, it) },
                            selected = s.trashRetentionDays,
                            onSelect = vm::setTrashRetentionDays,
                        )
                    }
                }
            }

            // ---- Shopping & focus ------------------------------------------------------------------------------------
            if (sectionShow("prices", "currency", "focus_length", "focus_character", "focus_open")) item {
                SettingsGroup(
                    stringResource(R.string.settings101_section_shopping_focus), icon = Icons.Filled.ShoppingBag, toneIndex = 7,
                    subtitle = stringResource(R.string.set104_sub_shopping_focus), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("prices")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_prices),
                            summary = stringResource(R.string.settings_prices_summary),
                            icon = Icons.Outlined.Payments,
                            checked = s.showShoppingPrices,
                            onCheckedChange = vm::setShowShoppingPrices,
                        )
                    }
                    if (show("currency")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_currency),
                            summary = s.currencySymbol.ifEmpty { stringResource(R.string.settings_currency_none) },
                            icon = Icons.Outlined.CurrencyExchange,
                            enabled = s.showShoppingPrices,
                            onClick = { dialog = SettingsDialog.CURRENCY },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("focus_length")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_focus_length),
                            summary = resources.getQuantityString(R.plurals.settings_minutes, s.focusMinutes, s.focusMinutes),
                            icon = Icons.Outlined.Timer,
                            onClick = { dialog = SettingsDialog.FOCUS },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("focus_character")) {
                        SettingsItem(
                            title = stringResource(R.string.settings103_character_title),
                            summary = stringResource(s.focusCharacter.nameRes) + " · " + stringResource(s.focusCharacter.traitRes),
                            icon = Icons.Outlined.SelfImprovement,
                            onClick = { dialog = SettingsDialog.CHARACTER },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("focus_open")) {
                        NavRow(
                            Icons.Outlined.SelfImprovement,
                            stringResource(R.string.focus_title),
                            stringResource(R.string.settings_focus_summary),
                        ) { nav.openFocus(0) }
                    }
                }
            }

            // ---- Home-screen widgets ---------------------------------------------------------------------------------
            if (sectionShow("widgets_intro") || WidgetPinning.entries.indices.any { show("widget_$it") }) item {
                SettingsGroup(
                    stringResource(R.string.settings_section_widgets), icon = Icons.Filled.Widgets, toneIndex = 8,
                    subtitle = stringResource(R.string.set104_sub_widgets), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    val pinSupported = remember { WidgetPinning.isSupported(context) }
                    if (show("widgets_intro")) {
                        Text(
                            stringResource(if (pinSupported) R.string.settings_widgets_explain else R.string.settings_widgets_unsupported),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    WidgetPinning.entries.forEachIndexed { i, w ->
                        if (show("widget_$i")) {
                            SettingsItem(
                                title = stringResource(w.label),
                                summary = stringResource(w.description),
                                icon = Icons.Outlined.Widgets,
                                enabled = pinSupported,
                                onClick = { WidgetPinning.requestPin(context, w.receiver) },
                                trailing = if (pinSupported) {
                                    { Icon(Icons.Outlined.AddToHomeScreen, stringResource(R.string.settings_widgets_add)) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }

            // ---- Backups ---------------------------------------------------------------------------------------------
            if (show("backup")) item {
                SettingsGroup(
                    stringResource(R.string.backup_title), icon = Icons.Filled.SettingsBackupRestore, toneIndex = 9,
                    subtitle = stringResource(R.string.set104_sub_backup), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    val autoLabel = stringResource(
                        when (s.backupAutoFrequency) {
                            "DAILY" -> R.string.backup_auto_daily
                            "WEEKLY" -> R.string.backup_auto_weekly
                            else -> R.string.backup_auto_off
                        },
                    )
                    NavRow(
                        Icons.Outlined.SettingsBackupRestore,
                        stringResource(R.string.backup_title),
                        if (s.lastBackupAt > 0L) {
                            stringResource(R.string.settings101_backup_last_summary, relativeTime(s.lastBackupAt), autoLabel)
                        } else {
                            stringResource(R.string.settings101_backup_never_summary, autoLabel)
                        },
                    ) { nav.openBackup() }
                }
            }

            // ---- Data ------------------------------------------------------------------------------------------------
            if (sectionShow("availability", "planning", "templates", "insights", "trash", "archived")) item {
                SettingsGroup(
                    stringResource(R.string.settings_section_data), icon = Icons.Filled.Storage, toneIndex = 10,
                    subtitle = stringResource(R.string.set104_sub_data), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("availability")) {
                        NavRow(
                            Icons.Outlined.EventAvailable,
                            stringResource(R.string.availability_title),
                            stringResource(R.string.availability_settings_summary),
                        ) { nav.openAvailability() }
                    }
                    if (show("planning")) {
                        NavRow(
                            Icons.Outlined.DateRange,
                            stringResource(R.string.planning_title),
                            stringResource(R.string.settings_planning_summary),
                        ) { nav.openPlanning() }
                    }
                    if (show("templates")) {
                        NavRow(
                            Icons.Outlined.FormatListBulleted,
                            stringResource(R.string.templates_title),
                            stringResource(R.string.settings_templates_summary),
                        ) { nav.openTemplates() }
                    }
                    if (show("insights")) {
                        NavRow(
                            Icons.Outlined.Insights,
                            stringResource(R.string.insights_title),
                            stringResource(R.string.settings_insights_summary),
                        ) { nav.openInsights() }
                    }
                    if (show("trash")) {
                        NavRow(
                            Icons.Outlined.DeleteOutline,
                            stringResource(R.string.view_trash),
                            pluralStringResource(R.plurals.settings_trash_summary, s.trashRetentionDays, s.trashRetentionDays),
                        ) { nav.openTaskList(SmartViewKey.TRASH) }
                    }
                    if (show("archived")) {
                        NavRow(
                            Icons.Outlined.Archive,
                            stringResource(R.string.view_archived),
                            stringResource(R.string.settings_archived_summary),
                        ) { nav.openTaskList(SmartViewKey.ARCHIVED) }
                    }
                }
            }

            // ---- Updates ---------------------------------------------------------------------------------------------
            if (sectionShow("update_auto", "update_check", "update_installed", "update_releases")) item {
                SettingsGroup(
                    stringResource(R.string.settings_section_updates), icon = Icons.Filled.Update, toneIndex = 11,
                    subtitle = stringResource(R.string.set104_sub_updates), collapsible = true,
                    initiallyExpanded = false, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("update_auto")) {
                        SettingsSwitch(
                            title = stringResource(R.string.settings_update_auto),
                            summary = stringResource(R.string.settings_update_auto_summary),
                            icon = Icons.Outlined.Update,
                            checked = s.updateCheck == true,
                            onCheckedChange = { enabled ->
                                if (enabled) checkForUpdate(enableFirst = true) else vm.setUpdateCheck(false)
                            },
                        )
                    }
                    if (show("update_check")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_update_check_now),
                            summary = when {
                                checkingForUpdate -> stringResource(R.string.settings_update_checking)
                                s.updateCheck != true -> stringResource(R.string.settings_update_check_now_enable)
                                s.lastUpdateCheckAt <= 0L -> stringResource(R.string.settings_update_never_checked)
                                else -> stringResource(
                                    R.string.settings_update_last_checked,
                                    relativeTime(s.lastUpdateCheckAt),
                                )
                            },
                            icon = Icons.Outlined.Refresh,
                            enabled = !checkingForUpdate,
                            onClick = { checkForUpdate(enableFirst = s.updateCheck != true) },
                            trailing = { Chevron() },
                        )
                    }
                    if (show("update_installed")) {
                        SettingsItem(
                            title = stringResource(R.string.settings_update_installed),
                            summary = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            icon = Icons.Outlined.NewReleases,
                        )
                    }
                    if (show("update_releases")) {
                        SettingsItem(
                            title = stringResource(R.string.update_open_releases),
                            summary = stringResource(R.string.update_open_releases_description),
                            icon = Icons.Outlined.Public,
                            onClick = {
                                if (!context.openWebPage("https://github.com/${BuildConfig.UPDATE_REPO}/releases")) {
                                    scope.showMessage(snackbar, resources.getString(R.string.about_no_browser))
                                }
                            },
                            trailing = {
                                Icon(
                                    Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                }
            }

            // ---- About -----------------------------------------------------------------------------------------------
            if (sectionShow("about", "report", "support", "tutorial")) item {
                SettingsGroup(
                    stringResource(R.string.about_title), icon = Icons.Filled.Info, toneIndex = 12,
                    subtitle = stringResource(R.string.set104_sub_about), collapsible = true,
                    initiallyExpanded = crashPending, forceExpanded = tokens.isNotEmpty(),
                ) {
                    if (show("about")) NavRow(
                        Icons.Outlined.Info,
                        stringResource(R.string.about_name),
                        stringResource(R.string.settings101_about_summary, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    ) { nav.openAbout() }
                    if (show("tutorial")) NavRow(
                        Icons.Filled.School,
                        stringResource(R.string.tut109_title),
                        stringResource(R.string.tut109_subtitle),
                    ) { nav.openTutorial() }
                    if (show("report")) NavRow(
                        Icons.Outlined.BugReport,
                        stringResource(R.string.rep104_title),
                        stringResource(if (crashPending) R.string.rep104_summary_crash else R.string.rep104_summary),
                    ) { showReport = true }
                    if (show("support")) NavRow(
                        Icons.Outlined.Favorite,
                        stringResource(R.string.sup105_title),
                        stringResource(R.string.sup105_summary),
                    ) {
                        if (!com.horivya.app.support.HorivyaSupport.open(context)) {
                            scope.showMessage(snackbar, resources.getString(R.string.sup105_soon))
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            } else {
                item { Spacer(Modifier.height(28.dp)) }
            }
        }

        if (showReport) ReportDialog(
            onDismiss = { showReport = false },
            onError = { message -> scope.showMessage(snackbar, message) },
        )

        when (dialog) {
            SettingsDialog.NAME -> TextFieldDialog(
                title = stringResource(R.string.settings_name),
                initial = s.userName,
                label = stringResource(R.string.settings_name_label),
                supporting = stringResource(R.string.settings_name_hint),
                onConfirm = vm::setUserName,
                onDismiss = { dialog = null },
            )
            SettingsDialog.GOALS -> TextFieldDialog(
                title = stringResource(R.string.onboarding_goals_label),
                initial = s.personalGoals,
                label = stringResource(R.string.onboarding_goals_label),
                supporting = stringResource(R.string.onboarding_goals_text),
                maxLength = 500,
                singleLine = false,
                onConfirm = { goals ->
                    vm.setPersonalGoals(goals)
                    scope.showMessage(snackbar, goalsSavedMessage)
                },
                onDismiss = { dialog = null },
            )
            SettingsDialog.CURRENCY -> TextFieldDialog(
                title = stringResource(R.string.settings_currency),
                initial = s.currencySymbol,
                label = stringResource(R.string.settings_currency_label),
                supporting = stringResource(R.string.settings_currency_hint),
                maxLength = 4,
                onConfirm = vm::setCurrencySymbol,
                onDismiss = { dialog = null },
            )
            SettingsDialog.REMINDER_TIME -> TimePickerDialog(
                initial = LocalTime.of(s.defaultReminderMinutes / 60, s.defaultReminderMinutes % 60),
                onPick = { vm.setDefaultReminderMinutes(it.hour * 60 + it.minute) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.AGENDA_TIME -> TimePickerDialog(
                initial = LocalTime.of(s.dailyAgendaMinutes / 60, s.dailyAgendaMinutes % 60),
                onPick = { vm.setDailyAgendaMinutes(it.hour * 60 + it.minute) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.DAY_START -> {
                val choices = listOf(0, 60, 120, 180, 240, 300, 360)
                ChoiceDialog(
                    title = stringResource(R.string.settings_day_start),
                    options = choices.map { m ->
                        m to if (m == 0) resources.getString(R.string.settings_day_start_midnight_short) else Formatters.minutesOfDay(context, m)
                    },
                    selected = s.dayStartMinutes.takeIf { it in choices } ?: -1,
                    onSelect = vm::setDayStartMinutes,
                    onDismiss = { dialog = null },
                )
            }
            SettingsDialog.FOCUS -> {
                val choices = (FOCUS_CHOICES + s.focusMinutes).distinct().sorted()
                ChoiceDialog(
                    title = stringResource(R.string.settings_focus_length),
                    options = choices.map { it to resources.getQuantityString(R.plurals.settings_minutes, it, it) },
                    selected = s.focusMinutes,
                    onSelect = vm::setFocusMinutes,
                    onDismiss = { dialog = null },
                )
            }
            SettingsDialog.CHARACTER -> CharacterDialog(
                selected = s.focusCharacter,
                onSelect = vm::setFocusCharacter,
                onDismiss = { dialog = null },
            )
            SettingsDialog.SNOOZE -> ChoiceDialog(
                title = stringResource(R.string.alerts102_snooze_title),
                options = com.horivya.app.domain.NotificationPolicy.snoozeChoices.map {
                    it to resources.getString(R.string.alerts102_minutes_short, it)
                },
                selected = s.notificationSnoozeMinutes,
                onSelect = vm::setNotificationSnoozeMinutes,
                onDismiss = { dialog = null },
            )
            SettingsDialog.REPEAT -> ChoiceDialog(
                title = stringResource(R.string.alerts102_repeat_title),
                options = com.horivya.app.domain.NotificationPolicy.repeatChoices.map {
                    it to if (it == 0) resources.getString(R.string.alerts102_repeat_off)
                    else resources.getString(R.string.alerts102_minutes_short, it)
                },
                selected = s.notificationRepeatMinutes,
                onSelect = vm::setNotificationRepeatMinutes,
                onDismiss = { dialog = null },
            )
            SettingsDialog.QUIET_START -> TimePickerDialog(
                initial = LocalTime.of(s.quietStartMinutes / 60, s.quietStartMinutes % 60),
                onPick = { vm.setQuietStartMinutes(it.hour * 60 + it.minute) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.QUIET_END -> TimePickerDialog(
                initial = LocalTime.of(s.quietEndMinutes / 60, s.quietEndMinutes % 60),
                onPick = { vm.setQuietEndMinutes(it.hour * 60 + it.minute) },
                onDismiss = { dialog = null },
            )
            SettingsDialog.EVENING_TIME -> TimePickerDialog(
                initial = LocalTime.of(s.eveningSummaryMinutes / 60, s.eveningSummaryMinutes % 60),
                onPick = { vm.setEveningSummaryMinutes(it.hour * 60 + it.minute) },
                onDismiss = { dialog = null },
            )
            null -> {}
        }
    }
}

private val FOCUS_CHOICES = listOf(15, 20, 25, 30, 45, 50, 60, 90)

@Composable
private fun Chevron() {
    Icon(
        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NavRow(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    SettingsItem(
        title = title,
        summary = summary,
        icon = icon,
        onClick = onClick,
        trailing = { Chevron() },
    )
}

/** A labelled single-choice segmented control, aligned with the icon-tile rows around it. */
@Composable
private fun <T> LabeledSegments(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    supporting: String? = null,
    icon: ImageVector? = null,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) SettingsIconTile(icon)
            Column(Modifier.padding(start = if (icon != null) 14.dp else 0.dp)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                if (supporting != null) {
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = if (icon != null) 54.dp else 0.dp)) {
            options.forEachIndexed { i, (value, text) ->
                SegmentedButton(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(text) }
            }
        }
    }
}

/** A permission or system state: status line, honest explanation and an optional button that fixes it. */
@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    ok: Boolean,
    okText: String,
    notOkText: String,
    explanation: String,
    action: Pair<String, () -> Unit>?,
    neutralWhenNotOk: Boolean = false,
) {
    val statusColor = when {
        ok -> MaterialTheme.colorScheme.primary
        neutralWhenNotOk -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.error
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        SettingsIconTile(icon)
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Icon(
                    if (ok) Icons.Outlined.Check else Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    if (ok) okText else notOkText,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Text(
                explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (action != null) {
                FilledTonalButton(onClick = action.second, modifier = Modifier.padding(top = 10.dp)) { Text(action.first) }
            }
        }
    }
}


/** One-tap looks: seed colour, light/dark and AMOLED together; live preview above repaints at once. */
@Composable
private fun StylePicker(
    settings: com.horivya.app.data.prefs.Settings,
    onApply: (Accent, ThemeMode, Boolean) -> Unit,
) {
    data class Style(val accent: Accent, val mode: ThemeMode, val amoled: Boolean, val labelRes: Int)
    val styles = listOf(
        Style(Accent.FERN, ThemeMode.SYSTEM, false, R.string.design107_style_forest),
        Style(Accent.TOMI_ROSE, ThemeMode.SYSTEM, false, R.string.design107_style_tomi),
        Style(Accent.OCEAN, ThemeMode.SYSTEM, false, R.string.design107_style_ocean),
        Style(Accent.LAVENDER, ThemeMode.DARK, true, R.string.design107_style_lavender_night),
        Style(Accent.CLAY, ThemeMode.SYSTEM, false, R.string.design107_style_honey),
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        styles.forEach { style ->
            val isSelected = !settings.dynamicColor && settings.accent == style.accent &&
                settings.themeMode == style.mode && settings.amoledBlack == style.amoled
            val label = stringResource(style.labelRes)
            val scheme = if (style.mode == ThemeMode.DARK) {
                com.horivya.app.ui.theme.horivyaDarkScheme(seedFor(style.accent, 150, 55))
            } else {
                com.horivya.app.ui.theme.horivyaLightScheme(seedFor(style.accent, 150, 55))
            }
            Column(
                Modifier.width(72.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton) {
                        onApply(style.accent, style.mode, style.amoled)
                    }
                    .semantics { contentDescription = label }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(52.dp)
                        .border(3.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(scheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(26.dp).background(scheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        if (isSelected) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun AccentPicker(
    selected: Accent,
    enabled: Boolean,
    customHue: Int,
    customSaturation: Int,
    onSelect: (Accent) -> Unit,
) {
    val names = mapOf(
        Accent.FERN to R.string.settings_accent_fern,
        Accent.MOSS to R.string.settings_accent_moss,
        Accent.OCEAN to R.string.settings_accent_ocean,
        Accent.DUSK to R.string.settings_accent_dusk,
        Accent.CLAY to R.string.settings_accent_clay,
        Accent.TOMI_ROSE to R.string.theme102_accent_tomi,
        Accent.LAVENDER to R.string.theme102_accent_lavender,
        Accent.CUSTOM to R.string.theme102_accent_custom,
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Accent.entries.forEach { accent ->
            val isSelected = accent == selected
            val label = stringResource(names.getValue(accent))
            val seed = seedFor(accent, customHue, customSaturation)
            Column(
                Modifier.width(72.dp)
                    .selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(accent) })
                    .semantics { contentDescription = label }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(52.dp)
                        .border(3.dp, if (isSelected && enabled) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(
                            if (accent == Accent.CUSTOM) {
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFE83A2E), Color(0xFFF2C063), Color(0xFF2F9E44),
                                        Color(0xFF256A7C), Color(0xFF7A6BC2), Color(0xFFE83A2E),
                                    ),
                                )
                            } else {
                                Brush.radialGradient(listOf(seed.copy(alpha = if (enabled) 1f else 0.35f), seed))
                            },
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun CustomColorPicker(hue: Int, saturation: Int, onChange: (Int, Int) -> Unit) {
    var localHue by remember(hue) { mutableStateOf(hue.toFloat()) }
    var localSaturation by remember(saturation) { mutableStateOf(saturation.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(customSeed(localHue.toInt(), localSaturation.toInt()), CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
            Column(Modifier.padding(start = 14.dp)) {
                Text(stringResource(R.string.theme102_custom_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.theme102_custom_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            stringResource(R.string.theme102_hue) + " · " + localHue.toInt() + "°",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 14.dp),
        )
        Box(
            Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFE83A2E), Color(0xFFF2C063), Color(0xFF2F9E44),
                        Color(0xFF256A7C), Color(0xFF7A6BC2), Color(0xFFC94F63), Color(0xFFE83A2E),
                    ),
                ),
            ),
        )
        Slider(
            value = localHue,
            onValueChange = { localHue = it },
            onValueChangeFinished = { onChange(localHue.toInt(), localSaturation.toInt()) },
            valueRange = 0f..360f,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        )
        Text(
            stringResource(R.string.theme102_saturation) + " · " + localSaturation.toInt() + "%",
            style = MaterialTheme.typography.labelLarge,
        )
        Slider(
            value = localSaturation,
            onValueChange = { localSaturation = it },
            onValueChangeFinished = { onChange(localHue.toInt(), localSaturation.toInt()) },
            valueRange = 20f..100f,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        )
    }
}

/** Mini Hoy + AI hero + buttons + bottom bar, repainted live by the current theme. */
@Composable
private fun ThemePreview() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            stringResource(R.string.theme102_preview),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.theme102_preview_today), style = MaterialTheme.typography.headlineSmall)
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(24.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        )
                        Text(
                            stringResource(R.string.theme102_preview_task),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            stringResource(R.string.theme102_preview_ai),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Button(onClick = {}, modifier = Modifier.padding(top = 10.dp).heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.theme102_preview_organize))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Icons.Outlined.Today, Icons.Outlined.TaskAlt,
                        Icons.Outlined.AutoAwesome, Icons.Outlined.Palette,
                    ).forEachIndexed { index, icon ->
                        Box(
                            Modifier.size(width = 56.dp, height = 36.dp)
                                .background(
                                    if (index == 0) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                icon, contentDescription = null,
                                tint = if (index == 0) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The one and only place to choose the Pomodoro companion (1.0.4): a big
 * animated, draggable preview of the chosen character plus all five
 * thumbnails with name and personality. Focus only shows the chosen one.
 */
@Composable
private fun CharacterDialog(
    selected: FocusCharacter,
    onSelect: (FocusCharacter) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(stringResource(R.string.settings103_character_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.char104_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        FocusMascot(
                            character = selected,
                            mood = TomatoMood.Idle,
                            modifier = Modifier.size(150.dp),
                        )
                        Text(
                            stringResource(R.string.char104_chosen),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        )
                        Text(
                            stringResource(selected.nameRes),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            stringResource(selected.traitRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            stringResource(R.string.char104_preview_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FocusCharacter.entries.forEach { character ->
                        val isSelected = character == selected
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                },
                            ),
                            modifier = Modifier.weight(1f)
                                .selectable(selected = isSelected, role = Role.RadioButton) { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onSelect(character) },
                        ) {
                            Column(
                                Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(Modifier.size(48.dp).clearAndSetSemantics { }) {
                                    CompositionLocalProvider(LocalAnimationsEnabled provides false) {
                                        FocusMascot(
                                            character = character,
                                            mood = TomatoMood.Idle,
                                            modifier = Modifier.size(48.dp),
                                            interactive = false,
                                        )
                                    }
                                }
                                Text(
                                    stringResource(character.nameRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                                Box(
                                    Modifier.padding(top = 3.dp).size(6.dp).background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        CircleShape,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        },
    )
}
