package com.horivya.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.data.db.TaskRow
import com.horivya.app.reminders.Notifications
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.fabLabel
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.SectionHeader
import com.horivya.app.ui.common.TaskItem
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.navigation.AppNavigator
import com.horivya.app.ui.navigation.SmartViewKey
import com.horivya.app.ui.tasks.SelectionTopBar
import com.horivya.app.ui.tasks.TaskEventsEffect
import com.horivya.app.ui.theme.LocalHorivyaColors
import java.time.LocalTime

@Composable
fun TodayScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> TodayViewModel(c.tasks, c.routines, c.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val lists by vm.lists.collectAsStateWithLifecycle()
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as HorivyaApp
    val settings by remember(app) { app.container.settings.settings }
        .collectAsStateWithLifecycle(com.horivya.app.data.prefs.Settings())
    val weekStart = state.date.with(java.time.temporal.TemporalAdjusters.previousOrSame(
        if (settings.weekStartsMonday) java.time.DayOfWeek.MONDAY else java.time.DayOfWeek.SUNDAY,
    ))
    val gamification by remember(state.date, weekStart) {
        val planned = app.container.database.taskDao().observeWeeklyGoal(weekStart, weekStart.plusDays(6))
        app.container.gamification.observeSummary(planned, state.date, weekStart)
    }.collectAsStateWithLifecycle(null)
    TaskEventsEffect(vm)

    var notificationsAllowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = Notifications.canPost(context)
        vm.refreshDay()
        onPauseOrDispose {}
    }

    var pointsPop by remember { mutableStateOf(0) }
    LaunchedEffect(pointsPop) {
        if (pointsPop > 0) { kotlinx.coroutines.delay(1400); pointsPop = 0 }
    }
    fun toggleWithPoints(row: TaskRow) {
        if (row.task.completedAt == null) pointsPop++
        vm.toggle(row)
    }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val selecting = selection.isNotEmpty()
    val allRows = state.overdue + state.dueToday + state.important

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (selecting) {
                SelectionTopBar(vm, selection, lists, allRows.map { it.task.id }, allRows.filter { it.task.id in selection }.all { it.task.pinned })
            } else {
                TopAppBar(
                    title = {},
                    actions = {
                        IconButton(onClick = nav::openSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.nav_search)) }
                        IconButton(onClick = nav::openSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.nav_settings)) }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
                )
            }
        },
        floatingActionButton = {
            if (!selecting) {
                val addLabel = stringResource(R.string.action_add_task)
                ExtendedFloatingActionButton(
                    onClick = { nav.quickAdd(dueToday = true) },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text(addLabel) },
                    expanded = !listState.canScrollBackward,
                    // Explicit label so TalkBack (and UI tests) always find the button, also when it is collapsed.
                    modifier = Modifier.fabLabel(R.string.action_add_task),
                )
            }
        },
    ) { padding ->
        if (!state.loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") { TodayHeader(state) }
            gamification?.let { points -> item(key = "gamification") { GamificationCard(points, onClick = nav::openInsights) } }
            item(key = "ai-hero") { AiHeroCard(nav) }
            state.overdue.firstOrNull()?.let { overdue ->
                item(key = "ai-suggestion") { AiSuggestionCard(overdue.task.title, nav) }
            }

            if (!notificationsAllowed && state.hasReminders) {
                item(key = "notif-banner") {
                    NoticeCard(
                        text = stringResource(R.string.today_notifications_off),
                        action = stringResource(R.string.today_notifications_fix),
                        onAction = nav::openSettings,
                    )
                }
            }

            if (state.overdue.isNotEmpty()) {
                item(key = "overdue-h") {
                    SectionHeader(
                        stringResource(R.string.overdue), count = state.overdue.size, color = LocalHorivyaColors.current.overdue,
                        trailing = {
                            TextButton(onClick = vm::moveOverdueToToday) { Text(stringResource(R.string.today_move_to_today)) }
                        },
                    )
                }
                items(state.overdue, key = { "o${it.task.id}" }) { row -> TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints) }
            }

            item(key = "today-h") {
                SectionHeader(stringResource(R.string.today), count = state.dueToday.size.takeIf { it > 0 })
            }
            if (state.dueToday.isEmpty() && state.overdue.isEmpty()) {
                item(key = "empty") {
                    val organizePrompt = stringResource(R.string.today_ai_organize_prompt)
                    EmptyState(
                        title = stringResource(if (state.completedToday.isEmpty()) R.string.today_empty_title else R.string.today_all_done_title),
                        message = stringResource(if (state.completedToday.isEmpty()) R.string.today_empty_message else R.string.today_all_done_message),
                        action = {
                            FilledTonalButton(onClick = { nav.openAi(organizePrompt) }) {
                                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.today_ai_ask))
                            }
                        },
                    )
                }
            } else if (state.dueToday.isEmpty()) {
                item(key = "today-none") {
                    Text(
                        stringResource(R.string.today_nothing_else),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            items(state.dueToday, key = { "t${it.task.id}" }) { row -> TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints) }

            if (state.routines.isNotEmpty()) {
                item(key = "routines-h") {
                    SectionHeader(stringResource(R.string.nav_routines))
                }
                item(key = "routines") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                        items(state.routines, key = { it.id }) { r -> RoutineChip(r, onClick = { nav.openRoutine(r.id) }) }
                    }
                }
            }

            if (state.plans.isNotEmpty()) {
                item(key = "plans-h") {
                    SectionHeader(stringResource(R.string.view_plans), count = state.plans.size, trailing = {
                        TextButton(onClick = { nav.openTaskList(SmartViewKey.PLANS) }) { Text(stringResource(R.string.today_see_all)) }
                    })
                }
                items(state.plans.take(5), key = { "p${it.task.id}" }) { row ->
                    TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints)
                }
            }

            if (state.upcomingReminders.isNotEmpty()) {
                item(key = "rem-h") { SectionHeader(stringResource(R.string.today_upcoming_reminders)) }
                items(state.upcomingReminders, key = { "r${it.task.id}" }) { row ->
                    ReminderRow(row, onClick = { nav.openTask(row.task.id) })
                }
            }

            if (state.important.isNotEmpty()) {
                item(key = "imp-h") {
                    SectionHeader(stringResource(R.string.view_important), trailing = {
                        TextButton(onClick = { nav.openTaskList(SmartViewKey.IMPORTANT) }) { Text(stringResource(R.string.today_see_all)) }
                    })
                }
                items(state.important, key = { "i${it.task.id}" }) { row -> TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints) }
            }

            if (state.showCompleted && state.completedToday.isNotEmpty()) {
                item(key = "done-h") {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column(Modifier.animateContentSize()) {
                        SectionHeader(
                            stringResource(R.string.today_completed_today), count = state.completedToday.size,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            trailing = {
                                IconButton(onClick = { expanded = !expanded }) {
                                    Icon(
                                        if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                                    )
                                }
                            },
                        )
                        AnimatedVisibility(expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.completedToday.forEach { row ->
                                    TaskItem(row, onToggle = { vm.toggle(row) }, onClick = { nav.openTask(row.task.id) }, subtasks = vm)
                                }
                            }
                        }
                    }
                }
            }
        }
        // Floating "+1 punto" reward, like the prototype: points only ever go up.
        AnimatedVisibility(
            visible = pointsPop > 0,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = padding.calculateBottomPadding() + 96.dp),
        ) {
            Box(
                Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    stringResource(R.string.gamification_plus_one, 1),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        }
    }
}

