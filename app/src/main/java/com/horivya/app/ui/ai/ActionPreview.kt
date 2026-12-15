package com.horivya.app.ui.ai

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.horivya.app.R
import com.horivya.app.ai.AiActionRequest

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
    actions[action.name]?.let { Text(stringResource(it), style = MaterialTheme.typography.titleMedium) }
    fields.forEach { (key, label) ->
        if (action.args.has(key)) Text(stringResource(R.string.ai_field_value, stringResource(label), action.args.get(key).toString()))
    }
}
