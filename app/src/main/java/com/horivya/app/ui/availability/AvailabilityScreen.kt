package com.horivya.app.ui.availability

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.R
import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.data.db.AvailabilityPreferencesEntity
import com.horivya.app.domain.AvailabilityKinds
import com.horivya.app.domain.AvailabilityLogic
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.DatePickerSheet
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

internal val DAYS = listOf(
    R.string.availability_monday, R.string.availability_tuesday, R.string.availability_wednesday,
    R.string.availability_thursday, R.string.availability_friday, R.string.availability_saturday, R.string.availability_sunday,
)

class AvailabilityViewModel(private val c: AppContainer) : ViewModel() {
    val blocks = c.availability.observeBlocks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    var preferences by mutableStateOf(AvailabilityPreferencesEntity())
        private set

    init { viewModelScope.launch { preferences = c.availability.preferences() } }
    fun add(block: AvailabilityBlockEntity) = viewModelScope.launch { c.availability.add(block) }
    val googleCalendar get() = c.googleCalendar
    val taskLists = c.tasks.observeLists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun addSchedule(blocks: List<AvailabilityBlockEntity>) = viewModelScope.launch { c.availability.addAll(blocks) }
    fun update(block: AvailabilityBlockEntity) = viewModelScope.launch { c.availability.update(block) }
    fun delete(id: Long) = viewModelScope.launch { c.availability.delete(id) }
    fun savePreferences(value: AvailabilityPreferencesEntity) { preferences = value; viewModelScope.launch { c.availability.savePreferences(value) } }
    fun duplicate(block: AvailabilityBlockEntity, day: Int) = viewModelScope.launch { c.availability.add(AvailabilityLogic.duplicateForDay(block, day)) }
    // Full reconciliation (not just open tasks) so completed/deleted tasks also lose their Google event.
    suspend fun syncCalendar() = c.syncGoogleCalendarNow()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvailabilityScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> AvailabilityViewModel(c) }
    val blocks by vm.blocks.collectAsState()
    val taskLists by vm.taskLists.collectAsState()
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    var showSchedule by remember { mutableStateOf(false) }
    var showDayOff by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showPreferences by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.availability_title)) },
            navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) } },
            actions = { TextButton(onClick = { showPreferences = true }) { Text(stringResource(R.string.availability_preferences)) }; IconButton(onClick = { showAdd = true }) { Icon(Icons.Outlined.Add, stringResource(R.string.availability_add)) } },
        )
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                FilledTonalButton(onClick = { showSchedule = !showSchedule }) {
                    Text(stringResource(R.string.schedule_configure))
                }
                if (showSchedule) WeeklyScheduleEditor(vm::addSchedule)
                TextButton(onClick = { showDayOff = true }) { Text(stringResource(R.string.schedule_date_off)) }
            }
            items(blocks.filter { it.date != null }, key = { "date-${it.id}" }) { block ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${Formatters.shortDate(checkNotNull(block.date))} · ${scheduleBlockLabel(block)}", Modifier.weight(1f))
                    IconButton(onClick = { vm.delete(block.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.availability_delete))
                    }
                }
            }
            item {
                Text(stringResource(R.string.availability_week), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DAYS.forEachIndexed { index, label ->
                        FilterChip(selected = selectedDay == index + 1, onClick = { selectedDay = index + 1 }, label = { Text(stringResource(label).take(2)) })
                    }
                }
            }
            item {
                val dayBlocks = blocks.filter { it.date == null && it.weekday == selectedDay }
                val conflicts = AvailabilityLogic.conflicts(dayBlocks)
                AvailabilitySummary(dayBlocks, conflicts.size)
            }
            items(blocks.filter { it.date == null && it.weekday == selectedDay }, key = { it.id }) { block ->
                AvailabilityBlockCard(block, onUpdate = vm::update, onDelete = { vm.delete(block.id) }, onDuplicate = { vm.duplicate(block, if (selectedDay == 7) 1 else selectedDay + 1) })
            }
            item {
                val date = LocalDate.now().with(java.time.DayOfWeek.of(selectedDay))
                val real = AvailabilityLogic.planningAvailability(AvailabilityLogic.dayBlocks(blocks, date))
                    .sumOf { (minOf(it.end, vm.preferences.preferredEndMinute) - maxOf(it.start, vm.preferences.preferredStartMinute)).coerceAtLeast(0) }
                Text(stringResource(R.string.availability_real, real), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.availability_offline), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { FilledTonalButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.availability_add_block)) } }
            item { GoogleCalendarSettings(vm.googleCalendar, vm::syncCalendar, taskLists.map { it.id to it.name }) }
        }
    }
    if (showDayOff) DatePickerSheet(
        initial = LocalDate.now(), allowPast = false,
        onPick = { vm.addSchedule(listOf(dayOffBlock(it.dayOfWeek.value, it))) },
        onDismiss = { showDayOff = false },
    )
    if (showAdd) AddBlockDialog(selectedDay, onDismiss = { showAdd = false }, onAdd = { vm.add(it); showAdd = false })
    if (showPreferences) PreferencesDialog(vm.preferences, onDismiss = { showPreferences = false }, onSave = { vm.savePreferences(it); showPreferences = false })
}

