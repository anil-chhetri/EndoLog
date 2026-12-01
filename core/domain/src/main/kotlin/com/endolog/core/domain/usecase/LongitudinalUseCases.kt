package com.endolog.core.domain.usecase

import com.endolog.core.domain.m4.AdherenceCalculator
import com.endolog.core.domain.m4.TimelineBuilder
import com.endolog.core.domain.m4.TimelineEntry
import com.endolog.core.domain.m4.TreatmentAdherenceSummary
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.Comorbidity
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.PhysioLog
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.model.TreatmentDoseEvent
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.repository.LongitudinalSaveResult
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

data class TreatmentWithAdherence(
  val treatment: Treatment,
  val adherence: TreatmentAdherenceSummary,
  val recentDoseEvents: List<TreatmentDoseEvent>,
  val sideEffects: List<SideEffectEvent>,
)

data class PreSurgeryBaselineSuggestion(
  val averagePain: Int?,
  val mostCommonFunctionImpact: FunctionImpact?,
  val goodDayRate: Float?,
  val sampleDays: Int,
)

class ObserveTreatmentsWithAdherenceUseCase(
  private val repository: LongitudinalRepository,
  private val clock: Clock,
) {
  operator fun invoke(): Flow<List<TreatmentWithAdherence>> =
    combine(
      repository.observeTreatments(),
      repository.observeAllTreatmentDoseEvents(),
      repository.observeAllSideEffectEvents(),
    ) { treatments, doseEvents, sideEffects ->
      val asOf = LocalDate.now(clock)
      treatments.map { treatment ->
        val tEvents = doseEvents.filter { it.treatmentId == treatment.id }
        val tEffects = sideEffects.filter { it.treatmentId == treatment.id }
        TreatmentWithAdherence(
          treatment = treatment,
          adherence = AdherenceCalculator.calculate(treatment, tEvents, asOf),
          recentDoseEvents = tEvents.sortedByDescending { it.date }.take(10),
          sideEffects = tEffects.sortedByDescending { it.date },
        )
      }
    }
}

class SaveTreatmentUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    existingId: String? = null,
    name: String,
    dose: String,
    regimen: RegimenType,
    cycleActiveDays: Int? = null,
    cycleGapDays: Int? = null,
    startDate: LocalDate,
    endDate: LocalDate? = null,
    changeReason: String? = null,
    isActive: Boolean = true,
  ): LongitudinalSaveResult<Treatment> =
    repository.saveTreatment(
      existingId = existingId,
      name = name,
      dose = dose,
      regimen = regimen,
      cycleActiveDays = cycleActiveDays,
      cycleGapDays = cycleGapDays,
      startDate = startDate,
      endDate = endDate,
      changeReason = changeReason,
      isActive = isActive,
    )
}

class LogTreatmentDoseUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    treatmentId: String,
    date: LocalDate,
    status: DoseEventStatus,
  ): TreatmentDoseEvent = repository.logTreatmentDoseEvent(treatmentId, date, status)
}

class LogSideEffectUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    treatmentId: String,
    sideEffectType: SideEffectType,
    severity: Int,
    date: LocalDate,
    note: String? = null,
  ): LongitudinalSaveResult<SideEffectEvent> =
    repository.logSideEffectEvent(treatmentId, sideEffectType, severity, date, note)
}

class DeleteSideEffectUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(eventId: String) = repository.deleteSideEffectEvent(eventId)
}

class ObserveMedicationDosesUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<MedicationDose>> = repository.observeMedicationDoses()
}

class LogMedicationDoseUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    drugName: String,
    doseText: String,
    takenAt: LocalDateTime,
    timing: MedicationTiming,
    reliefScore: Int? = null,
    reminderScheduled: Boolean = false,
  ): LongitudinalSaveResult<MedicationDose> =
    repository.addMedicationDose(
      drugName = drugName,
      doseText = doseText,
      takenAt = takenAt,
      timing = timing,
      reliefScore = reliefScore,
      reminderScheduled = reminderScheduled,
    )
}

class LogMedicationReliefUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    doseId: String,
    reliefScore: Int,
  ): LongitudinalSaveResult<MedicationDose> = repository.logMedicationRelief(doseId, reliefScore)
}

class SetMedicationReminderScheduledUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    doseId: String,
    scheduled: Boolean,
  ) = repository.updateMedicationReminderScheduled(doseId, scheduled)
}

class DeleteMedicationDoseUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(doseId: String) = repository.deleteMedicationDose(doseId)
}

class ObserveSurgeriesUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<Surgery>> = repository.observeSurgeries()
}

class ComputePreSurgeryBaselineSuggestionUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(surgeryDate: LocalDate): PreSurgeryBaselineSuggestion {
    val windowStart = surgeryDate.minusDays(30)
    val priorCheckIns =
      repository.observeAllCheckIns().first().filter {
        !it.date.isBefore(windowStart) && it.date.isBefore(surgeryDate)
      }
    if (priorCheckIns.isEmpty()) {
      return PreSurgeryBaselineSuggestion(
        averagePain = null,
        mostCommonFunctionImpact = null,
        goodDayRate = null,
        sampleDays = 0,
      )
    }
    val painScores = priorCheckIns.mapNotNull { it.overallPain }
    val avgPain =
      if (painScores.isEmpty()) null else kotlin.math.round(painScores.average()).toInt().coerceIn(0, 10)
    val mostCommonImpact =
      priorCheckIns.mapNotNull { it.functionImpact }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
    val goodDayEntries = priorCheckIns.mapNotNull { it.goodDay }
    val goodRate =
      if (goodDayEntries.isEmpty()) {
        null
      } else {
        goodDayEntries.count { it }.toFloat() / goodDayEntries.size.toFloat()
      }
    return PreSurgeryBaselineSuggestion(
      averagePain = avgPain,
      mostCommonFunctionImpact = mostCommonImpact,
      goodDayRate = goodRate,
      sampleDays = priorCheckIns.size,
    )
  }
}

class SaveSurgeryUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    existingId: String? = null,
    date: LocalDate,
    procedureName: String,
    findings: String? = null,
    lesionLocations: List<String> = emptyList(),
    cystRemoval: Boolean = false,
    adhesions: Boolean = false,
    recoveryNotes: String? = null,
    baselinePain: Int? = null,
    baselineFunctionImpact: FunctionImpact? = null,
    baselineGoodDayRate: Float? = null,
  ): LongitudinalSaveResult<Surgery> =
    repository.saveSurgery(
      existingId = existingId,
      date = date,
      procedureName = procedureName,
      findings = findings,
      lesionLocations = lesionLocations,
      cystRemoval = cystRemoval,
      adhesions = adhesions,
      recoveryNotes = recoveryNotes,
      baselinePain = baselinePain,
      baselineFunctionImpact = baselineFunctionImpact,
      baselineGoodDayRate = baselineGoodDayRate,
    )
}

class DeleteSurgeryUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(surgeryId: String) = repository.deleteSurgery(surgeryId)
}

class ObserveScanReviewsUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<ScanReview>> = repository.observeScanReviews()
}

class SaveScanReviewUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    existingId: String? = null,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int? = null,
    findingsNotes: String? = null,
    nextReviewDate: LocalDate? = null,
    escalationPlan: String? = null,
  ): LongitudinalSaveResult<ScanReview> =
    repository.saveScanReview(
      existingId = existingId,
      date = date,
      reviewType = reviewType,
      cystSizeMm = cystSizeMm,
      findingsNotes = findingsNotes,
      nextReviewDate = nextReviewDate,
      escalationPlan = escalationPlan,
    )
}

class DeleteScanReviewUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(scanReviewId: String) = repository.deleteScanReview(scanReviewId)
}

class ObserveCareTeamUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<CareTeamMember>> = repository.observeCareTeamMembers()
}

class SaveCareTeamMemberUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    existingId: String? = null,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate? = null,
    notes: String? = null,
  ): LongitudinalSaveResult<CareTeamMember> =
    repository.saveCareTeamMember(
      existingId = existingId,
      role = role,
      clinicianOrClinicName = clinicianOrClinicName,
      lastContactDate = lastContactDate,
      notes = notes,
    )
}

class DeleteCareTeamMemberUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(memberId: String) = repository.deleteCareTeamMember(memberId)
}

class ObservePhysioLogsUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<PhysioLog>> = repository.observePhysioLogs()
}

class SavePhysioLogUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    existingId: String? = null,
    date: LocalDate,
    tightnessLevel: Int? = null,
    painWithExam: Int? = null,
    exercisesDone: Boolean,
    response: PhysioResponse? = null,
    notes: String? = null,
  ): LongitudinalSaveResult<PhysioLog> =
    repository.savePhysioLog(
      existingId = existingId,
      date = date,
      tightnessLevel = tightnessLevel,
      painWithExam = painWithExam,
      exercisesDone = exercisesDone,
      response = response,
      notes = notes,
    )
}

class DeletePhysioLogUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(logId: String) = repository.deletePhysioLog(logId)
}

class ObserveComorbiditiesByDateUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(date: LocalDate): Flow<List<Comorbidity>> =
    repository.observeComorbiditiesByDate(date)
}

class ToggleComorbidityFlareUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    date: LocalDate,
    conditionType: ComorbidityType,
    isFlaring: Boolean,
    severity: Int? = null,
    note: String? = null,
  ): Comorbidity = repository.upsertComorbidity(date, conditionType, isFlaring, severity, note)
}

class ObserveLifeEventsUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<LifeEvent>> = repository.observeLifeEvents()
}

class SaveLifeEventUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String? = null,
  ): LongitudinalSaveResult<LifeEvent> =
    repository.saveLifeEvent(date = date, title = title, eventType = eventType, note = note)
}

class DeleteLifeEventUseCase(
  private val repository: LongitudinalRepository,
) {
  suspend operator fun invoke(eventId: String) = repository.deleteLifeEvent(eventId)
}

class ObserveTimelineUseCase(
  private val repository: LongitudinalRepository,
) {
  operator fun invoke(): Flow<List<TimelineEntry>> {
    val firstBatch =
      combine(
        repository.observeAllCheckIns(),
        repository.observeTreatments(),
        repository.observeMedicationDoses(),
        repository.observeSurgeries(),
      ) { checkIns, treatments, meds, surgeries ->
        TimelineFirstBatch(checkIns, treatments, meds, surgeries)
      }
    val secondBatch =
      combine(
        repository.observeScanReviews(),
        repository.observePhysioLogs(),
        repository.observeAllComorbidities(),
        repository.observeLifeEvents(),
      ) { scans, physio, comorbidities, lifeEvents ->
        TimelineSecondBatch(scans, physio, comorbidities, lifeEvents)
      }
    return combine(firstBatch, secondBatch) { first, second ->
      TimelineBuilder.build(
        checkIns = first.checkIns,
        treatments = first.treatments,
        medicationDoses = first.meds,
        surgeries = first.surgeries,
        scanReviews = second.scans,
        physioLogs = second.physio,
        comorbidities = second.comorbidities,
        lifeEvents = second.lifeEvents,
      )
    }
  }

  private data class TimelineFirstBatch(
    val checkIns: List<com.endolog.core.domain.model.CheckIn>,
    val treatments: List<Treatment>,
    val meds: List<MedicationDose>,
    val surgeries: List<Surgery>,
  )

  private data class TimelineSecondBatch(
    val scans: List<ScanReview>,
    val physio: List<PhysioLog>,
    val comorbidities: List<Comorbidity>,
    val lifeEvents: List<LifeEvent>,
  )
}
