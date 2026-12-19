package com.horivya.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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

private fun pair(glyph: (Boolean) -> ImageVector): HorivyaIconPair =
    HorivyaIconPair(glyph(true), glyph(false))

/**
 * Central icon registry (1.1.0): the single place that decides which glyph
 * means what, so the bottom bar, «Más», the AI skills, Settings, categories
 * and the tutorial never drift apart. Every glyph is Horivya's own drawing
 * from [HorivyaGlyphs] — rounded stroke, leaf accent — with no Material
 * icons anywhere in the app and no emoji as UI.
 */
object HorivyaIcons {
    // Top-level navigation.
    val Today = pair { if (it) HorivyaGlyphs.Filled.SunLeaf else HorivyaGlyphs.Outlined.SunLeaf }
    val Calendar = pair { if (it) HorivyaGlyphs.Filled.CalendarLeaf else HorivyaGlyphs.Outlined.CalendarLeaf }
    val Ai = pair { if (it) HorivyaGlyphs.Filled.SparkleLeaf else HorivyaGlyphs.Outlined.SparkleLeaf }
    val Tasks = pair { if (it) HorivyaGlyphs.Filled.ChecklistLeaf else HorivyaGlyphs.Outlined.ChecklistLeaf }
    val More = pair { if (it) HorivyaGlyphs.Filled.GridLeaf else HorivyaGlyphs.Outlined.GridLeaf }

    // Destinations reached from «Más».
    val Shopping = pair { if (it) HorivyaGlyphs.Filled.CartLeaf else HorivyaGlyphs.Outlined.CartLeaf }
    val Routines = pair { if (it) HorivyaGlyphs.Filled.SpaLeaf else HorivyaGlyphs.Outlined.SpaLeaf }
    val Focus = pair { if (it) HorivyaGlyphs.Filled.TimerLeaf else HorivyaGlyphs.Outlined.TimerLeaf }
    val Insights = pair { if (it) HorivyaGlyphs.Filled.ChartLeaf else HorivyaGlyphs.Outlined.ChartLeaf }
    val Reports = pair { if (it) HorivyaGlyphs.Filled.Assessment else HorivyaGlyphs.Outlined.Assessment }
    val OneStep = pair { if (it) HorivyaGlyphs.Filled.OneLeaf else HorivyaGlyphs.Outlined.OneLeaf }
    val Night = pair { if (it) HorivyaGlyphs.Filled.MoonLeaf else HorivyaGlyphs.Outlined.MoonLeaf }
    val Availability = pair { if (it) HorivyaGlyphs.Filled.ClockLeaf else HorivyaGlyphs.Outlined.ClockLeaf }
    val Planning = pair { if (it) HorivyaGlyphs.Filled.TuneLeaf else HorivyaGlyphs.Outlined.TuneLeaf }
    val Templates = pair { if (it) HorivyaGlyphs.Filled.ListLeaf else HorivyaGlyphs.Outlined.ListLeaf }
    val Backup = pair { if (it) HorivyaGlyphs.Filled.BackupLeaf else HorivyaGlyphs.Outlined.BackupLeaf }
    val Settings = pair { if (it) HorivyaGlyphs.Filled.GearLeaf else HorivyaGlyphs.Outlined.GearLeaf }
    val About = pair { if (it) HorivyaGlyphs.Filled.InfoLeaf else HorivyaGlyphs.Outlined.InfoLeaf }
    val Support = pair { if (it) HorivyaGlyphs.Filled.HeartLeaf else HorivyaGlyphs.Outlined.HeartLeaf }
    val Tutorial = pair { if (it) HorivyaGlyphs.Filled.CapLeaf else HorivyaGlyphs.Outlined.CapLeaf }

    // Main actions and AI skills.
    val OrganizeDay = pair { if (it) HorivyaGlyphs.Filled.CalendarLeaf else HorivyaGlyphs.Outlined.CalendarLeaf }
    val WeekReview = pair { if (it) HorivyaGlyphs.Filled.WeekLeaf else HorivyaGlyphs.Outlined.WeekLeaf }
    val StudyPlan = pair { if (it) HorivyaGlyphs.Filled.CapLeaf else HorivyaGlyphs.Outlined.CapLeaf }
    val Overwhelmed = pair { if (it) HorivyaGlyphs.Filled.SpaLeaf else HorivyaGlyphs.Outlined.SpaLeaf }
    val Voice = pair { if (it) HorivyaGlyphs.Filled.MicLeaf else HorivyaGlyphs.Outlined.MicLeaf }
    val Search = pair { if (it) HorivyaGlyphs.Filled.SearchLeaf else HorivyaGlyphs.Outlined.SearchLeaf }

