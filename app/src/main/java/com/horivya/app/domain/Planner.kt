package com.horivya.app.domain

import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.data.db.AvailabilityPreferencesEntity
import com.horivya.app.data.db.Priority
import com.horivya.app.data.db.TaskEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** Planning horizons supported by the offline planner. */
enum class PlanningHorizon(val days: Int) { DAY(1), WEEK(7), MONTH(31) }

/** Stable, serialisable input boundary for a future Gemini adapter. */
data class PlanningTask(
    val id: Long,
    val title: String,
    val durationMinutes: Int,
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val priority: Int,
    val splittable: Boolean = true,
    val minimumChunkMinutes: Int = 15,
    val unfinished: Boolean = false,
) {
    companion object {
        /** Existing tasks have no duration column; accept a small human-readable note convention and use 30 min. */
        fun from(task: TaskEntity): PlanningTask {
            val marker = Regex("(?:duration|duración|duracion)\\s*[:=]\\s*(\\d+)", RegexOption.IGNORE_CASE)
                .find(task.notes)?.groupValues?.getOrNull(1)?.toIntOrNull()
            return PlanningTask(task.id, task.title, (task.estimatedMinutes ?: marker ?: 30).coerceIn(5, 1440), task.dueDate, task.dueTime, task.priority, unfinished = UnfinishedTask.isUnfinished(task))
        }
    }
}

data class ManualPlanBlock(
    val id: String,
    val date: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
    val label: String,
)

data class PlannedBlock(
    val taskId: Long,
    val title: String,
    val date: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
    val part: Int = 1,
    val totalParts: Int = 1,
    val locked: Boolean = false,
)

data class PlanningConflict(val date: LocalDate, val label: String, val startMinute: Int, val endMinute: Int)
data class PlanningAlternative(val taskId: Long, val reason: String, val suggestedMinutes: Int? = null)

data class PlanningRequest(
    val startDate: LocalDate,
    val horizon: PlanningHorizon,
    val tasks: List<PlanningTask>,
    val availability: List<AvailabilityBlockEntity>,
    val preferences: AvailabilityPreferencesEntity = AvailabilityPreferencesEntity(),
    val manualBlocks: List<ManualPlanBlock> = emptyList(),
)

data class PlanningResult(
    val blocks: List<PlannedBlock>,
    val unplanned: List<PlanningTask>,
    val alternatives: List<PlanningAlternative>,
    val conflicts: List<PlanningConflict>,
    val capacityMinutes: Int,
)

/**
 * Deterministic first-fit planner. It only uses local inputs and does not call Gemini, Timefold or OR-Tools.
 * A future assistant can implement [PlanningGateway] without changing this contract.
 */
interface PlanningGateway {
    fun preview(request: PlanningRequest): PlanningResult
}

class LocalPlanningGateway : PlanningGateway {
    override fun preview(request: PlanningRequest): PlanningResult = OfflinePlanner.plan(request)
}

object OfflinePlanner {
    private data class Slot(val date: LocalDate, var start: Int, val end: Int, val energy: Int, val focus: Int)

