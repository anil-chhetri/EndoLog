package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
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
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.ReliefReminderConstants
import com.example.notifications.ReliefReminderReceiver
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class M4LongitudinalModulesRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun setUp() {
    hiltRule.inject()
  }

  private fun completeOnboardingAndOpenTimeline() {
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
      composeTestRule.onAllNodesWithTag("nav_timeline_tab").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_timeline_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("timeline_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun waitAndScrollToTimelineNode(tag: String) {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column").performScrollToNode(hasTestTag(tag))
      }.isSuccess
    }
  }

  private fun waitForDialogClosed(dialogTag: String) {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag(dialogTag).fetchSemanticsNodes().isEmpty()
    }
  }

  @Test
  fun t16_treatmentAdherenceDenominator_sideEffects_andRequiredEditReason() {
    completeOnboardingAndOpenTimeline()

    waitAndScrollToTimelineNode("timeline_tab_treatments")
    composeTestRule.onNodeWithTag("timeline_tab_treatments").performScrollTo().performClick()
    waitAndScrollToTimelineNode("treatment_add_button")

    // Add continuous treatment
    composeTestRule.onNodeWithTag("treatment_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("treatment_name_input").performScrollTo().performTextReplacement("Dienogest")
    composeTestRule.onNodeWithTag("treatment_dose_input").performScrollTo().performTextReplacement("2 mg daily")
    composeTestRule.onNodeWithTag("treatment_save_button").performClick()

    waitForDialogClosed("treatment_editor_dialog")
    waitAndScrollToTimelineNode("treatment_card_0")

    // Log 3 taken + 1 missed -> adherence displays exact denominator '1 missed of 4 expected' (never bare %)
    repeat(3) {
      waitAndScrollToTimelineNode("treatment_log_taken_0")
      composeTestRule.onNodeWithTag("treatment_log_taken_0").performScrollTo().performClick()
      composeTestRule.waitForIdle()
    }
    waitAndScrollToTimelineNode("treatment_log_missed_0")
    composeTestRule.onNodeWithTag("treatment_log_missed_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("1 missed of 4 expected", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }
    waitAndScrollToTimelineNode("treatment_adherence_0")
    composeTestRule.onNodeWithTag("treatment_adherence_0")
      .assertTextContains("1 missed of 4 expected", substring = true)

    // Log side effect (Nausea)
    waitAndScrollToTimelineNode("treatment_add_side_effect_0")
    composeTestRule.onNodeWithTag("treatment_add_side_effect_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("side_effect_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("side_effect_type_nausea").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("side_effect_save_button").performClick()
    waitForDialogClosed("side_effect_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("Nausea", substring = true))
      }.isSuccess
    }

    // Edit/stop requires changeReason
    waitAndScrollToTimelineNode("treatment_edit_0")
    composeTestRule.onNodeWithTag("treatment_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("treatment_active_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("treatment_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_dialog_error").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("treatment_change_reason_input")
      .performScrollTo()
      .performTextReplacement("Headaches too strong")
    composeTestRule.onNodeWithTag("treatment_save_button").performClick()
    waitForDialogClosed("treatment_editor_dialog")
    waitAndScrollToTimelineNode("treatment_change_reason_0")
    composeTestRule.onNodeWithTag("treatment_change_reason_0")
      .assertTextContains("Headaches too strong", substring = true)
  }

  @Test
  fun t17_rescueMedsMultipleDoses_neutralNotificationCopy_deniedPermissionFallback_andDelayedRelief() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    // Start with permission granted for first reminder test, then verify receiver copy
    shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    completeOnboardingAndOpenTimeline()

    waitAndScrollToTimelineNode("timeline_tab_meds")
    composeTestRule.onNodeWithTag("timeline_tab_meds").performScrollTo().performClick()
    waitAndScrollToTimelineNode("rescue_med_add_button")

    // Dose 1 with reminder enabled (permission granted)
    composeTestRule.onNodeWithTag("rescue_med_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("rescue_med_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("med_drug_input").performScrollTo().performTextReplacement("Ibuprofen")
    composeTestRule.onNodeWithTag("med_dose_input").performScrollTo().performTextReplacement("400 mg")
    composeTestRule.onNodeWithTag("med_timing_before_peak").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("med_reminder_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("med_save_button").performClick()

    waitForDialogClosed("rescue_med_dialog")
    waitAndScrollToTimelineNode("rescue_med_card_0")

    // Trigger ReliefReminderReceiver directly to verify neutral lock-screen copy with zero clinical leakage
    val receiver = ReliefReminderReceiver()
    receiver.onReceive(
      app,
      Intent(ReliefReminderConstants.ACTION_RELIEF_REMINDER).putExtra(
        ReliefReminderConstants.EXTRA_REMINDER_SLOT,
        42,
      ),
    )
    val notificationManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val activeNotifications = shadowOf(notificationManager).allNotifications
    assertTrue(activeNotifications.isNotEmpty())
    val posted = activeNotifications.last()
    val bodyText = posted.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
    assertEquals(ReliefReminderConstants.NOTIFICATION_BODY, bodyText)
    assertFalse(bodyText.contains("Ibuprofen", ignoreCase = true))
    assertFalse(bodyText.contains("pain", ignoreCase = true))

    // Log delayed 0–10 relief score attached to Dose 1
    waitAndScrollToTimelineNode("rescue_med_log_relief_0")
    composeTestRule.onNodeWithTag("rescue_med_log_relief_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("log_relief_later_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("med_later_relief_8").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("med_later_relief_save_button").performClick()
    waitForDialogClosed("log_relief_later_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("Relief logged: 8 / 10"))
      }.isSuccess
    }

    // Deny POST_NOTIFICATIONS, log Dose 2 with reminder enabled -> skip rationale -> saves cleanly without crash
    shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
    waitAndScrollToTimelineNode("rescue_med_add_button")
    composeTestRule.onNodeWithTag("rescue_med_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("rescue_med_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("med_drug_input").performScrollTo().performTextReplacement("Naproxen")
    composeTestRule.onNodeWithTag("med_dose_input").performScrollTo().performTextReplacement("250 mg")
    composeTestRule.onNodeWithTag("med_reminder_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("med_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("notification_rationale_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("notification_rationale_skip_button").performClick()
    waitForDialogClosed("rescue_med_dialog")
    waitAndScrollToTimelineNode("rescue_med_card_1")
  }

  @Test
  fun t18_t19_t20_surgeryBaseline_scans_careTeam_physio_comorbidities_fertility_andLifeEvents() {
    completeOnboardingAndOpenTimeline()

    // Verify Timeline empty state shows no placeholder life events
    waitAndScrollToTimelineNode("timeline_empty_card")
    composeTestRule.onNodeWithText("No timeline entries yet").assertIsDisplayed()

    // T18: Surgery & Scan / Review tab
    waitAndScrollToTimelineNode("timeline_tab_surgery_scans")
    composeTestRule.onNodeWithTag("timeline_tab_surgery_scans").performScrollTo().performClick()
    waitAndScrollToTimelineNode("surgeries_empty_card")
    composeTestRule.onNodeWithText("No surgeries logged yet").assertIsDisplayed()

    waitAndScrollToTimelineNode("surgery_add_button")
    composeTestRule.onNodeWithTag("surgery_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("surgery_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("surgery_procedure_input").performScrollTo().performTextReplacement("Excision laparoscopy")
    composeTestRule.onNodeWithTag("surgery_baseline_pain_input").performScrollTo().performTextReplacement("8")
    composeTestRule.onNodeWithTag("surgery_baseline_good_rate_input").performScrollTo().performTextReplacement("25")
    composeTestRule.onNodeWithTag("surgery_save_button").performClick()
    waitForDialogClosed("surgery_editor_dialog")
    waitAndScrollToTimelineNode("surgery_card_0")

    waitAndScrollToTimelineNode("scan_add_button")
    composeTestRule.onNodeWithTag("scan_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("scan_review_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("scan_type_mri").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("scan_cyst_size_input").performScrollTo().performTextReplacement("34")
    composeTestRule.onNodeWithTag("scan_escalation_input").performScrollTo()
      .performTextReplacement("Urgent review if severe acute pelvic pain")
    composeTestRule.onNodeWithTag("scan_save_button").performClick()
    waitForDialogClosed("scan_review_editor_dialog")
    waitAndScrollToTimelineNode("scan_card_0")

    // T19: Care & Health tab (Fertility -> Actively Trying updates StateResolver, Comorbidities, Care Team, Physio)
    waitAndScrollToTimelineNode("timeline_tab_care_health")
    composeTestRule.onNodeWithTag("timeline_tab_care_health").performScrollTo().performClick()
    waitAndScrollToTimelineNode("care_fertility_card")
    composeTestRule.onNodeWithTag("care_fertility_actively_trying").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("care_fertility_suppression_paused_notice")
        .fetchSemanticsNodes().isNotEmpty()
    }

    // Toggle Migraine comorbidity flare
    waitAndScrollToTimelineNode("comorbidity_toggle_migraine")
    composeTestRule.onNodeWithTag("comorbidity_toggle_migraine").performScrollTo().performClick()

    // Add Care Team Member
    waitAndScrollToTimelineNode("care_team_add_button")
    composeTestRule.onNodeWithTag("care_team_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("care_team_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("care_team_name_input").performScrollTo().performTextReplacement("St Thomas Endo Centre")
    composeTestRule.onNodeWithTag("care_team_save_button").performClick()
    waitForDialogClosed("care_team_editor_dialog")
    waitAndScrollToTimelineNode("care_team_card_0")

    // Log Pelvic Physio
    waitAndScrollToTimelineNode("physio_add_button")
    composeTestRule.onNodeWithTag("physio_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("physio_log_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("physio_save_button").performClick()
    waitForDialogClosed("physio_log_dialog")
    waitAndScrollToTimelineNode("physio_card_0")

    // T20 Entry Point 1 (Timeline): Reject 121 chars, then save valid Life Event
    waitAndScrollToTimelineNode("timeline_add_life_event_button")
    composeTestRule.onNodeWithTag("timeline_add_life_event_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("life_event_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("life_event_title_input").performScrollTo().performTextReplacement("l".repeat(121))
    composeTestRule.onNodeWithTag("life_event_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("life_event_error").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("life_event_title_input").performScrollTo().performTextReplacement("Moved flat with stairs")
    composeTestRule.onNodeWithTag("life_event_save_button").performClick()
    waitForDialogClosed("life_event_dialog")

    // T20 Entry Point 2 (Check-In overflow '+ Life event')
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_overflow_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_overflow_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_overflow_add_life_event").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_overflow_add_life_event").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("life_event_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("life_event_title_input").performScrollTo().performTextReplacement("Flu recovery week")
    composeTestRule.onNodeWithTag("life_event_type_illness").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("life_event_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_life_event_banner").fetchSemanticsNodes().isNotEmpty()
    }

    // Switch back to Timeline section and verify medical + life events appear together chronologically
    composeTestRule.onNodeWithTag("nav_timeline_tab").performClick()
    waitAndScrollToTimelineNode("timeline_tab_timeline")
    composeTestRule.onNodeWithTag("timeline_tab_timeline").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("Excision laparoscopy", substring = true))
      }.isSuccess
    }
    composeTestRule.onNodeWithTag("timeline_lazy_column")
      .performScrollToNode(hasText("Flu recovery week", substring = true))
    composeTestRule.onNodeWithText("Flu recovery week", substring = true).assertIsDisplayed()
  }

  @Test
  @Config(fontScale = 1.3f)
  fun largeFontScale130Percent_rendersTimelineTabsWithoutCrash() {
    completeOnboardingAndOpenTimeline()
    waitAndScrollToTimelineNode("timeline_add_life_event_button")
    composeTestRule.onNodeWithTag("timeline_add_life_event_button").performScrollTo().assertIsDisplayed()
    waitAndScrollToTimelineNode("timeline_tab_treatments")
    composeTestRule.onNodeWithTag("timeline_tab_treatments").performScrollTo().assertIsDisplayed()
    waitAndScrollToTimelineNode("timeline_tab_care_health")
    composeTestRule.onNodeWithTag("timeline_tab_care_health").performScrollTo().assertIsDisplayed()
  }
}
