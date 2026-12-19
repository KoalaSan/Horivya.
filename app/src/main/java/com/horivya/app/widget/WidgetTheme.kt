package com.horivya.app.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders as materialColors
import androidx.glance.unit.ColorProvider
import com.horivya.app.HorivyaApp
import com.horivya.app.data.prefs.Accent
import com.horivya.app.data.prefs.Settings
import com.horivya.app.data.prefs.ThemeMode
import com.horivya.app.data.prefs.ContrastLevel
import com.horivya.app.ui.theme.seedFor
import com.horivya.app.ui.common.localizedContext

/** The theme settings that affect widgets. */
data class WidgetLook(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accent: Accent = Accent.FERN,
    val customHue: Int = 150,
    val customSaturation: Int = 55,
    val amoledBlack: Boolean = false,
    val contrast: ContrastLevel = ContrastLevel.NORMAL,
) {
    companion object {
        fun from(settings: Settings) = WidgetLook(
            settings.themeMode, settings.dynamicColor, settings.accent,
            settings.customHue, settings.customSaturation, settings.amoledBlack, settings.contrast,
        )

        suspend fun load(context: Context): WidgetLook =
            from((context.applicationContext as HorivyaApp).container.settings.current())
    }
}

/** Colours with a fixed meaning (priority flags) in the current light/dark choice. */
data class WidgetAccents(val priorityHigh: ColorProvider, val priorityMedium: ColorProvider, val priorityLow: ColorProvider) {
    fun priority(priority: Int): ColorProvider? = when (priority) {
        3 -> priorityHigh
        2 -> priorityMedium
        1 -> priorityLow
        else -> null
    }
}

val LocalWidgetAccents = staticCompositionLocalOf { accentsFor(ThemeMode.SYSTEM) }

private val HighDay = Color(0xFFC0392B)
private val HighNight = Color(0xFFFFB4A9)
private val MediumDay = Color(0xFFB7771A)
private val MediumNight = Color(0xFFF2C063)
private val LowDay = Color(0xFF2F72A0)
private val LowNight = Color(0xFF98CBEF)

private fun pick(mode: ThemeMode, day: Color, night: Color): ColorProvider = when (mode) {
    ThemeMode.SYSTEM -> ColorProvider(day = day, night = night)
    ThemeMode.LIGHT -> ColorProvider(day)
    ThemeMode.DARK -> ColorProvider(night)
}

private fun accentsFor(mode: ThemeMode) = WidgetAccents(
    priorityHigh = pick(mode, HighDay, HighNight),
    priorityMedium = pick(mode, MediumDay, MediumNight),
    priorityLow = pick(mode, LowDay, LowNight),
)

/**
 * Material You colours on Android 12+ when dynamic colour is on, otherwise the app's accent palette; light, dark or
 * following the system as set in the app.
 */
fun widgetColors(context: Context, look: WidgetLook): ColorProviders {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && look.dynamicColor) {
        if (look.mode == ThemeMode.SYSTEM) {
            return materialColors(light = dynamicScheme(context, dark = false), dark = dynamicScheme(context, dark = true))
        }
        return materialColors(dynamicScheme(context, dark = look.mode == ThemeMode.DARK))
    }
    val seed = seedFor(look.accent, look.customHue, look.customSaturation)
    return when (look.mode) {
        ThemeMode.SYSTEM -> materialColors(light = brandLightScheme(seed).widgetContrast(look, false), dark = brandDarkScheme(seed).widgetContrast(look, true))
        ThemeMode.LIGHT -> materialColors(brandLightScheme(seed).widgetContrast(look, false))
        ThemeMode.DARK -> materialColors(brandDarkScheme(seed).widgetContrast(look, true))
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun dynamicScheme(context: Context, dark: Boolean): ColorScheme =
    (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).let {
        // As in the app theme: selections follow the primary, never a stray navy secondary.
        it.copy(secondary = it.primary, onSecondary = it.onPrimary,
            secondaryContainer = it.primaryContainer, onSecondaryContainer = it.onPrimaryContainer)
    }

/** A tone of [seed] at the given HSL lightness, as the app theme builds its accent palettes. */
private fun tone(seed: Color, lightness: Float, saturationScale: Float = 1f): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    hsl[1] = (hsl[1] * saturationScale).coerceIn(0f, 1f)
    hsl[2] = lightness
    return Color(ColorUtils.HSLToColor(hsl))
}

