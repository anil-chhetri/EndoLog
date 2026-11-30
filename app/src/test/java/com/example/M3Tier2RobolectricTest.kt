package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.domain.tier2.VoiceCaptureCopy
import com.endolog.core.domain.tier2.VoiceTranscriptResult
import com.example.audio.RecordedAudio
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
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
class M3Tier2RobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Inject
  lateinit var fakeRecorder: FakeTestVoiceAudioRecorder

  @Inject
  lateinit var fakeTranscriber: FakeTestOnDeviceSpeechTranscriber

  @Before
  fun setUp() {
    hiltRule.inject()
    fakeRecorder.nextAudio = RecordedAudio(ByteArray(640) { 0x2A }, durationSeconds = 65)
    fakeTranscriber.nextResult =
      VoiceTranscriptResult.Done("Had sharp pelvic cramping after coffee, heat pad helped")
  }

  private fun completeOnboardingAndOpenCheckIn() {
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
      composeTestRule.onAllNodesWithTag("nav_checkin_tab").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_checkin_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("checkin_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun micPermissionRationale_textFallback_andPermanentDenialAppSettings_workWithoutBlockingCheckIn() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app).denyPermissions(Manifest.permission.RECORD_AUDIO)

    completeOnboardingAndOpenCheckIn()

    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_voice_record_button"))
    composeTestRule.onNodeWithTag("tier2_voice_record_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("mic_permission_rationale_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("mic_rationale_text_fallback_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("mic_permission_rationale_dialog").fetchSemanticsNodes().isEmpty() &&
        composeTestRule.onAllNodesWithTag("tier2_voice_feedback_banner").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tier2_voice_feedback_banner")
      .assertTextContains("Using text note instead", substring = true)

    // Re-open rationale and simulate permanent denial
    composeTestRule.onNodeWithTag("tier2_voice_record_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("mic_rationale_allow_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("mic_rationale_allow_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.activityRule.scenario.onActivity { activity ->
      val lastRequest = shadowOf(activity).lastRequestedPermission
      if (lastRequest != null) {
        activity.onRequestPermissionsResult(
          lastRequest.requestCode,
          lastRequest.requestedPermissions,
          intArrayOf(PackageManager.PERMISSION_DENIED),
        )
      }
    }

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_voice_open_settings_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_voice_open_settings_button"))
    composeTestRule.onNodeWithTag("tier2_voice_open_settings_button").assertIsDisplayed()

    // Check-in text fallback still works seamlessly
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_free_text_input"))
    composeTestRule.onNodeWithTag("tier2_free_text_input")
      .performScrollTo()
      .performTextReplacement("Typing note cleanly without mic")
    composeTestRule.onNodeWithTag("tier2_free_text_input")
      .assertTextContains("Typing note cleanly without mic", substring = true)
  }

  @Test
  fun voice65sRecording_offlineTranscript_userConfirmedAutoTags_andUnavailableFallback_workEndToEnd() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

    completeOnboardingAndOpenCheckIn()

    // 1. Record 65s voice note -> DONE offline transcript -> auto-tags suggested, NEVER auto-applied
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_voice_record_button"))
    composeTestRule.onNodeWithTag("tier2_voice_record_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_voice_stop_save_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tier2_voice_recording_timer").assertTextContains("01:05")
    composeTestRule.onNodeWithTag("tier2_voice_stop_save_button").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Had sharp pelvic cramping after coffee, heat pad helped")
        .fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tier2_voice_note_duration_0").assertTextContains("01:05")

    // Suggested tags from transcript appear, confirmed tag does not exist yet
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_suggested_tag_caffeine"))
    composeTestRule.onNodeWithTag("tier2_suggested_tag_caffeine").performScrollTo().assertIsDisplayed()
    assert(composeTestRule.onAllNodesWithTag("tier2_confirmed_tag_caffeine").fetchSemanticsNodes().isEmpty())

    // Confirm and then remove tag
    composeTestRule.onNodeWithTag("tier2_suggested_tag_caffeine").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_confirmed_tag_caffeine").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_confirmed_tag_caffeine"))
    composeTestRule.onNodeWithTag("tier2_confirmed_tag_caffeine").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_confirmed_tag_caffeine").fetchSemanticsNodes().isEmpty()
    }

    // 2. Transcript unavailable -> friendly fallback message saved without blocking check-in; delete cleans up
    fakeTranscriber.nextResult = VoiceTranscriptResult.Unavailable
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_voice_record_button"))
    composeTestRule.onNodeWithTag("tier2_voice_record_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_voice_stop_save_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("tier2_voice_stop_save_button").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText(VoiceCaptureCopy.TRANSCRIPT_UNAVAILABLE)
        .fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_voice_delete_button_0"))
    composeTestRule.onNodeWithTag("tier2_voice_delete_button_0").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_voice_note_card_1").fetchSemanticsNodes().isEmpty()
    }
  }

  @Test
  fun rotatingPrompts_setTopQuestionFromPrompt_customQuestionsLimit3_andVisibilityAcrossHomeAndExport() {
    completeOnboardingAndOpenCheckIn()

    // 1. Rotate prompt until 'What do you want to remember?' -> Set as Top Question + 281-char rejection
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_prompt_next_button"))
    var attempts = 0
    while (
      composeTestRule.onAllNodesWithTag("tier2_set_top_question_button").fetchSemanticsNodes().isEmpty() &&
      attempts < 6
    ) {
      composeTestRule.onNodeWithTag("tier2_prompt_next_button").performScrollTo().performClick()
      composeTestRule.waitForIdle()
      attempts++
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_set_top_question_button"))
    composeTestRule.onNodeWithTag("tier2_set_top_question_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("top_question_editor_dialog").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("top_question_input").performTextReplacement("q".repeat(281))
    composeTestRule.onNodeWithTag("top_question_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("top_question_error").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("top_question_error").assertIsDisplayed()

    val validQuestion = "Could pelvic floor physio help my sharp afternoon pain?"
    composeTestRule.onNodeWithTag("top_question_input").performTextReplacement(validQuestion)
    composeTestRule.onNodeWithTag("top_question_save_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("top_question_editor_dialog").fetchSemanticsNodes().isEmpty() &&
        composeTestRule.onAllNodesWithTag("tier2_top_question_saved_banner").fetchSemanticsNodes().isNotEmpty()
    }

    // 2. Pin 3 custom questions, attempt 4th (blocked with message), answer 1st
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_manage_custom_questions_button"))
    composeTestRule.onNodeWithTag("tier2_manage_custom_questions_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("manage_custom_questions_dialog").fetchSemanticsNodes().isNotEmpty()
    }

    listOf("Pelvic floor exercises", "Magnesium taken", "Heating pad evening").forEachIndexed { idx, label ->
      composeTestRule.onNodeWithTag("custom_question_input").performScrollTo().performTextReplacement(label)
      composeTestRule.onNodeWithTag("custom_question_add_button").performScrollTo().performClick()
      composeTestRule.waitUntil(timeoutMillis = 10_000) {
        composeTestRule.onAllNodesWithText("${idx + 1} / 3 pinned").fetchSemanticsNodes().isNotEmpty()
      }
    }

    // 4th question blocked
    composeTestRule.onNodeWithTag("custom_question_input").performScrollTo().performTextReplacement("Extra 4th question")
    composeTestRule.onNodeWithTag("custom_question_add_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("custom_question_error").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("custom_question_error").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_question_done_button").performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("tier2_custom_yes_0").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_custom_yes_0"))
    composeTestRule.onNodeWithTag("tier2_custom_yes_0").performScrollTo().performClick()

    // 3. Verify Top Question synced to Home and Export Prep
    composeTestRule.onNodeWithTag("nav_home_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_top_question_text"))
    composeTestRule.onNodeWithTag("home_top_question_text").assertTextContains(validQuestion)

    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_open_export_button"))
    composeTestRule.onNodeWithTag("home_open_export_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("export_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("export_lazy_column")
      .performScrollToNode(hasTestTag("export_top_question_text"))
    composeTestRule.onNodeWithTag("export_top_question_text").assertTextContains(validQuestion)
  }

  @Test
  @Config(fontScale = 1.3f)
  fun largeFontScale130Percent_rendersTier2SectionsCleanly() {
    completeOnboardingAndOpenCheckIn()

    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_voice_card"))
    composeTestRule.onNodeWithTag("tier2_voice_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_prompt_card"))
    composeTestRule.onNodeWithTag("tier2_prompt_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("checkin_lazy_column")
      .performScrollToNode(hasTestTag("tier2_custom_questions_card"))
    composeTestRule.onNodeWithTag("tier2_custom_questions_card").assertIsDisplayed()
  }
}
