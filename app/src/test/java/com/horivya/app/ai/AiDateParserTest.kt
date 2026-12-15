package com.horivya.app.ai

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AiDateParserTest {
    @Test fun acceptsIsoDateTimeFromTool() {
        assertEquals(LocalDate.of(2025, 3, 31), AiDateParser.parse("2025-03-31T18:00:00"))
    }

    @Test fun acceptsSpanishNumericDate() {
        assertEquals(LocalDate.of(2026, 12, 15), AiDateParser.parse("15/12/2026"))
    }

    @Test fun acceptsTwentyFourHourTime() {
        assertEquals(18, AiDateParser.parseTime("18:00").hour)
    }

    @Test fun combinedTimestampKeepsStartAcrossMidnight() {
        val schedule = AiDateParser.schedule("2026-12-16T23:30:00", null, "01:00", null)
        assertEquals(LocalDate.of(2026, 12, 16), schedule.date)
        assertEquals(java.time.LocalTime.of(23, 30), schedule.start)
        assertEquals(90, schedule.minutes)
    }

    @Test fun rejectsInvalidOrContradictorySchedules() {
        listOf(
            listOf("31/02/2026", null, null),
            listOf("2026-12-16", "24:00", null),
            listOf("2026-12-16T18:00", "06:00", null),
            listOf("2026-12-16", null, "21:00"),
            listOf(null, "18:00", null),
            listOf("2026-12-16T18:00garbage", null, null)
        ).forEach { (day, start, end) ->
            org.junit.Assert.assertTrue(runCatching { AiDateParser.schedule(day, start, end, null) }.isFailure)
        }
    }
}
