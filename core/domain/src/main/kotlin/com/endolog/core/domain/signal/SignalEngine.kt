package com.endolog.core.domain.signal

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Pure domain coordinator for the M5 Clinical Signal & Insight Engine (T22-T24).
 * Consumes injected [Clock] and [SignalEngineConfig] with zero hidden system time or Android dependencies.
 */
class SignalEngine {

  fun evaluate(
    checkIns: List<CheckIn>,
    treatments: List<Treatment>,
    sideEffectEvents: List<SideEffectEvent>,
    surgeries: List<Surgery>,
    clock: Clock,
    config: SignalEngineConfig = SignalEngineConfig(),
  ): InsightsSnapshot {
    val asOfDate = LocalDate.now(clock)
    val asOfTimestamp = LocalDateTime.now(clock)
    val eligibleCheckIns = checkIns.filter { !it.date.isAfter(asOfDate) }

    val baseline =
      BaselineAndFlareAnalyzer.calculateBaseline(
        checkIns = eligibleCheckIns,
        asOfDate = asOfDate,
        config = config,
      )
    val flares =
      BaselineAndFlareAnalyzer.detectFlares(
        checkIns = eligibleCheckIns,
        asOfDate = asOfDate,
        asOfTimestamp = asOfTimestamp,
        config = config,
      )
    val treatmentComparisons =
      TreatmentAndRecurrenceAnalyzer.analyzeTreatments(
        treatments = treatments,
        checkIns = eligibleCheckIns,
        flares = flares,
        asOfDate = asOfDate,
        config = config,
      )
    val recurrenceWatch =
      TreatmentAndRecurrenceAnalyzer.evaluateRecurrenceWatch(
        checkIns = eligibleCheckIns,
        surgeries = surgeries,
        flares = flares,
        asOfDate = asOfDate,
      )
    val triggers =
      TriggerAndSideEffectAnalyzer.analyzeTriggers(
        checkIns = eligibleCheckIns,
        flares = flares,
        asOfDate = asOfDate,
        config = config,
      )
    val sideEffects =
      TriggerAndSideEffectAnalyzer.rankSideEffects(
        treatments = treatments,
        sideEffectEvents = sideEffectEvents,
        asOfDate = asOfDate,
      )

    return InsightsSnapshot(
      asOfDate = asOfDate,
      totalLoggedDays = eligibleCheckIns.map { it.date }.distinct().size,
      baseline = baseline,
      flares = flares,
      treatmentComparisons = treatmentComparisons,
      recurrenceWatch = recurrenceWatch,
      triggerCoOccurrences = triggers,
      sideEffectBurdens = sideEffects,
    )
  }
}