@Composable
private fun AiHeroCard(nav: AppNavigator) {
    val organizePrompt = stringResource(R.string.today_ai_organize_prompt)
    Card(
        onClick = { nav.openAi() },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.today_ai_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Text(
                        stringResource(R.string.today_ai_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                }
                FilledIconButton(
                    onClick = { nav.openAi(voice = true) },
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimary,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(Icons.Filled.Mic, stringResource(R.string.today_ai_voice), modifier = Modifier.size(26.dp))
                }
            }
            // Quick starts, like the prototype hero: each leaves its request in the AI draft.
            val heroChips = listOf(
                R.string.today_ai_organize to R.string.today_ai_organize_prompt,
                R.string.ai_action_organise_week to R.string.ai_action_organise_week_prompt,
                R.string.ai_example_capture_chip to R.string.ai_example_capture_prompt,
            )
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                heroChips.forEach { (label, prompt) ->
                    val promptText = stringResource(prompt)
                    androidx.compose.material3.AssistChip(
                        onClick = { nav.openAi(promptText) },
                        label = { Text(stringResource(label)) },
                        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            labelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        border = null,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { nav.openAi(organizePrompt) },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onPrimary,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.today_ai_organize), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun AiSuggestionCard(overdueTitle: String, nav: AppNavigator) {
    val prompt = stringResource(R.string.today_suggestion_prompt, overdueTitle)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lightbulb, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.today_suggestion_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    stringResource(R.string.today_suggestion_overdue, overdueTitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            TextButton(onClick = { nav.openAi(prompt) }) {
                Text(stringResource(R.string.today_suggestion_action))
            }
        }
    }
}

@Composable
private fun TodayTask(
    row: TaskRow, vm: TodayViewModel, nav: AppNavigator, selection: Set<Long>, streak: Int,
    modifier: Modifier = Modifier, onToggle: (TaskRow) -> Unit = vm::toggle,
) {
    val selecting = selection.isNotEmpty()
    TaskItem(
        row = row,
        modifier = modifier,
        selected = row.task.id in selection,
        selectionMode = selecting,
        onToggle = { onToggle(row) },
        onClick = { if (selecting) vm.toggleSelection(row.task.id) else nav.openTask(row.task.id) },
        onLongClick = { vm.toggleSelection(row.task.id) },
        onSwipeComplete = { onToggle(row) },
        onSwipeDelete = { vm.delete(listOf(row.task.id)) },
        streak = streak,
        subtasks = vm,
    )
}

@Composable
private fun TodayHeader(state: TodayState) {
    val context = LocalContext.current
    val hour = remember(state.date) { LocalTime.now().hour }
    val greeting = stringResource(
        when (hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..17 -> R.string.greeting_afternoon
            in 18..22 -> R.string.greeting_evening
            else -> R.string.greeting_night
        },
    )
    val total = state.remaining + state.completedToday.size
    val progress by animateFloatAsState(if (total == 0) 0f else state.completedToday.size.toFloat() / total, label = "progress")
    Column(Modifier.padding(horizontal = 8.dp).padding(top = 4.dp, bottom = 8.dp)) {
        Text(
            if (state.userName.isNotBlank()) "$greeting, ${state.userName}" else greeting,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            Formatters.longDate(state.date),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = MaterialTheme.shapes.large,
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(58.dp),
                        strokeWidth = 6.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (state.remaining == 0) stringResource(R.string.today_summary_clear)
                        else context.resources.getQuantityString(R.plurals.today_summary_left, state.remaining, state.remaining),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    val parts = buildList {
                        if (state.completedToday.isNotEmpty()) add(context.resources.getQuantityString(R.plurals.today_summary_done, state.completedToday.size, state.completedToday.size))
                        if (state.overdue.isNotEmpty()) add(context.resources.getQuantityString(R.plurals.agenda_overdue, state.overdue.size, state.overdue.size))
                        if (state.routinesLeft > 0) add(context.resources.getQuantityString(R.plurals.today_routines_left, state.routinesLeft, state.routinesLeft))
                    }
                    if (parts.isNotEmpty()) {
                        Text(
                            parts.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    val next = state.overdue.firstOrNull() ?: state.dueToday.firstOrNull()
                    if (next != null) {
                        Text(
                            stringResource(
                                if (state.overdue.isNotEmpty()) R.string.today_urgent_overdue else R.string.today_next_up,
                                next.task.title,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineChip(r: RoutineSummary, onClick: () -> Unit) {
    val streakText = pluralStringResource(R.plurals.streak_days, r.streak, r.streak)
    val fraction = if (r.total == 0) 0f else r.done.toFloat() / r.total
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.widthIn(min = 150.dp, max = 220.dp).semantics(mergeDescendants = true) {
            contentDescription = "${r.name}, ${r.done} / ${r.total}" + if (r.streak >= 2) ", $streakText" else ""
        },
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.emoji, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(8.dp))
                Text(r.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (r.done == r.total && r.total > 0) stringResource(R.string.today_routine_done) else "${r.done} / ${r.total}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (r.streak >= 2) com.horivya.app.ui.common.StreakChip(r.streak)
            }
            // A quiet nudge, only when there is a streak worth keeping and steps left today.
            val left = r.total - r.done
            if (left > 0 && r.streak >= 2) {
                Text(
                    pluralStringResource(R.plurals.today_keep_streak, left, left, r.streak),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun ReminderRow(row: TaskRow, onClick: () -> Unit) {
    val context = LocalContext.current
    val at = row.task.nextReminderAt ?: return
    val time = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault())
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Alarm, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(row.task.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            Formatters.dueLabel(context, time.toLocalDate(), time.toLocalTime()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GamificationCard(points: com.horivya.app.data.repo.GamificationSummary, onClick: () -> Unit) {
    // Compact and theme-integrated (surface tones, not a foreign navy block): one row of
    // headline numbers, the weekly goal as a bar, one quiet detail line. Tapping opens progress.
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.gamification_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.gamification_points, points.totalPoints),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    stringResource(R.string.gamification_week_goal_progress, points.weekPoints, points.weeklyGoal),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { (points.weekPoints.toFloat() / points.weeklyGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {},
            )
            Text(
                stringResource(R.string.gamification_periods, points.todayPoints, points.weekPoints, points.monthPoints) +
                    " · " + stringResource(R.string.gamification_breakdown, points.basePoints, points.bonusPoints) +
                    " · " + stringResource(R.string.gamification_record, points.recordDay),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NoticeCard(text: String, action: String, onAction: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.NotificationsOff, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.weight(1f))
            TextButton(
                onClick = onAction,
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onTertiaryContainer),
            ) { Text(action, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
        }
    }
}
