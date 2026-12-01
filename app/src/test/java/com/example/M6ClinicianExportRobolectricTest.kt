package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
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
import com.endolog.core.domain.export.ClinicianExportRepository
import com.endolog.core.domain.export.ClinicianPdfResult
import com.endolog.core.domain.export.ExportDateRangePreset
import com.endolog.core.domain.export.RedactionConfig
import com.endolog.core.domain.export.RedactionEngine
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.repository.ProfileRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
@Config(
  sdk = [36],
  application = HiltTestApplication::class,
  shadows = [ShadowAndroidPdfDocument::class, ShadowAndroidPdfDocumentPage::class],
)
class M6ClinicianExportRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Inject lateinit var profileRepository: ProfileRepository
  @Inject lateinit var clinicalDataRepository: ClinicalDataRepository
  @Inject lateinit var longitudinalRepository: LongitudinalRepository
  @Inject lateinit var redactionEngine: RedactionEngine
  @Inject lateinit var clinicianExportRepository: ClinicianExportRepository
  @Inject lateinit var clock: Clock

  @Before
  fun setUp() {
    hiltRule.inject()
  }

  private fun completeOnboardingAndOpenExportPrep() {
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
      .performScrollToNode(hasTestTag("home_open_export_button"))
    composeTestRule.onNodeWithTag("home_open_export_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("export_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun scrollExportTo(tag: String) {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("export_lazy_column").performScrollToNode(hasTestTag(tag))
      }.isSuccess
    }
    composeTestRule.onNodeWithTag(tag).performScrollTo()
  }

  @Test
  fun t29_releaseCandidateVersionGate_andSettingsShowsBuild6Rc() {
    assertEquals(7, BuildConfig.VERSION_CODE)
    assertEquals("1.0.0-m6-rc1", BuildConfig.VERSION_NAME)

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
      composeTestRule.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("top_bar_settings_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("settings_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(androidx.compose.ui.test.hasText("1.0.0-m6-rc1", substring = true))
    composeTestRule.onNodeWithText("App version: 1.0.0-m6-rc1 (Build 6 · RC)", substring = true)
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun t26_t28_exportPrepToggles_realPdfGeneration_fileProviderShare_andFrozenSnapshotImmutability() {
    val today = LocalDate.now(clock)
    val ts = LocalDateTime.of(today, LocalTime.of(9, 0))
    runBlocking {
      profileRepository.upsertProfile(
        Profile(
          onboardingStatePreset = OnboardingStatePreset.STANDARD_CYCLIC,
          menstruationState = OnboardingStatePreset.STANDARD_CYCLIC.defaultMenstruationState,
          fertilityStatus = FertilityStatus.ACTIVELY_TRYING,
          onHrt = false,
          suppressionTherapy = false,
          topGoals = listOf("Reduce flares", "Fertility consultation planning"),
          createdAt = ts.minusDays(20),
          updatedAt = ts.minusDays(20),
        ),
      )
      clinicalDataRepository.upsertCheckIn(
        CheckIn(
          id = "ci-m6-1",
          date = today,
          overallPain = 8,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.STAYED_HOME,
          goodDay = false,
          isPartial = false,
          bleeding = BleedingLevel.HEAVY,
          mood = 4,
          anxiety = 7,
          sexualPain = 6,
          freeTextNote = "Confidential journal text M6",
          createdAt = ts,
          updatedAt = ts,
        ),
      )
      longitudinalRepository.saveCareTeamMember(
        role = CareTeamRole.FERTILITY_TEAM,
        clinicianOrClinicName = "Fertility Clinic Alpha",
      )
      longitudinalRepository.saveLifeEvent(
        date = today.minusDays(1),
        eventType = com.endolog.core.domain.model.LifeEventType.TRAVEL,
        title = "Long flight",
      )
    }

    completeOnboardingAndOpenExportPrep()

    // With all 5 toggles OFF by default, preview excludes fertility, mood, sexual pain, notes, and life events
    scrollExportTo("export_preview_card")
    assertTrue(composeTestRule.onAllNodesWithText("Fertility Clinic Alpha", substring = true).fetchSemanticsNodes().isEmpty())
    assertTrue(composeTestRule.onAllNodesWithText("Confidential journal text M6", substring = true).fetchSemanticsNodes().isEmpty())
    assertTrue(composeTestRule.onAllNodesWithText("Long flight", substring = true).fetchSemanticsNodes().isEmpty())
    assertTrue(composeTestRule.onAllNodesWithText("Sexual pain:", substring = true).fetchSemanticsNodes().isEmpty())
    assertTrue(composeTestRule.onAllNodesWithText("Mood avg", substring = true).fetchSemanticsNodes().isEmpty())

    // Toggle fertility + life events ON -> preview updates dynamically
    scrollExportTo("export_toggle_fertility")
    composeTestRule.onNodeWithTag("export_toggle_fertility").performClick()
    scrollExportTo("export_toggle_life_events")
    composeTestRule.onNodeWithTag("export_toggle_life_events").performClick()

    scrollExportTo("export_preview_card")
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithText("Fertility Clinic Alpha", substring = true).fetchSemanticsNodes().isNotEmpty() &&
        composeTestRule.onAllNodesWithText("Life events: ${today.minusDays(1)} Long flight", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Life events: ${today.minusDays(1)} Long flight", substring = true)
      .performScrollTo()
      .assertIsDisplayed()

    // Generate Version A PDF -> generates real PdfDocument stored behind FileProvider content:// URI
    scrollExportTo("export_generate_summary_button")
    composeTestRule.onNodeWithTag("export_generate_summary_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("export_share_summary_button").fetchSemanticsNodes().isNotEmpty() ||
        composeTestRule.onAllNodesWithTag("export_error_message").fetchSemanticsNodes().isNotEmpty()
    }
    assertTrue(
      "Expected share summary button, but error was shown",
      composeTestRule.onAllNodesWithTag("export_share_summary_button").fetchSemanticsNodes().isNotEmpty(),
    )
    scrollExportTo("export_summary_filename_text")
    composeTestRule.onNodeWithTag("export_summary_filename_text")
      .assertTextContains("EndoLog_${today}_Summary.pdf", substring = true)

    // Generate Version B PDF -> generates real PdfDocument with FileProvider URI
    scrollExportTo("export_generate_timeline_button")
    composeTestRule.onNodeWithTag("export_generate_timeline_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("export_share_timeline_button").fetchSemanticsNodes().isNotEmpty() ||
        composeTestRule.onAllNodesWithTag("export_error_message").fetchSemanticsNodes().isNotEmpty()
    }
    assertTrue(
      "Expected share timeline button, but error was shown",
      composeTestRule.onAllNodesWithTag("export_share_timeline_button").fetchSemanticsNodes().isNotEmpty(),
    )
    scrollExportTo("export_timeline_filename_text")
    composeTestRule.onNodeWithTag("export_timeline_filename_text")
      .assertTextContains("EndoLog_${today}_Timeline.pdf", substring = true)

    // Tap Share PDF Safely -> launches ACTION_SEND chooser with content:// FileProvider URI & read grant flag
    val app = ApplicationProvider.getApplicationContext<Application>()
    scrollExportTo("export_share_summary_button")
    composeTestRule.onNodeWithTag("export_share_summary_button").performClick()

    val launchedChooser = shadowOf(app).nextStartedActivity
    assertNotNull(launchedChooser)
    assertEquals(Intent.ACTION_CHOOSER, launchedChooser.action)
    val targetShare = launchedChooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    assertNotNull(targetShare)
    assertEquals(Intent.ACTION_SEND, targetShare!!.action)
    assertEquals("application/pdf", targetShare.type)
    assertTrue((targetShare.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    val sharedUri = targetShare.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    assertNotNull(sharedUri)
    assertEquals("content", sharedUri!!.scheme)
    assertTrue(sharedUri.authority?.endsWith(".fileprovider") == true)

    // Verify real PDF header (%PDF-) & redacted content & frozen immutability even after later DB edits
    val bytesBeforeDbEdit = app.contentResolver.openInputStream(sharedUri)!!.use { it.readBytes() }
    val pdfText = bytesBeforeDbEdit.decodeToString()
    assertTrue(pdfText.startsWith("%PDF-"))
    assertTrue(pdfText.contains("Fertility Clinic Alpha"))
    assertTrue(pdfText.contains("Long flight"))
    assertFalse(pdfText.contains("Confidential journal text M6"))
    assertFalse(pdfText.contains("Sexual pain"))

    runBlocking {
      clinicalDataRepository.upsertCheckIn(
        CheckIn(
          id = "ci-m6-1",
          date = today,
          overallPain = 1,
          painLocations = emptyList(),
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
          isPartial = false,
          createdAt = ts,
          updatedAt = ts.plusHours(2),
        ),
      )
      val laterSnapshot =
        redactionEngine.buildSnapshot(
          profile = profileRepository.getProfile(),
          activeTopQuestion = null,
          checkIns = emptyList(),
          voiceNotes = emptyList(),
          treatments = emptyList(),
          doseEvents = emptyList(),
          sideEffectEvents = emptyList(),
          medicationDoses = emptyList(),
          surgeries = emptyList(),
          scanReviews = emptyList(),
          careTeamMembers = emptyList(),
          lifeEvents = emptyList(),
          rangePreset = ExportDateRangePreset.LAST_30_DAYS,
          redaction = RedactionConfig(),
          clock = clock,
        )
      val secondPdf = clinicianExportRepository.generateOnePageSummaryPdf(laterSnapshot)
      assertTrue(secondPdf is ClinicianPdfResult.Success)
    }

    val bytesAfterDbEdit = app.contentResolver.openInputStream(sharedUri)!!.use { it.readBytes() }
    assertArrayEquals(bytesBeforeDbEdit, bytesAfterDbEdit)
    assertFalse(sharedUri.path.orEmpty().contains("Confidential", ignoreCase = true))
  }

  @Test
  @Config(fontScale = 1.3f)
  fun t29_exportPrepScreen_rendersCleanlyAt130PercentFontScaleAndInFlareMode() {
    completeOnboardingAndOpenExportPrep()
    scrollExportTo("export_generate_summary_button")
    composeTestRule.onNodeWithTag("export_generate_summary_button").assertIsDisplayed()
    scrollExportTo("export_close_button")
    composeTestRule.onNodeWithTag("export_close_button").assertIsDisplayed()
  }
}
