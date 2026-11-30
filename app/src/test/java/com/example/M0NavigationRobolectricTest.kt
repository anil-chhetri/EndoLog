package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class M0NavigationRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun setUp() {
    hiltRule.inject()
  }

  private fun completeInitialOnboarding() {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("onboarding_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("onboarding_lazy_column")
      .performScrollToNode(hasTestTag("onboarding_preset_standard_cyclic"))
    composeTestRule.onNodeWithTag("onboarding_preset_standard_cyclic").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_lazy_column")
      .performScrollToNode(hasTestTag("onboarding_save_button"))
    composeTestRule.onNodeWithTag("onboarding_save_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun launch_shouldOnboardAndNavigateAllTabsAndSubScreensWithoutCrash() {
    composeTestRule.waitForIdle()
    completeInitialOnboarding()

    // Home screen visible after onboarding
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_checkin_button"))
    composeTestRule.onNodeWithTag("home_open_checkin_button").performScrollTo().assertIsDisplayed()

    // Navigate to Check-In tab
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasText("Overall Pain"))
    composeTestRule.onNodeWithText("Overall Pain").assertIsDisplayed()

    // Navigate to Timeline tab
    composeTestRule.onNodeWithTag("nav_timeline_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("timeline_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("timeline_lazy_column").performScrollToNode(hasText("No timeline entries yet"))
    composeTestRule.onNodeWithText("No timeline entries yet").assertIsDisplayed()

    // Navigate to Insights tab
    composeTestRule.onNodeWithTag("nav_insights_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("insights_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("insights_lazy_column").performScrollToNode(hasText("Not enough good days yet"))
    composeTestRule.onNodeWithText("Not enough good days yet").assertIsDisplayed()

    // Navigate back to Home tab, then open Export Prep
    composeTestRule.onNodeWithTag("nav_home_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_export_button"))
    composeTestRule.onNodeWithTag("home_open_export_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("export_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("export_lazy_column").performScrollToNode(hasText("5 Redaction Categories (M6)"))
    composeTestRule.onNodeWithText("5 Redaction Categories (M6)").assertIsDisplayed()

    // Close Export Prep back to Home
    composeTestRule.onNodeWithTag("export_lazy_column").performScrollToNode(hasTestTag("export_close_button"))
    composeTestRule.onNodeWithTag("export_close_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()

    // Open Settings from top bar
    composeTestRule.onNodeWithTag("top_bar_settings_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasText("Privacy & Safety Architecture"))
    composeTestRule.onNodeWithText("Privacy & Safety Architecture").assertIsDisplayed()

    // Toggle Flare Mode from Settings and wait for async DataStore write -> Flow emission
    composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasTestTag("settings_flare_mode_switch"))
    composeTestRule.onNodeWithTag("settings_flare_mode_switch").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Flare Mode: On").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column").performScrollToNode(hasText("Flare Mode: On"))
    composeTestRule.onNodeWithText("Flare Mode: On").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w840dp-h480dp-land")
  fun landscapeAndExpandedWidth_shouldRenderNavigationRailAndHomeContent() {
    composeTestRule.waitForIdle()
    completeInitialOnboarding()
    composeTestRule.onNodeWithTag("nav_home_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_checkin_button"))
    composeTestRule.onNodeWithTag("home_open_checkin_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  @Config(fontScale = 1.3f)
  fun largeFontScale130Percent_shouldDisplayOnboardingAndHomeWithoutCrash() {
    composeTestRule.waitForIdle()
    completeInitialOnboarding()
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_open_checkin_button"))
    composeTestRule.onNodeWithTag("home_open_checkin_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_flare_mode_switch"))
    composeTestRule.onNodeWithTag("home_flare_mode_switch").performScrollTo().assertIsDisplayed()
  }
}
