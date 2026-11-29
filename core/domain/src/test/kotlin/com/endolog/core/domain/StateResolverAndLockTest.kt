package com.endolog.core.domain

import com.endolog.core.domain.lock.AppLockTimeoutEvaluator
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.MenstruationState
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.state.StateResolver
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StateResolverAndLockTest {

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC)
  private val resolver = StateResolver()
  private val lockEvaluator = AppLockTimeoutEvaluator()

  @Test
  fun resolve_fullPresetAndFertilityMatrix_satisfiesClinicallyExpectedVisibility() {
    val testCases =
      listOf(
        // 1-4: Post-hysterectomy
        MatrixCase(
          preset = OnboardingStatePreset.POST_HYSTERECTOMY,
          fertility = FertilityStatus.NOT_APPLICABLE,
          onHrt = false,
          suppression = false,
          expectBleeding = false,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.POST_HYSTERECTOMY,
          fertility = FertilityStatus.NOT_APPLICABLE,
          onHrt = true,
          suppression = false,
          expectBleeding = false,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = true,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.POST_HYSTERECTOMY,
          fertility = FertilityStatus.UNDECIDED,
          onHrt = true,
          suppression = true,
          expectBleeding = false,
          expectCycleLength = false,
          expectSuppression = true,
          expectHrt = true,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        // 5-9: Continuous hormones
        MatrixCase(
          preset = OnboardingStatePreset.CONTINUOUS_HORMONES,
          fertility = FertilityStatus.PREVENTING,
          onHrt = false,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = true,
          expectHrt = false,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.CONTINUOUS_HORMONES,
          fertility = FertilityStatus.ACTIVELY_TRYING,
          onHrt = false,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = true,
          expectPauseSuppression = true,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.CONTINUOUS_HORMONES,
          fertility = FertilityStatus.PAUSING_SUPPRESSION_TO_TRY,
          onHrt = false,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = true,
          expectPauseSuppression = true,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.CONTINUOUS_HORMONES,
          fertility = FertilityStatus.FERTILITY_TREATMENT,
          onHrt = true,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = true,
          expectHrt = true,
          expectPreconception = true,
          expectPauseSuppression = false,
        ),
        // 10-13: Actively trying / pausing preset
        MatrixCase(
          preset = OnboardingStatePreset.ACTIVELY_TRYING_OR_PAUSING,
          fertility = FertilityStatus.ACTIVELY_TRYING,
          onHrt = false,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = true,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = true,
          expectPauseSuppression = true,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.ACTIVELY_TRYING_OR_PAUSING,
          fertility = FertilityStatus.PAUSING_SUPPRESSION_TO_TRY,
          onHrt = false,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = true,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = true,
          expectPauseSuppression = true,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.ACTIVELY_TRYING_OR_PAUSING,
          fertility = FertilityStatus.FERTILITY_TREATMENT,
          onHrt = false,
          suppression = false,
          expectBleeding = true,
          expectCycleLength = true,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = true,
          expectPauseSuppression = false,
        ),
        // 14-18: Perimenopause / Menopause
        MatrixCase(
          preset = OnboardingStatePreset.PERIMENOPAUSE_MENOPAUSE,
          fertility = FertilityStatus.NOT_APPLICABLE,
          onHrt = true,
          suppression = false,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = true,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.PERIMENOPAUSE_MENOPAUSE,
          fertility = FertilityStatus.UNDECIDED,
          onHrt = false,
          suppression = false,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = true,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.PERIMENOPAUSE_MENOPAUSE,
          fertility = FertilityStatus.FERTILITY_TREATMENT,
          onHrt = true,
          suppression = false,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = false,
          expectHrt = true,
          expectPreconception = true,
          expectPauseSuppression = false,
        ),
        // 19-24: Standard cyclic
        MatrixCase(
          preset = OnboardingStatePreset.STANDARD_CYCLIC,
          fertility = FertilityStatus.PREVENTING,
          onHrt = false,
          suppression = false,
          expectBleeding = true,
          expectCycleLength = true,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.STANDARD_CYCLIC,
          fertility = FertilityStatus.ACTIVELY_TRYING,
          onHrt = false,
          suppression = false,
          expectBleeding = true,
          expectCycleLength = true,
          expectSuppression = false,
          expectHrt = false,
          expectPreconception = true,
          expectPauseSuppression = true,
        ),
        MatrixCase(
          preset = OnboardingStatePreset.STANDARD_CYCLIC,
          fertility = FertilityStatus.UNDECIDED,
          onHrt = false,
          suppression = true,
          expectBleeding = true,
          expectCycleLength = false,
          expectSuppression = true,
          expectHrt = false,
          expectPreconception = false,
          expectPauseSuppression = false,
        ),
      )

    // Verify all 5 states x 6 fertility statuses also evaluate cleanly without crash (>= 30 combos)
    var comboCount = 0
    for (preset in OnboardingStatePreset.entries) {
      for (fertility in FertilityStatus.entries) {
        val profile =
          resolver.presetToProfile(
            preset = preset,
            fertilityOverride = fertility,
            clock = fixedClock,
          )
        val visibility = resolver.resolve(profile)
        comboCount++
        if (preset == OnboardingStatePreset.POST_HYSTERECTOMY) {
          assertFalse(visibility.showBleedingTracking)
          assertEquals(listOf(BleedingLevel.NOT_APPLICABLE), visibility.availableBleedingOptions)
        } else {
          assertTrue(visibility.showBleedingTracking)
        }
        assertEquals(fertility != FertilityStatus.NOT_APPLICABLE, visibility.showFertilityTracking)
      }
    }
    assertEquals(30, comboCount)

    testCases.forEach { tc ->
      val profile =
        resolver.presetToProfile(
          preset = tc.preset,
          fertilityOverride = tc.fertility,
          onHrtOverride = tc.onHrt,
          suppressionOverride = tc.suppression,
          clock = fixedClock,
        )
      val actual = resolver.resolve(profile)
      assertEquals("bleeding mismatch for $tc", tc.expectBleeding, actual.showBleedingTracking)
      assertEquals("cycleLength mismatch for $tc", tc.expectCycleLength, actual.showCycleLengthPrompts)
      assertEquals("suppression mismatch for $tc", tc.expectSuppression, actual.showHormoneSuppressionPrompts)
      assertEquals("hrt mismatch for $tc", tc.expectHrt, actual.showHrtPrompts)
      assertEquals("preconception mismatch for $tc", tc.expectPreconception, actual.showPreconceptionTracking)
      assertEquals("pauseSuppression mismatch for $tc", tc.expectPauseSuppression, actual.shouldPauseSuppressionPrompts)
    }
  }

  @Test
  fun resolve_menopauseStateDirectly_hidesCyclePromptsAndPreconception() {
    val now = LocalDateTime.now(fixedClock)
    val profile =
      Profile(
        onboardingStatePreset = OnboardingStatePreset.PERIMENOPAUSE_MENOPAUSE,
        menstruationState = MenstruationState.NONE_MENOPAUSE,
        fertilityStatus = FertilityStatus.NOT_APPLICABLE,
        onHrt = true,
        suppressionTherapy = false,
        createdAt = now,
        updatedAt = now,
      )

    val visibility = resolver.resolve(profile)
    assertTrue(visibility.showBleedingTracking)
    assertFalse(visibility.showCycleLengthPrompts)
    assertTrue(visibility.showHrtPrompts)
    assertFalse(visibility.showPreconceptionTracking)
    assertFalse(visibility.showFertilityTracking)
    assertTrue(visibility.availableBleedingOptions.contains(BleedingLevel.NOT_APPLICABLE))
  }

  @Test
  fun lockEvaluator_handlesColdLaunch61sLockAnd30sNoLock() {
    val backgroundAt = fixedClock.millis() - 61_000L
    val overTimeout =
      lockEvaluator.evaluateOnForeground(
        isBiometricLockEnabled = true,
        isColdLaunch = false,
        lastBackgroundedAtMillis = backgroundAt,
        timeoutSeconds = 60L,
        clock = fixedClock,
      )
    assertTrue(overTimeout.shouldLock)
    assertEquals(61L, overTimeout.elapsedBackgroundSeconds)

    val underTimeout =
      lockEvaluator.evaluateOnForeground(
        isBiometricLockEnabled = true,
        isColdLaunch = false,
        lastBackgroundedAtMillis = fixedClock.millis() - 30_000L,
        timeoutSeconds = 60L,
        clock = fixedClock,
      )
    assertFalse(underTimeout.shouldLock)
    assertEquals(30L, underTimeout.elapsedBackgroundSeconds)

    val coldLaunch =
      lockEvaluator.evaluateOnForeground(
        isBiometricLockEnabled = true,
        isColdLaunch = true,
        lastBackgroundedAtMillis = null,
        timeoutSeconds = 60L,
        clock = fixedClock,
      )
    assertTrue(coldLaunch.shouldLock)

    val disabled =
      lockEvaluator.evaluateOnForeground(
        isBiometricLockEnabled = false,
        isColdLaunch = true,
        lastBackgroundedAtMillis = backgroundAt,
        timeoutSeconds = 60L,
        clock = fixedClock,
      )
    assertFalse(disabled.shouldLock)
  }

  private data class MatrixCase(
    val preset: OnboardingStatePreset,
    val fertility: FertilityStatus,
    val onHrt: Boolean,
    val suppression: Boolean,
    val expectBleeding: Boolean,
    val expectCycleLength: Boolean,
    val expectSuppression: Boolean,
    val expectHrt: Boolean,
    val expectPreconception: Boolean,
    val expectPauseSuppression: Boolean,
  )
}
