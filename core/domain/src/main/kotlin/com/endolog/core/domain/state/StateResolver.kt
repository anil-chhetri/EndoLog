package com.endolog.core.domain.state

import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.MenstruationState
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import java.time.Clock
import java.time.LocalDateTime

/**
 * Single source of truth for state-aware UI & check-in prompt visibility (Spec §3, Developer Guide §7.1).
 * Screens must observe this output rather than writing per-screen if/else branches.
 */
data class VisibilityState(
  val menstruationState: MenstruationState,
  val fertilityStatus: FertilityStatus,
  val showBleedingTracking: Boolean,
  val showCycleLengthPrompts: Boolean,
  val showHormoneSuppressionPrompts: Boolean,
  val showHrtPrompts: Boolean,
  val showPreconceptionTracking: Boolean,
  val showFertilityTracking: Boolean,
  val shouldPauseSuppressionPrompts: Boolean,
  val availableBleedingOptions: List<BleedingLevel>,
  val notApplicableReason: String? = null,
)

class StateResolver {

  fun resolve(profile: Profile): VisibilityState {
    val isTryingOrPausing = profile.fertilityStatus.isTryingOrPausing()
    val isFertilityTreatment = profile.fertilityStatus == FertilityStatus.FERTILITY_TREATMENT

    return when (profile.menstruationState) {
      MenstruationState.NONE_HYSTERECTOMY ->
        VisibilityState(
          menstruationState = profile.menstruationState,
          fertilityStatus = profile.fertilityStatus,
          showBleedingTracking = false,
          showCycleLengthPrompts = false,
          showHormoneSuppressionPrompts = profile.suppressionTherapy && !isTryingOrPausing,
          showHrtPrompts = profile.onHrt,
          showPreconceptionTracking = false,
          showFertilityTracking = profile.fertilityStatus != FertilityStatus.NOT_APPLICABLE,
          shouldPauseSuppressionPrompts = isTryingOrPausing,
          availableBleedingOptions = listOf(BleedingLevel.NOT_APPLICABLE),
          notApplicableReason = "Post-hysterectomy: period and bleeding prompts hidden.",
        )

      MenstruationState.NONE_CONTINUOUS_HORMONES ->
        VisibilityState(
          menstruationState = profile.menstruationState,
          fertilityStatus = profile.fertilityStatus,
          showBleedingTracking = true,
          showCycleLengthPrompts = false,
          showHormoneSuppressionPrompts =
            !isTryingOrPausing &&
              (profile.suppressionTherapy || profile.fertilityStatus == FertilityStatus.PREVENTING),
          showHrtPrompts = profile.onHrt,
          showPreconceptionTracking = isTryingOrPausing || isFertilityTreatment,
          showFertilityTracking = profile.fertilityStatus != FertilityStatus.NOT_APPLICABLE,
          shouldPauseSuppressionPrompts = isTryingOrPausing,
          availableBleedingOptions = BLEEDING_OPTIONS_WITH_NOT_APPLICABLE,
          notApplicableReason =
            if (isTryingOrPausing) {
              "Suppression prompts paused while trying to conceive; existing treatments kept."
            } else {
              "Continuous hormones: breakthrough spotting tracked, cycle length hidden."
            },
        )

      MenstruationState.IRREGULAR_PERIMENOPAUSE ->
        VisibilityState(
          menstruationState = profile.menstruationState,
          fertilityStatus = profile.fertilityStatus,
          showBleedingTracking = true,
          showCycleLengthPrompts = false,
          showHormoneSuppressionPrompts = profile.suppressionTherapy && !isTryingOrPausing,
          showHrtPrompts = true,
          showPreconceptionTracking = isTryingOrPausing || isFertilityTreatment,
          showFertilityTracking = profile.fertilityStatus != FertilityStatus.NOT_APPLICABLE,
          shouldPauseSuppressionPrompts = isTryingOrPausing,
          availableBleedingOptions = BLEEDING_OPTIONS_WITH_NOT_APPLICABLE,
          notApplicableReason = "Perimenopause: irregular cycle assumed; fixed cycle prompts hidden.",
        )

      MenstruationState.NONE_MENOPAUSE ->
        VisibilityState(
          menstruationState = profile.menstruationState,
          fertilityStatus = profile.fertilityStatus,
          showBleedingTracking = true,
          showCycleLengthPrompts = false,
          showHormoneSuppressionPrompts = profile.suppressionTherapy && !isTryingOrPausing,
          showHrtPrompts = true,
          showPreconceptionTracking = false,
          showFertilityTracking = profile.fertilityStatus != FertilityStatus.NOT_APPLICABLE,
          shouldPauseSuppressionPrompts = isTryingOrPausing,
          availableBleedingOptions = BLEEDING_OPTIONS_WITH_NOT_APPLICABLE,
          notApplicableReason = "Menopause: cycle prompts hidden; unexpected bleeding still loggable.",
        )

      MenstruationState.CYCLIC ->
        VisibilityState(
          menstruationState = profile.menstruationState,
          fertilityStatus = profile.fertilityStatus,
          showBleedingTracking = true,
          showCycleLengthPrompts = !profile.suppressionTherapy || isTryingOrPausing,
          showHormoneSuppressionPrompts = profile.suppressionTherapy && !isTryingOrPausing,
          showHrtPrompts = profile.onHrt,
          showPreconceptionTracking = isTryingOrPausing || isFertilityTreatment,
          showFertilityTracking = profile.fertilityStatus != FertilityStatus.NOT_APPLICABLE,
          shouldPauseSuppressionPrompts = isTryingOrPausing,
          availableBleedingOptions = STANDARD_BLEEDING_OPTIONS,
          notApplicableReason =
            if (isTryingOrPausing) {
              "Suppression prompts paused while trying to conceive; treatment history preserved."
            } else {
              null
            },
        )
    }
  }

  fun presetToProfile(
    preset: OnboardingStatePreset,
    fertilityOverride: FertilityStatus? = null,
    onHrtOverride: Boolean? = null,
    suppressionOverride: Boolean? = null,
    topGoals: List<String> = emptyList(),
    clock: Clock,
  ): Profile {
    val now = LocalDateTime.now(clock)
    return Profile(
      id = Profile.PRIMARY_PROFILE_ID,
      onboardingStatePreset = preset,
      menstruationState = preset.defaultMenstruationState,
      fertilityStatus = fertilityOverride ?: preset.defaultFertilityStatus,
      onHrt = onHrtOverride ?: preset.defaultOnHrt,
      suppressionTherapy = suppressionOverride ?: preset.defaultSuppressionTherapy,
      topGoals = topGoals.filter { it.isNotBlank() }.distinct(),
      preferredEmergencyRegionCode = "GB",
      createdAt = now,
      updatedAt = now,
    )
  }

  companion object {
    val STANDARD_BLEEDING_OPTIONS: List<BleedingLevel> =
      listOf(
        BleedingLevel.NONE,
        BleedingLevel.SPOTTING,
        BleedingLevel.LIGHT,
        BleedingLevel.MODERATE,
        BleedingLevel.HEAVY,
        BleedingLevel.CLOTS,
        BleedingLevel.AFTER_SEX,
      )

    val BLEEDING_OPTIONS_WITH_NOT_APPLICABLE: List<BleedingLevel> =
      STANDARD_BLEEDING_OPTIONS + BleedingLevel.NOT_APPLICABLE
  }
}
