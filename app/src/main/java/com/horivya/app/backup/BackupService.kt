package com.horivya.app.backup

import android.content.Context
import android.net.Uri
import com.horivya.app.AppContainer
import com.horivya.app.BuildConfig
import com.horivya.app.data.prefs.Settings
import com.horivya.app.data.prefs.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.File
import java.io.OutputStream
import java.time.Instant

/** Thrown when the chosen file cannot be opened or written. */
class BackupIoException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Export and import through the Storage Access Framework (the user picks the file; no storage permission needed),
 * plus the follow-up work after an import: settings, alarms, widgets and daily jobs.
 */
class BackupService(private val context: Context, private val container: AppContainer) {
    private val store get() = BackupStore(container.database)

    /** One local backup file kept inside the app (automatic, manual or pre-import safety copy). */
    data class LocalBackup(val name: String, val createdAt: Long, val sizeBytes: Long, val kind: Kind) {
        enum class Kind { AUTO, MANUAL, PRE_IMPORT }
    }

    private val localDir: File get() = File(context.filesDir, "backups").apply { mkdirs() }

    /** Full current backup as bytes plus its counts; the single source for export, share and local copies. */
    suspend fun buildBackup(): Pair<ByteArray, BackupCounts> = withContext(Dispatchers.IO) {
        val snapshot = store.snapshot()
        val settings = BackupMapper.settingsToBackup(container.settings.current())
        val file = BackupMapper.toBackup(snapshot, settings, System.currentTimeMillis(), BuildConfig.VERSION_NAME)
        BackupCodec.encode(file).toByteArray(Charsets.UTF_8) to snapshot.counts
    }

    /**
     * Writes a local backup inside the app and prunes old ones of the same kind:
     * automatic/manual keep the newest [retention], pre-import safety copies keep the newest 3.
     */
    suspend fun createLocalBackup(kind: LocalBackup.Kind, retention: Int = 5): LocalBackup = withContext(Dispatchers.IO) {
        val (bytes, _) = buildBackup()
        val now = System.currentTimeMillis()
        val prefix = when (kind) {
            LocalBackup.Kind.AUTO -> "auto"
            LocalBackup.Kind.MANUAL -> "manual"
            LocalBackup.Kind.PRE_IMPORT -> "pre-import"
        }
        val file = File(localDir, "horivya-$prefix-$now.json")
        file.writeBytes(bytes)
        val keep = if (kind == LocalBackup.Kind.PRE_IMPORT) 3 else retention.coerceIn(1, 30)
        localBackups().filter { it.kind == kind }.drop(keep).forEach { File(localDir, it.name).delete() }
        container.settings.recordBackup(now, bytes.size.toLong())
        LocalBackup(file.name, now, bytes.size.toLong(), kind)
    }

    /** Local backups, newest first. */
    fun localBackups(): List<LocalBackup> = localDir.listFiles { f -> f.name.endsWith(".json") }
        .orEmpty()
        .mapNotNull { f ->
            val kind = when {
                f.name.startsWith("horivya-auto-") -> LocalBackup.Kind.AUTO
                f.name.startsWith("horivya-manual-") -> LocalBackup.Kind.MANUAL
                f.name.startsWith("horivya-pre-import-") -> LocalBackup.Kind.PRE_IMPORT
                else -> return@mapNotNull null
            }
            val at = f.name.removePrefix("horivya-").substringAfter('-').substringBefore('.').toLongOrNull()
                ?: f.lastModified()
            LocalBackup(f.name, at, f.length(), kind)
        }
        .sortedByDescending { it.createdAt }

    fun localFile(name: String): File = File(localDir, File(name).name)

    suspend fun deleteLocalBackup(name: String): Boolean = withContext(Dispatchers.IO) { localFile(name).delete() }

