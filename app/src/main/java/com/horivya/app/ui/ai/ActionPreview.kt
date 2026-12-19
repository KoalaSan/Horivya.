package com.horivya.app.ui.ai

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.ai.AiActionRequest
import com.horivya.app.ai.PlanItemPreview
import com.horivya.app.ui.common.currentLocale
import com.horivya.app.ui.common.motionContentSize
import com.horivya.app.ui.common.pressScale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val actions = mapOf(
    "create_task" to R.string.ai_op_create_task,
    "move_task" to R.string.ai_op_move_task,
    "reopen_task" to R.string.ai_op_reopen_task,
    "rename_task" to R.string.ai_op_rename_task,
    "duplicate_task" to R.string.ai_op_duplicate_task,
    "trash_task" to R.string.ai_op_trash_task,
    "set_task_priority" to R.string.ai_op_set_task_priority,
    "set_task_duration" to R.string.ai_op_set_task_duration,
    "create_subtask" to R.string.ai_op_create_subtask,
    "create_routine" to R.string.ai_op_create_routine,
    "complete_routine" to R.string.ai_op_complete_routine,
    "create_shopping_list" to R.string.ai_op_create_shopping_list,
    "check_item" to R.string.ai_op_check_item,
    "prepare_focus" to R.string.ai_op_prepare_focus,
    "complete_task" to R.string.ai_op_complete_task,
    "add_shopping_item" to R.string.ai_op_add_shopping_item,
    "plan_tasks" to R.string.ai_op_plan_tasks,
    "skip_task_occurrence" to R.string.ai_op_skip_task_occurrence,
    "pause_task_series" to R.string.ai_op_pause_task_series,
    "pause_routine" to R.string.ai_op_pause_routine,
    "delete_routine" to R.string.ai_op_delete_routine,
)
private val fields = mapOf(
    "title" to R.string.ai_arg_title,
    "dueDate" to R.string.ai_arg_duedate,
    "startTime" to R.string.ai_arg_starttime,
    "endTime" to R.string.ai_arg_endtime,
    "estimatedMinutes" to R.string.ai_arg_estimatedminutes,
    "priority" to R.string.ai_arg_priority,
    "taskId" to R.string.ai_arg_taskid,
    "routineId" to R.string.ai_arg_routineid,
    "listId" to R.string.ai_arg_listid,
    "itemId" to R.string.ai_arg_itemid,
    "quantity" to R.string.ai_arg_quantity,
    "name" to R.string.ai_arg_name,
    "step" to R.string.ai_arg_step,
    "weekdays" to R.string.ai_arg_weekdays,
    "notes" to R.string.ai_arg_notes,
    "reminderMinutesBefore" to R.string.ai_arg_reminderminutesbefore,
    "date" to R.string.ai_arg_date,
    "days" to R.string.ai_arg_days,
    "paused" to R.string.ai_arg_paused,
)

