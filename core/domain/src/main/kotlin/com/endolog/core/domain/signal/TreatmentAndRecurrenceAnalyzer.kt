package com.endolog.core.domain.signal

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Pure domain analyzer for T23:
 * - Treatment response comparison: 30 days before vs days 30-90 after startDate
 * - Explicit sample sizes ('Based on X logged days') without hiding or skewing thin data
 * - Overlap detection ('Another treatment changed in this window — effects may overlap')
 * - Descriptive Recurrence Watch anchored on frozen pre-surgery baseline
 */
object TreatmentAndRecurrenceAnalyzer {

  fun analyzeTreatments(
    treatments: List<Treatment>,
    checkIns: List<CheckIn>,
    flares: List<FlareEpisode>,
    asOfDate: LocalDate,
    config: SignalEngineConfig,
  ): List<TreatmentComparisonSignal> {
    val eligibleCheckIns = checkIns.filter { !it.date.isAfter(asOfDate) }

    return treatments
      .sortedByDescending { it.startDate }
      .map { treatment ->
        val preStart = treatment.startDate.minusDays(config.treatmentPreWindowDays.toLong())
        val preEnd = treatment.startDate.minusDays(1)
        val postStart = treatment.startDate.plusDays(config.treatmentPostWindowStartDays.toLong())
        val rawPostEnd = treatment.startDate.plusDays(config.treatmentPostWindowEndDays.toLong())
        val effectivePostEnd =
          listOfNotNull(rawPostEnd, asOfDate, treatment.endDate).minOrNull() ?: asOfDate

        val preWindow =
          computeWindowMetrics(
            checkIns = eligibleCheckIns,
            flares = flares,
            windowStart = preStart,
            windowEnd = preEnd,
          )

        val isPostWindowStarted = !asOfDate.isBefore(postStart) && !effectivePostEnd.isBefore(postStart)
        val postWindow =
          if (isPostWindowStarted) {
            computeWindowMetrics(
              checkIns = eligibleCheckIns,
              flares = flares,
              windowStart = postStart,
              windowEnd = effectivePostEnd,
            )
          } else {
            TreatmentWindowMetrics(
              loggedDays = 0,
              avgPain = null,
              lostFunctionDays = 0,
              goodDays = 0,
              avgFlareRecoveryHours = null,
              sampleSizeLabel = formatSampleSize(0),
            )
          }

        val overlapEnd = minOf(rawPostEnd, asOfDate)
        val overlappingTreatments =
          treatments.filter { other ->
            if (other.id == treatment.id) return@filter false
            val startedInWindow =
              !other.startDate.isBefore(preStart) && !other.startDate.isAfter(overlapEnd)
            val endedInWindow =
              other.endDate != null &&
                !other.endDate.isBefore(preStart) &&
                !other.endDate.isAfter(overlapEnd)
            startedInWindow || endedInWindow
          }

        TreatmentComparisonSignal(
          treatmentId = treatment.id,
          treatmentName = treatment.name,
          dose = treatment.dose,
          startDate = treatment.startDate,
          endDate = treatment.endDate,
          isActive = treatment.isActive,
          preWindow = preWindow,
          postWindow = postWindow,
          postWindowStartDate = postStart,
          postWindowEndDate = rawPostEnd,
          isPostWindowStarted = isPostWindowStarted,
          hasOverlappingTreatmentChange = overlappingTreatments.isNotEmpty(),
          overlappingTreatmentNames = overlappingTreatments.map { it.name }.distinct(),
          overlapWarning =
            if (overlappingTreatments.isNotEmpty()) {
              TreatmentComparisonSignal.OVERLAP_WARNING_TEXT
            } else {
              null
            },
        )
      }
  }

