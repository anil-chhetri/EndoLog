package com.endolog.core.domain.redflag

import com.endolog.core.domain.checkin.CheckInOptions
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource

enum class RedFlagCase {
  SEVERE_SUDDEN_PELVIC_PAIN,
  FAINTING_OR_LOC,
  FEVER_WITH_PELVIC_PAIN,
  INABILITY_PASS_URINE_OR_STOOL,
  HEAVY_BLEEDING_WITH_DIZZINESS,
  HEAVY_BLEEDING_WITH_POSITIVE_PREGNANCY,
}

data class RedFlagSymptoms(
  val suddenOnsetPain: Boolean = false,
  val faintingOrLossOfConsciousness: Boolean = false,
  val fever: Boolean = false,
  val inabilityToPassUrineOrStool: Boolean = false,
  val dizziness: Boolean = false,
  val positivePregnancyTest: Boolean = false,
) {
  fun hasAny(): Boolean =
    suddenOnsetPain ||
      faintingOrLossOfConsciousness ||
      fever ||
      inabilityToPassUrineOrStool ||
      dizziness ||
      positivePregnancyTest
}

data class RedFlagMatch(
  val caseType: RedFlagCase,
  val summaryLabel: String,
)

data class RedFlagAssessment(
  val matches: List<RedFlagMatch>,
) {
  val isTriggered: Boolean
    get() = matches.isNotEmpty()
}

/**
 * Pure Kotlin Red-Flag evaluator (M2 T10 §6).
 * Runs on every check-in save including FLARE_QUICK without ever blocking persistence.
 * Detects the 6 exact clinical red-flag combinations and avoids triggering on near-misses.
 */
class RedFlagEvaluator {

  fun evaluate(
    checkIn: CheckIn,
    symptoms: RedFlagSymptoms,
  ): RedFlagAssessment {
    val matches = mutableListOf<RedFlagMatch>()
    val painScore = checkIn.overallPain ?: 0
    val hasPelvicContext = hasPelvicPainContext(checkIn)
    val isHeavyBleeding = checkIn.bleeding == BleedingLevel.HEAVY || checkIn.bleeding == BleedingLevel.CLOTS

    // 1. Severe sudden pelvic pain (requires sudden onset + severe pain >= 7 + pelvic context)
    if (symptoms.suddenOnsetPain && painScore >= SEVERE_PAIN_THRESHOLD && hasPelvicContext) {
      matches +=
        RedFlagMatch(
          caseType = RedFlagCase.SEVERE_SUDDEN_PELVIC_PAIN,
          summaryLabel = "Severe sudden pelvic pain (Pain $painScore/10)",
        )
    }

    // 2. Fainting / loss of consciousness
    if (symptoms.faintingOrLossOfConsciousness) {
      matches +=
        RedFlagMatch(
          caseType = RedFlagCase.FAINTING_OR_LOC,
          summaryLabel = "Fainting or loss of consciousness",
        )
    }

    // 3. Fever paired with pelvic pain (fever alone without pelvic pain is a near-miss)
    if (symptoms.fever && painScore >= 1 && hasPelvicContext) {
      matches +=
        RedFlagMatch(
          caseType = RedFlagCase.FEVER_WITH_PELVIC_PAIN,
          summaryLabel = "Fever paired with pelvic pain",
        )
    }

    // 4. Inability to pass urine or stool (either safety flag or GI/Bladder exact chips)
    val unableUrinary = checkIn.bladderSymptoms.contains(CheckInOptions.SYMPTOM_UNABLE_TO_PASS_URINE)
    val unableBowel = checkIn.giSymptoms.contains(CheckInOptions.SYMPTOM_UNABLE_TO_PASS_STOOL)
    if (symptoms.inabilityToPassUrineOrStool || unableUrinary || unableBowel) {
      val label =
        when {
          unableUrinary && unableBowel -> "Inability to pass urine and stool"
          unableUrinary -> "Inability to pass urine"
          unableBowel -> "Inability to pass stool"
          else -> "Inability to pass urine or stool"
        }
      matches +=
        RedFlagMatch(
          caseType = RedFlagCase.INABILITY_PASS_URINE_OR_STOOL,
          summaryLabel = label,
        )
    }

    // 5. Heavy bleeding with dizziness (either alone is a near-miss)
    if (isHeavyBleeding && symptoms.dizziness) {
      matches +=
        RedFlagMatch(
          caseType = RedFlagCase.HEAVY_BLEEDING_WITH_DIZZINESS,
          summaryLabel = "Heavy bleeding with dizziness",
        )
    }

    // 6. Heavy bleeding after positive pregnancy test
    if (isHeavyBleeding && symptoms.positivePregnancyTest) {
      matches +=
        RedFlagMatch(
          caseType = RedFlagCase.HEAVY_BLEEDING_WITH_POSITIVE_PREGNANCY,
          summaryLabel = "Heavy bleeding after a positive pregnancy test",
        )
    }

    return RedFlagAssessment(matches = matches)
  }

  private fun hasPelvicPainContext(checkIn: CheckIn): Boolean {
    if (checkIn.painLocations.isEmpty()) {
      // Unlocated overall pain (including FLARE_QUICK before locations are tapped) is pelvic/endo context unless user restricted elsewhere.
      return (checkIn.overallPain ?: 0) > 0 || checkIn.source == CheckInSource.FLARE_QUICK
    }
    return checkIn.painLocations.any { loc ->
      PELVIC_LOCATION_MARKERS.any { marker -> loc.contains(marker, ignoreCase = true) }
    }
  }

  companion object {
    const val SEVERE_PAIN_THRESHOLD = 7
    private val PELVIC_LOCATION_MARKERS =
      listOf("pelvis", "lower abdomen", "left side", "right side", "bladder", "bowel")
  }
}
