package com.thepoo7an.unimate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
        composeRule.waitForIdle()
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
