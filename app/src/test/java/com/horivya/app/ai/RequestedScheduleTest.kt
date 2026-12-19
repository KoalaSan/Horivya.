package com.horivya.app.ai

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RequestedScheduleTest {
    private val today = LocalDate.of(2026, 12, 15)
    @Test fun currentMorningNeverMeansTomorrow() {
        assertEquals(today, RequestedSchedule.expectedDate("Esta mañana tengo que estudiar", today))
        assertEquals(today, RequestedSchedule.expectedDate("Study this morning", today))
        assertEquals(today.plusDays(1), RequestedSchedule.expectedDate("Mañana por la mañana estudio", today))
    }

    @Test fun separateDaysDoNotImposeOneDayOnAllActivities() {
        assertNull(RequestedSchedule.expectedDate("Hoy estudio y mañana compro", today))
        assertNull(RequestedSchedule.expectedDate("Mañana estudio y pasado mañana entreno", today))
    }

    @Test fun digitalTimesAndRangesArePreserved() {
        assertTrue(RequestedSchedule.hasExplicitTime("Entrenamiento 17:00"))
        assertTrue(check("Mañana entreno de 17:00 a 18:00", "2026-12-16", "17:00", "18:00"))
        assertFalse(check("Mañana entreno de 17:00 a 18:00", "2026-12-16", "17:00"))
    }
    private fun check(prompt: String, date: String, start: String? = null, end: String? = null) =
        RequestedSchedule.check(prompt, today, AiDateParser.schedule(date, start, end, null), end != null)

    @Test fun aBirthdayCannotSilentlyLoseItsDayOrTimes() {
        val text = "Mañana a las seis tengo un cumpleaños y acaba a las 9"
        assertFalse(check(text, "2025-03-31", "18:00", "21:00"))
        assertFalse(check(text, "2026-12-16"))
        assertFalse(check(text, "2026-12-16", "18:00"))
        assertTrue(check(text, "2026-12-16", "18:00", "21:00"))
    }

    @Test fun reportedHomeworkRequestKeepsTomorrowAfternoonWithoutInventedTime() {
        val text = "Tengo deberes de tecnología informática y matemáticas, organízamelo para la tarde de mañana"
        assertTrue(RequestedSchedule.checkBatch(text, today, LocalDate.of(2026, 12, 16)))
        assertFalse(RequestedSchedule.checkBatch(text, today, today))
        assertFalse(RequestedSchedule.checkBatch(text, today, null))
        assertFalse(RequestedSchedule.hasExplicitTime(text))
        assertTrue(RequestedSchedule.asksAfternoon(text))
        assertTrue(RequestedSchedule.hasExplicitTime("Añade una cita a las cinco"))
        assertFalse(RequestedSchedule.asksMorning(text))
        assertEquals(14 * 60, RequestedSchedule.AFTERNOON_START_MINUTE)
    }

    @Test fun separatesMorningFromTomorrowAndRecognizesWeekdays() {
        assertTrue(check("el jueves por la mañana", "2026-12-17"))
        assertFalse(check("on Thursday at six", "2026-12-16", "18:00"))
        assertTrue(check("day after tomorrow at six", "2026-12-17", "06:00"))
    }

    @Test fun currentAfternoonIsTodayAndSpokenRangesNeedBothTimes() {
        assertTrue(RequestedSchedule.checkBatch("Esta tarde tengo que estudiar", today, today))
        assertTrue(RequestedSchedule.hasExplicitTime("Mañana tengo entrenamiento de cinco a seis"))
        assertFalse(check("Mañana tengo entrenamiento de cinco a seis", "2026-12-16", "17:00"))
        assertTrue(check("Mañana tengo entrenamiento de cinco a seis", "2026-12-16", "17:00", "18:00"))
    }

    @Test fun nextWeekMeansNextMondayOrThatWeekdayNextWeek() {
        // 2026-12-15 is a Tuesday; next Monday is 2026-12-21.
        assertEquals(LocalDate.of(2026, 12, 21), RequestedSchedule.expectedDate("Casa para la semana que viene", today))
        assertEquals(LocalDate.of(2026, 12, 21), RequestedSchedule.expectedDate("Home for next week", today))
        assertEquals(LocalDate.of(2026, 12, 25), RequestedSchedule.expectedDate("El viernes de la semana que viene", today))
        assertEquals(LocalDate.of(2026, 12, 25), RequestedSchedule.expectedDate("Friday next week", today))
        assertTrue(check("Casa para la semana que viene", "2026-12-21"))
        assertFalse(check("Casa para la semana que viene", "2026-12-22"))
        assertTrue(check("Limpiar en casa lo hago mañana", "2026-12-16"))
    }

    @Test fun relativePhrasesResolve() {
        // today = Tuesday 2026-12-15.
        assertEquals(LocalDate.of(2026, 12, 18), RequestedSchedule.expectedDate("dentro de 3 días", today))
        assertEquals(LocalDate.of(2026, 12, 18), RequestedSchedule.expectedDate("in 3 days", today))
        assertEquals(LocalDate.of(2026, 12, 22), RequestedSchedule.expectedDate("en una semana", today))
        assertEquals(LocalDate.of(2026, 12, 22), RequestedSchedule.expectedDate("in a week", today))
        assertEquals(LocalDate.of(2026, 12, 19), RequestedSchedule.expectedDate("este fin de semana", today))
        assertEquals(LocalDate.of(2026, 12, 19), RequestedSchedule.expectedDate("this weekend", today))
        assertEquals(today, RequestedSchedule.expectedDate("esta noche", today))
        assertEquals(today, RequestedSchedule.expectedDate("tonight", today))
    }
}
