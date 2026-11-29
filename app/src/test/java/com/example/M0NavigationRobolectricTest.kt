package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M0NavigationRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun launch_shouldDisplayHomeAndNavigateAllTabsAndSubScreensWithoutCrash() {
    composeTestRule.waitForIdle()

    // Home screen visible on launch
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_checkin_button"))
    composeTestRule.onNodeWithTag("home_open_checkin_button").performScrollTo().assertIsDisplayed()

    // Navigate to Check-In tab
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Tier 1A Quick-Log (M2)").assertIsDisplayed()

    // Navigate to Timeline tab
    composeTestRule.onNodeWithTag("nav_timeline_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("No timeline entries yet").assertIsDisplayed()

    // Navigate to Insights tab
    composeTestRule.onNodeWithTag("nav_insights_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Not enough good days yet").assertIsDisplayed()

    // Navigate back to Home tab, then open Export Prep
    composeTestRule.onNodeWithTag("nav_home_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_export_button"))
    composeTestRule.onNodeWithTag("home_open_export_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("5 Redaction Categories (M6)").assertIsDisplayed()

    // Close Export Prep back to Home
    composeTestRule.onNodeWithTag("export_lazy_column").performScrollToNode(hasTestTag("export_close_button"))
    composeTestRule.onNodeWithTag("export_close_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()

    // Open Settings from top bar
    composeTestRule.onNodeWithTag("top_bar_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasText("Privacy & Safety Architecture"))
    composeTestRule.onNodeWithText("Privacy & Safety Architecture").assertIsDisplayed()

    // Toggle Flare Mode from Settings and wait for async DataStore write -> Flow emission
    composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_flare_mode_switch"))
    composeTestRule.onNodeWithTag("settings_flare_mode_switch").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithText("Flare Mode: On").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasText("Flare Mode: On"))
    composeTestRule.onNodeWithText("Flare Mode: On").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h480dp-land")
  fun landscapeAndExpandedWidth_shouldRenderNavigationRailAndHomeContent() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_home_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_checkin_button"))
    composeTestRule.onNodeWithTag("home_open_checkin_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(fontScale = 1.3f)
  fun largeFontScale130Percent_shouldDisplayHomeAndPrimaryActionsWithoutCrash() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_checkin_button"))
    composeTestRule.onNodeWithTag("home_open_checkin_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_flare_mode_switch"))
    composeTestRule.onNodeWithTag("home_flare_mode_switch").performScrollTo().assertIsDisplayed()
  }
}
