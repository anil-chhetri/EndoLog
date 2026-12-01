package com.endolog.core.domain.m4

import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.model.TreatmentDoseEvent
import java.time.LocalDate
import java.time.temporal.ChronoUnit

sealed interface TreatmentAdherenceSummary {
  val summaryText: String

  data class ExpectedRegimen(
    val takenCount: Int,
    val missedCount: Int,
    val cyclicGapCount: Int,
    val expectedCount: Int,
    override val summaryText: String,
  ) : TreatmentAdherenceSummary

  data class PrnOnly(
    val takenCount: Int,
    override val summaryText: String,
  ) : TreatmentAdherenceSummary
}

object AdherenceCalculator {

  fun calculate(
    treatment: Treatment,
    doseEvents: List<TreatmentDoseEvent>,
    asOfDate: LocalDate,
  ): TreatmentAdherenceSummary {
    val eventsForTreatment = doseEvents.filter { it.treatmentId == treatment.id }

    if (treatment.regimen == RegimenType.PRN) {
      val taken = eventsForTreatment.count { it.status == DoseEventStatus.TAKEN }
      val label = if (taken == 1) "1 dose logged" else "$taken doses logged"
      return TreatmentAdherenceSummary.PrnOnly(
        takenCount = taken,
        summaryText = "$label (PRN — no adherence target)",
      )
    }

    val effectiveEnd =
      treatment.endDate?.let { end -> if (end.isBefore(asOfDate)) end else asOfDate } ?: asOfDate

    val explicitGapDates =
      eventsForTreatment
        .filter { it.status == DoseEventStatus.CYCLIC_GAP }
        .map { it.date }
        .toSet()

    val nonGapEvents =
      eventsForTreatment.filter {
        it.status == DoseEventStatus.TAKEN || it.status == DoseEventStatus.MISSED
      }
    val explicitTakenCount = nonGapEvents.count { it.status == DoseEventStatus.TAKEN }
    val explicitMissedCount = nonGapEvents.count { it.status == DoseEventStatus.MISSED }

    val calendarExpectedDays =
      if (effectiveEnd.isBefore(treatment.startDate)) {
        0
      } else {
        val totalDays = ChronoUnit.DAYS.between(treatment.startDate, effectiveEnd).toInt() + 1
        var expected = 0
        for (offset in 0 until totalDays) {
          val date = treatment.startDate.plusDays(offset.toLong())
          val hasExplicitNonGap = nonGapEvents.any { it.date == date }
          val isScheduledGap = isScheduledCyclicGapDay(treatment, offset)
          val isGap =
            (date in explicitGapDates && !hasExplicitNonGap) ||
              (isScheduledGap && !hasExplicitNonGap)
          if (!isGap) {
            expected++
          }
        }
        expected
      }

    val expectedCount: Int
    val takenCount: Int
    val missedCount: Int

    if (nonGapEvents.size > calendarExpectedDays && nonGapEvents.isNotEmpty()) {
      takenCount = explicitTakenCount
      missedCount = explicitMissedCount
      expectedCount = explicitTakenCount + explicitMissedCount
    } else if (calendarExpectedDays > 0) {
      expectedCount = calendarExpectedDays
      takenCount = explicitTakenCount.coerceAtMost(expectedCount)
      missedCount = (expectedCount - takenCount).coerceAtLeast(0)
    } else {
      expectedCount = explicitTakenCount + explicitMissedCount
      takenCount = explicitTakenCount
      missedCount = explicitMissedCount
    }

    val cyclicGapCount = explicitGapDates.size
    val summaryText =
      if (expectedCount == 0) {
        "0 expected doses yet"
      } else {
        "$missedCount missed of $expectedCount expected ($takenCount/$expectedCount taken)"
      }

    return TreatmentAdherenceSummary.ExpectedRegimen(
      takenCount = takenCount,
      missedCount = missedCount,
      cyclicGapCount = cyclicGapCount,
      expectedCount = expectedCount,
      summaryText = summaryText,
    )
  }

  private fun isScheduledCyclicGapDay(
    treatment: Treatment,
    dayOffsetFromStart: Int,
  ): Boolean {
    if (treatment.regimen != RegimenType.CYCLIC) return false
    val active = treatment.cycleActiveDays ?: return false
    val gap = treatment.cycleGapDays ?: return false
    if (active <= 0 || gap <= 0 || dayOffsetFromStart < 0) return false
    val cycleLength = active + gap
    val posInCycle = dayOffsetFromStart % cycleLength
    return posInCycle >= active
  }
}
