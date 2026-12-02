package com.endolog.core.data.backup

import com.endolog.core.data.db.entity.CareTeamMemberEntity
import com.endolog.core.data.db.entity.CheckInEntity
import com.endolog.core.data.db.entity.ComorbidityEntity
import com.endolog.core.data.db.entity.CustomAnswerEntity
import com.endolog.core.data.db.entity.CustomQuestionEntity
import com.endolog.core.data.db.entity.LifeEventEntity
import com.endolog.core.data.db.entity.MedicationDoseEntity
import com.endolog.core.data.db.entity.PhysioLogEntity
import com.endolog.core.data.db.entity.ProfileEntity
import com.endolog.core.data.db.entity.ScanReviewEntity
import com.endolog.core.data.db.entity.SideEffectEventEntity
import com.endolog.core.data.db.entity.SurgeryEntity
import com.endolog.core.data.db.entity.TopQuestionEntity
import com.endolog.core.data.db.entity.TrackerItemEntity
import com.endolog.core.data.db.entity.TrackerLogEntity
import com.endolog.core.data.db.entity.TreatmentDoseEventEntity
import com.endolog.core.data.db.entity.TreatmentEntity
import com.endolog.core.data.db.entity.VoiceNoteEntity
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.MenstruationState
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.model.TranscriptStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.Serializable

@Serializable
data class EndoLogBackupArchive(
  val schemaVersion: Int,
  val exportedAtIso: String,
  val profiles: List<BackupProfileRecord> = emptyList(),
  val checkIns: List<BackupCheckInRecord> = emptyList(),
  val treatments: List<BackupTreatmentRecord> = emptyList(),
  val treatmentDoseEvents: List<BackupTreatmentDoseEventRecord> = emptyList(),
  val sideEffectEvents: List<BackupSideEffectEventRecord> = emptyList(),
  val medicationDoses: List<BackupMedicationDoseRecord> = emptyList(),
  val surgeries: List<BackupSurgeryRecord> = emptyList(),
  val scanReviews: List<BackupScanReviewRecord> = emptyList(),
  val careTeamMembers: List<BackupCareTeamMemberRecord> = emptyList(),
  val physioLogs: List<BackupPhysioLogRecord> = emptyList(),
  val comorbidities: List<BackupComorbidityRecord> = emptyList(),
  val voiceNotes: List<BackupVoiceNoteRecord> = emptyList(),
  val customQuestions: List<BackupCustomQuestionRecord> = emptyList(),
  val customAnswers: List<BackupCustomAnswerRecord> = emptyList(),
  val lifeEvents: List<BackupLifeEventRecord> = emptyList(),
  val topQuestions: List<BackupTopQuestionRecord> = emptyList(),
  val trackerItems: List<BackupTrackerItemRecord> = emptyList(),
  val trackerLogs: List<BackupTrackerLogRecord> = emptyList(),
) {
  fun totalRecordCount(): Int =
    profiles.size +
      checkIns.size +
      treatments.size +
      treatmentDoseEvents.size +
      sideEffectEvents.size +
      medicationDoses.size +
      surgeries.size +
      scanReviews.size +
      careTeamMembers.size +
      physioLogs.size +
      comorbidities.size +
      voiceNotes.size +
      customQuestions.size +
      customAnswers.size +
      lifeEvents.size +
      topQuestions.size +
      trackerItems.size +
      trackerLogs.size
}

