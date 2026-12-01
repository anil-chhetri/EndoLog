package com.endolog.core.data.repository

import androidx.room.withTransaction
import com.endolog.core.data.db.EndoLogDatabase
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.db.entity.CareTeamMemberEntity
import com.endolog.core.data.db.entity.CheckInEntity
import com.endolog.core.data.db.entity.ComorbidityEntity
import com.endolog.core.data.db.entity.LifeEventEntity
import com.endolog.core.data.db.entity.MedicationDoseEntity
import com.endolog.core.data.db.entity.PhysioLogEntity
import com.endolog.core.data.db.entity.ScanReviewEntity
import com.endolog.core.data.db.entity.SideEffectEventEntity
import com.endolog.core.data.db.entity.SurgeryEntity
import com.endolog.core.data.db.entity.TreatmentDoseEventEntity
import com.endolog.core.data.db.entity.TreatmentEntity
import com.endolog.core.domain.log.AppLogger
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomLongitudinalRepository @Inject constructor(
  private val databaseProvider: EndoLogDatabaseProvider,
  private val clock: Clock,
  private val logger: AppLogger,
) : LongitudinalRepository {

  private fun db(): EndoLogDatabase = databaseProvider.getDatabase()

  override fun observeAllCheckIns(): Flow<List<CheckIn>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.checkInDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  // ---- T16: Treatments, Dose Events, Side Effects ----

  override fun observeTreatments(): Flow<List<Treatment>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.treatmentDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override fun observeAllTreatmentDoseEvents(): Flow<List<TreatmentDoseEvent>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.treatmentDoseEventDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override fun observeAllSideEffectEvents(): Flow<List<SideEffectEvent>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.sideEffectEventDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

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
    val cleanDose = dose.trim()
    val cleanReason = changeReason?.trim()?.ifBlank { null }
    if (cleanName.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a treatment name.")
    }
    if (cleanDose.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a dose or schedule.")
    }
    if (regimen == RegimenType.CYCLIC) {
      if ((cycleActiveDays ?: 0) <= 0 || (cycleGapDays ?: 0) <= 0) {
        return LongitudinalSaveResult.ValidationError(
          "Cyclic regimens require active days and gap days greater than 0.",
        )
      }
    }
    if (endDate != null && endDate.isBefore(startDate)) {
      return LongitudinalSaveResult.ValidationError("End date cannot be before start date.")
    }

    val database = db()
    val now = LocalDateTime.now(clock)
    val existing = existingId?.let { database.treatmentDao().getById(it) }
    if (existing != null && cleanReason == null) {
      return LongitudinalSaveResult.ValidationError(
        "Please enter a reason when changing or stopping a treatment.",
      )
    }

    val normalizedEndDate =
      if (!isActive) endDate ?: LocalDate.now(clock) else endDate

    val entity =
      TreatmentEntity(
        id = existing?.id ?: UUID.randomUUID().toString(),
        name = cleanName,
        dose = cleanDose,
        regimen = regimen,
        cycleActiveDays = if (regimen == RegimenType.CYCLIC) cycleActiveDays else null,
        cycleGapDays = if (regimen == RegimenType.CYCLIC) cycleGapDays else null,
        startDate = startDate,
        endDate = normalizedEndDate,
        changeReason = cleanReason ?: existing?.changeReason,
        isActive = isActive,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    database.treatmentDao().upsert(entity)
    logger.event("treatment_saved")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun logTreatmentDoseEvent(
    treatmentId: String,
    date: LocalDate,
    status: DoseEventStatus,
  ): TreatmentDoseEvent {
    val now = LocalDateTime.now(clock)
    val entity =
      TreatmentDoseEventEntity(
        id = UUID.randomUUID().toString(),
        treatmentId = treatmentId,
        date = date,
        status = status,
        recordedAt = now,
      )
    db().treatmentDoseEventDao().upsert(entity)
    logger.event("treatment_dose_logged")
    return entity.toDomain()
  }

  override suspend fun deleteTreatmentDoseEvent(eventId: String) {
    db().treatmentDoseEventDao().deleteById(eventId)
    logger.event("treatment_dose_deleted")
  }

  override suspend fun logSideEffectEvent(
    treatmentId: String,
    sideEffectType: SideEffectType,
    severity: Int,
    date: LocalDate,
    note: String?,
  ): LongitudinalSaveResult<SideEffectEvent> {
    if (severity !in 1..5) {
      return LongitudinalSaveResult.ValidationError("Severity must be between 1 and 5.")
    }
    val now = LocalDateTime.now(clock)
    val entity =
      SideEffectEventEntity(
        id = UUID.randomUUID().toString(),
        treatmentId = treatmentId,
        sideEffectType = sideEffectType,
        severity = severity,
        date = date,
        note = note?.trim()?.ifBlank { null },
        createdAt = now,
      )
    db().sideEffectEventDao().upsert(entity)
    logger.event("treatment_side_effect_logged")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun deleteSideEffectEvent(eventId: String) {
    db().sideEffectEventDao().deleteById(eventId)
    logger.event("treatment_side_effect_deleted")
  }

  // ---- T17: Rescue Medication Doses ----

  override fun observeMedicationDoses(): Flow<List<MedicationDose>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.medicationDoseDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override suspend fun addMedicationDose(
    drugName: String,
    doseText: String,
    takenAt: LocalDateTime,
    timing: MedicationTiming,
    reliefScore: Int?,
    reminderScheduled: Boolean,
  ): LongitudinalSaveResult<MedicationDose> {
    val cleanDrug = drugName.trim()
    val cleanDose = doseText.trim()
    if (cleanDrug.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a medication name.")
    }
    if (cleanDose.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter the dose taken.")
    }
    if (reliefScore != null && reliefScore !in 0..10) {
      return LongitudinalSaveResult.ValidationError("Relief score must be between 0 and 10.")
    }
    val now = LocalDateTime.now(clock)
    val entity =
      MedicationDoseEntity(
        id = UUID.randomUUID().toString(),
        date = takenAt.toLocalDate(),
        drugName = cleanDrug,
        doseText = cleanDose,
        takenAt = takenAt,
        timing = timing,
        reliefScore = reliefScore,
        reliefLoggedAt = if (reliefScore != null) now else null,
        reminderScheduled = reminderScheduled,
        createdAt = now,
      )
    db().medicationDoseDao().upsert(entity)
    logger.event("rescue_med_logged")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun logMedicationRelief(
    doseId: String,
    reliefScore: Int,
  ): LongitudinalSaveResult<MedicationDose> {
    if (reliefScore !in 0..10) {
      return LongitudinalSaveResult.ValidationError("Relief score must be between 0 and 10.")
    }
    val database = db()
    val now = LocalDateTime.now(clock)
    val updated =
      database.withTransaction {
        val existing = database.medicationDoseDao().getById(doseId) ?: return@withTransaction null
        val next = existing.copy(reliefScore = reliefScore, reliefLoggedAt = now)
        database.medicationDoseDao().upsert(next)
        next
      } ?: return LongitudinalSaveResult.ValidationError("Medication dose record was not found.")
    logger.event("rescue_med_relief_logged")
    return LongitudinalSaveResult.Saved(updated.toDomain())
  }

  override suspend fun updateMedicationReminderScheduled(
    doseId: String,
    scheduled: Boolean,
  ) {
    val database = db()
    database.withTransaction {
      val existing = database.medicationDoseDao().getById(doseId) ?: return@withTransaction
      database.medicationDoseDao().upsert(existing.copy(reminderScheduled = scheduled))
    }
    logger.event("rescue_med_reminder_updated")
  }

  override suspend fun deleteMedicationDose(doseId: String) {
    db().medicationDoseDao().deleteById(doseId)
    logger.event("rescue_med_deleted")
  }

  // ---- T18: Surgeries & Scans / Reviews ----

  override fun observeSurgeries(): Flow<List<Surgery>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.surgeryDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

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
    val cleanProcedure = procedureName.trim()
    if (cleanProcedure.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a procedure description.")
    }
    if (baselinePain != null && baselinePain !in 0..10) {
      return LongitudinalSaveResult.ValidationError("Baseline pain must be between 0 and 10.")
    }
    if (baselineGoodDayRate != null && (baselineGoodDayRate < 0f || baselineGoodDayRate > 1f)) {
      return LongitudinalSaveResult.ValidationError("Baseline good-day rate must be between 0% and 100%.")
    }

    val database = db()
    val now = LocalDateTime.now(clock)
    val existing = existingId?.let { database.surgeryDao().getById(it) }
    val entity =
      SurgeryEntity(
        id = existing?.id ?: UUID.randomUUID().toString(),
        date = date,
        procedureName = cleanProcedure,
        findings = findings?.trim()?.ifBlank { null },
        lesionLocationsJson = lesionLocations.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
        cystRemoval = cystRemoval,
        adhesions = adhesions,
        recoveryNotes = recoveryNotes?.trim()?.ifBlank { null },
        baselinePain = baselinePain,
        baselineFunctionImpact = baselineFunctionImpact,
        baselineGoodDayRate = baselineGoodDayRate,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    database.surgeryDao().upsert(entity)
    logger.event("surgery_saved")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun deleteSurgery(surgeryId: String) {
    db().surgeryDao().deleteById(surgeryId)
    logger.event("surgery_deleted")
  }

  override fun observeScanReviews(): Flow<List<ScanReview>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.scanReviewDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override suspend fun saveScanReview(
    existingId: String?,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int?,
    findingsNotes: String?,
    nextReviewDate: LocalDate?,
    escalationPlan: String?,
  ): LongitudinalSaveResult<ScanReview> {
    if (cystSizeMm != null && cystSizeMm < 0) {
      return LongitudinalSaveResult.ValidationError("Cyst size cannot be negative.")
    }
    val database = db()
    val now = LocalDateTime.now(clock)
    val existing = existingId?.let { database.scanReviewDao().getById(it) }
    val entity =
      ScanReviewEntity(
        id = existing?.id ?: UUID.randomUUID().toString(),
        date = date,
        reviewType = reviewType,
        cystSizeMm = cystSizeMm,
        findingsNotes = findingsNotes?.trim()?.ifBlank { null },
        nextReviewDate = nextReviewDate,
        escalationPlan = escalationPlan?.trim()?.ifBlank { null },
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    database.scanReviewDao().upsert(entity)
    logger.event("scan_review_saved")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun deleteScanReview(scanReviewId: String) {
    db().scanReviewDao().deleteById(scanReviewId)
    logger.event("scan_review_deleted")
  }

  // ---- T19: Care Team, Physio, Comorbidities ----

  override fun observeCareTeamMembers(): Flow<List<CareTeamMember>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.careTeamMemberDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override suspend fun saveCareTeamMember(
    existingId: String?,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate?,
    notes: String?,
  ): LongitudinalSaveResult<CareTeamMember> {
    val cleanName = clinicianOrClinicName.trim()
    if (cleanName.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a clinician or clinic label.")
    }
    val database = db()
    val now = LocalDateTime.now(clock)
    val existing = existingId?.let { database.careTeamMemberDao().getById(it) }
    val entity =
      CareTeamMemberEntity(
        id = existing?.id ?: UUID.randomUUID().toString(),
        role = role,
        clinicianOrClinicName = cleanName,
        lastContactDate = lastContactDate,
        notes = notes?.trim()?.ifBlank { null },
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    database.careTeamMemberDao().upsert(entity)
    logger.event("care_team_saved")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun deleteCareTeamMember(memberId: String) {
    db().careTeamMemberDao().deleteById(memberId)
    logger.event("care_team_deleted")
  }

  override fun observePhysioLogs(): Flow<List<PhysioLog>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.physioLogDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override suspend fun savePhysioLog(
    existingId: String?,
    date: LocalDate,
    tightnessLevel: Int?,
    painWithExam: Int?,
    exercisesDone: Boolean,
    response: PhysioResponse?,
    notes: String?,
  ): LongitudinalSaveResult<PhysioLog> {
    if (tightnessLevel != null && tightnessLevel !in 0..10) {
      return LongitudinalSaveResult.ValidationError("Tightness level must be between 0 and 10.")
    }
    if (painWithExam != null && painWithExam !in 0..10) {
      return LongitudinalSaveResult.ValidationError("Pain with exam must be between 0 and 10.")
    }
    val database = db()
    val now = LocalDateTime.now(clock)
    val existing = existingId?.let { database.physioLogDao().getById(it) }
    val entity =
      PhysioLogEntity(
        id = existing?.id ?: UUID.randomUUID().toString(),
        date = date,
        tightnessLevel = tightnessLevel,
        painWithExam = painWithExam,
        exercisesDone = exercisesDone,
        response = response,
        notes = notes?.trim()?.ifBlank { null },
        createdAt = existing?.createdAt ?: now,
      )
    database.physioLogDao().upsert(entity)
    logger.event("physio_log_saved")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun deletePhysioLog(logId: String) {
    db().physioLogDao().deleteById(logId)
    logger.event("physio_log_deleted")
  }

  override fun observeAllComorbidities(): Flow<List<Comorbidity>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.comorbidityDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override fun observeComorbiditiesByDate(date: LocalDate): Flow<List<Comorbidity>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.comorbidityDao().observeByDate(date).map { rows -> rows.map { it.toDomain() } }
    }

  override suspend fun upsertComorbidity(
    date: LocalDate,
    conditionType: ComorbidityType,
    isFlaring: Boolean,
    severity: Int?,
    note: String?,
  ): Comorbidity {
    val database = db()
    val now = LocalDateTime.now(clock)
    val stored =
      database.withTransaction {
        val existing = database.comorbidityDao().getByDateAndCondition(date, conditionType)
        val entity =
          ComorbidityEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            date = date,
            conditionType = conditionType,
            isFlaring = isFlaring,
            severity = if (isFlaring) severity?.coerceIn(0, 10) else null,
            note = note?.trim()?.ifBlank { null },
            createdAt = existing?.createdAt ?: now,
          )
        database.comorbidityDao().upsert(entity)
        entity
      }
    logger.event("comorbidity_updated")
    return stored.toDomain()
  }

  // ---- T20: Life Events ----

  override fun observeLifeEvents(): Flow<List<LifeEvent>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.lifeEventDao().observeAll().map { rows -> rows.map { it.toDomain() } }
    }

  override suspend fun saveLifeEvent(
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String?,
  ): LongitudinalSaveResult<LifeEvent> {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
      return LongitudinalSaveResult.ValidationError("Please enter a title for the life event.")
    }
    if (cleanTitle.length > LifeEvent.MAX_TITLE_LENGTH) {
      return LongitudinalSaveResult.ValidationError(
        "Life event title must be ${LifeEvent.MAX_TITLE_LENGTH} characters or fewer.",
      )
    }
    val now = LocalDateTime.now(clock)
    val entity =
      LifeEventEntity(
        id = UUID.randomUUID().toString(),
        date = date,
        title = cleanTitle,
        eventType = eventType,
        note = note?.trim()?.ifBlank { null },
        createdAt = now,
      )
    db().lifeEventDao().upsert(entity)
    logger.event("life_event_saved")
    return LongitudinalSaveResult.Saved(entity.toDomain())
  }

  override suspend fun deleteLifeEvent(eventId: String) {
    db().lifeEventDao().deleteById(eventId)
    logger.event("life_event_deleted")
  }

  private fun CheckInEntity.toDomain(): CheckIn =
    CheckIn(
      id = id,
      date = date,
      overallPain = overallPain,
      painLocations = painLocationsJson,
      functionImpact = functionImpact,
      goodDay = goodDay,
      source = source,
      isPartial = isPartial,
      painQuality = painQualityJson,
      painPattern = painPattern,
      fatigue = fatigue,
      brainFog = brainFog,
      bleeding = bleeding,
      giSymptoms = giSymptomsJson,
      bladderSymptoms = bladderSymptomsJson,
      sleepQuality = sleepQuality,
      mood = mood,
      anxiety = anxiety,
      sexualPain = sexualPain,
      freeTextNote = freeTextNote,
      rotatingPromptId = rotatingPromptId,
      rotatingPromptText = rotatingPromptText,
      confirmedTags = confirmedTagsJson,
      redFlagTriggered = redFlagTriggered,
      redFlagDismissedAt = redFlagDismissedAt,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun TreatmentEntity.toDomain(): Treatment =
    Treatment(
      id = id,
      name = name,
      dose = dose,
      regimen = regimen,
      cycleActiveDays = cycleActiveDays,
      cycleGapDays = cycleGapDays,
      startDate = startDate,
      endDate = endDate,
      changeReason = changeReason,
      isActive = isActive,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun TreatmentDoseEventEntity.toDomain(): TreatmentDoseEvent =
    TreatmentDoseEvent(
      id = id,
      treatmentId = treatmentId,
      date = date,
      status = status,
      recordedAt = recordedAt,
    )

  private fun SideEffectEventEntity.toDomain(): SideEffectEvent =
    SideEffectEvent(
      id = id,
      treatmentId = treatmentId,
      sideEffectType = sideEffectType,
      severity = severity,
      date = date,
      note = note,
      createdAt = createdAt,
    )

  private fun MedicationDoseEntity.toDomain(): MedicationDose =
    MedicationDose(
      id = id,
      date = date,
      drugName = drugName,
      doseText = doseText,
      takenAt = takenAt,
      timing = timing,
      reliefScore = reliefScore,
      reliefLoggedAt = reliefLoggedAt,
      reminderScheduled = reminderScheduled,
      createdAt = createdAt,
    )

  private fun SurgeryEntity.toDomain(): Surgery =
    Surgery(
      id = id,
      date = date,
      procedureName = procedureName,
      findings = findings,
      lesionLocations = lesionLocationsJson,
      cystRemoval = cystRemoval,
      adhesions = adhesions,
      recoveryNotes = recoveryNotes,
      baselinePain = baselinePain,
      baselineFunctionImpact = baselineFunctionImpact,
      baselineGoodDayRate = baselineGoodDayRate,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun ScanReviewEntity.toDomain(): ScanReview =
    ScanReview(
      id = id,
      date = date,
      reviewType = reviewType,
      cystSizeMm = cystSizeMm,
      findingsNotes = findingsNotes,
      nextReviewDate = nextReviewDate,
      escalationPlan = escalationPlan,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun CareTeamMemberEntity.toDomain(): CareTeamMember =
    CareTeamMember(
      id = id,
      role = role,
      clinicianOrClinicName = clinicianOrClinicName,
      lastContactDate = lastContactDate,
      notes = notes,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun PhysioLogEntity.toDomain(): PhysioLog =
    PhysioLog(
      id = id,
      date = date,
      tightnessLevel = tightnessLevel,
      painWithExam = painWithExam,
      exercisesDone = exercisesDone,
      response = response,
      notes = notes,
      createdAt = createdAt,
    )

  private fun ComorbidityEntity.toDomain(): Comorbidity =
    Comorbidity(
      id = id,
      date = date,
      conditionType = conditionType,
      isFlaring = isFlaring,
      severity = severity,
      note = note,
      createdAt = createdAt,
    )

  private fun LifeEventEntity.toDomain(): LifeEvent =
    LifeEvent(
      id = id,
      date = date,
      title = title,
      eventType = eventType,
      note = note,
      createdAt = createdAt,
    )
}
