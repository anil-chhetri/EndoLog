package com.example

import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckIn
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
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLongitudinalRepository(
  private val clock: Clock,
) : LongitudinalRepository {
  val checkInsState = MutableStateFlow<List<CheckIn>>(emptyList())
  val treatmentsState = MutableStateFlow<List<Treatment>>(emptyList())
  val treatmentDoseEventsState = MutableStateFlow<List<TreatmentDoseEvent>>(emptyList())
  val sideEffectEventsState = MutableStateFlow<List<SideEffectEvent>>(emptyList())
  val medicationDosesState = MutableStateFlow<List<MedicationDose>>(emptyList())
  val surgeriesState = MutableStateFlow<List<Surgery>>(emptyList())
  val scanReviewsState = MutableStateFlow<List<ScanReview>>(emptyList())
  val careTeamState = MutableStateFlow<List<CareTeamMember>>(emptyList())
  val physioLogsState = MutableStateFlow<List<PhysioLog>>(emptyList())
  val comorbiditiesState = MutableStateFlow<List<Comorbidity>>(emptyList())
  val lifeEventsState = MutableStateFlow<List<LifeEvent>>(emptyList())

  override fun observeAllCheckIns(): Flow<List<CheckIn>> = checkInsState
  override fun observeTreatments(): Flow<List<Treatment>> = treatmentsState
  override fun observeAllTreatmentDoseEvents(): Flow<List<TreatmentDoseEvent>> = treatmentDoseEventsState
  override fun observeAllSideEffectEvents(): Flow<List<SideEffectEvent>> = sideEffectEventsState

  override suspend fun saveTreatment(
    existingId: String?,
    name: String,
    dose: String,
    regimen: RegimenType,
    cycleActiveDays: Int?,
    cycleGapDays: Int?,
    startDate: LocalDate,
    endDate: LocalDate?,
    changeReason: String?,
    isActive: Boolean,
  ): LongitudinalSaveResult<Treatment> {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return LongitudinalSaveResult.ValidationError("Please enter a treatment name.")
    val cleanReason = changeReason?.trim()?.ifBlank { null }
    val existing = existingId?.let { id -> treatmentsState.value.firstOrNull { it.id == id } }
    if (existing != null && cleanReason == null) {
      return LongitudinalSaveResult.ValidationError("Please enter a reason when changing or stopping a treatment.")
    }
    val now = LocalDateTime.now(clock)
    val item =
      Treatment(
        id = existing?.id ?: UUID.randomUUID().toString(),
        name = cleanName,
        dose = dose.trim(),
        regimen = regimen,
        cycleActiveDays = cycleActiveDays,
        cycleGapDays = cycleGapDays,
        startDate = startDate,
        endDate = endDate,
        changeReason = cleanReason ?: existing?.changeReason,
        isActive = isActive,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    treatmentsState.value = treatmentsState.value.filterNot { it.id == item.id } + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun logTreatmentDoseEvent(
    treatmentId: String,
    date: LocalDate,
    status: DoseEventStatus,
  ): TreatmentDoseEvent {
    val item =
      TreatmentDoseEvent(
        id = UUID.randomUUID().toString(),
        treatmentId = treatmentId,
        date = date,
        status = status,
        recordedAt = LocalDateTime.now(clock),
      )
    treatmentDoseEventsState.value = treatmentDoseEventsState.value + item
    return item
  }

  override suspend fun deleteTreatmentDoseEvent(eventId: String) {
    treatmentDoseEventsState.value = treatmentDoseEventsState.value.filterNot { it.id == eventId }
  }

  override suspend fun logSideEffectEvent(
    treatmentId: String,
    sideEffectType: SideEffectType,
    severity: Int,
    date: LocalDate,
    note: String?,
  ): LongitudinalSaveResult<SideEffectEvent> {
    val item =
      SideEffectEvent(
        id = UUID.randomUUID().toString(),
        treatmentId = treatmentId,
        sideEffectType = sideEffectType,
        severity = severity,
        date = date,
        note = note,
        createdAt = LocalDateTime.now(clock),
      )
    sideEffectEventsState.value = sideEffectEventsState.value + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun deleteSideEffectEvent(eventId: String) {
    sideEffectEventsState.value = sideEffectEventsState.value.filterNot { it.id == eventId }
  }

  override fun observeMedicationDoses(): Flow<List<MedicationDose>> = medicationDosesState

  override suspend fun addMedicationDose(
    drugName: String,
    doseText: String,
    takenAt: LocalDateTime,
    timing: MedicationTiming,
    reliefScore: Int?,
    reminderScheduled: Boolean,
  ): LongitudinalSaveResult<MedicationDose> {
    val item =
      MedicationDose(
        id = UUID.randomUUID().toString(),
        date = takenAt.toLocalDate(),
        drugName = drugName.trim(),
        doseText = doseText.trim(),
        takenAt = takenAt,
        timing = timing,
        reliefScore = reliefScore,
        reliefLoggedAt = if (reliefScore != null) LocalDateTime.now(clock) else null,
        reminderScheduled = reminderScheduled,
        createdAt = LocalDateTime.now(clock),
      )
    medicationDosesState.value = medicationDosesState.value + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun logMedicationRelief(doseId: String, reliefScore: Int): LongitudinalSaveResult<MedicationDose> {
    val existing = medicationDosesState.value.firstOrNull { it.id == doseId }
      ?: return LongitudinalSaveResult.ValidationError("Not found")
    val updated = existing.copy(reliefScore = reliefScore, reliefLoggedAt = LocalDateTime.now(clock))
    medicationDosesState.value = medicationDosesState.value.filterNot { it.id == doseId } + updated
    return LongitudinalSaveResult.Saved(updated)
  }

  override suspend fun updateMedicationReminderScheduled(doseId: String, scheduled: Boolean) {
    medicationDosesState.value =
      medicationDosesState.value.map { if (it.id == doseId) it.copy(reminderScheduled = scheduled) else it }
  }

  override suspend fun deleteMedicationDose(doseId: String) {
    medicationDosesState.value = medicationDosesState.value.filterNot { it.id == doseId }
  }

  override fun observeSurgeries(): Flow<List<Surgery>> = surgeriesState

  override suspend fun saveSurgery(
    existingId: String?,
    date: LocalDate,
    procedureName: String,
    findings: String?,
    lesionLocations: List<String>,
    cystRemoval: Boolean,
    adhesions: Boolean,
    recoveryNotes: String?,
    baselinePain: Int?,
    baselineFunctionImpact: FunctionImpact?,
    baselineGoodDayRate: Float?,
  ): LongitudinalSaveResult<Surgery> {
    val now = LocalDateTime.now(clock)
    val item =
      Surgery(
        id = existingId ?: UUID.randomUUID().toString(),
        date = date,
        procedureName = procedureName.trim(),
        findings = findings,
        lesionLocations = lesionLocations,
        cystRemoval = cystRemoval,
        adhesions = adhesions,
        recoveryNotes = recoveryNotes,
        baselinePain = baselinePain,
        baselineFunctionImpact = baselineFunctionImpact,
        baselineGoodDayRate = baselineGoodDayRate,
        createdAt = now,
        updatedAt = now,
      )
    surgeriesState.value = surgeriesState.value.filterNot { it.id == item.id } + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun deleteSurgery(surgeryId: String) {
    surgeriesState.value = surgeriesState.value.filterNot { it.id == surgeryId }
  }

  override fun observeScanReviews(): Flow<List<ScanReview>> = scanReviewsState

  override suspend fun saveScanReview(
    existingId: String?,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int?,
    findingsNotes: String?,
    nextReviewDate: LocalDate?,
    escalationPlan: String?,
  ): LongitudinalSaveResult<ScanReview> {
    val now = LocalDateTime.now(clock)
    val item =
      ScanReview(
        id = existingId ?: UUID.randomUUID().toString(),
        date = date,
        reviewType = reviewType,
        cystSizeMm = cystSizeMm,
        findingsNotes = findingsNotes,
        nextReviewDate = nextReviewDate,
        escalationPlan = escalationPlan,
        createdAt = now,
        updatedAt = now,
      )
    scanReviewsState.value = scanReviewsState.value.filterNot { it.id == item.id } + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun deleteScanReview(scanReviewId: String) {
    scanReviewsState.value = scanReviewsState.value.filterNot { it.id == scanReviewId }
  }

  override fun observeCareTeamMembers(): Flow<List<CareTeamMember>> = careTeamState

  override suspend fun saveCareTeamMember(
    existingId: String?,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate?,
    notes: String?,
  ): LongitudinalSaveResult<CareTeamMember> {
    val now = LocalDateTime.now(clock)
    val item =
      CareTeamMember(
        id = existingId ?: UUID.randomUUID().toString(),
        role = role,
        clinicianOrClinicName = clinicianOrClinicName.trim(),
        lastContactDate = lastContactDate,
        notes = notes,
        createdAt = now,
        updatedAt = now,
      )
    careTeamState.value = careTeamState.value.filterNot { it.id == item.id } + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun deleteCareTeamMember(memberId: String) {
    careTeamState.value = careTeamState.value.filterNot { it.id == memberId }
  }

  override fun observePhysioLogs(): Flow<List<PhysioLog>> = physioLogsState

  override suspend fun savePhysioLog(
    existingId: String?,
    date: LocalDate,
    tightnessLevel: Int?,
    painWithExam: Int?,
    exercisesDone: Boolean,
    response: PhysioResponse?,
    notes: String?,
  ): LongitudinalSaveResult<PhysioLog> {
    val item =
      PhysioLog(
        id = existingId ?: UUID.randomUUID().toString(),
        date = date,
        tightnessLevel = tightnessLevel,
        painWithExam = painWithExam,
        exercisesDone = exercisesDone,
        response = response,
        notes = notes,
        createdAt = LocalDateTime.now(clock),
      )
    physioLogsState.value = physioLogsState.value.filterNot { it.id == item.id } + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun deletePhysioLog(logId: String) {
    physioLogsState.value = physioLogsState.value.filterNot { it.id == logId }
  }

  override fun observeAllComorbidities(): Flow<List<Comorbidity>> = comorbiditiesState

  override fun observeComorbiditiesByDate(date: LocalDate): Flow<List<Comorbidity>> =
    comorbiditiesState.map { list -> list.filter { it.date == date } }

  override suspend fun upsertComorbidity(
    date: LocalDate,
    conditionType: ComorbidityType,
    isFlaring: Boolean,
    severity: Int?,
    note: String?,
  ): Comorbidity {
    val item =
      Comorbidity(
        id = UUID.randomUUID().toString(),
        date = date,
        conditionType = conditionType,
        isFlaring = isFlaring,
        severity = severity,
        note = note,
        createdAt = LocalDateTime.now(clock),
      )
    comorbiditiesState.value =
      comorbiditiesState.value.filterNot { it.date == date && it.conditionType == conditionType } + item
    return item
  }

  override fun observeLifeEvents(): Flow<List<LifeEvent>> = lifeEventsState

  override suspend fun saveLifeEvent(
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String?,
  ): LongitudinalSaveResult<LifeEvent> {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a title for the life event.")
    }
    if (trimmed.length > LifeEvent.MAX_TITLE_LENGTH) {
      return LongitudinalSaveResult.ValidationError(
        "Life event title must be ${LifeEvent.MAX_TITLE_LENGTH} characters or fewer.",
      )
    }
    val item =
      LifeEvent(
        id = UUID.randomUUID().toString(),
        date = date,
        title = trimmed,
        eventType = eventType,
        note = note,
        createdAt = LocalDateTime.now(clock),
      )
    lifeEventsState.value = lifeEventsState.value + item
    return LongitudinalSaveResult.Saved(item)
  }

  override suspend fun deleteLifeEvent(eventId: String) {
    lifeEventsState.value = lifeEventsState.value.filterNot { it.id == eventId }
  }
}
