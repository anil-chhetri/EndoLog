package com.endolog.core.domain.model

enum class OnboardingStatePreset(
  val defaultMenstruationState: MenstruationState,
  val defaultFertilityStatus: FertilityStatus,
  val defaultOnHrt: Boolean,
  val defaultSuppressionTherapy: Boolean,
) {
  POST_HYSTERECTOMY(
    defaultMenstruationState = MenstruationState.NONE_HYSTERECTOMY,
    defaultFertilityStatus = FertilityStatus.NOT_APPLICABLE,
    defaultOnHrt = false,
    defaultSuppressionTherapy = false,
  ),
  CONTINUOUS_HORMONES(
    defaultMenstruationState = MenstruationState.NONE_CONTINUOUS_HORMONES,
    defaultFertilityStatus = FertilityStatus.PREVENTING,
    defaultOnHrt = false,
    defaultSuppressionTherapy = true,
  ),
  ACTIVELY_TRYING_OR_PAUSING(
    defaultMenstruationState = MenstruationState.CYCLIC,
    defaultFertilityStatus = FertilityStatus.ACTIVELY_TRYING,
    defaultOnHrt = false,
    defaultSuppressionTherapy = false,
  ),
  PERIMENOPAUSE_MENOPAUSE(
    defaultMenstruationState = MenstruationState.IRREGULAR_PERIMENOPAUSE,
    defaultFertilityStatus = FertilityStatus.NOT_APPLICABLE,
    defaultOnHrt = true,
    defaultSuppressionTherapy = false,
  ),
  STANDARD_CYCLIC(
    defaultMenstruationState = MenstruationState.CYCLIC,
    defaultFertilityStatus = FertilityStatus.UNDECIDED,
    defaultOnHrt = false,
    defaultSuppressionTherapy = false,
  ),
}

enum class MenstruationState {
  CYCLIC,
  NONE_HYSTERECTOMY,
  NONE_CONTINUOUS_HORMONES,
  IRREGULAR_PERIMENOPAUSE,
  NONE_MENOPAUSE,
}

enum class FertilityStatus {
  NOT_APPLICABLE,
  PREVENTING,
  ACTIVELY_TRYING,
  PAUSING_SUPPRESSION_TO_TRY,
  FERTILITY_TREATMENT,
  UNDECIDED;

  fun isTryingOrPausing(): Boolean =
    this == ACTIVELY_TRYING || this == PAUSING_SUPPRESSION_TO_TRY
}

enum class FunctionImpact {
  NONE,
  MILD_WORK_AFFECTED,
  LIMITED_HOME,
  STAYED_HOME,
  BEDBOUND,
}

enum class CheckInSource {
  NORMAL,
  FLARE_QUICK,
  SAME_AS_YESTERDAY,
}

enum class PainPattern {
  CYCLIC,
  CONSTANT,
  INTERMITTENT,
  POST_ACTIVITY,
}

enum class BleedingLevel {
  NONE,
  SPOTTING,
  LIGHT,
  MODERATE,
  HEAVY,
  CLOTS,
  AFTER_SEX,
  NOT_APPLICABLE,
}

enum class RegimenType {
  CONTINUOUS,
  CYCLIC,
  PRN,
}

enum class DoseEventStatus {
  TAKEN,
  MISSED,
  CYCLIC_GAP,
}

enum class SideEffectType {
  NAUSEA,
  HEADACHE,
  MOOD_CHANGE,
  BLEEDING_SPOTTING,
  WEIGHT_CHANGE,
  HOT_FLUSHES,
  FATIGUE,
  LOCAL_IRRITATION,
}

enum class MedicationTiming {
  BEFORE_PEAK,
  AFTER_PEAK,
}

enum class ScanReviewType {
  ULTRASOUND,
  MRI,
  CLINICAL_REVIEW,
}

enum class CareTeamRole {
  GP,
  GYNAECOLOGIST,
  SPECIALIST_CENTRE,
  PAIN_CLINIC,
  PHYSIO,
  FERTILITY_TEAM,
  OTHER,
}

enum class PhysioResponse {
  HELPED,
  NEUTRAL,
  INCREASED_PAIN,
}

enum class ComorbidityType {
  MIGRAINE,
  IBS,
  PAINFUL_BLADDER_IC,
  FIBROMYALGIA,
  ANXIETY,
  DEPRESSION,
  AUTOIMMUNE,
}

enum class TranscriptStatus {
  PENDING,
  DONE,
  FAILED,
  DECLINED,
}

enum class CustomAnswerType {
  YES_NO,
  SCALE_0_10,
  SHORT_TEXT,
}

enum class LifeEventType {
  LIFE,
  WORK,
  TRAVEL,
  ILLNESS,
  OTHER,
}

enum class TrackerStatus {
  BLANK,
  TAKEN,
  NOT_TAKEN,
}
