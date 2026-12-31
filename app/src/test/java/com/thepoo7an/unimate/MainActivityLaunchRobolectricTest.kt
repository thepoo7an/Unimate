package com.thepoo7an.unimate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = UniMateApplication::class)
class MainActivityLaunchRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `main activity launches and navigates across all screens and toggles language without crashing`() {
        // Fresh install must show the mandatory full-screen onboarding wizard first
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasTestTag("full_onboarding_screen")
            ).fetchSemanticsNodes().isNotEmpty()
        }

        // Step 1: Enter required name and pick custom major
        composeRule.onNodeWithTag("full_onboard_input_name").performScrollTo().performTextInput("پویان")
        composeRule.onNodeWithTag("full_onboard_major_other").performScrollTo().performClick()
        composeRule.onNodeWithTag("full_onboard_input_custom_major").performScrollTo().performTextInput("مهندسی نرم‌افزار")
        composeRule.onNodeWithTag("full_onboard_step1_next").performClick()

        // Step 2: Select term 3 and run analysis
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasTestTag("full_onboard_term_3")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("full_onboard_term_3").performScrollTo().performClick()
        composeRule.onNodeWithTag("full_onboard_analyze_button").performClick()

        // Step 3: Wait for analysis reveal and enter the optimized app
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasTestTag("full_onboard_enter_app")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("full_onboard_enter_app").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasTestTag("dashboard_upcoming_hero_card")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_upcoming_hero_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_item_timetable").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_item_courses").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_item_gpa").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_item_calendar_tasks").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("topbar_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_backup_card").performScrollTo().assertExists()

        // Toggle language to English and verify localized string update without Hilt/Context crash
        composeRule.onNodeWithTag("settings_lang_en").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasText("Privacy & Backup")
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Privacy & Backup").performScrollTo().assertExists()

        // Navigate back from Settings to CalendarTasks, then to Dashboard in English mode
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_item_dashboard").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_upcoming_hero_card").assertIsDisplayed()
    }
}
