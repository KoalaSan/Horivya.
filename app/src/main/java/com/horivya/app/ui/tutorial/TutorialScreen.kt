package com.horivya.app.ui.tutorial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.domain.Tutorial
import com.horivya.app.domain.TutorialAction
import com.horivya.app.ui.common.HorivyaIcons
import com.horivya.app.ui.common.IconMedallion
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.launch

private fun stepTitleRes(id: String): Int = when (id) {
    "today" -> R.string.tut109_step_today_title
    "create" -> R.string.tut109_step_create_title
    "ai" -> R.string.tut109_step_ai_title
    "skills" -> R.string.tut109_step_skills_title
    "voice" -> R.string.tut109_step_voice_title
    "routines" -> R.string.tut109_step_routines_title
    "shopping" -> R.string.tut109_step_shopping_title
    "focus" -> R.string.tut109_step_focus_title
    "style" -> R.string.tut109_step_style_title
    else -> R.string.tut109_step_backup_title
}

private fun stepBodyRes(id: String): Int = when (id) {
    "today" -> R.string.tut109_step_today_body
    "create" -> R.string.tut109_step_create_body
    "ai" -> R.string.tut109_step_ai_body
    "skills" -> R.string.tut109_step_skills_body
    "voice" -> R.string.tut109_step_voice_body
    "routines" -> R.string.tut109_step_routines_body
    "shopping" -> R.string.tut109_step_shopping_body
    "focus" -> R.string.tut109_step_focus_body
    "style" -> R.string.tut109_step_style_body
    else -> R.string.tut109_step_backup_body
}

private fun stepIcon(id: String): ImageVector = when (id) {
    "today" -> HorivyaIcons.Today.selected
    "create" -> HorivyaIcons.Tasks.selected
    "ai" -> HorivyaIcons.Ai.selected
    "skills" -> HorivyaIcons.Ai.selected
    "voice" -> HorivyaIcons.Voice.selected
    "routines" -> HorivyaIcons.Routines.selected
    "shopping" -> HorivyaIcons.Shopping.selected
    "focus" -> HorivyaIcons.Focus.selected
    "style" -> HorivyaIcons.Planning.selected
    else -> HorivyaIcons.Backup.selected
}

/**
 * Interactive tutorial (1.0.9): ten short steps, each with a «Probar» button to
 * the real screen. The current step is persisted, so a detour (or closing the
 * app) resumes where you left off; finishing or skipping marks it done and it
 * is never auto-shown again — relaunch it from More or Settings.
 */
@Composable
fun TutorialScreen(nav: AppNavigator) {
    val context = LocalContext.current
    val app = context.applicationContext as HorivyaApp
    val scope = rememberCoroutineScope()
    val settings by remember(app) { app.container.settings.settings }
        .collectAsStateWithLifecycle(initialValue = null)
    var index by rememberSaveable { mutableIntStateOf(0) }
    var restored by rememberSaveable { mutableStateOf(false) }
    val aiExample = stringResource(R.string.tut109_step_ai_example)

    LaunchedEffect(settings) {
        val current = settings ?: return@LaunchedEffect
        if (!restored) {
            restored = true
            index = if (current.tutorialDone) 0 else Tutorial.clamp(current.tutorialStep)
        }
    }
    fun goTo(next: Int) {
        index = Tutorial.clamp(next)
        scope.launch { app.container.settings.setTutorialStep(index) }
    }
    fun finish() {
        scope.launch {
            app.container.settings.setTutorialDone(true)
            app.container.settings.setTutorialStep(0)
        }
        nav.back()
    }

    val step = Tutorial.steps[Tutorial.clamp(index)]
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tut109_title), color = MaterialTheme.colorScheme.onSurface) },
                navigationIcon = {
                    IconButton(onClick = { finish() }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { finish() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.tut109_skip))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                stringResource(R.string.tut109_progress, Tutorial.clamp(index) + 1, Tutorial.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { Tutorial.progress(index) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Spacer(Modifier.height(20.dp))
            Card(
                Modifier.fillMaxWidth().staggeredEntrance(Tutorial.clamp(index)),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconMedallion(stepIcon(step.id), toneIndex = index, size = 88.dp, iconSize = 44.dp)
                    Text(
                        stringResource(stepTitleRes(step.id)),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(stepBodyRes(step.id)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            when (step.action) {
                                TutorialAction.TODAY -> nav.openToday()
                                TutorialAction.QUICK_ADD -> nav.quickAdd()
                                // Prefills the draft only; the user reviews and sends.
                                TutorialAction.AI_EXAMPLE -> nav.openAi(prefill = aiExample)
                                TutorialAction.AI -> nav.openAi()
                                TutorialAction.VOICE -> nav.openAi(voice = true)
                                TutorialAction.ROUTINES -> nav.openRoutines()
                                TutorialAction.SHOPPING -> nav.openShopping()
                                TutorialAction.FOCUS -> nav.openFocus(0)
                                TutorialAction.SETTINGS -> nav.openSettings()
                                TutorialAction.BACKUP -> nav.openBackup()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Text(stringResource(R.string.tut109_try))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { goTo(Tutorial.previous(index)) },
                    enabled = !Tutorial.isFirst(index),
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.tut109_back))
                }
                Button(
                    onClick = {
                        if (Tutorial.isLast(index)) finish() else goTo(Tutorial.next(index))
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) {
                    Text(
                        stringResource(
                            if (Tutorial.isLast(index)) R.string.tut109_finish else R.string.tut109_next,
                        ),
                    )
                }
            }
            if (Tutorial.isLast(index)) {
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.tut109_done_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
