package com.wateera.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WateeraEmulatorAuditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var device: UiDevice
    private val screenshotDir = File("/sdcard/Download/wateera_qa")
    private var caughtException: Throwable? = null
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    @Before
    fun setUp() {
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        if (!screenshotDir.exists()) {
            screenshotDir.mkdirs()
        }
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            caughtException = throwable
        }
    }

    @After
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        assertNull("Uncaught exception during emulator audit: ${caughtException?.stackTraceToString()}", caughtException)
    }

    private fun snap(name: String) {
        composeRule.waitForIdle()
        Thread.sleep(600)
        val out = File(screenshotDir, "$name.png")
        device.takeScreenshot(out)
    }

    private fun clickTextIfPresent(text: String, substring: Boolean = false): Boolean {
        return runCatching {
            val matches = composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes()
            if (matches.isNotEmpty()) {
                composeRule.onAllNodesWithText(text, substring = substring).onFirst().performClick()
                composeRule.waitForIdle()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    @Test
    fun fullScreenAndLocaleVisualAudit() {
        composeRule.waitForIdle()
        Thread.sleep(1200)

        // 1. Onboarding — Default Arabic (ar-EG)
        snap("01_onboarding_ar_eg")

        // Switch to English inside Onboarding to verify LTR & non-wrapping header
        if (clickTextIfPresent("English")) {
            Thread.sleep(1000)
            snap("02_onboarding_english_ltr")

            // Verify app title is displayed on screen in English mode
            composeRule.onAllNodesWithText("Wateera", substring = true).onFirst().assertIsDisplayed()

            // Switch back to Egyptian Arabic
            clickTextIfPresent("العربية (مصر)")
            Thread.sleep(1000)
        }

        // Skip Onboarding to enter main app shell
        if (!clickTextIfPresent("تخطّي")) {
            clickTextIfPresent("Skip")
        }
        Thread.sleep(900)

        // 2. Main Tab 1 — Today (النهاردة)
        snap("03_tab_today")

        // Open Quick Add (+) sheet
        runCatching {
            composeRule.onNodeWithContentDescription("إضافة مهمة").performClick()
            Thread.sleep(500)
            snap("04_sheet_quick_add")
            device.pressBack()
            Thread.sleep(400)
        }

        // Open Global Search sheet if search icon present
        runCatching {
            val searchNodes = composeRule.onAllNodes(hasContentDescription("بحث", substring = true))
                .fetchSemanticsNodes()
            if (searchNodes.isNotEmpty()) {
                composeRule.onAllNodes(hasContentDescription("بحث", substring = true)).onFirst().performClick()
                Thread.sleep(500)
                snap("05_sheet_global_search")
                device.pressBack()
                Thread.sleep(400)
            }
        }

        // 3. Main Tab 2 — Rhythm (الإيقاع) + Sub-tabs
        if (clickTextIfPresent("الإيقاع") || clickTextIfPresent("Rhythm")) {
            snap("06_tab_rhythm_habits")
            if (clickTextIfPresent("العبادة") || clickTextIfPresent("Worship")) {
                snap("07_rhythm_worship")
            }
            if (clickTextIfPresent("التسبيح") || clickTextIfPresent("Tasbeeh")) {
                snap("08_rhythm_tasbeeh")
            }
        }

        // 4. Main Tab 3 — Growth (النمو) + Sub-tabs
        if (clickTextIfPresent("النمو") || clickTextIfPresent("Growth")) {
            snap("09_tab_growth_plans")
            if (clickTextIfPresent("الدفتر") || clickTextIfPresent("Notebook")) {
                snap("10_growth_notebook")
            }
            if (clickTextIfPresent("الأهداف") || clickTextIfPresent("Goals")) {
                snap("11_growth_roadmaps")
            }
        }

        // 5. Main Tab 4 — Studio (الاستوديو / Settings)
        if (clickTextIfPresent("الاستوديو") || clickTextIfPresent("Studio")) {
            snap("12_tab_studio_hub")
            if (clickTextIfPresent("مربعات") || clickTextIfPresent("Bento")) {
                snap("13_studio_bento")
            }
            if (clickTextIfPresent("منسدلة") || clickTextIfPresent("Accordions")) {
                snap("14_studio_accordion")
            }
            if (clickTextIfPresent("صفحات") || clickTextIfPresent("Hub")) {
                snap("15_studio_hub_restored")
            }
        }

        // Return to Today via Back stack check
        device.pressBack()
        Thread.sleep(500)
        snap("16_after_back_navigation")
    }
}
