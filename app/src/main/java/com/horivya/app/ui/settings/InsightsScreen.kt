package com.horivya.app.ui.settings

import com.horivya.app.domain.LogicalDay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.R
import com.horivya.app.data.db.GamificationEventEntity
import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.db.TaskRow
import com.horivya.app.focus.FocusHistoryEntry
import com.horivya.app.focus.FocusPeriodStats
import com.horivya.app.focus.FocusStats
import com.horivya.app.focus.FocusStatsMath
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.rememberAnimatedFraction
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class InsightsState(
    val today: LocalDate,
    val week: List<LocalDate>,
    val perDay: List<Int>,
    val completedToday: Int,
    val overdue: Int,
    val open: Int,
    val routines: RoutineWeek,
    val focusMinutes: Long,
    val recent: List<TaskRow>,
    val streaks: List<StreakEntry> = emptyList(),
)

/** One ledger entry for the "latest points" list; [name] is the task/routine it came from, when still known. */
data class RecentPoint(val event: GamificationEventEntity, val name: String?)

/** Recent ledger entries plus the current run of logical days that earned at least one point. */
data class ProgressLedger(val recent: List<RecentPoint> = emptyList(), val streakDays: Int = 0)

/** A routine or repeating task with its streak, for the Streaks list. */
data class StreakEntry(val id: Long, val isRoutine: Boolean, val name: String, val emoji: String, val current: Int, val best: Int)

/** Real focus totals and the latest sessions, from the stored focus history. */
data class FocusRecent(val session: FocusSessionEntity, val taskTitle: String?)
data class FocusProgress(val stats: FocusStats = FocusStats(), val recent: List<FocusRecent> = emptyList())

class InsightsViewModel(c: AppContainer) : ViewModel() {
    val focusProgress = combine(
        c.settings.settings.map { it.weekStartsMonday }.distinctUntilChanged(),
        c.focusRepository.observeAllSessions(),
    ) { monday, sessions -> monday to sessions }
        .map { (monday, sessions) ->
            val today = LogicalDay.today()
            val weekStart = InsightsMath.weekStart(today, monday)
            val stats = FocusStatsMath.compute(
                sessions.map { FocusHistoryEntry(it.startedAt, it.focusedSeconds, it.completed) },
                todayStartMs = LogicalDay.startMillis(today),
                weekStartMs = LogicalDay.startMillis(weekStart),
            )
            val recentSessions = sessions.filter { it.focusedSeconds > 0 || it.completed }.take(5)
            val titles = recentSessions.mapNotNull { it.taskId }.distinct().associateWith { c.tasks.get(it)?.title }
            FocusProgress(stats, recentSessions.map { FocusRecent(it, it.taskId?.let { id -> titles[id] }) })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusProgress())

    /**
     * The real points ledger, newest first (max 8), with names resolved from current routines and recently
     * completed tasks. Entries whose task/routine is gone keep their kind label; nothing is invented.
     */
    val ledger = combine(
        c.gamification.observeAll(),
        c.routines.observeRoutines(),
        c.tasks.observeCompleted(50),
    ) { events, routines, completed ->
        val routineNames = routines.associate { it.id to it.name }
        val taskNames = completed.associate { it.task.id to it.task.title }
        fun nameOf(event: GamificationEventEntity): String? {
            val parts = event.eventKey.split(':')
            return when (event.kind) {
                "routine" -> parts.getOrNull(1)?.toLongOrNull()?.let(routineNames::get)
                // "task:<id>[:<date>]" and "bonus:task:<id>[:<date>]"
                else -> parts.firstNotNullOfOrNull { it.toLongOrNull() }?.let(taskNames::get)
            }
        }
        val zone = ZoneId.systemDefault()
        val daysWithPoints = events.mapTo(mutableSetOf()) { event ->
            LogicalDay.dateAt(Instant.ofEpochMilli(event.occurredAt).atZone(zone).toLocalDateTime())
        }
        var cursor = LogicalDay.today()
        if (cursor !in daysWithPoints) cursor = cursor.minusDays(1)
        var streak = 0
        while (cursor in daysWithPoints) {
            streak++
            cursor = cursor.minusDays(1)
        }
        ProgressLedger(events.take(8).map { RecentPoint(it, nameOf(it)) }, streak)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressLedger())

