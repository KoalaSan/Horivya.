package com.horivya.app.update

import com.horivya.app.ui.update.DownloadProgress
import org.junit.Assert.*
import org.junit.Test

class DownloadProgressTest {
    @Test fun measuredBytesNotInventedPercentage() {
        assertEquals(0.375f, DownloadProgress(375, 1000).fraction!!, 0.0001f)
        assertNull(DownloadProgress(375, null).fraction)
        assertTrue(DownloadProgress(1000, 1000, verifying = true).verifying)
    }
}
