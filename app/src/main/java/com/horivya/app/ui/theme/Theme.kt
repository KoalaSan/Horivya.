package com.horivya.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.horivya.app.data.prefs.Accent
import com.horivya.app.data.prefs.ContrastLevel
import com.horivya.app.data.prefs.DensityMode
import com.horivya.app.data.prefs.TextSize
import com.horivya.app.data.prefs.ThemeMode

/** Seed colours of the accent palettes. FERN is the H-hoja logo green
 * (#245C43 forest, turquoise companion) and the app default since 1.1.0. */
fun Accent.seed(): Color = when (this) {
    Accent.FERN -> Color(0xFF245C43)
    Accent.MOSS -> Color(0xFF5B6B2A)
    Accent.OCEAN -> Color(0xFF256A7C)
    Accent.DUSK -> Color(0xFF5A5891)
    Accent.CLAY -> Color(0xFF9A5A3A)
    Accent.TOMI_ROSE -> Color(0xFFC94F63)
    Accent.LAVENDER -> Color(0xFF7A6BC2)
    Accent.CUSTOM -> Color(0xFF245C43)
}

/** Seed from the user's own hue/saturation sliders. */
fun customSeed(hue: Int, saturation: Int): Color =
    hslColor(hue.coerceIn(0, 360).toFloat(), saturation.coerceIn(20, 100) / 100f, 0.42f)

fun seedFor(accent: Accent, customHue: Int, customSaturation: Int): Color =
    if (accent == Accent.CUSTOM) customSeed(customHue, customSaturation) else accent.seed()

/** Colours that carry meaning in the app and stay recognisable in every theme. */
data class HorivyaColors(
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    val overdue: Color,
    val success: Color,
    /** Palette for user-chosen list colours (index stored in the database). */
    val listColors: List<Color>,
)

val LocalHorivyaColors = staticCompositionLocalOf {
    HorivyaColors(
        Color(0xFFC0392B), Color(0xFFD08A1E), Color(0xFF3A7CA5), Color(0xFFB3261E), Color(0xFF245C43), emptyList(),
    )
}

private val listPaletteLight = listOf(
    Color(0xFF245C43), Color(0xFF15917B), Color(0xFF5A5891), Color(0xFF9A5A3A), Color(0xFFB0475E),
    Color(0xFF8A6D1F), Color(0xFF4E6A2C), Color(0xFF4A5C6A),
)
private val listPaletteDark = listOf(
    Color(0xFF8FD3AE), Color(0xFF86CFE0), Color(0xFFC1BFFA), Color(0xFFF0B796), Color(0xFFF4A9B8),
    Color(0xFFE6C66E), Color(0xFFB7D47E), Color(0xFFB2C5D3),
)

val HorivyaTypography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = t.titleSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
        bodyLarge = t.bodyLarge.copy(lineHeight = 24.sp),
        bodyMedium = t.bodyMedium.copy(lineHeight = 21.sp),
        bodySmall = t.bodySmall.copy(lineHeight = 17.sp),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = t.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
        labelSmall = t.labelSmall.copy(fontWeight = FontWeight.Medium),
    )
}

/**
 * Expressive shapes with a leaf lean (1.1.0): the two diagonal corners are
 * generous, the other two tighter, echoing the leaf of the logo on every
 * card, sheet and dialog without hurting readability.
 */
val HorivyaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(topStart = 20.dp, topEnd = 12.dp, bottomEnd = 20.dp, bottomStart = 12.dp),
    large = RoundedCornerShape(topStart = 28.dp, topEnd = 16.dp, bottomEnd = 28.dp, bottomStart = 16.dp),
    extraLarge = RoundedCornerShape(topStart = 36.dp, topEnd = 20.dp, bottomEnd = 36.dp, bottomStart = 20.dp),
    largeIncreased = RoundedCornerShape(topStart = 32.dp, topEnd = 18.dp, bottomEnd = 32.dp, bottomStart = 18.dp),
    extraLargeIncreased = RoundedCornerShape(topStart = 44.dp, topEnd = 24.dp, bottomEnd = 44.dp, bottomStart = 24.dp),
    extraExtraLarge = RoundedCornerShape(topStart = 52.dp, topEnd = 28.dp, bottomEnd = 52.dp, bottomStart = 28.dp),
)

/** Small text used for metadata (due labels, counts). */
val MetaTextStyle: TextStyle @Composable get() = MaterialTheme.typography.labelMedium

@Composable
fun HorivyaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    amoledBlack: Boolean = false,
    accent: Accent = Accent.FERN,
    customHue: Int = 150,
    customSaturation: Int = 55,
    contrast: ContrastLevel = ContrastLevel.NORMAL,
    textSize: TextSize = TextSize.NORMAL,
    densityMode: DensityMode = DensityMode.NORMAL,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        useDynamic && dark -> dynamicDarkColorScheme(context).harmonised(dark = true).let { if (amoledBlack) it.amoled() else it }
        useDynamic -> dynamicLightColorScheme(context).harmonised(dark = false)
        dark -> horivyaDarkScheme(seedFor(accent, customHue, customSaturation)).let { if (amoledBlack) it.amoled() else it }
        else -> horivyaLightScheme(seedFor(accent, customHue, customSaturation))
    }.let { if (contrast == ContrastLevel.HIGH) it.highContrast(dark) else it }
    val semantic = if (dark) {
        HorivyaColors(Color(0xFFFFB4A9), Color(0xFFF2C063), Color(0xFF98CBEF), Color(0xFFFFB4AB), Color(0xFF8FD3AE), listPaletteDark)
    } else {
        HorivyaColors(Color(0xFFC0392B), Color(0xFF96600F), Color(0xFF2F72A0), Color(0xFFB3261E), Color(0xFF245C43), listPaletteLight)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.ui.unit.Density(
        density = baseDensity.density * densityMode.scale,
        fontScale = baseDensity.fontScale * textSize.scale,
    )
    androidx.compose.runtime.CompositionLocalProvider(
        LocalHorivyaColors provides semantic,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity,
    ) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            typography = HorivyaTypography,
            shapes = HorivyaShapes,
            content = content,
        )
    }
}
