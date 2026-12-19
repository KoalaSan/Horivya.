package com.horivya.app.ui.settings

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.R
import com.horivya.app.domain.LogicalDay
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.rememberAnimatedFraction
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

class ReportsViewModel(c: AppContainer) : ViewModel() {
    val period = MutableStateFlow(ReportPeriod.WEEK)

    private val today = LogicalDay.today()
    // Superset of both periods, so a week crossing a month boundary still has its routine progress.
    private val rangeStart = today.minusDays(40)
    private val rangeEnd = today.plusDays(40)

    private val tasksData = combine(
        c.settings.settings,
        c.tasks.observeOpenRows(),
        c.tasks.observeCompleted(1000),
        c.tasks.observeLists(),
        c.gamification.observeAll(),
    ) { settings, open, completed, lists, points ->
        Inputs(settings.weekStartsMonday, open.map { it.task }, completed.map { it.task },
            lists.associate { it.id to it.name }, points)
    }
    private val lifeData = combine(
        c.focusRepository.observeAllSessions(),
        c.routines.observeRoutines(),
        c.routines.observeAllSteps(),
        c.routines.observeProgressBetween(rangeStart, rangeEnd),
        c.shopping.observeLists(),
    ) { focus, routines, steps, progress, shopping ->
        Life(focus, routines, steps.groupingBy { it.routineId }.eachCount(), progress,
            shopping.sumOf { it.remaining }, shopping.sumOf { it.total })
    }

    val report = combine(tasksData, lifeData, period) { inputs, life, period ->
        val zone = ZoneId.systemDefault()
        val days = ReportsMath.daysFor(period, today, inputs.weekStartsMonday)
        val routineWeek = InsightsMath.routineWeek(
            life.routines, life.stepCounts, life.progress, days, today, zone,
        )
        ReportsMath.compute(
            period = period, today = today, weekStartsMonday = inputs.weekStartsMonday, zone = zone,
            open = inputs.open, completed = inputs.completed, listNames = inputs.listNames,
            points = inputs.points, focus = life.focus, routines = routineWeek,
            shoppingRemaining = life.shoppingRemaining, shoppingTotal = life.shoppingTotal,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private data class Inputs(
        val weekStartsMonday: Boolean,
        val open: List<com.horivya.app.data.db.TaskEntity>,
        val completed: List<com.horivya.app.data.db.TaskEntity>,
        val listNames: Map<Long, String>,
        val points: List<com.horivya.app.data.db.GamificationEventEntity>,
    )

    private data class Life(
        val focus: List<com.horivya.app.data.db.FocusSessionEntity>,
        val routines: List<com.horivya.app.data.db.RoutineEntity>,
        val stepCounts: Map<Long, Int>,
        val progress: List<com.horivya.app.data.db.RoutineDayProgress>,
        val shoppingRemaining: Int,
        val shoppingTotal: Int,
    )
}

@Composable
fun ReportsScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> ReportsViewModel(c) }
    val report by vm.report.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ROOT

