package com.horivya.app.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupWorkTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Test
    fun `daily is due after a day and weekly after a week`() {
        assertFalse(AutoBackupWork.isDue("DAILY", now - day + 1, now))
        assertTrue(AutoBackupWork.isDue("DAILY", now - day, now))
        assertFalse(AutoBackupWork.isDue("WEEKLY", now - 6 * day, now))
        assertTrue(AutoBackupWork.isDue("WEEKLY", now - 7 * day, now))
    }

    @Test
    fun `off is never due and never-backed-up is due when enabled`() {
        assertFalse(AutoBackupWork.isDue("OFF", 0, now))
        assertTrue(AutoBackupWork.isDue("DAILY", 0, now))
        assertTrue(AutoBackupWork.isDue("WEEKLY", 0, now))
    }

    @Test
    fun `reminder fires after two weeks, at most weekly, only with data`() {
        assertFalse(AutoBackupWork.shouldRemind(now - 13 * day, 0, now, hasData = true))
        assertTrue(AutoBackupWork.shouldRemind(now - 14 * day, 0, now, hasData = true))
        assertTrue(AutoBackupWork.shouldRemind(0, 0, now, hasData = true))
        assertFalse(AutoBackupWork.shouldRemind(0, 0, now, hasData = false))
        assertFalse(AutoBackupWork.shouldRemind(0, now - 6 * day, now, hasData = true))
        assertTrue(AutoBackupWork.shouldRemind(0, now - 7 * day, now, hasData = true))
    }
}
