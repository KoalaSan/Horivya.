package com.horivya.app.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveBackupTest {

    @Test
    fun `only horivya json files count as backups`() {
        assertTrue(DriveBackup.isBackupName("horivya-auto-123.json"))
        assertTrue(DriveBackup.isBackupName("horivya-manual-123.json"))
        assertFalse(DriveBackup.isBackupName("horivya-auto-123.txt"))
        assertFalse(DriveBackup.isBackupName("other.json"))
    }

    @Test
    fun `timestamp is read from the file name`() {
        assertEquals(1_800_000_000_000L, DriveBackup.timestampOf("horivya-auto-1800000000000.json"))
        assertNull(DriveBackup.timestampOf("horivya-backup.json"))
        assertNull(DriveBackup.timestampOf("notes.json"))
    }

    @Test
    fun `retention keeps the newest copies`() {
        val names = listOf(
            "horivya-auto-1000.json",
            "horivya-auto-3000.json",
            "horivya-auto-2000.json",
            "horivya-auto-4000.json",
        )
        assertEquals(
            listOf("horivya-auto-2000.json", "horivya-auto-1000.json"),
            DriveBackup.excessNames(names, retention = 2),
        )
        assertEquals(emptyList<String>(), DriveBackup.excessNames(names, retention = 10))
    }
}
