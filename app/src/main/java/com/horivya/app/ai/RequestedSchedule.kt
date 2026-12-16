package com.horivya.app.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Reject lossy tool arguments before a write, with a narrow set of unambiguous user expressions. */
internal object RequestedSchedule {
    /** In Horivya, an explicit "afternoon" request starts after the midday period. */
    const val AFTERNOON_START_MINUTE = 14 * 60

    private val nextDay = Regex("""\b(?:mañana|tomorrow)\b""")
    private val todayWord = Regex("""\b(?:hoy|today)\b""")
    private val timeValue = "(?:\\d{1,2}|una|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)"
    private val timeWord = Regex("""\b(?:a las?|at)\s+$timeValue\b""")
    private val rangeWord = Regex("""\b(?:de|from)\s+$timeValue\s+(?:a|hasta|to|until)\s+$timeValue\b""")
    private val endWord = Regex("""\b(?:acaba|termina|hasta|ends|until)\b""")
    private val weekdays = listOf("lunes|monday", "martes|tuesday", "miércoles|miercoles|wednesday", "jueves|thursday", "viernes|friday", "sábado|sabado|saturday", "domingo|sunday")
        .map { Regex("""\b(?:$it)\b""") }

    private fun normalized(text: String) =
        text.lowercase(Locale.ROOT).replace(Regex("""\b(?:por|de) la mañana\b"""), "").replace(Regex("""\b(?:in the) morning\b"""), "")

    /** The single unambiguous day the user named, or null when they named none. */
    fun expectedDate(text: String, today: LocalDate): LocalDate? {
        val normalized = normalized(text)
        val days = weekdays.mapIndexedNotNull { index, re ->
            if (re.containsMatchIn(normalized)) DayOfWeek.of(index + 1) else null
        }
        return when {
            "pasado mañana" in normalized || "day after tomorrow" in normalized -> today.plusDays(2)
            nextDay.containsMatchIn(normalized) -> today.plusDays(1)
            todayWord.containsMatchIn(normalized) || Regex("""\b(?:esta|this)\s+(?:tarde|mañana|afternoon|morning)\b""").containsMatchIn(normalized) -> today
            days.size == 1 && !normalized.contains(Regex("""\b(?:cada|every|próxim[oa]|next|pasad[oa]|last)\b""")) ->
                today.with(TemporalAdjusters.nextOrSame(days.single()))
            else -> null
        }
    }

    /** True only when the user stated a clock time ("a las cinco", "at six"). */
    fun hasExplicitTime(text: String): Boolean {
        val value = normalized(text)
        return timeWord.containsMatchIn(value) || rangeWord.containsMatchIn(value)
    }

    /** True when the user asked for the afternoon of the day ("para la tarde de mañana"). */
    fun asksAfternoon(text: String): Boolean {
        val value = text.lowercase(Locale.ROOT)
        return Regex("""\btarde\b|\bafternoon\b""").containsMatchIn(value)
    }

    /** True when the user asked for the morning ("por la mañana", "in the morning"). */
    fun asksMorning(text: String): Boolean =
        Regex("""\b(?:por|de) la mañana\b|\bmorning\b""").containsMatchIn(text.lowercase(Locale.ROOT))

    /** Batch plans carry no clock times: only their target date must match the day the user named. */
    fun checkBatch(text: String, today: LocalDate, date: LocalDate?): Boolean {
        val expected = expectedDate(text, today)
        return expected == null || date == expected
    }

    fun check(text: String, today: LocalDate, schedule: AiDateParser.Schedule, hasEnd: Boolean): Boolean {
        val normalized = normalized(text)
        val expected = expectedDate(text, today)
        val explicitStart = timeWord.containsMatchIn(normalized) || rangeWord.containsMatchIn(normalized)
        val explicitRange = rangeWord.containsMatchIn(normalized)
        return (expected == null || schedule.date == expected) &&
            (!explicitStart || schedule.start != null) &&
            (if (explicitRange) hasEnd else (!endWord.containsMatchIn(normalized) || !timeWord.containsMatchIn(normalized) || hasEnd))
    }
}
