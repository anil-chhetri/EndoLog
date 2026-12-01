package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.m4.TimelineEntry
import com.endolog.core.domain.m4.TimelineItemType
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.Comorbidity
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.PhysioLog
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.repository.LongitudinalSaveResult
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.usecase.ComputePreSurgeryBaselineSuggestionUseCase
import com.endolog.core.domain.usecase.DeleteCareTeamMemberUseCase
import com.endolog.core.domain.usecase.DeleteLifeEventUseCase
import com.endolog.core.domain.usecase.DeleteMedicationDoseUseCase
import com.endolog.core.domain.usecase.DeletePhysioLogUseCase
import com.endolog.core.domain.usecase.DeleteScanReviewUseCase
import com.endolog.core.domain.usecase.DeleteSideEffectUseCase
import com.endolog.core.domain.usecase.DeleteSurgeryUseCase
import com.endolog.core.domain.usecase.LogMedicationDoseUseCase
import com.endolog.core.domain.usecase.LogMedicationReliefUseCase
import com.endolog.core.domain.usecase.LogSideEffectUseCase
import com.endolog.core.domain.usecase.LogTreatmentDoseUseCase
import com.endolog.core.domain.usecase.ObserveCareTeamUseCase
import com.endolog.core.domain.usecase.ObserveComorbiditiesByDateUseCase
import com.endolog.core.domain.usecase.ObserveMedicationDosesUseCase
import com.endolog.core.domain.usecase.ObservePhysioLogsUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import com.endolog.core.domain.usecase.ObserveScanReviewsUseCase
import com.endolog.core.domain.usecase.ObserveSurgeriesUseCase
import com.endolog.core.domain.usecase.ObserveTimelineUseCase
import com.endolog.core.domain.usecase.ObserveTreatmentsWithAdherenceUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.PreSurgeryBaselineSuggestion
import com.endolog.core.domain.usecase.SaveCareTeamMemberUseCase
import com.endolog.core.domain.usecase.SaveLifeEventUseCase
import com.endolog.core.domain.usecase.SavePhysioLogUseCase
import com.endolog.core.domain.usecase.SaveScanReviewUseCase
import com.endolog.core.domain.usecase.SaveSurgeryUseCase
import com.endolog.core.domain.usecase.SaveTreatmentUseCase
import com.endolog.core.domain.usecase.SetMedicationReminderScheduledUseCase
import com.endolog.core.domain.usecase.ToggleComorbidityFlareUseCase
import com.endolog.core.domain.usecase.TreatmentWithAdherence
import com.endolog.core.domain.usecase.UpdateFertilityStatusUseCase
import com.example.notifications.ReliefReminderConstants
import com.example.notifications.ReliefReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TimelineSection {
  TIMELINE,
  TREATMENTS,
  RESCUE_MEDS,
  SURGERY_SCANS,
  CARE_HEALTH,
}

data class TimelineUiState(
  val todayDate: LocalDate,
  val activeSection: TimelineSection = TimelineSection.TIMELINE,
  val selectedTimelineFilter: TimelineItemType? = null,
  val timelineEntries: List<TimelineEntry> = emptyList(),
  val treatments: List<TreatmentWithAdherence> = emptyList(),
  val medicationDoses: List<MedicationDose> = emptyList(),
  val surgeries: List<Surgery> = emptyList(),
  val scanReviews: List<ScanReview> = emptyList(),
  val careTeamMembers: List<CareTeamMember> = emptyList(),
  val physioLogs: List<PhysioLog> = emptyList(),
  val todayComorbidities: Map<ComorbidityType, Comorbidity> = emptyMap(),
  val profile: Profile? = null,
  val visibilityState: VisibilityState? = null,
  val baselineSuggestion: PreSurgeryBaselineSuggestion? = null,
  val dialogValidationError: String? = null,
  val feedbackMessage: String? = null,
)

private data class TimelineLocalUiState(
  val activeSection: TimelineSection = TimelineSection.TIMELINE,
  val selectedTimelineFilter: TimelineItemType? = null,
  val baselineSuggestion: PreSurgeryBaselineSuggestion? = null,
  val dialogValidationError: String? = null,
  val feedbackMessage: String? = null,
)

private data class TimelineCoreBatch(
  val timelineEntries: List<TimelineEntry>,
  val treatments: List<TreatmentWithAdherence>,
  val medicationDoses: List<MedicationDose>,
  val surgeries: List<Surgery>,
  val scanReviews: List<ScanReview>,
)

