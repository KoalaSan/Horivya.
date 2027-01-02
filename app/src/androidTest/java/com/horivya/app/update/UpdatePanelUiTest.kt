package com.horivya.app.update

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.horivya.app.ui.update.DownloadProgress
import com.horivya.app.ui.update.UpdateAvailableDialog
import com.horivya.app.ui.update.UpdatePhase
import com.horivya.app.ui.update.ManualCheckDialog
import com.horivya.app.R
import androidx.test.platform.app.InstrumentationRegistry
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
        saveHorivyaEvidence("fixture-offer")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(context.getString(R.string.update_download)).assertExists()
        compose.runOnIdle { downloading.value = true }
        compose.onNodeWithText("37%").performScrollTo().assertExists()
        saveHorivyaEvidence("fixture-progress")
        compose.runOnIdle { downloading.value = false; ready.value = true }
        compose.onNodeWithText(context.getString(R.string.update_install)).performScrollTo().assertIsDisplayed()
        compose.waitForIdle()
        saveHorivyaEvidence("fixture-ready")
        compose.onNodeWithText(context.getString(R.string.update_install)).performClick()
        compose.runOnIdle { assertTrue(confirmed) }
    }

    @Test fun manualSheetShowsCheckingCurrentAndRetryableError() {
        val checking = mutableStateOf(true)
        val result = mutableStateOf<UpdateResult?>(null)
        var retries = 0
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            MaterialTheme {
                ManualCheckDialog(checking.value, result.value, {}, { retries++ })
            }
        }
        compose.onNodeWithText(context.getString(R.string.settings_update_checking)).assertExists()
        saveHorivyaEvidence("fixture-checking")
        compose.runOnIdle { checking.value = false; result.value = UpdateResult.UpToDate }
        compose.onNodeWithText(context.getString(R.string.update_up_to_date)).assertExists()
        saveHorivyaEvidence("fixture-current")
        compose.runOnIdle { result.value = UpdateResult.Failed("test", reachedServer = false) }
        compose.onNodeWithText(context.getString(R.string.update_panel_retry)).performScrollTo().performClick()
        compose.runOnIdle { assertTrue(retries == 1) }
        saveHorivyaEvidence("fixture-error")
    }
}