    SettingsScaffold(title = stringResource(R.string.rep102_title), onBack = nav::back) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp,
                start = 16.dp, end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "intro") {
                Text(
                    stringResource(R.string.rep102_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.animateItem().staggeredEntrance(0).padding(horizontal = 8.dp),
                )
            }
            item(key = "period") {
                SingleChoiceSegmentedButtonRow(Modifier.animateItem().staggeredEntrance(1).fillMaxWidth().heightIn(min = 48.dp)) {
                    SegmentedButton(
                        selected = period == ReportPeriod.WEEK,
                        onClick = { vm.period.value = ReportPeriod.WEEK },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) { Text(stringResource(R.string.rep102_week)) }
                    SegmentedButton(
                        selected = period == ReportPeriod.MONTH,
                        onClick = { vm.period.value = ReportPeriod.MONTH },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) { Text(stringResource(R.string.rep102_month)) }
                }
            }
            val r = report ?: return@LazyColumn
            if (r.isEmpty) {
                item(key = "empty") {
                    EmptyState(
                        modifier = Modifier.animateItem(),
                        title = stringResource(R.string.rep102_empty_title),
                        message = stringResource(R.string.rep102_empty_msg),
                    )
                }
            } else {
                item(key = "hero") { Box(Modifier.animateItem().staggeredEntrance(2)) { HeroCard(r) } }
                item(key = "tiles-1") {
                    Row(Modifier.animateItem().staggeredEntrance(3), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportTile(stringResource(R.string.rep102_completed), r.completed.toString(), Modifier.weight(1f))
                        ReportTile(stringResource(R.string.rep102_pending), r.pending.toString(), Modifier.weight(1f))
                        ReportTile(stringResource(R.string.rep102_overdue), r.overdue.toString(), Modifier.weight(1f))
                    }
                }
                item(key = "tiles-2") {
                    Row(Modifier.animateItem().staggeredEntrance(4), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportTile(
                            stringResource(R.string.rep102_unfinished), r.unfinished.toString(), Modifier.weight(1f),
                        )
                        ReportTile(
                            stringResource(R.string.rep102_points), r.points.toString(), Modifier.weight(1f),
                            stringResource(R.string.rep102_weekly_goal, r.weeklyGoal),
                        )
                        ReportTile(
                            stringResource(R.string.rep102_focus), r.focusMinutes.toString(), Modifier.weight(1f),
                            stringResource(R.string.rep102_focus_sessions, r.focusSessions),
                        )
                    }
                }
                item(key = "tiles-3") {
                    Row(Modifier.animateItem().staggeredEntrance(5), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportTile(
                            stringResource(R.string.rep102_routines),
                            if (r.routines.scheduledDays == 0) "–"
                            else "${r.routines.completedDays}/${r.routines.scheduledDays}",
                            Modifier.weight(1f),
                            if (r.routines.scheduledDays == 0) stringResource(R.string.rep102_routines_none) else null,
                        )
                        ReportTile(
                            stringResource(R.string.rep102_shopping), r.shoppingRemaining.toString(), Modifier.weight(1f),
                            stringResource(R.string.rep102_shopping_caption, r.shoppingTotal),
                        )
                        ReportTile(
                            stringResource(R.string.rep102_streak), r.streakDays.toString(), Modifier.weight(1f),
                            stringResource(R.string.rep102_streak_caption),
                        )
                    }
                }
                item(key = "load") { Box(Modifier.animateItem()) { LoadCard(r, locale) } }
                item(key = "patterns") { Box(Modifier.animateItem()) { PatternsCard(r, locale) } }
                if (r.topLists.isNotEmpty()) item(key = "top-lists") { Box(Modifier.animateItem()) { TopListsCard(r) } }
                item(key = "plan") { Box(Modifier.animateItem()) { PlanCard(r) } }
            }
            item(key = "actions") {
                val summary = reportSummary(r, locale)
                val aiPrompt = stringResource(R.string.rep102_ai_prompt)
                val shareTitle = stringResource(R.string.rep102_share_title)
                Column(Modifier.animateItem(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val aiInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { nav.openAi(aiPrompt + summary, false) },
                        interactionSource = aiInteraction,
                        modifier = Modifier.fillMaxWidth().height(52.dp).pressScale(aiInteraction, pressedScale = 0.98f),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.rep102_ask_ai))
                    }
                    val shareInteraction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        interactionSource = shareInteraction,
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(intent, shareTitle))
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).pressScale(shareInteraction, pressedScale = 0.98f),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.rep102_share))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(r: LifeReport) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.rep102_percent),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                r.completionPercent?.let { "$it%" } ?: "–",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                if (r.completionPercent == null) stringResource(R.string.rep102_percent_none)
                else stringResource(R.string.rep102_percent_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            r.completionPercent?.let { percent ->
                val fraction = rememberAnimatedFraction(percent / 100f, label = "reportPercent")
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(8.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

@Composable
private fun ReportTile(label: String, value: String, modifier: Modifier = Modifier, caption: String? = null) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun LoadCard(r: LifeReport, locale: Locale) {
    SectionCard(stringResource(R.string.rep102_load)) {
        val max = (r.loadPerDay.maxOrNull() ?: 0).coerceAtLeast(1)
        val description = r.days.indices.joinToString(", ") { i ->
            "${r.days[i].dayOfMonth}: ${r.loadPerDay[i]}"
        }
        var grown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { grown = true }
        val grow = rememberAnimatedFraction(if (grown) 1f else 0f, label = "loadBars")
        Row(
            Modifier.fillMaxWidth().height(96.dp)
                .clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            r.days.forEachIndexed { i, day ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        Modifier.fillMaxWidth()
                            .height((56f * r.loadPerDay[i] / max * grow).dp.coerceAtLeast(3.dp * grow))
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (r.period == ReportPeriod.WEEK) {
                            day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)
                        } else {
                            if (day.dayOfMonth == 1 || day.dayOfMonth % 7 == 0) day.dayOfMonth.toString() else ""
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            stringResource(R.string.rep102_load_caption),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun PatternsCard(r: LifeReport, locale: Locale) {
    SectionCard(stringResource(R.string.rep102_patterns)) {
        val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        Text(
            stringResource(R.string.rep102_best_day) + ": " + (
                r.bestDay?.let { "${dateFormat.format(it)} · " + stringResource(R.string.rep102_best_day_caption, r.bestDayCount) }
                    ?: stringResource(R.string.rep102_best_day_none)
                ),
            style = MaterialTheme.typography.bodyMedium,
        )
        r.productiveWeekday?.let { day ->
            Text(
                stringResource(
                    R.string.rep102_productive,
                    day.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) },
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (r.lateCompletions > 0) {
            Text(
                stringResource(R.string.rep102_late, r.lateCompletions),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (r.overdueTitles.isNotEmpty()) {
            Text(
                stringResource(R.string.rep102_overdue_titles),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
            r.overdueTitles.forEach { title ->
                Text("• $title", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TopListsCard(r: LifeReport) {
    SectionCard(stringResource(R.string.rep102_top_lists)) {
        val max = r.topLists.maxOf { it.second }.coerceAtLeast(1)
        r.topLists.forEach { (name, count) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name ?: stringResource(R.string.rep102_no_list),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                val fraction = rememberAnimatedFraction(count.toFloat() / max, label = "topList")
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.width(90.dp).height(7.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Spacer(Modifier.width(10.dp))
                Text(count.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PlanCard(r: LifeReport) {
    SectionCard(stringResource(R.string.rep102_plan)) {
        r.plan.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (index + 1).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(planText(item), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun planText(item: ReportPlanItem): String = when (item.action) {
    ReportAction.OVERDUE -> stringResource(R.string.rep102_plan_overdue, item.count)
    ReportAction.UNFINISHED -> stringResource(R.string.rep102_plan_unfinished, item.count)
    ReportAction.TOP_LIST -> stringResource(
        R.string.rep102_plan_top_list, item.name ?: stringResource(R.string.rep102_no_list), item.count,
    )
    ReportAction.ROUTINES -> stringResource(R.string.rep102_plan_routines, item.count)
    ReportAction.FOCUS -> stringResource(R.string.rep102_plan_focus)
    ReportAction.SHOPPING -> stringResource(R.string.rep102_plan_shopping, item.count)
    ReportAction.PLAN -> stringResource(R.string.rep102_plan_plan)
    ReportAction.KEEP_GOING -> stringResource(R.string.rep102_plan_keep)
}

/** Plain-text summary shared with other apps and used as the AI prefill (never sent by itself). */
@Composable
private fun reportSummary(r: LifeReport, locale: Locale): String {
    val periodName = stringResource(if (r.period == ReportPeriod.WEEK) R.string.rep102_week else R.string.rep102_month)
    val lines = mutableListOf(stringResource(R.string.rep102_summary_head, periodName))
    r.completionPercent?.let { lines += "${stringResource(R.string.rep102_percent)}: $it%" }
    lines += "${stringResource(R.string.rep102_completed)}: ${r.completed}"
    lines += "${stringResource(R.string.rep102_pending)}: ${r.pending}"
    lines += "${stringResource(R.string.rep102_overdue)}: ${r.overdue}"
    lines += "${stringResource(R.string.rep102_unfinished)}: ${r.unfinished}"
    lines += "${stringResource(R.string.rep102_points)}: ${r.points} (${stringResource(R.string.rep102_weekly_goal, r.weeklyGoal)})"
    lines += "${stringResource(R.string.rep102_focus)}: ${r.focusMinutes}"
    if (r.routines.scheduledDays > 0) {
        lines += "${stringResource(R.string.rep102_routines)}: ${r.routines.completedDays}/${r.routines.scheduledDays}"
    }
    lines += "${stringResource(R.string.rep102_shopping)}: ${r.shoppingRemaining}"
    lines += "${stringResource(R.string.rep102_streak)}: ${r.streakDays}"
    r.productiveWeekday?.let {
        lines += stringResource(R.string.rep102_productive, it.getDisplayName(TextStyle.FULL, locale))
    }
    if (r.overdueTitles.isNotEmpty()) lines += r.overdueTitles.joinToString(", ", prefix = "• ")
    lines += stringResource(R.string.rep102_plan) + ":"
    r.plan.forEachIndexed { index, item -> lines += "${index + 1}. ${planText(item)}" }
    return lines.joinToString("\n")
}
