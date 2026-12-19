package com.horivya.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Pure points-widget rules: the logical-day streak and the weekly-goal fraction Progress also shows. */
class WidgetPointsTest {
    // A Thursday.
    private val today = LocalDate.of(2026, 10, 29)

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val days = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(4))
        assertEquals(3, WidgetModels.pointsStreak(days, today))
    }

    @Test
    fun streakSurvivesATodayWithNoPointsYet() {
        val days = setOf(today.minusDays(1), today.minusDays(2))
        assertEquals(2, WidgetModels.pointsStreak(days, today))
    }

    @Test
    fun streakIsZeroWhenNeitherTodayNorYesterdayEarned() {
        assertEquals(0, WidgetModels.pointsStreak(emptySet(), today))
        assertEquals(0, WidgetModels.pointsStreak(setOf(today.minusDays(2), today.minusDays(3)), today))
    }

    @Test
    fun weekProgressIsClampedAndGoalReachedAtTheGoal() {
        val model = PointsModel(todayPoints = 1, weekPoints = 5, weeklyGoal = 8, streakDays = 2, totalPoints = 42)
        assertEquals(0.625f, model.weekProgress, 1e-6f)
        assertFalse(model.goalReached)
        assertFalse(model.isEmpty)

        val done = model.copy(weekPoints = 9)
        assertEquals(1f, done.weekProgress, 0f)
        assertTrue(done.goalReached)

        val empty = PointsModel(0, 0, 1, 0, 0)
        assertEquals(0f, empty.weekProgress, 0f)
        assertFalse(empty.goalReached)
        assertTrue(empty.isEmpty)
    }
}
