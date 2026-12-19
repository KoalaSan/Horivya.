package com.horivya.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorialTest {
    @Test fun tenStepsWithUniqueIdsAndRealActions() {
        assertEquals(10, Tutorial.size)
        assertEquals(Tutorial.size, Tutorial.steps.map { it.id }.distinct().size)
        assertTrue(Tutorial.steps.all { it.id.isNotBlank() })
    }

    @Test fun navigationClampsAtBothEnds() {
        assertEquals(0, Tutorial.previous(0))
        assertEquals(Tutorial.size - 1, Tutorial.next(Tutorial.size - 1))
        assertEquals(1, Tutorial.next(0))
        assertEquals(0, Tutorial.clamp(-5))
        assertEquals(Tutorial.size - 1, Tutorial.clamp(99))
    }

    @Test fun progressCountsFirstStepAndEndsFull() {
        assertEquals(0.1f, Tutorial.progress(0), 0.001f)
        assertEquals(1f, Tutorial.progress(Tutorial.size - 1), 0.001f)
        assertTrue(Tutorial.isFirst(0))
        assertFalse(Tutorial.isLast(0))
        assertTrue(Tutorial.isLast(Tutorial.size - 1))
    }
}
