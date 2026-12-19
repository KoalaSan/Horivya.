package com.horivya.app

import android.content.Context
import com.horivya.app.backup.AutoBackupWork
import com.horivya.app.backup.DriveBackup
import com.horivya.app.calendar.GoogleCalendarLink
import com.horivya.app.data.db.HorivyaDatabase
import com.horivya.app.data.prefs.SettingsRepository
import com.horivya.app.data.repo.DataEvents
import com.horivya.app.data.repo.FocusRepository
import com.horivya.app.data.repo.GamificationRepository
import com.horivya.app.data.repo.AvailabilityRepository
import com.horivya.app.data.repo.AiConversationRepository
import com.horivya.app.data.repo.RoutineRepository
import com.horivya.app.data.repo.ShoppingRepository
import com.horivya.app.data.repo.TaskRepository
import com.horivya.app.data.repo.TemplateRepository
import com.horivya.app.focus.FocusController
import com.horivya.app.reminders.DailyWork
import com.horivya.app.reminders.ReminderScheduler
import com.horivya.app.update.UpdateChecker
import com.horivya.app.update.UpdateCheckWork
import com.horivya.app.update.UpdateController
import com.horivya.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.horivya.app.domain.LogicalDay
import com.horivya.app.domain.PlanningHorizon
import com.horivya.app.domain.PlanningRequest
import com.horivya.app.domain.PlanningTask
import java.time.LocalDate

/**
 * Hand-written dependency container, one per process. The object graph is small, so plain constructor injection keeps
 * startup fast and avoids an annotation-processing framework. Widgets, receivers and workers reach it through
 * [HorivyaApp.container].
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Lives as long as the process; used for side effects that must outlive a screen. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: HorivyaDatabase by lazy { HorivyaDatabase.build(appContext) }
    val settings = SettingsRepository(appContext)
    val defaultShoppingListName: String get() = appContext.getString(R.string.ai_default_shopping_list)

    private val events = object : DataEvents {
        override fun tasksChanged(taskIds: Collection<Long>) {
            appScope.launch {
                if (taskIds.isEmpty()) reminders.rescheduleAll(catchUp = false) else reminders.rescheduleTasks(taskIds)
            }
            // Google Calendar follows task changes (create/update/complete/delete) when connected + auto-sync.
            // Isolated: a calendar failure must never break reminders, widgets or the write that triggered it.
            appScope.launch { runCatching { syncChangedToGoogle(taskIds) } }
            widgets.tasksChanged()
        }

        override fun shoppingChanged(listIds: Collection<Long>) = widgets.shoppingChanged()

        override fun routinesChanged(routineIds: Collection<Long>) {
            appScope.launch {
                if (routineIds.isEmpty()) reminders.rescheduleAll(catchUp = false) else reminders.rescheduleRoutines(routineIds)
            }
            widgets.routinesChanged()
        }
    }

    val gamification: GamificationRepository by lazy { GamificationRepository(database.gamificationDao(), database.focusDao()) }
    val tasks: TaskRepository by lazy { TaskRepository(database, events, gamification = gamification) }
    val shopping: ShoppingRepository by lazy { ShoppingRepository(database, events) }
    val routines: RoutineRepository by lazy { RoutineRepository(database, events, gamification = gamification) }
    val templates: TemplateRepository by lazy { TemplateRepository(database, tasks, shopping, routines) }
    val focusRepository: FocusRepository by lazy { FocusRepository(database, gamification) }
    val availability: AvailabilityRepository by lazy { AvailabilityRepository(database.availabilityDao()) }
    val googleCalendar by lazy { GoogleCalendarLink(appContext) }
    /** Status only for AI/settings reads; writing backups stays in BackupService. */
    val driveBackup by lazy { DriveBackup(appContext) }

    /**
     * Full Google Calendar reconciliation over every task (completed/trashed included, so their events are removed)
     * plus orphan cleanup. This is the settings "Sync now" action; day-to-day changes go through the automatic
     * hook in [events] above. Both are idempotent via the marker in each published event.
     */
    suspend fun syncGoogleCalendarNow() = googleCalendar.syncTasks(tasks.allTasks(), pruneOrphans = true)

    private suspend fun syncChangedToGoogle(taskIds: Collection<Long>) {
        if (!googleCalendar.enabled || !googleCalendar.autoSync) return
        if (taskIds.isEmpty()) {
            syncGoogleCalendarNow()
        } else {
            googleCalendar.syncChangedTasks(taskIds, taskIds.mapNotNull { tasks.get(it) })
        }
    }

    suspend fun planningRequest(start: LocalDate, horizon: PlanningHorizon): PlanningRequest {
        val end = start.plusDays(horizon.days.toLong())
        val commitments = googleCalendar.busyBlocks(start, end)
        return PlanningRequest(
            start, horizon, tasks.openForPlanning(end.minusDays(1)).map(PlanningTask::from),
            availability.allBlocks(), availability.preferences(), commitments,
        )
    }
    val aiConversations: AiConversationRepository by lazy { AiConversationRepository(database) }

    val reminders: ReminderScheduler by lazy { ReminderScheduler(appContext, tasks, routines, settings) }
    val widgets: WidgetUpdater by lazy { WidgetUpdater(appContext, appScope) }
    val focus: FocusController by lazy { FocusController(appContext, focusRepository, reminders) }

    /** Optional update check against GitHub Releases; the app's only network use, and only after the user agrees. */
    val updates: UpdateController by lazy { UpdateController(settings, UpdateChecker(), appScope) }

    /**
     * Keeps [LogicalDay] in step with the "New day starts at" setting. When it changes, the nightly job moves and
     * widgets redraw for the (possibly different) day.
     */
    fun followDayStart() {
        appScope.launch {
            settings.settings.map { it.dayStartMinutes }.distinctUntilChanged().collect { minutes ->
                val changed = LogicalDay.startMinutes != minutes
                LogicalDay.startMinutes = minutes
                if (changed) {
                    scheduleDailyWork()
                    widgets.refreshAll()
                }
            }
        }
    }

    /** (Re)enqueues the once-a-day jobs with the current settings. Cheap and idempotent. */
    suspend fun scheduleDailyWork() {
        val s = settings.current()
        DailyWork.scheduleRollover(appContext)
        DailyWork.scheduleAgenda(appContext, s.dailyAgendaEnabled, s.dailyAgendaMinutes)
        DailyWork.scheduleEvening(appContext, s.eveningSummaryEnabled, s.eveningSummaryMinutes)
        // Isolated: scheduling the update check must never break startup or the daily jobs above.
        runCatching { UpdateCheckWork.schedule(appContext) }
        runCatching { AutoBackupWork.schedule(appContext) }
    }
}
