package com.example

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class M2CheckInAndFlareRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun setUp() {
    hiltRule.inject()
  }

  private fun completeOnboardingWithPreset(presetTag: String) {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("onboarding_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("onboarding_lazy_column").performScrollToNode(hasTestTag(presetTag))
    composeTestRule.onNodeWithTag(presetTag).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_lazy_column").performScrollToNode(hasTestTag("onboarding_save_button"))
    composeTestRule.onNodeWithTag("onboarding_save_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_last_logged_label").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun badDayFlow_partialToSaved_stateAwareBleeding_andRedFlagDialAndDismiss_workEndToEnd() {
    completeOnboardingWithPreset("onboarding_preset_post_hysterectomy")

    // Zero-guilt header before first log
    composeTestRule.onNodeWithTag("home_last_logged_label").assertTextContains("Last logged: not yet started")

    // 1-tap "Log a bad day" from Home -> creates FLARE_QUICK partial check-in and navigates to Check-In
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_log_bad_day_button"))
    composeTestRule.onNodeWithTag("home_log_bad_day_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Partial — tap to finish").fetchSemanticsNodes().isNotEmpty() &&
        composeTestRule.onAllNodesWithTag("checkin_source_pill").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_status_pill").assertTextContains("Partial — tap to finish")
    composeTestRule.onNodeWithTag("checkin_source_pill").assertTextContains("Bad-day quick start")

    // Pain >= 7 suggests Flare Mode without auto-switching
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("flare_suggestion_banner"))
    composeTestRule.onNodeWithTag("flare_suggestion_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("flare_suggestion_accept_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Select a pain location -> Tier 1A becomes complete -> "Saved"
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_location_pelvis"))
    composeTestRule.onNodeWithTag("checkin_location_pelvis").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_status_pill"))
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
    }

    // Expand Tier 1B Bleeding -> Post-hysterectomy hides bleeding prompts
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("tier1b_header_bleeding"))
    composeTestRule.onNodeWithTag("tier1b_header_bleeding").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier1b_bleeding_hidden_notice").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tier1b_bleeding_hidden_notice").performScrollTo().assertIsDisplayed()

    // Trigger Red Flag via Tier 1B GI/Bladder ("Unable to pass urine") -> calm prompt appears
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("tier1b_header_gi_bladder"))
    composeTestRule.onNodeWithTag("tier1b_header_gi_bladder").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier1b_bladder_unable_to_pass_urine").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tier1b_bladder_unable_to_pass_urine").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("red_flag_safety_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("red_flag_title").assertTextContains("Consider urgent care")
    composeTestRule.onNodeWithTag("red_flag_summary").assertTextContains("Inability to pass urine", substring = true)

    // Verify Call emergency services fires ACTION_DIAL (never ACTION_CALL)
    composeTestRule.onNodeWithTag("red_flag_call_emergency_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    val app = ApplicationProvider.getApplicationContext<Application>()
    val startedIntent = shadowOf(app).nextStartedActivity
    assertNotNull(startedIntent)
    assertEquals(Intent.ACTION_DIAL, startedIntent.action)
    assertEquals("tel:999", startedIntent.dataString)

    // Dismissing preserves saved Check-In
    composeTestRule.onNodeWithTag("red_flag_dismiss_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("red_flag_safety_dialog").fetchSemanticsNodes().isEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_status_pill"))
    composeTestRule.onNodeWithTag("checkin_status_pill").assertTextContains("Saved")
  }

  @Test
  @Config(fontScale = 1.3f)
  fun largeFontScale130Percent_rendersCheckInAndFlareModeWithoutCrash() {
    completeOnboardingWithPreset("onboarding_preset_standard_cyclic")
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_pain_7"))
    composeTestRule.onNodeWithTag("checkin_pain_7").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_status_pill"))
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("flare_suggestion_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("flare_suggestion_banner"))
    composeTestRule.onNodeWithTag("flare_suggestion_banner").assertIsDisplayed()
  }

  @Test
  fun calendarDateSelection_defaultsToToday_opensClickedDateWindow_andSavesPerDate() {
    completeOnboardingWithPreset("onboarding_preset_standard_cyclic")

    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_window_badge").fetchSemanticsNodes().isNotEmpty()
    }

    // By default Today is selected on Log Details, and Calendar grid is separated onto its own screen
    composeTestRule.onNodeWithTag("checkin_window_badge").assertTextContains("Today")
    assertTrue(composeTestRule.onAllNodesWithTag("checkin_calendar_card").fetchSemanticsNodes().isEmpty())

    // Open separated Calendar screen
    composeTestRule.onNodeWithTag("checkin_open_calendar_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_calendar_card").fetchSemanticsNodes().isNotEmpty()
    }

    val today = LocalDate.now()
    val pastDate = today.minusDays(2)
    if (YearMonth.from(pastDate) != YearMonth.from(today)) {
      composeTestRule.onNodeWithTag("checkin_calendar_lazy_column").performScrollToNode(hasTestTag("checkin_calendar_prev_month"))
      composeTestRule.onNodeWithTag("checkin_calendar_prev_month").performScrollTo().performClick()
      composeTestRule.waitForIdle()
    }

    composeTestRule.onNodeWithTag("checkin_calendar_lazy_column").performScrollToNode(hasTestTag("checkin_calendar_day_$pastDate"))
    composeTestRule.onNodeWithTag("checkin_calendar_day_$pastDate").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Selecting a date returns to Log Details for that selected past date
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_window_past_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_window_badge"))
    composeTestRule.onNodeWithTag("checkin_window_badge").assertTextContains("Selected date")

    // Fill Tier 1A for the past date -> status becomes Saved
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_pain_4"))
    composeTestRule.onNodeWithTag("checkin_pain_4").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_location_pelvis"))
    composeTestRule.onNodeWithTag("checkin_location_pelvis").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_function_mild_work_affected"))
    composeTestRule.onNodeWithTag("checkin_function_mild_work_affected").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_good_day_yes"))
    composeTestRule.onNodeWithTag("checkin_good_day_yes").performScrollTo().performClick()

    // Tap explicit Save Check-In button and verify confirmation banner
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_save_button"))
    composeTestRule.onNodeWithTag("checkin_save_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_save_confirmation_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_save_confirmation_banner")
      .assertTextContains("All activity saved", substring = true)

    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_status_pill"))
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
    }

    // Open Calendar and jump back to Today -> shows fresh unlogged today check-in window
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_open_calendar_button"))
    composeTestRule.onNodeWithTag("checkin_open_calendar_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_calendar_today_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_calendar_today_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Not logged yet today").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_window_badge"))
    composeTestRule.onNodeWithTag("checkin_window_badge").assertTextContains("Today")

    // Open Calendar and click the past date again -> reviews previously entered old-day data in summary & controls
    composeTestRule.onNodeWithTag("checkin_open_calendar_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_calendar_card").fetchSemanticsNodes().isNotEmpty()
    }
    if (YearMonth.from(pastDate) != YearMonth.from(today)) {
      composeTestRule.onNodeWithTag("checkin_calendar_lazy_column").performScrollToNode(hasTestTag("checkin_calendar_prev_month"))
      composeTestRule.onNodeWithTag("checkin_calendar_prev_month").performScrollTo().performClick()
      composeTestRule.waitForIdle()
    }
    composeTestRule.onNodeWithTag("checkin_calendar_lazy_column").performScrollToNode(hasTestTag("checkin_calendar_day_$pastDate"))
    composeTestRule.onNodeWithTag("checkin_calendar_day_$pastDate").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_selected_day_review_summary").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_selected_day_review_summary"))
    composeTestRule.onNodeWithTag("checkin_selected_day_review_summary").assertTextContains("Pain 4/10", substring = true)
    composeTestRule.onNodeWithTag("checkin_selected_day_review_summary").assertTextContains("Good day", substring = true)
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_status_pill"))
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
    }
  }
}
