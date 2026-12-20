package com.horivya.app.ui.focus

import com.horivya.app.ui.common.HorivyaLeafShape

import com.horivya.app.ui.common.HorivyaGlyphs

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.R
import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.prefs.FocusCharacter
import com.horivya.app.domain.LogicalDay
import com.horivya.app.focus.FocusInterruptionController
import com.horivya.app.focus.GuidedBreak
import com.horivya.app.focus.GuidedStretch
import com.horivya.app.focus.FocusOptions
import com.horivya.app.focus.FocusPhase
import com.horivya.app.focus.FocusPrefs
import com.horivya.app.focus.FocusRestore
import com.horivya.app.focus.FocusHistoryEntry
import com.horivya.app.focus.FocusState
import com.horivya.app.focus.FocusStats
import com.horivya.app.focus.FocusStatsMath
import com.horivya.app.reminders.Notifications
import com.horivya.app.ui.common.AiQuickActions
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.LocalSnackbarHost
import com.horivya.app.ui.common.currentLocale
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.showMessage
import com.horivya.app.ui.navigation.AppNavigator
import com.horivya.app.ui.settings.SettingsScaffold
import com.horivya.app.ui.settings.TextFieldDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** A work session that ended on time; completing its task afterwards is offered, never forced. */
data class FinishedSession(
    val sessionId: Long,
    val minutes: Int,
    val taskId: Long?,
    val taskTitle: String,
    val taskCompleted: Boolean = false,
    val pointsEarned: Boolean = false,
)

data class FocusOverview(
    val stats: FocusStats = FocusStats(),
    val streakDays: Int = 0,
    val last7Minutes: List<Long> = List(7) { 0L },
    val last7Days: List<LocalDate> = emptyList(),
)

data class FocusHistoryItem(val session: FocusSessionEntity, val taskTitle: String?)

/** A pending task that can be linked to a focus session. */
data class LinkedTask(val id: Long, val title: String, val completed: Boolean, val estimatedMinutes: Int?)

class FocusViewModel(private val c: AppContainer, private val taskId: Long) : ViewModel() {
    val state: StateFlow<FocusState> = c.focus.state
    val focusPrefs: StateFlow<FocusPrefs> = c.focus.focusPrefs
    val defaultMinutes = c.settings.settings.map { it.focusMinutes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val animationsEnabled = c.settings.settings.map { it.animationsEnabled }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    /** The Pomodoro companion chosen in Settings (only there); Focus just shows it. */
    val focusCharacter: StateFlow<FocusCharacter> = c.settings.settings.map { it.focusCharacter }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusCharacter.TOMI)

