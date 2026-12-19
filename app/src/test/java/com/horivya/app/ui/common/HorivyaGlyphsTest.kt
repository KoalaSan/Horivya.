package com.horivya.app.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HorivyaGlyphsTest {

    @Test
    fun everyGlyphBuildsWithPathsOnThe24Grid() {
        val all = HorivyaGlyphs.all
        // 221 own glyphs, filled + outlined.
        assertEquals(442, all.size)
        for (vector in all) {
            assertEquals(24f, vector.viewportWidth, 0.001f)
            assertEquals(24f, vector.viewportHeight, 0.001f)
            assertTrue("${vector.name} has no size", vector.defaultWidth.value > 0f && vector.defaultHeight.value > 0f)
        }
    }

    @Test
    fun navigationPairsUseLeafGlyphs() {
        val pairs = listOf(
            HorivyaIcons.Today, HorivyaIcons.Calendar, HorivyaIcons.Ai,
            HorivyaIcons.Tasks, HorivyaIcons.More, HorivyaIcons.Shopping,
            HorivyaIcons.Routines, HorivyaIcons.Focus, HorivyaIcons.Tutorial,
        )
        for (pair in pairs) {
            assertTrue(pair.selected !== pair.unselected)
            assertTrue(pair.selected.name.endsWith("Leaf"))
        }
    }
}