    /** Reads a local backup through the same validation as an imported file. */
    suspend fun readLocal(name: String): BackupReadResult = withContext(Dispatchers.IO) {
        val file = localFile(name)
        if (!file.isFile) return@withContext BackupReadResult.Failure(BackupError.Unreadable("Local backup not found."))
        if (file.length() > MAX_BYTES) {
            return@withContext BackupReadResult.Failure(BackupError.Unreadable("The file is larger than ${MAX_BYTES / (1024 * 1024)} MB."))
        }
        BackupCodec.decode(file.readText(Charsets.UTF_8).removePrefix(BYTE_ORDER_MARK))
    }

    suspend fun currentCounts(): BackupCounts = store.snapshot().counts

    /** Writes a full backup to [uri] and returns what it contains. */
    suspend fun export(uri: Uri): BackupCounts = withContext(Dispatchers.IO) {
        val (bytes, counts) = buildBackup()
        openOutput(uri).use { it.write(bytes) }
        container.settings.recordBackup(System.currentTimeMillis(), bytes.size.toLong())
        counts
    }

    /** Writes open dated tasks to [uri] as an iCalendar file and returns how many events it has. */
    suspend fun exportCalendar(uri: Uri): Int = withContext(Dispatchers.IO) {
        val tasks = store.snapshot().tasks
        val text = IcsExporter.export(tasks, Instant.now(), BuildConfig.VERSION_NAME)
        openOutput(uri).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        IcsExporter.exportable(tasks).size
    }

