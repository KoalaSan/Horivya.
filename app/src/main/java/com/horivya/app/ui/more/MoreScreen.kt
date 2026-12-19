package com.horivya.app.ui.more

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.domain.LogicalDay
import com.horivya.app.ui.common.AiQuickActions
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.common.SectionHeader
import com.horivya.app.ui.navigation.AppNavigator
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.flowOf

private data class MoreEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * «La IA manda; el resto apoya»: the AI hero (chat, voice and «Organízamelo») leads, then every
 * other destination grouped by what it is for, each with its real count or state. Counts stay
 * null until the first emission so a loading screen never flashes a fake zero; the generic
 * summary shows meanwhile.
 */
@Composable
fun MoreScreen(nav: AppNavigator) {
    val context = LocalContext.current
    val app = context.applicationContext as HorivyaApp
    val container = app.container

    var today by remember { mutableStateOf(LogicalDay.today()) }
    LifecycleResumeEffect(Unit) {
        today = LogicalDay.today()
        onPauseOrDispose {}
    }

    val shopping by remember(container) { container.shopping.observeLists() }
        .collectAsStateWithLifecycle(initialValue = null)
    val routines by remember(container) { container.routines.observeRoutines() }
        .collectAsStateWithLifecycle(initialValue = null)
    val templates by remember(container) { container.templates.observeAll() }
        .collectAsStateWithLifecycle(initialValue = null)
    // Only today's and total points are shown, so the weekly-goal input is not needed here.
    val points by remember(container, today) {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        container.gamification.observeSummary(flowOf(0), today, weekStart)
    }.collectAsStateWithLifecycle(initialValue = null)
    val focusSeconds by remember(container, today) {
        container.focusRepository.observeFocusedSecondsSince(LogicalDay.startMillis(today))
    }.collectAsStateWithLifecycle(initialValue = null)
    val settings by remember(container) { container.settings.settings }
        .collectAsStateWithLifecycle(initialValue = null)

    val shoppingSubtitle = when {
        shopping == null -> stringResource(R.string.more_shopping_summary)
        shopping!!.isEmpty() -> stringResource(R.string.more101_shopping_none)
        else -> {
            val remaining = shopping!!.sumOf { it.remaining }
            val total = shopping!!.sumOf { it.total }
            when {
                remaining > 0 -> pluralStringResource(R.plurals.more101_shopping_pending, remaining, remaining)
                total > 0 -> stringResource(R.string.more101_shopping_clear)
                else -> stringResource(R.string.more101_shopping_empty)
            }
        }
    }
    val routinesSubtitle = when {
        routines == null -> stringResource(R.string.more_routines_summary)
        routines!!.isEmpty() -> stringResource(R.string.more101_routines_none)
        else -> {
            val active = routines!!.filter { !it.paused }
            if (active.isEmpty()) {
                stringResource(R.string.more101_routines_paused)
            } else {
                // Weekdays bit mask: Monday = bit 0 … Sunday = bit 6.
                val todayBit = 1 shl (today.dayOfWeek.value - 1)
                val dueToday = active.count { it.weekdays and todayBit != 0 }
                pluralStringResource(R.plurals.more101_routines_active, active.size, active.size) +
                    " · " +
                    pluralStringResource(R.plurals.more101_routines_today, dueToday, dueToday)
            }
        }
    }
    val focusMinutes = focusSeconds?.let { (it / 60).toInt() }
    val focusSubtitle = when {
        focusMinutes == null -> stringResource(R.string.settings_focus_summary)
        focusMinutes > 0 -> pluralStringResource(R.plurals.more101_focus_today, focusMinutes, focusMinutes)
        else -> stringResource(R.string.more101_focus_none)
    }
    val pointsSubtitle = when {
        points == null -> stringResource(R.string.more_insights_summary)
        points!!.totalPoints == 0 -> stringResource(R.string.more101_points_none)
        else -> pluralStringResource(R.plurals.more101_points_today, points!!.todayPoints, points!!.todayPoints) +
            " · " +
            stringResource(R.string.more101_points_total, points!!.totalPoints)
    }
    val templatesSubtitle = when {
        templates == null -> stringResource(R.string.more_templates_summary)
        templates!!.isEmpty() -> stringResource(R.string.more101_templates_none)
        else -> pluralStringResource(R.plurals.more101_templates_count, templates!!.size, templates!!.size)
    }
    val backupSubtitle = when {
        settings == null -> stringResource(R.string.more_calendar_sync_summary)
        settings!!.lastBackupAt > 0 -> stringResource(
            R.string.more101_backup_last,
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .format(Instant.ofEpochMilli(settings!!.lastBackupAt).atZone(ZoneId.systemDefault())),
        )
        else -> stringResource(R.string.more101_backup_never)
    }

    val sections: List<Pair<Int, List<MoreEntry>>> = listOf(
        R.string.more101_section_day to listOf(
            MoreEntry(stringResource(R.string.nav_shopping), shoppingSubtitle, Icons.Outlined.ShoppingCart, nav::openShopping),
            MoreEntry(stringResource(R.string.nav_routines), routinesSubtitle, Icons.Outlined.Spa, nav::openRoutines),
            MoreEntry(stringResource(R.string.more101_focus), focusSubtitle, Icons.Outlined.Timer) { nav.openFocus(0) },
            MoreEntry(stringResource(R.string.insights_title), pointsSubtitle, Icons.Outlined.Insights, nav::openInsights),
            MoreEntry(stringResource(R.string.rep102_title), stringResource(R.string.rep102_subtitle), Icons.Outlined.Assessment, nav::openReports),
            MoreEntry(stringResource(R.string.one104_title), stringResource(R.string.one104_subtitle), Icons.Outlined.LooksOne, nav::openOneStep),
            MoreEntry(stringResource(R.string.night104_title), stringResource(R.string.night104_subtitle), Icons.Outlined.Nightlight, nav::openNightReview),
            MoreEntry(
                stringResource(R.string.skill106_title),
                if (settings == null) stringResource(R.string.skill106_subtitle)
                else stringResource(
                    R.string.skill106_more_summary,
                    com.horivya.app.domain.AiSkills.active(settings!!.aiDisabledSkills).size,
                ),
                Icons.Filled.AutoAwesome,
            ) { nav.openAi() },
        ),
        R.string.more101_section_organise to listOf(
            MoreEntry(
                stringResource(R.string.more_availability),
                stringResource(R.string.more_availability_summary),
                Icons.Outlined.Schedule,
                nav::openAvailability,
            ),
            MoreEntry(
                stringResource(R.string.more_planning),
                stringResource(R.string.more_planning_summary),
                Icons.Outlined.Tune,
                nav::openPlanning,
            ),
            MoreEntry(stringResource(R.string.more_templates), templatesSubtitle, Icons.Outlined.FormatListBulleted, nav::openTemplates),
        ),
        R.string.more101_section_yours to listOf(
            MoreEntry(stringResource(R.string.backup_title), backupSubtitle, Icons.Outlined.SettingsBackupRestore, nav::openBackup),
            MoreEntry(
                stringResource(R.string.nav_settings),
                stringResource(R.string.more_settings_summary),
                Icons.Outlined.Settings,
                nav::openSettings,
            ),
            MoreEntry(
                stringResource(R.string.more_about),
                stringResource(R.string.more_about_summary),
                Icons.Outlined.Info,
                nav::openAbout,
            ),
            MoreEntry(
                stringResource(R.string.sup105_title),
                stringResource(R.string.sup105_summary),
                Icons.Outlined.Favorite,
            ) {
                if (!com.horivya.app.support.HorivyaSupport.open(context)) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.sup105_soon),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        ),
    )

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_more)) }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") {
                Column(Modifier.animateItem().staggeredEntrance(0).padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(
                        stringResource(R.string.more_ai_slogan),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.more101_header_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "ai-hero") { AiHeroCard(nav, Modifier.animateItem().staggeredEntrance(1)) }
            item(key = "ai-quick") {
                AiQuickActions(
                    // «Organízamelo» is the hero button, so the chips are the other quick starts.
                    actions = listOf(
                        // 1.0.5 gentle modes first: they are the ones you reach for on a hard day.
                        R.string.day105_easy_chip to R.string.day105_easy_prompt,
                        R.string.day105_overwhelmed_chip to R.string.day105_overwhelmed_prompt,
                        R.string.ai_action_prioritise to R.string.ai_action_prioritise_prompt,
                        R.string.ai104_chip_report to R.string.ai104_chip_report_prompt,
                        R.string.ai_action_fill_gaps to R.string.ai_action_fill_gaps_prompt,
                        R.string.ai_action_overdue to R.string.ai_action_overdue_prompt,
                    ),
                    onAsk = { nav.openAi(it) },
                    modifier = Modifier.animateItem().staggeredEntrance(2).padding(top = 2.dp),
                )
            }
            sections.forEach { (sectionTitle, entries) ->
                item(key = "section-$sectionTitle") {
                    SectionHeader(stringResource(sectionTitle), Modifier.animateItem())
                }
                items(entries, key = { "entry-${it.title}" }) { entry ->
                    MoreEntryCard(entry, Modifier.animateItem())
                }
            }
        }
    }
}

/** The protagonist: tap anywhere for the chat, the mic for voice, the big button to organise the day. */
@Composable
private fun AiHeroCard(nav: AppNavigator, modifier: Modifier = Modifier) {
    val organisePrompt = stringResource(R.string.today_ai_organize_prompt)
    val heroInteraction = remember { MutableInteractionSource() }
    Card(
        onClick = { nav.openAi() },
        interactionSource = heroInteraction,
        modifier = modifier.fillMaxWidth().pressScale(heroInteraction, pressedScale = 0.99f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.today_ai_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        stringResource(R.string.today_ai_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                val micInteraction = remember { MutableInteractionSource() }
                FilledIconButton(
                    onClick = { nav.openAi(voice = true) },
                    interactionSource = micInteraction,
                    modifier = Modifier.size(48.dp).pressScale(micInteraction, pressedScale = 0.94f),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.today_ai_voice),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val organiseInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = { nav.openAi(organisePrompt) },
                interactionSource = organiseInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).pressScale(organiseInteraction, pressedScale = 0.98f),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.today_ai_organize), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun MoreEntryCard(entry: MoreEntry, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = entry.onClick,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    entry.icon, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    entry.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
