package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import java.time.LocalDate
import java.time.YearMonth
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

  @Test
  fun t21_build4VersionGate_emptyStates_crudEditDelete_medValidation_andTimelineFilters() {
    assertTrue(BuildConfig.VERSION_CODE >= 5)
    assertTrue(BuildConfig.VERSION_NAME.startsWith("1.0.0-m"))

    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

    completeOnboardingAndOpenTimeline()

    // 1. Empty states across all module tabs
    waitAndScrollToTimelineNode("timeline_empty_card")

    waitAndScrollToTimelineNode("timeline_tab_treatments")
    composeTestRule.onNodeWithTag("timeline_tab_treatments").performScrollTo().performClick()
    waitAndScrollToTimelineNode("treatments_empty_card")

    // Add PRN treatment -> verify count-only (no %), log 1 taken, add + remove side effect
    waitAndScrollToTimelineNode("treatment_add_button")
    composeTestRule.onNodeWithTag("treatment_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("treatment_name_input").performScrollTo().performTextReplacement("Buscopan")
    composeTestRule.onNodeWithTag("treatment_dose_input").performScrollTo().performTextReplacement("10 mg PRN")
    composeTestRule.onNodeWithTag("treatment_regimen_prn").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("treatment_save_button").performClick()
    waitForDialogClosed("treatment_editor_dialog")
    waitAndScrollToTimelineNode("treatment_adherence_0")
    composeTestRule.onNodeWithTag("treatment_adherence_0")
      .assertTextContains("0 doses logged (PRN — no adherence target)", substring = true)

    waitAndScrollToTimelineNode("treatment_log_taken_0")
    composeTestRule.onNodeWithTag("treatment_log_taken_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("1 dose logged (PRN — no adherence target)", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }

    waitAndScrollToTimelineNode("treatment_add_side_effect_0")
    composeTestRule.onNodeWithTag("treatment_add_side_effect_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("side_effect_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("side_effect_save_button").performClick()
    waitForDialogClosed("side_effect_dialog")
    waitAndScrollToTimelineNode("treatment_se_del_0_0")
    composeTestRule.onNodeWithTag("treatment_se_del_0_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_se_del_0_0").fetchSemanticsNodes().isEmpty()
    }

    // 2. Rescue Meds empty state + pre-permission blank validation + add/delete
    waitAndScrollToTimelineNode("timeline_tab_meds")
    composeTestRule.onNodeWithTag("timeline_tab_meds").performScrollTo().performClick()
    waitAndScrollToTimelineNode("rescue_meds_empty_card")

    waitAndScrollToTimelineNode("rescue_med_add_button")
    composeTestRule.onNodeWithTag("rescue_med_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("rescue_med_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    // Enable reminder on blank fields -> should show validation error, NOT notification rationale
    composeTestRule.onNodeWithTag("med_reminder_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("med_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("med_dialog_error").fetchSemanticsNodes().isNotEmpty()
    }
    assertTrue(
      composeTestRule.onAllNodesWithTag("notification_rationale_dialog").fetchSemanticsNodes().isEmpty(),
    )
    composeTestRule.onNodeWithTag("med_reminder_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("med_drug_input").performScrollTo().performTextReplacement("Paracetamol")
    composeTestRule.onNodeWithTag("med_dose_input").performScrollTo().performTextReplacement("1000 mg")
    composeTestRule.onNodeWithTag("med_save_button").performClick()
    waitForDialogClosed("rescue_med_dialog")
    waitAndScrollToTimelineNode("rescue_med_delete_0")
    composeTestRule.onNodeWithTag("rescue_med_delete_0").performScrollTo().performClick()
    waitAndScrollToTimelineNode("rescue_meds_empty_card")

    // 3. Surgery & Scans empty states + Edit + Delete
    waitAndScrollToTimelineNode("timeline_tab_surgery_scans")
    composeTestRule.onNodeWithTag("timeline_tab_surgery_scans").performScrollTo().performClick()
    waitAndScrollToTimelineNode("surgeries_empty_card")
    waitAndScrollToTimelineNode("scans_empty_card")

    waitAndScrollToTimelineNode("surgery_add_button")
    composeTestRule.onNodeWithTag("surgery_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("surgery_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("surgery_procedure_input").performScrollTo().performTextReplacement("Diagnostic laparoscopy")
    composeTestRule.onNodeWithTag("surgery_save_button").performClick()
    waitForDialogClosed("surgery_editor_dialog")
    waitAndScrollToTimelineNode("surgery_edit_0")
    composeTestRule.onNodeWithTag("surgery_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("surgery_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("surgery_procedure_input").performScrollTo().performTextReplacement("Excision laparoscopy updated")
    composeTestRule.onNodeWithTag("surgery_save_button").performClick()
    waitForDialogClosed("surgery_editor_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Excision laparoscopy updated", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }
    waitAndScrollToTimelineNode("surgery_delete_0")
    composeTestRule.onNodeWithTag("surgery_delete_0").performScrollTo().performClick()
    waitAndScrollToTimelineNode("surgeries_empty_card")

    waitAndScrollToTimelineNode("scan_add_button")
    composeTestRule.onNodeWithTag("scan_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("scan_review_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("scan_cyst_size_input").performScrollTo().performTextReplacement("28")
    composeTestRule.onNodeWithTag("scan_save_button").performClick()
    waitForDialogClosed("scan_review_editor_dialog")
    waitAndScrollToTimelineNode("scan_edit_0")
    composeTestRule.onNodeWithTag("scan_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("scan_review_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("scan_cyst_size_input").performScrollTo().performTextReplacement("31")
    composeTestRule.onNodeWithTag("scan_save_button").performClick()
    waitForDialogClosed("scan_review_editor_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Cyst size: 31 mm", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }
    waitAndScrollToTimelineNode("scan_delete_0")
    composeTestRule.onNodeWithTag("scan_delete_0").performScrollTo().performClick()
    waitAndScrollToTimelineNode("scans_empty_card")

    // 4. Care & Health empty states + Care Team Edit/Delete + Physio Edit + Comorbidity flare
    waitAndScrollToTimelineNode("timeline_tab_care_health")
    composeTestRule.onNodeWithTag("timeline_tab_care_health").performScrollTo().performClick()
    waitAndScrollToTimelineNode("care_team_empty_card")
    waitAndScrollToTimelineNode("physio_empty_card")

    waitAndScrollToTimelineNode("care_team_add_button")
    composeTestRule.onNodeWithTag("care_team_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("care_team_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("care_team_name_input").performScrollTo().performTextReplacement("Dr Pat")
    composeTestRule.onNodeWithTag("care_team_save_button").performClick()
    waitForDialogClosed("care_team_editor_dialog")
    waitAndScrollToTimelineNode("care_team_edit_0")
    composeTestRule.onNodeWithTag("care_team_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("care_team_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("care_team_name_input").performScrollTo().performTextReplacement("Dr Pat Specialist")
    composeTestRule.onNodeWithTag("care_team_save_button").performClick()
    waitForDialogClosed("care_team_editor_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Dr Pat Specialist", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }
    waitAndScrollToTimelineNode("care_team_delete_0")
    composeTestRule.onNodeWithTag("care_team_delete_0").performScrollTo().performClick()
    waitAndScrollToTimelineNode("care_team_empty_card")

    waitAndScrollToTimelineNode("physio_add_button")
    composeTestRule.onNodeWithTag("physio_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("physio_log_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("physio_notes_input").performScrollTo().performTextReplacement("Initial session")
    composeTestRule.onNodeWithTag("physio_save_button").performClick()
    waitForDialogClosed("physio_log_dialog")
    waitAndScrollToTimelineNode("physio_edit_0")
    composeTestRule.onNodeWithTag("physio_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("physio_log_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("physio_notes_input").performScrollTo().performTextReplacement("Updated physio notes")
    composeTestRule.onNodeWithTag("physio_save_button").performClick()
    waitForDialogClosed("physio_log_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Updated physio notes", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }

    waitAndScrollToTimelineNode("comorbidity_toggle_ibs")
    composeTestRule.onNodeWithTag("comorbidity_toggle_ibs").performScrollTo().performClick()

    // 5. Life event add + Timeline filter chips (Physio & Comorbidity) + Life event delete
    waitAndScrollToTimelineNode("timeline_add_life_event_button")
    composeTestRule.onNodeWithTag("timeline_add_life_event_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("life_event_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("life_event_title_input").performScrollTo().performTextReplacement("Travel day")
    composeTestRule.onNodeWithTag("life_event_type_travel").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("life_event_save_button").performClick()
    waitForDialogClosed("life_event_dialog")

    waitAndScrollToTimelineNode("timeline_tab_timeline")
    composeTestRule.onNodeWithTag("timeline_tab_timeline").performScrollTo().performClick()

    // Filter by Physio
    waitAndScrollToTimelineNode("timeline_filter_physio")
    composeTestRule.onNodeWithTag("timeline_filter_physio").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("Updated physio notes", substring = true))
      }.isSuccess
    }

    // Filter by Comorbidity
    waitAndScrollToTimelineNode("timeline_filter_comorbidity")
    composeTestRule.onNodeWithTag("timeline_filter_comorbidity").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("IBS", substring = true))
      }.isSuccess
    }

    // Filter by Life Event and delete it
    waitAndScrollToTimelineNode("timeline_filter_life_event")
    composeTestRule.onNodeWithTag("timeline_filter_life_event").performScrollTo().performClick()
    waitAndScrollToTimelineNode("timeline_life_event_delete_0")
    composeTestRule.onNodeWithTag("timeline_life_event_delete_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Travel day", substring = true).fetchSemanticsNodes().isEmpty()
    }

    // Delete Physio from Care & Health and confirm empty state returns
    waitAndScrollToTimelineNode("timeline_tab_care_health")
    composeTestRule.onNodeWithTag("timeline_tab_care_health").performScrollTo().performClick()
    waitAndScrollToTimelineNode("physio_delete_0")
    composeTestRule.onNodeWithTag("physio_delete_0").performScrollTo().performClick()
    waitAndScrollToTimelineNode("physio_empty_card")

    // 6. Top Question persistence across Home and Export Prep
    composeTestRule.onNodeWithTag("nav_home_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_top_question_edit_button"))
    composeTestRule.onNodeWithTag("home_top_question_edit_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("top_question_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("top_question_input")
      .performTextReplacement("Should we review pelvic physio response?")
    composeTestRule.onNodeWithTag("top_question_save_button").performClick()
    waitForDialogClosed("top_question_editor_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("home_top_question_text")
          .performScrollTo()
          .assertTextContains("Should we review pelvic physio response?", substring = true)
      }.isSuccess
    }
    composeTestRule.onNodeWithTag("home_top_question_text")
      .performScrollTo()
      .assertTextContains("Should we review pelvic physio response?", substring = true)

    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_open_export_button"))
    composeTestRule.onNodeWithTag("home_open_export_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("export_top_question_text").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("export_top_question_text")
      .assertTextContains("Should we review pelvic physio response?", substring = true)
  }

  @Test
  fun issue003_backDateCreateAndUpdate_acrossCheckInTimelineAndModules() {
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    val twoDaysAgo = today.minusDays(2)
    val threeDaysAgo = today.minusDays(3)
    val fourDaysAgo = today.minusDays(4)
    val fiveDaysAgo = today.minusDays(5)
    val thirtyDaysAgo = today.minusDays(30)

    completeOnboardingAndOpenTimeline()

    // 1. Log a back-dated Check-In for 3 days ago via separated Calendar screen, then jump from Timeline card 'Update log' to edit it
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_window_badge").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_open_calendar_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_calendar_card").fetchSemanticsNodes().isNotEmpty()
    }
    if (YearMonth.from(threeDaysAgo) != YearMonth.from(today)) {
      composeTestRule.onNodeWithTag("checkin_calendar_lazy_column")
        .performScrollToNode(hasTestTag("checkin_calendar_prev_month"))
      composeTestRule.onNodeWithTag("checkin_calendar_prev_month").performScrollTo().performClick()
      composeTestRule.waitForIdle()
    }
    composeTestRule.onNodeWithTag("checkin_calendar_lazy_column")
      .performScrollToNode(hasTestTag("checkin_calendar_day_$threeDaysAgo"))
    composeTestRule.onNodeWithTag("checkin_calendar_day_$threeDaysAgo").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_window_past_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_pain_5"))
    composeTestRule.onNodeWithTag("checkin_pain_5").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_location_pelvis"))
    composeTestRule.onNodeWithTag("checkin_location_pelvis").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_function_stayed_home"))
    composeTestRule.onNodeWithTag("checkin_function_stayed_home").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_good_day_no"))
    composeTestRule.onNodeWithTag("checkin_good_day_no").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_status_pill"))
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("nav_timeline_tab").performClick()
    waitAndScrollToTimelineNode("timeline_checkin_edit_0")
    composeTestRule.onNodeWithTag("timeline_checkin_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_window_past_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_pain_3"))
    composeTestRule.onNodeWithTag("checkin_pain_3").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("checkin_lazy_column").performScrollToNode(hasTestTag("checkin_good_day_yes"))
    composeTestRule.onNodeWithTag("checkin_good_day_yes").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Return to Timeline -> Check-In card shows updated score
    composeTestRule.onNodeWithTag("nav_timeline_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("Pain 3/10", substring = true))
      }.isSuccess
    }

    // 2. Treatments: back-dated start date, back-dated dose log (-1d), back-dated side effect, back-dated stop date
    waitAndScrollToTimelineNode("timeline_tab_treatments")
    composeTestRule.onNodeWithTag("timeline_tab_treatments").performScrollTo().performClick()
    waitAndScrollToTimelineNode("treatment_add_button")
    composeTestRule.onNodeWithTag("treatment_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("treatment_name_input").performScrollTo().performTextReplacement("Progestin")
    composeTestRule.onNodeWithTag("treatment_dose_input").performScrollTo().performTextReplacement("5 mg daily")
    composeTestRule.onNodeWithTag("treatment_start_date_input")
      .performScrollTo()
      .performTextReplacement(thirtyDaysAgo.toString())
    composeTestRule.onNodeWithTag("treatment_save_button").performClick()
    waitForDialogClosed("treatment_editor_dialog")

    waitAndScrollToTimelineNode("treatment_dose_prev_day_button")
    composeTestRule.onNodeWithTag("treatment_dose_prev_day_button").performScrollTo().performClick()
    waitAndScrollToTimelineNode("treatment_log_taken_0")
    composeTestRule.onNodeWithTag("treatment_log_taken_0").performScrollTo().performClick()
    waitAndScrollToTimelineNode("timeline_feedback_banner")
    composeTestRule.onNodeWithTag("timeline_feedback_banner")
      .assertTextContains(yesterday.toString(), substring = true)

    waitAndScrollToTimelineNode("treatment_add_side_effect_0")
    composeTestRule.onNodeWithTag("treatment_add_side_effect_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("side_effect_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("side_effect_date_input")
      .performScrollTo()
      .performTextReplacement(fiveDaysAgo.toString())
    composeTestRule.onNodeWithTag("side_effect_type_headache").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("side_effect_save_button").performClick()
    waitForDialogClosed("side_effect_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("$fiveDaysAgo · Headache", substring = true))
      }.isSuccess
    }

    waitAndScrollToTimelineNode("treatment_edit_0")
    composeTestRule.onNodeWithTag("treatment_edit_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("treatment_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("treatment_active_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("treatment_end_date_input")
      .performScrollTo()
      .performTextReplacement(twoDaysAgo.toString())
    composeTestRule.onNodeWithTag("treatment_change_reason_input")
      .performScrollTo()
      .performTextReplacement("Stopped earlier for plan review")
    composeTestRule.onNodeWithTag("treatment_save_button").performClick()
    waitForDialogClosed("treatment_editor_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("Stopped $twoDaysAgo", substring = true))
      }.isSuccess
    }

    // 3. Rescue Meds: back-dated entry disables delayed reminder switch and saves under chosen date
    waitAndScrollToTimelineNode("timeline_tab_meds")
    composeTestRule.onNodeWithTag("timeline_tab_meds").performScrollTo().performClick()
    waitAndScrollToTimelineNode("rescue_med_add_button")
    composeTestRule.onNodeWithTag("rescue_med_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("rescue_med_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("med_drug_input").performScrollTo().performTextReplacement("Codeine")
    composeTestRule.onNodeWithTag("med_dose_input").performScrollTo().performTextReplacement("30 mg")
    composeTestRule.onNodeWithTag("med_date_input").performScrollTo().performTextReplacement(fourDaysAgo.toString())
    composeTestRule.onNodeWithTag("med_reminder_switch").performScrollTo().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("med_save_button").performClick()
    waitForDialogClosed("rescue_med_dialog")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText(fourDaysAgo.toString(), substring = true))
      }.isSuccess
    }

    // 4. Comorbidities: create & update (toggle on then off) for a back date without mutating Today
    waitAndScrollToTimelineNode("timeline_tab_care_health")
    composeTestRule.onNodeWithTag("timeline_tab_care_health").performScrollTo().performClick()
    waitAndScrollToTimelineNode("comorbidity_prev_day_button")
    composeTestRule.onNodeWithTag("comorbidity_prev_day_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Comorbidity Flares ($yesterday)", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("comorbidity_toggle_migraine").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onNodeWithTag("comorbidity_toggle_migraine")
        .fetchSemanticsNode()
        .config
        .getOrElseNullable(SemanticsProperties.StateDescription) { null } == "Selected"
    }
    composeTestRule.onNodeWithTag("comorbidity_toggle_migraine").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onNodeWithTag("comorbidity_toggle_migraine")
        .fetchSemanticsNode()
        .config
        .getOrElseNullable(SemanticsProperties.StateDescription) { null } != "Selected"
    }
    composeTestRule.onNodeWithTag("comorbidity_toggle_ibs").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onNodeWithTag("comorbidity_toggle_ibs")
        .fetchSemanticsNode()
        .config
        .getOrElseNullable(SemanticsProperties.StateDescription) { null } == "Selected"
    }

    waitAndScrollToTimelineNode("timeline_tab_timeline")
    composeTestRule.onNodeWithTag("timeline_tab_timeline").performScrollTo().performClick()
    waitAndScrollToTimelineNode("timeline_filter_comorbidity")
    composeTestRule.onNodeWithTag("timeline_filter_comorbidity").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("timeline_lazy_column")
          .performScrollToNode(hasText("IBS", substring = true))
      }.isSuccess
    }
    assertTrue(composeTestRule.onAllNodesWithText("Migraine", substring = true).fetchSemanticsNodes().isEmpty())
  }
}