    val state = c.settings.settings.map { it.weekStartsMonday }.distinctUntilChanged().flatMapLatest { monday ->
        val zone = ZoneId.systemDefault()
        val today = LogicalDay.today()
        val week = InsightsMath.weekDays(InsightsMath.weekStart(today, monday))
        val since = InsightsMath.startOfDayMillis(week.first(), zone)
        val routineWeek = combine(
            c.routines.observeRoutines(),
            c.routines.observeAllSteps(),
            c.routines.observeProgressBetween(week.first(), week.last()),
        ) { routines, steps, progress ->
            InsightsMath.routineWeek(routines, steps.groupingBy { it.routineId }.eachCount(), progress, week, today, zone)
        }
        val streaks = combine(c.routines.observeRoutines(), c.routines.observeRoutineStreaks(today), c.tasks.observeHabits()) { rs, rStreaks, habits ->
            val routineEntries = rs.filter { !it.paused }.mapNotNull { r ->
                val s = rStreaks[r.id] ?: return@mapNotNull null
                StreakEntry(r.id, true, r.name, r.emoji, s.current, s.best).takeIf { s.best > 0 }
            }
            val habitEntries = habits.map { (t, s) -> StreakEntry(t.id, false, t.title, "", s.current, s.best) }
            (routineEntries + habitEntries).sortedWith(compareByDescending<StreakEntry> { it.current }.thenByDescending { it.best }).take(10)
        }
        val counts = combine(c.tasks.observeOverdueCount(today), c.tasks.observeOpenCount(), streaks) { overdue, open, st -> Triple(overdue, open, st) }
        combine(
            c.tasks.observeCompletionTimesSince(since),
            counts,
            routineWeek,
            c.focusRepository.observeFocusedSecondsSince(since),
            c.tasks.observeCompleted(10),
        ) { times, (overdue, open, streakEntries), routines, focusSeconds, recent ->
            InsightsState(
                today = today,
                week = week,
                perDay = InsightsMath.completionsPerDay(times, week, zone),
                completedToday = InsightsMath.completionsOn(times, today, zone),
                overdue = overdue,
                open = open,
                routines = routines,
                focusMinutes = InsightsMath.focusMinutes(focusSeconds),
                recent = recent,
                streaks = streakEntries,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun InsightsScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> InsightsViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val focusProgress by vm.focusProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as com.horivya.app.HorivyaApp
    val gamification by remember(state?.today, state?.week) {
        val s = state
        if (s == null) kotlinx.coroutines.flow.flowOf(null)
        else app.container.gamification.observeSummary(
            app.container.database.taskDao().observeWeeklyGoal(s.week.first(), s.week.last()),
            s.today, s.week.first(),
        )
    }.collectAsStateWithLifecycle(null)

    SettingsScaffold(title = stringResource(R.string.insights_title), onBack = nav::back) { padding ->
        val s = state ?: return@SettingsScaffold
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp, start = 16.dp, end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "intro") {
                Text(
                    stringResource(R.string.insights_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.animateItem().staggeredEntrance(0).padding(horizontal = 8.dp),
                )
            }
            item(key = "reports") {
                val reportsInteraction = remember { MutableInteractionSource() }
                androidx.compose.material3.FilledTonalButton(
                    onClick = nav::openReports,
                    interactionSource = reportsInteraction,
                    modifier = Modifier.animateItem().staggeredEntrance(1).fillMaxWidth().heightIn(min = 52.dp).pressScale(reportsInteraction, pressedScale = 0.98f),
                ) { Text(stringResource(R.string.rep102_title)) }
            }
            item(key = "stats") {
                Row(Modifier.animateItem().staggeredEntrance(2), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(stringResource(R.string.insights_done_today), s.completedToday.toString(), Modifier.weight(1f))
                    StatTile(stringResource(R.string.insights_open), s.open.toString(), Modifier.weight(1f))
                    StatTile(
                        stringResource(R.string.insights_overdue),
                        s.overdue.toString(),
                        Modifier.weight(1f),
                    )
                }
            }
            gamification?.let { points -> item(key = "points") { Box(Modifier.animateItem().staggeredEntrance(3)) { PointsCard(points, ledger.streakDays) } } }
            item(key = "recent-points-h") {
                Text(
                    stringResource(R.string.b100_progress_recent_points),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.animateItem().padding(start = 8.dp, top = 12.dp),
                )
            }
            if (ledger.recent.isEmpty()) {
                item(key = "no-points") {
                    Text(
                        stringResource(R.string.b100_progress_no_points),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(horizontal = 8.dp),
                    )
                }
            } else {
                items(ledger.recent, key = { it.event.id }) { point -> RecentPointRow(point, s.today, Modifier.animateItem()) }
            }
            item(key = "week") { Box(Modifier.animateItem()) { WeekCard(s) } }
            item(key = "life-stats") {
                Row(Modifier.animateItem(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = stringResource(R.string.insights_routines),
                        value = if (s.routines.scheduledDays == 0) "–"
                        else stringResource(R.string.insights_fraction, s.routines.completedDays, s.routines.scheduledDays),
                        modifier = Modifier.weight(1f),
                        caption = if (s.routines.scheduledDays == 0) stringResource(R.string.insights_routines_none)
                        else stringResource(R.string.insights_routines_caption),
                    )
                    StatTile(
                        label = stringResource(R.string.insights_focus),
                        value = s.focusMinutes.toString(),
                        modifier = Modifier.weight(1f),
                        caption = pluralStringResource(R.plurals.insights_focus_caption, s.focusMinutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
                    )
                }
            }
            item(key = "focus") { Box(Modifier.animateItem()) { FocusProgressCard(focusProgress) } }
            item(key = "streaks-h") {
                Text(
                    stringResource(R.string.insights_streaks),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.animateItem().padding(start = 8.dp, top = 12.dp),
                )
            }
            if (s.streaks.isEmpty()) {
                item(key = "streaks-empty") {
                    Text(
                        stringResource(R.string.insights_streaks_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(horizontal = 8.dp),
                    )
                }
            } else {
                items(s.streaks, key = { (if (it.isRoutine) "r" else "t") + it.id }) { e ->
                    StreakRow(e, onClick = { if (e.isRoutine) nav.openRoutine(e.id) else nav.openTask(e.id) }, modifier = Modifier.animateItem())
                }
            }
            item(key = "recent-h") {
                Text(
                    stringResource(R.string.insights_recent),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.animateItem().padding(start = 8.dp, top = 12.dp),
                )
            }
            if (s.recent.isEmpty()) {
                item(key = "recent-empty") {
                    EmptyState(
                        modifier = Modifier.animateItem(),
                        title = stringResource(R.string.insights_recent_empty_title),
                        message = stringResource(R.string.insights_recent_empty),
                    )
                }
            } else {
                items(s.recent, key = { it.task.id }) { row -> RecentRow(row, s.today, onClick = { nav.openTask(row.task.id) }, modifier = Modifier.animateItem()) }
            }
        }
    }
}

@Composable
private fun StreakRow(e: StreakEntry, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Surface(onClick = onClick, interactionSource = interaction, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f)) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(e.emoji.ifEmpty { "🔁" }, style = MaterialTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(
                    stringResource(if (e.isRoutine) R.string.insights_streak_routine else R.string.insights_streak_habit) + " · " +
                        stringResource(R.string.streak_best, e.best),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (e.current > 0) com.horivya.app.ui.common.StreakChip(e.current)
            else Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Focus history in Progreso: sessions and minutes today, this week and in total, plus the latest sessions. */
@Composable
private fun FocusProgressCard(progress: FocusProgress) {
    val stats = progress.stats
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.f101_insights_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (stats.total.sessions == 0) {
                Text(
                    stringResource(R.string.f101_insights_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FocusPeriodColumn(stringResource(R.string.f101_insights_today), stats.today, Modifier.weight(1f))
                    FocusPeriodColumn(stringResource(R.string.f101_insights_week), stats.week, Modifier.weight(1f))
                    FocusPeriodColumn(stringResource(R.string.f101_insights_total), stats.total, Modifier.weight(1f))
                }
                if (progress.recent.isNotEmpty()) {
                    Text(
                        stringResource(R.string.focus_history),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                    )
                    progress.recent.forEach { item -> FocusRecentRow(item) }
                }
            }
        }
    }
}

@Composable
private fun FocusPeriodColumn(label: String, period: FocusPeriodStats, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            pluralStringResource(R.plurals.f101_minutes, period.minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), period.minutes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            pluralStringResource(R.plurals.f101_sessions, period.sessions, period.sessions),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FocusRecentRow(item: FocusRecent) {
    val context = LocalContext.current
    val s = item.session
    val start = Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault())
    val whenText = "${Formatters.relativeDay(context, start.toLocalDate(), LogicalDay.today())} ${Formatters.time(context, start.toLocalTime())}"
    val detail = if (s.completed) pluralStringResource(R.plurals.focus_history_completed, s.plannedMinutes, s.plannedMinutes)
    else stringResource(R.string.focus_history_stopped, (s.focusedSeconds / 60).toInt(), s.plannedMinutes)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Icon(
            if (s.completed) Icons.Outlined.CheckCircle else Icons.Outlined.Timer,
            contentDescription = null,
            tint = if (s.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                item.taskTitle ?: whenText,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                if (item.taskTitle != null) "$whenText · $detail" else detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier, caption: String? = null) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier) {
        Column(Modifier.padding(14.dp).semantics(mergeDescendants = true) {}) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Completions per day this week: a small bar chart with a full text alternative for screen readers. */
@Composable
private fun WeekCard(s: InsightsState) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ROOT
    val names = s.week.map { it.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
    val fullNames = s.week.map { it.dayOfWeek.getDisplayName(TextStyle.FULL, locale) }
    val total = s.perDay.sum()
    val description = stringResource(
        R.string.insights_week_description,
        s.week.indices.joinToString(", ") { "${fullNames[it]} ${s.perDay[it]}" },
    )
    val max = (s.perDay.maxOrNull() ?: 0).coerceAtLeast(1)
    val todayIndex = s.week.indexOf(s.today)
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    var grown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { grown = true }
    val grow = rememberAnimatedFraction(if (grown) 1f else 0f, label = "weekBars")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.insights_this_week), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                pluralStringResource(R.plurals.insights_week_total, total, total),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
            Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
                Row(Modifier.fillMaxWidth()) {
                    s.perDay.forEach { n ->
                        Text(
                            if (n > 0) n.toString() else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Canvas(Modifier.fillMaxWidth().height(96.dp).padding(vertical = 4.dp)) {
                    val slot = size.width / 7f
                    val barWidth = (slot * 0.46f).coerceAtMost(28.dp.toPx())
                    val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    s.perDay.forEachIndexed { i, n ->
                        val left = slot * i + (slot - barWidth) / 2f
                        drawRoundRect(track, Offset(left, 0f), Size(barWidth, size.height), radius)
                        if (n > 0) {
                            val h = (size.height * n / max * grow).coerceAtLeast(barWidth * grow)
                            drawRoundRect(
                                if (i == todayIndex) primary else muted,
                                Offset(left, size.height - h),
                                Size(barWidth, h),
                                radius,
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    names.forEachIndexed { i, name ->
                        Text(
                            name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (i == todayIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (i == todayIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRow(row: TaskRow, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val t = row.task
    val whenText = t.completedAt?.let {
        val at = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
        "${Formatters.relativeDay(context, at.toLocalDate(), today)} ${Formatters.time(context, at.toLocalTime())}"
    }
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(t.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = listOfNotNull(whenText, row.listName).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

/** Points, weekly goal and achievements from the real local ledger; points never go down. */
@Composable
private fun PointsCard(points: com.horivya.app.data.repo.GamificationSummary, streakDays: Int) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.gamification_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.gamification_points, points.totalPoints),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    stringResource(R.string.gamification_week_goal_progress, points.weekPoints, points.weeklyGoal),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                stringResource(R.string.b100_progress_week_goal),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val weekFraction = rememberAnimatedFraction(
                (points.weekPoints.toFloat() / points.weeklyGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
                label = "insightsWeekGoal",
            )
            LinearProgressIndicator(
                progress = { weekFraction },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {},
            )
            Text(
                stringResource(R.string.gamification_periods, points.todayPoints, points.weekPoints, points.monthPoints),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniStat(
                    stringResource(R.string.b100_progress_total),
                    stringResource(R.string.b100_progress_base_extra, points.basePoints, points.bonusPoints),
                    Modifier.weight(1f),
                )
                MiniStat(
                    stringResource(R.string.b100_progress_best_day),
                    pluralStringResource(R.plurals.b100_progress_points_count, points.recordDay, points.recordDay),
                    Modifier.weight(1f),
                )
                MiniStat(
                    stringResource(R.string.b100_progress_streak),
                    pluralStringResource(R.plurals.b100_progress_streak_days, streakDays, streakDays),
                    Modifier.weight(1f),
                )
            }
            Text(stringResource(R.string.gamification_no_penalty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.insights_achievements), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            AchievementRow(stringResource(R.string.achievement_first_points), points.totalPoints > 0)
            AchievementRow(stringResource(R.string.achievement_week_goal), points.weekPoints >= points.weeklyGoal && points.weeklyGoal > 0)
            AchievementRow(stringResource(R.string.achievement_focus_bonus), points.bonusPoints > 0)
            AchievementRow(stringResource(R.string.achievement_record_day, points.recordDay), points.recordDay > 0)
            AchievementRow(stringResource(R.string.achievement_total_25), points.totalPoints >= 25)
            AchievementRow(stringResource(R.string.achievement_record_5), points.recordDay >= 5)
        }
    }
}

@Composable
private fun AchievementRow(label: String, earned: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (earned) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null,
            tint = if (earned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (!earned) {
            Text(stringResource(R.string.achievement_locked), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One real ledger entry: what earned it, when, and the +N it added (base + bonus). */
@Composable
private fun RecentPointRow(point: RecentPoint, today: LocalDate, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val event = point.event
    val kindLabel = stringResource(
        when (event.kind) {
            "task" -> R.string.b100_progress_kind_task
            "routine" -> R.string.b100_progress_kind_routine
            "focus_bonus" -> R.string.b100_progress_kind_focus
            else -> R.string.b100_progress_kind_other
        },
    )
    val at = Instant.ofEpochMilli(event.occurredAt).atZone(ZoneId.systemDefault())
    val whenText = "${Formatters.relativeDay(context, at.toLocalDate(), today)} ${Formatters.time(context, at.toLocalTime())}"
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(
                    point.name ?: kindLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (point.name != null) "$kindLabel · $whenText" else whenText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                Text(
                    stringResource(R.string.b100_progress_plus, event.basePoints + event.bonusPoints),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
