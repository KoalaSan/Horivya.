package com.horivya.app.ui.availability

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.horivya.app.R
import com.horivya.app.calendar.GoogleCalendarLink
import com.horivya.app.calendar.GoogleEventItem
import com.horivya.app.ui.common.Formatters
import java.time.LocalDate

/**
 * Google Calendar events for a date range, refreshed whenever the screen resumes (the user may have edited events
 * in Google Calendar meanwhile). Empty when disconnected, without permission or with no Google account: callers
 * simply render nothing extra. Horivya's own published task events are already excluded by the data layer.
 */
@Composable
fun rememberGoogleEvents(
    calendar: GoogleCalendarLink,
    start: LocalDate,
    endExclusive: LocalDate,
): State<List<GoogleEventItem>> {
    val events = remember(calendar, start, endExclusive) { mutableStateOf<List<GoogleEventItem>>(emptyList()) }
    var revision by remember(calendar) { mutableIntStateOf(0) }
    LifecycleResumeEffect(calendar) { revision++; onPauseOrDispose {} }
    LaunchedEffect(calendar, start, endExclusive, revision) {
        events.value = calendar.events(start, endExclusive)
    }
    return events
}

/** Events grouped by day, for month/week grids that only need presence or a dot per date. */
fun List<GoogleEventItem>.byDate(): Map<LocalDate, List<GoogleEventItem>> = groupBy { it.date }

/**
 * One Google event, visually distinct from a task: calendar colour bar, event iconography in the section header,
 * no checkbox. Shows time range or "all day", the calendar name and a "free" marker when applicable.
 */
@Composable
fun GoogleEventRow(event: GoogleEventItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val color = event.colorArgb?.let { Color(it or 0xFF000000.toInt()) } ?: MaterialTheme.colorScheme.tertiary
    val time = when {
        event.allDay -> stringResource(R.string.gcal_event_all_day)
        event.endMinute == null || event.endMinute >= 1440 ->
            Formatters.minutesOfDay(context, event.startMinute ?: 0)
        else -> "${Formatters.minutesOfDay(context, event.startMinute ?: 0)}–${Formatters.minutesOfDay(context, event.endMinute)}"
    }
    val subtitle = listOfNotNull(
        time,
        event.calendarName.ifBlank { null },
        event.location,
        if (event.isFree) stringResource(R.string.gcal_event_free) else null,
    ).joinToString(" · ")
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(color),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                event.title.ifBlank { stringResource(R.string.gcal_event_no_title) },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (event.isFree) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "Google Calendar" section with the events of one [date]. Renders nothing at all when there are no events
 * (disconnected, no permission, no Google account, or simply a clear day), so Today/Calendar stay clean.
 */
@Composable
fun GoogleEventsSection(calendar: GoogleCalendarLink, date: LocalDate, modifier: Modifier = Modifier) {
    val events by rememberGoogleEvents(calendar, date, date.plusDays(1))
    if (events.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Event, contentDescription = null,
                modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.gcal_events_title), style = MaterialTheme.typography.titleSmall)
        }
        events.forEach { event -> GoogleEventRow(event, Modifier.padding(start = 4.dp)) }
    }
}
