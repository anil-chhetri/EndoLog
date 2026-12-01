package com.endolog.core.domain.signal

import com.endolog.core.domain.model.SideEffectType
import java.time.LocalDate
import java.time.LocalDateTime

sealed interface BaselineSignal {
  data class Available(
    val averagePain: Double,
    val goodDaysCount: Int,
    val windowDays: Int,
  ) : BaselineSignal

  data class NotEnoughGoodDays(
    val goodDaysCount: Int,
    val requiredGoodDays: Int,
    val windowDays: Int,
    val message: String = LABEL_NOT_ENOUGH_GOOD_DAYS,
  ) : BaselineSignal

  companion object {
    const val LABEL_NOT_ENOUGH_GOOD_DAYS = "Not enough good days yet"
  }
}

enum class FlareTriggerReason {
  ABOVE_BASELINE,
  SEVERE_PAIN_IMPAIRED_FUNCTION,
}

data class FlareEpisode(
  val id: String,
  val startDate: LocalDate,
  val startTimestamp: LocalDateTime,
  val endDate: LocalDate?,
  val endTimestamp: LocalDateTime?,
  val peakPain: Int,
  val baselineUsed: Double?,
  val triggerReason: FlareTriggerReason,
  val isOngoing: Boolean,
  val isOver14DayCap: Boolean,
  val recoveryHours: Long?,
  val statusLabel: String,
) {
  companion object {
    const val LABEL_FLARE_ONGOING = "Flare ongoing"
  }
}

data class TreatmentWindowMetrics(
  val loggedDays: Int,
  val avgPain: Double?,
  val lostFunctionDays: Int,
  val goodDays: Int,
  val avgFlareRecoveryHours: Double?,
  val sampleSizeLabel: String,
)

data class TreatmentComparisonSignal(
  val treatmentId: String,
  val treatmentName: String,
  val dose: String,
  val startDate: LocalDate,
  val endDate: LocalDate?,
  val isActive: Boolean,
  val preWindow: TreatmentWindowMetrics,
  val postWindow: TreatmentWindowMetrics,
  val postWindowStartDate: LocalDate,
  val postWindowEndDate: LocalDate,
  val isPostWindowStarted: Boolean,
  val hasOverlappingTreatmentChange: Boolean,
  val overlappingTreatmentNames: List<String>,
  val overlapWarning: String?,
) {
  companion object {
    const val OVERLAP_WARNING_TEXT =
      "Another treatment changed in this window — effects may overlap"
  }
}

enum class RecurrenceIndicatorType {
  PAIN_TRENDING_TO_PRE_SURGERY_BASELINE,
  GOOD_DAY_RATIO_FALLING,
  RECOVERY_LENGTHENING,
  PATTERN_SHIFT_CYCLIC_TO_CONSTANT,
}

data class RecurrenceIndicator(
  val type: RecurrenceIndicatorType,
  val isObserved: Boolean,
  val title: String,
  val detail: String,
  val sampleDays: Int,
)

data class RecurrenceWatchSignal(
  val latestSurgeryDate: LocalDate?,
  val latestSurgeryProcedure: String?,
  val preSurgeryBaselinePain: Int?,
  val hasAnyObservedIndicator: Boolean,
  val indicators: List<RecurrenceIndicator>,
)

data class TriggerCoOccurrenceSignal(
  val tag: String,
  val preFlareCount: Int,
  val totalFlaresEvaluated: Int,
  val occurrenceCount: Int,
  val summaryText: String,
)

data class SideEffectBurdenSignal(
  val treatmentId: String,
  val treatmentName: String,
  val treatmentStartDate: LocalDate,
  val sideEffectType: SideEffectType,
  val eventCount: Int,
  val distinctDays: Int,
  val persistenceSpanDays: Int,
  val avgSeverity: Double,
  val maxSeverity: Int,
  val burdenScore: Double,
  val summaryText: String,
)

data class InsightsSnapshot(
  val asOfDate: LocalDate,
  val totalLoggedDays: Int,
  val baseline: BaselineSignal,
  val flares: List<FlareEpisode>,
  val treatmentComparisons: List<TreatmentComparisonSignal>,
  val recurrenceWatch: RecurrenceWatchSignal,
  val triggerCoOccurrences: List<TriggerCoOccurrenceSignal>,
  val sideEffectBurdens: List<SideEffectBurdenSignal>,
)
