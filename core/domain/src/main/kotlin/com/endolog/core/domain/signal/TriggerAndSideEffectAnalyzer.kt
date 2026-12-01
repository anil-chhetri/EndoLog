package com.endolog.core.domain.signal

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Treatment
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Pure domain analyzer for T24:
 * - Trigger co-occurrence: confirmed tags logged in the 72h strictly before high-pain/flare onsets ('Often seen before flares')
 * - Side-effect burden ranking by frequency + persistence + severity since treatment start
 */
object TriggerAndSideEffectAnalyzer {

  fun analyzeTriggers(
    checkIns: List<CheckIn>,
    flares: List<FlareEpisode>,
    asOfDate: LocalDate,
    config: SignalEngineConfig,
  ): List<TriggerCoOccurrenceSignal> {
    val eligibleCheckIns =
      checkIns
        .filter { !it.date.isAfter(asOfDate) }
        .sortedBy { it.date }
    if (eligibleCheckIns.isEmpty()) return emptyList()

    val anchorTimestamps = collectFlareOnsetAnchors(eligibleCheckIns, flares, config)
    if (anchorTimestamps.isEmpty()) return emptyList()

    val taggedEntries =
      eligibleCheckIns
        .filter { it.confirmedTags.isNotEmpty() }
        .map { entry ->
          TaggedEntry(
            timestamp = BaselineAndFlareAnalyzer.effectiveTimestamp(entry),
            tags = entry.confirmedTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
          )
        }
    if (taggedEntries.isEmpty()) return emptyList()

    val lookbackHours = config.triggerLookbackHours.toLong()
    val preFlareMatchesByTag = linkedMapOf<String, MutableSet<Int>>()
    val occurrenceCountsByTag = linkedMapOf<String, Int>()
    val displayLabelByNormalized = linkedMapOf<String, String>()

    anchorTimestamps.forEachIndexed { flareIndex, anchorTs ->
      taggedEntries.forEach { tagged ->
        val hoursBefore = Duration.between(tagged.timestamp, anchorTs).toHours()
        // Strictly within (0, lookbackHours] before flare onset — tags on flare day or after flare are excluded.
        if (hoursBefore in 1L..lookbackHours) {
          tagged.tags.forEach { rawTag ->
            val key = rawTag.lowercase()
            displayLabelByNormalized.putIfAbsent(key, rawTag)
            preFlareMatchesByTag.getOrPut(key) { linkedSetOf() }.add(flareIndex)
            occurrenceCountsByTag[key] = (occurrenceCountsByTag[key] ?: 0) + 1
          }
        }
      }
    }

    val totalAnchors = anchorTimestamps.size
    return preFlareMatchesByTag
      .map { (key, flareIndices) ->
        val label = displayLabelByNormalized[key] ?: key
        val preFlareCount = flareIndices.size
        val occurrences = occurrenceCountsByTag[key] ?: preFlareCount
        TriggerCoOccurrenceSignal(
          tag = label,
          preFlareCount = preFlareCount,
          totalFlaresEvaluated = totalAnchors,
          occurrenceCount = occurrences,
          summaryText = "Often seen before flares · $preFlareCount of $totalAnchors flares (72h window)",
        )
      }
      .sortedWith(
        compareByDescending<TriggerCoOccurrenceSignal> { it.preFlareCount }
          .thenByDescending { it.occurrenceCount }
          .thenBy { it.tag.lowercase() },
      )
  }

