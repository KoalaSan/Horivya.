package com.horivya.app.domain

import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.data.db.Priority
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePlannerTest {
    private val monday = LocalDate.of(2026, 1, 5)

    private fun free(start: Int, end: Int, weekday: Int = 1) = AvailabilityBlockEntity(
        weekday = weekday, startMinute = start, endMinute = end, kind = AvailabilityKinds.FREE,
    )

    @Test fun respectsOccupiedOverlapAndManualBlock() {
        val blocks = listOf(free(9 * 60, 13 * 60), AvailabilityBlockEntity(weekday = 1, startMinute = 10 * 60, endMinute = 11 * 60, kind = AvailabilityKinds.OCCUPIED))
        val result = OfflinePlanner.plan(PlanningRequest(monday, PlanningHorizon.DAY, listOf(PlanningTask(1, "Tarea", 120, monday, null, Priority.HIGH)), blocks, manualBlocks = listOf(ManualPlanBlock("m", monday, 11 * 60, 12 * 60, "Bloqueo"))))
        assertEquals(120, result.blocks.sumOf { it.endMinute - it.startMinute })
        assertTrue(result.blocks.none { it.startMinute < 12 * 60 && it.endMinute > 10 * 60 })
    }

    @Test fun splitsLongTaskAcrossBreaksAndReportsParts() {
        val result = OfflinePlanner.plan(PlanningRequest(monday, PlanningHorizon.DAY, listOf(PlanningTask(2, "Larga", 150, monday, null, Priority.MEDIUM, minimumChunkMinutes = 30)), listOf(free(9 * 60, 10 * 60), free(10 * 60 + 30, 12 * 60))))
        assertEquals(2, result.blocks.size)
        assertTrue(result.blocks.all { it.totalParts == 2 })
        assertEquals(150, result.blocks.sumOf { it.endMinute - it.startMinute })
    }

    @Test fun midnightAvailabilityIsUsableOnBothCalendarDays() {
        val tuesday = monday.plusDays(1)
        val request = PlanningRequest(
            monday, PlanningHorizon.WEEK, listOf(PlanningTask(3, "Nocturna", 120, tuesday, null, Priority.LOW)),
            listOf(free(23 * 60, 60)),
            preferences = com.horivya.app.data.db.AvailabilityPreferencesEntity(preferredStartMinute = 0, preferredEndMinute = 1440),
        )
        val blocks = OfflinePlanner.plan(request).blocks.associateBy { it.date }
        assertEquals(setOf(monday, tuesday), blocks.keys)
        assertEquals(23 * 60, blocks.getValue(monday).startMinute)
        assertEquals(1440, blocks.getValue(monday).endMinute)
        assertEquals(0, blocks.getValue(tuesday).startMinute)
        assertEquals(60, blocks.getValue(tuesday).endMinute)
    }

    @Test fun deadlineAndPriorityAreDeterministic() {
        val tasks = listOf(
            PlanningTask(4, "Urgente", 30, monday, null, Priority.HIGH),
            PlanningTask(5, "Después", 30, monday.plusDays(2), null, Priority.LOW),
        )
        val request = PlanningRequest(monday, PlanningHorizon.WEEK, tasks, listOf(free(9 * 60, 11 * 60)))
        val first = OfflinePlanner.plan(request)
        assertEquals(4, first.blocks.first().taskId)
        assertEquals(first, OfflinePlanner.plan(request))
    }

    @Test fun workStudyAndCalendarCommitmentsLeaveOnlyActualGaps() {
        val work = free(480, 720).copy(kind = AvailabilityKinds.OCCUPIED, category = "work")
        val study = work.copy(startMinute = 840, endMinute = 1080, category = "study")
        val calendar = ManualPlanBlock("google", monday, 750, 810, "Calendar")
        val request = PlanningRequest(monday, PlanningHorizon.DAY, emptyList(), listOf(work, study), manualBlocks = listOf(calendar))
        assertEquals(60, OfflinePlanner.plan(request).capacityMinutes)
        val dayOff = free(0, 1440).copy(date = monday, category = "day_off")
        assertEquals(540, OfflinePlanner.plan(request.copy(availability = listOf(work, study, dayOff))).capacityMinutes)
    }

    @Test fun overnightStudyBlocksTheMorningAndOverlappingFreeTimeIsCountedOnce() {
        val study = free(22 * 60, 10 * 60).copy(kind = AvailabilityKinds.OCCUPIED, category = "study")
        val tuesday = monday.plusDays(1)
        val request = PlanningRequest(tuesday, PlanningHorizon.DAY, emptyList(),
            listOf(study, free(480, 660, 2), free(630, 720, 2)))
        assertEquals(120, OfflinePlanner.plan(request).capacityMinutes)
    }

    @Test fun dueTaskPrefersEarlierFreeDayBeforeItsDueDate() {
        val tuesday = monday.plusDays(1)
        val request = PlanningRequest(
            monday, PlanningHorizon.DAY,
            listOf(PlanningTask(9, "Estudio", 60, tuesday, null, Priority.HIGH)),
            listOf(free(9 * 60, 10 * 60), free(9 * 60, 10 * 60, 2)),
        )
        val blocks = OfflinePlanner.plan(request).blocks
        assertEquals(1, blocks.size)
        assertEquals(monday, blocks.single().date)
    }

    @Test fun canMoveRejectsBlocksAfterTheDueDate() {
        val tuesday = monday.plusDays(1)
        val task = PlanningTask(10, "Tarea", 30, monday, null, Priority.HIGH)
        val block = PlannedBlock(task.id, task.title, tuesday, 9 * 60, 9 * 60 + 30)
        val request = PlanningRequest(monday, PlanningHorizon.DAY, listOf(task), listOf(free(9 * 60, 10 * 60)))
        assertTrue(!OfflinePlanner.canMove(block, listOf(), request))
    }

    @Test fun monthHorizonCoversOnlyTheCurrentCalendarMonth() {
        val firstOfMonth = LocalDate.of(2026, 1, 1)
        val request = PlanningRequest(
            firstOfMonth, PlanningHorizon.MONTH, emptyList(),
            (1..7).map { free(480, 1080, it) },
        )
        val daysInMonth = java.time.YearMonth.of(2026, 1).lengthOfMonth()
        assertEquals(daysInMonth * 600, OfflinePlanner.plan(request).capacityMinutes)
    }

    @Test fun manualBlockForcesRestBeforeAndAfterIt() {
        val request = PlanningRequest(
            monday, PlanningHorizon.DAY, listOf(PlanningTask(11, "Tarea", 60, null, null, Priority.HIGH)),
            listOf(free(0, 1440)),
            manualBlocks = listOf(ManualPlanBlock("m", monday, 10 * 60, 11 * 60, "Bloqueo")),
        )
        val result = OfflinePlanner.plan(request)
        assertTrue(result.blocks.none { it.startMinute < 11 * 60 - 15 && it.endMinute > 10 * 60 + 15 })
    }
}
