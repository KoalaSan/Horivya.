package com.horivya.app.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
import com.horivya.app.ui.theme.amoled
import com.horivya.app.ui.theme.harmonised
import com.horivya.app.ui.theme.highContrast
import com.horivya.app.ui.theme.horivyaDarkScheme
import com.horivya.app.ui.theme.horivyaLightScheme
import com.horivya.app.ui.theme.seedFor
import com.horivya.app.ui.common.localizedContext

/** The theme settings that affect widgets. */
data class WidgetLook(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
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
private val MediumDay = Color(0xFF96600F)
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
        ThemeMode.SYSTEM -> materialColors(light = horivyaLightScheme(seed).widgetContrast(look, false), dark = horivyaDarkScheme(seed).widgetContrast(look, true))
        ThemeMode.LIGHT -> materialColors(horivyaLightScheme(seed).widgetContrast(look, false))
        ThemeMode.DARK -> materialColors(horivyaDarkScheme(seed).widgetContrast(look, true))
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun dynamicScheme(context: Context, dark: Boolean): ColorScheme =
    (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).harmonised(dark)

private fun ColorScheme.widgetContrast(look: WidgetLook, dark: Boolean): ColorScheme {
    var scheme = this
    if (dark && look.amoledBlack) scheme = scheme.amoled()
    if (look.contrast == ContrastLevel.HIGH) scheme = scheme.highContrast(dark)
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