    /** Reads and validates a backup. Never throws for bad content; the failure says what is wrong. */
    suspend fun read(uri: Uri): BackupReadResult = withContext(Dispatchers.IO) {
        val bytes = try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupReadResult.Failure(BackupError.Unreadable("The file could not be opened."))
            input.use { readLimited(it) }
        } catch (e: TooLargeException) {
            return@withContext BackupReadResult.Failure(BackupError.Unreadable(e.message.orEmpty()))
        } catch (e: IOException) {
            return@withContext BackupReadResult.Failure(BackupError.Unreadable(e.message ?: e.javaClass.simpleName))
        } catch (e: SecurityException) {
            return@withContext BackupReadResult.Failure(BackupError.Unreadable(e.message ?: e.javaClass.simpleName))
        }
        BackupCodec.decode(bytes.toString(Charsets.UTF_8).removePrefix(BYTE_ORDER_MARK))
    }

    /**
     * Adds the backup to the existing data. See [MergePlanner] for how duplicates are recognised.
     * A pre-import safety copy of the current data is written first; its name is returned for undo.
     */
    suspend fun merge(file: BackupFile, restoreSettings: Boolean): Pair<MergePlan, String> {
        val safety = createLocalBackup(LocalBackup.Kind.PRE_IMPORT)
        val plan = withContext(Dispatchers.IO) { store.merge(BackupMapper.fromBackup(file)) }
        afterImport(file.settings.takeIf { restoreSettings })
        return plan to safety.name
    }

    /**
     * Deletes all current data and restores the backup exactly, with its original ids.
     * A pre-import safety copy of the current data is written first; its name is returned for undo.
     */
    suspend fun replace(file: BackupFile, restoreSettings: Boolean): Pair<BackupCounts, String> {
        val safety = createLocalBackup(LocalBackup.Kind.PRE_IMPORT)
        val snapshot = BackupMapper.fromBackup(file)
        withContext(Dispatchers.IO) { store.replace(snapshot) }
        afterImport(file.settings.takeIf { restoreSettings })
        return snapshot.counts to safety.name
    }

    /** Undoes the last import by restoring its pre-import safety copy (data and settings). */
    suspend fun undoImport(safetyName: String): BackupCounts {
        val file = when (val result = readLocal(safetyName)) {
            is BackupReadResult.Success -> result.file
            is BackupReadResult.Failure -> throw BackupIoException("The safety copy could not be read.")
        }
        val snapshot = BackupMapper.fromBackup(file)
        withContext(Dispatchers.IO) { store.replace(snapshot) }
        afterImport(file.settings)
        return snapshot.counts
    }

    private suspend fun afterImport(settings: BackupSettings?) {
        if (settings != null) restoreSettings(container.settings, settings)
        container.reminders.rescheduleAll(catchUp = false)
        container.widgets.refreshAll()
        container.scheduleDailyWork()
    }

    private fun openOutput(uri: Uri): OutputStream {
        val resolver = context.contentResolver
        // "wt" truncates an existing file; a few providers only know "w".
        val stream = try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: IllegalArgumentException) {
            resolver.openOutputStream(uri, "w")
        } catch (_: java.io.FileNotFoundException) {
            resolver.openOutputStream(uri, "w")
        }
        return stream ?: throw BackupIoException("The file could not be opened for writing.")
    }

    private class TooLargeException(message: String) : IOException(message)

    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > MAX_BYTES) throw TooLargeException("The file is larger than ${MAX_BYTES / (1024 * 1024)} MB.")
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    companion object {
        /** Far above any real backup; protects against picking a video by mistake. */
        const val MAX_BYTES = 64L * 1024 * 1024

        /** Some editors start UTF-8 files with U+FEFF; JSON parsers reject it. */
        private val BYTE_ORDER_MARK = Char(0xFEFF).toString()

        fun fileName(date: java.time.LocalDate): String = "horivya-backup-$date.json"

        /** Applies every setting present in the backup through the regular setters (which also clamp values). */
        suspend fun restoreSettings(repo: SettingsRepository, backup: BackupSettings) {
            val current: Settings = repo.current()
            val s = BackupMapper.applySettings(current, backup)
            if (s.themeMode != current.themeMode) repo.setThemeMode(s.themeMode)
            if (s.amoledBlack != current.amoledBlack) repo.setAmoledBlack(s.amoledBlack)
            if (s.dynamicColor != current.dynamicColor) repo.setDynamicColor(s.dynamicColor)
            if (s.accent != current.accent) repo.setAccent(s.accent)
            if (s.userName != current.userName) repo.setUserName(s.userName)
            if (s.defaultReminderMinutes != current.defaultReminderMinutes) repo.setDefaultReminderMinutes(s.defaultReminderMinutes)
            if (s.autoReminder != current.autoReminder) repo.setAutoReminder(s.autoReminder)
            if (s.dailyAgendaEnabled != current.dailyAgendaEnabled) repo.setDailyAgendaEnabled(s.dailyAgendaEnabled)
            if (s.dailyAgendaMinutes != current.dailyAgendaMinutes) repo.setDailyAgendaMinutes(s.dailyAgendaMinutes)
            if (s.weekStartsMonday != current.weekStartsMonday) repo.setWeekStartsMonday(s.weekStartsMonday)
            if (s.showCompletedToday != current.showCompletedToday) repo.setShowCompletedToday(s.showCompletedToday)
            if (s.taskSort != current.taskSort) repo.setTaskSort(s.taskSort)
            if (s.hideCheckedShopping != current.hideCheckedShopping) repo.setHideCheckedShopping(s.hideCheckedShopping)
            if (s.showShoppingPrices != current.showShoppingPrices) repo.setShowShoppingPrices(s.showShoppingPrices)
            if (s.currencySymbol != current.currencySymbol) repo.setCurrencySymbol(s.currencySymbol)
            if (s.focusMinutes != current.focusMinutes) repo.setFocusMinutes(s.focusMinutes)
            if (s.trashRetentionDays != current.trashRetentionDays) repo.setTrashRetentionDays(s.trashRetentionDays)
            if (s.dayStartMinutes != current.dayStartMinutes) repo.setDayStartMinutes(s.dayStartMinutes)
            if (s.preferredLanguage != current.preferredLanguage) repo.setPreferredLanguage(s.preferredLanguage)
            if (s.personalGoals != current.personalGoals) repo.setPersonalGoals(s.personalGoals)
            s.updateCheck?.let { if (it != current.updateCheck) repo.setUpdateCheck(it) }
            if (s.geminiEnabled != current.geminiEnabled) repo.setGeminiEnabled(s.geminiEnabled)
            if (s.geminiModel != current.geminiModel) repo.setGeminiModel(s.geminiModel)
            if (s.aiAutomaticModel != current.aiAutomaticModel) repo.setAiAutomaticModel(s.aiAutomaticModel)
            if (s.aiMode != current.aiMode) {
                runCatching { com.horivya.app.ai.AiMode.valueOf(s.aiMode) }.getOrNull()?.let { repo.setAiMode(it) }
            }
            if (s.aiReadAloud != current.aiReadAloud) repo.setAiReadAloud(s.aiReadAloud)
            if (s.aiAutoSendVoice != current.aiAutoSendVoice) repo.setAiAutoSendVoice(s.aiAutoSendVoice)
            if (s.aiVoiceTimeoutSeconds != current.aiVoiceTimeoutSeconds) repo.setAiVoiceTimeoutSeconds(s.aiVoiceTimeoutSeconds)
            if (s.aiVoiceOfflinePreferred != current.aiVoiceOfflinePreferred) repo.setAiVoiceOfflinePreferred(s.aiVoiceOfflinePreferred)
            if (s.aiPersonality != current.aiPersonality) repo.setAiPersonality(s.aiPersonality)
            if (s.aiResponseStyle != current.aiResponseStyle) repo.setAiResponseStyle(s.aiResponseStyle)
            if (s.aiResponseLength != current.aiResponseLength) repo.setAiResponseLength(s.aiResponseLength)
            if (s.aiCustomInstructions != current.aiCustomInstructions) repo.setAiCustomInstructions(s.aiCustomInstructions)
            if (s.aiMemoryEnabled != current.aiMemoryEnabled) repo.setAiMemoryEnabled(s.aiMemoryEnabled)
            if (s.aiContextTurns != current.aiContextTurns) repo.setAiContextTurns(s.aiContextTurns)
            if (s.aiAutonomy != current.aiAutonomy) repo.setAiAutonomy(s.aiAutonomy)
            if (s.aiConfirmActions != current.aiConfirmActions) repo.setAiConfirmActions(s.aiConfirmActions)
            if (s.aiDefaultTaskMinutes != current.aiDefaultTaskMinutes) repo.setAiDefaultTaskMinutes(s.aiDefaultTaskMinutes)
            if (s.aiBreakMinutes != current.aiBreakMinutes) repo.setAiBreakMinutes(s.aiBreakMinutes)
            if (s.aiAutoReplan != current.aiAutoReplan) repo.setAiAutoReplan(s.aiAutoReplan)
            if (s.aiProtectedStart != current.aiProtectedStart) repo.setAiProtectedStart(s.aiProtectedStart)
            if (s.aiProtectedEnd != current.aiProtectedEnd) repo.setAiProtectedEnd(s.aiProtectedEnd)
            if (s.aiRequestLimit != current.aiRequestLimit) repo.setAiRequestLimit(s.aiRequestLimit)
            if (s.aiTokenLimit != current.aiTokenLimit) repo.setAiTokenLimit(s.aiTokenLimit)
            if (s.aiDisabledTools != current.aiDisabledTools) {
                repo.setAiDisabledTools(s.aiDisabledTools.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet())
            }
            if (s.aiSendMemory != current.aiSendMemory) repo.setAiSendMemory(s.aiSendMemory)
            if (s.aiErrorLogging != current.aiErrorLogging) repo.setAiErrorLogging(s.aiErrorLogging)
            if (s.backupAutoFrequency != current.backupAutoFrequency) repo.setBackupAutoFrequency(s.backupAutoFrequency)
            if (s.backupRetention != current.backupRetention) repo.setBackupRetention(s.backupRetention)
        }
    }
}
