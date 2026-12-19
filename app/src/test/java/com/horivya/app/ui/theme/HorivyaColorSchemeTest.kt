package com.horivya.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HorivyaColorSchemeTest {

    private val styleSeeds = listOf(
        "Hoja" to Color(0xFF245C43),
        "Tomi" to Color(0xFFC94F63),
        "Oceano" to Color(0xFF256A7C),
        "Lavanda" to Color(0xFF7A6BC2),
        "Miel" to Color(0xFF9A5A3A),
    )

    private fun assertPair(name: String, fg: Color, bg: Color, min: Double = 4.5) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$name contrast $ratio < $min", ratio >= min)
    }

    @Test
    fun lightSchemesClearContrastOnKeyPairs() {
        for ((name, seed) in styleSeeds) {
            val s = horivyaLightScheme(seed)
            assertPair("$name onPrimary/primary", s.onPrimary, s.primary)
            assertPair("$name onPrimaryContainer", s.onPrimaryContainer, s.primaryContainer)
            assertPair("$name onSecondary/secondary", s.onSecondary, s.secondary)
            assertPair("$name onSecondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
            assertPair("$name onTertiary/tertiary", s.onTertiary, s.tertiary)
            assertPair("$name onTertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer)
            assertPair("$name onSurface/surface", s.onSurface, s.surface)
            assertPair("$name onSurfaceVariant/surface", s.onSurfaceVariant, s.surface)
            assertPair("$name onSurfaceVariant/containerHigh", s.onSurfaceVariant, s.surfaceContainerHigh)
            assertPair("$name onError/error", s.onError, s.error)
        }
    }

    @Test
    fun darkSchemesClearContrastOnKeyPairs() {
        for ((name, seed) in styleSeeds) {
            val s = horivyaDarkScheme(seed)
            assertPair("$name dark onPrimary/primary", s.onPrimary, s.primary)
            assertPair("$name dark onPrimaryContainer", s.onPrimaryContainer, s.primaryContainer)
            assertPair("$name dark onSecondary/secondary", s.onSecondary, s.secondary)
            assertPair("$name dark onSecondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
            assertPair("$name dark onTertiary/tertiary", s.onTertiary, s.tertiary)
            assertPair("$name dark onTertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer)
            assertPair("$name dark onSurface/surface", s.onSurface, s.surface)
            assertPair("$name dark onSurface/containerLow", s.onSurface, s.surfaceContainerLow)
            assertPair("$name dark onSurfaceVariant/surface", s.onSurfaceVariant, s.surface)
            assertPair("$name dark onSurfaceVariant/containerHigh", s.onSurfaceVariant, s.surfaceContainerHigh)
        }
    }

    @Test
    fun customYellowAndCyanSeedsClearContrast() {
        // The old generation gave white-on-yellow 3.04:1; luminous hues now take dark ink.
        for (hue in listOf(45, 60, 90, 150, 180, 200)) {
            val seed = customSeed(hue, 100)
            val s = horivyaLightScheme(seed)
            assertPair("hue $hue onPrimary/primary", s.onPrimary, s.primary)
            assertPair("hue $hue onSecondary/secondary", s.onSecondary, s.secondary)
            assertPair("hue $hue onTertiary/tertiary", s.onTertiary, s.tertiary)
        }
    }

    @Test
    fun everyCustomHueClearsPrimaryContrast() {
        for (hue in 0..360 step 10) {
            for (saturation in listOf(20, 55, 100)) {
                val s = horivyaLightScheme(customSeed(hue, saturation))
                assertPair("hue $hue sat $saturation", s.onPrimary, s.primary)
            }
        }
    }

    @Test
    fun tertiaryIsDerivedFromSeedNotFixedBrown() {
        val rose = horivyaLightScheme(Color(0xFFC94F63))
        val ocean = horivyaLightScheme(Color(0xFF256A7C))
        assertTrue("tertiary must differ per seed", rose.tertiary != ocean.tertiary)
        val seedHue = Color(0xFFC94F63).toHsl().hue
        val tertiaryHue = rose.tertiary.toHsl().hue
        val rotated = (seedHue + 32f) % 360f
        val diff = abs(((tertiaryHue - rotated + 540f) % 360f) - 180f)
        assertTrue("tertiary hue $tertiaryHue should be seed+32 ($rotated)", diff < 12f)
    }

    @Test
    fun vividPrimaryKeepsSeedHue() {
        for ((name, seed) in styleSeeds) {
            val (primary, _) = vividPrimary(seed)
            val diff = abs(((primary.toHsl().hue - seed.toHsl().hue + 540f) % 360f) - 180f)
            assertTrue("$name primary hue drifted $diff", diff < 2f)
            assertTrue("$name primary too dark to be vivid", primary.toHsl().lightness >= 0.30f)
        }
    }

    @Test
    fun amoledAndPrimaryOnSurfaceClearContrast() {
        for ((name, seed) in styleSeeds) {
            val light = horivyaLightScheme(seed)
            assertPair("$name light primary/surface", light.primary, light.surface, min = 4.4)
            assertPair("$name light outline/surface", light.outline, light.surface, min = 3.0)
            val amoled = horivyaDarkScheme(seed).amoled()
            assertPair("$name amoled onSurface/surface", amoled.onSurface, amoled.surface)
            assertPair("$name amoled onSurface/container", amoled.onSurface, amoled.surfaceContainer)
            assertPair("$name amoled onPrimaryContainer", amoled.onPrimaryContainer, amoled.primaryContainer)
            assertPair("$name amoled primary/surface", amoled.primary, amoled.surface, min = 3.0)
        }
    }

    @Test
    fun leafGreenIsTheDefaultAppearance() {
        val defaults = com.horivya.app.data.prefs.Settings()
        assertTrue("dynamic colour must be off by default", !defaults.dynamicColor)
        assertTrue(
            "default accent must be the leaf green",
            defaults.accent == com.horivya.app.data.prefs.Accent.FERN,
        )
        assertTrue(
            "fern seed must be the logo forest green",
            com.horivya.app.data.prefs.Accent.FERN.seed() == Color(0xFF245C43),
        )
    }

    @Test
    fun mediumPriorityClearsTextContrastOnLightSurface() {
        assertPair("priorityMedium", Color(0xFF96600F), Color.White)
    }
}
