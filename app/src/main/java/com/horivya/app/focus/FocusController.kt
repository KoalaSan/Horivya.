package com.horivya.app.focus

import android.content.Context
import androidx.core.content.edit
import com.horivya.app.R
import com.horivya.app.data.repo.FocusRepository
import com.horivya.app.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A work session that reached its natural end; the screen offers to complete its task, never forces it. */
data class FinishedWorkSession(
    val sessionId: Long,
    val minutes: Int,
    val taskId: Long?,
    val taskTitle: String,
    val pointsEarned: Boolean = false,
)

/** The Pomodoro timer's state. Remaining time is derived from timestamps, so nothing ticks in the background. */
data class FocusState(
    val sessionId: Long = 0,
    val taskId: Long? = null,
    val taskTitle: String = "",
    val plannedMinutes: Int = 25,
    /** Wall-clock end when running; null when paused or idle. */
    val endsAt: Long? = null,
    /** Milliseconds left when paused. */
    val pausedRemainingMs: Long? = null,
    val phase: FocusPhase = FocusPhase.WORK,
    /** Work cycle within the current set, 1-based. */
    val cycle: Int = 1,
    /** Plan for this run; cycle settings edited mid-run steer the phases still to come. */
    val plan: FocusPlan = FocusPlan(),
    /** Next phase waiting for the user when auto-advance is off; null when nothing is pending. */
    val pendingPhase: FocusPhase? = null,
    val pendingCycle: Int = 1,
    val lastFinished: FinishedWorkSession? = null,
) {
    val isRunning: Boolean get() = endsAt != null
    val isPaused: Boolean get() = pausedRemainingMs != null
    val isActive: Boolean get() = isRunning || isPaused
    val hasPending: Boolean get() = !isActive && pendingPhase != null
    fun remainingMs(now: Long): Long = FocusRestore.remainingMs(endsAt, pausedRemainingMs, plannedMinutes, now)
}

/** User choices for cycles and alerts, persisted locally; cycle edits apply to the phases still to come. */
data class FocusPrefs(
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
    val autoAdvance: Boolean = true,
    val alertSound: Boolean = true,
    val alertVibration: Boolean = true,
    val keepScreenOn: Boolean = false,
    /** Guided break: breathing/stretch guidance on screen during breaks. */
    val guidedBreak: Boolean = true,
    /** Smart Do Not Disturb while a work session runs (see FocusInterruptionController.applySmart). */
    val smartDnd: Boolean = false,
) {
    fun plan(workMinutes: Int) = FocusPlan(
        workMinutes = workMinutes,
        shortBreakMinutes = shortBreakMinutes,
        longBreakMinutes = longBreakMinutes,
        cyclesBeforeLongBreak = cyclesBeforeLongBreak,
        autoAdvance = autoAdvance,
    ).normalized
}

/**
 * Pomodoro focus timer: work, short and long breaks, with optional auto-advance. No foreground
 * service: each phase end is an alarm, the whole state (phase, cycle, end timestamp, plan)
 * survives process death in SharedPreferences, and the ongoing notification mirrors it with
 * pause/resume/finish controls. Leaving the screen never loses the session.
 */
