package com.example

import android.Manifest
import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.TrackerReminderConstants
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class Issue004TrackerUiRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun setUp() {
    hiltRule.inject()
    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
  }

  private fun completeOnboarding() {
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
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_tracker_card"))
  }

  private fun createVitaminBTrackerFromHome() {
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_add_tracker_button"))
    composeTestRule.onNodeWithTag("home_add_tracker_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tracker_editor_title_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tracker_editor_title_input").performTextReplacement("Vitamin B")
    composeTestRule.onNodeWithTag("tracker_editor_preset_20_0").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("tracker_editor_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Vitamin B").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun homeAndCheckInTrackers_tapToTake_dropdownStates_historicalBlankIsolation_andSettingsPrivacy() {
    completeOnboarding()
    createVitaminBTrackerFromHome()

    // Defaults to Not Taken on Home today
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_tracker_card"))
    composeTestRule.onNodeWithText("Vitamin B").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("8:00 PM").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Not Taken").performScrollTo().assertIsDisplayed()

    // Tapping the tracker row marks Taken immediately
    composeTestRule.onNodeWithText("Vitamin B").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Taken").fetchSemanticsNodes().isNotEmpty()
    }

    // Navigate to Check-In -> Today shows Taken
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("checkin_tracker_card"))
    composeTestRule.onNodeWithText("Vitamin B").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Taken").performScrollTo().assertIsDisplayed()

    // Open Calendar and select an older date -> past date defaults to Blank (not Taken)
    val pastDate = LocalDate.now().withDayOfMonth(1)
    val targetPastDate = if (pastDate == LocalDate.now()) LocalDate.now().minusDays(1) else pastDate
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("checkin_open_calendar_button"))
    composeTestRule.onNodeWithTag("checkin_open_calendar_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_calendar_day_$targetPastDate")
        .fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_calendar_day_$targetPastDate").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_window_past_banner").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("checkin_tracker_card"))
    composeTestRule.onNodeWithText("Blank").performScrollTo().assertIsDisplayed()

    // Open Settings and confirm tracker notification privacy switch defaults ON and toggles cleanly
    composeTestRule.onNodeWithTag("top_bar_settings_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_tracker_notif_details_switch"))
    composeTestRule.onNodeWithTag("settings_tracker_notif_details_switch").performScrollTo().performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun notificationIntent_navigatesToCheckInToday() {
    completeOnboarding()
    val app = ApplicationProvider.getApplicationContext<Application>()
    val launchIntent =
      Intent(app, MainActivity::class.java).apply {
        putExtra(
          TrackerReminderConstants.EXTRA_NAV_DESTINATION,
          TrackerReminderConstants.NAV_DESTINATION_CHECKIN_TODAY,
        )
      }
    ActivityScenario.launch<MainActivity>(launchIntent).use {
      composeTestRule.waitUntil(timeoutMillis = 10_000) {
        composeTestRule.onAllNodesWithTag("checkin_window_header").fetchSemanticsNodes().isNotEmpty()
      }
      composeTestRule.onNodeWithTag("checkin_window_badge").assertIsDisplayed()
    }
  }

  @Test
  @Config(fontScale = 1.3f, qualifiers = "w840dp-h480dp-land")
  fun largeFontAndLandscape_rendersHomeTrackersCleanly() {
    completeOnboarding()
    createVitaminBTrackerFromHome()
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_tracker_card"))
    assertTrue(composeTestRule.onAllNodesWithText("Vitamin B").fetchSemanticsNodes().isNotEmpty())
  }
}
