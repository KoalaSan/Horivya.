package com.horivya.app.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Reject lossy tool arguments before a write, with a narrow set of unambiguous user expressions. */
internal object RequestedSchedule {
    private val nextDay = Regex("""\b(?:mañana|tomorrow)\b""")
    private val todayWord = Regex("""\b(?:hoy|today)\b""")
    private val timeWord = Regex("""\b(?:a las?|at)\s+(?:\d{1,2}|una|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)\b""")
    private val endWord = Regex("""\b(?:acaba|termina|hasta|ends|until)\b""")
    private val weekdays = listOf("lunes|monday", "martes|tuesday", "miércoles|miercoles|wednesday", "jueves|thursday", "viernes|friday", "sábado|sabado|saturday", "domingo|sunday")
        .map { Regex("""\b(?:$it)\b""") }

    fun check(text: String, today: LocalDate, schedule: AiDateParser.Schedule, hasEnd: Boolean): Boolean {
        val normalized = text.lowercase(Locale.ROOT).replace(Regex("""\b(?:por|de) la mañana\b"""), "")
        val days = weekdays.mapIndexedNotNull { index, re ->
            if (re.containsMatchIn(normalized)) DayOfWeek.of(index + 1) else null
        }
        val expected = when {
            "pasado mañana" in normalized || "day after tomorrow" in normalized -> today.plusDays(2)
            nextDay.containsMatchIn(normalized) -> today.plusDays(1)
            todayWord.containsMatchIn(normalized) -> today
            days.size == 1 && !normalized.contains(Regex("""\b(?:cada|every|próxim[oa]|next|pasad[oa]|last)\b""")) ->
                today.with(TemporalAdjusters.nextOrSame(days.single()))
            else -> null
        }
        return (expected == null || schedule.date == expected) &&
            (!timeWord.containsMatchIn(normalized) || schedule.start != null) &&
            (!endWord.containsMatchIn(normalized) || !timeWord.containsMatchIn(normalized) || hasEnd)
    }
}