  fun evaluateRecurrenceWatch(
    checkIns: List<CheckIn>,
    surgeries: List<Surgery>,
    flares: List<FlareEpisode>,
    asOfDate: LocalDate,
  ): RecurrenceWatchSignal {
    val eligibleCheckIns =
      checkIns
        .filter { !it.date.isAfter(asOfDate) }
        .sortedBy { it.date }
    val latestSurgery =
      surgeries
        .filter { !it.date.isAfter(asOfDate) }
        .maxByOrNull { it.date }

    val indicators = mutableListOf<RecurrenceIndicator>()

    // 1. Pain trending toward frozen pre-surgery baseline
    val preOpBaselinePain = latestSurgery?.baselinePain
    if (latestSurgery != null && preOpBaselinePain != null) {
      val postOpWithPain =
        eligibleCheckIns.filter { it.date.isAfter(latestSurgery.date) && it.overallPain != null }
      val recentWindowStart = asOfDate.minusDays(29)
      val recentPostOp = postOpWithPain.filter { !it.date.isBefore(recentWindowStart) }
      val earlierPostOp = postOpWithPain.filter { it.date.isBefore(recentWindowStart) }

      val comparisonRecent =
        if (recentPostOp.size >= 3) recentPostOp else postOpWithPain.takeLast(minOf(7, postOpWithPain.size))
      val comparisonEarlier =
        if (recentPostOp.size >= 3 && earlierPostOp.isNotEmpty()) {
          earlierPostOp
        } else if (postOpWithPain.size >= 6) {
          postOpWithPain.dropLast(comparisonRecent.size)
        } else {
          emptyList()
        }

      val recentAvg =
        if (comparisonRecent.isEmpty()) null else comparisonRecent.mapNotNull { it.overallPain }.average()
      val earlierAvg =
        if (comparisonEarlier.isEmpty()) null else comparisonEarlier.mapNotNull { it.overallPain }.average()

      val trendingTowardPreOp =
        recentAvg != null &&
          comparisonRecent.size >= 3 &&
          recentAvg >= (preOpBaselinePain - 1.0) &&
          (earlierAvg == null || recentAvg > earlierAvg + 0.5 || recentAvg >= preOpBaselinePain)

      val detail =
        when {
          comparisonRecent.size < 3 ->
            "Based on ${comparisonRecent.size} post-surgery logged days so far (pre-op baseline $preOpBaselinePain/10)."
          trendingTowardPreOp ->
            "Recent pain (avg ${BaselineAndFlareAnalyzer.formatOneDecimal(recentAvg)}/10 across ${comparisonRecent.size} logged days) is near your pre-surgery baseline ($preOpBaselinePain/10)."
          recentAvg != null ->
            "Recent pain (avg ${BaselineAndFlareAnalyzer.formatOneDecimal(recentAvg)}/10 across ${comparisonRecent.size} logged days) remains below your pre-surgery baseline ($preOpBaselinePain/10)."
          else ->
            "No post-surgery pain entries logged yet."
        }

      indicators +=
        RecurrenceIndicator(
          type = RecurrenceIndicatorType.PAIN_TRENDING_TO_PRE_SURGERY_BASELINE,
          isObserved = trendingTowardPreOp,
          title = "Pain vs pre-surgery baseline",
          detail = detail,
          sampleDays = comparisonRecent.size,
        )
    }

    // 2. Good-day ratio falling (recent 30 days vs prior 30 days, or vs frozen surgery good-day rate)
    val recent30Start = asOfDate.minusDays(29)
    val prior30Start = asOfDate.minusDays(59)
    val prior30End = asOfDate.minusDays(30)
    val recentGoodEntries =
      eligibleCheckIns.filter { !it.date.isBefore(recent30Start) && it.goodDay != null }
    val priorGoodEntries =
      eligibleCheckIns.filter {
        !it.date.isBefore(prior30Start) && !it.date.isAfter(prior30End) && it.goodDay != null
      }

    val recentGoodRatio =
      if (recentGoodEntries.isEmpty()) null
      else recentGoodEntries.count { it.goodDay == true }.toFloat() / recentGoodEntries.size.toFloat()
    val priorGoodRatio =
      if (priorGoodEntries.isEmpty()) null
      else priorGoodEntries.count { it.goodDay == true }.toFloat() / priorGoodEntries.size.toFloat()

    val goodDayFallingAgainstPrior =
      recentGoodRatio != null &&
        priorGoodRatio != null &&
        recentGoodEntries.size >= 3 &&
        priorGoodEntries.size >= 3 &&
        recentGoodRatio <= priorGoodRatio - 0.15f

    val baselineGoodRate = latestSurgery?.baselineGoodDayRate
    val goodDayFalling = goodDayFallingAgainstPrior

    val goodDayDetail =
      when {
        recentGoodEntries.size < 3 || priorGoodEntries.size < 3 ->
          "Based on ${recentGoodEntries.size} recent and ${priorGoodEntries.size} prior logged days."
        goodDayFalling -> {
          val priorPct = (priorGoodRatio * 100).roundToInt()
          val recentPct = (recentGoodRatio * 100).roundToInt()
          "Good days shifted from ${priorGoodEntries.count { it.goodDay == true }}/${priorGoodEntries.size} ($priorPct%) to ${recentGoodEntries.count { it.goodDay == true }}/${recentGoodEntries.size} ($recentPct%) logged days."
        }
        recentGoodRatio != null ->
          "Good days at ${recentGoodEntries.count { it.goodDay == true }}/${recentGoodEntries.size} logged days in the last 30 days${baselineGoodRate?.let { " (pre-surgery rate ${(it * 100).roundToInt()}%)" }.orEmpty()}."
        else -> "Not enough Good Day entries yet."
      }

    indicators +=
      RecurrenceIndicator(
        type = RecurrenceIndicatorType.GOOD_DAY_RATIO_FALLING,
        isObserved = goodDayFalling,
        title = "Good-day ratio trend",
        detail = goodDayDetail,
        sampleDays = recentGoodEntries.size + priorGoodEntries.size,
      )

    // 3. Flare recovery lengthening across resolved flares
    val resolvedFlares =
      flares
        .filter { !it.isOngoing && it.recoveryHours != null }
        .sortedBy { it.startDate }
    val recoveryLengthening =
      if (resolvedFlares.size >= 2) {
        val latestHours = resolvedFlares.last().recoveryHours ?: 0L
        val earlierAvgHours = resolvedFlares.dropLast(1).mapNotNull { it.recoveryHours }.average()
        latestHours >= earlierAvgHours + 24.0 && latestHours > earlierAvgHours * 1.25
      } else {
        false
      }

    val recoveryDetail =
      if (resolvedFlares.size >= 2) {
        val latestHours = resolvedFlares.last().recoveryHours ?: 0L
        val earlierAvgHours = resolvedFlares.dropLast(1).mapNotNull { it.recoveryHours }.average().roundToInt().toLong()
        if (recoveryLengthening) {
          "Latest resolved flare took ${BaselineAndFlareAnalyzer.formatRecoveryDuration(latestHours)}, longer than earlier average (${BaselineAndFlareAnalyzer.formatRecoveryDuration(earlierAvgHours)})."
        } else {
          "Latest resolved flare took ${BaselineAndFlareAnalyzer.formatRecoveryDuration(latestHours)} (earlier average ${BaselineAndFlareAnalyzer.formatRecoveryDuration(earlierAvgHours)})."
        }
      } else {
        "Needs at least 2 resolved flares to compare recovery length (${resolvedFlares.size} resolved so far)."
      }

    indicators +=
      RecurrenceIndicator(
        type = RecurrenceIndicatorType.RECOVERY_LENGTHENING,
        isObserved = recoveryLengthening,
        title = "Flare recovery length",
        detail = recoveryDetail,
        sampleDays = resolvedFlares.size,
      )

    // 4. Pain pattern shifting from cyclic to constant/all month
    val patternEntries = eligibleCheckIns.filter { it.painPattern != null }
    val recentPatterns = patternEntries.filter { !it.date.isBefore(recent30Start) }
    val earlierPatterns = patternEntries.filter { it.date.isBefore(recent30Start) }
    val effectiveRecentPatterns =
      if (recentPatterns.isNotEmpty()) recentPatterns else patternEntries.takeLast(patternEntries.size / 2)
    val effectiveEarlierPatterns =
      if (recentPatterns.isNotEmpty() && earlierPatterns.isNotEmpty()) {
        earlierPatterns
      } else {
        patternEntries.dropLast(effectiveRecentPatterns.size)
      }

    val earlierCyclicCount = effectiveEarlierPatterns.count { it.painPattern == PainPattern.CYCLIC }
    val recentConstantCount = effectiveRecentPatterns.count { it.painPattern == PainPattern.CONSTANT }
    val recentCyclicCount = effectiveRecentPatterns.count { it.painPattern == PainPattern.CYCLIC }

    val patternShifted =
      earlierCyclicCount >= 2 &&
        recentConstantCount >= 2 &&
        recentConstantCount > recentCyclicCount

    val patternDetail =
      when {
        patternEntries.isEmpty() -> "No pain pattern entries logged yet."
        patternShifted ->
          "Logged pain pattern shifted from cyclic earlier ($earlierCyclicCount logs) to constant recently ($recentConstantCount logs)."
        else ->
          "Based on ${patternEntries.size} logged pain pattern entries; no cyclic-to-constant shift observed."
      }

    indicators +=
      RecurrenceIndicator(
        type = RecurrenceIndicatorType.PATTERN_SHIFT_CYCLIC_TO_CONSTANT,
        isObserved = patternShifted,
        title = "Pain pattern shift",
        detail = patternDetail,
        sampleDays = patternEntries.size,
      )

    return RecurrenceWatchSignal(
      latestSurgeryDate = latestSurgery?.date,
      latestSurgeryProcedure = latestSurgery?.procedureName,
      preSurgeryBaselinePain = preOpBaselinePain,
      hasAnyObservedIndicator = indicators.any { it.isObserved },
      indicators = indicators,
    )
  }

