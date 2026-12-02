package com.example

import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class M1FlowsRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun setUp() {
    hiltRule.inject()
    val app = ApplicationProvider.getApplicationContext<Application>()
    val keyguard = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    shadowOf(keyguard).setIsDeviceSecure(false)
    val biometricManager = app.getSystemService(BiometricManager::class.java)
    if (biometricManager != null) {
      val shadowBiometric = Shadow.extract<ShadowBiometricManager>(biometricManager)
      shadowBiometric.setCanAuthenticate(false)
      shadowBiometric.setAuthenticatorType(0)
    }
  }

  @Test
  fun m1OnboardingSettingsDiagnosticsAndBackupDeleteGuards_workEndToEnd() {
    // 1. Onboard as Post-hysterectomy and verify visibility preview hides bleeding
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("onboarding_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("onboarding_lazy_column")
      .performScrollToNode(hasTestTag("onboarding_preset_post_hysterectomy"))
    composeTestRule.onNodeWithTag("onboarding_preset_post_hysterectomy").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_lazy_column")
      .performScrollToNode(hasTestTag("onboarding_visibility_summary"))
    composeTestRule.onNodeWithTag("onboarding_visibility_summary")
      .assertTextContains("Bleeding prompts: hidden", substring = true)

    composeTestRule.onNodeWithTag("onboarding_lazy_column")
      .performScrollToNode(hasTestTag("onboarding_save_button"))
    composeTestRule.onNodeWithTag("onboarding_save_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("home_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("home_profile_state_summary"))
    composeTestRule.onNodeWithTag("home_profile_state_summary")
      .performScrollTo()
      .assertTextContains("Post-hysterectomy", substring = true)

    // 2. Open Settings -> Biometric toggle shows graceful message when no device credential/biometric exists
    composeTestRule.onNodeWithTag("top_bar_settings_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_biometric_lock_switch"))
    composeTestRule.onNodeWithTag("settings_biometric_lock_switch").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lock_message").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lock_message").performScrollTo().assertIsDisplayed()

    // 3. Open Database Diagnostics from Settings -> verify v2 schema & sample fixture insert
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_open_db_diag_button"))
    composeTestRule.onNodeWithTag("settings_open_db_diag_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Schema version: v2", substring = true)
        .fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("db_diag_summary").assertTextContains("Schema version: v2", substring = true)
    composeTestRule.onNodeWithTag("db_diag_insert_fixture_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Sample encrypted records saved offline (check-in + treatment).")
        .fetchSemanticsNodes().isNotEmpty()
    }

    // 4. Navigate back to Settings -> open Backup & Data Controls
    composeTestRule.onNodeWithTag("top_bar_back_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("settings_open_data_backup_button"))
    composeTestRule.onNodeWithTag("settings_open_data_backup_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("backup_create_button").fetchSemanticsNodes().isNotEmpty()
    }

    // Passphrase length + match guard
    composeTestRule.onNodeWithTag("backup_create_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("backup_passphrase_input").performScrollTo().performTextReplacement("short")
    composeTestRule.onNodeWithTag("backup_confirm_passphrase_input").performScrollTo().performTextReplacement("short")
    composeTestRule.onNodeWithTag("backup_create_button").assertIsNotEnabled()

    composeTestRule.onNodeWithTag("backup_passphrase_input")
      .performScrollTo()
      .performTextReplacement("strong-backup-passphrase")
    composeTestRule.onNodeWithTag("backup_confirm_passphrase_input")
      .performScrollTo()
      .performTextReplacement("strong-backup-passphrase")
    composeTestRule.onNodeWithTag("backup_create_button").assertIsEnabled()

    // Permanent delete dialog requires exact DELETE confirmation
    composeTestRule.onNodeWithTag("backup_lazy_column")
      .performScrollToNode(hasTestTag("permanent_delete_open_button"))
    composeTestRule.onNodeWithTag("permanent_delete_open_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("permanent_delete_confirm_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("permanent_delete_confirm_input").performTextInput("delete")
    composeTestRule.onNodeWithTag("permanent_delete_confirm_button").assertIsNotEnabled()
    composeTestRule.onNodeWithText("Cancel").performClick()
  }
}
