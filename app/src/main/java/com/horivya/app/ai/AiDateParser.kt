package com.horivya.app.ai

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Accepts the ISO date required by the tool schema, including an accidental ISO time suffix. */
object AiDateParser {
    fun parse(value: String): LocalDate {
        val clean = value.trim()
        if (clean.matches(Regex("\\d{4}-\\d{2}-\\d{2}(?:[T ].*)?"))) {
            return runCatching { LocalDate.parse(clean.take(10)) }.getOrElse { throw IllegalArgumentException("INVALID_DUE_DATE") }
        }
        return runCatching { LocalDate.parse(clean, DateTimeFormatter.ofPattern("dd/MM/yyyy")) }
            .getOrElse { throw IllegalArgumentException("INVALID_DUE_DATE") }
    }

    fun parseTime(value: String): LocalTime {
        val clean = value.trim()
        return runCatching { LocalTime.parse(clean.take(5), DateTimeFormatter.ofPattern("HH:mm")) }
            .getOrElse { throw IllegalArgumentException("INVALID_DUE_TIME") }
    }
}
