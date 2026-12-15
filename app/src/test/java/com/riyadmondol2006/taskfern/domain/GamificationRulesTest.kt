package com.riyadmondol2006.taskfern.domain

import com.horivya.app.domain.FocusRestorationPolicy
import com.horivya.app.domain.GamificationRules
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamificationRulesTest {
    @Test fun taskRepeatUsesOccurrenceAndUndoKeepsSameKey() {
        val day = LocalDate.of(2026, 12, 15)
        assertEquals("task:7", GamificationRules.taskKey(7, null))
        assertEquals("task:7:2026-12-15", GamificationRules.taskKey(7, day))
        assertEquals(GamificationRules.taskKey(7, day), GamificationRules.taskKey(7, day))
    }

    @Test fun focusAndRoutineKeysAreStableAndGoalFollowsPlannedTasks() {
        assertEquals("routine:3:2026-12-15", GamificationRules.routineKey(3, LocalDate.of(2026, 12, 15)))
        assertEquals("focus:7:9", GamificationRules.focusKey(7, 9))
        assertEquals(1, GamificationRules.weeklyGoal(0))
        assertEquals(4, GamificationRules.weeklyGoal(4))
    }

    @Test fun restorationDoesNotOverwriteManualChanges() {
        assertTrue(FocusRestorationPolicy.shouldRestore(0, 0))
        assertFalse(FocusRestorationPolicy.shouldRestore(1, 0))
    }
}
