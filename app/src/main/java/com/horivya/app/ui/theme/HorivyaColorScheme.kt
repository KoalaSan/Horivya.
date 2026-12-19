package com.horivya.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Single source of truth for Horivya colour schemes, shared by the app theme and the widgets so
 * they can never diverge again. Pure HSL maths (no Android classes) so unit tests can verify the
 * contrast of every generated scheme on the JVM.
 *
 * Design intent (1.0.7, Material 3 Expressive style on material3 1.3.2): the primary stays vivid
 * and recognisable (Tomi rose looks rose, lavender looks lavender) while its ink — white or a
 * dark tone of the same hue — always clears WCAG 4.5:1. Luminous hues (yellow, cyan, bright
 * green) keep their vivid lightness and take dark ink instead of being muddied to fit white text.
 * The tertiary is derived from the seed by a +32 degree hue rotation (the
 * turquoise of the logo gradient for the leaf green), never a fixed brown.
 * Only truly luminous hues (white ink under 2.6:1, e.g. yellow) keep a bright
 * primary with dark ink; greens darken until white ink and primary-on-surface
 * both clear AA, so the leaf primary reads as text and icon on light surfaces.
 */

/** HSL components of a colour: hue 0..360, saturation/lightness 0..1. */
internal data class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

internal fun Color.toHsl(): Hsl {
    val r = red; val g = green; val b = blue
    val maxC = max(r, max(g, b)); val minC = min(r, min(g, b))
    val lightness = (maxC + minC) / 2f
    if (maxC == minC) return Hsl(0f, 0f, lightness)
    val delta = maxC - minC
    val saturation = if (lightness > 0.5f) delta / (2f - maxC - minC) else delta / (maxC + minC)
    val hue = when (maxC) {
        r -> 60f * (((g - b) / delta) % 6f)
        g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    return Hsl((hue + 360f) % 360f, saturation, lightness)
}

internal fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}

/** A tone of [seed]: same hue, saturation scaled, at the given HSL lightness. */
internal fun tone(seed: Color, lightness: Float, saturationScale: Float = 1f): Color {
    val hsl = seed.toHsl()
    return hslColor(hsl.hue, hsl.saturation * saturationScale, lightness)
}

/** WCAG relative luminance. */
internal fun Color.luminance(): Double {
    fun channel(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue)
}