    val linkedTask: StateFlow<LinkedTask?> = (if (taskId > 0) c.tasks.observeRow(taskId) else emptyFlow())
        .map { row -> row?.task?.takeIf { it.deletedAt == null }?.let { LinkedTask(it.id, it.title, it.isCompleted, it.estimatedMinutes) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Real pending tasks for the optional link selector. */
    val pendingTasks: StateFlow<List<LinkedTask>?> = c.tasks.observeOpenRows()
        .map { rows -> rows.take(60).map { LinkedTask(it.task.id, it.task.title, it.task.isCompleted, it.task.estimatedMinutes) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Recent sessions, without the one that is still running. */
    val history: StateFlow<List<FocusHistoryItem>?> = combine(
        c.focusRepository.observeRecent(20),
        state.map { if (it.isActive) it.sessionId else 0L }.distinctUntilChanged(),
    ) { sessions, activeId ->
        val titles = sessions.mapNotNull { it.taskId }.distinct().associateWith { c.tasks.get(it)?.title }
        sessions.filter { it.id != activeId && (it.focusedSeconds > 0 || it.completed) }
            .map { FocusHistoryItem(it, it.taskId?.let { id -> titles[id] }) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Real today/week totals, streak and last-7-days bars from every stored session. */
    val overview: StateFlow<FocusOverview> = c.focusRepository.observeAllSessions().map { sessions ->
        val zone = ZoneId.systemDefault()
        val today = LogicalDay.today()
        val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val entries = sessions.map { FocusHistoryEntry(it.startedAt, it.focusedSeconds, it.completed) }
        val stats = FocusStatsMath.compute(
            entries,
            LogicalDay.startMillis(today, zone),
            LogicalDay.startMillis(weekStart, zone),
        )
        val daysWithFocus = sessions.filter { it.focusedSeconds > 0 }
            .map { LogicalDay.dateAt(Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDateTime()) }
            .toSet()
        var streak = 0
        var cursor = if (today in daysWithFocus) today else today.minusDays(1)
        while (cursor in daysWithFocus) { streak++; cursor = cursor.minusDays(1) }
        val last7Days = (6 downTo 0).map { today.minusDays(it.toLong()) }
        val last7 = last7Days.map { day ->
            sessions.filter {
                it.focusedSeconds > 0 &&
                    LogicalDay.dateAt(Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDateTime()) == day
            }.sumOf { it.focusedSeconds } / 60
        }
        FocusOverview(stats, streak, last7, last7Days)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusOverview())

    private val completedSession = MutableStateFlow<Long?>(null)
    val finished: StateFlow<FinishedSession?> = combine(state, completedSession) { s, doneId ->
        s.lastFinished?.let {
            FinishedSession(it.sessionId, it.minutes, it.taskId, it.taskTitle, taskCompleted = doneId == it.sessionId, pointsEarned = it.pointsEarned)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // A phase whose end passed while the process was dead (or its alarm was missed) closes now.
        if (FocusRestore.isDue(state.value.endsAt, System.currentTimeMillis())) {
            c.appScope.launch { c.focus.onTimerAlarm() }
        }
    }

    fun start(minutes: Int, task: LinkedTask?, options: FocusOptions = FocusOptions()) {
        val linked = task?.takeIf { !it.completed }
        c.appScope.launch { c.focus.start(minutes, linked?.id, linked?.title.orEmpty(), options) }
    }

    fun startPending() = c.appScope.launch { c.focus.startPending() }
    fun skipPhase() = c.appScope.launch { c.focus.skipPhase() }
    fun pause() = c.focus.pause()
    fun resume() = c.focus.resume()
    fun stop() = c.appScope.launch { c.focus.stop(completed = false) }
    fun updatePrefs(prefs: FocusPrefs) = c.focus.updatePrefs(prefs)

    /** Called every second while the screen is visible; closes the phase when its time is up. */
    fun finishIfDue(now: Long) {
        if (FocusRestore.isDue(state.value.endsAt, now)) {
            c.appScope.launch { c.focus.onTimerAlarm() }
        }
    }

    fun completeTask(onDone: (String) -> Unit) {
        val f = finished.value ?: return
        val id = f.taskId ?: return
        c.appScope.launch {
            val undo = c.tasks.complete(id)
            completedSession.value = f.sessionId
            c.focus.clearTaskLink()
            if (undo != null) onDone(f.taskTitle)
        }
    }

    /**
     * "No, seguir mañana": the Pomodoro ended without finishing the linked task, so it moves to
     * tomorrow marked unfinished, with the focused minutes recorded. Points were already decided
     * by the session itself; postponing awards nothing extra.
     */
    fun postponeTask(onDone: (String) -> Unit) {
        val f = finished.value ?: return
        val id = f.taskId ?: return
        c.appScope.launch {
            val undo = c.tasks.postponeUnfinished(id, focusedMinutes = f.minutes)
            completedSession.value = f.sessionId
            c.focus.clearTaskLink()
            c.focus.clearLastFinished()
            if (undo != null) onDone(f.taskTitle)
        }
    }

    /** Same from a paused session: stop it (recording the real focused minutes) and postpone. */
    fun postponePausedTask(onDone: (String) -> Unit) {
        val s = state.value
        val id = s.taskId ?: return
        val focusedMinutes = ((s.plannedMinutes * 60_000L - s.remainingMs(System.currentTimeMillis())) / 60_000L)
            .toInt().coerceIn(0, s.plannedMinutes)
        c.appScope.launch {
            c.focus.stop(completed = false)
            val undo = c.tasks.postponeUnfinished(id, focusedMinutes = focusedMinutes)
            if (undo != null) onDone(s.taskTitle)
        }
    }

    fun dismissFinished() = c.focus.clearLastFinished()
}

private val PRESETS = listOf(10, 25, 50)

@Composable
fun FocusScreen(nav: AppNavigator, taskId: Long) {
    val vm = horivyaViewModel(key = "focus-$taskId") { c, _ -> FocusViewModel(c, taskId) }
    val focus by vm.state.collectAsStateWithLifecycle()
    val prefs by vm.focusPrefs.collectAsStateWithLifecycle()
    val defaultMinutes by vm.defaultMinutes.collectAsStateWithLifecycle()
    val animationsEnabled by vm.animationsEnabled.collectAsStateWithLifecycle()
    val character by vm.focusCharacter.collectAsStateWithLifecycle()
    val linked by vm.linkedTask.collectAsStateWithLifecycle()
    val pendingTasks by vm.pendingTasks.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val finished by vm.finished.collectAsStateWithLifecycle()
    val overview by vm.overview.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()

    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    var customDialog by rememberSaveable { mutableStateOf(false) }
    var startDialog by rememberSaveable { mutableStateOf(false) }
    var taskDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTaskId by rememberSaveable { mutableLongStateOf(taskId) }
    var silenceSounds by rememberSaveable { mutableStateOf(false) }
    var muteVibration by rememberSaveable { mutableStateOf(false) }
    var doNotDisturb by rememberSaveable { mutableStateOf(false) }
    var immersive by rememberSaveable { mutableStateOf(false) }
    var configExpanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = immersive) { immersive = false }
    DisposableEffect(immersive, context) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (immersive) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (immersive) {
                controller?.show(WindowInsetsCompat.Type.systemBars())
                controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            }
        }
    }

    val selectedTask = pendingTasks?.firstOrNull { it.id == selectedTaskId }
        ?: linked?.takeIf { it.id == selectedTaskId && !it.completed }
    val minutes = chosen ?: selectedTask?.estimatedMinutes?.takeIf { it in 1..180 } ?: defaultMinutes ?: 25
    val idle = !focus.isActive && !focus.hasPending

    // Optional: keep the screen awake only while this screen is showing.
    DisposableEffect(prefs.keepScreenOn, immersive, context) {
        val window = context.findActivity()?.window
        if (prefs.keepScreenOn || immersive) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    var canNotify by remember { mutableStateOf(Notifications.canPost(context)) }
    LifecycleResumeEffect(Unit) {
        canNotify = Notifications.canPost(context)
        onPauseOrDispose { }
    }

    // Tick once per second, only while the screen is in the foreground.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(focus.endsAt, lifecycleOwner) {
        val ends = focus.endsAt
        now = System.currentTimeMillis()
        if (ends == null) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = System.currentTimeMillis()
                vm.finishIfDue(now)
                val left = ends - now
                delay(if (left <= 0) 1_000 else (left % 1_000).let { if (it < 20) it + 1_000 else it })
            }
        }
    }

    val totalMs = (if (focus.isActive || focus.hasPending) focus.plannedMinutes else minutes) * 60_000L
    val remainingMs = if (focus.isActive || focus.hasPending) focus.remainingMs(now) else totalMs
    val fraction = if (totalMs > 0) remainingMs.toFloat() / totalMs else 0f
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (focus.isRunning && animationsEnabled) tween(1_000, easing = LinearEasing) else snap(),
        label = "focusRing",
    )
    val phase = if (idle) FocusPhase.WORK else focus.phase
    val cycleTotal = if (idle) prefs.cyclesBeforeLongBreak else focus.plan.cyclesBeforeLongBreak
    val cycle = if (idle) 1 else focus.cycle

    val mood = when {
        focus.isPaused -> TomatoMood.Paused
        focus.hasPending -> TomatoMood.Completed
        focus.isRunning && phase != FocusPhase.WORK -> TomatoMood.Break
        focus.isRunning -> TomatoMood.Focusing
        else -> TomatoMood.Idle
    }
    val moment = when {
        focus.isPaused -> MascotMoment.Paused
        focus.hasPending -> MascotMoment.Pending
        focus.isRunning && phase != FocusPhase.WORK -> MascotMoment.Break
        focus.isRunning && fraction <= 0.2f -> MascotMoment.FocusEnd
        focus.isRunning && fraction <= 0.55f -> MascotMoment.FocusHalf
        focus.isRunning -> MascotMoment.Focus
        else -> MascotMoment.Idle
    }
    val mascotMessage = stringResource(mascotMessageRes(character, moment))
    val taskTitle = if (focus.isActive || focus.hasPending) focus.taskTitle else selectedTask?.title.orEmpty()

    val focusContent: @Composable (PaddingValues) -> Unit = { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp,
                start = 16.dp, end = 16.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Hero(
                    fraction = animated,
                    time = formatRemaining(remainingMs),
                    phase = phase,
                    status = stringResource(
                        when {
                            focus.isPaused -> R.string.focus_status_paused
                            focus.hasPending -> R.string.f101_status_pending
                            focus.isRunning && phase != FocusPhase.WORK -> R.string.f101_status_break
                            focus.isRunning -> R.string.focus_status_running
                            else -> R.string.focus_status_ready
                        },
                    ),
                    cycle = cycle,
                    cycleTotal = cycleTotal,
                    mood = mood,
                    character = character,
                    message = mascotMessage,
                    immersive = immersive,
                    onToggleImmersive = { immersive = !immersive },
                    accessibleTime = pluralStringResource(
                        R.plurals.focus_minutes_left,
                        ((remainingMs + 59_999) / 60_000).toInt(),
                        ((remainingMs + 59_999) / 60_000).toInt(),
                    ),
                )
            }
            item {
                TaskCard(
                    title = taskTitle,
                    canChange = idle,
                    onChange = { taskDialog = true },
                )
            }
            if (idle && !immersive) {
                item {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.pom102_choose_length),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PRESETS.forEach { m ->
                                PresetCard(
                                    minutes = m,
                                    caption = stringResource(
                                        when (m) {
                                            10 -> R.string.pom102_preset_short
                                            25 -> R.string.pom102_preset_classic
                                            else -> R.string.pom102_preset_deep
                                        },
                                    ),
                                    selected = minutes == m,
                                    modifier = Modifier.weight(1f),
                                ) { chosen = m }
                            }
                            PresetCard(
                                minutes = if (minutes in PRESETS) null else minutes,
                                caption = stringResource(R.string.pom102_preset_yours),
                                selected = minutes !in PRESETS,
                                modifier = Modifier.weight(1f),
                            ) { customDialog = true }
                        }
                        Text(
                            stringResource(
                                if (cycle % prefs.cyclesBeforeLongBreak == 0) R.string.pom102_next_long_break
                                else R.string.pom102_next_break,
                                if (cycle % prefs.cyclesBeforeLongBreak == 0) prefs.longBreakMinutes
                                else prefs.shortBreakMinutes,
                            ) + " · " + stringResource(R.string.f101_points_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 10.dp),
                        )
                    }
                }
            }
            if (focus.hasPending) {
                item {
                    Text(
                        if (focus.pendingPhase == FocusPhase.WORK) {
                            stringResource(R.string.f101_pending_work, focus.plannedMinutes)
                        } else {
                            stringResource(R.string.f101_pending_break, focus.plannedMinutes)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item {
                Controls(
                    focus = focus,
                    onStart = { startDialog = true },
                    onPause = vm::pause,
                    onResume = vm::resume,
                    onSkip = vm::skipPhase,
                    onStop = vm::stop,
                    onStartPending = vm::startPending,
                )
            }
            if (phase != FocusPhase.WORK && (focus.isActive || focus.hasPending)) {
                item {
                    GuidedBreakCard(
                        prefs = prefs,
                        remainingMs = remainingMs,
                        plannedMinutes = focus.plannedMinutes,
                        running = focus.isRunning,
                        animationsEnabled = animationsEnabled,
                        onChange = vm::updatePrefs,
                    )
                }
            }
            if (focus.isRunning && phase == FocusPhase.WORK && prefs.smartDnd) {
                item {
                    Text(
                        stringResource(R.string.c105_smart_dnd_active),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (focus.isPaused && focus.taskId != null && focus.phase == FocusPhase.WORK) {
                item {
                    FilledTonalButton(
                        onClick = {
                            vm.postponePausedTask { title ->
                                scope.showMessage(snackbar, resources.getString(R.string.unfinished_focus_snack, title))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.unfinished_focus_paused_action)) }
                }
            }
            finished?.let { f ->
                item {
                    FinishedCard(
                        session = f,
                        onCompleteTask = {
                            vm.completeTask { title ->
                                scope.showMessage(snackbar, resources.getString(R.string.snack_completed, title))
                            }
                        },
                        onPostponeTask = {
                            vm.postponeTask { title ->
                                scope.showMessage(snackbar, resources.getString(R.string.unfinished_focus_snack, title))
                            }
                        },
                        onDismiss = vm::dismissFinished,
                    )
                }
            }
            if (!immersive) {
                if (idle) {
                    item {
                        AiQuickActions(
                            actions = listOf(
                                R.string.ai_action_focus to R.string.ai_action_focus_prompt,
                                R.string.ai104_chip_focus_pick to R.string.ai104_chip_focus_pick_prompt,
                            ),
                            onAsk = { nav.openAi(it) },
                        )
                    }
                }
                item {
                    ConfigCard(
                        prefs = prefs,
                        expanded = configExpanded,
                        onToggle = { configExpanded = !configExpanded },
                        onChange = vm::updatePrefs,
                    )
                }
                item { StatsCard(overview) }
                if (!canNotify) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                HorivyaGlyphs.Outlined.NotificationsOff, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                stringResource(R.string.focus_no_notifications),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp).weight(1f),
                            )
                            TextButton(onClick = nav::openSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.nav_settings))
                            }
                        }
                    }
                }
                item {
                    Text(
                        stringResource(R.string.focus_history),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp),
                    )
                }
                val items = history.orEmpty()
                if (history != null && items.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.focus_history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        )
                    }
                }
                items(items.take(10), key = { it.session.id }) { HistoryRow(it) }
            }
        }
    }
    if (immersive) {
        focusContent(PaddingValues(top = 16.dp))
    } else {
        SettingsScaffold(title = stringResource(R.string.focus_title), onBack = nav::back, content = focusContent)
    }

    if (customDialog) {
        TextFieldDialog(
            title = stringResource(R.string.focus_custom_title),
            initial = minutes.toString(),
            label = stringResource(R.string.focus_custom_label),
            maxLength = 3,
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            validate = { text ->
                val n = text.trim().toIntOrNull()
                if (n == null || n !in 1..180) resources.getString(R.string.focus_custom_error) else null
            },
            onConfirm = { chosen = it.trim().toInt() },
            onDismiss = { customDialog = false },
        )
    }

    if (taskDialog) {
        AlertDialog(
            onDismissRequest = { taskDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.f101_choose_task)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    item {
                        TaskChoiceRow(
                            title = stringResource(R.string.f101_no_task),
                            selected = selectedTaskId <= 0L,
                        ) {
                            selectedTaskId = 0L
                            taskDialog = false
                        }
                    }
                    val tasks = pendingTasks.orEmpty()
                    if (pendingTasks != null && tasks.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.f101_no_pending_tasks),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                    items(tasks, key = { it.id }) { task ->
                        TaskChoiceRow(title = task.title, selected = selectedTaskId == task.id) {
                            selectedTaskId = task.id
                            taskDialog = false
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { taskDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (startDialog) {
        val interruption = remember(context) { FocusInterruptionController(context) }
        AlertDialog(
            onDismissRequest = { startDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.focus_options_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.focus_options_text))
                    FocusOptionRow(stringResource(R.string.focus_silence_sounds), silenceSounds) { silenceSounds = it }
                    FocusOptionRow(stringResource(R.string.focus_mute_vibration), muteVibration) { muteVibration = it }
                    FocusOptionRow(stringResource(R.string.focus_do_not_disturb), doNotDisturb) { doNotDisturb = it }
                    if (doNotDisturb && !interruption.canUseDoNotDisturb()) {
                        TextButton(onClick = interruption::openDoNotDisturbSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.focus_grant_dnd))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        startDialog = false
                        vm.start(minutes, selectedTask, FocusOptions(silenceSounds, muteVibration, doNotDisturb))
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.focus_start)) }
            },
            dismissButton = {
                TextButton(onClick = { startDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return ctx as? Activity
}

@Composable
private fun Hero(
    fraction: Float,
    time: String,
    phase: FocusPhase,
    status: String,
    cycle: Int,
    cycleTotal: Int,
    mood: TomatoMood,
    character: FocusCharacter,
    message: String,
    immersive: Boolean,
    onToggleImmersive: () -> Unit,
    accessibleTime: String,
) {
    val locale = currentLocale()
    val isBreak = phase != FocusPhase.WORK
    val progress = if (isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val phaseLabel = stringResource(
        when (phase) {
            FocusPhase.WORK -> R.string.f101_phase_work
            FocusPhase.SHORT_BREAK -> R.string.f101_phase_short_break
            FocusPhase.LONG_BREAK -> R.string.f101_phase_long_break
        },
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        phaseLabel.uppercase(locale),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                // Session dots: filled = this set's work sessions already reached.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = "$cycle / $cycleTotal"
                    },
                ) {
                    repeat(cycleTotal.coerceIn(1, 12)) { index ->
                        Box(
                            Modifier.size(if (index + 1 == cycle) 12.dp else 9.dp)
                                .background(if (index + 1 <= cycle) progress else track, CircleShape),
                        )
                    }
                }
                IconButton(onClick = onToggleImmersive, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (immersive) HorivyaGlyphs.Outlined.FullscreenExit else HorivyaGlyphs.Outlined.Fullscreen,
                        contentDescription = stringResource(
                            if (immersive) R.string.pom102_exit_immersive else R.string.pom102_immersive,
                        ),
                    )
                }
            }
            Box(
                Modifier.size(if (immersive) 360.dp else 336.dp)
                    .clearAndSetSemantics {
                        contentDescription = "$phaseLabel, $status, $accessibleTime"
                        liveRegion = LiveRegionMode.Polite
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 18.dp.toPx()
                    val inset = stroke / 2f + 8.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    drawCircle(progress.copy(alpha = 0.10f), radius = size.minDimension / 2f)
                    drawArc(
                        Color.Black.copy(alpha = 0.10f), 0f, 360f, useCenter = false,
                        topLeft = Offset(inset, inset + 6.dp.toPx()), size = arcSize, style = Stroke(stroke),
                    )
                    drawArc(track, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
                    val sweep = 360f * fraction.coerceIn(0f, 1f)
                    if (sweep > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(progress.copy(alpha = 0.7f), progress, progress.copy(alpha = 0.9f)),
                                center = Offset(size.width / 2f, size.height / 2f),
                            ),
                            startAngle = -90f, sweepAngle = sweep, useCenter = false,
                            topLeft = Offset(inset, inset), size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            Color.White.copy(alpha = 0.35f), -90f, sweep, useCenter = false,
                            topLeft = Offset(inset, inset - stroke * 0.30f), size = arcSize,
                            style = Stroke(stroke * 0.30f, cap = StrokeCap.Round),
                        )
                        val angle = Math.toRadians((-90f + sweep).toDouble())
                        val radius = arcSize.width / 2f
                        val knob = Offset(
                            size.width / 2f + (radius * cos(angle)).toFloat(),
                            size.height / 2f + (radius * sin(angle)).toFloat(),
                        )
                        drawCircle(Color.Black.copy(alpha = 0.15f), stroke * 0.72f, knob + Offset(0f, 3.dp.toPx()))
                        drawCircle(progress, stroke * 0.72f, knob)
                        drawCircle(Color.White.copy(alpha = 0.55f), stroke * 0.24f, knob + Offset(-3.dp.toPx(), -3.dp.toPx()))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FocusMascot(
                        character = character,
                        mood = mood,
                        progress = 1f - fraction,
                        modifier = Modifier.size(if (immersive) 196.dp else 178.dp),
                    )
                    Text(
                        time,
                        style = MaterialTheme.typography.displayLargeEmphasized.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 64.sp,
                        lineHeight = 64.sp,
                    )
                    Text(
                        status,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Text(
                stringResource(R.string.f101_cycle, cycle, cycleTotal) + " · " +
                    stringResource(R.string.masc103_drag_hint, stringResource(character.nameRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** Where the session is, from the companion point of view (drives their line). */
private enum class MascotMoment { Idle, Focus, FocusHalf, FocusEnd, Break, Paused, Pending }

/** Each companion has their own voice for every moment of the session. */
private fun mascotMessageRes(character: FocusCharacter, moment: MascotMoment): Int =
    when (character) {
        FocusCharacter.TOMI -> when (moment) {
            MascotMoment.Idle -> R.string.masc103_tomi_idle
            MascotMoment.Focus -> R.string.masc103_tomi_focus
            MascotMoment.FocusHalf -> R.string.masc103_tomi_focus_half
            MascotMoment.FocusEnd -> R.string.masc103_tomi_focus_end
            MascotMoment.Break -> R.string.masc103_tomi_break
            MascotMoment.Paused -> R.string.masc103_tomi_paused
            MascotMoment.Pending -> R.string.masc103_tomi_pending
        }
        FocusCharacter.NUBI -> when (moment) {
            MascotMoment.Idle -> R.string.masc103_nubi_idle
            MascotMoment.Focus -> R.string.masc103_nubi_focus
            MascotMoment.FocusHalf -> R.string.masc103_nubi_focus_half
            MascotMoment.FocusEnd -> R.string.masc103_nubi_focus_end
            MascotMoment.Break -> R.string.masc103_nubi_break
            MascotMoment.Paused -> R.string.masc103_nubi_paused
            MascotMoment.Pending -> R.string.masc103_nubi_pending
        }
        FocusCharacter.BUHO -> when (moment) {
            MascotMoment.Idle -> R.string.masc103_buho_idle
            MascotMoment.Focus -> R.string.masc103_buho_focus
            MascotMoment.FocusHalf -> R.string.masc103_buho_focus_half
            MascotMoment.FocusEnd -> R.string.masc103_buho_focus_end
            MascotMoment.Break -> R.string.masc103_buho_break
            MascotMoment.Paused -> R.string.masc103_buho_paused
            MascotMoment.Pending -> R.string.masc103_buho_pending
        }
        FocusCharacter.KOALA -> when (moment) {
            MascotMoment.Idle -> R.string.masc103_koala_idle
            MascotMoment.Focus -> R.string.masc103_koala_focus
            MascotMoment.FocusHalf -> R.string.masc103_koala_focus_half
            MascotMoment.FocusEnd -> R.string.masc103_koala_focus_end
            MascotMoment.Break -> R.string.masc103_koala_break
            MascotMoment.Paused -> R.string.masc103_koala_paused
            MascotMoment.Pending -> R.string.masc103_koala_pending
        }
        FocusCharacter.GATO -> when (moment) {
            MascotMoment.Idle -> R.string.masc103_gato_idle
            MascotMoment.Focus -> R.string.masc103_gato_focus
            MascotMoment.FocusHalf -> R.string.masc103_gato_focus_half
            MascotMoment.FocusEnd -> R.string.masc103_gato_focus_end
            MascotMoment.Break -> R.string.masc103_gato_break
            MascotMoment.Paused -> R.string.masc103_gato_paused
            MascotMoment.Pending -> R.string.masc103_gato_pending
        }
    }

@Composable
private fun TaskCard(title: String, canChange: Boolean, onChange: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().then(
            if (canChange) Modifier.clickable(onClick = onChange) else Modifier,
        ),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp).heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Icon(
                    HorivyaGlyphs.Outlined.TaskAlt, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(10.dp).size(24.dp),
                )
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(
                    stringResource(R.string.pom102_task_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    if (title.isEmpty()) stringResource(R.string.pom102_no_task_title) else title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (canChange) stringResource(R.string.pom102_tap_change)
                    else if (title.isEmpty()) stringResource(R.string.pom102_no_task_desc)
                    else stringResource(R.string.focus_on_task, title),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canChange) {
                Icon(
                    HorivyaGlyphs.Outlined.KeyboardArrowDown, contentDescription = stringResource(R.string.f101_change_task),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun PresetCard(minutes: Int?, caption: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.heightIn(min = 76.dp).clickable(onClick = onClick)
            .semantics { contentDescription = caption },
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                minutes?.toString() ?: "···",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(caption, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun Controls(
    focus: FocusState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onStartPending: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            focus.isRunning -> {
                Button(onClick = onPause, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                    Icon(HorivyaGlyphs.Outlined.Pause, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(stringResource(R.string.focus_pause), style = MaterialTheme.typography.titleLarge)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onSkip, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Icon(HorivyaGlyphs.Outlined.SkipNext, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.f101_skip))
                    }
                    OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Icon(HorivyaGlyphs.Outlined.Stop, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.f101_finish))
                    }
                }
            }
            focus.isPaused -> {
                Button(onClick = onResume, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                    Icon(HorivyaGlyphs.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(stringResource(R.string.focus_resume), style = MaterialTheme.typography.titleLarge)
                }
                OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Icon(HorivyaGlyphs.Outlined.Stop, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.f101_finish))
                }
            }
            focus.hasPending -> {
                Button(onClick = onStartPending, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                    Icon(
                        if (focus.pendingPhase == FocusPhase.WORK) HorivyaGlyphs.Outlined.PlayArrow else HorivyaGlyphs.Outlined.Spa,
                        contentDescription = null, modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        stringResource(
                            if (focus.pendingPhase == FocusPhase.WORK) R.string.f101_start_next_focus
                            else R.string.f101_start_break,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Icon(HorivyaGlyphs.Outlined.Stop, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.f101_finish))
                }
            }
            else -> Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp)) {
                Icon(HorivyaGlyphs.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(30.dp))
                Spacer(Modifier.size(10.dp))
                Text(stringResource(R.string.focus_start), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

/**
 * Guided break: a breathing circle (4 s in / 4 s out) and a rotating stretch
 * suggestion, plus the chain toggle for the next session. Purely derived from the
 * break timer, so leaving and returning keeps the rhythm. With animations off the
 * circle stays still and only the words guide.
 */
@Composable
private fun GuidedBreakCard(
    prefs: FocusPrefs,
    remainingMs: Long,
    plannedMinutes: Int,
    running: Boolean,
    animationsEnabled: Boolean,
    onChange: (FocusPrefs) -> Unit,
) {
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(running, animationsEnabled) {
        while (running && animationsEnabled) {
            tickMs = System.currentTimeMillis()
            delay(100)
        }
    }
    val elapsedMs = (plannedMinutes * 60_000L - remainingMs).coerceAtLeast(0)
    val liveElapsedMs = if (running && animationsEnabled) {
        // remainingMs ticks once a second; interpolate with the local clock for a smooth circle.
        elapsedMs + (tickMs % 1_000L)
    } else elapsedMs
    val elapsedSeconds = liveElapsedMs / 1_000L
    val breathingIn = GuidedBreak.breathingIn(elapsedSeconds)
    val progress = GuidedBreak.breathProgress(elapsedSeconds, liveElapsedMs % 1_000L)
    val scale = if (!animationsEnabled) 0.8f
    else if (breathingIn) 0.55f + 0.45f * progress else 1f - 0.45f * progress
    val stretch = GuidedBreak.stretchAt(elapsedSeconds)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.c105_guided_break_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            if (prefs.guidedBreak) {
                Box(
                    Modifier.size(150.dp).padding(top = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size((150 * scale).dp).background(
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                            HorivyaLeafShape,
                        ),
                    )
                    Box(
                        Modifier.size((96 * scale).dp).background(
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                            CircleShape,
                        ),
                    )
                    Text(
                        stringResource(if (breathingIn) R.string.c105_breathe_in else R.string.c105_breathe_out),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Text(
                    stringResource(R.string.c105_breathe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    stringResource(
                        when (stretch) {
                            GuidedStretch.NECK -> R.string.c105_stretch_neck
                            GuidedStretch.SHOULDERS -> R.string.c105_stretch_shoulders
                            GuidedStretch.BACK -> R.string.c105_stretch_back
                            GuidedStretch.EYES -> R.string.c105_stretch_eyes
                            GuidedStretch.WRISTS -> R.string.c105_stretch_wrists
                            GuidedStretch.WATER -> R.string.c105_stretch_water
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Text(
                stringResource(
                    if (prefs.autoAdvance) R.string.c105_chain_on_note else R.string.c105_chain_off_note,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp),
            )
            SwitchRow(
                label = stringResource(R.string.c105_chain_title),
                description = null,
                checked = prefs.autoAdvance,
            ) { onChange(prefs.copy(autoAdvance = it)) }
        }
    }
}

@Composable
private fun StatsCard(overview: FocusOverview) {
    val locale = currentLocale()
    val stats = overview.stats
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.pom102_stats_title), style = MaterialTheme.typography.titleMedium)
            if (stats.total.minutes == 0L) {
                Text(
                    stringResource(R.string.pom102_stats_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatValue(
                        stringResource(R.string.pom102_today),
                        pluralStringResource(R.plurals.pom102_minutes_value, stats.today.minutes.toInt(), stats.today.minutes.toInt()),
                        pluralStringResource(R.plurals.pom102_sessions_value, stats.today.sessions, stats.today.sessions),
                    )
                    StatValue(
                        stringResource(R.string.pom102_week),
                        pluralStringResource(R.plurals.pom102_minutes_value, stats.week.minutes.toInt(), stats.week.minutes.toInt()),
                        pluralStringResource(R.plurals.pom102_sessions_value, stats.week.sessions, stats.week.sessions),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                HorivyaGlyphs.Outlined.LocalFireDepartment, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp),
                            )
                            Text(
                                pluralStringResource(R.plurals.pom102_streak_value, overview.streakDays, overview.streakDays),
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            stringResource(R.string.pom102_streak),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    stringResource(R.string.pom102_last7),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
                )
                val max = overview.last7Minutes.maxOrNull()?.coerceAtLeast(1) ?: 1
                Row(
                    Modifier.fillMaxWidth().height(84.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    overview.last7Minutes.forEachIndexed { index, minutes ->
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Text(
                                if (minutes > 0) minutes.toString() else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                Modifier.width(22.dp)
                                    .height((10 + 44 * minutes.toFloat() / max).dp)
                                    .background(
                                        if (index == 6) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.shapes.small,
                                    ),
                            )
                            Text(
                                overview.last7Days.getOrNull(index)?.dayOfWeek
                                    ?.getDisplayName(JavaTextStyle.NARROW, locale).orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatValue(label: String, value: String, caption: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TaskChoiceRow(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
        )
    }
}

@Composable
private fun ConfigCard(prefs: FocusPrefs, expanded: Boolean, onToggle: () -> Unit, onChange: (FocusPrefs) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onToggle)
                    .semantics { contentDescription = if (expanded) "collapse" else "expand" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HorivyaGlyphs.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(stringResource(R.string.f101_config_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            R.string.pom102_config_summary,
                            prefs.cyclesBeforeLongBreak, prefs.shortBreakMinutes, prefs.longBreakMinutes,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) HorivyaGlyphs.Outlined.KeyboardArrowUp else HorivyaGlyphs.Outlined.KeyboardArrowDown,
                    contentDescription = stringResource(if (expanded) R.string.pom102_collapse else R.string.pom102_expand),
                )
            }
            AnimatedVisibility(visible = expanded) {
            Column {
            StepperRow(
                label = stringResource(R.string.f101_short_break_label),
                value = prefs.shortBreakMinutes,
                valueText = pluralStringResource(R.plurals.focus_preset, prefs.shortBreakMinutes, prefs.shortBreakMinutes),
                range = 1..60,
            ) { onChange(prefs.copy(shortBreakMinutes = it)) }
            StepperRow(
                label = stringResource(R.string.f101_long_break_label),
                value = prefs.longBreakMinutes,
                valueText = pluralStringResource(R.plurals.focus_preset, prefs.longBreakMinutes, prefs.longBreakMinutes),
                range = 1..90,
            ) { onChange(prefs.copy(longBreakMinutes = it)) }
            StepperRow(
                label = stringResource(R.string.f101_cycles_label),
                value = prefs.cyclesBeforeLongBreak,
                valueText = prefs.cyclesBeforeLongBreak.toString(),
                range = 1..12,
            ) { onChange(prefs.copy(cyclesBeforeLongBreak = it)) }
            SwitchRow(
                label = stringResource(R.string.c105_chain_title),
                description = stringResource(R.string.c105_chain_desc),
                checked = prefs.autoAdvance,
            ) { onChange(prefs.copy(autoAdvance = it)) }
            SwitchRow(
                label = stringResource(R.string.c105_guided_break_title),
                description = stringResource(R.string.c105_guided_break_desc),
                checked = prefs.guidedBreak,
            ) { onChange(prefs.copy(guidedBreak = it)) }
            SwitchRow(
                label = stringResource(R.string.c105_smart_dnd_title),
                description = stringResource(R.string.c105_smart_dnd_desc),
                checked = prefs.smartDnd,
            ) { onChange(prefs.copy(smartDnd = it)) }
            if (prefs.smartDnd) {
                val context = LocalContext.current
                val interruption = remember(context) { FocusInterruptionController(context) }
                if (!interruption.canUseDoNotDisturb()) {
                    Text(
                        stringResource(R.string.c105_smart_dnd_no_access),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    TextButton(
                        onClick = interruption::openDoNotDisturbSettings,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.c105_smart_dnd_grant)) }
                }
            }
            SwitchRow(stringResource(R.string.f101_alert_sound), null, prefs.alertSound) {
                onChange(prefs.copy(alertSound = it))
            }
            SwitchRow(stringResource(R.string.f101_alert_vibration), null, prefs.alertVibration) {
                onChange(prefs.copy(alertVibration = it))
            }
            SwitchRow(stringResource(R.string.f101_keep_screen), null, prefs.keepScreenOn) {
                onChange(prefs.copy(keepScreenOn = it))
            }
            }
            }
        }
    }
}

@Composable
private fun StepperRow(label: String, value: Int, valueText: String, range: IntRange, onValue: (Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(
            onClick = { onValue((value - 1).coerceIn(range)) },
            enabled = value > range.first,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(HorivyaGlyphs.Outlined.Remove, contentDescription = stringResource(R.string.f101_decrease))
        }
        Text(
            valueText,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 64.dp),
        )
        IconButton(
            onClick = { onValue((value + 1).coerceIn(range)) },
            enabled = value < range.last,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(HorivyaGlyphs.Outlined.Add, contentDescription = stringResource(R.string.f101_increase))
        }
    }
}

@Composable
private fun SwitchRow(label: String, description: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun FocusOptionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onCheckedChange(!checked) },
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun FinishedCard(session: FinishedSession, onCompleteTask: () -> Unit, onPostponeTask: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(HorivyaGlyphs.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    stringResource(R.string.focus_done_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
            Text(
                if (session.taskTitle.isNotEmpty()) stringResource(R.string.focus_done_text_task, session.minutes, session.taskTitle)
                else stringResource(R.string.focus_done_text, session.minutes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (session.pointsEarned) {
                Text(
                    stringResource(R.string.f101_points_earned),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (session.taskId != null && !session.taskCompleted) {
                Text(
                    stringResource(R.string.unfinished_focus_question, session.taskTitle),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.unfinished_focus_not_now))
                }
                if (session.taskId != null && !session.taskCompleted) {
                    OutlinedButton(onClick = onPostponeTask, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.unfinished_focus_tomorrow))
                    }
                    Button(onClick = onCompleteTask, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.unfinished_focus_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: FocusHistoryItem) {
    val context = LocalContext.current
    val s = item.session
    val start = Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault())
    val focusedMinutes = (s.focusedSeconds / 60).toInt()
    val whenText = "${Formatters.relativeDay(context, start.toLocalDate(), LogicalDay.today())} ${Formatters.time(context, start.toLocalTime())}"
    val detail = if (s.completed) pluralStringResource(R.plurals.focus_history_completed, s.plannedMinutes, s.plannedMinutes)
    else stringResource(R.string.focus_history_stopped, focusedMinutes, s.plannedMinutes)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (s.completed) HorivyaGlyphs.Outlined.CheckCircle else HorivyaGlyphs.Outlined.Timer,
            contentDescription = null,
            tint = if (s.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(item.taskTitle ?: whenText, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (item.taskTitle != null) "$whenText · $detail" else detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
        }
    }
    }
}

/** "24:59", or "1:05:00" for sessions of an hour or more. Rounds up so the display never shows 0:00 early. */
private fun formatRemaining(ms: Long): String {
    val total = (ms.coerceAtLeast(0) + 999) / 1_000
    val h = total / 3_600
    val m = total % 3_600 / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
    else String.format(Locale.getDefault(), "%02d:%02d", m, s)
}
