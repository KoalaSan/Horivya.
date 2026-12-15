package com.horivya.app.domain

import com.horivya.app.data.db.AvailabilityBlockEntity
import java.time.LocalDate

object AvailabilityKinds {
    const val OCCUPIED = "occupied"
    const val FREE = "free"
    const val FLEXIBLE = "flexible"
    const val PROTECTED = "protected"
}

data class AvailabilityInterval(val start: Int, val end: Int, val kind: String, val sourceId: Long)
data class AvailabilityConflict(val first: AvailabilityBlockEntity, val second: AvailabilityBlockEntity)

object AvailabilityLogic {
    fun effectiveBlocks(all: List<AvailabilityBlockEntity>, date: LocalDate): List<AvailabilityBlockEntity> {
        val exceptions = all.filter { it.enabled && it.date == date }
        return if (exceptions.isNotEmpty()) exceptions else all.filter { it.enabled && it.date == null && it.weekday == date.dayOfWeek.value }
    }

    fun intervals(block: AvailabilityBlockEntity): List<AvailabilityInterval> {
        val start = block.startMinute.coerceIn(0, 1439)
        val end = block.endMinute.coerceIn(0, 1440)
        return if (end > start) listOf(AvailabilityInterval(start, end, block.kind, block.id))
        else listOf(AvailabilityInterval(start, 1440, block.kind, block.id), AvailabilityInterval(0, end, block.kind, block.id))
    }

    fun conflicts(blocks: List<AvailabilityBlockEntity>): List<AvailabilityConflict> = buildList {
        blocks.indices.forEach { i ->
            blocks.drop(i + 1).forEach { other ->
                if (intervals(blocks[i]).any { a -> intervals(other).any { b -> a.start < b.end && b.start < a.end } }) {
                    add(AvailabilityConflict(blocks[i], other))
                }
            }
        }
    }

    /** Real availability subtracts occupied/protected blocks from free/flexible blocks. */
    fun realAvailability(blocks: List<AvailabilityBlockEntity>): List<AvailabilityInterval> {
        val open = blocks.filter { it.kind == AvailabilityKinds.FREE || it.kind == AvailabilityKinds.FLEXIBLE }.flatMap(::intervals)
        val closed = blocks.filter { it.kind == AvailabilityKinds.OCCUPIED || it.kind == AvailabilityKinds.PROTECTED }.flatMap(::intervals)
        return open.flatMap { source ->
            var pieces = listOf(source.start until source.end)
            closed.forEach { busy -> pieces = pieces.flatMap { p ->
                if (busy.end <= p.first || busy.start >= p.last + 1) listOf(p)
                else buildList {
                    if (p.first < busy.start) add(p.first until busy.start.coerceAtMost(p.last + 1))
                    if (busy.end < p.last + 1) add(busy.end.coerceAtLeast(p.first) until p.last + 1)
                }
            } }
            pieces.filter { !it.isEmpty() }.map { AvailabilityInterval(it.first, it.last + 1, source.kind, source.sourceId) }
        }.sortedBy { it.start }
    }

    fun duplicateForDay(block: AvailabilityBlockEntity, weekday: Int) = block.copy(id = 0, date = null, weekday = weekday)
}
