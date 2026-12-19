package com.horivya.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LooksOne
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One destination, two weights: [selected] is the filled glyph, [unselected]
 * the outlined one. Navigation uses both (filled = where you are); cards and
 * medallions use [selected] so the main destinations read at a glance.
 */
data class HorivyaIconPair(val selected: ImageVector, val unselected: ImageVector) {
    fun icon(selected: Boolean): ImageVector = if (selected) this.selected else unselected
}

/**
 * Central icon registry (1.0.9, «iconos para todo»): the single place that
 * decides which glyph means what, so the bottom bar, «Más», the AI skills and
 * Settings never drift apart. Everything is Material Symbols via the already
 * bundled material-icons-extended; no new dependency, no emoji as UI.
 */
object HorivyaIcons {
    // Top-level navigation.
    val Today = HorivyaIconPair(Icons.Filled.WbSunny, Icons.Outlined.WbSunny)
    val Calendar = HorivyaIconPair(Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth)
    val Ai = HorivyaIconPair(Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
    val Tasks = HorivyaIconPair(Icons.Filled.Checklist, Icons.Outlined.Checklist)
    val More = HorivyaIconPair(Icons.Filled.GridView, Icons.Outlined.GridView)

    // Destinations reached from «Más».
    val Shopping = HorivyaIconPair(Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart)
    val Routines = HorivyaIconPair(Icons.Filled.Spa, Icons.Outlined.Spa)
    val Focus = HorivyaIconPair(Icons.Filled.Timer, Icons.Outlined.Timer)
    val Insights = HorivyaIconPair(Icons.Filled.Insights, Icons.Outlined.Insights)
    val Reports = HorivyaIconPair(Icons.Filled.Assessment, Icons.Outlined.Assessment)
    val OneStep = HorivyaIconPair(Icons.Filled.LooksOne, Icons.Outlined.LooksOne)
    val Night = HorivyaIconPair(Icons.Filled.Nightlight, Icons.Outlined.Nightlight)
    val Availability = HorivyaIconPair(Icons.Filled.Schedule, Icons.Outlined.Schedule)
    val Planning = HorivyaIconPair(Icons.Filled.Tune, Icons.Outlined.Tune)
    val Templates = HorivyaIconPair(
        Icons.AutoMirrored.Filled.FormatListBulleted,
        Icons.AutoMirrored.Outlined.FormatListBulleted,
    )
    val Backup = HorivyaIconPair(
        Icons.Filled.SettingsBackupRestore,
        Icons.Outlined.SettingsBackupRestore,
    )
    val Settings = HorivyaIconPair(Icons.Filled.Settings, Icons.Outlined.Settings)
    val About = HorivyaIconPair(Icons.Filled.Info, Icons.Outlined.Info)
    val Support = HorivyaIconPair(Icons.Filled.Favorite, Icons.Outlined.Favorite)
    val Tutorial = HorivyaIconPair(Icons.Filled.School, Icons.Outlined.School)

    // Main actions and AI skills.
    val OrganizeDay = HorivyaIconPair(Icons.Filled.Today, Icons.Outlined.Today)
    val WeekReview = HorivyaIconPair(Icons.Filled.CalendarViewWeek, Icons.Outlined.CalendarViewWeek)
    val StudyPlan = HorivyaIconPair(Icons.Filled.School, Icons.Outlined.School)
    val Overwhelmed = HorivyaIconPair(Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement)
    val Voice = HorivyaIconPair(Icons.Filled.Mic, Icons.Outlined.Mic)
    val Search = HorivyaIconPair(Icons.Filled.Search, Icons.Outlined.Search)
}

/** A tonal container and the colour that reads on it, straight from the theme. */
data class HorivyaIconTone(val container: Color, val content: Color)

/**
 * The three rotating medallion tones: primary, secondary and tertiary
 * container (with their on*Container), picked by [index] so a list of cards
 * gets colour variety without any loose hex and in both light and dark.
 */
@Composable
fun horivyaIconTone(index: Int): HorivyaIconTone {
    val colors = MaterialTheme.colorScheme
    return when (Math.floorMod(index, 3)) {
        0 -> HorivyaIconTone(colors.primaryContainer, colors.onPrimaryContainer)
        1 -> HorivyaIconTone(colors.secondaryContainer, colors.onSecondaryContainer)
        else -> HorivyaIconTone(colors.tertiaryContainer, colors.onTertiaryContainer)
    }
}

/**
 * Round (or rounded) tonal tile with a centred icon: the shared medallion of
 * «Más», the AI skills and the Settings section headers. [toneIndex] rotates
 * primary/secondary/tertiary; [containerColor]/[contentColor] override the
 * tone when the medallion sits on an already-tonal card. Decorative by
 * default: the neighbouring text carries the meaning.
 */
@Composable
fun IconMedallion(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    toneIndex: Int = 0,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentDescription: String? = null,
) {
    val tone = horivyaIconTone(toneIndex)
    val container = (containerColor ?: tone.container).copy(alpha = if (enabled) 1f else 0.45f)
    val content = (contentColor ?: tone.content).copy(alpha = if (enabled) 1f else 0.6f)
    Box(
        modifier.size(size).clip(shape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(iconSize))
    }
}
