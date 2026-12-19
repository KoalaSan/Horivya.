package com.horivya.app.ui.calendar

import com.horivya.app.domain.LogicalDay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.data.db.TaskRow
import com.horivya.app.data.prefs.SettingsRepository
import com.horivya.app.data.repo.TaskRepository
import com.horivya.app.domain.recurrence.RecurrenceEngine
import com.horivya.app.ui.availability.GoogleEventsSection
import com.horivya.app.ui.availability.rememberGoogleEvents
import com.horivya.app.ui.common.AiQuickActions
import com.horivya.app.ui.common.DatePickerSheet
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.SectionHeader
import com.horivya.app.ui.common.TaskItem
import com.horivya.app.ui.common.listColor
import com.horivya.app.ui.common.currentLocale
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.motionTween
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.rememberAnimationsEnabled
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.navigation.AppNavigator
import com.horivya.app.ui.tasks.TaskActionsViewModel
import com.horivya.app.ui.tasks.TaskEventsEffect
import com.horivya.app.ui.theme.LocalHorivyaColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

/** A repeating task's future occurrence shown on the calendar (not a real row until it comes due). */
data class Projection(val task: TaskEntity, val date: LocalDate, val listColor: Int? = null)

/**
 * What a calendar day shows: how many tasks are due, how many repeat there, and the
 * list colours behind them, one per task (null = no list), in first-seen order.
 */
data class DayMarks(
    val due: Int,
    val projected: Int,
    val colors: List<Int?> = emptyList(),
    val projectedColors: List<Int?> = emptyList(),
)

/** One entry of the week legend: a list colour and its name (null name = no list). */
data class LegendEntry(val color: Int?, val name: String?)

data class CalendarState(
    val month: YearMonth = YearMonth.now(),
    val selected: LocalDate = LogicalDay.today(),
    val weekStartsMonday: Boolean = true,
    val marks: Map<LocalDate, DayMarks> = emptyMap(),
    val legend: List<LegendEntry> = emptyList(),
    val dayRows: List<TaskRow> = emptyList(),
    val dayProjections: List<Projection> = emptyList(),
)

enum class CalendarMode { MONTH, WEEK }

class CalendarViewModel(tasks: TaskRepository, settings: SettingsRepository) : TaskActionsViewModel(tasks) {
    val month = MutableStateFlow(YearMonth.now())
    val selected = MutableStateFlow(LogicalDay.today())
    val mode = MutableStateFlow(CalendarMode.MONTH)

