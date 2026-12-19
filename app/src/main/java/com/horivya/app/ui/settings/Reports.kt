package com.horivya.app.ui.settings

import com.horivya.app.data.db.FocusSessionEntity
import com.horivya.app.data.db.GamificationEventEntity
import com.horivya.app.data.db.TaskEntity
import com.horivya.app.domain.GamificationRules
import com.horivya.app.domain.LogicalDay
import com.horivya.app.domain.UnfinishedTask
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ReportPeriod { WEEK, MONTH }

/** One concrete improvement action, chosen from the real numbers; [count] fills its text. */
enum class ReportAction { OVERDUE, UNFINISHED, TOP_LIST, ROUTINES, FOCUS, SHOPPING, PLAN, KEEP_GOING }

data class ReportPlanItem(val action: ReportAction, val count: Int = 0, val name: String? = null)

/** Everything the Reportes screen shows for one period. All values come from stored data. */
data class LifeReport(
    val period: ReportPeriod,
    val days: List<LocalDate>,
    val completed: Int,
    val pending: Int,
    val overdue: Int,
    val unfinished: Int,
    /** Percent of tasks due in the period that are already completed; null when none were due. */
    val completionPercent: Int?,
    val points: Int,
    val weeklyGoal: Int,
    val focusMinutes: Long,
    val focusSessions: Int,
    val routines: RoutineWeek,
    val shoppingRemaining: Int,
    val shoppingTotal: Int,
    val bestDay: LocalDate?,
    val bestDayCount: Int,
    val streakDays: Int,
    /** Tasks due on each day of [days] (open + completed), the load bars. */
    val loadPerDay: List<Int>,
    val completedPerDay: List<Int>,
    /** List name (null = no list) to open tasks, most pending first, max 3. */
    val topLists: List<Pair<String?, Int>>,
    val productiveWeekday: DayOfWeek?,
    val lateCompletions: Int,
    val overdueTitles: List<String>,
    val plan: List<ReportPlanItem>,
    val isEmpty: Boolean,
)

/** Pure aggregations behind Reportes. No Android, no clock: callers pass "today" and the zone. */
object ReportsMath {

    fun daysFor(period: ReportPeriod, today: LocalDate, weekStartsMonday: Boolean): List<LocalDate> = when (period) {
        ReportPeriod.WEEK -> InsightsMath.weekDays(InsightsMath.weekStart(today, weekStartsMonday))
        ReportPeriod.MONTH -> {
            val first = today.withDayOfMonth(1)
            (0 until today.lengthOfMonth()).map { first.plusDays(it.toLong()) }
        }
    }

