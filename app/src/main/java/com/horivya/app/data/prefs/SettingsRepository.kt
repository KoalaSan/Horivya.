package com.horivya.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Accent palettes used when dynamic colour is off (or unavailable before Android 12). */
enum class Accent { FERN, MOSS, OCEAN, DUSK, CLAY, TOMI_ROSE, LAVENDER, CUSTOM }

enum class ContrastLevel { NORMAL, HIGH }
enum class TextSize(val scale: Float) { SMALL(0.92f), NORMAL(1f), LARGE(1.12f), EXTRA_LARGE(1.25f) }
enum class DensityMode(val scale: Float) { COMPACT(0.92f), NORMAL(1f), COMFORTABLE(1.08f) }

/** Pomodoro companion shown in Focus; drawn in Canvas, no assets. */
enum class FocusCharacter { TOMI, NUBI, BUHO, KOALA, GATO }

enum class TaskSort { SMART, DUE_DATE, PRIORITY, CREATED, TITLE, MANUAL }

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    /** Off by default since 1.1.0: the leaf green of the logo is the app colour.
     * Migration is key-presence based: DataStore only holds dynamic_color/accent
     * when the user actually chose (style picker, switch, accent, onboarding,
     * backup restore), so an absent key means «never chose» and falls to green,
     * while any explicit choice, Material You included, is kept untouched. */
    val dynamicColor: Boolean = false,
    /** Subtle UI animations (transitions, entrances, press feedback). The system "remove animations" setting always wins over this. */
    val animationsEnabled: Boolean = true,
    val accent: Accent = Accent.FERN,
    /** Custom seed colour (Accent.CUSTOM): HSL hue 0..360 and saturation 20..100. */
    val customHue: Int = 150,
    val customSaturation: Int = 55,
    val contrast: ContrastLevel = ContrastLevel.NORMAL,
    val textSize: TextSize = TextSize.NORMAL,
    val densityMode: DensityMode = DensityMode.NORMAL,
    val userName: String = "",
    /** Time used for reminders on tasks that have a date but no time, minutes after midnight. */
    val defaultReminderMinutes: Int = 9 * 60,
    /** Whether a reminder is added automatically when a task gets a due date. */
    val autoReminder: Boolean = true,
    val dailyAgendaEnabled: Boolean = false,
    val dailyAgendaMinutes: Int = 8 * 60,
    /** Minutes used by the Snooze action on task and routine notifications. */
    val notificationSnoozeMinutes: Int = 15,
    /** Re-alert an unattended task reminder after this many minutes (0 = never, max 3 repeats). */
    val notificationRepeatMinutes: Int = 0,
    /** Quiet hours: alerts still arrive, but silently and without heads-up. Focus alerts keep their own toggles. */
    val quietHoursEnabled: Boolean = false,
    val quietStartMinutes: Int = 22 * 60,
    val quietEndMinutes: Int = 7 * 60,
    val eveningSummaryEnabled: Boolean = false,
    val eveningSummaryMinutes: Int = 21 * 60,
    val weekStartsMonday: Boolean = true,
    val showCompletedToday: Boolean = true,
    val taskSort: TaskSort = TaskSort.SMART,
    val hideCheckedShopping: Boolean = false,
    val showShoppingPrices: Boolean = false,
    val currencySymbol: String = "",
    val focusMinutes: Int = 25,
    val focusCharacter: FocusCharacter = FocusCharacter.TOMI,
    val trashRetentionDays: Int = 30,
    val onboardingDone: Boolean = false,
    /** Interactive tutorial finished or skipped; never auto-shown again (relaunchable from Settings/More). */
    val tutorialDone: Boolean = false,
    /** Last tutorial step seen, so «Probar» detours resume where you left off. */
    val tutorialStep: Int = 0,
    val templatesSeeded: Boolean = false,
    val lastQuickAddListId: Long = 0,
    /** When a new day begins, minutes after midnight (0 = midnight). See LogicalDay. */
    val dayStartMinutes: Int = 0,
    /** Automatic update check: null until the user has answered the one-time question, then their answer. */
    val updateCheck: Boolean? = null,
    /** When GitHub last answered an update check, epoch milliseconds (0 = never). */
    val lastUpdateCheckAt: Long = 0,
    /** Version code the user chose to skip in the update popup (0 = none). Newer versions are offered again. */
    val skippedUpdateCode: Int = 0,
    /** Version code already announced with a notification (0 = none), so each version is announced once. */
    val notifiedUpdateCode: Int = 0,
    /** Empty follows the system locale; otherwise an ISO language tag is selected. */
    /** Spanish is the first-run default; the language selector can explicitly choose English or system. */
    val preferredLanguage: String = "es",
    val personalGoals: String = "",
    val onboardingStep: Int = 0,
    val geminiEnabled: Boolean = false,
    val geminiModel: String = "",
    val aiAutomaticModel: Boolean = false,
    val aiMode: String = "BALANCED",
    val aiReadAloud: Boolean = false,
    val aiAutoSendVoice: Boolean = false,
    val aiVoiceTimeoutSeconds: Int = 60,
    val aiVoiceOfflinePreferred: Boolean = true,
    /** System TTS speech rate for reading AI answers (0.8 slow, 1.0 normal, 1.25 fast). */
    val aiTtsRate: Float = 1f,
    val aiReportedTokens: Long = 0,
    val aiCompletedCalls: Long = 0,
    val aiPersonality: String = "friendly",
    val aiResponseStyle: String = "concise",
    val aiResponseLength: Int = 2,
    val aiCustomInstructions: String = "",
    val aiMemoryEnabled: Boolean = true,
    val aiContextTurns: Int = 10,
    val aiAutonomy: String = "ASSISTED",
    val aiConfirmActions: Boolean = true,
    val aiDefaultTaskMinutes: Int = 45,
    val aiBreakMinutes: Int = 15,
    val aiAutoReplan: Boolean = false,
    val aiProtectedStart: Int = 22 * 60,
    val aiProtectedEnd: Int = 7 * 60,
    val aiRequestLimit: Int = 20,
    val aiTokenLimit: Int = 20_000,
    val aiDisabledTools: String = "",
    /** Habilidades de la IA desactivadas (CSV de ids, ver AiSkills). Vacío = todas activas. */
    val aiDisabledSkills: String = "",
    val aiSendMemory: Boolean = false,
    val aiErrorLogging: Boolean = true,
    /** Automatic local backup: "OFF", "DAILY" or "WEEKLY". */
    val backupAutoFrequency: String = "OFF",
    /** How many automatic local backups to keep. */
    val backupRetention: Int = 5,
    /** When the last backup (manual, automatic or exported) was made, epoch ms (0 = never). */
    val lastBackupAt: Long = 0,
    val lastBackupSize: Long = 0,
    /** When we last nudged about a stale backup, epoch ms (0 = never). */
    val lastBackupReminderAt: Long = 0,
    /** Private mode: generic titles in widgets and notifications (mirrored in NotificationPrefs). */
    val privateMode: Boolean = false,
) {
    val sharesAiMemory: Boolean get() = aiMemoryEnabled && aiSendMemory
    val defaultReminderTime: LocalTime get() = LocalTime.of(defaultReminderMinutes / 60, defaultReminderMinutes % 60)
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** User preferences in DataStore. Every write is atomic; reads are a [Flow]. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val amoled = booleanPreferencesKey("amoled_black")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val animations = booleanPreferencesKey("animations_enabled")
        val accent = stringPreferencesKey("accent")
        val customHue = intPreferencesKey("custom_hue")
        val customSaturation = intPreferencesKey("custom_saturation")
        val contrast = stringPreferencesKey("contrast")
        val textSize = stringPreferencesKey("text_size")
        val densityMode = stringPreferencesKey("density_mode")
        val userName = stringPreferencesKey("user_name")
        val defaultReminder = intPreferencesKey("default_reminder_minutes")
        val autoReminder = booleanPreferencesKey("auto_reminder")
        val agendaEnabled = booleanPreferencesKey("daily_agenda_enabled")
        val agendaMinutes = intPreferencesKey("daily_agenda_minutes")
        val notificationSnooze = intPreferencesKey("notification_snooze_minutes")
        val notificationRepeat = intPreferencesKey("notification_repeat_minutes")
        val quietEnabled = booleanPreferencesKey("quiet_hours_enabled")
        val quietStart = intPreferencesKey("quiet_start_minutes")
        val quietEnd = intPreferencesKey("quiet_end_minutes")
        val eveningEnabled = booleanPreferencesKey("evening_summary_enabled")
        val eveningMinutes = intPreferencesKey("evening_summary_minutes")
        val weekStartsMonday = booleanPreferencesKey("week_starts_monday")
        val showCompletedToday = booleanPreferencesKey("show_completed_today")
        val taskSort = stringPreferencesKey("task_sort")
        val hideChecked = booleanPreferencesKey("hide_checked_shopping")
        val showPrices = booleanPreferencesKey("show_shopping_prices")
        val currency = stringPreferencesKey("currency_symbol")
        val focusMinutes = intPreferencesKey("focus_minutes")
        val trashDays = intPreferencesKey("trash_retention_days")
        val onboarding = booleanPreferencesKey("onboarding_done")
        val tutorialDone = booleanPreferencesKey("tutorial_done")
        val tutorialStep = intPreferencesKey("tutorial_step")
        val templatesSeeded = booleanPreferencesKey("templates_seeded")
        val lastQuickAddList = longPreferencesKey("last_quick_add_list")
        val dayStart = intPreferencesKey("day_start_minutes")
        val updateCheck = booleanPreferencesKey("update_check")
        val lastUpdateCheck = longPreferencesKey("last_update_check_at")
        val skippedUpdate = intPreferencesKey("skipped_update_code")
        val notifiedUpdate = intPreferencesKey("notified_update_code")
        val language = stringPreferencesKey("preferred_language")
        val goals = stringPreferencesKey("personal_goals")
        val onboardingStep = intPreferencesKey("onboarding_step")
        val geminiEnabled = booleanPreferencesKey("gemini_enabled")
        val aiMode = stringPreferencesKey("ai_mode")
        val aiReadAloud = booleanPreferencesKey("ai_read_aloud")
        val aiAutoSendVoice = booleanPreferencesKey("ai_auto_send_voice")
        val aiVoiceTimeoutSeconds = intPreferencesKey("ai_voice_timeout_seconds")
        val aiVoiceOfflinePreferred = booleanPreferencesKey("ai_voice_offline_preferred")
        val aiTtsRate = floatPreferencesKey("ai_tts_rate")
        val aiReportedTokens = longPreferencesKey("ai_reported_tokens")
        val aiCompletedCalls = longPreferencesKey("ai_completed_calls")
        val geminiModel = stringPreferencesKey("gemini_model")
        val aiAutomaticModel = booleanPreferencesKey("ai_automatic_model")
        val aiPersonality = stringPreferencesKey("ai_personality")
        val aiResponseStyle = stringPreferencesKey("ai_response_style")
        val aiResponseLength = intPreferencesKey("ai_response_length")
        val aiCustomInstructions = stringPreferencesKey("ai_custom_instructions")
        val aiMemoryEnabled = booleanPreferencesKey("ai_memory_enabled")
        val aiContextTurns = intPreferencesKey("ai_context_turns")
        val aiAutonomy = stringPreferencesKey("ai_autonomy")
        val aiConfirmActions = booleanPreferencesKey("ai_confirm_actions")
        val aiDefaultTaskMinutes = intPreferencesKey("ai_default_task_minutes")
        val aiBreakMinutes = intPreferencesKey("ai_break_minutes")
        val aiAutoReplan = booleanPreferencesKey("ai_auto_replan")
        val aiProtectedStart = intPreferencesKey("ai_protected_start")
        val aiProtectedEnd = intPreferencesKey("ai_protected_end")
        val aiRequestLimit = intPreferencesKey("ai_request_limit")
        val aiTokenLimit = intPreferencesKey("ai_token_limit")
        val aiDisabledTools = stringPreferencesKey("ai_disabled_tools")
        val aiDisabledSkills = stringPreferencesKey("ai_disabled_skills")
        val aiSendMemory = booleanPreferencesKey("ai_send_memory")
        val aiErrorLogging = booleanPreferencesKey("ai_error_logging")
        val backupAutoFrequency = stringPreferencesKey("backup_auto_frequency")
        val backupRetention = intPreferencesKey("backup_retention")
        val lastBackupAt = longPreferencesKey("last_backup_at")
        val lastBackupSize = longPreferencesKey("last_backup_size")
        val lastBackupReminderAt = longPreferencesKey("last_backup_reminder_at")
        val focusCharacter = stringPreferencesKey("focus_character")
        val privateMode = booleanPreferencesKey("private_mode")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        val d = Settings()
        Settings(
            themeMode = p[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
            amoledBlack = p[Keys.amoled] ?: d.amoledBlack,
            dynamicColor = p[Keys.dynamic] ?: d.dynamicColor,
            animationsEnabled = p[Keys.animations] ?: d.animationsEnabled,
            accent = p[Keys.accent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: d.accent,
            customHue = (p[Keys.customHue] ?: d.customHue).coerceIn(0, 360),
            customSaturation = (p[Keys.customSaturation] ?: d.customSaturation).coerceIn(20, 100),
            contrast = p[Keys.contrast]?.let { runCatching { ContrastLevel.valueOf(it) }.getOrNull() } ?: d.contrast,
            textSize = p[Keys.textSize]?.let { runCatching { TextSize.valueOf(it) }.getOrNull() } ?: d.textSize,
            densityMode = p[Keys.densityMode]?.let { runCatching { DensityMode.valueOf(it) }.getOrNull() } ?: d.densityMode,
            userName = p[Keys.userName] ?: d.userName,
            defaultReminderMinutes = p[Keys.defaultReminder] ?: d.defaultReminderMinutes,
            autoReminder = p[Keys.autoReminder] ?: d.autoReminder,
            dailyAgendaEnabled = p[Keys.agendaEnabled] ?: d.dailyAgendaEnabled,
            dailyAgendaMinutes = p[Keys.agendaMinutes] ?: d.dailyAgendaMinutes,
            notificationSnoozeMinutes = com.horivya.app.domain.NotificationPolicy.cleanSnooze(p[Keys.notificationSnooze] ?: d.notificationSnoozeMinutes),
            notificationRepeatMinutes = com.horivya.app.domain.NotificationPolicy.cleanRepeat(p[Keys.notificationRepeat] ?: d.notificationRepeatMinutes),
            quietHoursEnabled = p[Keys.quietEnabled] ?: d.quietHoursEnabled,
            quietStartMinutes = (p[Keys.quietStart] ?: d.quietStartMinutes).coerceIn(0, 1439),
            quietEndMinutes = (p[Keys.quietEnd] ?: d.quietEndMinutes).coerceIn(0, 1439),
            eveningSummaryEnabled = p[Keys.eveningEnabled] ?: d.eveningSummaryEnabled,
            eveningSummaryMinutes = (p[Keys.eveningMinutes] ?: d.eveningSummaryMinutes).coerceIn(0, 1439),
            weekStartsMonday = p[Keys.weekStartsMonday] ?: d.weekStartsMonday,
            showCompletedToday = p[Keys.showCompletedToday] ?: d.showCompletedToday,
            taskSort = p[Keys.taskSort]?.let { runCatching { TaskSort.valueOf(it) }.getOrNull() } ?: d.taskSort,
            hideCheckedShopping = p[Keys.hideChecked] ?: d.hideCheckedShopping,
            showShoppingPrices = p[Keys.showPrices] ?: d.showShoppingPrices,
            currencySymbol = p[Keys.currency] ?: d.currencySymbol,
            focusMinutes = p[Keys.focusMinutes] ?: d.focusMinutes,
            focusCharacter = p[Keys.focusCharacter]?.let { runCatching { FocusCharacter.valueOf(it) }.getOrNull() } ?: d.focusCharacter,
            trashRetentionDays = p[Keys.trashDays] ?: d.trashRetentionDays,
            onboardingDone = p[Keys.onboarding] ?: d.onboardingDone,
            tutorialDone = p[Keys.tutorialDone] ?: d.tutorialDone,
            tutorialStep = p[Keys.tutorialStep] ?: d.tutorialStep,
            templatesSeeded = p[Keys.templatesSeeded] ?: d.templatesSeeded,
            lastQuickAddListId = p[Keys.lastQuickAddList] ?: d.lastQuickAddListId,
            dayStartMinutes = p[Keys.dayStart] ?: d.dayStartMinutes,
            updateCheck = p[Keys.updateCheck],
            lastUpdateCheckAt = p[Keys.lastUpdateCheck] ?: d.lastUpdateCheckAt,
            skippedUpdateCode = p[Keys.skippedUpdate] ?: d.skippedUpdateCode,
            notifiedUpdateCode = p[Keys.notifiedUpdate] ?: d.notifiedUpdateCode,
            preferredLanguage = p[Keys.language] ?: d.preferredLanguage,
            personalGoals = p[Keys.goals] ?: d.personalGoals,
            onboardingStep = p[Keys.onboardingStep] ?: d.onboardingStep,
            geminiEnabled = p[Keys.geminiEnabled] ?: d.geminiEnabled,
            aiMode = p[Keys.aiMode] ?: d.aiMode,
            aiReadAloud = p[Keys.aiReadAloud] ?: d.aiReadAloud,
            aiAutoSendVoice = p[Keys.aiAutoSendVoice] ?: d.aiAutoSendVoice,
            aiVoiceTimeoutSeconds = p[Keys.aiVoiceTimeoutSeconds] ?: d.aiVoiceTimeoutSeconds,
            aiVoiceOfflinePreferred = p[Keys.aiVoiceOfflinePreferred] ?: d.aiVoiceOfflinePreferred,
            aiTtsRate = (p[Keys.aiTtsRate] ?: d.aiTtsRate).coerceIn(0.5f, 2f),
            aiReportedTokens = p[Keys.aiReportedTokens] ?: 0L,
            aiCompletedCalls = p[Keys.aiCompletedCalls] ?: 0L,
            geminiModel = p[Keys.geminiModel] ?: d.geminiModel,
            aiAutomaticModel = p[Keys.aiAutomaticModel] ?: d.aiAutomaticModel,
            aiPersonality = p[Keys.aiPersonality] ?: d.aiPersonality,
            aiResponseStyle = p[Keys.aiResponseStyle] ?: d.aiResponseStyle,
            aiResponseLength = p[Keys.aiResponseLength] ?: d.aiResponseLength,
            aiCustomInstructions = p[Keys.aiCustomInstructions] ?: d.aiCustomInstructions,
            aiMemoryEnabled = p[Keys.aiMemoryEnabled] ?: d.aiMemoryEnabled,
            aiContextTurns = p[Keys.aiContextTurns] ?: d.aiContextTurns,
            aiAutonomy = p[Keys.aiAutonomy] ?: d.aiAutonomy,
            aiConfirmActions = p[Keys.aiConfirmActions] ?: d.aiConfirmActions,
            aiDefaultTaskMinutes = p[Keys.aiDefaultTaskMinutes] ?: d.aiDefaultTaskMinutes,
            aiBreakMinutes = p[Keys.aiBreakMinutes] ?: d.aiBreakMinutes,
            aiAutoReplan = p[Keys.aiAutoReplan] ?: d.aiAutoReplan,
            aiProtectedStart = p[Keys.aiProtectedStart] ?: d.aiProtectedStart,
            aiProtectedEnd = p[Keys.aiProtectedEnd] ?: d.aiProtectedEnd,
            aiRequestLimit = p[Keys.aiRequestLimit] ?: d.aiRequestLimit,
            aiTokenLimit = p[Keys.aiTokenLimit] ?: d.aiTokenLimit,
            aiDisabledTools = p[Keys.aiDisabledTools] ?: d.aiDisabledTools,
            aiDisabledSkills = p[Keys.aiDisabledSkills] ?: d.aiDisabledSkills,
            aiSendMemory = p[Keys.aiSendMemory] ?: d.aiSendMemory,
            aiErrorLogging = p[Keys.aiErrorLogging] ?: d.aiErrorLogging,
            backupAutoFrequency = p[Keys.backupAutoFrequency]?.takeIf { it in setOf("OFF", "DAILY", "WEEKLY") } ?: d.backupAutoFrequency,
            backupRetention = (p[Keys.backupRetention] ?: d.backupRetention).coerceIn(1, 30),
            lastBackupAt = p[Keys.lastBackupAt] ?: 0L,
            lastBackupSize = p[Keys.lastBackupSize] ?: 0L,
            lastBackupReminderAt = p[Keys.lastBackupReminderAt] ?: 0L,
            privateMode = p[Keys.privateMode] ?: d.privateMode,
        )
    }.distinctUntilChanged()

    suspend fun current(): Settings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.themeMode] = mode.name }
    suspend fun setAmoledBlack(value: Boolean) = context.dataStore.edit { it[Keys.amoled] = value }
    suspend fun setDynamicColor(value: Boolean) = context.dataStore.edit { it[Keys.dynamic] = value }
    suspend fun setAnimationsEnabled(value: Boolean) = context.dataStore.edit { it[Keys.animations] = value }
    suspend fun setAccent(accent: Accent) = context.dataStore.edit { it[Keys.accent] = accent.name }
    suspend fun setCustomSeed(hue: Int, saturation: Int) = context.dataStore.edit {
        it[Keys.customHue] = hue.coerceIn(0, 360)
        it[Keys.customSaturation] = saturation.coerceIn(20, 100)
        it[Keys.accent] = Accent.CUSTOM.name
    }
    suspend fun setContrast(value: ContrastLevel) = context.dataStore.edit { it[Keys.contrast] = value.name }
    suspend fun setTextSize(value: TextSize) = context.dataStore.edit { it[Keys.textSize] = value.name }
    suspend fun setDensityMode(value: DensityMode) = context.dataStore.edit { it[Keys.densityMode] = value.name }
    suspend fun setFocusCharacter(value: FocusCharacter) = context.dataStore.edit { it[Keys.focusCharacter] = value.name }
    suspend fun setUserName(name: String) = context.dataStore.edit { it[Keys.userName] = name.trim().take(40) }
    suspend fun setDefaultReminderMinutes(minutes: Int) =
        context.dataStore.edit { it[Keys.defaultReminder] = minutes.coerceIn(0, 24 * 60 - 1) }
    suspend fun setAutoReminder(value: Boolean) = context.dataStore.edit { it[Keys.autoReminder] = value }
    suspend fun setDailyAgendaEnabled(value: Boolean) = context.dataStore.edit { it[Keys.agendaEnabled] = value }
    suspend fun setDailyAgendaMinutes(minutes: Int) =
        context.dataStore.edit { it[Keys.agendaMinutes] = minutes.coerceIn(0, 24 * 60 - 1) }
    suspend fun setNotificationSnoozeMinutes(minutes: Int) {
        val clean = com.horivya.app.domain.NotificationPolicy.cleanSnooze(minutes)
        context.dataStore.edit { it[Keys.notificationSnooze] = clean }
        com.horivya.app.reminders.NotificationPrefs.save(context, snooze = clean)
    }
    suspend fun setNotificationRepeatMinutes(minutes: Int) {
        val clean = com.horivya.app.domain.NotificationPolicy.cleanRepeat(minutes)
        context.dataStore.edit { it[Keys.notificationRepeat] = clean }
        com.horivya.app.reminders.NotificationPrefs.save(context, repeat = clean)
    }
    suspend fun setQuietHoursEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.quietEnabled] = value }
        com.horivya.app.reminders.NotificationPrefs.save(context, quietEnabled = value)
    }
    suspend fun setQuietStartMinutes(minutes: Int) {
        val clean = minutes.coerceIn(0, 1439)
        context.dataStore.edit { it[Keys.quietStart] = clean }
        com.horivya.app.reminders.NotificationPrefs.save(context, quietStart = clean)
    }
    suspend fun setQuietEndMinutes(minutes: Int) {
        val clean = minutes.coerceIn(0, 1439)
        context.dataStore.edit { it[Keys.quietEnd] = clean }
        com.horivya.app.reminders.NotificationPrefs.save(context, quietEnd = clean)
    }
    suspend fun setEveningSummaryEnabled(value: Boolean) =
        context.dataStore.edit { it[Keys.eveningEnabled] = value }
    suspend fun setEveningSummaryMinutes(minutes: Int) =
        context.dataStore.edit { it[Keys.eveningMinutes] = minutes.coerceIn(0, 1439) }
    suspend fun setWeekStartsMonday(value: Boolean) = context.dataStore.edit { it[Keys.weekStartsMonday] = value }
    suspend fun setShowCompletedToday(value: Boolean) = context.dataStore.edit { it[Keys.showCompletedToday] = value }
    suspend fun setTaskSort(sort: TaskSort) = context.dataStore.edit { it[Keys.taskSort] = sort.name }
    suspend fun setHideCheckedShopping(value: Boolean) = context.dataStore.edit { it[Keys.hideChecked] = value }
    suspend fun setShowShoppingPrices(value: Boolean) = context.dataStore.edit { it[Keys.showPrices] = value }
    suspend fun setCurrencySymbol(value: String) = context.dataStore.edit { it[Keys.currency] = value.trim().take(4) }
    suspend fun setFocusMinutes(value: Int) = context.dataStore.edit { it[Keys.focusMinutes] = value.coerceIn(1, 180) }
    suspend fun setTrashRetentionDays(value: Int) = context.dataStore.edit { it[Keys.trashDays] = value.coerceIn(1, 365) }
    suspend fun setOnboardingDone(value: Boolean) = context.dataStore.edit { it[Keys.onboarding] = value }
    suspend fun setTutorialDone(value: Boolean) = context.dataStore.edit { it[Keys.tutorialDone] = value }
    suspend fun setTutorialStep(value: Int) = context.dataStore.edit { it[Keys.tutorialStep] = value.coerceIn(0, 20) }
    suspend fun setTemplatesSeeded(value: Boolean) = context.dataStore.edit { it[Keys.templatesSeeded] = value }
    suspend fun setLastQuickAddListId(id: Long) = context.dataStore.edit { it[Keys.lastQuickAddList] = id }
    suspend fun setDayStartMinutes(minutes: Int) =
        context.dataStore.edit { it[Keys.dayStart] = minutes.coerceIn(0, com.horivya.app.domain.LogicalDay.MAX_START_MINUTES) }
    suspend fun setUpdateCheck(enabled: Boolean) = context.dataStore.edit { it[Keys.updateCheck] = enabled }
    suspend fun setLastUpdateCheckAt(millis: Long) = context.dataStore.edit { it[Keys.lastUpdateCheck] = millis }
    suspend fun setSkippedUpdateCode(code: Int) = context.dataStore.edit { it[Keys.skippedUpdate] = code }
    suspend fun setNotifiedUpdateCode(code: Int) = context.dataStore.edit { it[Keys.notifiedUpdate] = code }
    suspend fun setPreferredLanguage(value: String) = context.dataStore.edit { it[Keys.language] = value.takeIf { it == "es" || it == "en" }.orEmpty() }
    suspend fun setPersonalGoals(value: String) = context.dataStore.edit { it[Keys.goals] = value.take(500) }
    suspend fun setOnboardingStep(value: Int) = context.dataStore.edit { it[Keys.onboardingStep] = value.coerceIn(0, 7) }
    suspend fun setGeminiEnabled(value: Boolean) = context.dataStore.edit { it[Keys.geminiEnabled] = value }
    suspend fun setAiMode(mode: com.horivya.app.ai.AiMode) = context.dataStore.edit { it[Keys.aiMode] = mode.name }
    suspend fun setAiReadAloud(value: Boolean) = context.dataStore.edit { it[Keys.aiReadAloud] = value }
    suspend fun setAiAutoSendVoice(value: Boolean) = context.dataStore.edit { it[Keys.aiAutoSendVoice] = value }
    suspend fun setAiVoiceTimeoutSeconds(value: Int) = context.dataStore.edit { it[Keys.aiVoiceTimeoutSeconds] = value.coerceIn(15, 180) }
    suspend fun setAiVoiceOfflinePreferred(value: Boolean) = context.dataStore.edit { it[Keys.aiVoiceOfflinePreferred] = value }
    suspend fun setAiTtsRate(value: Float) = context.dataStore.edit { it[Keys.aiTtsRate] = value.coerceIn(0.5f, 2f) }
    suspend fun recordAiUsage(reportedTokens: Int?) = context.dataStore.edit {
        it[Keys.aiCompletedCalls] = (it[Keys.aiCompletedCalls] ?: 0L) + 1
        if (reportedTokens != null && reportedTokens >= 0) it[Keys.aiReportedTokens] = (it[Keys.aiReportedTokens] ?: 0L) + reportedTokens
    }
    suspend fun setGeminiModel(value: String) = context.dataStore.edit { it[Keys.geminiModel] = value.take(120) }
    suspend fun setAiAutomaticModel(value: Boolean) = context.dataStore.edit { it[Keys.aiAutomaticModel] = value }
    suspend fun setAiPersonality(value: String) = context.dataStore.edit { it[Keys.aiPersonality] = value.take(32) }
    suspend fun setAiResponseStyle(value: String) = context.dataStore.edit { it[Keys.aiResponseStyle] = value.take(32) }
    suspend fun setAiResponseLength(value: Int) = context.dataStore.edit { it[Keys.aiResponseLength] = value.coerceIn(1, 3) }
    suspend fun setAiCustomInstructions(value: String) = context.dataStore.edit { it[Keys.aiCustomInstructions] = value.trim().take(1000) }
    suspend fun setAiMemoryEnabled(value: Boolean) = context.dataStore.edit { it[Keys.aiMemoryEnabled] = value }
    suspend fun setAiContextTurns(value: Int) = context.dataStore.edit { it[Keys.aiContextTurns] = value.coerceIn(2, 20) }
    suspend fun setAiAutonomy(value: String) = context.dataStore.edit { it[Keys.aiAutonomy] = value.take(24) }
    suspend fun setAiConfirmActions(value: Boolean) = context.dataStore.edit { it[Keys.aiConfirmActions] = value }
    suspend fun setAiDefaultTaskMinutes(value: Int) = context.dataStore.edit { it[Keys.aiDefaultTaskMinutes] = value.coerceIn(5, 240) }
    suspend fun setAiBreakMinutes(value: Int) = context.dataStore.edit { it[Keys.aiBreakMinutes] = value.coerceIn(0, 60) }
    suspend fun setAiAutoReplan(value: Boolean) = context.dataStore.edit { it[Keys.aiAutoReplan] = value }
    suspend fun setAiProtectedStart(value: Int) = context.dataStore.edit { it[Keys.aiProtectedStart] = value.coerceIn(0, 1439) }
    suspend fun setAiProtectedEnd(value: Int) = context.dataStore.edit { it[Keys.aiProtectedEnd] = value.coerceIn(0, 1439) }
    suspend fun setAiRequestLimit(value: Int) = context.dataStore.edit { it[Keys.aiRequestLimit] = value.coerceIn(1, 200) }
    suspend fun setAiTokenLimit(value: Int) = context.dataStore.edit { it[Keys.aiTokenLimit] = value.coerceIn(1000, 1_000_000) }
    suspend fun setAiDisabledTools(value: Set<String>) = context.dataStore.edit { it[Keys.aiDisabledTools] = value.joinToString(",").take(2000) }
    suspend fun setAiDisabledSkills(value: String) = context.dataStore.edit { it[Keys.aiDisabledSkills] = value.take(500) }
    suspend fun setAiSendMemory(value: Boolean) = context.dataStore.edit { it[Keys.aiSendMemory] = value }
    suspend fun setAiErrorLogging(value: Boolean) = context.dataStore.edit { it[Keys.aiErrorLogging] = value }
    suspend fun setBackupAutoFrequency(value: String) =
        context.dataStore.edit { it[Keys.backupAutoFrequency] = value.takeIf { v -> v in setOf("OFF", "DAILY", "WEEKLY") } ?: "OFF" }
    suspend fun setBackupRetention(value: Int) = context.dataStore.edit { it[Keys.backupRetention] = value.coerceIn(1, 30) }
    suspend fun recordBackup(at: Long, size: Long) = context.dataStore.edit {
        it[Keys.lastBackupAt] = at; it[Keys.lastBackupSize] = size
    }
    suspend fun setLastBackupReminderAt(millis: Long) = context.dataStore.edit { it[Keys.lastBackupReminderAt] = millis }
    suspend fun setPrivateMode(value: Boolean) {
        context.dataStore.edit { it[Keys.privateMode] = value }
        // Synchronous mirror for receivers/widgets, which cannot wait for DataStore.
        com.horivya.app.reminders.NotificationPrefs.save(context, privateMode = value)
    }
    suspend fun resetAiUsage() = context.dataStore.edit { it[Keys.aiReportedTokens] = 0L; it[Keys.aiCompletedCalls] = 0L }
    suspend fun resetAiSettings() = context.dataStore.edit { preferences ->
        preferences.remove(Keys.aiMode)
        preferences.remove(Keys.aiAutomaticModel)
        preferences.remove(Keys.aiPersonality); preferences.remove(Keys.aiResponseStyle); preferences.remove(Keys.aiResponseLength); preferences.remove(Keys.aiCustomInstructions)
        preferences.remove(Keys.aiMemoryEnabled); preferences.remove(Keys.aiContextTurns); preferences.remove(Keys.aiAutonomy); preferences.remove(Keys.aiConfirmActions); preferences.remove(Keys.aiReadAloud); preferences.remove(Keys.aiAutoSendVoice); preferences.remove(Keys.aiVoiceTimeoutSeconds); preferences.remove(Keys.aiVoiceOfflinePreferred); preferences.remove(Keys.aiTtsRate)
        preferences.remove(Keys.aiDefaultTaskMinutes); preferences.remove(Keys.aiBreakMinutes); preferences.remove(Keys.aiAutoReplan); preferences.remove(Keys.aiProtectedStart)
        preferences.remove(Keys.aiProtectedEnd); preferences.remove(Keys.aiRequestLimit); preferences.remove(Keys.aiTokenLimit); preferences.remove(Keys.aiDisabledTools); preferences.remove(Keys.aiDisabledSkills)
        preferences.remove(Keys.aiSendMemory); preferences.remove(Keys.aiErrorLogging)
    }
}