    private val range = combine(month, selected, mode, settings.settings) { m, sel, md, s ->
        if (md == CalendarMode.WEEK) {
            val start = sel.with(TemporalAdjusters.previousOrSame(if (s.weekStartsMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY))
            start to start.plusDays(6)
        } else gridRange(m, s.weekStartsMonday)
    }

    val state: StateFlow<CalendarState> = range.flatMapLatest { (from, to) ->
        combine(
            tasks.observeDueBetween(from, to),
            combine(tasks.observeOpenRecurringDueBefore(to), tasks.observeLists()) { r, l -> r to l },
            selected.flatMapLatest { tasks.observeDueBetween(it, it) },
            combine(month, selected, settings.settings) { m, s, st -> Triple(m, s, st.weekStartsMonday) },
        ) { rows, (recurring, lists), dayRows, (m, sel, monday) ->
            val colorByList = lists.associate { it.id to it.color }
            val projections = recurring.flatMap { t ->
                val rule = t.recurrence ?: return@flatMap emptyList()
                val anchor = t.seriesAnchor ?: t.dueDate ?: return@flatMap emptyList()
                val first = t.dueDate ?: return@flatMap emptyList()
                // Future occurrences after the current due date (the current one is a real row already).
                val remaining = rule.maxOccurrences?.let { it - t.occurrenceCount - 1 } ?: Int.MAX_VALUE
                if (remaining <= 0) return@flatMap emptyList()
                RecurrenceEngine.occurrencesBetween(rule, anchor, first, from, to, limit = 62)
                    .filter { it.isAfter(first) }
                    .take(remaining)
                    .map { Projection(t, it, t.listId?.let { id -> colorByList[id] }) }
            }
            val rowsByDay = rows.groupBy { it.task.dueDate }
            val projByDay = projections.groupBy { it.date }
            val marks = (rowsByDay.keys.filterNotNull() + projByDay.keys).associateWith { date ->
                val dayRowsInRange = rowsByDay[date].orEmpty()
                val dayProjs = projByDay[date].orEmpty()
                DayMarks(
                    due = dayRowsInRange.size,
                    projected = dayProjs.size,
                    colors = dayRowsInRange.map { it.listColor },
                    projectedColors = dayProjs.map { it.listColor },
                )
            }
            // Legend for the visible range: every list that actually appears, named.
            val nameByList = lists.associate { it.id to it.name }
            val legend = buildList {
                val seen = mutableSetOf<Long?>()
                rows.forEach { row ->
                    if (seen.add(row.task.listId)) {
                        add(LegendEntry(row.listColor, row.task.listId?.let { nameByList[it] } ?: row.listName))
                    }
                }
                projections.forEach { proj ->
                    if (seen.add(proj.task.listId)) {
                        add(LegendEntry(proj.listColor, proj.task.listId?.let { nameByList[it] }))
                    }
                }
            }
            CalendarState(
                m, sel, monday, marks, legend, dayRows,
                projections.filter { it.date == sel }.sortedBy { it.task.dueTime },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    fun select(date: LocalDate) {
        selected.value = date
        if (YearMonth.from(date) != month.value) month.value = YearMonth.from(date)
    }

    fun shift(delta: Long) {
        if (mode.value == CalendarMode.WEEK) select(selected.value.plusWeeks(delta))
        else {
            val m = month.value.plusMonths(delta)
            month.value = m
            selected.value = if (YearMonth.now() == m) LogicalDay.today() else m.atDay(1)
        }
    }

    fun goToday() = select(LogicalDay.today())

    fun reschedule(row: TaskRow, date: LocalDate) = viewModelScope.launch { tasks.setDueDate(listOf(row.task.id), date) }

    companion object {
        fun gridRange(month: YearMonth, weekStartsMonday: Boolean): Pair<LocalDate, LocalDate> {
            val first = month.atDay(1).with(TemporalAdjusters.previousOrSame(if (weekStartsMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY))
            return first to first.plusDays(41)
        }
    }
}

@Composable
fun CalendarScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> CalendarViewModel(c.tasks, c.settings) }
    val app = LocalContext.current.applicationContext as HorivyaApp
    val state by vm.state.collectAsStateWithLifecycle()
    val gcalEvents by rememberGoogleEvents(app.container.googleCalendar, state.selected, state.selected.plusDays(1))
    val mode by vm.mode.collectAsStateWithLifecycle()
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    var rescheduling by remember { mutableStateOf<TaskRow?>(null) }
    TaskEventsEffect(vm)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Formatters.monthYear(state.month.atDay(1))) },
                actions = {
                    TextButton(onClick = vm::goToday) { Text(stringResource(R.string.today)) }
                    IconButton(onClick = { vm.shift(-1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(if (mode == CalendarMode.WEEK) R.string.calendar_prev_week else R.string.calendar_prev_month))
                    }
                    IconButton(onClick = { vm.shift(1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(if (mode == CalendarMode.WEEK) R.string.calendar_next_week else R.string.calendar_next_month))
                    }
                    IconButton(onClick = nav::openSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.nav_search)) }
                },
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = { nav.quickAdd(dueDate = state.selected) },
                interactionSource = fabInteraction,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.pressScale(fabInteraction, pressedScale = 0.94f),
            ) {
                Icon(Icons.Filled.Add, stringResource(R.string.calendar_add_on_day))
            }
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "mode") {
                SingleChoiceSegmentedButtonRow(Modifier.animateItem().staggeredEntrance(0).fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 4.dp)) {
                    SegmentedButton(selected = mode == CalendarMode.MONTH, onClick = { vm.mode.value = CalendarMode.MONTH }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = SegmentedButtonDefaults.colors(activeContainerColor = MaterialTheme.colorScheme.primaryContainer, activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer, inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text(stringResource(R.string.calendar_month))
                    }
                    SegmentedButton(selected = mode == CalendarMode.WEEK, onClick = { vm.mode.value = CalendarMode.WEEK }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = SegmentedButtonDefaults.colors(activeContainerColor = MaterialTheme.colorScheme.primaryContainer, activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer, inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Text(stringResource(R.string.calendar_week))
                    }
                }
            }
            item(key = "ai-actions") {
                AiQuickActions(
                    actions = listOf(
                        R.string.ai_action_fill_gaps to R.string.ai_action_fill_gaps_prompt,
                        R.string.ai104_chip_no_clash to R.string.ai104_chip_no_clash_prompt,
                        R.string.ai_action_organise_week to R.string.ai_action_organise_week_prompt,
                    ),
                    onAsk = { nav.openAi(it) },
                    modifier = Modifier.animateItem().staggeredEntrance(1).padding(horizontal = 4.dp),
                )
            }
            item(key = "grid") {
                Box(
                    Modifier.animateItem().staggeredEntrance(2).pointerInput(mode) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total > 120) vm.shift(-1) else if (total < -120) vm.shift(1) },
                            onHorizontalDrag = { _, dx -> total += dx },
                        )
                    },
                ) {
                    if (mode == CalendarMode.MONTH) MonthGrid(state, vm::select) else WeekStrip(state, vm::select)
                }
            }
            if (mode == CalendarMode.WEEK && state.legend.isNotEmpty()) {
                item(key = "legend") { WeekLegend(state.legend) }
            }
            item(key = "day-h") {
                SectionHeader(Formatters.longDate(state.selected), Modifier.animateItem(), count = (state.dayRows.size + state.dayProjections.size).takeIf { it > 0 })
            }
            // Google Calendar events that day (renders nothing when not connected / none).
            item(key = "gcal") { GoogleEventsSection(app.container.googleCalendar, state.selected) }
            if (state.dayRows.isEmpty() && state.dayProjections.isEmpty() && gcalEvents.isEmpty()) {
                item(key = "empty") {
                    val askAiPrompt = stringResource(R.string.calendar_ask_ai_prompt)
                    EmptyState(
                        modifier = Modifier.animateItem(),
                        title = stringResource(R.string.calendar_day_empty_title),
                        message = stringResource(R.string.calendar_day_empty_message),
                        // The FAB already adds a task on this day; the empty state offers the AI instead
                        // of duplicating it (same fix as Hoy in 0.0.51).
                        action = {
                            Button(onClick = { nav.openAi(askAiPrompt) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.calendar_ask_ai))
                            }
                        },
                    )
                }
            }
            items(state.dayRows, key = { it.task.id }) { row ->
                TaskItem(
                    row,
                    modifier = Modifier.animateItem(),
                    showList = true,
                    onToggle = { vm.toggle(row) },
                    onClick = { nav.openTask(row.task.id) },
                    onLongClick = { rescheduling = row },
                    onSwipeComplete = { vm.toggle(row) },
                    onSwipeDelete = { vm.delete(listOf(row.task.id)) },
                        onPostponeUnfinished = { vm.postponeUnfinished(row) },
                        onMoveToToday = { vm.moveToToday(row) },
                    streak = streaks[row.task.id]?.current ?: 0,
                    subtasks = vm,
                )
            }
            items(state.dayProjections, key = { "p${it.task.id}-${it.date}" }) { p ->
                ProjectionRow(p, onClick = { nav.openTask(p.task.id) }, modifier = Modifier.animateItem())
            }
            if (state.dayRows.isNotEmpty()) {
                item(key = "hint") {
                    Text(
                        stringResource(R.string.calendar_reschedule_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    rescheduling?.let { row ->
        DatePickerSheet(initial = row.task.dueDate, onPick = { vm.reschedule(row, it) }, onDismiss = { rescheduling = null })
    }
}

private fun weekdayHeaders(monday: Boolean): List<DayOfWeek> {
    val start = if (monday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
    return (0L until 7L).map { start.plus(it) }
}

@Composable
private fun MonthGrid(state: CalendarState, onSelect: (LocalDate) -> Unit) {
    val (first, _) = CalendarViewModel.gridRange(state.month, state.weekStartsMonday)
    val today = LogicalDay.today()
    // Square cells on phones; capped height on wide screens so the whole month stays visible.
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
    val cellHeight = (maxWidth / 7).coerceAtMost(56.dp)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            weekdayHeaders(state.weekStartsMonday).forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.NARROW, currentLocale()),
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        for (week in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (d in 0 until 7) {
                    val date = first.plusDays((week * 7 + d).toLong())
                    DayCell(
                        date = date,
                        inMonth = YearMonth.from(date) == state.month,
                        isToday = date == today,
                        selected = date == state.selected,
                        marks = state.marks[date],
                        modifier = Modifier.weight(1f).height(cellHeight),
                        onClick = { onSelect(date) },
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun WeekStrip(state: CalendarState, onSelect: (LocalDate) -> Unit) {
    val start = state.selected.with(TemporalAdjusters.previousOrSame(if (state.weekStartsMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY))
    val today = LogicalDay.today()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until 7) {
            val date = start.plusDays(i.toLong())
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, currentLocale()),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal,
                    color = if (date == today) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                DayCell(date, true, date == today, date == state.selected, state.marks[date], Modifier.fillMaxWidth(), onClick = { onSelect(date) }, tall = true)
            }
        }
    }
}

/** Which list each colour in the week strip belongs to; only lists present that week. */
@Composable
private fun WeekLegend(legend: List<LegendEntry>) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            stringResource(R.string.c105_calendar_legend),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        // Two entries per row keeps names readable on narrow phones.
        legend.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { entry ->
                    Row(
                        Modifier.weight(1f).heightIn(min = 28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(listColor(entry.color)))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            entry.name ?: stringResource(R.string.c105_calendar_no_list),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    selected: Boolean,
    marks: DayMarks?,
    modifier: Modifier,
    onClick: () -> Unit,
    tall: Boolean = false,
) {
    val primary = MaterialTheme.colorScheme.primary
    val past = date.isBefore(LogicalDay.today())
    val dueCount = marks?.due ?: 0
    val dueText = pluralStringResource(R.plurals.calendar_tasks_due, dueCount, dueCount)
    val repeatsText = stringResource(R.string.calendar_repeats_here)
    val desc = buildString {
        append(Formatters.longDate(date))
        if (dueCount > 0) append(", ").append(dueText)
        if ((marks?.projected ?: 0) > 0) append(", ").append(repeatsText)
    }
    val cellInteraction = remember { MutableInteractionSource() }
    val cellColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = motionTween(rememberAnimationsEnabled(), com.horivya.app.ui.common.Motion.FastMillis),
        label = "dayCell",
    )
    Box(
        modifier
            .then(if (tall) Modifier.heightIn(min = 92.dp) else Modifier)
            .padding(2.dp)
            .pressScale(cellInteraction, pressedScale = 0.92f)
            .clip(MaterialTheme.shapes.medium)
            .background(cellColor)
            .then(if (isToday && !selected) Modifier.border(1.5.dp, primary, MaterialTheme.shapes.medium) else Modifier)
            .clickable(interactionSource = cellInteraction, indication = ripple(), onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = desc; this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isToday || selected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Spacer(Modifier.height(3.dp))
            if (tall) {
                // Week: one bar per list present that day (its real colour), then the count.
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val colors = marks?.colors.orEmpty().distinct()
                    colors.take(3).forEach { color ->
                        Box(
                            Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                                .background(listColor(color).copy(alpha = if (past) 0.45f else 1f)),
                        )
                    }
                    marks?.projectedColors?.firstOrNull()?.let { color ->
                        Box(
                            Modifier.fillMaxWidth(0.6f).height(5.dp).clip(CircleShape)
                                .border(1.dp, listColor(color), CircleShape),
                        )
                    }
                    if (dueCount > 0) {
                        Text(
                            pluralStringResource(R.plurals.c105_calendar_day_count, dueCount, dueCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (past) LocalHorivyaColors.current.overdue
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                // Month: dots in each list's colour; a hollow dot marks a future repeat.
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(6.dp)) {
                    val colors = marks?.colors.orEmpty()
                    colors.take(4).forEach { color ->
                        Box(
                            Modifier.size(5.dp).clip(CircleShape)
                                .background(listColor(color).copy(alpha = if (past) 0.45f else 1f)),
                        )
                    }
                    if ((marks?.projected ?: 0) > 0 && colors.size < 4) {
                        val color = marks?.projectedColors?.firstOrNull()
                        Box(Modifier.size(5.dp).clip(CircleShape).border(1.dp, listColor(color), CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectionRow(p: Projection, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f).clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).height(36.dp).clip(CircleShape).background(listColor(p.listColor)))
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Outlined.Repeat, null, tint = listColor(p.listColor), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(p.task.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(stringResource(R.string.calendar_upcoming_repeat), p.task.dueTime?.let { Formatters.time(context, it) }).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
