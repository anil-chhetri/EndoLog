package com.endolog.core.domain.signal

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FunctionImpact
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/**
 * Pure domain analyzer for T22:
 * - Rolling 30-day Good-Day personal baseline (>=5 Good Days required; never fabricated)
 * - Flare start detection (pain >= baseline + 2, OR pain >= 7 + impaired function)
 * - Flare end (within 1 point of baseline for >=24h) & recovery duration
 * - 14-day ongoing flare cap ('Flare ongoing')
 */
object BaselineAndFlareAnalyzer {

  fun calculateBaseline(
    checkIns: List<CheckIn>,
    asOfDate: LocalDate,
    config: SignalEngineConfig,
  ): BaselineSignal {
    val windowStart = asOfDate.minusDays((config.baselineRollingWindowDays - 1).toLong().coerceAtLeast(0L))
    val goodDayPains =
      checkIns
        .asSequence()
        .filter { !it.date.isBefore(windowStart) && !it.date.isAfter(asOfDate) }
        .filter { it.goodDay == true && it.overallPain != null }
        .mapNotNull { it.overallPain }
        .toList()

    if (goodDayPains.size < config.minGoodDaysForBaseline) {
      return BaselineSignal.NotEnoughGoodDays(
        goodDaysCount = goodDayPains.size,
        requiredGoodDays = config.minGoodDaysForBaseline,
        windowDays = config.baselineRollingWindowDays,
      )
    }

    return BaselineSignal.Available(
      averagePain = goodDayPains.average(),
      goodDaysCount = goodDayPains.size,
      windowDays = config.baselineRollingWindowDays,
    )
  }

  fun detectFlares(
    checkIns: List<CheckIn>,
    asOfDate: LocalDate,
    asOfTimestamp: LocalDateTime,
    config: SignalEngineConfig,
  ): List<FlareEpisode> {
    val eligible =
      checkIns
        .filter { !it.date.isAfter(asOfDate) }
        .sortedBy { it.date }
    if (eligible.isEmpty()) return emptyList()

    val currentBaselineSignal = calculateBaseline(eligible, asOfDate, config)
    val currentBaselinePain = (currentBaselineSignal as? BaselineSignal.Available)?.averagePain
    val currentWindowStart =
      asOfDate.minusDays((config.baselineRollingWindowDays - 1).toLong().coerceAtLeast(0L))
    val ongoingCapHours = config.ongoingFlareCapDays * 24L

    val episodes = mutableListOf<FlareEpisode>()
    var active: ActiveFlareState? = null

    for (checkIn in eligible) {
      val pain = checkIn.overallPain ?: continue
      val timestamp = effectiveTimestamp(checkIn)
      val baselineForDay =
        if (!checkIn.date.isBefore(currentWindowStart)) {
          currentBaselinePain
        } else {
          (calculateBaseline(eligible, checkIn.date, config) as? BaselineSignal.Available)?.averagePain
        }

      val trigger = evaluateFlareTrigger(pain, checkIn.functionImpact, baselineForDay, config)

      val current = active
      if (current == null) {
        if (trigger != null) {
          active =
            ActiveFlareState(
              startDate = checkIn.date,
              startTimestamp = timestamp,
              peakPain = pain,
              baselineUsed = baselineForDay,
              triggerReason = trigger,
              recoveryCandidateStartDate = null,
              recoveryCandidateStartTimestamp = null,
              exceeded14DayCap = false,
            )
        }
        continue
      }

      // Check 14-day cap against this check-in's timestamp
      val elapsedSinceStartHours = Duration.between(current.startTimestamp, timestamp).toHours()
      if (elapsedSinceStartHours > ongoingCapHours) {
        current.exceeded14DayCap = true
      }

      if (pain > current.peakPain) {
        current.peakPain = pain
      }

      val effectiveBaseline = current.baselineUsed ?: baselineForDay
      val isWithinRecoveryBand =
        isWithinRecoveryThreshold(
          pain = pain,
          goodDay = checkIn.goodDay,
          functionImpact = checkIn.functionImpact,
          baseline = effectiveBaseline,
          config = config,
        )

      if (current.exceeded14DayCap) {
        // Spec §6: Flares exceeding 14 days are capped as 'Flare ongoing'.
        // If pain is now calm for >=24h, finalize the capped episode so future distinct flares can still be tracked.
        if (isWithinRecoveryBand && trigger == null) {
          val candidateStart = current.recoveryCandidateStartTimestamp
          if (candidateStart == null) {
            current.recoveryCandidateStartDate = checkIn.date
            current.recoveryCandidateStartTimestamp = timestamp
          } else {
            val calmHours = Duration.between(candidateStart, timestamp).toHours()
            if (calmHours >= config.flareEndStabilityHours.toLong()) {
              episodes += current.toCappedEpisode()
              active = null
            }
          }
        } else {
          current.recoveryCandidateStartDate = null
          current.recoveryCandidateStartTimestamp = null
        }
        continue
      }

      if (isWithinRecoveryBand && trigger == null) {
        val candidateStart = current.recoveryCandidateStartTimestamp
        if (candidateStart == null) {
          current.recoveryCandidateStartDate = checkIn.date
          current.recoveryCandidateStartTimestamp = timestamp
        } else {
          val calmHours = Duration.between(candidateStart, timestamp).toHours()
          if (calmHours >= config.flareEndStabilityHours.toLong()) {
            val recoveryHours =
              Duration.between(current.startTimestamp, candidateStart).toHours().coerceAtLeast(1L)
            val endDate = current.recoveryCandidateStartDate ?: checkIn.date
            episodes +=
              FlareEpisode(
                id = "flare_${current.startDate}",
                startDate = current.startDate,
                startTimestamp = current.startTimestamp,
                endDate = endDate,
                endTimestamp = candidateStart,
                peakPain = current.peakPain,
                baselineUsed = effectiveBaseline,
                triggerReason = current.triggerReason,
                isOngoing = false,
                isOver14DayCap = false,
                recoveryHours = recoveryHours,
                statusLabel = formatRecoveryDuration(recoveryHours),
              )
            active = null
          }
        }
      } else {
        // Pain rose again before 24h stability completed — same flare continues
        current.recoveryCandidateStartDate = null
        current.recoveryCandidateStartTimestamp = null
      }
    }

    active?.let { openFlare ->
      val elapsedToAsOfHours = Duration.between(openFlare.startTimestamp, asOfTimestamp).toHours()
      val overCap = openFlare.exceeded14DayCap || elapsedToAsOfHours > ongoingCapHours
      episodes +=
        FlareEpisode(
          id = "flare_${openFlare.startDate}",
          startDate = openFlare.startDate,
          startTimestamp = openFlare.startTimestamp,
          endDate = null,
          endTimestamp = null,
          peakPain = openFlare.peakPain,
          baselineUsed = openFlare.baselineUsed,
          triggerReason = openFlare.triggerReason,
          isOngoing = true,
          isOver14DayCap = overCap,
          recoveryHours = null,
          statusLabel = FlareEpisode.LABEL_FLARE_ONGOING,
        )
    }

    return episodes.sortedByDescending { it.startDate }
  }