@Composable private fun AvailabilitySummary(blocks: List<AvailabilityBlockEntity>, conflicts: Int) {
    val total = AvailabilityLogic.realAvailability(blocks).sumOf { it.end - it.start }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
        Text(stringResource(R.string.availability_summary), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.availability_minutes, total), color = MaterialTheme.colorScheme.primary)
        if (conflicts > 0) Text(stringResource(R.string.availability_conflicts, conflicts), color = MaterialTheme.colorScheme.error)
    } }
}

@Composable private fun AvailabilityBlockCard(block: AvailabilityBlockEntity, onUpdate: (AvailabilityBlockEntity) -> Unit, onDelete: () -> Unit, onDuplicate: () -> Unit) {
    var dragStart by remember(block.id, block.startMinute) { mutableIntStateOf(block.startMinute) }
    val color = when (block.kind) { AvailabilityKinds.OCCUPIED -> MaterialTheme.colorScheme.errorContainer; AvailabilityKinds.PROTECTED -> MaterialTheme.colorScheme.tertiaryContainer; AvailabilityKinds.FLEXIBLE -> MaterialTheme.colorScheme.secondaryContainer; else -> MaterialTheme.colorScheme.primaryContainer }
    Card(Modifier.fillMaxWidth().pointerInput(block.id, block.startMinute) {
        detectDragGestures(
            onDragEnd = { onUpdate(block.copy(startMinute = dragStart, endMinute = (dragStart + duration(block)).let { if (it >= 1440) it - 1440 else it })) },
        ) { _, amount -> dragStart = (dragStart + (amount.x / 4).toInt()).coerceIn(0, 1439) }
    }) { Column(Modifier.background(color).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(scheduleBlockLabel(block), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onDuplicate) { Icon(Icons.Outlined.ContentCopy, stringResource(R.string.availability_duplicate)) }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.availability_delete)) }
        }
        Text(stringResource(R.string.availability_duration), style = MaterialTheme.typography.labelMedium)
        if (block.category != "day_off") {
            Slider(value = duration(block).toFloat(), onValueChange = { onUpdate(block.copy(endMinute = (block.startMinute + it.toInt()).let { v -> if (v > 1440) v - 1440 else v })) }, valueRange = 1f..1440f, modifier = Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(stringResource(R.string.availability_energy, block.energy)); Text(stringResource(R.string.availability_focus, block.concentration)) }
    } }
}

private fun duration(block: AvailabilityBlockEntity): Int = if (block.endMinute > block.startMinute) block.endMinute - block.startMinute else 1440 - block.startMinute + block.endMinute
private fun clock(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)

