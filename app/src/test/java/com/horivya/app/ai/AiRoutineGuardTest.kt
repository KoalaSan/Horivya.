package com.horivya.app.ai

import com.horivya.app.domain.recurrence.RecurrenceRule
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRoutineGuardTest {

    @Test
    fun recurringCodeCarriesFrequencyIntervalWeekdaysAndPaused() {
        val rule = RecurrenceRule.weekly(2, DayOfWeek.MONDAY, DayOfWeek.FRIDAY).copy(paused = true)
        val code = AiRoutineGuard.recurringCode(rule)
        assertTrue(code.startsWith("RECURRING|WEEKLY|2|"))
        assertTrue(code.endsWith("|1"))
    }

    @Test
    fun routineCodeCarriesWeekdaysAndPaused() {
        assertEquals("ROUTINE|127|0", AiRoutineGuard.routineCode(0x7F, paused = false))
        assertEquals("ROUTINE|21|1", AiRoutineGuard.routineCode(21, paused = true))
    }

    @Test
    fun clashWithRoutineProposesNextFreeStart() {
        // Gym routine 18:00-18:30, moving a 30 min task to 18:15 clashes; free at 18:30.
        val clash = AiRoutineGuard.clash(18 * 60 + 15, 30, listOf(AiRoutineGuard.Block("Gimnasio", 18 * 60, 18 * 60 + 30)))
        assertEquals("Gimnasio", clash?.block?.label)
        assertEquals(18 * 60 + 30, clash?.alternativeStartMinute)
    }

    @Test
    fun alternativeSkipsBackToBackBlocks() {
        val blocks = listOf(
            AiRoutineGuard.Block("Trabajo", 9 * 60, 17 * 60),
            AiRoutineGuard.Block("Clase", 17 * 60, 18 * 60),
        )
        val clash = AiRoutineGuard.clash(16 * 60, 60, blocks)
        assertEquals(18 * 60, clash?.alternativeStartMinute)
    }

    @Test
    fun backToBackIsNotAClashAndFullEveningHasNoAlternative() {
        assertNull(AiRoutineGuard.clash(18 * 60 + 30, 30, listOf(AiRoutineGuard.Block("Gimnasio", 18 * 60, 18 * 60 + 30))))
        val clash = AiRoutineGuard.clash(21 * 60, 60, listOf(AiRoutineGuard.Block("Cena", 20 * 60, 22 * 60)))
        assertNull(clash?.alternativeStartMinute)
    }

    @Test
    fun clashCodeSanitisesLabel() {
        val code = AiRoutineGuard.clashCode(AiRoutineGuard.Clash(AiRoutineGuard.Block("a|b\nc", 60, 120), 120))
        assertEquals("CLASH|a b c|60|120|120", code)
    }
}