@Composable
internal fun ActionPreview(action: AiActionRequest) {
    if (action.children.isNotEmpty()) {
        action.children.forEach { ActionPreview(it) }
        return
    }
    if (action.name == "add_shopping_items") {
        Text(stringResource(R.string.ai_op_add_shopping_item), style = MaterialTheme.typography.titleMedium)
        Text(action.args.optString("title"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val products = action.args.optJSONArray("items")
        if (products != null) for (i in 0 until products.length()) {
            val item = products.getJSONObject(i)
            Text(listOf(item.optString("name"), item.optString("quantity")).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
        }
        return
    }
    actions[action.name]?.let { Text(stringResource(it), style = MaterialTheme.typography.titleMedium) }
    action.warning?.let { GuardWarning(action.name, it) }
    fields.forEach { (key, label) ->
        if (action.args.has(key)) Text(stringResource(R.string.ai_field_value, stringResource(label), action.args.get(key).toString()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
    }
}

private val minuteFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

private fun minuteText(minute: Int): String =
    java.time.LocalTime.of(minute / 60, minute % 60).format(minuteFormat)

/**
 * The whole locally planned schedule as visual cards, grouped by day: one confirmation
 * applies everything. Durations are editable in 15-minute steps and any row can be
 * excluded (and brought back); every edit replans locally so later blocks shift to keep
 * the breaks, fixed commitments are respected and nothing overlaps. Gaps between blocks
 * are labelled: a short one is the break, a longer one is visible free time.
 */
@Composable
internal fun PlanPreviewCard(
    request: AiActionRequest,
    replan: suspend (AiActionRequest, List<PlanItemPreview>) -> AiActionRequest,
    onConfirm: (AiActionRequest) -> Unit,
    onCancel: () -> Unit
) {
    val locale = currentLocale()
    var items by remember(request) { mutableStateOf(request.plan.orEmpty()) }
    var effective by remember(request) { mutableStateOf(request) }
    var recalculating by remember(request) { mutableStateOf(false) }
    var replanFailed by remember(request) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val fallbackDate = request.args.optString("date")
        .let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun update(index: Int, change: (PlanItemPreview) -> PlanItemPreview) {
        if (recalculating) return
        val updated = items.mapIndexed { i, item -> if (i == index) change(item) else item }
        recalculating = true
        replanFailed = false
        scope.launch {
            try {
                effective = replan(effective, updated)
                items = effective.plan.orEmpty()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                replanFailed = true
            } finally {
                recalculating = false
            }
        }
    }
    val breakMinutes = effective.breakMinutes
    val byDay = items.withIndex()
        .groupBy { it.value.date ?: fallbackDate }
        .entries.sortedBy { it.key ?: LocalDate.MAX }
    val otherActions = effective.children.filter { it.plan == null }
    val anythingToApply = items.any { !it.excluded && !it.duplicate } || otherActions.isNotEmpty()
    Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ai_confirm_action), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.ai_plan_preview_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.ai_plan_edit_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (replanFailed) Text(stringResource(R.string.ai_operation_failed), color = MaterialTheme.colorScheme.error)
        otherActions.forEach { ActionPreview(it) }
        byDay.forEach { (day, rows) ->
            val ordered = rows.sortedWith(
                compareBy<IndexedValue<PlanItemPreview>> { it.value.excluded }
                    .thenBy { !it.value.scheduled }
                    .thenBy { it.value.duplicate }
                    .thenBy { it.value.startMinute ?: Int.MAX_VALUE }
            )
            if (day != null) {
                val label = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                    .withLocale(locale).format(day)
                Text(stringResource(R.string.ai_plan_preview_title, label), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            } else {
                Text(stringResource(R.string.ai_plan_no_day), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            val scheduled = ordered.map { it.value }
                .filter { it.scheduled && !it.excluded && !it.duplicate && it.startMinute != null && it.endMinute != null }
            if (scheduled.isNotEmpty()) {
                val freeBetween = scheduled.zipWithNext()
                    .sumOf { (a, b) -> maxOf(0, (b.startMinute ?: 0) - (a.endMinute ?: 0) - breakMinutes) }
                Text(
                    stringResource(
                        R.string.ai_plan_day_summary, scheduled.size,
                        scheduled.sumOf { it.minutes }, freeBetween
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            var previousEnd: Int? = null
            ordered.forEach { (index, item) ->
                val start = item.startMinute
                val prevEnd = previousEnd
                if (!item.excluded && item.scheduled && start != null && prevEnd != null && start > prevEnd) {
                    val gap = start - prevEnd
                    Text(
                        if (gap <= breakMinutes) stringResource(R.string.ai_plan_break, gap)
                        else stringResource(R.string.ai_plan_free_gap, minuteText(prevEnd), minuteText(start), gap),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
                if (!item.excluded && item.scheduled && item.endMinute != null) previousEnd = item.endMinute
                PlanItemCard(
                    item,
                    onAdjust = { delta ->
                        update(index) { it.copy(minutes = (it.minutes + delta).coerceIn(15, 480)) }
                    },
                    onToggleExcluded = { update(index) { it.copy(excluded = !it.excluded) } }
                )
            }
        }
        if (!anythingToApply) {
            Text(stringResource(R.string.ai_plan_all_excluded), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val applyInteraction = remember { MutableInteractionSource() }
            Button(enabled = !recalculating && anythingToApply, onClick = { onConfirm(effective.copy(plan = items)) }, interactionSource = applyInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(applyInteraction)) { Text(stringResource(R.string.ai_plan_apply)) }
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) }
        }
    }
}

@Composable
private fun PlanItemCard(item: PlanItemPreview, onAdjust: (Int) -> Unit, onToggleExcluded: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().motionContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = when {
                item.duplicate -> MaterialTheme.colorScheme.errorContainer
                item.excluded -> MaterialTheme.colorScheme.surfaceContainerLowest
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val titleStyle = MaterialTheme.typography.titleSmall.copy(
                textDecoration = if (item.excluded) TextDecoration.LineThrough else TextDecoration.None
            )
            when {
                item.duplicate -> {
                    Text(item.title, style = titleStyle)
                    Text(stringResource(R.string.ai_plan_duplicate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                }
                item.excluded -> {
                    Text(item.title, style = titleStyle)
                    Text(stringResource(R.string.ai_plan_excluded), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item.scheduled && item.startMinute != null && item.endMinute != null -> Text(
                    stringResource(R.string.ai_plan_item_time, item.title, minuteText(item.startMinute), minuteText(item.endMinute)),
                    style = titleStyle
                )
                else -> {
                    Text(item.title, style = titleStyle)
                    AssistChip(onClick = {}, enabled = false, label = { Text(stringResource(R.string.ai_plan_no_time)) })
                }
            }
            if (item.priority > 0) Text(
                stringResource(R.string.ai_field_value, stringResource(R.string.ai_arg_priority), item.priority.toString()),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.notes.isNotBlank()) Text(
                stringResource(R.string.ai_field_value, stringResource(R.string.ai_arg_notes), item.notes),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!item.duplicate) Row(verticalAlignment = Alignment.CenterVertically) {
                if (!item.excluded) {
                    IconButton(onClick = { onAdjust(-15) }, enabled = item.minutes > 15) {
                        Icon(Icons.Filled.Remove, stringResource(R.string.ai_plan_less_time))
                    }
                    Text(stringResource(R.string.ai_plan_duration, item.minutes))
                    IconButton(onClick = { onAdjust(15) }, enabled = item.minutes < 480) {
                        Icon(Icons.Filled.Add, stringResource(R.string.ai_plan_more_time))
                    }
                    Spacer(Modifier.width(4.dp))
                }
                TextButton(onClick = onToggleExcluded, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (item.excluded) R.string.ai_plan_include else R.string.ai_plan_exclude))
                }
            }
        }
    }
}

/** Reinforced confirmation for routines/recurring series and reschedule clashes. */
@Composable
private fun GuardWarning(actionName: String, warning: String) {
    val locale = currentLocale()
    fun dayNames(mask: Int): String = java.time.DayOfWeek.entries
        .filter { mask and (1 shl (it.value - 1)) != 0 }
        .joinToString(", ") { it.getDisplayName(java.time.format.TextStyle.SHORT, locale) }
    Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.guard104_title), style = MaterialTheme.typography.titleSmall)
            warning.lines().forEach { line ->
                val parts = line.split("|")
                when (parts.firstOrNull()) {
                    "RECURRING" -> {
                        val interval = parts.getOrNull(2)?.toIntOrNull() ?: 1
                        val mask = parts.getOrNull(3)?.toIntOrNull() ?: 0
                        val base = when (parts.getOrNull(1)) {
                            "DAILY" -> if (interval == 1) stringResource(R.string.guard104_daily)
                                else stringResource(R.string.guard104_daily_n, interval)
                            "WEEKLY" -> if (interval == 1) stringResource(R.string.guard104_weekly)
                                else stringResource(R.string.guard104_weekly_n, interval)
                            "MONTHLY" -> if (interval == 1) stringResource(R.string.guard104_monthly)
                                else stringResource(R.string.guard104_monthly_n, interval)
                            else -> if (interval == 1) stringResource(R.string.guard104_yearly)
                                else stringResource(R.string.guard104_yearly_n, interval)
                        }
                        val days = if (mask != 0) " " + stringResource(R.string.guard104_on_days, dayNames(mask)) else ""
                        val paused = if (parts.getOrNull(4) == "1") " · " + stringResource(R.string.guard104_paused_now) else ""
                        Text(base + days + paused, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(when (actionName) {
                                "trash_task" -> R.string.guard104_whole_series
                                "pause_task_series" -> R.string.guard104_pause_note
                                else -> R.string.guard104_only_occurrence
                            }),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    "ROUTINE" -> {
                        val mask = parts.getOrNull(1)?.toIntOrNull() ?: 0
                        val days = if (mask == 0x7F || mask == 0) stringResource(R.string.guard104_every_day) else dayNames(mask)
                        val paused = if (parts.getOrNull(2) == "1") " · " + stringResource(R.string.guard104_paused_now) else ""
                        Text(stringResource(R.string.guard104_routine, days) + paused, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(if (actionName == "delete_routine") R.string.guard104_delete_routine else R.string.guard104_pause_note),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    "CLASH" -> {
                        val start = parts.getOrNull(2)?.toIntOrNull() ?: 0
                        val end = parts.getOrNull(3)?.toIntOrNull() ?: 0
                        Text(
                            stringResource(R.string.guard104_clash, parts.getOrNull(1).orEmpty(), minuteText(start), minuteText(end)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val alt = parts.getOrNull(4)?.toIntOrNull()
                        Text(
                            if (alt != null) stringResource(R.string.guard104_clash_alt, minuteText(alt))
                            else stringResource(R.string.guard104_clash_none),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}
