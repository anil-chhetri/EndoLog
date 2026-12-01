package com.endolog.core.domain.repository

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
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

sealed interface LongitudinalSaveResult<out T> {
  data class Saved<T>(val value: T) : LongitudinalSaveResult<T>
  data class ValidationError(val reason: String) : LongitudinalSaveResult<Nothing>
}

interface LongitudinalRepository {
  fun observeAllCheckIns(): Flow<List<CheckIn>>

  // T16: Treatments, Dose Events, Side Effects
  fun observeTreatments(): Flow<List<Treatment>>
  fun observeAllTreatmentDoseEvents(): Flow<List<TreatmentDoseEvent>>
  fun observeAllSideEffectEvents(): Flow<List<SideEffectEvent>>

  suspend fun saveTreatment(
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
  ): LongitudinalSaveResult<Treatment>

  suspend fun logTreatmentDoseEvent(
    treatmentId: String,
    date: LocalDate,
    status: DoseEventStatus,
  ): TreatmentDoseEvent

  suspend fun deleteTreatmentDoseEvent(eventId: String)

  suspend fun logSideEffectEvent(
    treatmentId: String,
    sideEffectType: SideEffectType,
    severity: Int,
    date: LocalDate,
    note: String? = null,
  ): LongitudinalSaveResult<SideEffectEvent>

  suspend fun deleteSideEffectEvent(eventId: String)

  // T17: Rescue Medication Doses
  fun observeMedicationDoses(): Flow<List<MedicationDose>>

  suspend fun addMedicationDose(
    drugName: String,
    doseText: String,
    takenAt: LocalDateTime,
    timing: MedicationTiming,
    reliefScore: Int? = null,
    reminderScheduled: Boolean = false,
  ): LongitudinalSaveResult<MedicationDose>

  suspend fun logMedicationRelief(
    doseId: String,
    reliefScore: Int,
  ): LongitudinalSaveResult<MedicationDose>

  suspend fun updateMedicationReminderScheduled(
    doseId: String,
    scheduled: Boolean,
  )

  suspend fun deleteMedicationDose(doseId: String)

  // T18: Surgeries & Scans / Reviews
  fun observeSurgeries(): Flow<List<Surgery>>

  suspend fun saveSurgery(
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
  ): LongitudinalSaveResult<Surgery>

  suspend fun deleteSurgery(surgeryId: String)

  fun observeScanReviews(): Flow<List<ScanReview>>

  suspend fun saveScanReview(
    existingId: String? = null,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int? = null,
    findingsNotes: String? = null,
    nextReviewDate: LocalDate? = null,
    escalationPlan: String? = null,
  ): LongitudinalSaveResult<ScanReview>

  suspend fun deleteScanReview(scanReviewId: String)

  // T19: Care Team, Physio, Comorbidities
  fun observeCareTeamMembers(): Flow<List<CareTeamMember>>

  suspend fun saveCareTeamMember(
    existingId: String? = null,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate? = null,
    notes: String? = null,
  ): LongitudinalSaveResult<CareTeamMember>

  suspend fun deleteCareTeamMember(memberId: String)

  fun observePhysioLogs(): Flow<List<PhysioLog>>

  suspend fun savePhysioLog(
    existingId: String? = null,
    date: LocalDate,
    tightnessLevel: Int? = null,
    painWithExam: Int? = null,
    exercisesDone: Boolean,
    response: PhysioResponse? = null,
    notes: String? = null,
  ): LongitudinalSaveResult<PhysioLog>

  suspend fun deletePhysioLog(logId: String)

  fun observeAllComorbidities(): Flow<List<Comorbidity>>
  fun observeComorbiditiesByDate(date: LocalDate): Flow<List<Comorbidity>>

  suspend fun upsertComorbidity(
    date: LocalDate,
    conditionType: ComorbidityType,
    isFlaring: Boolean,
    severity: Int? = null,
    note: String? = null,
  ): Comorbidity

  // T20: Life Events
  fun observeLifeEvents(): Flow<List<LifeEvent>>

  suspend fun saveLifeEvent(
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String? = null,
  ): LongitudinalSaveResult<LifeEvent>

  suspend fun deleteLifeEvent(eventId: String)
}
