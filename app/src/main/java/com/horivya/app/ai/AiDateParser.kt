package com.horivya.app.ai

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

object AiDateParser {
    data class Schedule(val date: LocalDate?, val start: LocalTime?, val minutes: Int?)

    private val spanishDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

    private fun date(value: String): LocalDate = try {
        if ('/' in value) LocalDate.parse(value, spanishDate) else LocalDate.parse(value)
    } catch (error: DateTimeException) {
        throw IllegalArgumentException("INVALID_DUE_DATE", error)
    }

    fun parseTime(value: String): LocalTime = try {
        LocalTime.parse(value.trim()).also { require(it.second == 0 && it.nano == 0) { "INVALID_DUE_TIME" } }
    } catch (error: DateTimeException) {
        throw IllegalArgumentException("INVALID_DUE_TIME", error)
    }

    fun parse(value: String): LocalDate = requireNotNull(schedule(value, null, null, null).date)

    fun schedule(due: String?, start: String?, end: String?, minutes: Int?): Schedule {
        val parts = due?.trim()?.split('T', ' ', limit = 2)
        val day = parts?.first()?.let(::date)
        val embedded = parts?.getOrNull(1)?.let(::parseTime)
        val explicit = start?.let(::parseTime)
        require(embedded == null || explicit == null || embedded == explicit) { "INVALID_DUE_TIME" }
        val from = explicit ?: embedded
        require(from == null || day != null) { "INVALID_DUE_DATE" }
        require(minutes == null || minutes in 1..1440) { "INVALID_DURATION" }
        val interval = end?.let(::parseTime)?.let { until ->
            require(from != null && until != from) { "INVALID_DUE_TIME" }
            Math.floorMod(ChronoUnit.MINUTES.between(from, until).toInt(), 1440)
        }
        require(interval == null || minutes == null || interval == minutes) { "INVALID_DURATION" }
        return Schedule(day, from, interval ?: minutes)
    }
}
