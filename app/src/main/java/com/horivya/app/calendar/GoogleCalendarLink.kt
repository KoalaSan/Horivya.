package com.horivya.app.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.ManualPlanBlock
import com.horivya.app.domain.PlannedBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** One Google calendar already synced to this device through Android's CalendarProvider. */
data class GoogleCalendarInfo(
    val id: Long,
    val name: String,
    val accountName: String,
    /** ARGB as reported by the provider, or null when it reports none. */
    val colorArgb: Int?,
    val isPrimary: Boolean,
    val visible: Boolean,
    /** True when Android syncs this calendar back to Google; false keeps published events on the phone only. */
    val syncsToGoogle: Boolean,
    /** Access level allows creating/editing events (contributor or above). */
    val writable: Boolean,
    val selectedForRead: Boolean,
    val isWriteTarget: Boolean,
)

/**
 * One day-slice of a Google Calendar event, ready to render next to tasks. Multi-day events produce one item per
 * local day they touch, with [startMinute]/[endMinute] clipped to that day (null when [allDay]).
 */
data class GoogleEventItem(
    val eventId: Long,
    val calendarId: Long,
    val calendarName: String,
    val title: String,
    val location: String?,
    val description: String?,
    val accountName: String,
    val recurring: Boolean,
    val multiDay: Boolean,
    val writable: Boolean,
    val beginMillis: Long,
    val endMillis: Long,
    val date: LocalDate,
    val allDay: Boolean,
    val startMinute: Int?,
    val endMinute: Int?,
    val colorArgb: Int?,
    /** Marked "free" in Google Calendar: shown, but never blocks planning. */
    val isFree: Boolean,
) {
    val key: String get() = "gcal-$eventId-$date"
}

/**
 * Google Calendar compatibility through the device CalendarProvider only: no OAuth, no Google account sign-in inside
 * Horivya, no server. Android already syncs the user's Google calendars; with the user's calendar permissions this
 * class reads their events (display + planning busy blocks) and publishes dated Horivya tasks into one chosen
 * writable Google calendar.
 *
 * Published events carry a `[Horivya task:<id>]` marker in the description. That marker is the identity used to
 * update/delete them idempotently (never duplicated, extras cleaned up) and to keep them out of [events] and
 * [busyBlocks], so a task and its own exported event never show or block twice.
 *
 * Every read is non-throwing: disconnected, permission revoked or no Google account simply yields empty results,
 * so planning and the UI keep working. Writes report a [CalendarSyncResult] error code instead of throwing.
 */
class GoogleCalendarLink(private val context: Context) {
    private val preferences = context.getSharedPreferences("calendar_link", Context.MODE_PRIVATE)
    private val syncMutex = Mutex()

    var enabled: Boolean
        get() = preferences.getBoolean("google_enabled", false)
        set(value) { preferences.edit().putBoolean("google_enabled", value).apply() }

    /** Publish task changes to Google Calendar as they happen (see AppContainer's task-change hook). */
    var autoSync: Boolean
        get() = preferences.getBoolean("google_auto_sync", true)
        set(value) { preferences.edit().putBoolean("google_auto_sync", value).apply() }

    /** Delete a task's event when the task is completed, archived or deleted; off keeps it as a record. */
    var removeWhenDone: Boolean
        get() = preferences.getBoolean("google_remove_when_done", true)
        set(value) { preferences.edit().putBoolean("google_remove_when_done", value).apply() }

    /** Epoch millis of the last sync that ran, 0 when never. */
    val lastSyncAt: Long get() = preferences.getLong("google_last_sync_at", 0L)
    val lastSyncExported: Int get() = preferences.getInt("google_last_exported", 0)
    val lastSyncRemoved: Int get() = preferences.getInt("google_last_removed", 0)
    val lastSyncSkipped: Int get() = preferences.getInt("google_last_skipped", 0)
    val lastSyncError: String? get() = preferences.getString("google_last_error", null)

