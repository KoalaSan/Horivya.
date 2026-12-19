package com.horivya.app.ui.ai

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.domain.AiSkill
import com.horivya.app.ui.common.HorivyaIcons
import com.horivya.app.ui.common.IconMedallion
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.staggeredEntrance

/** Título localizado de cada habilidad. */
fun aiSkillTitleRes(skill: AiSkill): Int = when (skill) {
    AiSkill.ORGANIZE_DAY -> R.string.skill106_organize_day
    AiSkill.WEEK_REVIEW -> R.string.skill106_week_review
    AiSkill.SMART_SHOPPING -> R.string.skill106_smart_shopping
    AiSkill.STUDY_PLAN -> R.string.skill106_study_plan
    AiSkill.LOW_DAY -> R.string.skill106_low_day
    AiSkill.OVERWHELMED -> R.string.skill106_overwhelmed
    AiSkill.NIGHT_REVIEW -> R.string.skill106_night_review
    AiSkill.ROUTINES -> R.string.skill106_routines
    AiSkill.VOICE_TO_TASKS -> R.string.skill106_voice_to_tasks
    AiSkill.SEARCH_ALL -> R.string.skill106_search_all
}

/** Descripción honesta y corta de qué hace cada habilidad. */
fun aiSkillDescRes(skill: AiSkill): Int = when (skill) {
    AiSkill.ORGANIZE_DAY -> R.string.skill106_organize_day_desc
    AiSkill.WEEK_REVIEW -> R.string.skill106_week_review_desc
    AiSkill.SMART_SHOPPING -> R.string.skill106_smart_shopping_desc
    AiSkill.STUDY_PLAN -> R.string.skill106_study_plan_desc
    AiSkill.LOW_DAY -> R.string.skill106_low_day_desc
    AiSkill.OVERWHELMED -> R.string.skill106_overwhelmed_desc
    AiSkill.NIGHT_REVIEW -> R.string.skill106_night_review_desc
    AiSkill.ROUTINES -> R.string.skill106_routines_desc
    AiSkill.VOICE_TO_TASKS -> R.string.skill106_voice_to_tasks_desc
    AiSkill.SEARCH_ALL -> R.string.skill106_search_all_desc
}

/**
 * Prompt especializado que cae en el borrador, o null cuando la habilidad
 * abre una pantalla real. Día flojo y saturado reutilizan los prompts de la
 * 1.0.5 tal cual, sin duplicarlos.
 */
fun aiSkillPromptRes(skill: AiSkill): Int? = when (skill) {
    AiSkill.ORGANIZE_DAY -> R.string.skill106_organize_day_prompt
    AiSkill.WEEK_REVIEW -> R.string.skill106_week_review_prompt
    AiSkill.SMART_SHOPPING -> R.string.skill106_smart_shopping_prompt
    AiSkill.STUDY_PLAN -> R.string.skill106_study_plan_prompt
    AiSkill.LOW_DAY -> R.string.day105_easy_prompt
    AiSkill.OVERWHELMED -> R.string.day105_overwhelmed_prompt
    AiSkill.VOICE_TO_TASKS -> R.string.skill106_voice_to_tasks_prompt
    AiSkill.NIGHT_REVIEW, AiSkill.ROUTINES, AiSkill.SEARCH_ALL -> null
}

/** Filled glyph from the central registry, so skills match navigation and «Más». */
fun aiSkillIcon(skill: AiSkill): ImageVector = when (skill) {
    AiSkill.ORGANIZE_DAY -> HorivyaIcons.OrganizeDay.selected
    AiSkill.WEEK_REVIEW -> HorivyaIcons.WeekReview.selected
    AiSkill.SMART_SHOPPING -> HorivyaIcons.Shopping.selected
    AiSkill.STUDY_PLAN -> HorivyaIcons.StudyPlan.selected
    AiSkill.LOW_DAY -> HorivyaIcons.Routines.selected
    AiSkill.OVERWHELMED -> HorivyaIcons.Overwhelmed.selected
    AiSkill.NIGHT_REVIEW -> HorivyaIcons.Night.selected
    AiSkill.ROUTINES -> HorivyaIcons.Ai.selected
    AiSkill.VOICE_TO_TASKS -> HorivyaIcons.Voice.selected
    AiSkill.SEARCH_ALL -> HorivyaIcons.Search.selected
}

/**
 * Sección «Habilidades» de la pantalla de IA (1.0.6): tarjetas tocables en
 * dos columnas, solo con las habilidades activas. Si no queda ninguna, un
 * estado vacío honesto lleva a Ajustes a reactivarlas.
 */
@Composable
fun AiSkillsSection(
    activeSkills: List<AiSkill>,
    enabled: Boolean,
    onSkill: (AiSkill) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(
            stringResource(R.string.skill106_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.skill106_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        if (activeSkills.isEmpty()) {
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.skill106_none_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.skill106_none_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.skill106_open_settings))
                    }
                }
            }
        } else {
            activeSkills.chunked(2).forEachIndexed { rowIndex, row ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEachIndexed { columnIndex, skill ->
                        AiSkillCard(
                            skill = skill,
                            tone = rowIndex * 2 + columnIndex,
                            enabled = enabled,
                            onClick = { onSkill(skill) },
                            modifier = Modifier.weight(1f)
                                .staggeredEntrance(rowIndex * 2 + columnIndex + 1),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AiSkillCard(
    skill: AiSkill,
    tone: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    // Neutral card + tonal medallion: the old tonal card with a surfaceContainerLowest
    // disc turned near-black in dark themes and swallowed the icon (1.0.9 fix).
    Card(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = modifier.heightIn(min = 96.dp).pressScale(interaction, pressedScale = 0.97f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconMedallion(
                aiSkillIcon(skill),
                toneIndex = tone,
                size = 36.dp,
                iconSize = 20.dp,
            )
            Text(
                stringResource(aiSkillTitleRes(skill)),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(aiSkillDescRes(skill)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
