package com.horivya.app.ui.availability

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.domain.AvailabilityKinds
import com.horivya.app.ui.common.Formatters
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.LocalTime

internal enum class ScheduleCategory(val key: String, val label: Int) {
    WORK("work", R.string.onboarding_work_category),
    STUDY("study", R.string.schedule_study),
    DAY_OFF("day_off", R.string.schedule_day_off),
}

@Composable
internal fun WeeklyScheduleEditor(onAdd: (List<AvailabilityBlockEntity>) -> Unit) {
    var categoryName by rememberSaveable { mutableStateOf(ScheduleCategory.WORK.name) }
    val category = ScheduleCategory.valueOf(categoryName)
    var days by rememberSaveable { mutableIntStateOf(0) }
    var start by rememberSaveable { mutableStateOf("09:00") }
    var end by rememberSaveable { mutableStateOf("17:00") }
    val from = scheduleMinute(start)
    val to = scheduleMinute(end, allowEndOfDay = true)
    val free = category == ScheduleCategory.DAY_OFF
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.schedule_explanation))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScheduleCategory.entries.forEach { option ->
                FilterChip(category == option, { categoryName = option.name }, label = { Text(stringResource(option.label)) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DAYS.forEachIndexed { index, label ->
                val bit = 1 shl index
                FilterChip(days and bit != 0, { days = days xor bit }, label = { Text(stringResource(label)) })
            }
        }
        if (!free) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.availability_start)) }, singleLine = true)
                OutlinedTextField(end, { end = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.availability_end)) }, singleLine = true)
            }
            Text(stringResource(R.string.schedule_time_hint))
        }
        Button(
            onClick = {
                onAdd((1..7).filter { days and (1 shl (it - 1)) != 0 }.map { day ->
                    if (free) dayOffBlock(day)
                    else AvailabilityBlockEntity(weekday = day, startMinute = requireNotNull(from), endMinute = requireNotNull(to), kind = AvailabilityKinds.OCCUPIED, category = category.key)
                })
                days = 0
            },
            enabled = days != 0 && (free || from != null && to != null && from != to),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.schedule_add)) }
    }
}

internal fun dayOffBlock(day: Int, date: LocalDate? = null) = AvailabilityBlockEntity(
    date = date, weekday = day, startMinute = 0, endMinute = 1440, kind = AvailabilityKinds.FREE,
    category = ScheduleCategory.DAY_OFF.key,
)

@Composable
internal fun scheduleBlockLabel(block: AvailabilityBlockEntity): String {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val category = ScheduleCategory.entries.firstOrNull { it.key == block.category }
    val name = block.label.ifBlank { category?.let { resources.getString(it.label) } ?: block.category }
    val start = Formatters.minutesOfDay(context, block.startMinute)
    val end = Formatters.minutesOfDay(context, block.endMinute)
    return if (category == ScheduleCategory.DAY_OFF) name else "$name · $start – $end"
}

private fun scheduleMinute(value: String, allowEndOfDay: Boolean = false): Int? {
    if (allowEndOfDay && value.trim() == "24:00") return 1440
    val match = Regex("""(\d{1,2}):(\d{2})""").matchEntire(value.trim()) ?: return null
    val hours = match.groupValues[1].toInt()
    val minutes = match.groupValues[2].toInt()
    return if (hours in 0..23 && minutes in 0..59) LocalTime.of(hours, minutes).toSecondOfDay() / 60 else null
}
