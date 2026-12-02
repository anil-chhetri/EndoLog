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
class HelpAndModernUiRobolectricTest {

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
  fun settingsHelpButton_opensHelpGuide_filtersSections_andExplainsAllQuestions() {
    completeInitialOnboarding()

    // Open Settings -> tap Help button
    composeTestRule.onNodeWithTag("top_bar_settings_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_help_button"))
    composeTestRule.onNodeWithTag("settings_help_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("help_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }

    // Quick Log question guide is expanded by default
    composeTestRule.onNodeWithTag("help_lazy_column")
      .performScrollToNode(hasText("Overall Pain", substring = true))
    composeTestRule.onNodeWithText("Overall Pain", substring = true).assertIsDisplayed()

    // Filter to Questions and expand More Details to see Tier 1B questions
    composeTestRule.onNodeWithTag("help_lazy_column")
      .performScrollToNode(hasTestTag("help_filter_questions"))
    composeTestRule.onNodeWithTag("help_filter_questions").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("help_lazy_column")
      .performScrollToNode(hasTestTag("help_topic_more_details"))
    composeTestRule.onNodeWithTag("help_topic_more_details").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Pain Quality & Pain Pattern", substring = true)
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule.onNodeWithTag("help_lazy_column")
      .performScrollToNode(hasText("Pain Quality & Pain Pattern", substring = true))
    composeTestRule.onNodeWithText("Pain Quality & Pain Pattern", substring = true).assertIsDisplayed()

    // Navigate back to Settings
    composeTestRule.onNodeWithTag("help_lazy_column")
      .performScrollToNode(hasTestTag("help_back_button"))
    composeTestRule.onNodeWithTag("help_back_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  @Config(fontScale = 1.3f)
  fun progressiveFocusFilters_workCleanlyAt130PercentFontScale() {
    completeInitialOnboarding()

    // Check-In focus filters narrow cards cleanly without crash
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("checkin_filter_details"))
    composeTestRule.onNodeWithTag("checkin_filter_details").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier1b_header_sleep"))
    composeTestRule.onNodeWithTag("tier1b_header_sleep").assertIsDisplayed()

    // Reset back to All
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("checkin_filter_all"))
    composeTestRule.onNodeWithTag("checkin_filter_all").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("checkin_tier1a_section"))
    composeTestRule.onNodeWithTag("checkin_tier1a_section").assertIsDisplayed()
  }
}
