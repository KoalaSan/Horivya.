package com.horivya.app.widget

import com.horivya.app.domain.LogicalDay
import android.content.Context
import com.horivya.app.AppContainer
import com.horivya.app.HorivyaApp
import com.horivya.app.data.db.WidgetConfigEntity
import com.horivya.app.data.db.WidgetKind
import com.horivya.app.R
import com.horivya.app.reminders.PrivacyMode
import com.horivya.app.ui.settings.InsightsMath
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * One-shot reads for each widget: a handful of small queries per update, straight from Room. Reading a Room Flow with
 * `first()` returns the current result and closes the query immediately.
 */
internal object WidgetData {
    fun container(context: Context): AppContainer = (context.applicationContext as HorivyaApp).container

    /** This instance's configuration, ignoring a row left behind by a widget of another kind with a recycled id. */
    suspend fun config(context: Context, appWidgetId: Int, kind: String): WidgetConfigEntity? =
        container(context).database.widgetConfigDao().get(appWidgetId)?.takeIf { it.kind == kind }

    suspend fun today(context: Context, today: LocalDate = LogicalDay.today()): TodayModel {
        val tasks = container(context).tasks
        val rows = tasks.observeDueOnOrBefore(today).first()
        val midnight = LogicalDay.startMillis(today)
        val completed = tasks.observeCompletedSince(midnight).first().size
        val model = WidgetModels.today(rows, completed, today)
        return if (PrivacyMode.isOn(context)) {
            WidgetPrivacy.today(model, context.getString(R.string.c105_private_task))
        } else model
    }

    suspend fun agenda(context: Context, today: LocalDate = LogicalDay.today()): AgendaModel {
        val tasks = container(context).tasks
        val last = today.plusDays((WidgetModels.AGENDA_DAYS - 1).toLong())
        val rows = tasks.observeDueBetween(today, last).first()
        val overdue = tasks.observeOverdueCount(today).first()
        val model = WidgetModels.agenda(rows, overdue, today)
        return if (PrivacyMode.isOn(context)) {
            WidgetPrivacy.agenda(model, context.getString(R.string.c105_private_task))
        } else model
    }

    suspend fun quickAdd(context: Context, appWidgetId: Int): QuickAddModel {
        val config = config(context, appWidgetId, WidgetKind.QUICK_ADD)
        val due = QuickAddDue.fromKey(config?.option)
        // A deleted list falls back to the Inbox, so the sheet never receives a list id that no longer exists.
        val list = config?.targetId?.let { container(context).tasks.getList(it) }
        val model = QuickAddModel(listId = list?.id, listName = list?.name, due = due)
        return if (PrivacyMode.isOn(context)) {
            WidgetPrivacy.quickAdd(model, context.getString(R.string.c105_private_list))
        } else model
    }

    suspend fun shopping(context: Context, appWidgetId: Int): ShoppingModel {
        val shopping = container(context).shopping
        val dao = container(context).database.shoppingDao()
        val lists = shopping.getLists()
        val configured = config(context, appWidgetId, WidgetKind.SHOPPING)?.targetId
        val target = WidgetModels.resolveTarget(configured, lists.map { it.id })
        val list = lists.firstOrNull { it.id == target.id } ?: return ShoppingModel.NoLists
        val items = dao.getUncheckedItems(list.id, WidgetModels.SHOPPING_LIMIT).map(WidgetModels::shoppingItem)
        val model = ShoppingModel.Showing(
            listId = list.id,
            listName = list.name,
            remaining = dao.remainingCount(list.id),
            items = items,
            configuredMissing = target.configuredMissing,
        )
        return if (PrivacyMode.isOn(context)) {
            WidgetPrivacy.shopping(
                model,
                context.getString(R.string.c105_private_list),
                context.getString(R.string.c105_private_item),
            )
        } else model
    }

    /**
     * Points today, weekly goal, streak and total, counted exactly as Progress counts them: the same
     * [com.horivya.app.data.repo.GamificationRepository.observeSummary] over the same planned-tasks goal and
     * week start (honouring the week-starts-Monday setting), and the same logical-day streak.
     */
    suspend fun points(context: Context, today: LocalDate = LogicalDay.today()): PointsModel {
        val c = container(context)
        val weekStart = InsightsMath.weekStart(today, c.settings.current().weekStartsMonday)
        val summary = c.gamification.observeSummary(
            c.database.taskDao().observeWeeklyGoal(weekStart, weekStart.plusDays(6)),
            today,
            weekStart,
        ).first()
        val zone = ZoneId.systemDefault()
        val daysWithPoints = c.gamification.observeAll().first().mapTo(mutableSetOf()) { event ->
            LogicalDay.dateAt(Instant.ofEpochMilli(event.occurredAt).atZone(zone).toLocalDateTime())
        }
        return PointsModel(
            todayPoints = summary.todayPoints,
            weekPoints = summary.weekPoints,
            weeklyGoal = summary.weeklyGoal,
            streakDays = WidgetModels.pointsStreak(daysWithPoints, today),
            totalPoints = summary.totalPoints,
        )
    }

    suspend fun routine(context: Context, appWidgetId: Int, today: LocalDate = LogicalDay.today()): RoutineModel {
        val routines = container(context).routines
        val all = routines.getRoutines()
        val configured = config(context, appWidgetId, WidgetKind.ROUTINE)?.targetId
        val target = WidgetModels.resolveTarget(configured, all.map { it.id })
        val routine = all.firstOrNull { it.id == target.id } ?: return RoutineModel.NoRoutines
        val steps = routines.getStepsWithChecks(routine.id, today)
        val model = WidgetModels.routine(routine, steps, today, target.configuredMissing, routines.streakNow(routine, today).current)
        return if (PrivacyMode.isOn(context)) {
            WidgetPrivacy.routine(
                model,
                context.getString(R.string.c105_private_routine),
                context.getString(R.string.c105_private_step),
            )
        } else model
    }
}