@Composable private fun AddBlockDialog(day: Int, onDismiss: () -> Unit, onAdd: (AvailabilityBlockEntity) -> Unit) {
    var label by remember { mutableStateOf("") }; var kind by remember { mutableStateOf(AvailabilityKinds.FREE) }; var category by remember { mutableStateOf("other") }; var start by remember { mutableStateOf("09:00") }; var end by remember { mutableStateOf("10:00") }; var date by remember { mutableStateOf("") }; var rotation by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.availability_add_block)) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(label, { label = it }, label = { Text(stringResource(R.string.availability_label)) }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(AvailabilityKinds.FREE, AvailabilityKinds.FLEXIBLE, AvailabilityKinds.OCCUPIED, AvailabilityKinds.PROTECTED).forEach { value -> FilterChip(selected = kind == value, onClick = { kind = value }, label = { Text(kindName(value)) }) } }
        OutlinedTextField(category, { category = it }, label = { Text(stringResource(R.string.availability_category)) }, singleLine = true)
        OutlinedTextField(rotation, { rotation = it }, label = { Text(stringResource(R.string.availability_rotation)) }, supportingText = { Text(stringResource(R.string.availability_rotation_hint)) }, singleLine = true)
        OutlinedTextField(date, { date = it }, label = { Text(stringResource(R.string.availability_exception_date)) }, supportingText = { Text(stringResource(R.string.availability_exception_hint)) }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(start, { start = it }, label = { Text(stringResource(R.string.availability_start)) }, modifier = Modifier.weight(1f), singleLine = true); OutlinedTextField(end, { end = it }, label = { Text(stringResource(R.string.availability_end)) }, modifier = Modifier.weight(1f), singleLine = true) }
    } }, confirmButton = { Button(onClick = { onAdd(AvailabilityBlockEntity(weekday = day, date = date.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }, startMinute = parseClock(start), endMinute = parseClock(end), kind = kind, category = category.ifBlank { "other" }, rotationKey = rotation.trim().takeIf { it.isNotEmpty() }, label = label)) }) { Text(stringResource(R.string.save)) } }, dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable private fun PreferencesDialog(current: AvailabilityPreferencesEntity, onDismiss: () -> Unit, onSave: (AvailabilityPreferencesEntity) -> Unit) {
    var start by remember { mutableStateOf(clock(current.preferredStartMinute)) }
    var end by remember { mutableStateOf(clock(current.preferredEndMinute)) }
    var rest by remember { mutableStateOf(current.minimumBreakMinutes.toString()) }
    AlertDialog(onDismissRequest = onDismiss, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.availability_preferences)) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.availability_preferences_text))
        OutlinedTextField(start, { start = it }, label = { Text(stringResource(R.string.availability_preferred_start)) }, singleLine = true)
        OutlinedTextField(end, { end = it }, label = { Text(stringResource(R.string.availability_preferred_end)) }, singleLine = true)
        OutlinedTextField(rest, { rest = it }, label = { Text(stringResource(R.string.availability_break)) }, singleLine = true)
    } }, confirmButton = { Button(onClick = { onSave(current.copy(setupCompleted = true, preferredStartMinute = parseClock(start), preferredEndMinute = parseClock(end), minimumBreakMinutes = rest.toIntOrNull()?.coerceIn(0, 240) ?: current.minimumBreakMinutes)) }) { Text(stringResource(R.string.save)) } }, dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

private fun parseClock(value: String): Int { val p = value.split(":"); return ((p.getOrNull(0)?.toIntOrNull() ?: 0).coerceIn(0, 23) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)) }
private fun kindName(value: String) = when (value) { AvailabilityKinds.OCCUPIED -> "Ocupado"; AvailabilityKinds.FLEXIBLE -> "Flexible"; AvailabilityKinds.PROTECTED -> "Protegido"; else -> "Libre" }
private fun categoryName(value: String) = mapOf("work" to "Trabajo", "study" to "Estudios", "sleep" to "Sueño", "meal" to "Comidas", "transport" to "Transporte", "sport" to "Deporte", "leisure" to "Ocio", "other" to "Otra").getValue(value)
