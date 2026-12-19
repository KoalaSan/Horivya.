package com.horivya.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.data.db.TaskRow
import com.horivya.app.data.prefs.FocusCharacter
import com.horivya.app.domain.DayCompanion
import com.horivya.app.domain.DayCompanionState
import com.horivya.app.domain.RemainingEstimate
import com.horivya.app.domain.WeekProgress
import com.horivya.app.reminders.Notifications
import com.horivya.app.ui.availability.GoogleEventsSection
import com.horivya.app.ui.common.AnimatedExpand
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.LocalAnimationsEnabled
import com.horivya.app.ui.common.Motion
import com.horivya.app.ui.common.motionContentSize
import com.horivya.app.ui.common.motionTween
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.rememberAnimatedFraction
import com.horivya.app.ui.common.rememberAnimationsEnabled
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.common.fabLabel
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.SectionHeader
import com.horivya.app.ui.common.TaskItem
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.focus.FocusMascot
import com.horivya.app.ui.focus.TomatoMood
import com.horivya.app.ui.focus.nameRes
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
    // Real pending shopping count across every list; null until the first emission so we never flash a fake zero.
    val shoppingLeft by remember(app) { app.container.shopping.observeLists() }
        .collectAsStateWithLifecycle(initialValue = null)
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
    // 1.0.5: real remaining-work estimate, companion state and the «día flojo»
    // candidates, all derived from the pending tasks themselves (DayCompanion).
    val pendingEntities = (state.overdue + state.dueToday).map { it.task }
    val estimate = DayCompanion.remaining(pendingEntities, state.date, LocalTime.now())
    val companionState = DayCompanion.state(estimate.pendingCount, state.completedToday.size, state.overdue.size)
    val dayProgress = if (estimate.pendingCount + state.completedToday.size == 0) 0f
        else state.completedToday.size.toFloat() / (estimate.pendingCount + state.completedToday.size)
    val easyDayCandidates = DayCompanion.topImportant(pendingEntities, state.date)
        .joinToString(" · ") { it.title }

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
                val fabInteraction = remember { MutableInteractionSource() }
                ExtendedFloatingActionButton(
                    onClick = { nav.quickAdd(dueToday = true) },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text(addLabel) },
                    expanded = !listState.canScrollBackward,
                    interactionSource = fabInteraction,
                    // Explicit label so TalkBack (and UI tests) always find the button, also when it is collapsed.
                    modifier = Modifier.pressScale(fabInteraction).fabLabel(R.string.action_add_task),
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
                start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") { TodayHeader(state, Modifier.animateItem().staggeredEntrance(0)) }
            item(key = "companion") {
                CompanionCard(
                    state = companionState,
                    estimate = estimate,
                    character = settings.focusCharacter,
                    dayProgress = dayProgress,
                    nav = nav,
                    modifier = Modifier.animateItem().staggeredEntrance(1),
                )
            }
            // Goals band: only when the user actually wrote goals in onboarding; never invented.
            val goals = settings.personalGoals.lines()
                .map { it.trim().trimStart('-', '•', '*').trim() }
                .filter { it.isNotBlank() }
            if (goals.isNotEmpty()) {
                item(key = "goals") {
                    GoalsBand(
                        goals = goals,
                        week = gamification?.let {
                            DayCompanion.week(it.weekPoints, it.weeklyGoal, state.date, weekStart)
                        },
                        modifier = Modifier.animateItem().staggeredEntrance(2),
                    )
                }
            }
            item(key = "ai-hero") { AiHeroCard(nav, easyDayCandidates, Modifier.animateItem().staggeredEntrance(3)) }
            state.overdue.firstOrNull()?.let { overdue ->
                item(key = "ai-suggestion") {
                    var dismissedFor by rememberSaveable { mutableStateOf<Long?>(null) }
                    if (dismissedFor != overdue.task.id) {
                        AiSuggestionCard(
                            overdue.task.title, nav,
                            onDismiss = { dismissedFor = overdue.task.id },
                            modifier = Modifier.animateItem().staggeredEntrance(3),
                        )
                    }
                }
            }
            item(key = "shortcuts") {
                ShortcutsRow(
                    modifier = Modifier.animateItem().staggeredEntrance(4),
                    shoppingLeft = shoppingLeft?.sumOf { it.remaining },
                    routinesLeft = state.routinesLeft,
                    routinesToday = state.routines.size,
                    onShopping = nav::openShopping,
                    onRoutines = nav::openRoutines,
                )
            }
            gamification?.let { points -> item(key = "gamification") { GamificationCard(points, onClick = nav::openInsights, modifier = Modifier.animateItem().staggeredEntrance(5)) } }

            if (!notificationsAllowed && state.hasReminders) {
                item(key = "notif-banner") {
                    NoticeCard(
                        modifier = Modifier.animateItem().staggeredEntrance(6),
                        text = stringResource(R.string.today_notifications_off),
                        action = stringResource(R.string.today_notifications_fix),
                        onAction = nav::openSettings,
                    )
                }
            }

            if (state.overdue.isNotEmpty()) {
                item(key = "overdue-h") {
                    SectionHeader(
                        stringResource(R.string.today100_overdue_section), Modifier.animateItem(), count = state.overdue.size, color = LocalHorivyaColors.current.overdue,
                        trailing = {
                            TextButton(onClick = vm::moveOverdueToToday) { Text(stringResource(R.string.today_move_to_today)) }
                        },
                    )
                }
                items(state.overdue, key = { "o${it.task.id}" }) { row -> TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints) }
            }

            // Google Calendar events for today (renders nothing when not connected / none).
            item(key = "gcal") { GoogleEventsSection(app.container.googleCalendar, state.date) }

            item(key = "today-h") {
                SectionHeader(stringResource(R.string.today), Modifier.animateItem(), count = state.dueToday.size.takeIf { it > 0 })
            }
            if (state.dueToday.isEmpty() && state.overdue.isEmpty()) {
                item(key = "empty") {
                    // No action here: the AI hero above already offers organising, and the FAB adds tasks.
                    EmptyState(
                        modifier = Modifier.animateItem(),
                        title = stringResource(if (state.completedToday.isEmpty()) R.string.today_empty_title else R.string.today_all_done_title),
                        message = stringResource(if (state.completedToday.isEmpty()) R.string.today_empty_message else R.string.today_all_done_message),
                    )
                }
            } else if (state.dueToday.isEmpty()) {
                item(key = "today-none") {
                    Text(
                        stringResource(R.string.today_nothing_else),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            items(state.dueToday, key = { "t${it.task.id}" }) { row -> TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints) }

            if (state.routines.isNotEmpty()) {
                item(key = "routines-h") {
                    SectionHeader(stringResource(R.string.nav_routines), Modifier.animateItem())
                }
                item(key = "routines") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                        itemsIndexed(state.routines, key = { _, r -> r.id }) { index, r ->
                            RoutineChip(r, onClick = { nav.openRoutine(r.id) }, modifier = Modifier.animateItem().staggeredEntrance(index))
                        }
                    }
                }
            }

            if (state.plans.isNotEmpty()) {
                item(key = "plans-h") {
                    SectionHeader(stringResource(R.string.view_plans), Modifier.animateItem(), count = state.plans.size, trailing = {
                        TextButton(onClick = { nav.openTaskList(SmartViewKey.PLANS) }) { Text(stringResource(R.string.today_see_all)) }
                    })
                }
                items(state.plans.take(5), key = { "p${it.task.id}" }) { row ->
                    TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints)
                }
            }

            if (state.upcomingReminders.isNotEmpty()) {
                item(key = "rem-h") { SectionHeader(stringResource(R.string.today_upcoming_reminders), Modifier.animateItem()) }
                items(state.upcomingReminders, key = { "r${it.task.id}" }) { row ->
                    ReminderRow(row, onClick = { nav.openTask(row.task.id) }, modifier = Modifier.animateItem())
                }
            }

            if (state.important.isNotEmpty()) {
                item(key = "imp-h") {
                    SectionHeader(stringResource(R.string.view_important), Modifier.animateItem(), trailing = {
                        TextButton(onClick = { nav.openTaskList(SmartViewKey.IMPORTANT) }) { Text(stringResource(R.string.today_see_all)) }
                    })
                }
                items(state.important, key = { "i${it.task.id}" }) { row -> TodayTask(row, vm, nav, selection, streaks[row.task.id]?.current ?: 0, Modifier.animateItem(), ::toggleWithPoints) }
            }

            if (state.showCompleted && state.completedToday.isNotEmpty()) {
                item(key = "done-h") {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column(Modifier.animateItem().motionContentSize()) {
                        SectionHeader(
                            stringResource(R.string.today_completed_today), count = state.completedToday.size,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            trailing = {
                                val chevron by animateFloatAsState(
                                    targetValue = if (expanded) 180f else 0f,
                                    animationSpec = motionTween(rememberAnimationsEnabled(), Motion.MediumMillis),
                                    label = "completedChevron",
                                )
                                IconButton(onClick = { expanded = !expanded }) {
                                    Icon(
                                        Icons.Outlined.ExpandMore,
                                        stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                                        modifier = Modifier.graphicsLayer { rotationZ = chevron },
                                    )
                                }
                            },
                        )
                        AnimatedExpand(expanded) {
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
        // Floating "+1 punto" reward, like the prototype: points only ever go up. The scale
        // re-pops on every completion, so finishing another task quickly pulses it again
        // instead of leaving a stale pill; a polite live region announces it politely.
        val animations = rememberAnimationsEnabled()
        val popScale = remember { Animatable(1f) }
        LaunchedEffect(pointsPop) {
            if (pointsPop > 0 && animations) {
                popScale.snapTo(0.85f)
                popScale.animateTo(1f, tween(Motion.MediumMillis))
            }
        }
        AnimatedVisibility(
            visible = pointsPop > 0,
            enter = if (animations) {
                fadeIn(tween(Motion.MediumMillis)) + slideInVertically(tween(Motion.MediumMillis)) { it / 2 } +
                    scaleIn(tween(Motion.MediumMillis), initialScale = 0.85f)
            } else EnterTransition.None,
            exit = if (animations) {
                fadeOut(tween(Motion.FastMillis)) + slideOutVertically(tween(Motion.FastMillis)) { -it / 2 } +
                    scaleOut(tween(Motion.FastMillis), targetScale = 0.9f)
            } else ExitTransition.None,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = padding.calculateBottomPadding() + 96.dp),
        ) {
            Box(
                Modifier.graphicsLayer { scaleX = popScale.value; scaleY = popScale.value }
                    .clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    .semantics { liveRegion = LiveRegionMode.Polite }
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
private fun AiHeroCard(nav: AppNavigator, easyDayCandidates: String, modifier: Modifier = Modifier) {
    val organizePrompt = stringResource(R.string.today_ai_organize_prompt)
    // «Día flojo» / «Estoy saturado» reuse the AI prefill flow: the request lands
    // in the chat draft and the AI must present its proposal for confirmation
    // (with undo afterwards) before anything moves.
    val easyPrompt = if (easyDayCandidates.isBlank()) stringResource(R.string.day105_easy_prompt)
        else stringResource(R.string.day105_easy_prompt_with, easyDayCandidates)
    val overwhelmedPrompt = stringResource(R.string.day105_overwhelmed_prompt)
    val heroInteraction = remember { MutableInteractionSource() }
    // Compact hero: tinted container (not a huge flat primary block), one scrolling
    // row of quick-start chips and the «Organízamelo» button. AI stays protagonist
    // through the primary medallion, mic and button.
    Card(
        onClick = { nav.openAi() },
        interactionSource = heroInteraction,
        modifier = modifier.fillMaxWidth().pressScale(heroInteraction, pressedScale = 0.99f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.today_ai_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.today_ai_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val micInteraction = remember { MutableInteractionSource() }
                FilledIconButton(
                    onClick = { nav.openAi(voice = true) },
                    interactionSource = micInteraction,
                    modifier = Modifier.size(48.dp).pressScale(micInteraction, pressedScale = 0.94f),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Filled.Mic, stringResource(R.string.today_ai_voice), modifier = Modifier.size(22.dp))
                }
            }
            // Quick starts in ONE horizontally scrolling row (never stacked), each
            // leaves its request in the AI draft. «Organízamelo» below is the day plan.
            val heroChips = listOf(
                R.string.ai_action_organise_week to R.string.ai_action_organise_week_prompt,
                R.string.ai_action_prioritise to R.string.ai_action_prioritise_prompt,
                R.string.ai_example_capture_chip to R.string.ai_example_capture_prompt,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp),
            ) {
                itemsIndexed(heroChips) { index, (label, prompt) ->
                    val promptText = stringResource(prompt)
                    val chipInteraction = remember { MutableInteractionSource() }
                    androidx.compose.material3.AssistChip(
                        onClick = { nav.openAi(promptText) },
                        interactionSource = chipInteraction,
                        modifier = Modifier.heightIn(min = 48.dp).staggeredEntrance(index + 3).pressScale(chipInteraction),
                        label = { Text(stringResource(label), maxLines = 1) },
                        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        border = null,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiModeButton(
                    icon = Icons.Outlined.Spa,
                    title = stringResource(R.string.day105_easy_chip),
                    subtitle = stringResource(R.string.day105_easy_subtitle),
                    iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { nav.openAi(easyPrompt) },
                    modifier = Modifier.weight(1f),
                )
                AiModeButton(
                    icon = Icons.Outlined.SelfImprovement,
                    title = stringResource(R.string.day105_overwhelmed_chip),
                    subtitle = stringResource(R.string.day105_overwhelmed_subtitle),
                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = { nav.openAi(overwhelmedPrompt) },
                    modifier = Modifier.weight(1f),
                )
            }
            val organizeInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = { nav.openAi(organizePrompt) },
                interactionSource = organizeInteraction,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).pressScale(organizeInteraction, pressedScale = 0.98f),
            ) {
                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.today_ai_organize), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun AiSuggestionCard(overdueTitle: String, nav: AppNavigator, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val prompt = stringResource(R.string.today_suggestion_prompt, overdueTitle)
    Card(
        modifier = modifier.fillMaxWidth(),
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
            val actionInteraction = remember { MutableInteractionSource() }
            TextButton(onClick = { nav.openAi(prompt) }, interactionSource = actionInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(actionInteraction)) {
                Text(stringResource(R.string.today_suggestion_action))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Outlined.Close,
                    stringResource(R.string.today100_suggestion_dismiss),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

/** One of the two gentle AI modes in the hero: «día flojo» and «estoy saturado». */
@Composable
private fun AiModeButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconContainer: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.heightIn(min = 64.dp).pressScale(interaction, pressedScale = 0.98f)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $subtitle" },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(iconContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The chosen Pomodoro companion reacting to the real day (pose + message from
 * [DayCompanionState]), with the honest «¿cuánto me queda hoy?» estimate under
 * it. The pose is static in the list (no animation clock, no drag stealing the
 * scroll); the mood itself is the reaction. Tapping the AI button asks the AI
 * to fine-tune the estimate through the usual prefill flow.
 */
@Composable
private fun CompanionCard(
    state: DayCompanionState,
    estimate: RemainingEstimate,
    character: FocusCharacter,
    dayProgress: Float,
    nav: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val mood = when (state) {
        DayCompanionState.CLEAR, DayCompanionState.STARTING -> TomatoMood.Idle
        DayCompanionState.ON_TRACK, DayCompanionState.ALMOST -> TomatoMood.Focusing
        DayCompanionState.DONE -> TomatoMood.Completed
        DayCompanionState.OVERLOADED -> TomatoMood.Break
    }
    val message = stringResource(
        when (state) {
            DayCompanionState.CLEAR -> R.string.pal105_clear
            DayCompanionState.STARTING -> R.string.pal105_starting
            DayCompanionState.ON_TRACK -> R.string.pal105_on_track
            DayCompanionState.ALMOST -> R.string.pal105_almost
            DayCompanionState.DONE -> R.string.pal105_done
            DayCompanionState.OVERLOADED -> R.string.pal105_overloaded
        },
    )
    val leftPrompt = stringResource(R.string.day105_left_prompt)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalAnimationsEnabled provides false) {
                    FocusMascot(
                        character = character,
                        mood = mood,
                        progress = dayProgress,
                        modifier = Modifier.size(72.dp),
                        interactive = false,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.pal105_title, stringResource(character.nameRes)),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Schedule, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.day105_left_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (estimate.pendingCount == 0) {
                        Text(
                            stringResource(R.string.day105_left_clear),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val parts = buildList {
                            add(resources.getQuantityString(
                                R.plurals.day105_left_tasks, estimate.pendingCount, estimate.pendingCount,
                            ))
                            if (estimate.lateCount > 0) {
                                add(resources.getQuantityString(
                                    R.plurals.day105_left_late, estimate.lateCount, estimate.lateCount,
                                ))
                            }
                        }
                        Text(
                            parts.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (estimate.knownMinutes > 0 && estimate.finishAt != null) {
                            val duration = durationLabel(resources, estimate.knownMinutes)
                            val finish = Formatters.time(context, estimate.finishAt)
                            val line = if (estimate.isComplete) {
                                stringResource(R.string.day105_left_estimate, duration, finish)
                            } else {
                                stringResource(R.string.day105_left_at_least, duration, finish)
                            }
                            Text(
                                if (estimate.finishNextDay) {
                                    line + " · " + stringResource(R.string.day105_left_after_midnight)
                                } else line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (estimate.unknownCount > 0) {
                                Text(
                                    resources.getQuantityString(
                                        R.plurals.day105_left_unknown, estimate.unknownCount, estimate.unknownCount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Text(
                                stringResource(R.string.day105_left_no_durations),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (estimate.pendingCount > 0) {
                    val askInteraction = remember { MutableInteractionSource() }
                    TextButton(
                        onClick = { nav.openAi(leftPrompt) },
                        interactionSource = askInteraction,
                        modifier = Modifier.heightIn(min = 48.dp).pressScale(askInteraction),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.day105_left_ask_ai), maxLines = 2)
                    }
                }
            }
        }
    }
}

private fun durationLabel(resources: android.content.res.Resources, minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 && rest > 0 -> resources.getString(R.string.editor_duration_hours_minutes, hours, rest)
        hours > 0 -> resources.getString(R.string.editor_duration_hours, hours)
        else -> resources.getString(R.string.editor_duration_minutes, rest)
    }
}

/**
 * The user's own goals from onboarding, as a quiet band, with the real week
 * underneath: seven day segments up to today and the points bar vs the weekly
 * goal. Goals are free text, so no per-goal percentage is invented; the note
 * under the bar says exactly what the bar tracks. Hidden when there are no
 * goals, and the week part waits for real points instead of flashing a zero.
 */
@Composable
private fun GoalsBand(goals: List<String>, week: WeekProgress?, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Flag, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.today100_goals_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            goals.take(3).forEach { goal ->
                Text(
                    goal,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (week != null) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.goal105_week_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.goal105_week_day, week.dayOfWeekIndex),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (index in 0 until 7) {
                        Box(
                            Modifier.weight(1f).height(8.dp).clip(CircleShape)
                                .background(
                                    if (index < week.dayOfWeekIndex) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                ),
                        )
                    }
                }
                val pointsFraction = rememberAnimatedFraction(week.pointsFraction, label = "goalWeekPoints")
                LinearProgressIndicator(
                    progress = { pointsFraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {},
                )
                Text(
                    stringResource(R.string.goal105_week_points, week.weekPoints, week.weeklyGoal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    stringResource(
                        if (week.pointsFraction >= 1f) R.string.goal105_week_done else R.string.goal105_week_note,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Compra / Rutinas shortcuts with real pending counts, two columns like the prototype. */
@Composable
private fun ShortcutsRow(
    modifier: Modifier = Modifier,
    shoppingLeft: Int?,
    routinesLeft: Int,
    routinesToday: Int,
    onShopping: () -> Unit,
    onRoutines: () -> Unit,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ShortcutCard(
            icon = Icons.Outlined.ShoppingCart,
            title = stringResource(R.string.today100_shopping),
            subtitle = when {
                shoppingLeft == null -> ""
                shoppingLeft == 0 -> stringResource(R.string.today100_shopping_clear)
                else -> pluralStringResource(R.plurals.today100_shopping_left, shoppingLeft, shoppingLeft)
            },
            onClick = onShopping,
            modifier = Modifier.weight(1f),
        )
        ShortcutCard(
            icon = Icons.Outlined.Repeat,
            title = stringResource(R.string.nav_routines),
            subtitle = when {
                routinesToday == 0 -> stringResource(R.string.today100_routines_none)
                routinesLeft == 0 -> stringResource(R.string.today100_routines_done)
                else -> pluralStringResource(R.plurals.today100_routines_left, routinesLeft, routinesLeft)
            },
            onClick = onRoutines,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ShortcutCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction, pressedScale = 0.98f)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $subtitle" },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        onPostponeUnfinished = { vm.postponeUnfinished(row) },
        onMoveToToday = { vm.moveToToday(row) },
        streak = streak,
        subtasks = vm,
    )
}

@Composable
private fun TodayHeader(state: TodayState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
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
    // Animated ring (and its percentage, which reads the same value); instant when off.
    val progress = rememberAnimatedFraction(
        if (total == 0) 0f else state.completedToday.size.toFloat() / total, label = "progress",
    )
    Column(modifier.padding(horizontal = 4.dp).padding(top = 2.dp, bottom = 2.dp)) {
        Text(
            if (state.userName.isNotBlank()) "$greeting, ${state.userName}" else greeting,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            Formatters.longDate(state.date),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = MaterialTheme.shapes.large,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(48.dp),
                        strokeWidth = 5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.today100_your_day),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (state.remaining == 0) stringResource(R.string.today_summary_clear)
                        else resources.getQuantityString(R.plurals.today_summary_left, state.remaining, state.remaining),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val parts = buildList {
                        if (state.completedToday.isNotEmpty()) add(resources.getQuantityString(R.plurals.today_summary_done, state.completedToday.size, state.completedToday.size))
                        if (state.overdue.isNotEmpty()) add(resources.getQuantityString(R.plurals.agenda_overdue, state.overdue.size, state.overdue.size))
                        if (state.routinesLeft > 0) add(resources.getQuantityString(R.plurals.today_routines_left, state.routinesLeft, state.routinesLeft))
                    }
                    if (parts.isNotEmpty()) {
                        Text(
                            parts.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val next = state.overdue.firstOrNull() ?: state.dueToday.firstOrNull()
                    if (next != null) {
                        Text(
                            stringResource(
                                if (state.overdue.isNotEmpty()) R.string.today_urgent_overdue else R.string.today_next_up,
                                next.task.title,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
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
private fun RoutineChip(r: RoutineSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val streakText = pluralStringResource(R.plurals.streak_days, r.streak, r.streak)
    val fraction = rememberAnimatedFraction(
        if (r.total == 0) 0f else r.done.toFloat() / r.total, label = "routineProgress",
    )
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interaction,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.widthIn(min = 150.dp, max = 220.dp).pressScale(interaction, pressedScale = 0.98f)
            .semantics(mergeDescendants = true) {
            contentDescription = "${r.name}, ${r.done} / ${r.total}" + if (r.streak >= 2) ", $streakText" else ""
        },
    ) {
        Column(Modifier.padding(12.dp)) {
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
private fun ReminderRow(row: TaskRow, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val at = row.task.nextReminderAt ?: return
    val time = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault())
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerLow).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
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
private fun GamificationCard(points: com.horivya.app.data.repo.GamificationSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // One compact row (star, total, weekly goal) plus a thin bar; the detail lives
    // in Progreso. Never a tall card the FAB can sit on top of.
    val interaction = remember { MutableInteractionSource() }
    val weekFraction = rememberAnimatedFraction(
        (points.weekPoints.toFloat() / points.weeklyGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "weekGoal",
    )
    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f)
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Star, null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.gamification_points, points.totalPoints),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        stringResource(R.string.gamification_title),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    stringResource(R.string.gamification_week_goal_progress, points.weekPoints, points.weeklyGoal),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            LinearProgressIndicator(
                progress = { weekFraction },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun NoticeCard(text: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.NotificationsOff, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.weight(1f))
            val actionInteraction = remember { MutableInteractionSource() }
            TextButton(
                onClick = onAction,
                interactionSource = actionInteraction,
                modifier = Modifier.heightIn(min = 48.dp).pressScale(actionInteraction),
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onTertiaryContainer),
            ) { Text(action, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
        }
    }
}