private data class TimelineCareBatch(
  val careTeamMembers: List<CareTeamMember>,
  val physioLogs: List<PhysioLog>,
  val todayComorbidities: List<Comorbidity>,
  val profile: Profile?,
  val visibilityState: VisibilityState?,
)

@HiltViewModel
class TimelineViewModel @Inject constructor(
  observeTimelineUseCase: ObserveTimelineUseCase,
  observeTreatmentsWithAdherenceUseCase: ObserveTreatmentsWithAdherenceUseCase,
  observeMedicationDosesUseCase: ObserveMedicationDosesUseCase,
  observeSurgeriesUseCase: ObserveSurgeriesUseCase,
  observeScanReviewsUseCase: ObserveScanReviewsUseCase,
  observeCareTeamUseCase: ObserveCareTeamUseCase,
  observePhysioLogsUseCase: ObservePhysioLogsUseCase,
  observeComorbiditiesByDateUseCase: ObserveComorbiditiesByDateUseCase,
  observeProfileUseCase: ObserveProfileUseCase,
  observeVisibilityStateUseCase: ObserveVisibilityStateUseCase,
  private val saveTreatmentUseCase: SaveTreatmentUseCase,
  private val logTreatmentDoseUseCase: LogTreatmentDoseUseCase,
  private val logSideEffectUseCase: LogSideEffectUseCase,
  private val deleteSideEffectUseCase: DeleteSideEffectUseCase,
  private val logMedicationDoseUseCase: LogMedicationDoseUseCase,
  private val logMedicationReliefUseCase: LogMedicationReliefUseCase,
  private val setMedicationReminderScheduledUseCase: SetMedicationReminderScheduledUseCase,
  private val deleteMedicationDoseUseCase: DeleteMedicationDoseUseCase,
  private val computePreSurgeryBaselineSuggestionUseCase: ComputePreSurgeryBaselineSuggestionUseCase,
  private val saveSurgeryUseCase: SaveSurgeryUseCase,
  private val deleteSurgeryUseCase: DeleteSurgeryUseCase,
  private val saveScanReviewUseCase: SaveScanReviewUseCase,
  private val deleteScanReviewUseCase: DeleteScanReviewUseCase,
  private val saveCareTeamMemberUseCase: SaveCareTeamMemberUseCase,
  private val deleteCareTeamMemberUseCase: DeleteCareTeamMemberUseCase,
  private val savePhysioLogUseCase: SavePhysioLogUseCase,
  private val deletePhysioLogUseCase: DeletePhysioLogUseCase,
  private val toggleComorbidityFlareUseCase: ToggleComorbidityFlareUseCase,
  private val updateFertilityStatusUseCase: UpdateFertilityStatusUseCase,
  private val saveLifeEventUseCase: SaveLifeEventUseCase,
  private val deleteLifeEventUseCase: DeleteLifeEventUseCase,
  private val reliefReminderScheduler: ReliefReminderScheduler,
  private val clock: Clock,
) : ViewModel() {

  private val todayDate: LocalDate
    get() = LocalDate.now(clock)

  private val localState = MutableStateFlow(TimelineLocalUiState())

  private val coreBatchFlow =
    combine(
      observeTimelineUseCase(),
      observeTreatmentsWithAdherenceUseCase(),
      observeMedicationDosesUseCase(),
      observeSurgeriesUseCase(),
      observeScanReviewsUseCase(),
    ) { timeline, treatments, meds, surgeries, scans ->
      TimelineCoreBatch(
        timelineEntries = timeline,
        treatments = treatments,
        medicationDoses = meds,
        surgeries = surgeries,
        scanReviews = scans,
      )
    }

  private val careBatchFlow =
    combine(
      observeCareTeamUseCase(),
      observePhysioLogsUseCase(),
      observeComorbiditiesByDateUseCase(todayDate),
      observeProfileUseCase(),
      observeVisibilityStateUseCase(),
    ) { careTeam, physioLogs, comorbidities, profile, visibility ->
      TimelineCareBatch(
        careTeamMembers = careTeam,
        physioLogs = physioLogs,
        todayComorbidities = comorbidities,
        profile = profile,
        visibilityState = visibility,
      )
    }

  val uiState: StateFlow<TimelineUiState> =
    combine(coreBatchFlow, careBatchFlow, localState) { core, care, local ->
      val filteredTimeline =
        if (local.selectedTimelineFilter == null) {
          core.timelineEntries
        } else {
          core.timelineEntries.filter { it.type == local.selectedTimelineFilter }
        }
      TimelineUiState(
        todayDate = todayDate,
        activeSection = local.activeSection,
        selectedTimelineFilter = local.selectedTimelineFilter,
        timelineEntries = filteredTimeline,
        treatments = core.treatments,
        medicationDoses = core.medicationDoses,
        surgeries = core.surgeries,
        scanReviews = core.scanReviews,
        careTeamMembers = care.careTeamMembers,
        physioLogs = care.physioLogs,
        todayComorbidities = care.todayComorbidities.associateBy { it.conditionType },
        profile = care.profile,
        visibilityState = care.visibilityState,
        baselineSuggestion = local.baselineSuggestion,
        dialogValidationError = local.dialogValidationError,
        feedbackMessage = local.feedbackMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = TimelineUiState(todayDate = todayDate),
    )

  fun selectSection(section: TimelineSection) {
    localState.update { it.copy(activeSection = section, feedbackMessage = null) }
  }

  fun selectTimelineFilter(type: TimelineItemType?) {
    localState.update { it.copy(selectedTimelineFilter = type) }
  }

  fun clearDialogError() {
    localState.update { it.copy(dialogValidationError = null) }
  }

  fun clearFeedbackMessage() {
    localState.update { it.copy(feedbackMessage = null) }
  }

  // ---- T16: Treatments + Adherence + Side Effects ----

  fun saveTreatment(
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
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveTreatmentUseCase(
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
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(
              dialogValidationError = null,
              feedbackMessage = if (existingId == null) "Treatment saved." else "Treatment updated.",
            )
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun logTreatmentDose(
    treatmentId: String,
    status: DoseEventStatus,
    date: LocalDate = todayDate,
  ) {
    viewModelScope.launch {
      logTreatmentDoseUseCase(treatmentId = treatmentId, date = date, status = status)
      val statusLabel =
        when (status) {
          DoseEventStatus.TAKEN -> "Logged dose taken."
          DoseEventStatus.MISSED -> "Logged missed dose."
          DoseEventStatus.CYCLIC_GAP -> "Logged cyclic gap day."
        }
      localState.update { it.copy(feedbackMessage = statusLabel) }
    }
  }

  fun logSideEffect(
    treatmentId: String,
    sideEffectType: SideEffectType,
    severity: Int,
    date: LocalDate = todayDate,
    note: String?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          logSideEffectUseCase(
            treatmentId = treatmentId,
            sideEffectType = sideEffectType,
            severity = severity,
            date = date,
            note = note,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(dialogValidationError = null, feedbackMessage = "Side effect logged.")
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deleteSideEffect(eventId: String) {
    viewModelScope.launch {
      deleteSideEffectUseCase(eventId)
      localState.update { it.copy(feedbackMessage = "Side effect removed.") }
    }
  }

  // ---- T17: Rescue Meds + Delayed Relief Reminder ----

  fun logMedicationDose(
    drugName: String,
    doseText: String,
    takenAt: LocalDateTime = LocalDateTime.now(clock),
    timing: MedicationTiming,
    reliefScore: Int?,
    scheduleReminder: Boolean,
    reminderDelayMinutes: Long = ReliefReminderConstants.DEFAULT_DELAY_MINUTES,
    notificationPermissionGranted: Boolean,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          logMedicationDoseUseCase(
            drugName = drugName,
            doseText = doseText,
            takenAt = takenAt,
            timing = timing,
            reliefScore = reliefScore,
            reminderScheduled = false,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          val savedDose = result.value
          var feedback = "Rescue dose saved."
          if (scheduleReminder) {
            if (!notificationPermissionGranted) {
              feedback = "Rescue dose saved. Notification permission was declined, so no reminder was scheduled."
            } else {
              val scheduled = reliefReminderScheduler.scheduleReminder(savedDose.id, reminderDelayMinutes)
              setMedicationReminderScheduledUseCase(savedDose.id, scheduled)
              feedback =
                if (scheduled) {
                  "Rescue dose saved with a gentle check-in reminder in $reminderDelayMinutes min."
                } else {
                  "Rescue dose saved. Reminder could not be scheduled on this device."
                }
            }
          }
          localState.update {
            it.copy(dialogValidationError = null, feedbackMessage = feedback)
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun logMedicationRelief(
    doseId: String,
    reliefScore: Int,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (val result = logMedicationReliefUseCase(doseId, reliefScore)) {
        is LongitudinalSaveResult.Saved -> {
          reliefReminderScheduler.cancelReminder(doseId)
          localState.update {
            it.copy(dialogValidationError = null, feedbackMessage = "Relief score saved for dose.")
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deleteMedicationDose(doseId: String) {
    viewModelScope.launch {
      reliefReminderScheduler.cancelReminder(doseId)
      deleteMedicationDoseUseCase(doseId)
      localState.update { it.copy(feedbackMessage = "Rescue dose deleted.") }
    }
  }

  // ---- T18: Surgeries + Scan / Review ----

  fun loadPreSurgeryBaselineSuggestion(surgeryDate: LocalDate) {
    viewModelScope.launch {
      val suggestion = computePreSurgeryBaselineSuggestionUseCase(surgeryDate)
      localState.update { it.copy(baselineSuggestion = suggestion) }
    }
  }

  fun saveSurgery(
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
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveSurgeryUseCase(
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
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(
              dialogValidationError = null,
              feedbackMessage = "Surgery record saved with frozen pre-surgery baseline.",
            )
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deleteSurgery(surgeryId: String) {
    viewModelScope.launch {
      deleteSurgeryUseCase(surgeryId)
      localState.update { it.copy(feedbackMessage = "Surgery record deleted.") }
    }
  }

  fun saveScanReview(
    existingId: String?,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int?,
    findingsNotes: String?,
    nextReviewDate: LocalDate?,
    escalationPlan: String?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveScanReviewUseCase(
            existingId = existingId,
            date = date,
            reviewType = reviewType,
            cystSizeMm = cystSizeMm,
            findingsNotes = findingsNotes,
            nextReviewDate = nextReviewDate,
            escalationPlan = escalationPlan,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(dialogValidationError = null, feedbackMessage = "Scan / review saved.")
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deleteScanReview(scanReviewId: String) {
    viewModelScope.launch {
      deleteScanReviewUseCase(scanReviewId)
      localState.update { it.copy(feedbackMessage = "Scan / review deleted.") }
    }
  }

  // ---- T19: Care Team + Physio + Comorbidities + Fertility Status ----

  fun saveCareTeamMember(
    existingId: String?,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate?,
    notes: String?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveCareTeamMemberUseCase(
            existingId = existingId,
            role = role,
            clinicianOrClinicName = clinicianOrClinicName,
            lastContactDate = lastContactDate,
            notes = notes,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(dialogValidationError = null, feedbackMessage = "Care team member saved.")
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deleteCareTeamMember(memberId: String) {
    viewModelScope.launch {
      deleteCareTeamMemberUseCase(memberId)
      localState.update { it.copy(feedbackMessage = "Care team member deleted.") }
    }
  }

  fun savePhysioLog(
    existingId: String?,
    date: LocalDate,
    tightnessLevel: Int?,
    painWithExam: Int?,
    exercisesDone: Boolean,
    response: PhysioResponse?,
    notes: String?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          savePhysioLogUseCase(
            existingId = existingId,
            date = date,
            tightnessLevel = tightnessLevel,
            painWithExam = painWithExam,
            exercisesDone = exercisesDone,
            response = response,
            notes = notes,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(
              dialogValidationError = null,
              feedbackMessage =
                if (existingId == null) {
                  "Pelvic physio session saved."
                } else {
                  "Pelvic physio session updated."
                },
            )
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deletePhysioLog(logId: String) {
    viewModelScope.launch {
      deletePhysioLogUseCase(logId)
      localState.update { it.copy(feedbackMessage = "Pelvic physio session deleted.") }
    }
  }

  fun toggleComorbidityFlare(
    conditionType: ComorbidityType,
    isFlaring: Boolean,
    date: LocalDate = todayDate,
  ) {
    viewModelScope.launch {
      toggleComorbidityFlareUseCase(
        date = date,
        conditionType = conditionType,
        isFlaring = isFlaring,
      )
    }
  }

  fun updateFertilityStatus(status: FertilityStatus) {
    viewModelScope.launch {
      updateFertilityStatusUseCase(status)
      localState.update {
        it.copy(feedbackMessage = "Fertility status updated (existing treatments preserved).")
      }
    }
  }

  // ---- T20: Life Events ----

  fun saveLifeEvent(
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveLifeEventUseCase(
            date = date,
            title = title,
            eventType = eventType,
            note = note,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(dialogValidationError = null, feedbackMessage = "Life event added to timeline.")
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update { it.copy(dialogValidationError = result.reason) }
        }
      }
    }
  }

  fun deleteLifeEvent(eventId: String) {
    viewModelScope.launch {
      deleteLifeEventUseCase(eventId)
      localState.update { it.copy(feedbackMessage = "Life event deleted.") }
    }
  }
}
