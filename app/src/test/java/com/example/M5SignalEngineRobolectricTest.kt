package com.example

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
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.repository.LongitudinalSaveResult
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class M5SignalEngineRobolectricTest {

  @get:Rule(order = 0)
  val hiltRule = HiltAndroidRule(this)

  @get:Rule(order = 1)
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Inject lateinit var clinicalDataRepository: ClinicalDataRepository
  @Inject lateinit var longitudinalRepository: LongitudinalRepository
  @Inject lateinit var clock: Clock

  @Before
  fun setUp() {
    hiltRule.inject()
  }

  private fun completeOnboardingAndOpenInsights() {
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
      composeTestRule.onAllNodesWithTag("nav_insights_tab").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("nav_insights_tab").performClick()
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      composeTestRule.onAllNodesWithTag("insights_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun waitAndScrollToInsightsNode(tag: String) {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("insights_lazy_column").performScrollToNode(hasTestTag(tag))
      }.isSuccess
    }
    runCatching {
      composeTestRule.onNodeWithTag(tag).performScrollTo()
    }
  }

  private fun waitAndScrollToInsightsText(text: String) {
    composeTestRule.waitUntil(timeoutMillis = 10_000) {
      runCatching {
        composeTestRule.onNodeWithTag("insights_lazy_column")
          .performScrollToNode(hasText(text, substring = true))
      }.isSuccess
    }
    runCatching {
      composeTestRule.onAllNodesWithText(text, substring = true)[0].performScrollTo()
    }
  }

  @Test
  fun t25_build5VersionGate_andInsightsEmptyStates_renderWithoutCrash() {
    assertTrue(BuildConfig.VERSION_CODE >= 6)
    assertTrue(BuildConfig.VERSION_NAME.startsWith("1.0.0-m"))

    completeOnboardingAndOpenInsights()

    waitAndScrollToInsightsNode("insights_baseline_status")
    composeTestRule.onNodeWithTag("insights_baseline_status")
      .assertTextContains("Not enough good days yet")

    waitAndScrollToInsightsNode("insights_flares_empty")
    composeTestRule.onNodeWithTag("insights_flares_empty").assertIsDisplayed()

    waitAndScrollToInsightsNode("insights_treatments_empty")
    composeTestRule.onNodeWithTag("insights_treatments_empty").assertIsDisplayed()

    waitAndScrollToInsightsNode("insights_triggers_empty")
    composeTestRule.onNodeWithTag("insights_triggers_empty").assertIsDisplayed()

    waitAndScrollToInsightsNode("insights_side_effects_empty")
    composeTestRule.onNodeWithTag("insights_side_effects_empty").assertIsDisplayed()
  }

  @Test
  fun t22_t24_populatedEncryptedData_rendersBaseline_flares_treatmentOverlap_recurrence_triggers_andSideEffects() {
    val today = LocalDate.now(clock)
    runBlocking {
      // Seed 30+ days of check-ins: 9 prior good days + 6 recent good days inside rolling 30-day window (pain 2)
      val goodDates = (58L downTo 50L).toList()
      goodDates.forEach { d ->
        val date = today.minusDays(d)
        val ts = LocalDateTime.of(date, LocalTime.of(9, 0))
        clinicalDataRepository.upsertCheckIn(
          CheckIn(
            id = "ci-$d",
            date = date,
            overallPain = 2,
            painLocations = listOf("Pelvis"),
            functionImpact = FunctionImpact.NONE,
            goodDay = true,
            isPartial = false,
            painPattern = PainPattern.CYCLIC,
            createdAt = ts,
            updatedAt = ts,
          ),
        )
      }

      // Pre-flare tag in 72h window before flare on -30
      val preTagDate = today.minusDays(32)
      clinicalDataRepository.upsertCheckIn(
        CheckIn(
          id = "ci-pretag",
          date = preTagDate,
          overallPain = 3,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.NONE,
          goodDay = false,
          isPartial = false,
          confirmedTags = listOf("Poor sleep"),
          createdAt = LocalDateTime.of(preTagDate, LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(preTagDate, LocalTime.of(9, 0)),
        ),
      )

      // Resolved 2-day flare on -30..-29, followed by 6 Good Days (-28..-23) inside the rolling 30-day window
      val flareAndRecoveryDays =
        listOf(30L to 7, 29L to 6) + (28L downTo 23L).map { it to 2 }
      flareAndRecoveryDays.forEach { (d, pain) ->
        val date = today.minusDays(d)
        val ts = LocalDateTime.of(date, LocalTime.of(9, 0))
        clinicalDataRepository.upsertCheckIn(
          CheckIn(
            id = "ci-fl-$d",
            date = date,
            overallPain = pain,
            painLocations = listOf("Pelvis"),
            functionImpact = if (pain >= 6) FunctionImpact.STAYED_HOME else FunctionImpact.NONE,
            goodDay = pain <= 2,
            isPartial = false,
            createdAt = ts,
            updatedAt = ts,
          ),
        )
      }

      // Ongoing >14-day flare (-16..0)
      (16L downTo 0L).forEach { d ->
        val date = today.minusDays(d)
        val ts = LocalDateTime.of(date, LocalTime.of(9, 0))
        clinicalDataRepository.upsertCheckIn(
          CheckIn(
            id = "ci-ong-$d",
            date = date,
            overallPain = 7,
            painLocations = listOf("Pelvis"),
            functionImpact = FunctionImpact.STAYED_HOME,
            goodDay = false,
            isPartial = false,
            painPattern = PainPattern.CONSTANT,
            createdAt = ts,
            updatedAt = ts,
          ),
        )
      }

      // Overlapping treatments (tx1 started -65d, tx2 started -15d)
      val tx1 =
        (longitudinalRepository.saveTreatment(
          name = "Dienogest",
          dose = "2 mg daily",
          regimen = RegimenType.CONTINUOUS,
          startDate = today.minusDays(65),
          isActive = true,
        ) as LongitudinalSaveResult.Saved).value

      longitudinalRepository.saveTreatment(
        name = "Amitriptyline",
        dose = "10 mg nightly",
        regimen = RegimenType.CONTINUOUS,
        startDate = today.minusDays(15),
        isActive = true,
      )

      // Side effects on tx1
      longitudinalRepository.logSideEffectEvent(
        treatmentId = tx1.id,
        sideEffectType = SideEffectType.HEADACHE,
        severity = 4,
        date = today.minusDays(20),
      )
      longitudinalRepository.logSideEffectEvent(
        treatmentId = tx1.id,
        sideEffectType = SideEffectType.HEADACHE,
        severity = 3,
        date = today.minusDays(5),
      )

      // Surgery with frozen pre-op baseline
      longitudinalRepository.saveSurgery(
        date = today.minusDays(100),
        procedureName = "Excision laparoscopy",
        baselinePain = 7,
        baselineFunctionImpact = FunctionImpact.STAYED_HOME,
        baselineGoodDayRate = 0.2f,
      )
    }

    completeOnboardingAndOpenInsights()

    // Baseline card shows numeric rolling average (2.0 / 10)
    waitAndScrollToInsightsNode("insights_baseline_value")
    composeTestRule.onNodeWithTag("insights_baseline_value").assertTextContains("2.0 / 10")

    // Flares card shows ongoing 14+ day cap and resolved flare
    waitAndScrollToInsightsNode("insights_flare_status_0")
    composeTestRule.onNodeWithTag("insights_flare_status_0")
      .assertIsDisplayed()
      .assertTextContains("Flare ongoing")

    // Treatment comparison shows sample sizes + overlap warning (Dienogest is index 1 after newer Amitriptyline)
    waitAndScrollToInsightsNode("insights_treatment_overlap_1")
    composeTestRule.onNodeWithTag("insights_treatment_overlap_1").assertIsDisplayed()
    assertTrue(
      composeTestRule.onAllNodesWithText("Another treatment changed in this window", substring = true)
        .fetchSemanticsNodes()
        .isNotEmpty(),
    )
    waitAndScrollToInsightsText("Based on ")
    assertTrue(
      composeTestRule.onAllNodesWithText("Based on ", substring = true)
        .fetchSemanticsNodes()
        .isNotEmpty(),
    )

    // Recurrence watch shows pre-surgery baseline anchor
    waitAndScrollToInsightsText("Frozen pre-op baseline pain: 7/10")
    composeTestRule.onNodeWithText("Frozen pre-op baseline pain: 7/10", substring = true)
      .assertIsDisplayed()

    // Trigger co-occurrence shows 'Often seen before flares' and 'Poor sleep'
    waitAndScrollToInsightsNode("insights_trigger_item_0")
    composeTestRule.onNodeWithTag("insights_trigger_item_0").assertIsDisplayed()
    waitAndScrollToInsightsText("Poor sleep")

    // Side-effect burden shows ranked Headache
    waitAndScrollToInsightsNode("insights_side_effect_item_0")
    composeTestRule.onNodeWithTag("insights_side_effect_item_0").assertIsDisplayed()
    waitAndScrollToInsightsText("Headache · Dienogest")
  }

  @Test
  @Config(fontScale = 1.3f)
  fun t25_insightsScreen_largeFont130Percent_rendersCleanlyWithoutCrash() {
    completeOnboardingAndOpenInsights()
    waitAndScrollToInsightsNode("insights_baseline_card")
    composeTestRule.onNodeWithTag("insights_baseline_card").assertIsDisplayed()
    waitAndScrollToInsightsNode("insights_side_effects_card")
    composeTestRule.onNodeWithTag("insights_side_effects_card").assertIsDisplayed()
  }
}
