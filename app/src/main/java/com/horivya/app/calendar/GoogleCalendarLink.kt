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

    private fun googleCalendarIds(): Set<Long> {
        check(hasPermission())
        val cursor = checkNotNull(context.contentResolver.query(
            Calendars.CONTENT_URI, arrayOf(Calendars._ID),
            "${Calendars.ACCOUNT_TYPE} = ? AND ${Calendars.VISIBLE} = 1", arrayOf("com.google"), null,
        ))
        return cursor.use { buildSet { while (it.moveToNext()) add(it.getLong(0)) } }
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
}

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