@Serializable
data class BackupProfileRecord(
  val id: String,
  val onboardingStateKey: String,
  val menstruationState: String,
  val fertilityStatus: String,
  val onHrt: Boolean,
  val suppressionTherapy: Boolean,
  val topGoals: List<String>,
  val preferredEmergencyRegionCode: String = "GB",
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupCheckInRecord(
  val id: String,
  val date: String,
  val overallPain: Int? = null,
  val painLocations: List<String> = emptyList(),
  val functionImpact: String? = null,
  val goodDay: Boolean? = null,
  val source: String,
  val isPartial: Boolean,
  val painQuality: List<String> = emptyList(),
  val painPattern: String? = null,
  val fatigue: Int? = null,
  val brainFog: Boolean? = null,
  val bleeding: String? = null,
  val giSymptoms: List<String> = emptyList(),
  val bladderSymptoms: List<String> = emptyList(),
  val sleepQuality: Int? = null,
  val mood: Int? = null,
  val anxiety: Int? = null,
  val sexualPain: Int? = null,
  val freeTextNote: String? = null,
  val rotatingPromptId: String? = null,
  val rotatingPromptText: String? = null,
  val confirmedTags: List<String> = emptyList(),
  val redFlagTriggered: Boolean = false,
  val redFlagDismissedAt: String? = null,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupTreatmentRecord(
  val id: String,
  val name: String,
  val dose: String,
  val regimen: String,
  val cycleActiveDays: Int? = null,
  val cycleGapDays: Int? = null,
  val startDate: String,
  val endDate: String? = null,
  val changeReason: String? = null,
  val isActive: Boolean,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupTreatmentDoseEventRecord(
  val id: String,
  val treatmentId: String,
  val date: String,
  val status: String,
  val recordedAt: String,
)

@Serializable
data class BackupSideEffectEventRecord(
  val id: String,
  val treatmentId: String,
  val sideEffectType: String,
  val severity: Int,
  val date: String,
  val note: String? = null,
  val createdAt: String,
)

@Serializable
data class BackupMedicationDoseRecord(
  val id: String,
  val date: String,
  val drugName: String,
  val doseText: String,
  val takenAt: String,
  val timing: String,
  val reliefScore: Int? = null,
  val reliefLoggedAt: String? = null,
  val reminderScheduled: Boolean,
  val createdAt: String,
)

@Serializable
data class BackupSurgeryRecord(
  val id: String,
  val date: String,
  val procedureName: String,
  val findings: String? = null,
  val lesionLocations: List<String> = emptyList(),
  val cystRemoval: Boolean,
  val adhesions: Boolean,
  val recoveryNotes: String? = null,
  val baselinePain: Int? = null,
  val baselineFunctionImpact: String? = null,
  val baselineGoodDayRate: Float? = null,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupScanReviewRecord(
  val id: String,
  val date: String,
  val reviewType: String,
  val cystSizeMm: Int? = null,
  val findingsNotes: String? = null,
  val nextReviewDate: String? = null,
  val escalationPlan: String? = null,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupCareTeamMemberRecord(
  val id: String,
  val role: String,
  val clinicianOrClinicName: String,
  val lastContactDate: String? = null,
  val notes: String? = null,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupPhysioLogRecord(
  val id: String,
  val date: String,
  val tightnessLevel: Int? = null,
  val painWithExam: Int? = null,
  val exercisesDone: Boolean,
  val response: String? = null,
  val notes: String? = null,
  val createdAt: String,
)

@Serializable
data class BackupComorbidityRecord(
  val id: String,
  val date: String,
  val conditionType: String,
  val isFlaring: Boolean,
  val severity: Int? = null,
  val note: String? = null,
  val createdAt: String,
)

@Serializable
data class BackupVoiceNoteRecord(
  val id: String,
  val checkInId: String,
  val date: String,
  val encryptedAudioFileName: String,
  val durationSeconds: Int,
  val transcript: String? = null,
  val transcriptStatus: String,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupCustomQuestionRecord(
  val id: String,
  val promptText: String,
  val answerType: String,
  val displayOrder: Int,
  val isActive: Boolean,
  val createdAt: String,
)

@Serializable
data class BackupCustomAnswerRecord(
  val id: String,
  val questionId: String,
  val checkInId: String,
  val date: String,
  val answerValue: String,
  val updatedAt: String,
)

@Serializable
data class BackupLifeEventRecord(
  val id: String,
  val date: String,
  val title: String,
  val eventType: String,
  val note: String? = null,
  val createdAt: String,
)

@Serializable
data class BackupTopQuestionRecord(
  val id: String,
  val questionText: String,
  val isActive: Boolean,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupTrackerItemRecord(
  val id: String,
  val title: String,
  val scheduledTime: String,
  val daysOfWeek: List<String>,
  val reminderEnabled: Boolean,
  val showDetailsInNotification: Boolean,
  val isActive: Boolean,
  val createdAt: String,
  val updatedAt: String,
)

@Serializable
data class BackupTrackerLogRecord(
  val id: String,
  val trackerId: String,
  val date: String,
  val status: String,
  val updatedAt: String,
)

fun ProfileEntity.toBackupRecord() =
  BackupProfileRecord(
    id = id,
    onboardingStateKey = onboardingStateKey.name,
    menstruationState = menstruationState.name,
    fertilityStatus = fertilityStatus.name,
    onHrt = onHrt,
    suppressionTherapy = suppressionTherapy,
    topGoals = topGoalsJson,
    preferredEmergencyRegionCode = preferredEmergencyRegionCode,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupProfileRecord.toEntity() =
  ProfileEntity(
    id = id,
    onboardingStateKey = OnboardingStatePreset.valueOf(onboardingStateKey),
    menstruationState = MenstruationState.valueOf(menstruationState),
    fertilityStatus = FertilityStatus.valueOf(fertilityStatus),
    onHrt = onHrt,
    suppressionTherapy = suppressionTherapy,
    topGoalsJson = topGoals,
    preferredEmergencyRegionCode = preferredEmergencyRegionCode,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun CheckInEntity.toBackupRecord() =
  BackupCheckInRecord(
    id = id,
    date = date.toString(),
    overallPain = overallPain,
    painLocations = painLocationsJson,
    functionImpact = functionImpact?.name,
    goodDay = goodDay,
    source = source.name,
    isPartial = isPartial,
    painQuality = painQualityJson,
    painPattern = painPattern?.name,
    fatigue = fatigue,
    brainFog = brainFog,
    bleeding = bleeding?.name,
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
    redFlagDismissedAt = redFlagDismissedAt?.toString(),
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupCheckInRecord.toEntity() =
  CheckInEntity(
    id = id,
    date = LocalDate.parse(date),
    overallPain = overallPain,
    painLocationsJson = painLocations,
    functionImpact = functionImpact?.let(FunctionImpact::valueOf),
    goodDay = goodDay,
    source = CheckInSource.valueOf(source),
    isPartial = isPartial,
    painQualityJson = painQuality,
    painPattern = painPattern?.let(PainPattern::valueOf),
    fatigue = fatigue,
    brainFog = brainFog,
    bleeding = bleeding?.let(BleedingLevel::valueOf),
    giSymptomsJson = giSymptoms,
    bladderSymptomsJson = bladderSymptoms,
    sleepQuality = sleepQuality,
    mood = mood,
    anxiety = anxiety,
    sexualPain = sexualPain,
    freeTextNote = freeTextNote,
    rotatingPromptId = rotatingPromptId,
    rotatingPromptText = rotatingPromptText,
    confirmedTagsJson = confirmedTags,
    redFlagTriggered = redFlagTriggered,
    redFlagDismissedAt = redFlagDismissedAt?.let(LocalDateTime::parse),
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun TreatmentEntity.toBackupRecord() =
  BackupTreatmentRecord(
    id = id,
    name = name,
    dose = dose,
    regimen = regimen.name,
    cycleActiveDays = cycleActiveDays,
    cycleGapDays = cycleGapDays,
    startDate = startDate.toString(),
    endDate = endDate?.toString(),
    changeReason = changeReason,
    isActive = isActive,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupTreatmentRecord.toEntity() =
  TreatmentEntity(
    id = id,
    name = name,
    dose = dose,
    regimen = RegimenType.valueOf(regimen),
    cycleActiveDays = cycleActiveDays,
    cycleGapDays = cycleGapDays,
    startDate = LocalDate.parse(startDate),
    endDate = endDate?.let(LocalDate::parse),
    changeReason = changeReason,
    isActive = isActive,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun TreatmentDoseEventEntity.toBackupRecord() =
  BackupTreatmentDoseEventRecord(id, treatmentId, date.toString(), status.name, recordedAt.toString())

fun BackupTreatmentDoseEventRecord.toEntity() =
  TreatmentDoseEventEntity(
    id = id,
    treatmentId = treatmentId,
    date = LocalDate.parse(date),
    status = DoseEventStatus.valueOf(status),
    recordedAt = LocalDateTime.parse(recordedAt),
  )

fun SideEffectEventEntity.toBackupRecord() =
  BackupSideEffectEventRecord(
    id, treatmentId, sideEffectType.name, severity, date.toString(), note, createdAt.toString(),
  )

fun BackupSideEffectEventRecord.toEntity() =
  SideEffectEventEntity(
    id = id,
    treatmentId = treatmentId,
    sideEffectType = SideEffectType.valueOf(sideEffectType),
    severity = severity,
    date = LocalDate.parse(date),
    note = note,
    createdAt = LocalDateTime.parse(createdAt),
  )

fun MedicationDoseEntity.toBackupRecord() =
  BackupMedicationDoseRecord(
    id = id,
    date = date.toString(),
    drugName = drugName,
    doseText = doseText,
    takenAt = takenAt.toString(),
    timing = timing.name,
    reliefScore = reliefScore,
    reliefLoggedAt = reliefLoggedAt?.toString(),
    reminderScheduled = reminderScheduled,
    createdAt = createdAt.toString(),
  )

fun BackupMedicationDoseRecord.toEntity() =
  MedicationDoseEntity(
    id = id,
    date = LocalDate.parse(date),
    drugName = drugName,
    doseText = doseText,
    takenAt = LocalDateTime.parse(takenAt),
    timing = MedicationTiming.valueOf(timing),
    reliefScore = reliefScore,
    reliefLoggedAt = reliefLoggedAt?.let(LocalDateTime::parse),
    reminderScheduled = reminderScheduled,
    createdAt = LocalDateTime.parse(createdAt),
  )

fun SurgeryEntity.toBackupRecord() =
  BackupSurgeryRecord(
    id = id,
    date = date.toString(),
    procedureName = procedureName,
    findings = findings,
    lesionLocations = lesionLocationsJson,
    cystRemoval = cystRemoval,
    adhesions = adhesions,
    recoveryNotes = recoveryNotes,
    baselinePain = baselinePain,
    baselineFunctionImpact = baselineFunctionImpact?.name,
    baselineGoodDayRate = baselineGoodDayRate,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupSurgeryRecord.toEntity() =
  SurgeryEntity(
    id = id,
    date = LocalDate.parse(date),
    procedureName = procedureName,
    findings = findings,
    lesionLocationsJson = lesionLocations,
    cystRemoval = cystRemoval,
    adhesions = adhesions,
    recoveryNotes = recoveryNotes,
    baselinePain = baselinePain,
    baselineFunctionImpact = baselineFunctionImpact?.let(FunctionImpact::valueOf),
    baselineGoodDayRate = baselineGoodDayRate,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun ScanReviewEntity.toBackupRecord() =
  BackupScanReviewRecord(
    id = id,
    date = date.toString(),
    reviewType = reviewType.name,
    cystSizeMm = cystSizeMm,
    findingsNotes = findingsNotes,
    nextReviewDate = nextReviewDate?.toString(),
    escalationPlan = escalationPlan,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupScanReviewRecord.toEntity() =
  ScanReviewEntity(
    id = id,
    date = LocalDate.parse(date),
    reviewType = ScanReviewType.valueOf(reviewType),
    cystSizeMm = cystSizeMm,
    findingsNotes = findingsNotes,
    nextReviewDate = nextReviewDate?.let(LocalDate::parse),
    escalationPlan = escalationPlan,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun CareTeamMemberEntity.toBackupRecord() =
  BackupCareTeamMemberRecord(
    id = id,
    role = role.name,
    clinicianOrClinicName = clinicianOrClinicName,
    lastContactDate = lastContactDate?.toString(),
    notes = notes,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupCareTeamMemberRecord.toEntity() =
  CareTeamMemberEntity(
    id = id,
    role = CareTeamRole.valueOf(role),
    clinicianOrClinicName = clinicianOrClinicName,
    lastContactDate = lastContactDate?.let(LocalDate::parse),
    notes = notes,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun PhysioLogEntity.toBackupRecord() =
  BackupPhysioLogRecord(
    id = id,
    date = date.toString(),
    tightnessLevel = tightnessLevel,
    painWithExam = painWithExam,
    exercisesDone = exercisesDone,
    response = response?.name,
    notes = notes,
    createdAt = createdAt.toString(),
  )

fun BackupPhysioLogRecord.toEntity() =
  PhysioLogEntity(
    id = id,
    date = LocalDate.parse(date),
    tightnessLevel = tightnessLevel,
    painWithExam = painWithExam,
    exercisesDone = exercisesDone,
    response = response?.let(PhysioResponse::valueOf),
    notes = notes,
    createdAt = LocalDateTime.parse(createdAt),
  )

fun ComorbidityEntity.toBackupRecord() =
  BackupComorbidityRecord(
    id = id,
    date = date.toString(),
    conditionType = conditionType.name,
    isFlaring = isFlaring,
    severity = severity,
    note = note,
    createdAt = createdAt.toString(),
  )

fun BackupComorbidityRecord.toEntity() =
  ComorbidityEntity(
    id = id,
    date = LocalDate.parse(date),
    conditionType = ComorbidityType.valueOf(conditionType),
    isFlaring = isFlaring,
    severity = severity,
    note = note,
    createdAt = LocalDateTime.parse(createdAt),
  )

fun VoiceNoteEntity.toBackupRecord() =
  BackupVoiceNoteRecord(
    id = id,
    checkInId = checkInId,
    date = date.toString(),
    encryptedAudioFileName = encryptedAudioFileName,
    durationSeconds = durationSeconds,
    transcript = transcript,
    transcriptStatus = transcriptStatus.name,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupVoiceNoteRecord.toEntity() =
  VoiceNoteEntity(
    id = id,
    checkInId = checkInId,
    date = LocalDate.parse(date),
    encryptedAudioFileName = encryptedAudioFileName,
    durationSeconds = durationSeconds,
    transcript = transcript,
    transcriptStatus = TranscriptStatus.valueOf(transcriptStatus),
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun CustomQuestionEntity.toBackupRecord() =
  BackupCustomQuestionRecord(
    id = id,
    promptText = promptText,
    answerType = answerType.name,
    displayOrder = displayOrder,
    isActive = isActive,
    createdAt = createdAt.toString(),
  )

fun BackupCustomQuestionRecord.toEntity() =
  CustomQuestionEntity(
    id = id,
    promptText = promptText,
    answerType = CustomAnswerType.valueOf(answerType),
    displayOrder = displayOrder,
    isActive = isActive,
    createdAt = LocalDateTime.parse(createdAt),
  )

fun CustomAnswerEntity.toBackupRecord() =
  BackupCustomAnswerRecord(
    id = id,
    questionId = questionId,
    checkInId = checkInId,
    date = date.toString(),
    answerValue = answerValue,
    updatedAt = updatedAt.toString(),
  )

fun BackupCustomAnswerRecord.toEntity() =
  CustomAnswerEntity(
    id = id,
    questionId = questionId,
    checkInId = checkInId,
    date = LocalDate.parse(date),
    answerValue = answerValue,
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun LifeEventEntity.toBackupRecord() =
  BackupLifeEventRecord(
    id = id,
    date = date.toString(),
    title = title,
    eventType = eventType.name,
    note = note,
    createdAt = createdAt.toString(),
  )

fun BackupLifeEventRecord.toEntity() =
  LifeEventEntity(
    id = id,
    date = LocalDate.parse(date),
    title = title,
    eventType = LifeEventType.valueOf(eventType),
    note = note,
    createdAt = LocalDateTime.parse(createdAt),
  )

fun TopQuestionEntity.toBackupRecord() =
  BackupTopQuestionRecord(
    id = id,
    questionText = questionText,
    isActive = isActive,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupTopQuestionRecord.toEntity() =
  TopQuestionEntity(
    id = id,
    questionText = questionText,
    isActive = isActive,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun TrackerItemEntity.toBackupRecord() =
  BackupTrackerItemRecord(
    id = id,
    title = title,
    scheduledTime = scheduledTime.toString(),
    daysOfWeek = daysOfWeek.map { it.name }.sorted(),
    reminderEnabled = reminderEnabled,
    showDetailsInNotification = showDetailsInNotification,
    isActive = isActive,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString(),
  )

fun BackupTrackerItemRecord.toEntity() =
  TrackerItemEntity(
    id = id,
    title = title,
    scheduledTime = LocalTime.parse(scheduledTime),
    daysOfWeek = daysOfWeek.map(DayOfWeek::valueOf).toSet(),
    reminderEnabled = reminderEnabled,
    showDetailsInNotification = showDetailsInNotification,
    isActive = isActive,
    createdAt = LocalDateTime.parse(createdAt),
    updatedAt = LocalDateTime.parse(updatedAt),
  )

fun TrackerLogEntity.toBackupRecord() =
  BackupTrackerLogRecord(
    id = id,
    trackerId = trackerId,
    date = date.toString(),
    status = status.name,
    updatedAt = updatedAt.toString(),
  )

fun BackupTrackerLogRecord.toEntity() =
  TrackerLogEntity(
    id = id,
    trackerId = trackerId,
    date = LocalDate.parse(date),
    status = TrackerStatus.valueOf(status),
    updatedAt = LocalDateTime.parse(updatedAt),
  )
