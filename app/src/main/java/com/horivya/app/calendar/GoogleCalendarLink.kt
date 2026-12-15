package com.horivya.app.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import com.horivya.app.domain.ManualPlanBlock
import com.horivya.app.domain.PlannedBlock
import com.horivya.app.data.db.TaskEntity
import android.content.ContentValues
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Reads only intervals from calendars already synced through Android. */
class GoogleCalendarLink(private val context: Context) {
    private val preferences = context.getSharedPreferences("calendar_link", Context.MODE_PRIVATE)
    var enabled: Boolean
        get() = preferences.getBoolean("google_enabled", false)
        set(value) { preferences.edit().putBoolean("google_enabled", value).apply() }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    private fun googleCalendarIds(): Set<Long> {
        check(hasPermission())
        val cursor = checkNotNull(context.contentResolver.query(
            Calendars.CONTENT_URI, arrayOf(Calendars._ID),
            "${Calendars.ACCOUNT_TYPE} = ? AND ${Calendars.VISIBLE} = 1", arrayOf("com.google"), null,
        ))
        return cursor.use { buildSet { while (it.moveToNext()) add(it.getLong(0)) } }
    }

    private fun writableGoogleCalendarId(): Long? {
        if (!hasPermission() || !hasWritePermission()) return null
        val cursor = context.contentResolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID),
            "${Calendars.ACCOUNT_TYPE} = ? AND ${Calendars.VISIBLE} = 1 AND ${Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
            arrayOf("com.google", Calendars.CAL_ACCESS_EDITOR.toString()),
            "${Calendars.IS_PRIMARY} DESC, ${Calendars._ID}",
        ) ?: return null
        return cursor.use { if (it.moveToFirst()) it.getLong(0) else null }
    }

    suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        runCatching { googleCalendarIds().isNotEmpty() }.getOrDefault(false)
    }

    suspend fun busyBlocks(start: LocalDate, endExclusive: LocalDate): List<ManualPlanBlock> = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext emptyList()
        val ids = googleCalendarIds()
        check(ids.isNotEmpty())
        val zone = ZoneId.systemDefault()
        // All-day dates are encoded at UTC midnight. Query one extra day on either side before local clipping.
        val uri = Instances.CONTENT_URI.buildUpon().apply {
            ContentUris.appendId(this, start.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            ContentUris.appendId(this, endExclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
        }.build()
        val fields = arrayOf(Instances.EVENT_ID, Instances.CALENDAR_ID, Instances.BEGIN, Instances.END, Instances.ALL_DAY,
            Instances.AVAILABILITY, Instances.STATUS, Instances.SELF_ATTENDEE_STATUS)
        val cursor = checkNotNull(context.contentResolver.query(uri, fields, null, null, null))
        cursor.use {
            buildList {
                while (it.moveToNext()) {
                    if (it.getLong(1) !in ids || it.getInt(5) == Instances.AVAILABILITY_FREE ||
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
                        add(ManualPlanBlock("google:${it.getLong(0)}:$begin:$date", date,
                            if (to > from) from else 0, if (to > from) to else 1440, "Google Calendar"))
                        date = date.plusDays(1)
                    }
                }
            }
        }
    }

    /** Publishes dated Horivya tasks to a writable Google calendar and updates existing Horivya events. */
    suspend fun syncTasks(tasks: List<TaskEntity>): CalendarSyncResult = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext CalendarSyncResult(0, 0, "DISABLED")
        if (!hasPermission() || !hasWritePermission()) return@withContext CalendarSyncResult(0, 0, "PERMISSION")
        val calendarId = writableGoogleCalendarId() ?: return@withContext CalendarSyncResult(0, 0, "NO_WRITABLE_CALENDAR")
        var exported = 0
        var skipped = 0
        tasks.filter { !it.isCompleted && it.deletedAt == null && it.dueDate != null }.forEach { task ->
            val date = task.dueDate ?: return@forEach
            val marker = "[Horivya task:${task.id}]"
            val existing = context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events._ID),
                "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DESCRIPTION} LIKE ?",
                arrayOf(calendarId.toString(), "%$marker%"),
                null,
            )?.use { if (it.moveToFirst()) it.getLong(0) else null }
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, task.title)
                put(CalendarContract.Events.DESCRIPTION, "$marker\nHorivya")
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
                put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
                put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
                val start = task.dueTime?.let { date.atTime(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
                if (start == null) {
                    put(CalendarContract.Events.ALL_DAY, 1)
                    put(CalendarContract.Events.DTSTART, date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                    put(CalendarContract.Events.DTEND, date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                } else {
                    val end = start + (task.estimatedMinutes ?: 60).coerceIn(1, 1440) * 60_000L
                    put(CalendarContract.Events.ALL_DAY, 0)
                    put(CalendarContract.Events.DTSTART, start)
                    put(CalendarContract.Events.DTEND, end)
                }
            }
            val uri = existing?.let { ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, it) }
            val changed = if (uri == null) context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null
            else context.contentResolver.update(uri, values, null, null) > 0
            if (changed) exported++ else skipped++
        }
        CalendarSyncResult(exported, skipped, null)
    }
}

data class CalendarSyncResult(val exported: Int, val skipped: Int, val error: String?)

fun openCalendarDraft(context: Context, block: PlannedBlock): Boolean {
    val day = block.date.atStartOfDay()
    val zone = ZoneId.systemDefault()
    val start = day.plusMinutes(block.startMinute.toLong()).atZone(zone).toInstant()
    val end = day.plusMinutes(block.endMinute.toLong()).atZone(zone).toInstant()
    if (!end.isAfter(start)) return false
    val draft = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, block.title)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.toEpochMilli())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.toEpochMilli())
    return runCatching { context.startActivity(Intent(draft).setPackage("com.google.android.calendar")) }
        .recoverCatching { context.startActivity(draft) }.isSuccess
}