/** WCAG contrast ratio between two colours, 1.0..21.0. */
internal fun contrastRatio(a: Color, b: Color): Double {
    val la = a.luminance(); val lb = b.luminance()
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

/**
 * Vivid light-mode primary for [seed] plus the ink that goes on it.
 * Starts at a lively lightness; white ink is preferred, but luminous hues keep their lightness
 * and take dark ink when white would need heavy darkening. Either way the pair clears 4.5:1.
 */
internal fun vividPrimary(seed: Color): Pair<Color, Color> {
    val hsl = seed.toHsl()
    val saturation = (hsl.saturation * 1.15f).coerceIn(0.35f, 0.90f)
    val darkInk = hslColor(hsl.hue, min(saturation, 0.60f), 0.10f)
    var lightness = 0.44f
    var primary = hslColor(hsl.hue, saturation, lightness)
    val whiteRatio = contrastRatio(Color.White, primary)
    val darkRatio = contrastRatio(darkInk, primary)
    if (whiteRatio < 4.65 && darkRatio >= 5.2 && whiteRatio < 2.6) return primary to darkInk
    while (contrastRatio(Color.White, primary) < 4.65 && lightness > 0.24f) {
        lightness -= 0.02f
        primary = hslColor(hsl.hue, saturation, lightness)
    }
    return primary to Color.White
}

/** Tertiary seed: the accent hue rotated, so every palette gets its own companion colour. */
internal fun tertiarySeed(seed: Color): Color {
    val hsl = seed.toHsl()
    return hslColor(hsl.hue + 32f, (hsl.saturation * 0.85f).coerceIn(0.30f, 0.75f), 0.42f)
}

/** Full light scheme derived from [seed]; every role material3 1.3.2 exposes is defined. */
fun horivyaLightScheme(seed: Color): ColorScheme {
    val (primary, onPrimary) = vividPrimary(seed)
    val tertiary = tertiarySeed(seed)
    val (tertiaryColor, onTertiary) = vividPrimary(tertiary)
    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = tone(seed, 0.86f, 0.60f),
        onPrimaryContainer = tone(seed, 0.11f),
        inversePrimary = tone(seed, 0.78f, 0.60f),
        secondary = tone(seed, 0.34f, 0.38f),
        onSecondary = Color.White,
        secondaryContainer = tone(seed, 0.88f, 0.34f),
        onSecondaryContainer = tone(seed, 0.12f, 0.38f),
        tertiary = tertiaryColor,
        onTertiary = onTertiary,
        tertiaryContainer = tone(tertiary, 0.86f, 0.55f),
        onTertiaryContainer = tone(tertiary, 0.11f),
        background = tone(seed, 0.972f, 0.34f),
        onBackground = tone(seed, 0.10f, 0.30f),
        surface = tone(seed, 0.972f, 0.34f),
        onSurface = tone(seed, 0.10f, 0.30f),
        surfaceVariant = tone(seed, 0.895f, 0.26f),
        onSurfaceVariant = tone(seed, 0.26f, 0.22f),
        surfaceTint = primary,
        inverseSurface = tone(seed, 0.17f, 0.30f),
        inverseOnSurface = tone(seed, 0.95f, 0.24f),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = tone(seed, 0.44f, 0.14f),
        outlineVariant = tone(seed, 0.76f, 0.16f),
        scrim = tone(seed, 0.06f, 0.30f),
        surfaceBright = tone(seed, 0.982f, 0.30f),
        surfaceDim = tone(seed, 0.905f, 0.30f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = tone(seed, 0.952f, 0.30f),
        surfaceContainer = tone(seed, 0.936f, 0.30f),
        surfaceContainerHigh = tone(seed, 0.918f, 0.28f),
        surfaceContainerHighest = tone(seed, 0.898f, 0.26f),
    )
}

/** Full dark scheme derived from [seed]; AMOLED is applied separately by [amoled]. */
fun horivyaDarkScheme(seed: Color): ColorScheme {
    val tertiary = tertiarySeed(seed)
    return darkColorScheme(
        primary = tone(seed, 0.74f, 0.80f),
        onPrimary = tone(seed, 0.12f),
        // Containers sit a touch higher and less saturated than before (1.0.9):
        // at 0.26/0.85 the Miel container read as muddy brown on near-black.
        primaryContainer = tone(seed, 0.31f, 0.68f),
        onPrimaryContainer = tone(seed, 0.91f, 0.55f),
        inversePrimary = tone(seed, 0.36f),
        secondary = tone(seed, 0.78f, 0.34f),
        onSecondary = tone(seed, 0.14f, 0.34f),
        secondaryContainer = tone(seed, 0.31f, 0.30f),
        onSecondaryContainer = tone(seed, 0.91f, 0.34f),
        tertiary = tone(tertiary, 0.76f, 0.75f),
        onTertiary = tone(tertiary, 0.12f),
        tertiaryContainer = tone(tertiary, 0.31f, 0.68f),
        onTertiaryContainer = tone(tertiary, 0.91f, 0.55f),
        background = tone(seed, 0.062f, 0.26f),
        onBackground = tone(seed, 0.90f, 0.18f),
        surface = tone(seed, 0.062f, 0.26f),
        onSurface = tone(seed, 0.90f, 0.18f),
        surfaceVariant = tone(seed, 0.20f, 0.16f),
        onSurfaceVariant = tone(seed, 0.85f, 0.16f),
        surfaceTint = tone(seed, 0.74f, 0.80f),
        inverseSurface = tone(seed, 0.89f, 0.20f),
        inverseOnSurface = tone(seed, 0.14f, 0.30f),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        outline = tone(seed, 0.58f, 0.12f),
        outlineVariant = tone(seed, 0.27f, 0.14f),
        scrim = Color.Black,
        surfaceBright = tone(seed, 0.19f, 0.20f),
        surfaceDim = tone(seed, 0.05f, 0.26f),
        surfaceContainerLowest = tone(seed, 0.045f, 0.26f),
        surfaceContainerLow = tone(seed, 0.10f, 0.24f),
        surfaceContainer = tone(seed, 0.125f, 0.22f),
        surfaceContainerHigh = tone(seed, 0.16f, 0.20f),
        surfaceContainerHighest = tone(seed, 0.195f, 0.18f),
    )
}

/**
 * Soft harmonisation for dynamic colour: the wallpaper scheme can pair a peach primary with a
 * stray navy secondary/tertiary. Secondary becomes a muted tone of the primary hue and tertiary
 * a hue-rotated companion, keeping the three-accent hierarchy without foreign colours.
 */
fun ColorScheme.harmonised(dark: Boolean): ColorScheme {
    val seed = primary
    val tertiary = tertiarySeed(seed)
    return if (dark) copy(
        secondary = tone(seed, 0.76f, 0.34f),
        onSecondary = tone(seed, 0.14f, 0.34f),
        secondaryContainer = tone(seed, 0.31f, 0.30f),
        onSecondaryContainer = tone(seed, 0.91f, 0.34f),
        tertiary = tone(tertiary, 0.76f, 0.75f),
        onTertiary = tone(tertiary, 0.12f),
        tertiaryContainer = tone(tertiary, 0.31f, 0.68f),
        onTertiaryContainer = tone(tertiary, 0.91f, 0.55f),
        surfaceTint = primary,
    ) else {
        val (tertiaryColor, onTertiary) = vividPrimary(tertiary)
        copy(
            secondary = tone(seed, 0.34f, 0.38f),
            onSecondary = Color.White,
            secondaryContainer = tone(seed, 0.88f, 0.34f),
            onSecondaryContainer = tone(seed, 0.12f, 0.38f),
            tertiary = tertiaryColor,
            onTertiary = onTertiary,
            tertiaryContainer = tone(tertiary, 0.86f, 0.55f),
            onTertiaryContainer = tone(tertiary, 0.11f),
            surfaceTint = primary,
        )
    }
}

/** True black backgrounds for OLED screens; containers stay just above black so cards remain visible. */
fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0D0C),
    surfaceContainer = Color(0xFF111413),
    surfaceContainerHigh = Color(0xFF171A19),
    surfaceContainerHighest = Color(0xFF1D201F),
)

/** Stronger text/outline separation without changing the chosen hue. */
fun ColorScheme.highContrast(dark: Boolean): ColorScheme = copy(
    onBackground = if (dark) Color.White else Color.Black,
    onSurface = if (dark) Color.White else Color.Black,
    onSurfaceVariant = if (dark) Color(0xFFE8ECE9) else Color(0xFF232824),
    outline = if (dark) Color(0xFFB9C2BB) else Color(0xFF4C554E),
    outlineVariant = if (dark) Color(0xFF6E7A70) else Color(0xFF8A958C),
)
