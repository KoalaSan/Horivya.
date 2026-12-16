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
        val recurring = all.filter { it.enabled && it.date == null && it.weekday == date.dayOfWeek.value }
        return when {
            exceptions.any { it.category == "day_off" } ->
                exceptions + recurring.filterNot { it.category == "work" || it.category == "study" }
            exceptions.isNotEmpty() -> exceptions + recurring.filter { regular ->
                exceptions.none { exception ->
                    exception.category == regular.category &&
                        (regular.kind != AvailabilityKinds.PROTECTED || exception.kind == AvailabilityKinds.PROTECTED)
                }
            }
            recurring.any { it.category == "day_off" } ->
                recurring.filterNot { it.category == "work" || it.category == "study" }
            else -> recurring
        }
    }

    fun dayBlocks(all: List<AvailabilityBlockEntity>, date: LocalDate): List<AvailabilityBlockEntity> {
        val today = effectiveBlocks(all, date).map {
            if (it.endMinute < it.startMinute) it.copy(endMinute = 1440) else it
        }
        val overnight = effectiveBlocks(all, date.minusDays(1))
            .filter { it.endMinute in 1 until it.startMinute }
            .map { it.copy(startMinute = 0) }
        return today + overnight
    }

    fun planningAvailability(blocks: List<AvailabilityBlockEntity>): List<AvailabilityInterval> {
        val hasOpenBlock = blocks.any { it.kind == AvailabilityKinds.FREE || it.kind == AvailabilityKinds.FLEXIBLE }
        return realAvailability(if (hasOpenBlock) blocks else blocks + AvailabilityBlockEntity(
            id = -1, weekday = 1, startMinute = 0, endMinute = 1440,
        ))
    }

    fun intervals(block: AvailabilityBlockEntity): List<AvailabilityInterval> {
        val start = block.startMinute.coerceIn(0, 1439)
        val end = block.endMinute.coerceIn(0, 1440)
        return if (end == start) emptyList()
        else if (end > start) listOf(AvailabilityInterval(start, end, block.kind, block.id))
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
        val pieces = open.flatMap { source ->
            var pieces = listOf(source.start until source.end)
            closed.forEach { busy -> pieces = pieces.flatMap { p ->
                if (busy.end <= p.first || busy.start >= p.last + 1) listOf(p)
                else buildList {
                    if (p.first < busy.start) add(p.first until busy.start.coerceAtMost(p.last + 1))
                    if (busy.end < p.last + 1) add(busy.end.coerceAtLeast(p.first) until p.last + 1)
                }
            } }
            pieces.filter { !it.isEmpty() }.map { AvailabilityInterval(it.first, it.last + 1, source.kind, source.sourceId) }
        }.sortedWith(compareBy<AvailabilityInterval> { it.start }.thenByDescending { it.end })
        // A minute may belong to multiple open blocks, but must be offered to the planner only once.
        var coveredUntil = 0
        return pieces.mapNotNull { interval ->
            val start = maxOf(coveredUntil, interval.start)
            if (interval.end <= start) null else interval.copy(start = start).also { coveredUntil = it.end }
        }
    }

    fun duplicateForDay(block: AvailabilityBlockEntity, weekday: Int) = block.copy(id = 0, date = null, weekday = weekday)
}
