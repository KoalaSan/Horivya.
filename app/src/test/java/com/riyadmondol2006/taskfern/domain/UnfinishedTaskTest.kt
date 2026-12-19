package com.horivya.app.domain

import com.horivya.app.data.db.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UnfinishedTaskTest {

    private val today = LocalDate.of(2026, 12, 19)

    private fun task(tags: String = "", completed: Boolean = false) = TaskEntity(
        title = "Estudiar", tags = tags, isCompleted = completed, createdAt = 0, updatedAt = 0,
    )

    @Test
    fun `postponing lands tomorrow from today, overdue or no date`() {
        assertEquals(today.plusDays(1), UnfinishedTask.postponeDate(today, today))
        assertEquals(today.plusDays(1), UnfinishedTask.postponeDate(today.minusDays(5), today))
        assertEquals(today.plusDays(1), UnfinishedTask.postponeDate(null, today))
    }

    @Test
    fun `postponing a future task moves it one day later, never closer`() {
        assertEquals(today.plusDays(4), UnfinishedTask.postponeDate(today.plusDays(3), today))
    }

    @Test
    fun `mark is internal, hidden from visible tags and cleared by completion state`() {
        val marked = task(tags = UnfinishedTask.withMark(listOf("casa")))
        assertTrue(UnfinishedTask.isUnfinished(marked))
        assertEquals(listOf("casa"), UnfinishedTask.visibleTags(marked))
        assertFalse(UnfinishedTask.isUnfinished(marked.copy(isCompleted = true)))
        val cleared = task(tags = UnfinishedTask.withoutMark(marked.tagList))
        assertFalse(UnfinishedTask.isUnfinished(cleared))
        assertEquals(listOf("casa"), cleared.tagList)
    }

    @Test
    fun `marking twice does not duplicate and keeps user tags`() {
        val once = UnfinishedTask.withMark(listOf("casa", "salud"))
        assertEquals(once, UnfinishedTask.withMark(TaskEntity.tagsFromColumn(once)))
    }

    @Test
    fun `focus minutes are recorded once per call in the notes`() {
        assertEquals("⏱ 25 min · 2026-12-19", UnfinishedTask.appendFocusNote("", 25, today))
        assertEquals("Nota\n⏱ 10 min · 2026-12-19", UnfinishedTask.appendFocusNote("Nota", 10, today))
        assertEquals("Nota", UnfinishedTask.appendFocusNote("Nota", 0, today))
    }
}
