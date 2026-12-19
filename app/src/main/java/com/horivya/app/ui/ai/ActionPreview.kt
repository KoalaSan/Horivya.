package com.horivya.app.ui.ai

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
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.ai.AiActionRequest
import com.horivya.app.ai.PlanItemPreview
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
)

@Composable
internal fun ActionPreview(action: AiActionRequest) {
    if (action.children.isNotEmpty()) {
        action.children.forEach { ActionPreview(it) }
        return
    }
    if (action.name == "add_shopping_items") {
        Text(stringResource(R.string.ai_op_add_shopping_item), style = MaterialTheme.typography.titleMedium)
        Text(action.args.optString("title"), style = MaterialTheme.typography.bodyMedium)
        val products = action.args.optJSONArray("items")
        if (products != null) for (i in 0 until products.length()) {
            val item = products.getJSONObject(i)
            Text(listOf(item.optString("name"), item.optString("quantity")).filter { it.isNotBlank() }.joinToString(" · "))
        }
        return
    }
    actions[action.name]?.let { Text(stringResource(it), style = MaterialTheme.typography.titleMedium) }
    fields.forEach { (key, label) ->
        if (action.args.has(key)) Text(stringResource(R.string.ai_field_value, stringResource(label), action.args.get(key).toString()))
    }
}

private val minuteFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

private fun minuteText(minute: Int): String =
    java.time.LocalTime.of(minute / 60, minute % 60).format(minuteFormat)

/**
 * The whole locally planned schedule as visual cards: one confirmation applies everything.
 * Durations are editable in 15-minute steps; later blocks shift to keep the planned breaks.
 */
@Composable
internal fun PlanPreviewCard(
    request: AiActionRequest,
    replan: suspend (AiActionRequest, List<PlanItemPreview>) -> AiActionRequest,
    onConfirm: (AiActionRequest) -> Unit,
    onCancel: () -> Unit
) {
    var items by remember(request) { mutableStateOf(request.plan.orEmpty()) }
    var effective by remember(request) { mutableStateOf(request) }
    var recalculating by remember(request) { mutableStateOf(false) }
    var replanFailed by remember(request) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val date = items.firstOrNull()?.date ?: request.args.optString("date")
        .let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun adjust(index: Int, delta: Int) {
        if (recalculating) return
        val updated = items.mapIndexed { i, item ->
            if (i == index) item.copy(minutes = (item.minutes + delta).coerceIn(15, 480)) else item
        }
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
    Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ai_confirm_action), style = MaterialTheme.typography.titleSmall)
        if (date != null) {
            val label = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                .withLocale(Locale.getDefault()).format(date)
            Text(stringResource(R.string.ai_plan_preview_title, label), style = MaterialTheme.typography.titleMedium)
        }
        Text(stringResource(R.string.ai_plan_preview_subtitle), style = MaterialTheme.typography.bodySmall)
        if (replanFailed) Text(stringResource(R.string.ai_operation_failed), color = MaterialTheme.colorScheme.error)
        effective.children.filter { it.plan == null }.forEach { ActionPreview(it) }
        items.forEachIndexed { index, item ->
            val previous = items.getOrNull(index - 1)
            if (previous?.endMinute != null && item.startMinute != null && item.startMinute > previous.endMinute) {
                Text(stringResource(R.string.ai_plan_gap, item.startMinute - previous.endMinute), style = MaterialTheme.typography.labelSmall)
            }
            PlanItemCard(item, onAdjust = { delta -> adjust(index, delta) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !recalculating, onClick = { onConfirm(effective.copy(plan = items)) }) { Text(stringResource(R.string.ai_plan_apply)) }
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
        }
    }
}

@Composable
private fun PlanItemCard(item: PlanItemPreview, onAdjust: (Int) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            when {
                item.duplicate -> {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.ai_plan_duplicate), color = MaterialTheme.colorScheme.error)
                }
                item.scheduled && item.startMinute != null && item.endMinute != null -> Text(
                    stringResource(R.string.ai_plan_item_time, item.title, minuteText(item.startMinute), minuteText(item.endMinute)),
                    style = MaterialTheme.typography.titleSmall
                )
                else -> {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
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
                IconButton(onClick = { onAdjust(-15) }, enabled = item.minutes > 15) {
                    Icon(Icons.Filled.Remove, stringResource(R.string.ai_plan_less_time))
                }
                Text(stringResource(R.string.ai_plan_duration, item.minutes))
                IconButton(onClick = { onAdjust(15) }, enabled = item.minutes < 480) {
                    Icon(Icons.Filled.Add, stringResource(R.string.ai_plan_more_time))
                }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
