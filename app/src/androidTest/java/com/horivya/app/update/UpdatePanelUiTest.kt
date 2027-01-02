package com.horivya.app.update

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.horivya.app.ui.update.DownloadProgress
import com.horivya.app.ui.update.UpdateAvailableDialog
import com.horivya.app.ui.update.UpdatePhase
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UpdatePanelUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun offerProgressAndExplicitInstall() {
        val downloading = mutableStateOf(false)
        val ready = mutableStateOf(false)
        var confirmed = false
        val release = ReleaseInfo("9.0.0", 900, "Complete notes", "https://github.com/KoalaSan/Horivya./releases/download/v9.0.900-alpha/test.apk", "https://github.com/KoalaSan/Horivya./releases/tag/v9.0.900-alpha", sizeBytes = 1000)
        compose.setContent {
            MaterialTheme {
                UpdateAvailableDialog(
                    release = release, downloading = downloading.value,
                    progress = DownloadProgress(375, 1000), backingUp = false, backupDone = false,
                    phase = UpdatePhase.READY, readyToInstall = ready.value,
                    onConfirm = { confirmed = true },
                    onContinueWithoutBackup = {}, onLater = {}, onSkip = {},
                )
            }
        }
        compose.onNodeWithText("Complete notes").assertExists()
        compose.onNodeWithText("Download", ignoreCase = true).assertExists()
        compose.runOnIdle { downloading.value = true }
        compose.onNodeWithText("37%").assertExists()
        compose.runOnIdle { downloading.value = false; ready.value = true }
        compose.onNodeWithText("Install", ignoreCase = true).performClick()
        compose.runOnIdle { assertTrue(confirmed) }
    }
}
