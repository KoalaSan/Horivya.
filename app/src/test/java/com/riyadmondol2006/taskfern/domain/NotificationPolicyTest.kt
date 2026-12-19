package com.horivya.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPolicyTest {
    @Test fun `quiet hours crossing midnight`() {
        assertTrue(NotificationPolicy.isQuiet(23 * 60, true, 22 * 60, 7 * 60))
        assertTrue(NotificationPolicy.isQuiet(6 * 60 + 59, true, 22 * 60, 7 * 60))
        assertFalse(NotificationPolicy.isQuiet(7 * 60, true, 22 * 60, 7 * 60))
        assertFalse(NotificationPolicy.isQuiet(12 * 60, true, 22 * 60, 7 * 60))
    }

    @Test fun `quiet hours same day and disabled`() {
        assertTrue(NotificationPolicy.isQuiet(14 * 60, true, 13 * 60, 15 * 60))
        assertFalse(NotificationPolicy.isQuiet(14 * 60, false, 13 * 60, 15 * 60))
        assertFalse(NotificationPolicy.isQuiet(14 * 60, true, 14 * 60, 14 * 60))
    }

    @Test fun `snooze and repeat choices are cleaned`() {
        assertEquals(30, NotificationPolicy.cleanSnooze(30))
        assertEquals(15, NotificationPolicy.cleanSnooze(7))
        assertEquals(0, NotificationPolicy.cleanRepeat(0))
        assertEquals(0, NotificationPolicy.cleanRepeat(45))
    }

    @Test fun `repeat only unattended open tasks up to three times`() {
        assertTrue(NotificationPolicy.shouldRepeat(10, 0, notificationStillActive = true, taskStillOpen = true))
        assertTrue(NotificationPolicy.shouldRepeat(10, 2, notificationStillActive = true, taskStillOpen = true))
        assertFalse(NotificationPolicy.shouldRepeat(10, 3, notificationStillActive = true, taskStillOpen = true))
        assertFalse(NotificationPolicy.shouldRepeat(10, 0, notificationStillActive = false, taskStillOpen = true))
        assertFalse(NotificationPolicy.shouldRepeat(10, 0, notificationStillActive = true, taskStillOpen = false))
        assertFalse(NotificationPolicy.shouldRepeat(0, 0, notificationStillActive = true, taskStillOpen = true))
    }
}