    // Categories and common actions, same leaf language.
    val Home = pair { if (it) HorivyaGlyphs.Filled.HomeLeaf else HorivyaGlyphs.Outlined.HomeLeaf }
    val Work = pair { if (it) HorivyaGlyphs.Filled.FolderLeaf else HorivyaGlyphs.Outlined.FolderLeaf }
    val Health = pair { if (it) HorivyaGlyphs.Filled.HeartLeaf else HorivyaGlyphs.Outlined.HeartLeaf }
    val Money = pair { if (it) HorivyaGlyphs.Filled.WalletLeaf else HorivyaGlyphs.Outlined.WalletLeaf }
    val Study = pair { if (it) HorivyaGlyphs.Filled.BookLeaf else HorivyaGlyphs.Outlined.BookLeaf }
    val Add = pair { if (it) HorivyaGlyphs.Filled.Add else HorivyaGlyphs.Outlined.Add }
    val Check = pair { if (it) HorivyaGlyphs.Filled.CheckCircle else HorivyaGlyphs.Outlined.CheckCircle }
    val Edit = pair { if (it) HorivyaGlyphs.Filled.PencilLeaf else HorivyaGlyphs.Outlined.PencilLeaf }
    val Delete = pair { if (it) HorivyaGlyphs.Filled.TrashLeaf else HorivyaGlyphs.Outlined.TrashLeaf }
    val Flag = pair { if (it) HorivyaGlyphs.Filled.FlagLeaf else HorivyaGlyphs.Outlined.FlagLeaf }
    val Star = pair { if (it) HorivyaGlyphs.Filled.StarLeaf else HorivyaGlyphs.Outlined.StarLeaf }
    val Camera = pair { if (it) HorivyaGlyphs.Filled.CameraLeaf else HorivyaGlyphs.Outlined.CameraLeaf }
    val Pin = pair { if (it) HorivyaGlyphs.Filled.PinLeaf else HorivyaGlyphs.Outlined.PinLeaf }
    val Archive = pair { if (it) HorivyaGlyphs.Filled.ArchiveLeaf else HorivyaGlyphs.Outlined.ArchiveLeaf }
    val Bell = pair { if (it) HorivyaGlyphs.Filled.BellLeaf else HorivyaGlyphs.Outlined.BellLeaf }
    val Shield = pair { if (it) HorivyaGlyphs.Filled.ShieldLeaf else HorivyaGlyphs.Outlined.ShieldLeaf }
    val Person = pair { if (it) HorivyaGlyphs.Filled.PersonLeaf else HorivyaGlyphs.Outlined.PersonLeaf }
    val Palette = pair { if (it) HorivyaGlyphs.Filled.PaletteLeaf else HorivyaGlyphs.Outlined.PaletteLeaf }
    val Leaf = pair { if (it) HorivyaGlyphs.Filled.Leaf else HorivyaGlyphs.Outlined.Leaf }
}

/** A tonal container and the colour that reads on it, straight from the theme. */
data class HorivyaIconTone(val container: Color, val content: Color)

/**
 * The three rotating medallion tones: primary, secondary and tertiary
 * container (with their on*Container), picked by [index] so a list of cards
 * gets colour variety without any loose hex and in both light and dark.
 * With the leaf-green default they read forest, sage and turquoise.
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
 * The leaf medallion shape: two generous corners and two tight ones, like
 * the leaf of the logo. Used by medallions and empty states so the identity
 * shows in the geometry, not only in the colour.
 */
val HorivyaLeafShape: Shape = RoundedCornerShape(
    topStartPercent = 42, topEndPercent = 16, bottomEndPercent = 42, bottomStartPercent = 16,
)

/**
 * Leaf-shaped tonal tile with a centred icon: the shared medallion of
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
    shape: Shape = HorivyaLeafShape,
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
