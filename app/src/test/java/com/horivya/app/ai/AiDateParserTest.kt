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
}