    /** Task lists whose dated tasks are never published to Google Calendar. */
    fun excludedListIds(): Set<Long> =
        preferences.getStringSet("google_excluded_lists", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun setListExcluded(listId: Long, excluded: Boolean) {
        val current = excludedListIds().toMutableSet()
        if (excluded) current += listId else current -= listId
        preferences.edit().putStringSet("google_excluded_lists", current.map { it.toString() }.toSet()).apply()
    }

    private fun recordResult(result: CalendarSyncResult): CalendarSyncResult {
        preferences.edit()
            .putLong("google_last_sync_at", System.currentTimeMillis())
            .putInt("google_last_exported", result.exported)
            .putInt("google_last_removed", result.removed)
            .putInt("google_last_skipped", result.skipped)
            .putString("google_last_error", result.error)
            .apply()
        return result
    }

    /** Deletes one non-recurring Google event the user confirmed in the UI; recurring series are never touched. */
    suspend fun deleteGoogleEvent(eventId: Long): Boolean = withContext(Dispatchers.IO) {
        if (!enabled || !hasWritePermission()) return@withContext false
        runCatching { deleteEvent(eventId) }.getOrDefault(false)
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    // ---- Calendar discovery and selection ---------------------------------------------------------------

    private data class RawCalendar(
        val id: Long, val name: String, val accountName: String, val colorArgb: Int?,
        val isPrimary: Boolean, val visible: Boolean, val syncsToGoogle: Boolean, val writable: Boolean,
    )

    private fun rawGoogleCalendars(): List<RawCalendar> {
        if (!hasPermission()) return emptyList()
        val fields = arrayOf(
            Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.CALENDAR_COLOR,
            Calendars.IS_PRIMARY, Calendars.VISIBLE, Calendars.SYNC_EVENTS, Calendars.CALENDAR_ACCESS_LEVEL,
        )
        val cursor = context.contentResolver.query(
            Calendars.CONTENT_URI, fields, "${Calendars.ACCOUNT_TYPE} = ?", arrayOf(GOOGLE_ACCOUNT_TYPE),
            "${Calendars.IS_PRIMARY} DESC, ${Calendars.CALENDAR_DISPLAY_NAME}",
        ) ?: return emptyList()
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        RawCalendar(
                            id = it.getLong(0),
                            name = it.getString(1).orEmpty(),
                            accountName = it.getString(2).orEmpty(),
                            colorArgb = if (it.isNull(3)) null else it.getInt(3),
                            isPrimary = it.getInt(4) != 0,
                            visible = it.getInt(5) != 0,
                            syncsToGoogle = it.getInt(6) != 0,
                            writable = it.getInt(7) >= Calendars.CAL_ACCESS_CONTRIBUTOR,
                        ),
                    )
                }
            }
        }
    }

    /**
     * Calendars selected for reading. Until the user changes the selection this is every visible Google calendar
     * (the pre-1.0 behaviour); an explicit selection is stored as a set of ids so hidden calendars can be opted in.
     */
    private fun readSelection(all: List<RawCalendar>): Set<Long> {
        val stored = preferences.getStringSet("google_read_ids", null)
            ?: return all.filter { it.visible }.map { it.id }.toSet()
        val known = all.map { it.id }.toSet()
        return stored.mapNotNull { it.toLongOrNull() }.filter { it in known }.toSet()
    }

    suspend fun setReadSelected(calendarId: Long, selected: Boolean) = withContext(Dispatchers.IO) {
        val all = rawGoogleCalendars()
        val current = readSelection(all).toMutableSet()
        if (selected) current += calendarId else current -= calendarId
        preferences.edit().putStringSet("google_read_ids", current.map { it.toString() }.toSet()).apply()
    }

    /** The calendar tasks are published to: the user's choice when still writable, else primary/first writable. */
    private fun writeTarget(all: List<RawCalendar>): RawCalendar? {
        val writable = all.filter { it.writable }
        val chosenId = preferences.getLong("google_write_id", -1L)
        return writable.firstOrNull { it.id == chosenId }
            ?: writable.firstOrNull { it.isPrimary && it.syncsToGoogle }
            ?: writable.firstOrNull { it.syncsToGoogle }
            ?: writable.firstOrNull()
    }

    fun setWriteTarget(calendarId: Long) {
        preferences.edit().putLong("google_write_id", calendarId).apply()
    }

    /** All Google calendars on the device with the current selection applied; empty without read permission. */
    suspend fun calendars(): List<GoogleCalendarInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val all = rawGoogleCalendars()
            val read = readSelection(all)
            val targetId = writeTarget(all)?.id
            all.map {
                GoogleCalendarInfo(
                    id = it.id, name = it.name, accountName = it.accountName, colorArgb = it.colorArgb,
                    isPrimary = it.isPrimary, visible = it.visible, syncsToGoogle = it.syncsToGoogle,
                    writable = it.writable, selectedForRead = it.id in read, isWriteTarget = it.id == targetId,
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        runCatching { hasPermission() && rawGoogleCalendars().isNotEmpty() }.getOrDefault(false)
    }

    // ---- Reading events ---------------------------------------------------------------------------------

    private data class DaySlice(
        val eventId: Long, val calendarId: Long, val title: String, val location: String?,
        val description: String?, val recurring: Boolean, val multiDay: Boolean,
        val beginMillis: Long, val endMillis: Long,
        val date: LocalDate, val allDay: Boolean, val fromMinute: Int, val toMinute: Int, val isFree: Boolean,
    )

    /** Event ids Horivya itself published (marker in the description); excluded from reads to avoid duplicates. */
    private fun horivyaEventIds(): Set<Long> {
        val cursor = context.contentResolver.query(
            Events.CONTENT_URI, arrayOf(Events._ID),
            "${Events.DESCRIPTION} LIKE ?", arrayOf("%$MARKER_PREFIX%"), null,
        ) ?: return emptySet()
        return cursor.use { buildSet { while (it.moveToNext()) add(it.getLong(0)) } }
    }

    /**
     * Instances of the read-selected Google calendars between [start] and [endExclusive], sliced per local day.
     * Cancelled events and invitations the user declined are dropped; Horivya's own published events are dropped.
     * All-day instances are encoded at UTC midnight, so the query window is padded a day on both sides and each
     * instance is clipped in its own zone (UTC for all-day, device zone otherwise).
     */
    private fun daySlices(start: LocalDate, endExclusive: LocalDate): List<DaySlice> {
        if (!enabled || !hasPermission() || !endExclusive.isAfter(start)) return emptyList()
        val selected = readSelection(rawGoogleCalendars())
        if (selected.isEmpty()) return emptyList()
        val own = horivyaEventIds()
        val zone = ZoneId.systemDefault()
        val uri = Instances.CONTENT_URI.buildUpon().apply {
            ContentUris.appendId(this, start.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            ContentUris.appendId(this, endExclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
        }.build()
        val fields = arrayOf(
            Instances.EVENT_ID, Instances.CALENDAR_ID, Instances.BEGIN, Instances.END, Instances.ALL_DAY,
            Instances.AVAILABILITY, Instances.STATUS, Instances.SELF_ATTENDEE_STATUS,
            Instances.TITLE, Instances.EVENT_LOCATION, Instances.DESCRIPTION, Instances.RRULE,
        )
        val cursor = context.contentResolver.query(uri, fields, null, null, null) ?: return emptyList()
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val eventId = it.getLong(0)
                    if (it.getLong(1) !in selected || eventId in own ||
                        it.getInt(6) == Instances.STATUS_CANCELED ||
                        it.getInt(7) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED
                    ) continue
                    val begin = Instant.ofEpochMilli(it.getLong(2))
                    val end = Instant.ofEpochMilli(it.getLong(3))
                    val allDay = it.getInt(4) != 0
                    if (!end.isAfter(begin)) continue
                    val eventZone = if (allDay) ZoneOffset.UTC else zone
                    var date = maxOf(start, begin.atZone(eventZone).toLocalDate())
                    val last = minOf(endExclusive.minusDays(1), end.minusMillis(1).atZone(eventZone).toLocalDate())
                    while (!date.isAfter(last)) {
                        val localStart = date.atStartOfDay(eventZone).toInstant()
                        val localEnd = date.plusDays(1).atStartOfDay(eventZone).toInstant()
                        val from = if (begin <= localStart || allDay) 0 else begin.atZone(zone).toLocalTime().toSecondOfDay() / 60
                        val to = if (end >= localEnd || allDay) 1440 else
                            (end.atZone(zone).toLocalTime().toNanoOfDay() + 59_999_999_999L).div(60_000_000_000L).toInt()
                        // A repeated clock hour on the DST transition can end before it starts in wall-clock time.
                        // Reserve the entire day if the model cannot safely represent that interval.
                        add(
                            DaySlice(
                                eventId, it.getLong(1), it.getString(8).orEmpty(), it.getString(9)?.ifBlank { null },
                                it.getString(10)?.trim()?.ifBlank { null }, !it.getString(11).isNullOrBlank(),
                                begin.atZone(eventZone).toLocalDate() != end.minusMillis(1).atZone(eventZone).toLocalDate(),
                                it.getLong(2), it.getLong(3),
                                date, allDay, if (to > from) from else 0, if (to > from) to else 1440,
                                it.getInt(5) == Instances.AVAILABILITY_FREE,
                            ),
                        )
                        date = date.plusDays(1)
                    }
                }
            }
        }
    }

    /** Google events to display for [start] until [endExclusive], all-day first, then by start time. */
    suspend fun events(start: LocalDate, endExclusive: LocalDate): List<GoogleEventItem> = withContext(Dispatchers.IO) {
        runCatching {
            val byId = rawGoogleCalendars().associateBy { it.id }
            daySlices(start, endExclusive).map { slice ->
                val calendar = byId[slice.calendarId]
                GoogleEventItem(
                    eventId = slice.eventId, calendarId = slice.calendarId,
                    calendarName = calendar?.name.orEmpty(), title = slice.title, location = slice.location,
                    description = slice.description, accountName = calendar?.accountName.orEmpty(),
                    recurring = slice.recurring, multiDay = slice.multiDay, writable = calendar?.writable == true,
                    beginMillis = slice.beginMillis, endMillis = slice.endMillis,
                    date = slice.date, allDay = slice.allDay,
                    startMinute = if (slice.allDay) null else slice.fromMinute,
                    endMinute = if (slice.allDay) null else slice.toMinute,
                    colorArgb = calendar?.colorArgb, isFree = slice.isFree,
                )
            }.sortedWith(compareBy({ it.date }, { !it.allDay }, { it.startMinute ?: 0 }, { it.title.lowercase() }))
        }.getOrDefault(emptyList())
    }

    /**
     * Busy intervals for the planner/AI. Titles deliberately stay generic ("Google Calendar"): event titles are
     * shown in the UI but never sent to the planning model or the AI. Free events do not block.
     */
    suspend fun busyBlocks(start: LocalDate, endExclusive: LocalDate): List<ManualPlanBlock> = withContext(Dispatchers.IO) {
        runCatching {
            daySlices(start, endExclusive).filter { !it.isFree }.map {
                ManualPlanBlock("google:${it.eventId}:${it.date}", it.date, it.fromMinute, it.toMinute, "Google Calendar")
            }
        }.getOrDefault(emptyList())
    }

    // ---- Publishing tasks -------------------------------------------------------------------------------

    private fun marker(taskId: Long) = "$MARKER_PREFIX$taskId]"

    /** Every event Horivya published for [taskId], in any Google calendar: (eventId, calendarId). */
    private fun markerEvents(taskId: Long): List<Pair<Long, Long>> {
        val cursor = context.contentResolver.query(
            Events.CONTENT_URI, arrayOf(Events._ID, Events.CALENDAR_ID),
            "${Events.DESCRIPTION} LIKE ?", arrayOf("%${marker(taskId)}%"), null,
        ) ?: return emptyList()
        return cursor.use { buildList { while (it.moveToNext()) add(it.getLong(0) to it.getLong(1)) } }
    }

    private fun deleteEvent(eventId: Long): Boolean =
        context.contentResolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, eventId), null, null) > 0

    private fun shouldPublish(task: TaskEntity): Boolean =
        !task.isCompleted && !task.archived && task.deletedAt == null && task.dueDate != null && !task.isPlan &&
            (task.listId == null || task.listId !in excludedListIds())

    private fun eventValues(task: TaskEntity, calendarId: Long): ContentValues {
        val date = checkNotNull(task.dueDate)
        return ContentValues().apply {
            put(Events.CALENDAR_ID, calendarId)
            put(Events.TITLE, task.title)
            put(Events.DESCRIPTION, listOf(task.notes.trim(), marker(task.id)).filter { it.isNotEmpty() }.joinToString("\n\n"))
            put(Events.AVAILABILITY, Events.AVAILABILITY_BUSY)
            put(Events.STATUS, Events.STATUS_CONFIRMED)
            val start = task.dueTime?.let { date.atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            if (start == null) {
                // All-day events must be encoded at UTC midnight with a UTC timezone, whatever the device zone is.
                put(Events.ALL_DAY, 1)
                put(Events.EVENT_TIMEZONE, "UTC")
                put(Events.DTSTART, date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                put(Events.DTEND, date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            } else {
                put(Events.ALL_DAY, 0)
                put(Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
                put(Events.DTSTART, start)
                put(Events.DTEND, start + (task.estimatedMinutes ?: 60).coerceIn(1, 1440) * 60_000L)
            }
        }
    }

    /**
     * Reconciles the given tasks with Google Calendar, idempotently:
     * dated open tasks are created/updated in the write-target calendar (duplicates and copies left in a previous
     * target calendar are deleted); tasks that lost their date or were deleted lose their event; completed/archived
     * tasks lose theirs too unless [removeWhenDone] is off. With [pruneOrphans], marker events whose task no
     * longer exists at all (hard-deleted) are removed as well — pass the full task list in that case.
     */
    suspend fun syncTasks(tasks: List<TaskEntity>, pruneOrphans: Boolean = false): CalendarSyncResult =
        syncMutex.withLock { withContext(Dispatchers.IO) { reconcile(tasks, pruneOrphans) } }

    /** Like [syncTasks] for a change set: ids missing from [current] were hard-deleted, so their events go too. */
    suspend fun syncChangedTasks(changedIds: Collection<Long>, current: List<TaskEntity>): CalendarSyncResult =
        syncMutex.withLock {
            withContext(Dispatchers.IO) {
                val result = reconcile(current, pruneOrphans = false)
                if (result.error != null) return@withContext result
                val present = current.map { it.id }.toSet()
                var removed = result.removed
                changedIds.filter { it !in present }.forEach { id ->
                    markerEvents(id).forEach { (eventId, _) -> if (deleteEvent(eventId)) removed++ }
                }
                result.copy(removed = removed)
            }
        }

    private fun reconcile(tasks: List<TaskEntity>, pruneOrphans: Boolean): CalendarSyncResult {
        if (!enabled) return recordResult(CalendarSyncResult(0, 0, 0, "DISABLED"))
        if (!hasPermission() || !hasWritePermission()) return recordResult(CalendarSyncResult(0, 0, 0, "PERMISSION"))
        val target = writeTarget(rawGoogleCalendars())
        var exported = 0
        var removed = 0
        var skipped = 0
        var needsTarget = false
        tasks.forEach { task ->
            val existing = markerEvents(task.id)
            when {
                shouldPublish(task) -> {
                    if (target == null) {
                        needsTarget = true
                        skipped++
                    } else {
                        // Keep at most one copy, in the target calendar; delete duplicates/previous-target copies.
                        val keep = existing.firstOrNull { it.second == target.id }
                        existing.filter { it != keep }.forEach { if (deleteEvent(it.first)) removed++ }
                        val values = eventValues(task, target.id)
                        val changed = if (keep == null) {
                            context.contentResolver.insert(Events.CONTENT_URI, values) != null
                        } else {
                            context.contentResolver.update(
                                ContentUris.withAppendedId(Events.CONTENT_URI, keep.first), values, null, null,
                            ) > 0
                        }
                        if (changed) exported++ else skipped++
                    }
                }
                task.deletedAt != null || task.dueDate == null || task.isPlan || (task.listId != null && task.listId in excludedListIds()) || removeWhenDone ->
                    existing.forEach { if (deleteEvent(it.first)) removed++ }
                // Completed/archived with removeWhenDone off: keep the event as a record, untouched.
                else -> Unit
            }
        }
        if (pruneOrphans) {
            val known = tasks.map { it.id }.toSet()
            val cursor = context.contentResolver.query(
                Events.CONTENT_URI, arrayOf(Events._ID, Events.DESCRIPTION),
                "${Events.DESCRIPTION} LIKE ?", arrayOf("%$MARKER_PREFIX%"), null,
            )
            cursor?.use {
                val pattern = Regex(Regex.escape(MARKER_PREFIX) + "(\\d+)]")
                while (it.moveToNext()) {
                    val taskId = it.getString(1)?.let { text -> pattern.find(text)?.groupValues?.get(1)?.toLongOrNull() }
                    if (taskId != null && taskId !in known && deleteEvent(it.getLong(0))) removed++
                }
            }
        }
        return recordResult(CalendarSyncResult(exported, removed, skipped, if (needsTarget) "NO_WRITABLE_CALENDAR" else null))
    }

    private companion object {
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
        const val MARKER_PREFIX = "[Horivya task:"
    }
}

data class CalendarSyncResult(val exported: Int, val removed: Int = 0, val skipped: Int, val error: String?)

fun openCalendarDraft(context: Context, block: PlannedBlock): Boolean {
    val day = block.date.atStartOfDay()
    val zone = ZoneId.systemDefault()
    val start = day.plusMinutes(block.startMinute.toLong()).atZone(zone).toInstant()
    val end = day.plusMinutes(block.endMinute.toLong()).atZone(zone).toInstant()
    if (!end.isAfter(start)) return false
    val draft = Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
        .putExtra(Events.TITLE, block.title)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.toEpochMilli())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.toEpochMilli())
    return runCatching { context.startActivity(Intent(draft).setPackage("com.google.android.calendar")) }
        .recoverCatching { context.startActivity(draft) }.isSuccess
}

/** Opens one Google event in Google Calendar (or any calendar app), at its real instance time. */
fun openGoogleEvent(context: Context, event: GoogleEventItem, edit: Boolean = false): Boolean {
    val uri = ContentUris.withAppendedId(Events.CONTENT_URI, event.eventId)
    val intent = Intent(if (edit) Intent.ACTION_EDIT else Intent.ACTION_VIEW, uri)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.beginMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
    return runCatching { context.startActivity(Intent(intent).setPackage("com.google.android.calendar")) }
        .recoverCatching { context.startActivity(intent) }.isSuccess
}

/** Opens Google Calendar itself (month view), falling back to any calendar app. */
fun openGoogleCalendarApp(context: Context): Boolean {
    val now = System.currentTimeMillis()
    val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(now.toString()).build()
    val intent = Intent(Intent.ACTION_VIEW, uri)
    return runCatching { context.startActivity(Intent(intent).setPackage("com.google.android.calendar")) }
        .recoverCatching { context.startActivity(intent) }.isSuccess
}

/** New-event draft in Google Calendar; nothing is saved until the user confirms there. */
fun openNewGoogleEvent(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
    return runCatching { context.startActivity(Intent(intent).setPackage("com.google.android.calendar")) }
        .recoverCatching { context.startActivity(intent) }.isSuccess
}