  internal fun effectiveTimestamp(checkIn: CheckIn): LocalDateTime =
    when {
      checkIn.createdAt.toLocalDate() == checkIn.date -> checkIn.createdAt
      checkIn.updatedAt.toLocalDate() == checkIn.date -> checkIn.updatedAt
      else -> LocalDateTime.of(checkIn.date, LocalTime.NOON)
    }

  internal fun isImpairedFunction(impact: FunctionImpact?): Boolean =
    impact != null && impact != FunctionImpact.NONE

  private fun evaluateFlareTrigger(
    pain: Int,
    functionImpact: FunctionImpact?,
    baseline: Double?,
    config: SignalEngineConfig,
  ): FlareTriggerReason? {
    if (baseline != null && pain >= baseline + config.flarePainDeltaAboveBaseline) {
      return FlareTriggerReason.ABOVE_BASELINE
    }
    if (pain >= config.flareAbsolutePainThreshold && isImpairedFunction(functionImpact)) {
      return FlareTriggerReason.SEVERE_PAIN_IMPAIRED_FUNCTION
    }
    return null
  }

  private fun isWithinRecoveryThreshold(
    pain: Int,
    goodDay: Boolean?,
    functionImpact: FunctionImpact?,
    baseline: Double?,
    config: SignalEngineConfig,
  ): Boolean {
    if (baseline != null) {
      return pain <= baseline + config.flareEndWithinBaselinePoints
    }
    // When <5 Good Days exist yet, avoid fabricating a numeric baseline;
    // require explicit Good Day without high pain or impaired function.
    return goodDay == true &&
      pain < config.flareAbsolutePainThreshold &&
      !isImpairedFunction(functionImpact)
  }

  fun formatRecoveryDuration(hours: Long): String {
    if (hours < 48L) {
      return if (hours == 1L) "1 hour" else "$hours hours"
    }
    val days = hours / 24L
    val remHours = hours % 24L
    return if (remHours == 0L) {
      "$days days"
    } else {
      "$days days ${remHours}h"
    }
  }

  fun formatOneDecimal(value: Double): String =
    String.format(Locale.US, "%.1f", value)

  private data class ActiveFlareState(
    val startDate: LocalDate,
    val startTimestamp: LocalDateTime,
    var peakPain: Int,
    val baselineUsed: Double?,
    val triggerReason: FlareTriggerReason,
    var recoveryCandidateStartDate: LocalDate?,
    var recoveryCandidateStartTimestamp: LocalDateTime?,
    var exceeded14DayCap: Boolean,
  ) {
    fun toCappedEpisode(): FlareEpisode =
      FlareEpisode(
        id = "flare_$startDate",
        startDate = startDate,
        startTimestamp = startTimestamp,
        endDate = null,
        endTimestamp = null,
        peakPain = peakPain,
        baselineUsed = baselineUsed,
        triggerReason = triggerReason,
        isOngoing = true,
        isOver14DayCap = true,
        recoveryHours = null,
        statusLabel = FlareEpisode.LABEL_FLARE_ONGOING,
      )
  }
}
