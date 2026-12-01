package com.endolog.core.domain.export

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.m4.AdherenceCalculator
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.model.TreatmentDoseEvent
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.signal.BaselineAndFlareAnalyzer
import com.endolog.core.domain.signal.BaselineSignal
import com.endolog.core.domain.signal.FlareEpisode
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.signal.TriggerAndSideEffectAnalyzer
import com.endolog.core.domain.state.StateResolver
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

/**
 * M6 T26 RedactionEngine — single source of truth for export redaction and snapshot freezing.
 * Fail-closed: excludes redacted fields from content, PDF metadata, and neutral filenames.
 */
class RedactionEngine(
  private val stateResolver: StateResolver,
  private val signalEngine: SignalEngine,
  private val signalEngineConfig: SignalEngineConfig = SignalEngineConfig(),
) {

  fun buildSnapshot(
    profile: Profile?,
    activeTopQuestion: TopQuestion?,
    checkIns: List<CheckIn>,
    voiceNotes: List<VoiceNote>,
    treatments: List<Treatment>,
    doseEvents: List<TreatmentDoseEvent>,
    sideEffectEvents: List<SideEffectEvent>,
    medicationDoses: List<MedicationDose>,
    surgeries: List<Surgery>,
    scanReviews: List<ScanReview>,
    careTeamMembers: List<CareTeamMember>,
    lifeEvents: List<LifeEvent>,
    rangePreset: ExportDateRangePreset,
    redaction: RedactionConfig,
    clock: Clock,
  ): ExportSnapshot {
    val endDate = LocalDate.now(clock)
    val generatedAt = LocalDateTime.now(clock)

    val allDates =
      (checkIns.map { it.date } +
        treatments.map { it.startDate } +
        medicationDoses.map { it.date } +
        surgeries.map { it.date } +
        scanReviews.map { it.date } +
        if (redaction.includeLifeEvents) lifeEvents.map { it.date } else emptyList())
        .filter { !it.isAfter(endDate) }

    val startDate =
      when (val windowDays = rangePreset.windowDays) {
        null -> allDates.minOrNull() ?: endDate.minusDays(89)
        else -> endDate.minusDays((windowDays - 1L).coerceAtLeast(0L))
      }

    val showBleedingTracking = profile?.let { stateResolver.resolve(it).showBleedingTracking } ?: true
    val insights =
      signalEngine.evaluate(
        checkIns = checkIns,
        treatments = treatments,
        sideEffectEvents = sideEffectEvents,
        surgeries = surgeries,
        clock = clock,
        config = signalEngineConfig,
      )

    val checkInsInRange =
      checkIns
        .filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        .sortedBy { it.date }

    val flaresInRange =
      insights.flares.filter { flare ->
        val flareEnd = flare.endDate ?: endDate
        !flareEnd.isBefore(startDate) && !flare.startDate.isAfter(endDate)
      }

    val flareDates =
      flaresInRange
        .flatMap { flare ->
          val effectiveEnd = (flare.endDate ?: endDate).let { if (it.isAfter(endDate)) endDate else it }
          val effectiveStart = if (flare.startDate.isBefore(startDate)) startDate else flare.startDate
          generateSequence(effectiveStart) { d ->
            val next = d.plusDays(1)
            if (next.isAfter(effectiveEnd)) null else next
          }.toList()
        }
        .toSet()

    val redactedCheckIns =
      checkInsInRange.map { checkIn ->
        val safeBleeding =
          when {
            !showBleedingTracking -> null
            !redaction.includeSexualPain && checkIn.bleeding == BleedingLevel.AFTER_SEX -> null
            else -> checkIn.bleeding
          }
        RedactedDailyCheckIn(
          date = checkIn.date,
          overallPain = checkIn.overallPain,
          bleedingLevel = safeBleeding,
          isGoodDay = checkIn.goodDay,
          isFlareDay = checkIn.date in flareDates,
          functionImpact = checkIn.functionImpact,
        )
      }

    val symptomSnapshot =
      buildSymptomImpactSnapshot(
        checkInsInRange = checkInsInRange,
        flaresInRange = flaresInRange,
        baseline = insights.baseline,
        redaction = redaction,
        showBleeding = showBleedingTracking,
      )

    val redactedCareTeam =
      careTeamMembers
        .filter { member ->
          redaction.includeFertility || member.role != CareTeamRole.FERTILITY_TEAM
        }
        .map { member ->
          RedactedCareTeamMember(
            roleLabel = careTeamRoleLabel(member.role),
            clinicianOrClinicName = member.clinicianOrClinicName,
            lastContactDate = member.lastContactDate,
          )
        }

    val fertilityLabel =
      if (redaction.includeFertility && profile != null) {
        fertilityStatusLabel(profile.fertilityStatus)
      } else {
        null
      }

    val topGoals =
      if (redaction.includeFertility) {
        profile?.topGoals.orEmpty()
      } else {
        profile?.topGoals.orEmpty().filterNot { goal -> isFertilityText(goal) }
      }

    val redactedTreatments =
      treatments
        .filter { !it.startDate.isAfter(endDate) }
        .sortedWith(compareByDescending<Treatment> { it.isActive }.thenByDescending { it.startDate })
        .map { treatment ->
          val adherence = AdherenceCalculator.calculate(treatment, doseEvents, endDate)
          RedactedTreatmentSummary(
            name = treatment.name,
            dose = treatment.dose,
            regimenLabel = regimenLabel(treatment.regimen),
            startDate = treatment.startDate,
            endDate = treatment.endDate,
            isActive = treatment.isActive,
            adherenceText = adherence.summaryText,
          )
        }

    val redactedSideEffects =
      insights.sideEffectBurdens
        .filter { burden ->
          redaction.includeMoodAndAnxiety || burden.sideEffectType != SideEffectType.MOOD_CHANGE
        }
        .take(5)
        .map { burden ->
          RedactedSideEffectSummary(
            sideEffectLabel = TriggerAndSideEffectAnalyzer.sideEffectDisplayLabel(burden.sideEffectType),
            treatmentName = burden.treatmentName,
            summaryText = burden.summaryText,
          )
        }

    val medsInRange =
      medicationDoses
        .filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        .sortedBy { it.takenAt }
    val reliefScores = medsInRange.mapNotNull { it.reliefScore }
    val avgRelief = if (reliefScores.isEmpty()) null else reliefScores.average()
    val distinctDrugs = medsInRange.map { it.drugName.trim() }.filter { it.isNotEmpty() }.distinct()
    val medFreqLabel =
      if (medsInRange.isEmpty()) {
        "0 rescue doses in period"
      } else {
        val reliefPart =
          avgRelief?.let { " · avg relief ${BaselineAndFlareAnalyzer.formatOneDecimal(it)}/10" } ?: ""
        "${medsInRange.size} doses in period$reliefPart"
      }
    val rescueSummary =
      RescueMedicationExportSummary(
        totalDoses = medsInRange.size,
        distinctDrugs = distinctDrugs,
        dosesWithReliefCount = reliefScores.size,
        avgReliefScore = avgRelief,
        frequencyLabel = medFreqLabel,
      )

    val timelineMarkers =
      buildTimelineMarkers(
        startDate = startDate,
        endDate = endDate,
        flares = flaresInRange,
        treatments = treatments,
        medicationDoses = medsInRange,
        surgeries = surgeries,
        scanReviews = scanReviews,
        lifeEvents = if (redaction.includeLifeEvents) lifeEvents else emptyList(),
        redaction = redaction,
      )

    val includedNotes =
      if (!redaction.includeFreeTextAndVoice) {
        emptyList()
      } else {
        buildIncludedNotes(
          checkInsInRange = checkInsInRange,
          voiceNotes = voiceNotes,
          startDate = startDate,
          endDate = endDate,
        )
      }

    val summaryFile = sanitizeNeutralFilename("EndoLog_${endDate}_Summary.pdf")
    val timelineFile = sanitizeNeutralFilename("EndoLog_${endDate}_Timeline.pdf")

    return ExportSnapshot(
      snapshotId = UUID.randomUUID().toString(),
      rangePreset = rangePreset,
      startDate = startDate,
      endDate = endDate,
      generatedAt = generatedAt,
      redaction = redaction,
      topQuestionText = activeTopQuestion?.questionText?.trim()?.takeIf { it.isNotEmpty() },
      topGoals = topGoals,
      careTeam = redactedCareTeam,
      fertilityStatusLabel = fertilityLabel,
      showBleedingTrack = showBleedingTracking,
      symptomSnapshot = symptomSnapshot,
      treatments = redactedTreatments,
      topSideEffects = redactedSideEffects,
      rescueMedSummary = rescueSummary,
      dailyCheckIns = redactedCheckIns,
      timelineMarkers = timelineMarkers,
      includedNotes = includedNotes,
      metadata = neutralMetadata(),
      summaryFilename = summaryFile,
      timelineFilename = timelineFile,
    )
  }

  private fun buildSymptomImpactSnapshot(
    checkInsInRange: List<CheckIn>,
    flaresInRange: List<FlareEpisode>,
    baseline: BaselineSignal,
    redaction: RedactionConfig,
    showBleeding: Boolean,
  ): SymptomImpactSnapshot {
    val painScores = checkInsInRange.mapNotNull { it.overallPain }
    val worstDaysCount =
      checkInsInRange.count { ci ->
        (ci.overallPain ?: 0) >= 7 ||
          ci.functionImpact == FunctionImpact.STAYED_HOME ||
          ci.functionImpact == FunctionImpact.BEDBOUND
      }
    val goodDaysCount = checkInsInRange.count { it.goodDay == true }
    val lostFunctionDaysCount =
      checkInsInRange.count { ci ->
        ci.functionImpact == FunctionImpact.LIMITED_HOME ||
          ci.functionImpact == FunctionImpact.STAYED_HOME ||
          ci.functionImpact == FunctionImpact.BEDBOUND
      }

    val symptomCounts = linkedMapOf<String, Int>()
    fun bump(label: String) {
      symptomCounts[label] = (symptomCounts[label] ?: 0) + 1
    }

    checkInsInRange.forEach { ci ->
      if ((ci.overallPain ?: 0) >= 5) {
        bump("Pelvic / overall pain (>=5)")
      }
      if ((ci.fatigue ?: 0) >= 5) {
        bump("Fatigue (>=5)")
      }
      if (ci.brainFog == true) {
        bump("Brain fog")
      }
      if (showBleeding && ci.bleeding != null && ci.bleeding != BleedingLevel.NONE && ci.bleeding != BleedingLevel.NOT_APPLICABLE) {
        if (redaction.includeSexualPain || ci.bleeding != BleedingLevel.AFTER_SEX) {
          bump("Bleeding (${bleedingLabel(ci.bleeding)})")
        }
      }
      ci.giSymptoms.forEach { bump(it) }
      ci.bladderSymptoms.forEach { bump(it) }
      ci.confirmedTags.forEach { tag ->
        val allowed =
          (redaction.includeSexualPain || !isSexualPainText(tag)) &&
            (redaction.includeMoodAndAnxiety || !isMoodAnxietyText(tag)) &&
            (redaction.includeFertility || !isFertilityText(tag))
        if (allowed) {
          bump(tag)
        }
      }
      if (redaction.includeSexualPain && (ci.sexualPain ?: 0) > 0) {
        bump("Sexual pain")
      }
    }

    val topSymptoms =
      symptomCounts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(3)
        .map { SymptomFrequency(label = it.key, count = it.value) }

    val baselineText =
      when (baseline) {
        is BaselineSignal.Available ->
          "${BaselineAndFlareAnalyzer.formatOneDecimal(baseline.averagePain)}/10 (${baseline.goodDaysCount} good days / ${baseline.windowDays}d)"
        is BaselineSignal.NotEnoughGoodDays -> baseline.message
      }

    val resolvedHours = flaresInRange.mapNotNull { if (!it.isOngoing) it.recoveryHours else null }
    val avgRecoveryText =
      if (resolvedHours.isEmpty()) {
        if (flaresInRange.any { it.isOngoing }) "Ongoing flare(s)" else "No resolved flares in range"
      } else {
        BaselineAndFlareAnalyzer.formatRecoveryDuration(resolvedHours.average().toLong())
      }

    val moodAnxietySummary =
      if (!redaction.includeMoodAndAnxiety) {
        null
      } else {
        val moods = checkInsInRange.mapNotNull { it.mood }
        val anxieties = checkInsInRange.mapNotNull { it.anxiety }
        if (moods.isEmpty() && anxieties.isEmpty()) {
          "Mood / anxiety: none logged in range"
        } else {
          val parts = mutableListOf<String>()
          if (moods.isNotEmpty()) {
            parts += "Mood avg ${BaselineAndFlareAnalyzer.formatOneDecimal(moods.average())}/10 (${moods.size} logs)"
          }
          if (anxieties.isNotEmpty()) {
            parts += "Anxiety avg ${BaselineAndFlareAnalyzer.formatOneDecimal(anxieties.average())}/10 (${anxieties.size} logs)"
          }
          parts.joinToString(" · ")
        }
      }

    val sexualPainSummary =
      if (!redaction.includeSexualPain) {
        null
      } else {
        val scores = checkInsInRange.mapNotNull { it.sexualPain }
        if (scores.isEmpty()) {
          "Sexual pain: none logged in range"
        } else {
          "Sexual pain: ${scores.size} logs · avg ${BaselineAndFlareAnalyzer.formatOneDecimal(scores.average())}/10 (max ${scores.max()}/10)"
        }
      }

    return SymptomImpactSnapshot(
      totalLoggedDays = checkInsInRange.size,
      worstDaysCount = worstDaysCount,
      goodDaysCount = goodDaysCount,
      lostFunctionDaysCount = lostFunctionDaysCount,
      topSymptoms = topSymptoms,
      baselinePainText = baselineText,
      avgFlareRecoveryText = avgRecoveryText,
      flareCount = flaresInRange.size,
      ongoingFlareCount = flaresInRange.count { it.isOngoing },
      worstPainInPeriod = painScores.maxOrNull(),
      avgPainInPeriod = if (painScores.isEmpty()) null else painScores.average(),
      moodAnxietySummary = moodAnxietySummary,
      sexualPainSummary = sexualPainSummary,
    )
  }

  private fun buildTimelineMarkers(
    startDate: LocalDate,
    endDate: LocalDate,
    flares: List<FlareEpisode>,
    treatments: List<Treatment>,
    medicationDoses: List<MedicationDose>,
    surgeries: List<Surgery>,
    scanReviews: List<ScanReview>,
    lifeEvents: List<LifeEvent>,
    redaction: RedactionConfig,
  ): List<RedactedTimelineMarker> {
    val markers = mutableListOf<RedactedTimelineMarker>()

    flares.forEach { flare ->
      if (!flare.startDate.isBefore(startDate) && !flare.startDate.isAfter(endDate)) {
        markers +=
          RedactedTimelineMarker(
            date = flare.startDate,
            type = ExportTimelineMarkerType.FLARE_START,
            label = "Flare started (peak ${flare.peakPain}/10)",
            detail = flare.statusLabel,
          )
      }
    }

    treatments.forEach { tx ->
      if (!tx.startDate.isBefore(startDate) && !tx.startDate.isAfter(endDate)) {
        markers +=
          RedactedTimelineMarker(
            date = tx.startDate,
            type = ExportTimelineMarkerType.TREATMENT_CHANGE,
            label = "Started ${tx.name} (${tx.dose})",
            detail = regimenLabel(tx.regimen),
          )
      }
      val stopped = tx.endDate
      if (stopped != null && !stopped.isBefore(startDate) && !stopped.isAfter(endDate)) {
        markers +=
          RedactedTimelineMarker(
            date = stopped,
            type = ExportTimelineMarkerType.TREATMENT_CHANGE,
            label = "Stopped ${tx.name}",
            detail = if (redaction.includeFreeTextAndVoice) tx.changeReason else null,
          )
      }
    }

    medicationDoses.forEach { dose ->
      val relief = dose.reliefScore?.let { "relief $it/10" } ?: "relief not logged"
      markers +=
        RedactedTimelineMarker(
          date = dose.date,
          type = ExportTimelineMarkerType.RESCUE_MED,
          label = "Rescue: ${dose.drugName} (${dose.doseText})",
          detail = relief,
        )
    }

    surgeries.forEach { surgery ->
      if (!surgery.date.isBefore(startDate) && !surgery.date.isAfter(endDate)) {
        markers +=
          RedactedTimelineMarker(
            date = surgery.date,
            type = ExportTimelineMarkerType.SURGERY,
            label = "Surgery: ${surgery.procedureName}",
            detail =
              if (redaction.includeFreeTextAndVoice) {
                surgery.findings?.takeIf { it.isNotBlank() }
              } else {
                surgery.baselinePain?.let { "Pre-op baseline pain $it/10" }
              },
          )
      }
    }

    scanReviews.forEach { scan ->
      if (!scan.date.isBefore(startDate) && !scan.date.isAfter(endDate)) {
        val typeLabel =
          when (scan.reviewType) {
            ScanReviewType.ULTRASOUND -> "Ultrasound"
            ScanReviewType.MRI -> "MRI"
            ScanReviewType.CLINICAL_REVIEW -> "Clinical Review"
          }
        markers +=
          RedactedTimelineMarker(
            date = scan.date,
            type = ExportTimelineMarkerType.SCAN_REVIEW,
            label = typeLabel,
            detail = scan.cystSizeMm?.let { "Cyst ${it}mm" },
          )
      }
    }

    if (redaction.includeLifeEvents) {
      lifeEvents.forEach { event ->
        if (!event.date.isBefore(startDate) && !event.date.isAfter(endDate)) {
          markers +=
            RedactedTimelineMarker(
              date = event.date,
              type = ExportTimelineMarkerType.LIFE_EVENT,
              label = "Life event: ${event.title}",
              detail = if (redaction.includeFreeTextAndVoice) event.note else null,
            )
        }
      }
    }

    return markers.sortedWith(compareBy<RedactedTimelineMarker> { it.date }.thenBy { it.type.ordinal })
  }

  private fun buildIncludedNotes(
    checkInsInRange: List<CheckIn>,
    voiceNotes: List<VoiceNote>,
    startDate: LocalDate,
    endDate: LocalDate,
  ): List<RedactedNoteEntry> {
    val entries = mutableListOf<RedactedNoteEntry>()
    checkInsInRange.forEach { ci ->
      val note = ci.freeTextNote?.trim()
      if (!note.isNullOrEmpty()) {
        entries += RedactedNoteEntry(date = ci.date, sourceLabel = "Note", text = note)
      }
    }
    voiceNotes
      .filter {
        it.transcriptStatus == TranscriptStatus.DONE &&
          !it.transcript.isNullOrBlank() &&
          !it.date.isBefore(startDate) &&
          !it.date.isAfter(endDate)
      }
      .forEach { vn ->
        entries +=
          RedactedNoteEntry(
            date = vn.date,
            sourceLabel = "Voice transcript",
            text = vn.transcript.orEmpty().trim(),
          )
      }
    return entries.sortedByDescending { it.date }
  }

  companion object {
    /**
     * Neutral PDF metadata stripped of PII, author identity, and redacted category names.
     */
    fun neutralMetadata(): ExportPdfMetadata =
      ExportPdfMetadata(
        title = "EndoLog Clinician Report",
        author = null,
        subject = null,
        keywords = emptyList(),
      )

    /**
     * Neutral filename policy (Security Guide §4): never includes user name, DOB, or clinical details.
     */
    fun sanitizeNeutralFilename(rawName: String): String {
      val clean = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
      return if (clean.endsWith(".pdf", ignoreCase = true)) clean else "$clean.pdf"
    }

    private fun isSexualPainText(text: String): Boolean {
      val lower = text.lowercase()
      return lower.contains("sexual") ||
        lower.contains("intimacy") ||
        lower.contains("intercourse") ||
        lower.contains("dyspareunia")
    }

    private fun isMoodAnxietyText(text: String): Boolean {
      val lower = text.lowercase()
      return lower.contains("mood") ||
        lower.contains("anxiety") ||
        lower.contains("anxious") ||
        lower.contains("depression")
    }

    private fun isFertilityText(text: String): Boolean {
      val lower = text.lowercase()
      return lower.contains("fertil") ||
        lower.contains("conception") ||
        lower.contains("pregnant") ||
        lower.contains("ivf") ||
        lower.contains("ttc")
    }

    private fun careTeamRoleLabel(role: CareTeamRole): String =
      when (role) {
        CareTeamRole.GP -> "GP"
        CareTeamRole.GYNAECOLOGIST -> "Gynaecologist"
        CareTeamRole.SPECIALIST_CENTRE -> "Specialist Centre"
        CareTeamRole.PAIN_CLINIC -> "Pain Clinic"
        CareTeamRole.PHYSIO -> "Pelvic Physio"
        CareTeamRole.FERTILITY_TEAM -> "Fertility Team"
        CareTeamRole.OTHER -> "Care Team"
      }

    private fun fertilityStatusLabel(status: FertilityStatus): String =
      when (status) {
        FertilityStatus.NOT_APPLICABLE -> "Not applicable"
        FertilityStatus.PREVENTING -> "Preventing pregnancy"
        FertilityStatus.ACTIVELY_TRYING -> "Actively trying"
        FertilityStatus.PAUSING_SUPPRESSION_TO_TRY -> "Pausing suppression to try"
        FertilityStatus.FERTILITY_TREATMENT -> "Fertility treatment"
        FertilityStatus.UNDECIDED -> "Undecided"
      }

    private fun regimenLabel(regimen: RegimenType): String =
      when (regimen) {
        RegimenType.CONTINUOUS -> "Continuous"
        RegimenType.CYCLIC -> "Cyclic"
        RegimenType.PRN -> "PRN"
      }

    private fun bleedingLabel(level: BleedingLevel): String =
      when (level) {
        BleedingLevel.NONE -> "None"
        BleedingLevel.SPOTTING -> "Spotting"
        BleedingLevel.LIGHT -> "Light"
        BleedingLevel.MODERATE -> "Moderate"
        BleedingLevel.HEAVY -> "Heavy"
        BleedingLevel.CLOTS -> "Clots"
        BleedingLevel.AFTER_SEX -> "After sex"
        BleedingLevel.NOT_APPLICABLE -> "N/A"
      }
  }
}