  private fun computeWindowMetrics(
    checkIns: List<CheckIn>,
    flares: List<FlareEpisode>,
    windowStart: LocalDate,
    windowEnd: LocalDate,
  ): TreatmentWindowMetrics {
    if (windowEnd.isBefore(windowStart)) {
      return TreatmentWindowMetrics(
        loggedDays = 0,
        avgPain = null,
        lostFunctionDays = 0,
        goodDays = 0,
        avgFlareRecoveryHours = null,
        sampleSizeLabel = formatSampleSize(0),
      )
    }

    val rows = checkIns.filter { !it.date.isBefore(windowStart) && !it.date.isAfter(windowEnd) }
    val painScores = rows.mapNotNull { it.overallPain }
    val lostDays = rows.count { isLostFunctionImpact(it.functionImpact) }
    val goodDays = rows.count { it.goodDay == true }
    val windowRecoveryHours =
      flares
        .filter { !it.isOngoing && it.recoveryHours != null }
        .filter { !it.startDate.isBefore(windowStart) && !it.startDate.isAfter(windowEnd) }
        .mapNotNull { it.recoveryHours }

    return TreatmentWindowMetrics(
      loggedDays = rows.size,
      avgPain = if (painScores.isEmpty()) null else painScores.average(),
      lostFunctionDays = lostDays,
      goodDays = goodDays,
      avgFlareRecoveryHours =
        if (windowRecoveryHours.isEmpty()) null else windowRecoveryHours.average(),
      sampleSizeLabel = formatSampleSize(rows.size),
    )
  }

  internal fun isLostFunctionImpact(impact: FunctionImpact?): Boolean =
    impact == FunctionImpact.LIMITED_HOME ||
      impact == FunctionImpact.STAYED_HOME ||
      impact == FunctionImpact.BEDBOUND

  internal fun formatSampleSize(loggedDays: Int): String =
    "Based on $loggedDays logged days"
}
