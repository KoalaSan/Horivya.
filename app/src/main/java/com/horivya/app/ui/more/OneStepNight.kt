package com.horivya.app.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.domain.LogicalDay
import com.horivya.app.domain.OneStepLogic
import com.horivya.app.domain.UnfinishedTask
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * «Un paso cada vez»: only the next task, big, with Hecha / Mañana / Pomodoro.
 * Completing or postponing immediately reveals the following one.
 */
@Composable
fun OneStepScreen(nav: AppNavigator) {
    val context = LocalContext.current
    val container = (context.applicationContext as HorivyaApp).container
    val today = remember { LogicalDay.today() }
    val rows by remember(container) { container.tasks.observeOpenRows() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var skipped by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val scope = rememberCoroutineScope()
    val tasks = rows.map { it.task }
    val current = OneStepLogic.next(tasks, today, skipped)

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.one104_title)) },
            navigationIcon = {
                IconButton(onClick = nav::back) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (current == null) {
                Text(
                    stringResource(R.string.one104_empty),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
            } else {
                val badge = when {
                    current.dueDate != null && current.dueDate.isBefore(today) -> R.string.one104_overdue
                    current.dueDate == today -> R.string.one104_today
                    else -> R.string.one104_next
                }
                Text(
                    stringResource(badge),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(12.dp))
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            current.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                        val meta = listOfNotNull(
                            current.dueDate?.toString(),
                            current.dueTime?.toString(),
                            current.estimatedMinutes?.let { "$it min" },
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { scope.launch { container.tasks.complete(current.id) } },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.one104_done)) }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { scope.launch { container.tasks.postponeUnfinished(current.id) } },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.one104_tomorrow)) }
                    FilledTonalButton(
                        onClick = { nav.openFocus(current.id) },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.one104_pomodoro)) }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { skipped = skipped + current.id },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.one104_skip)) }
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.one104_left, tasks.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * «Revisión de la noche» in 30 seconds: done today, unfinished, and one button
 * for the AI to organise tomorrow. The countdown is a gentle guide, not a lock.
 */
@Composable
fun NightReviewScreen(nav: AppNavigator) {
    val context = LocalContext.current
    val container = (context.applicationContext as HorivyaApp).container
    val today = remember { LogicalDay.today() }
    val rows by remember(container) { container.tasks.observeOpenRows() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val completed by remember(container, today) {
        container.tasks.observeCompletedSince(LogicalDay.startMillis(today))
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var secondsLeft by remember { mutableIntStateOf(30) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft -= 1
        }
    }
    val unfinished = rows.map { it.task }.filter {
        UnfinishedTask.isUnfinished(it) || (it.dueDate != null && !it.dueDate.isAfter(today))
    }
    val organisePrompt = stringResource(R.string.night104_organise_prompt)

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.night104_title)) },
            navigationIcon = {
                IconButton(onClick = nav::back) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { secondsLeft / 30f },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.night104_seconds, secondsLeft),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.night104_done_today, completed.size),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        stringResource(R.string.night104_unfinished, unfinished.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    unfinished.take(5).forEach { task ->
                        Text("· ${task.title}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    if (unfinished.isEmpty()) {
                        Text(
                            stringResource(R.string.night104_all_done),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            Button(
                onClick = { nav.openAi(organisePrompt) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.night104_organise)) }
        }
    }
}
