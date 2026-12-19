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
    private val timeValue = "(?:\\d{1,2}(?::\\d{2})?|una|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|once|doce|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)"
    private val clockValue = Regex("""\b\d{1,2}:\d{2}\b""")
    private val timeWord = Regex("""\b(?:a las?|at)\s+$timeValue\b""")
    private val rangeWord = Regex("""\b(?:de|from)\s+$timeValue\s+(?:a|hasta|to|until)\s+$timeValue\b""")
    private val endWord = Regex("""\b(?:acaba|termina|hasta|ends|until)\b""")
    private val weekdays = listOf("lunes|monday", "martes|tuesday", "miércoles|miercoles|wednesday", "jueves|thursday", "viernes|friday", "sábado|sabado|saturday", "domingo|sunday")
        .map { Regex("""\b(?:$it)\b""") }

    private fun normalized(text: String) =
        text.lowercase(Locale.ROOT).replace("esta mañana", "hoy").replace("this morning", "today")
            .replace(Regex("""\b(?:por|de) la mañana\b"""), "").replace(Regex("""\b(?:in the) morning\b"""), "")

    /** The single unambiguous day the user named, or null when they named none. */
    fun expectedDate(text: String, today: LocalDate): LocalDate? {
        val normalized = normalized(text)
        val days = weekdays.mapIndexedNotNull { index, re ->
            if (re.containsMatchIn(normalized)) DayOfWeek.of(index + 1) else null
        }
        val relative = normalized.replace("pasado mañana", "").replace("day after tomorrow", "")
        // "la semana que viene" / "next week": that weekday next week, or next
        // Monday when no weekday is named ("casa para la semana que viene").
        val nextWeek = Regex("""semana que viene|semana próxima|semana proxima|next week""").containsMatchIn(normalized)
        val dates = buildSet {
            if ("pasado mañana" in normalized || "day after tomorrow" in normalized) add(today.plusDays(2))
            if (nextDay.containsMatchIn(relative)) add(today.plusDays(1))
            if (todayWord.containsMatchIn(normalized) || Regex("""\b(?:esta|this)\s+(?:tarde|afternoon)\b""").containsMatchIn(normalized) ||
                Regex("""\b(?:esta noche|tonight)\b""").containsMatchIn(normalized)) add(today)
            // "dentro de 3 días" / "in 3 days", "en una semana" / "in a week".
            Regex("""\b(?:dentro de|en|in)\s+(\d{1,2})\s+(?:días|dias|days)\b""").find(normalized)
                ?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..60 }?.let { add(today.plusDays(it.toLong())) }
            if (Regex("""\b(?:en|dentro de) una semana\b|\bin a week\b""").containsMatchIn(normalized)) add(today.plusDays(7))
            // "este fin de semana" / "this weekend": the coming Saturday (today if it is Saturday).
            if (Regex("""\bfin de semana\b|\bweekend\b""").containsMatchIn(normalized) && days.isEmpty()) {
                add(today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)))
            }
            if (nextWeek) {
                val nextMonday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                if (days.isEmpty()) add(nextMonday)
                else days.forEach { add(nextMonday.with(TemporalAdjusters.nextOrSame(it))) }
            } else if (!normalized.contains(Regex("""\b(?:cada|every|próxim[oa]|next|pasad[oa]|last)\b"""))) {
                days.forEach { add(today.with(TemporalAdjusters.nextOrSame(it))) }
            }
        }
        // A message may legitimately assign separate activities to different days.
        return dates.singleOrNull()
    }

    /** True only when the user stated a clock time ("a las cinco", "at six"). */
    fun hasExplicitTime(text: String): Boolean {
        val value = normalized(text)
        return timeWord.containsMatchIn(value) || rangeWord.containsMatchIn(value) || clockValue.containsMatchIn(value)
    }

    /** True when the user asked for the afternoon of the day ("para la tarde de mañana"). */
    fun asksAfternoon(text: String): Boolean {
        val value = text.lowercase(Locale.ROOT)
        return Regex("""\btarde\b|\bafternoon\b""").containsMatchIn(value)
    }

    /** True when the user asked for the morning ("por la mañana", "in the morning"). */
    fun asksMorning(text: String): Boolean =
        Regex("""\b(?:(?:por|de) la mañana|esta mañana)\b|\bmorning\b""").containsMatchIn(text.lowercase(Locale.ROOT))

    /** Batch plans carry no clock times: only their target date must match the day the user named. */
    fun checkBatch(text: String, today: LocalDate, date: LocalDate?): Boolean {
        val expected = expectedDate(text, today)
        return expected == null || date == expected
    }

    fun check(text: String, today: LocalDate, schedule: AiDateParser.Schedule, hasEnd: Boolean): Boolean {
        val normalized = normalized(text)
        val expected = expectedDate(text, today)
        val explicitStart = hasExplicitTime(text)
        val explicitRange = rangeWord.containsMatchIn(normalized)
        return (expected == null || schedule.date == expected) &&
            (!explicitStart || schedule.start != null) &&
            (if (explicitRange) hasEnd else (!endWord.containsMatchIn(normalized) || !timeWord.containsMatchIn(normalized) || hasEnd))
    }
}
