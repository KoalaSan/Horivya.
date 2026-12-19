package com.horivya.app.ui.focus

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import com.horivya.app.domain.LogicalDay
import com.horivya.app.focus.FocusInterruptionController
import com.horivya.app.focus.FocusOptions
import com.horivya.app.focus.FocusPhase
import com.horivya.app.focus.FocusPrefs
import com.horivya.app.focus.FocusRestore
import com.horivya.app.focus.FocusState
import com.horivya.app.reminders.Notifications
import com.horivya.app.ui.common.AiQuickActions
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.LocalSnackbarHost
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
import java.time.ZoneId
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
    val linked by vm.linkedTask.collectAsStateWithLifecycle()
    val pendingTasks by vm.pendingTasks.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val finished by vm.finished.collectAsStateWithLifecycle()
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

    val selectedTask = pendingTasks?.firstOrNull { it.id == selectedTaskId }
        ?: linked?.takeIf { it.id == selectedTaskId && !it.completed }
    val minutes = chosen ?: selectedTask?.estimatedMinutes?.takeIf { it in 1..180 } ?: defaultMinutes ?: 25
    val idle = !focus.isActive && !focus.hasPending

    // Optional: keep the screen awake only while this screen is showing.
    DisposableEffect(prefs.keepScreenOn, context) {
        val window = context.findActivity()?.window
        if (prefs.keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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

    SettingsScaffold(title = stringResource(R.string.focus_title), onBack = nav::back) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp, start = 16.dp, end = 16.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                val title = if (focus.isActive || focus.hasPending) focus.taskTitle else selectedTask?.title.orEmpty()
                if (title.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.widthIn(max = 360.dp).padding(top = 4.dp),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                stringResource(R.string.focus_on_task, title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
            item {
                // Tomi, la mascota tomate de Horivya: su ánimo sigue la fase real.
                TomatoMascot(
                    mood = when {
                        focus.isPaused -> TomatoMood.Paused
                        focus.hasPending -> TomatoMood.Completed
                        focus.isRunning && phase != FocusPhase.WORK -> TomatoMood.Break
                        focus.isRunning -> TomatoMood.Focusing
                        else -> TomatoMood.Idle
                    },
                    modifier = Modifier.size(168.dp).padding(top = 8.dp),
                )
            }
            item {
                Ring(
                    fraction = animated,
                    time = formatRemaining(remainingMs),
                    phaseLabel = stringResource(
                        when (phase) {
                            FocusPhase.WORK -> R.string.f101_phase_work
                            FocusPhase.SHORT_BREAK -> R.string.f101_phase_short_break
                            FocusPhase.LONG_BREAK -> R.string.f101_phase_long_break
                        },
                    ),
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
                    isBreak = phase != FocusPhase.WORK,
                    accessibleTime = pluralStringResource(
                        R.plurals.focus_minutes_left,
                        ((remainingMs + 59_999) / 60_000).toInt(),
                        ((remainingMs + 59_999) / 60_000).toInt(),
                    ),
                )
            }
            if (idle) {
                item {
                    AiQuickActions(
                        actions = listOf(R.string.ai_action_focus to R.string.ai_action_focus_prompt),
                        onAsk = { nav.openAi(it) },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        PRESETS.forEach { m ->
                            FilterChip(
                                selected = minutes == m,
                                onClick = { chosen = m },
                                label = { Text(pluralStringResource(R.plurals.focus_preset, m, m)) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                        val custom = minutes !in PRESETS
                        FilterChip(
                            selected = custom,
                            onClick = { customDialog = true },
                            label = {
                                Text(
                                    if (custom) pluralStringResource(R.plurals.focus_custom_value, minutes, minutes)
                                    else stringResource(R.string.focus_custom),
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { taskDialog = true },
                        modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.TaskAlt, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (selectedTask == null) stringResource(R.string.f101_link_task)
                            else stringResource(R.string.f101_change_task),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                item {
                    Text(
                        stringResource(R.string.f101_points_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
                    )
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
                        modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp),
                    )
                }
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                ) {
                    when {
                        focus.isRunning -> {
                            FilledTonalButton(onClick = vm::pause, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.Pause, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.focus_pause))
                            }
                            OutlinedButton(onClick = vm::skipPhase, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.SkipNext, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.f101_skip))
                            }
                            OutlinedButton(onClick = vm::stop, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.Stop, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.f101_finish))
                            }
                        }
                        focus.isPaused -> {
                            Button(onClick = vm::resume, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.focus_resume))
                            }
                            OutlinedButton(onClick = vm::stop, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.Stop, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.f101_finish))
                            }
                        }
                        focus.hasPending -> {
                            Button(onClick = vm::startPending, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(
                                    if (focus.pendingPhase == FocusPhase.WORK) Icons.Outlined.PlayArrow else Icons.Outlined.Spa,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    stringResource(
                                        if (focus.pendingPhase == FocusPhase.WORK) R.string.f101_start_next_focus
                                        else R.string.f101_start_break,
                                    ),
                                )
                            }
                            OutlinedButton(onClick = vm::stop, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.Stop, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.f101_finish))
                            }
                        }
                        else -> Button(
                            onClick = { startDialog = true },
                            modifier = Modifier.widthIn(min = 160.dp).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.focus_start))
                        }
                    }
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
                        onDismiss = vm::dismissFinished,
                    )
                }
            }
            item { ConfigCard(prefs = prefs, onChange = vm::updatePrefs) }
            if (!canNotify) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 20.dp, start = 8.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 28.dp, bottom = 8.dp),
                )
            }
            val items = history.orEmpty()
            if (history != null && items.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.focus_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    )
                }
            }
            items(items, key = { it.session.id }) { HistoryRow(it) }
        }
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
private fun ConfigCard(prefs: FocusPrefs, onChange: (FocusPrefs) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                stringResource(R.string.f101_config_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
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
                label = stringResource(R.string.f101_auto_advance),
                description = stringResource(R.string.f101_auto_advance_desc),
                checked = prefs.autoAdvance,
            ) { onChange(prefs.copy(autoAdvance = it)) }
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
            Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.f101_decrease))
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
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.f101_increase))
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
private fun Ring(
    fraction: Float,
    time: String,
    phaseLabel: String,
    status: String,
    cycle: Int,
    cycleTotal: Int,
    isBreak: Boolean,
    accessibleTime: String,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val progress = if (isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val halo = progress.copy(alpha = 0.14f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .padding(top = 12.dp)
                .size(300.dp)
                .clearAndSetSemantics {
                    contentDescription = "$phaseLabel, $status, $accessibleTime"
                    liveRegion = LiveRegionMode.Polite
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                val inset = stroke / 2f + 6.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawCircle(halo, radius = size.minDimension / 2f)
                drawArc(track, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
                val sweep = 360f * fraction.coerceIn(0f, 1f)
                if (sweep > 0f) {
                    drawArc(
                        progress, -90f, sweep, useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    val angle = Math.toRadians((-90f + sweep).toDouble())
                    val radius = arcSize.width / 2f
                    drawCircle(
                        progress,
                        radius = stroke * 0.72f,
                        center = Offset(
                            size.width / 2f + (radius * cos(angle)).toFloat(),
                            size.height / 2f + (radius * sin(angle)).toFloat(),
                        ),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    phaseLabel.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelLarge,
                    color = progress,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    time,
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Light,
                    fontSize = 68.sp,
                )
                Text(status, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "$cycle / $cycleTotal"
            },
        ) {
            repeat(cycleTotal.coerceIn(1, 12)) { index ->
                Box(
                    Modifier
                        .size(if (index + 1 == cycle) 10.dp else 8.dp)
                        .background(
                            if (index + 1 <= cycle) progress else track,
                            CircleShape,
                        ),
                )
            }
        }
        Text(
            stringResource(R.string.f101_cycle, cycle, cycleTotal),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun FinishedCard(session: FinishedSession, onCompleteTask: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(
                    stringResource(R.string.focus_done_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
            Text(
                if (session.taskTitle.isNotEmpty()) stringResource(R.string.focus_done_text_task, session.minutes, session.taskTitle)
                else stringResource(R.string.focus_done_text, session.minutes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (session.pointsEarned) {
                Text(
                    stringResource(R.string.f101_points_earned),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_close))
                }
                if (session.taskId != null && !session.taskCompleted) {
                    Button(onClick = onCompleteTask, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.focus_complete_task))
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
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (s.completed) Icons.Outlined.CheckCircle else Icons.Outlined.Timer,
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

/** "24:59", or "1:05:00" for sessions of an hour or more. Rounds up so the display never shows 0:00 early. */
private fun formatRemaining(ms: Long): String {
    val total = (ms.coerceAtLeast(0) + 999) / 1_000
    val h = total / 3_600
    val m = total % 3_600 / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
    else String.format(Locale.getDefault(), "%02d:%02d", m, s)
}