internal fun brandLightScheme(seed: Color): ColorScheme = lightColorScheme(
    primary = tone(seed, 0.30f),
    onPrimary = Color.White,
    primaryContainer = tone(seed, 0.87f, 0.55f),
    onPrimaryContainer = tone(seed, 0.12f),
    secondary = tone(seed, 0.35f, 0.25f),
    onSecondary = Color.White,
    secondaryContainer = tone(seed, 0.89f, 0.30f),
    onSecondaryContainer = tone(seed, 0.13f, 0.30f),
    tertiary = Color(0xFF7A5A2E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF8DDB5),
    onTertiaryContainer = Color(0xFF2A1800),
    background = tone(seed, 0.975f, 0.20f),
    onBackground = Color(0xFF191C1A),
    surface = tone(seed, 0.975f, 0.20f),
    onSurface = Color(0xFF191C1A),
    surfaceVariant = tone(seed, 0.90f, 0.15f),
    onSurfaceVariant = Color(0xFF414943),
    outline = Color(0xFF717973),
    outlineVariant = Color(0xFFC1C9C2),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFF9DEDC),
)

internal fun brandDarkScheme(seed: Color): ColorScheme = darkColorScheme(
    primary = tone(seed, 0.72f, 0.55f),
    onPrimary = tone(seed, 0.13f),
    primaryContainer = tone(seed, 0.24f),
    onPrimaryContainer = tone(seed, 0.88f, 0.55f),
    secondary = tone(seed, 0.75f, 0.25f),
    onSecondary = tone(seed, 0.15f, 0.30f),
    secondaryContainer = tone(seed, 0.25f, 0.20f),
    onSecondaryContainer = tone(seed, 0.88f, 0.30f),
    tertiary = Color(0xFFE9C08B),
    onTertiary = Color(0xFF442B05),
    tertiaryContainer = Color(0xFF5E4119),
    onTertiaryContainer = Color(0xFFFFDDB4),
    background = tone(seed, 0.065f, 0.15f),
    onBackground = Color(0xFFE1E3DF),
    surface = tone(seed, 0.11f, 0.13f),
    onSurface = Color(0xFFE1E3DF),
    surfaceVariant = tone(seed, 0.20f, 0.10f),
    onSurfaceVariant = Color(0xFFC1C9C2),
    outline = Color(0xFF8B938C),
    outlineVariant = Color(0xFF414943),
    error = Color(0xFFF2B8B5),
    errorContainer = Color(0xFF8C1D18),
)

private fun ColorScheme.widgetContrast(look: WidgetLook, dark: Boolean): ColorScheme {
    var scheme = this
    if (dark && look.amoledBlack) {
        scheme = scheme.copy(
            background = Color.Black, surface = Color.Black,
            surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0B0D0C),
            surfaceContainer = Color(0xFF111413), surfaceContainerHigh = Color(0xFF171A19),
            surfaceContainerHighest = Color(0xFF1D201F),
        )
    }
    if (look.contrast == ContrastLevel.HIGH) {
        scheme = scheme.copy(
            onBackground = if (dark) Color.White else Color.Black,
            onSurface = if (dark) Color.White else Color.Black,
            onSurfaceVariant = if (dark) Color(0xFFE8ECE9) else Color(0xFF232824),
            outline = if (dark) Color(0xFFB9C2BB) else Color(0xFF4C554E),
        )
    }
    return scheme
}

@Composable
fun HorivyaWidgetTheme(look: WidgetLook, content: @Composable () -> Unit) {
    val context = localizedContext(LocalContext.current)
    val colors = remember(look) { widgetColors(context, look) }
    val accents = remember(look.mode) { accentsFor(look.mode) }
    GlanceTheme(colors = colors) {
        CompositionLocalProvider(LocalWidgetAccents provides accents, content = content)
    }
}