class FocusController(
    private val context: Context,
    private val repo: FocusRepository,
    private val scheduler: ReminderScheduler,
) {
    private val prefs = context.getSharedPreferences("focus_timer", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    private val _focusPrefs = MutableStateFlow(loadPrefs())
    private val interruptions = FocusInterruptionController(context)
    /** Serializes phase transitions so the alarm and the open screen cannot advance twice. */
    private val mutex = Mutex()
    val state: StateFlow<FocusState> = _state.asStateFlow()
    val focusPrefs: StateFlow<FocusPrefs> = _focusPrefs.asStateFlow()

    init {
        // Rebuild the ongoing notification after process death; the alarm still ends the phase.
        if (_state.value.isActive) FocusNotification.showOngoing(context, _state.value)
        // Re-apply (or clear a stale) smart Do Not Disturb for the restored state.
        syncSmartDnd(_state.value)
    }

    /**
     * Smart Do Not Disturb follows the state exactly: on only while a work phase is
     * running and the toggle is enabled; restored on pause, break, pending and stop.
     * Called from [save] so no transition can forget it.
     */
    private fun syncSmartDnd(s: FocusState) {
        if (s.isRunning && s.phase == FocusPhase.WORK && _focusPrefs.value.smartDnd) {
            interruptions.applySmart()
        } else {
            interruptions.restoreSmart()
        }
    }

    fun updatePrefs(newPrefs: FocusPrefs) {
        val clean = newPrefs.copy(
            shortBreakMinutes = newPrefs.shortBreakMinutes.coerceIn(1, 60),
            longBreakMinutes = newPrefs.longBreakMinutes.coerceIn(1, 90),
            cyclesBeforeLongBreak = newPrefs.cyclesBeforeLongBreak.coerceIn(1, 12),
        )
        _focusPrefs.value = clean
        prefs.edit {
            putInt("pref_short", clean.shortBreakMinutes)
            putInt("pref_long", clean.longBreakMinutes)
            putInt("pref_cycles", clean.cyclesBeforeLongBreak)
            putBoolean("pref_auto", clean.autoAdvance)
            putBoolean("pref_sound", clean.alertSound)
            putBoolean("pref_vibration", clean.alertVibration)
            putBoolean("pref_keep_screen", clean.keepScreenOn)
            putBoolean("pref_guided_break", clean.guidedBreak)
            putBoolean("pref_smart_dnd", clean.smartDnd)
        }
        syncSmartDnd(_state.value)
        // Cycle edits also steer the run in progress (its upcoming phases), never the phase ticking now.
        val s = _state.value
        if (s.isActive || s.hasPending) {
            save(
                s.copy(
                    plan = s.plan.copy(
                        shortBreakMinutes = clean.shortBreakMinutes,
                        longBreakMinutes = clean.longBreakMinutes,
                        cyclesBeforeLongBreak = clean.cyclesBeforeLongBreak,
                        autoAdvance = clean.autoAdvance,
                    ).normalized,
                ),
            )
        }
    }

    /** Drops the task link after the user completes it, so later cycles do not claim to focus on it. */
    fun clearTaskLink() {
        val s = _state.value
        if (s.taskId != null || s.taskTitle.isNotEmpty()) save(s.copy(taskId = null, taskTitle = ""))
    }

    suspend fun start(minutes: Int, taskId: Long?, taskTitle: String, options: FocusOptions = FocusOptions()) = mutex.withLock { startLocked(minutes, taskId, taskTitle, options) }

    private suspend fun startLocked(minutes: Int, taskId: Long?, taskTitle: String, options: FocusOptions) {
        if (_state.value.isActive || _state.value.hasPending) stopLocked(completed = false)
        interruptions.apply(options)
        val plan = _focusPrefs.value.plan(minutes)
        beginPhase(
            phase = FocusPhase.WORK, cycle = 1, plan = plan,
            taskId = taskId, taskTitle = taskTitle, lastFinished = null,
        )
    }

    /** Starts the phase waiting after a finished one (auto-advance off). */
    suspend fun startPending() = mutex.withLock { startPendingLocked() }

    private suspend fun startPendingLocked() {
        val s = _state.value
        val phase = s.pendingPhase ?: return
        if (s.isActive) return
        beginPhase(phase, s.pendingCycle, s.plan, s.taskId, s.taskTitle, s.lastFinished)
    }

    fun pause() {
        val s = _state.value
        val ends = s.endsAt ?: return
        scheduler.cancelFocusEnd()
        save(s.copy(endsAt = null, pausedRemainingMs = (ends - System.currentTimeMillis()).coerceAtLeast(0)))
    }

    fun resume() {
        val s = _state.value
        val left = s.pausedRemainingMs ?: return
        val ends = System.currentTimeMillis() + left
        save(s.copy(endsAt = ends, pausedRemainingMs = null))
        scheduler.scheduleFocusEnd(ends)
    }

    /**
     * Ends the whole run. [completed] is only true when the timer reached its natural end
     * (see [onTimerAlarm]); ending early by hand records the focused time, earns no bonus
     * point, and never marks the linked task as done.
     */
    suspend fun stop(completed: Boolean) = mutex.withLock { stopLocked(completed) }

    private suspend fun stopLocked(completed: Boolean) {
        val s = _state.value
        if (!s.isActive && !s.hasPending) return
        scheduler.cancelFocusEnd()
        if (s.isActive && s.phase == FocusPhase.WORK && s.sessionId > 0) {
            val focusedMs = FocusRestore.focusedMs(s.plannedMinutes, s.endsAt, s.pausedRemainingMs, System.currentTimeMillis())
            repo.finish(s.sessionId, focusedMs / 1000, completed)
        }
        FocusNotification.cancelOngoing(context)
        // save() restores smart Do Not Disturb first; the legacy options restore
        // after it, so using both can never leave the filter stuck.
        save(FocusState(plannedMinutes = s.plan.workMinutes, plan = s.plan, lastFinished = s.lastFinished))
        interruptions.restore()
    }

    /** Skips the current phase: a skipped work phase is recorded as stopped early (no point). */
    suspend fun skipPhase() = mutex.withLock { skipPhaseLocked() }

    private suspend fun skipPhaseLocked() {
        val s = _state.value
        if (!s.isActive) return
        scheduler.cancelFocusEnd()
        var finished = s.lastFinished
        if (s.phase == FocusPhase.WORK && s.sessionId > 0) {
            val focusedMs = FocusRestore.focusedMs(s.plannedMinutes, s.endsAt, s.pausedRemainingMs, System.currentTimeMillis())
            repo.finish(s.sessionId, focusedMs / 1000, completed = false)
            finished = null
        }
        advance(s, finished, alert = false)
    }

    fun clearLastFinished() {
        val s = _state.value
        if (s.lastFinished != null) save(s.copy(lastFinished = null))
    }

    /** After reboot or a clock/zone change the phase alarm is gone: re-arm it, or finish if it already came due. */
    suspend fun restoreAfterSystemChange() {
        val s = _state.value
        val ends = s.endsAt ?: run {
            if (s.isActive) FocusNotification.showOngoing(context, s)
            return
        }
        if (FocusRestore.isDue(ends, System.currentTimeMillis())) onTimerAlarm() else {
            scheduler.scheduleFocusEnd(ends)
            FocusNotification.showOngoing(context, s)
        }
    }

    /** Called by the alarm (or by the screen) when the current phase's time is up. */
    suspend fun onTimerAlarm() = mutex.withLock { onTimerAlarmLocked() }

    private suspend fun onTimerAlarmLocked() {
        val s = _state.value
        val ends = s.endsAt ?: return
        if (!FocusRestore.isDue(ends, System.currentTimeMillis())) { // early or stale alarm
            scheduler.scheduleFocusEnd(ends)
            return
        }
        var finished = s.lastFinished
        if (s.phase == FocusPhase.WORK && s.sessionId > 0) {
            val focusedSeconds = s.plannedMinutes * 60L
            repo.finish(s.sessionId, focusedSeconds, completed = true)
            finished = FinishedWorkSession(
                sessionId = s.sessionId,
                minutes = s.plannedMinutes,
                taskId = s.taskId,
                taskTitle = s.taskTitle,
                pointsEarned = FocusPoints.qualifies(s.plannedMinutes, focusedSeconds, naturalCompletion = true),
            )
        }
        advance(s, finished, alert = true)
    }

    /** Moves to the next phase, starting it now when auto-advance is on or leaving it pending. */
    private suspend fun advance(from: FocusState, finished: FinishedWorkSession?, alert: Boolean) {
        val (nextPhase, nextCycle) = FocusCycles.next(from.phase, from.cycle, from.plan)
        if (alert) {
            val p = _focusPrefs.value
            FocusNotification.alert(context, p.alertSound, p.alertVibration)
            val (title, text) = phaseDoneText(from, nextPhase)
            FocusNotification.showPhaseDone(context, title, text)
        }
        if (from.plan.autoAdvance) {
            beginPhase(nextPhase, nextCycle, from.plan, from.taskId, from.taskTitle, finished)
        } else {
            FocusNotification.cancelOngoing(context)
            save(
                FocusState(
                    taskId = from.taskId, taskTitle = from.taskTitle,
                    plannedMinutes = from.plan.minutesFor(nextPhase),
                    phase = nextPhase, cycle = nextCycle, plan = from.plan,
                    pendingPhase = nextPhase, pendingCycle = nextCycle,
                    lastFinished = finished,
                ),
            )
        }
    }

    private fun phaseDoneText(from: FocusState, nextPhase: FocusPhase): Pair<String, String> =
        if (from.phase == FocusPhase.WORK) {
            context.getString(R.string.focus_done_title) to
                if (from.taskTitle.isNotEmpty() && !com.horivya.app.reminders.PrivacyMode.isOn(context)) {
                    context.getString(R.string.focus_done_text_task, from.plannedMinutes, from.taskTitle)
                } else {
                    context.getString(R.string.focus_done_text, from.plannedMinutes)
                }
        } else {
            context.getString(R.string.f101_break_done_title) to
                context.getString(R.string.f101_break_done_text, from.plan.minutesFor(nextPhase))
        }

    private suspend fun beginPhase(
        phase: FocusPhase,
        cycle: Int,
        plan: FocusPlan,
        taskId: Long?,
        taskTitle: String,
        lastFinished: FinishedWorkSession?,
    ) {
        val now = System.currentTimeMillis()
        val minutes = plan.minutesFor(phase)
        // Only work phases enter the history (and can earn points); breaks are just timers.
        val sessionId = if (phase == FocusPhase.WORK) repo.start(taskId, now, minutes) else 0L
        val s = FocusState(
            sessionId = sessionId, taskId = taskId, taskTitle = taskTitle,
            plannedMinutes = minutes, endsAt = now + minutes * 60_000L,
            phase = phase, cycle = cycle, plan = plan, lastFinished = lastFinished,
        )
        save(s)
        scheduler.scheduleFocusEnd(s.endsAt!!)
    }

    private fun save(s: FocusState) {
        _state.value = s
        prefs.edit {
            putLong("session", s.sessionId)
            putLong("task", s.taskId ?: -1)
            putString("title", s.taskTitle)
            putInt("minutes", s.plannedMinutes)
            putLong("ends", s.endsAt ?: -1)
            putLong("paused", s.pausedRemainingMs ?: -1)
            putString("phase", s.phase.name)
            putInt("cycle", s.cycle)
            putInt("plan_work", s.plan.workMinutes)
            putInt("plan_short", s.plan.shortBreakMinutes)
            putInt("plan_long", s.plan.longBreakMinutes)
            putInt("plan_cycles", s.plan.cyclesBeforeLongBreak)
            putBoolean("plan_auto", s.plan.autoAdvance)
            putString("pending_phase", s.pendingPhase?.name ?: "")
            putInt("pending_cycle", s.pendingCycle)
            putLong("finished_session", s.lastFinished?.sessionId ?: -1)
            putInt("finished_minutes", s.lastFinished?.minutes ?: 0)
            putLong("finished_task", s.lastFinished?.taskId ?: -1)
            putString("finished_title", s.lastFinished?.taskTitle ?: "")
            putBoolean("finished_points", s.lastFinished?.pointsEarned ?: false)
        }
        if (s.isActive) FocusNotification.showOngoing(context, s) else FocusNotification.cancelOngoing(context)
        syncSmartDnd(s)
    }

    private fun load(): FocusState {
        val plan = FocusPlan(
            workMinutes = prefs.getInt("plan_work", prefs.getInt("minutes", 25)),
            shortBreakMinutes = prefs.getInt("plan_short", 5),
            longBreakMinutes = prefs.getInt("plan_long", 15),
            cyclesBeforeLongBreak = prefs.getInt("plan_cycles", 4),
            autoAdvance = prefs.getBoolean("plan_auto", true),
        ).normalized
        val finishedId = prefs.getLong("finished_session", -1)
        return FocusState(
            sessionId = prefs.getLong("session", 0),
            taskId = prefs.getLong("task", -1).takeIf { it >= 0 },
            taskTitle = prefs.getString("title", "").orEmpty(),
            plannedMinutes = prefs.getInt("minutes", 25),
            endsAt = prefs.getLong("ends", -1).takeIf { it >= 0 },
            pausedRemainingMs = prefs.getLong("paused", -1).takeIf { it >= 0 },
            phase = prefs.getString("phase", null)?.let { runCatching { FocusPhase.valueOf(it) }.getOrNull() }
                ?: FocusPhase.WORK,
            cycle = prefs.getInt("cycle", 1).coerceAtLeast(1),
            plan = plan,
            pendingPhase = prefs.getString("pending_phase", "")?.takeIf { it.isNotEmpty() }
                ?.let { runCatching { FocusPhase.valueOf(it) }.getOrNull() },
            pendingCycle = prefs.getInt("pending_cycle", 1).coerceAtLeast(1),
            lastFinished = finishedId.takeIf { it > 0 }?.let {
                FinishedWorkSession(
                    sessionId = it,
                    minutes = prefs.getInt("finished_minutes", 0),
                    taskId = prefs.getLong("finished_task", -1).takeIf { id -> id >= 0 },
                    taskTitle = prefs.getString("finished_title", "").orEmpty(),
                    pointsEarned = prefs.getBoolean("finished_points", false),
                )
            },
        )
    }

    private fun loadPrefs() = FocusPrefs(
        shortBreakMinutes = prefs.getInt("pref_short", 5),
        longBreakMinutes = prefs.getInt("pref_long", 15),
        cyclesBeforeLongBreak = prefs.getInt("pref_cycles", 4),
        autoAdvance = prefs.getBoolean("pref_auto", true),
        alertSound = prefs.getBoolean("pref_sound", true),
        alertVibration = prefs.getBoolean("pref_vibration", true),
        keepScreenOn = prefs.getBoolean("pref_keep_screen", false),
        guidedBreak = prefs.getBoolean("pref_guided_break", true),
        smartDnd = prefs.getBoolean("pref_smart_dnd", false),
    )
}