    fun compute(
        period: ReportPeriod,
        today: LocalDate,
        weekStartsMonday: Boolean,
        zone: ZoneId,
        open: List<TaskEntity>,
        completed: List<TaskEntity>,
        listNames: Map<Long, String>,
        points: List<GamificationEventEntity>,
        focus: List<FocusSessionEntity>,
        routines: RoutineWeek,
        shoppingRemaining: Int,
        shoppingTotal: Int,
    ): LifeReport {
        val days = daysFor(period, today, weekStartsMonday)
        val from = days.first()
        val to = days.last()
        fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

        val completedInPeriod = completed.filter { it.completedAt?.let(::dateOf)?.let { d -> d in from..to } == true }
        val dueInPeriod = (open + completed).filter { it.dueDate?.let { d -> d in from..to } == true }
        val dueCompleted = dueInPeriod.count { it.isCompleted }
        val percent = if (dueInPeriod.isEmpty()) null else dueCompleted * 100 / dueInPeriod.size

        val overdueTasks = open.filter { it.dueDate?.isBefore(today) == true }
            .sortedBy { it.dueDate }
        val unfinished = open.count { UnfinishedTask.isUnfinished(it) }

        val startMs = LogicalDay.startMillis(from)
        val endMs = LogicalDay.startMillis(to.plusDays(1))
        val periodPoints = points.filter { it.occurredAt in startMs until endMs }
            .sumOf { it.basePoints + it.bonusPoints }
        val weekDays = daysFor(ReportPeriod.WEEK, today, weekStartsMonday)
        val plannedThisWeek = (open + completed).count { it.dueDate?.let { d -> d in weekDays.first()..weekDays.last() } == true }

        val periodFocus = focus.filter { dateOf(it.startedAt) in from..to }
        val focusMinutes = periodFocus.sumOf { it.focusedSeconds }.coerceAtLeast(0) / 60

        val completedPerDay = InsightsMath.completionsPerDay(
            completedInPeriod.mapNotNull { it.completedAt }, days, zone,
        )
        val bestIndex = completedPerDay.indices.maxByOrNull { completedPerDay[it] } ?: -1
        val bestCount = if (bestIndex >= 0) completedPerDay[bestIndex] else 0

        val pointDays = points.mapTo(mutableSetOf()) { event ->
            LogicalDay.dateAt(Instant.ofEpochMilli(event.occurredAt).atZone(zone).toLocalDateTime())
        }
        var cursor = today
        if (cursor !in pointDays) cursor = cursor.minusDays(1)
        var streak = 0
        while (cursor in pointDays) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val topLists = open.groupingBy { it.listId?.let(listNames::get) }.eachCount()
            .entries.sortedByDescending { it.value }.take(3).map { it.key to it.value }

        val productiveWeekday = completedInPeriod
            .groupingBy { dateOf(it.completedAt ?: 0L).dayOfWeek }.eachCount()
            .maxByOrNull { it.value }?.key

        val late = completedInPeriod.count { task ->
            val due = task.dueDate
            val done = task.completedAt?.let(::dateOf)
            due != null && done != null && done.isAfter(due)
        }

        val plan = mutableListOf<ReportPlanItem>()
        if (overdueTasks.isNotEmpty()) plan += ReportPlanItem(ReportAction.OVERDUE, overdueTasks.size)
        if (unfinished > 0) plan += ReportPlanItem(ReportAction.UNFINISHED, unfinished)
        topLists.firstOrNull()?.takeIf { it.second >= 3 }?.let {
            plan += ReportPlanItem(ReportAction.TOP_LIST, it.second, it.first)
        }
        if (routines.scheduledDays > 0 && routines.completedDays * 2 < routines.scheduledDays) {
            plan += ReportPlanItem(ReportAction.ROUTINES, routines.scheduledDays - routines.completedDays)
        }
        if (focusMinutes < 25 && open.isNotEmpty()) plan += ReportPlanItem(ReportAction.FOCUS)
        if (shoppingRemaining >= 5) plan += ReportPlanItem(ReportAction.SHOPPING, shoppingRemaining)
        for (fallback in listOf(ReportAction.PLAN, ReportAction.FOCUS, ReportAction.KEEP_GOING)) {
            if (plan.size >= 3) break
            if (plan.none { it.action == fallback }) plan += ReportPlanItem(fallback)
        }

        return LifeReport(
            period = period,
            days = days,
            completed = completedInPeriod.size,
            pending = open.size,
            overdue = overdueTasks.size,
            unfinished = unfinished,
            completionPercent = percent,
            points = periodPoints,
            weeklyGoal = GamificationRules.weeklyGoal(plannedThisWeek),
            focusMinutes = focusMinutes,
            focusSessions = periodFocus.count { it.completed },
            routines = routines,
            shoppingRemaining = shoppingRemaining,
            shoppingTotal = shoppingTotal,
            bestDay = if (bestCount > 0) days[bestIndex] else null,
            bestDayCount = bestCount,
            streakDays = streak,
            loadPerDay = days.map { day -> dueInPeriod.count { it.dueDate == day } },
            completedPerDay = completedPerDay,
            topLists = topLists,
            productiveWeekday = productiveWeekday,
            lateCompletions = late,
            overdueTitles = overdueTasks.take(3).map { it.title },
            plan = plan.take(3),
            isEmpty = completedInPeriod.isEmpty() && open.isEmpty() && periodPoints == 0 &&
                focusMinutes == 0L && routines.scheduledDays == 0 && shoppingTotal == 0,
        )
    }
}