  fun rankSideEffects(
    treatments: List<Treatment>,
    sideEffectEvents: List<SideEffectEvent>,
    asOfDate: LocalDate,
  ): List<SideEffectBurdenSignal> {
    if (treatments.isEmpty() || sideEffectEvents.isEmpty()) return emptyList()

    val treatmentsById = treatments.associateBy { it.id }
    val results = mutableListOf<SideEffectBurdenSignal>()

    val grouped =
      sideEffectEvents
        .filter { event ->
          val tx = treatmentsById[event.treatmentId] ?: return@filter false
          !event.date.isBefore(tx.startDate) && !event.date.isAfter(asOfDate)
        }
        .groupBy { it.treatmentId to it.sideEffectType }

    grouped.forEach { (key, events) ->
      val treatment = treatmentsById[key.first] ?: return@forEach
      val effectType = key.second
      val distinctDays = events.map { it.date }.distinct().size
      val firstDate = events.minOf { it.date }
      val lastDate = events.maxOf { it.date }
      val spanDays = (ChronoUnit.DAYS.between(firstDate, lastDate).toInt() + 1).coerceAtLeast(1)
      val avgSeverity = events.map { it.severity }.average()
      val maxSeverity = events.maxOf { it.severity }
      val count = events.size

      // Composite ranking weight: frequency (count * 10) + persistence (spanDays * 2) + avg severity
      val burdenScore = (count * 10.0) + (spanDays * 2.0) + avgSeverity
      val dayUnit = if (spanDays == 1) "day" else "days"
      val logUnit = if (count == 1) "log" else "logs"
      val summary =
        "$count $logUnit across $spanDays $dayUnit · avg severity ${BaselineAndFlareAnalyzer.formatOneDecimal(avgSeverity)}/5 (since ${treatment.startDate})"

      results +=
        SideEffectBurdenSignal(
          treatmentId = treatment.id,
          treatmentName = treatment.name,
          treatmentStartDate = treatment.startDate,
          sideEffectType = effectType,
          eventCount = count,
          distinctDays = distinctDays,
          persistenceSpanDays = spanDays,
          avgSeverity = avgSeverity,
          maxSeverity = maxSeverity,
          burdenScore = burdenScore,
          summaryText = summary,
        )
    }

    return results.sortedWith(
      compareByDescending<SideEffectBurdenSignal> { it.burdenScore }
        .thenByDescending { it.eventCount }
        .thenByDescending { it.persistenceSpanDays }
        .thenByDescending { it.avgSeverity }
        .thenBy { sideEffectDisplayLabel(it.sideEffectType) },
    )
  }

  private fun collectFlareOnsetAnchors(
    eligibleCheckIns: List<CheckIn>,
    flares: List<FlareEpisode>,
    config: SignalEngineConfig,
  ): List<LocalDateTime> {
    val anchors = flares.map { it.startTimestamp }.toMutableList()
    val flareDates = flares.map { it.startDate }.toMutableSet()

    // Also include isolated high-pain days (>= absolute threshold) not already covered by an active flare episode.
    var prevWasHighPain = false
    for (checkIn in eligibleCheckIns) {
      val pain = checkIn.overallPain
      val isHighPain = pain != null && pain >= config.flareAbsolutePainThreshold
      val coveredByFlare =
        flares.any { flare ->
          val end = flare.endDate ?: flare.startDate.plusDays(config.ongoingFlareCapDays.toLong())
          !checkIn.date.isBefore(flare.startDate) && !checkIn.date.isAfter(end)
        }
      if (isHighPain && !prevWasHighPain && !coveredByFlare && checkIn.date !in flareDates) {
        anchors += BaselineAndFlareAnalyzer.effectiveTimestamp(checkIn)
        flareDates += checkIn.date
      }
      prevWasHighPain = isHighPain
    }
    return anchors.sorted()
  }

  fun sideEffectDisplayLabel(type: SideEffectType): String =
    when (type) {
      SideEffectType.NAUSEA -> "Nausea"
      SideEffectType.HEADACHE -> "Headache"
      SideEffectType.MOOD_CHANGE -> "Mood change"
      SideEffectType.BLEEDING_SPOTTING -> "Bleeding / spotting"
      SideEffectType.WEIGHT_CHANGE -> "Weight change"
      SideEffectType.HOT_FLUSHES -> "Hot flushes"
      SideEffectType.FATIGUE -> "Fatigue"
      SideEffectType.LOCAL_IRRITATION -> "Local irritation"
    }

  private data class TaggedEntry(
    val timestamp: LocalDateTime,
    val tags: List<String>,
  )
}
