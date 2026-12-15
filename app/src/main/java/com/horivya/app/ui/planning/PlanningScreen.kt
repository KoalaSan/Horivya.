package com.horivya.app.ui.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.horivya.app.AppContainer
import com.horivya.app.R
import com.horivya.app.domain.LocalPlanningGateway
import com.horivya.app.domain.PlannedBlock
import com.horivya.app.domain.PlanningHorizon
import com.horivya.app.domain.PlanningResult
import com.horivya.app.domain.PlanningTask
import com.horivya.app.domain.PlanningRequest
import com.horivya.app.ui.common.Formatters
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.launch
import java.time.LocalDate

class PlanningViewModel(private val c: AppContainer) : ViewModel() {
    var horizon by mutableStateOf(PlanningHorizon.DAY)
        private set
    var result by mutableStateOf<PlanningResult?>(null)
        private set
    var confirmed by mutableStateOf(false)
        private set
    private var beforeEdit: PlanningResult? = null
    private val gateway = LocalPlanningGateway()

    fun selectHorizon(value: PlanningHorizon) { horizon = value; generate() }

    fun generate() = viewModelScope.launch {
        val start = LocalDate.now()
        val end = start.plusDays(horizon.days.toLong() - 1)
        val tasks = c.tasks.openForPlanning(end).map(PlanningTask::from)
        result = gateway.preview(PlanningRequest(start, horizon, tasks, c.availability.allBlocks(), c.availability.preferences()))
        confirmed = false
        beforeEdit = null
    }

    fun shift(block: PlannedBlock, minutes: Int) {
        val current = result ?: return
        beforeEdit = current
        val changed = current.blocks.map {
            if (it === block) it.copy(startMinute = (it.startMinute + minutes).coerceIn(0, 1439), endMinute = (it.endMinute + minutes).coerceIn(1, 1440)) else it
        }
        result = current.copy(blocks = changed)
        confirmed = false
    }

    fun confirm() { confirmed = true }
    fun undo() { result = beforeEdit ?: result; beforeEdit = null; confirmed = false }
}

@Composable
fun PlanningScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> PlanningViewModel(c) }
    val result = vm.result
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.generate() }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.planning_title)) },
            navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) } },
        )
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PlanningHorizon.DAY to R.string.planning_daily, PlanningHorizon.WEEK to R.string.planning_weekly, PlanningHorizon.MONTH to R.string.planning_monthly).forEach { (value, label) ->
                        FilterChip(selected = vm.horizon == value, onClick = { vm.selectHorizon(value) }, label = { Text(stringResource(label)) })
                    }
                }
            }
            item { Button(onClick = vm::generate, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.planning_generate)) } }
            result?.let { plan ->
                item {
                    Text(stringResource(R.string.planning_preview), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.planning_capacity, plan.capacityMinutes), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.planning_unplanned, plan.unplanned.size), style = MaterialTheme.typography.bodyMedium)
                    if (plan.conflicts.isNotEmpty()) Text(stringResource(R.string.planning_conflicts, plan.conflicts.size), color = MaterialTheme.colorScheme.error)
                }
                items(plan.blocks, key = { "${it.taskId}-${it.date}-${it.startMinute}" }) { block ->
                    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                        Text(block.title, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.planning_block_time, block.date, Formatters.minutesOfDay(context, block.startMinute), Formatters.minutesOfDay(context, block.endMinute)), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.shift(block, -15) }) { Text("−15") }
                            OutlinedButton(onClick = { vm.shift(block, 15) }) { Text("+15") }
                        }
                    } }
                }
                if (plan.unplanned.isNotEmpty()) item { Text(stringResource(R.string.planning_no_time), color = MaterialTheme.colorScheme.error) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = vm::confirm, enabled = !vm.confirmed) { Text(stringResource(if (vm.confirmed) R.string.planning_confirmed else R.string.planning_confirm)) }
                        OutlinedButton(onClick = vm::undo, enabled = vm.result != null && !vm.confirmed) { Text(stringResource(R.string.planning_undo)) }
                    }
                    Text(stringResource(R.string.planning_edit_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (result == null) item { Text(stringResource(R.string.planning_empty)) }
        }
    }
}
