package com.horivya.app.reminders

import com.horivya.app.focus.GuidedBreak
import com.horivya.app.focus.GuidedStretch
import com.horivya.app.widget.AgendaDay
import com.horivya.app.widget.AgendaModel
import com.horivya.app.widget.QuickAddDue
import com.horivya.app.widget.QuickAddModel
import com.horivya.app.widget.RoutineModel
import com.horivya.app.widget.RoutineStatus
import com.horivya.app.widget.ShoppingModel
import com.horivya.app.widget.TodayModel
import com.horivya.app.widget.WidgetPrivacy
import com.horivya.app.widget.WidgetShoppingItem
import com.horivya.app.widget.WidgetStep
import com.horivya.app.widget.WidgetTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class MorningSummaryPrivacyTest {

    private val labels = MorningSummary.Labels(
        today = { "today:$it" },
        firstAt = { time, title -> "first $time $title" },
        firstNoTime = { "first $it" },
        empty = "clear",
        overdue = { "overdue:$it" },
        unfinished = { "unfinished:$it" },
        joinPending = { a, b -> "$a + $b" },
        privateTitle = "A task",
    )

    @Test
    fun `three real lines at most`() {
        val lines = MorningSummary.build(
            MorningSummary.Input(
                todayCount = 4,
                firstTitle = "Dentist",
                firstTimeLabel = "09:30",
                overdueCount = 2,
                unfinishedCount = 1,
            ),
            labels,
        )
        assertEquals(listOf("today:4", "first 09:30 Dentist", "overdue:2 + unfinished:1"), lines)
    }

    @Test
    fun `no pending means two lines and untimed first is honest`() {
        val lines = MorningSummary.build(
            MorningSummary.Input(1, "Call Ana", null, overdueCount = 0, unfinishedCount = 0),
            labels,
        )
        assertEquals(listOf("today:1", "first Call Ana"), lines)
    }

    @Test
    fun `empty day is one clear line plus overdue when present`() {
        assertEquals(
            listOf("today:0", "clear"),
            MorningSummary.build(MorningSummary.Input(0, null, null, 0, 0), labels),
        )
        assertEquals(
            listOf("today:0", "clear", "overdue:3"),
            MorningSummary.build(MorningSummary.Input(0, null, null, 3, 0), labels),
        )
    }

    @Test
    fun `private mode hides the first title but keeps counts and time`() {
        val lines = MorningSummary.build(
            MorningSummary.Input(2, "Secret plan", "08:00", 0, 0, privateMode = true),
            labels,
        )
        assertEquals(listOf("today:2", "first 08:00 A task"), lines)
        assertFalse(lines.joinToString().contains("Secret"))
    }

    @Test
    fun `privacy mask keeps real titles when off and drops details when on`() {
        assertEquals("Real", PrivacyMask.title(false, "Real", "Generic"))
        assertEquals("Generic", PrivacyMask.title(true, "Real", "Generic"))
        assertEquals("", PrivacyMask.title(true, "", "Generic"))
        assertEquals("notes", PrivacyMask.detail(false, "notes"))
        assertEquals(null, PrivacyMask.detail(true, "notes"))
    }

    @Test
    fun `widget privacy hides names but keeps counts and dates`() {
        val today = LocalDate.of(2026, 12, 20)
        val task = WidgetTask(1, "Secret", today, LocalTime.of(9, 0), 2, "Home", false, false)
        val maskedToday = WidgetPrivacy.today(TodayModel(today, listOf(task), 3, 1, 2), "A task")
        assertEquals("A task", maskedToday.tasks.single().title)
        assertEquals(null, maskedToday.tasks.single().listName)
        assertEquals(3, maskedToday.remaining)
        assertEquals(1, maskedToday.overdueCount)

        val agenda = WidgetPrivacy.agenda(
            AgendaModel(today, 1, listOf(AgendaDay(today, listOf(task))), 1),
            "A task",
        )
        assertEquals("A task", agenda.days.single().tasks.single().title)

        val shopping = WidgetPrivacy.shopping(
            ShoppingModel.Showing(1, "Market", 2, listOf(WidgetShoppingItem(1, "Milk", "2 l")), false),
            "A list",
            "An item",
        ) as ShoppingModel.Showing
        assertEquals("A list", shopping.listName)
        assertEquals("An item", shopping.items.single().name)
        assertEquals("", shopping.items.single().detail)
        assertEquals(2, shopping.remaining)

        val routine = WidgetPrivacy.routine(
            RoutineModel.Showing(
                1, "Morning", "☀", today, RoutineStatus.Active,
                listOf(WidgetStep(1, "Shower", false)), false,
            ),
            "A routine",
            "A step",
        ) as RoutineModel.Showing
        assertEquals("A routine", routine.name)
        assertEquals("A step", routine.steps.single().title)

        assertEquals(
            "A list",
            WidgetPrivacy.quickAdd(QuickAddModel(1, "Home", QuickAddDue.TODAY), "A list").listName,
        )
    }

    @Test
    fun `guided break breathing and stretch rotation`() {
        assertTrue(GuidedBreak.breathingIn(0))
        assertTrue(GuidedBreak.breathingIn(3))
        assertFalse(GuidedBreak.breathingIn(4))
        assertFalse(GuidedBreak.breathingIn(7))
        assertTrue(GuidedBreak.breathingIn(8))
        assertEquals(GuidedStretch.NECK, GuidedBreak.stretchAt(0))
        assertEquals(GuidedStretch.SHOULDERS, GuidedBreak.stretchAt(30))
        assertEquals(GuidedStretch.NECK, GuidedBreak.stretchAt(30L * GuidedStretch.entries.size))
    }
}
