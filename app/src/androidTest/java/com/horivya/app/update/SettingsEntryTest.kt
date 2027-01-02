package com.horivya.app.update

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.Process
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.horivya.app.HorivyaApp
import com.horivya.app.MainActivity
import com.horivya.app.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import java.io.File

class SettingsEntryTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun setupCanBeSkippedAndDoesNotReappearAfterRecreation() {
        val repository = (compose.activity.application as HorivyaApp).container.settings
        val before = runBlocking { repository.current() }
        try {
            runBlocking {
                repository.setUpdateCheck(false)
                repository.setOnboardingStep(0)
                repository.setOnboardingDone(false)
            }
            val welcome = compose.activity.getString(R.string.onboarding_welcome_title)
            val skip = compose.activity.getString(R.string.suite_skip_setup)
            compose.waitUntil(20_000) { compose.onAllNodesWithText(welcome).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(welcome).assertIsDisplayed()
            compose.waitForIdle()
            saveHorivyaEvidence("first-run-welcome")
            compose.onNodeWithText(skip).performScrollTo().assertIsDisplayed().performClick()
            compose.waitUntil(10_000) { runBlocking { repository.current().onboardingDone } }
            compose.activityRule.scenario.recreate()
            val more = compose.activity.getString(R.string.nav_more)
            compose.waitUntil(20_000) { compose.onAllNodesWithText(more).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(welcome).assertDoesNotExist()
        } finally {
            runBlocking {
                repository.setOnboardingStep(before.onboardingStep)
                repository.setOnboardingDone(before.onboardingDone)
                repository.setUpdateCheck(before.updateCheck == true)
            }
        }
    }

    @Test fun ownLauncherAndSettingsAboutEntry() {
        val app = compose.activity.application as HorivyaApp
        val repository = app.container.settings
        val before = runBlocking { repository.current() }
        try {
            // Disposable test app only. Represent an already configured, existing installation.
            runBlocking {
                repository.setUpdateCheck(false)
                repository.setOnboardingDone(true)
            }

            val launcher = compose.activity.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val entries = launcher.getActivityList(compose.activity.packageName, Process.myUserHandle())
            assertEquals(1, entries.size)
            val actual = entries.single()
            assertEquals(MainActivity::class.java.name, actual.componentName.className)
            assertEquals(R.mipmap.horivya_nocturne, compose.activity.packageManager.getActivityInfo(actual.componentName, 0).icon)
            for (density in listOf(160, 240, 320, 480, 640)) {
                val icon = actual.getIcon(density)
                assertNotNull(icon)
                if (Build.VERSION.SDK_INT >= 26) assertTrue(icon is AdaptiveIconDrawable)
                if (Build.VERSION.SDK_INT >= 33) assertNotNull((icon as AdaptiveIconDrawable).monochrome)
            }
            val more = compose.activity.getString(R.string.nav_more)
            compose.waitUntil(20_000) { compose.onAllNodesWithText(more).fetchSemanticsNodes().isNotEmpty() }
            compose.onAllNodesWithText(more).onFirst().performClick()
            val settings = compose.activity.getString(R.string.nav_settings)
            compose.onNode(hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).performScrollToNode(hasText(settings))
            compose.onNodeWithText(settings).assertIsDisplayed().performClick()
            compose.waitForIdle()
            val search = compose.activity.getString(R.string.settings101_search_hint)
            compose.onNode(hasSetTextAction() and hasText(search)).assertIsDisplayed()
            compose.waitForIdle()
            saveHorivyaEvidence("settings")
            val later = compose.activity.getString(R.string.update_later)
            val close = compose.activity.getString(R.string.update_panel_close)
            repeat(2) { attempt ->
                compose.onNodeWithTag("suite-update-direct").assertIsDisplayed().assertIsEnabled().performClick()
                compose.waitUntil(45_000) {
                    compose.onAllNodesWithText(later).fetchSemanticsNodes().isNotEmpty() ||
                        compose.onAllNodesWithText(close).fetchSemanticsNodes().isNotEmpty()
                }
                saveHorivyaEvidence("manual-direct-${attempt + 1}")
                if (compose.onAllNodesWithText(later).fetchSemanticsNodes().isNotEmpty()) {
                    compose.onAllNodesWithText(later).onLast().performScrollTo().assertIsDisplayed().performClick()
                } else {
                    compose.onAllNodesWithText(close).onLast().performScrollTo().assertIsDisplayed().performClick()
                }
                compose.waitUntil(10_000) { runCatching { compose.onNodeWithTag("suite-update-direct").assertIsDisplayed().assertIsEnabled(); true }.getOrDefault(false) }
            }
            // Stable key: rapid search typing must not lose the editable field when the
            // conditional identity card leaves the LazyColumn.
            compose.onNode(hasSetTextAction() and hasText(search)).performTextInput("actualizar")
            compose.onNode(hasSetTextAction() and hasText("actualizar")).assertExists()
            compose.onNode(hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
                .performScrollToNode(hasText(compose.activity.getString(R.string.settings_update_check_now)))
            compose.onNodeWithText(compose.activity.getString(R.string.settings_update_check_now)).assertIsDisplayed()
            compose.onNode(hasSetTextAction() and hasText("actualizar")).performTextReplacement(compose.activity.getString(R.string.about_title))
            compose.activity.runOnUiThread {
                androidx.core.view.WindowCompat.getInsetsController(compose.activity.window, compose.activity.window.decorView)
                    .hide(androidx.core.view.WindowInsetsCompat.Type.ime())
            }
            val aboutName = compose.activity.getString(R.string.about_name)
            compose.onNode(hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).performScrollToNode(hasText(aboutName))
            compose.onAllNodesWithText(aboutName).onLast().assertIsDisplayed().performClick()
            compose.onNodeWithText(compose.activity.getString(R.string.suite_maintainer)).performScrollTo().assertIsDisplayed()
            saveHorivyaEvidence("about")
        } finally {
            runBlocking {
                repository.setOnboardingDone(before.onboardingDone)
                repository.setUpdateCheck(before.updateCheck == true)
            }
        }
    }
}

internal fun saveHorivyaEvidence(name: String) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val context = instrumentation.targetContext
    val configuration = context.resources.configuration
    val prefix = "${configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK}-${(configuration.fontScale * 100).toInt()}"
    val directory = File(context.getExternalFilesDir(null), "suite-settings-evidence").apply { mkdirs() }
    // Compose semantics can be updated before SurfaceFlinger presents the frame; wait for rendering.
    instrumentation.waitForIdleSync()
    android.os.SystemClock.sleep(600)
    val screen = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
    File(directory, "$prefix-$name.png").outputStream().use { assertTrue(screen.compress(Bitmap.CompressFormat.PNG, 100, it)) }
}