    fun plan(request: PlanningRequest): PlanningResult {
        val endDate = when (request.horizon) {
            PlanningHorizon.DAY, PlanningHorizon.WEEK -> request.startDate.plusDays(request.horizon.days - 1L)
            PlanningHorizon.MONTH -> request.startDate.with(TemporalAdjusters.lastDayOfMonth())
        }
        val dates = generateSequence(request.startDate) { d -> d.plusDays(1).takeIf { !it.isAfter(endDate) } }.toList()
        val conflicts = request.manualBlocks.groupBy { it.date }.flatMap { (date, blocks) ->
            blocks.sortedBy { it.startMinute }.zipWithNext().filter { it.first.endMinute > it.second.startMinute }
                .map { PlanningConflict(date, "${it.first.label} / ${it.second.label}", it.second.startMinute, it.first.endMinute) }
        }
        val slots = dates.flatMap { date ->
            val dayBlocks = AvailabilityLogic.dayBlocks(request.availability, date)
            AvailabilityLogic.planningAvailability(dayBlocks).map { interval ->
                val rest = request.preferences.minimumBreakMinutes
                val overlap = request.manualBlocks.filter { it.date == date }.fold(listOf(interval.start until interval.end)) { pieces, manual ->
                    val paddedStart = (manual.startMinute - rest).coerceAtLeast(0)
                    val paddedEnd = manual.endMinute + rest
                    pieces.flatMap { p -> subtract(p, paddedStart, paddedEnd) }
                }
                overlap.map { range ->
                    val start = maxOf(range.first, request.preferences.preferredStartMinute)
                    val end = minOf(range.last + 1, request.preferences.preferredEndMinute)
                    if (end > start) Slot(date, start, end, dayBlocks.firstOrNull { it.id == interval.sourceId }?.energy ?: 3, dayBlocks.firstOrNull { it.id == interval.sourceId }?.concentration ?: 3) else null
                }.filterNotNull()
            }.flatten()
        }.toMutableList()
        val capacity = slots.sumOf { it.end - it.start }
        val result = mutableListOf<PlannedBlock>()
        val missing = mutableListOf<PlanningTask>()
        val alternatives = mutableListOf<PlanningAlternative>()
        val ordered = request.tasks.filter { it.dueDate == null || !it.dueDate.isBefore(request.startDate) }
            .sortedWith(compareByDescending<PlanningTask> { it.priority }.thenBy { it.dueDate ?: endDate }.thenBy { it.dueTime ?: LocalTime.MAX }.thenBy { it.id })

        ordered.forEach { task ->
            var remaining = task.durationMinutes
            var part = 0
            val eligible = slots.filter { slot -> task.dueDate == null || !slot.date.isAfter(task.dueDate) }
                .sortedWith(compareBy<Slot> { if (task.dueDate == null || it.date != task.dueDate) 0 else 1 }.thenByDescending { it.energy + it.focus }.thenBy { it.date }.thenBy { it.start })
            for (slot in eligible) {
                if (remaining <= 0) break
                val deadline = task.dueTime?.takeIf { task.dueDate == slot.date }?.toSecondOfDay()?.div(60) ?: 1440
                val max = minOf(slot.end, deadline) - slot.start
                if (max <= 0) continue
                val chunk = if (task.splittable) minOf(remaining, max) else remaining.takeIf { it <= max } ?: 0
                if (chunk < task.minimumChunkMinutes && remaining > chunk) continue
                val start = slot.start
                slot.start += chunk + request.preferences.minimumBreakMinutes
                remaining -= chunk
                part++
                result += PlannedBlock(task.id, task.title, slot.date, start, start + chunk, part, 0)
            }
            if (remaining > 0) {
                missing += task
                alternatives += PlanningAlternative(task.id, if (capacity == 0) "no_availability" else "insufficient_time", task.durationMinutes - remaining)
            }
        }
        val counts = result.groupingBy { it.taskId }.eachCount()
        val finalBlocks = result.map { it.copy(totalParts = counts[it.taskId] ?: 1) }
        return PlanningResult(finalBlocks, missing, alternatives, conflicts, capacity)
    }

    private fun subtract(range: IntRange, start: Int, end: Int): List<IntRange> {
        if (end <= range.first || start >= range.last + 1) return listOf(range)
        return buildList {
            if (range.first < start) add(range.first until minOf(start, range.last + 1))
            if (end < range.last + 1) add(maxOf(end, range.first)..range.last)
        }
    }

    fun canMove(block: PlannedBlock, existing: List<PlannedBlock>, request: PlanningRequest): Boolean {
        val from = block.startMinute
        val to = block.endMinute
        val preferences = request.preferences
        if (from < preferences.preferredStartMinute || to > preferences.preferredEndMinute || from >= to) return false
        val task = request.tasks.firstOrNull { it.id == block.taskId } ?: return false
        if (task.dueDate != null && block.date.isAfter(task.dueDate)) return false
        val deadline = task.dueTime
        if (task.dueDate == block.date && deadline != null && to > deadline.toSecondOfDay() / 60) return false
        val rest = preferences.minimumBreakMinutes
        if (request.manualBlocks.any { it.date == block.date && from < it.endMinute + rest && it.startMinute - rest < to }) return false
        if (existing.any { it.date == block.date && from < it.endMinute + rest && it.startMinute < to + rest }) return false
        return AvailabilityLogic.planningAvailability(AvailabilityLogic.dayBlocks(request.availability, block.date))
            .any { from >= it.start && to <= it.end }
    }
}
