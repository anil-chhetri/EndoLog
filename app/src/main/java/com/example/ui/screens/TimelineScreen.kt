package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.m4.TimelineItemType
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.PhysioLog
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import com.example.R
import com.example.ui.TimelineSection
import com.example.ui.TimelineUiState
import com.example.ui.components.CareComorbiditiesCard
import com.example.ui.components.CareFertilityStatusCard
import com.example.ui.components.CareTeamEditorDialog
import com.example.ui.components.CareTeamMemberCard
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogChip
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.LifeEventDialog
import com.example.ui.components.LogReliefLaterDialog
import com.example.ui.components.PhysioLogCard
import com.example.ui.components.PhysioLogDialog
import com.example.ui.components.RescueMedicationCard
import com.example.ui.components.RescueMedicationDialog
import com.example.ui.components.ScanReviewCard
import com.example.ui.components.ScanReviewEditorDialog
import com.example.ui.components.SideEffectDialog
import com.example.ui.components.SurgeryCard
import com.example.ui.components.SurgeryEditorDialog
import com.example.ui.components.TimelineEntryCard
import com.example.ui.components.TreatmentCard
import com.example.ui.components.TreatmentEditorDialog
import com.example.ui.components.timelineTypeLabel
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.LocalEndoLogSpacing
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(
  uiState: TimelineUiState,
  onSelectSection: (TimelineSection) -> Unit,
  onSelectTimelineFilter: (TimelineItemType?) -> Unit,
  onClearDialogError: () -> Unit,
  onOpenExportPrep: () -> Unit,
  onEditCheckInDate: (LocalDate) -> Unit = {},
  // T16
  onSaveTreatment: (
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
  ) -> Unit,
  onSetTreatmentDoseLogDate: (LocalDate) -> Unit = {},
  onPreviousTreatmentDoseDate: () -> Unit = {},
  onResetTreatmentDoseDateToToday: () -> Unit = {},
  onLogTreatmentDose: (String, DoseEventStatus, LocalDate) -> Unit,
  onLogSideEffect: (String, SideEffectType, Int, LocalDate, String?, () -> Unit) -> Unit,
  onDeleteSideEffect: (String) -> Unit,
  // T17
  onLogMedicationDose: (
    drugName: String,
    doseText: String,
    takenDate: LocalDate,
    timing: MedicationTiming,
    reliefScore: Int?,
    scheduleReminder: Boolean,
    delayMinutes: Long,
    notificationPermissionGranted: Boolean,
    onSuccess: () -> Unit,
  ) -> Unit,
  onLogMedicationRelief: (String, Int, () -> Unit) -> Unit,
  onDeleteMedicationDose: (String) -> Unit,
  // T18
  onRequestBaselineSuggestion: (LocalDate) -> Unit,
  onSaveSurgery: (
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
  ) -> Unit,
  onDeleteSurgery: (String) -> Unit,
  onSaveScanReview: (
    existingId: String?,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int?,
    findingsNotes: String?,
    nextReviewDate: LocalDate?,
    escalationPlan: String?,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteScanReview: (String) -> Unit,
  // T19
  onSaveCareTeamMember: (
    existingId: String?,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate?,
    notes: String?,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteCareTeamMember: (String) -> Unit,
  onSavePhysioLog: (
    existingId: String?,
    date: LocalDate,
    tightnessLevel: Int?,
    painWithExam: Int?,
    exercisesDone: Boolean,
    response: PhysioResponse?,
    notes: String?,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeletePhysioLog: (String) -> Unit,
  onToggleComorbidityFlare: (ComorbidityType, Boolean, LocalDate) -> Unit,
  onSetComorbidityDate: (LocalDate) -> Unit = {},
  onPreviousComorbidityDate: () -> Unit = {},
  onResetComorbidityDateToToday: () -> Unit = {},
  onUpdateFertilityStatus: (FertilityStatus) -> Unit,
  // T20
  onSaveLifeEvent: (LocalDate, String, LifeEventType, String?, () -> Unit) -> Unit,
  onDeleteLifeEvent: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  var showTreatmentDialog by rememberSaveable { mutableStateOf(false) }
  var editingTreatmentId by rememberSaveable { mutableStateOf<String?>(null) }
  var sideEffectTargetTreatmentId by rememberSaveable { mutableStateOf<String?>(null) }

  var showRescueMedDialog by rememberSaveable { mutableStateOf(false) }
  var reliefTargetDoseId by rememberSaveable { mutableStateOf<String?>(null) }

  var showSurgeryDialog by rememberSaveable { mutableStateOf(false) }
  var editingSurgeryId by rememberSaveable { mutableStateOf<String?>(null) }

  var showScanDialog by rememberSaveable { mutableStateOf(false) }
  var editingScanId by rememberSaveable { mutableStateOf<String?>(null) }

  var showCareTeamDialog by rememberSaveable { mutableStateOf(false) }
  var editingCareMemberId by rememberSaveable { mutableStateOf<String?>(null) }

  var showPhysioDialog by rememberSaveable { mutableStateOf(false) }
  var editingPhysioId by rememberSaveable { mutableStateOf<String?>(null) }
  var showLifeEventDialog by rememberSaveable { mutableStateOf(false) }

  val editingTreatment: Treatment? =
    editingTreatmentId?.let { id -> uiState.treatments.firstOrNull { it.treatment.id == id }?.treatment }
  val sideEffectTreatment: Treatment? =
    sideEffectTargetTreatmentId?.let { id -> uiState.treatments.firstOrNull { it.treatment.id == id }?.treatment }
  val reliefTargetDose: MedicationDose? =
    reliefTargetDoseId?.let { id -> uiState.medicationDoses.firstOrNull { it.id == id } }
  val editingSurgery: Surgery? =
    editingSurgeryId?.let { id -> uiState.surgeries.firstOrNull { it.id == id } }
  val editingScan: ScanReview? =
    editingScanId?.let { id -> uiState.scanReviews.firstOrNull { it.id == id } }
  val editingCareMember: CareTeamMember? =
    editingCareMemberId?.let { id -> uiState.careTeamMembers.firstOrNull { it.id == id } }
  val editingPhysio: PhysioLog? =
    editingPhysioId?.let { id -> uiState.physioLogs.firstOrNull { it.id == id } }

  if (showTreatmentDialog) {
    TreatmentEditorDialog(
      existing = editingTreatment,
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { existingId, name, dose, regimen, active, gap, start, end, reason, isActive ->
        onSaveTreatment(existingId, name, dose, regimen, active, gap, start, end, reason, isActive) {
          showTreatmentDialog = false
          editingTreatmentId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        showTreatmentDialog = false
        editingTreatmentId = null
      },
    )
  }

  if (sideEffectTreatment != null) {
    SideEffectDialog(
      treatmentName = sideEffectTreatment.name,
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { type, severity, date, note ->
        onLogSideEffect(sideEffectTreatment.id, type, severity, date, note) {
          sideEffectTargetTreatmentId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        sideEffectTargetTreatmentId = null
      },
    )
  }

  if (showRescueMedDialog) {
    RescueMedicationDialog(
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { drug, doseText, takenDate, timing, reliefScore, scheduleReminder, delayMinutes, granted ->
        onLogMedicationDose(
          drug,
          doseText,
          takenDate,
          timing,
          reliefScore,
          scheduleReminder,
          delayMinutes,
          granted,
        ) {
          showRescueMedDialog = false
        }
      },
      onDismiss = {
        onClearDialogError()
        showRescueMedDialog = false
      },
    )
  }

  if (reliefTargetDose != null) {
    LogReliefLaterDialog(
      doseTitle = "${reliefTargetDose.drugName} (${reliefTargetDose.doseText})",
      validationError = uiState.dialogValidationError,
      onSave = { score ->
        onLogMedicationRelief(reliefTargetDose.id, score) {
          reliefTargetDoseId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        reliefTargetDoseId = null
      },
    )
  }

  if (showSurgeryDialog) {
    SurgeryEditorDialog(
      existing = editingSurgery,
      todayDate = uiState.todayDate,
      baselineSuggestion = uiState.baselineSuggestion,
      validationError = uiState.dialogValidationError,
      onRequestBaselineSuggestion = onRequestBaselineSuggestion,
      onSave = { id, date, proc, findings, lesions, cyst, adhesions, recovery, pain, impact, goodRate ->
        onSaveSurgery(
          id,
          date,
          proc,
          findings,
          lesions,
          cyst,
          adhesions,
          recovery,
          pain,
          impact,
          goodRate,
        ) {
          showSurgeryDialog = false
          editingSurgeryId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        showSurgeryDialog = false
        editingSurgeryId = null
      },
    )
  }

  if (showScanDialog) {
    ScanReviewEditorDialog(
      existing = editingScan,
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { id, date, type, cystMm, notes, nextDate, plan ->
        onSaveScanReview(id, date, type, cystMm, notes, nextDate, plan) {
          showScanDialog = false
          editingScanId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        showScanDialog = false
        editingScanId = null
      },
    )
  }

  if (showCareTeamDialog) {
    CareTeamEditorDialog(
      existing = editingCareMember,
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { id, role, name, lastContact, notes ->
        onSaveCareTeamMember(id, role, name, lastContact, notes) {
          showCareTeamDialog = false
          editingCareMemberId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        showCareTeamDialog = false
        editingCareMemberId = null
      },
    )
  }

  if (showPhysioDialog) {
    PhysioLogDialog(
      existing = editingPhysio,
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { id, date, tightness, examPain, exercisesDone, response, notes ->
        onSavePhysioLog(id, date, tightness, examPain, exercisesDone, response, notes) {
          showPhysioDialog = false
          editingPhysioId = null
        }
      },
      onDismiss = {
        onClearDialogError()
        showPhysioDialog = false
        editingPhysioId = null
      },
    )
  }

  if (showLifeEventDialog) {
    LifeEventDialog(
      todayDate = uiState.todayDate,
      validationError = uiState.dialogValidationError,
      onSave = { date, title, eventType, note ->
        onSaveLifeEvent(date, title, eventType, note) {
          showLifeEventDialog = false
        }
      },
      onDismiss = {
        onClearDialogError()
        showLifeEventDialog = false
      },
    )
  }

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("timeline_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "timeline_header_actions") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.timeline_header_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.timeline_header_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                onClearDialogError()
                showLifeEventDialog = true
              },
              shape = EndoLogButtonShape,
              modifier =
                Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("timeline_add_life_event_button"),
            ) {
              Text(stringResource(R.string.action_plus_life_event))
            }
            OutlinedButton(
              onClick = onOpenExportPrep,
              shape = EndoLogButtonShape,
              modifier =
                Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("timeline_open_export_button"),
            ) {
              Text(stringResource(R.string.timeline_action_export_prep))
            }
          }
          if (!uiState.feedbackMessage.isNullOrBlank()) {
            Text(
              text = uiState.feedbackMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("timeline_feedback_banner"),
            )
          }
        }
      }

      item(key = "timeline_section_tabs") {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          EndoLogChip(
            label = "Timeline",
            selected = uiState.activeSection == TimelineSection.TIMELINE,
            onClick = { onSelectSection(TimelineSection.TIMELINE) },
            tag = "timeline_tab_timeline",
          )
          EndoLogChip(
            label = "Treatments",
            selected = uiState.activeSection == TimelineSection.TREATMENTS,
            onClick = { onSelectSection(TimelineSection.TREATMENTS) },
            tag = "timeline_tab_treatments",
          )
          EndoLogChip(
            label = "Rescue Meds",
            selected = uiState.activeSection == TimelineSection.RESCUE_MEDS,
            onClick = { onSelectSection(TimelineSection.RESCUE_MEDS) },
            tag = "timeline_tab_meds",
          )
          EndoLogChip(
            label = "Surgery & Scans",
            selected = uiState.activeSection == TimelineSection.SURGERY_SCANS,
            onClick = { onSelectSection(TimelineSection.SURGERY_SCANS) },
            tag = "timeline_tab_surgery_scans",
          )
          EndoLogChip(
            label = "Care & Health",
            selected = uiState.activeSection == TimelineSection.CARE_HEALTH,
            onClick = { onSelectSection(TimelineSection.CARE_HEALTH) },
            tag = "timeline_tab_care_health",
          )
        }
      }

      when (uiState.activeSection) {
        TimelineSection.TIMELINE -> {
          item(key = "timeline_type_filters") {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              EndoLogChip(
                label = "All",
                selected = uiState.selectedTimelineFilter == null,
                onClick = { onSelectTimelineFilter(null) },
                tag = "timeline_filter_all",
              )
              listOf(
                TimelineItemType.CHECK_IN,
                TimelineItemType.TREATMENT,
                TimelineItemType.MEDICATION_DOSE,
                TimelineItemType.SURGERY,
                TimelineItemType.SCAN_REVIEW,
                TimelineItemType.PHYSIO,
                TimelineItemType.COMORBIDITY,
                TimelineItemType.LIFE_EVENT,
              ).forEach { filterType ->
                EndoLogChip(
                  label = timelineTypeLabel(filterType),
                  selected = uiState.selectedTimelineFilter == filterType,
                  onClick = { onSelectTimelineFilter(filterType) },
                  tag = "timeline_filter_${filterType.name.lowercase()}",
                )
              }
            }
          }

          if (uiState.timelineEntries.isEmpty()) {
            item(key = "timeline_empty_state") {
              EndoLogCard(modifier = Modifier.testTag("timeline_empty_card")) {
                Text(
                  text = stringResource(R.string.timeline_empty_title),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.timeline_empty_body),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.timelineEntries,
              key = { _, item -> item.id },
            ) { index, entry ->
              TimelineEntryCard(
                entry = entry,
                index = index,
                onDeleteLifeEvent = onDeleteLifeEvent,
                onEditCheckInDate = onEditCheckInDate,
              )
            }
          }
        }

        TimelineSection.TREATMENTS -> {
          item(key = "treatments_add") {
            EndoLogPrimaryButton(
              text = stringResource(R.string.treatment_add_button),
              onClick = {
                onClearDialogError()
                editingTreatmentId = null
                showTreatmentDialog = true
              },
              tag = "treatment_add_button",
            )
          }
          if (uiState.treatments.isNotEmpty()) {
            item(key = "treatments_dose_date_bar") {
              val isDoseToday = uiState.treatmentDoseLogDate == uiState.todayDate
              var doseDateInput by rememberSaveable(uiState.treatmentDoseLogDate.toString()) {
                mutableStateOf(uiState.treatmentDoseLogDate.toString())
              }
              var doseDateError by rememberSaveable(uiState.treatmentDoseLogDate.toString()) {
                mutableStateOf<String?>(null)
              }
              EndoLogCard(modifier = Modifier.testTag("treatment_dose_date_card")) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text =
                      if (isDoseToday) {
                        "Dose log date: Today (${uiState.treatmentDoseLogDate})"
                      } else {
                        "Dose log date: ${uiState.treatmentDoseLogDate}"
                      },
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).testTag("treatment_dose_date_label"),
                  )
                  if (!isDoseToday) {
                    TextButton(
                      onClick = onResetTreatmentDoseDateToToday,
                      modifier =
                        Modifier
                          .defaultMinSize(minHeight = 48.dp)
                          .minimumInteractiveComponentSize()
                          .testTag("treatment_dose_today_button"),
                    ) {
                      Text("Today")
                    }
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = doseDateInput,
                    onValueChange = { raw ->
                      doseDateInput = raw
                      val parsed = runCatching { LocalDate.parse(raw.trim()) }.getOrNull()
                      when {
                        parsed == null -> doseDateError = "Use YYYY-MM-DD"
                        parsed.isAfter(uiState.todayDate) -> doseDateError = "Cannot be future date"
                        else -> {
                          doseDateError = null
                          onSetTreatmentDoseLogDate(parsed)
                        }
                      }
                    },
                    label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
                    singleLine = true,
                    isError = doseDateError != null,
                    modifier = Modifier.weight(1f).testTag("treatment_dose_date_input"),
                  )
                  OutlinedButton(
                    onClick = onPreviousTreatmentDoseDate,
                    shape = EndoLogButtonShape,
                    modifier =
                      Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("treatment_dose_prev_day_button"),
                  ) {
                    Text("-1d")
                  }
                }
                doseDateError?.let { error ->
                  Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("treatment_dose_date_error"),
                  )
                }
              }
            }
          }
          if (uiState.treatments.isEmpty()) {
            item(key = "treatments_empty") {
              EndoLogCard(modifier = Modifier.testTag("treatments_empty_card")) {
                Text("No treatments added yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Add continuous, cyclic, or as-needed treatments. Adherence shows your exact taken/expected denominator — never bare percentages.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.treatments,
              key = { _, item -> item.treatment.id },
            ) { index, item ->
              TreatmentCard(
                item = item,
                index = index,
                onLogDose = { status ->
                  onLogTreatmentDose(item.treatment.id, status, uiState.treatmentDoseLogDate)
                },
                onEditClick = { treatment ->
                  onClearDialogError()
                  editingTreatmentId = treatment.id
                  showTreatmentDialog = true
                },
                onLogSideEffectClick = { treatment ->
                  onClearDialogError()
                  sideEffectTargetTreatmentId = treatment.id
                },
                onDeleteSideEffect = onDeleteSideEffect,
              )
            }
          }
        }

        TimelineSection.RESCUE_MEDS -> {
          item(key = "meds_add") {
            EndoLogPrimaryButton(
              text = stringResource(R.string.med_add_button),
              onClick = {
                onClearDialogError()
                showRescueMedDialog = true
              },
              tag = "rescue_med_add_button",
            )
          }
          if (uiState.medicationDoses.isEmpty()) {
            item(key = "meds_empty") {
              EndoLogCard(modifier = Modifier.testTag("rescue_meds_empty_card")) {
                Text("No rescue doses logged yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Log multiple pain medication doses per day without affecting daily summaries. Optional delayed reminders use neutral lock-screen copy.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.medicationDoses,
              key = { _, item -> item.id },
            ) { index, dose ->
              RescueMedicationCard(
                dose = dose,
                index = index,
                onLogReliefClick = { selected ->
                  onClearDialogError()
                  reliefTargetDoseId = selected.id
                },
                onDeleteClick = onDeleteMedicationDose,
              )
            }
          }
        }

        TimelineSection.SURGERY_SCANS -> {
          item(key = "surgery_scans_actions") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              EndoLogPrimaryButton(
                text = "Add Surgery",
                onClick = {
                  onClearDialogError()
                  editingSurgeryId = null
                  showSurgeryDialog = true
                },
                tag = "surgery_add_button",
                modifier = Modifier.weight(1f),
              )
              EndoLogSecondaryButton(
                text = "Add Scan / Review",
                onClick = {
                  onClearDialogError()
                  editingScanId = null
                  showScanDialog = true
                },
                tag = "scan_add_button",
                modifier = Modifier.weight(1f),
              )
            }
          }
          if (uiState.surgeries.isEmpty()) {
            item(key = "surgeries_empty") {
              EndoLogCard(modifier = Modifier.testTag("surgeries_empty_card")) {
                Text("No surgeries logged yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "If you have had surgery or are preparing for one, add it here with a frozen pre-surgery baseline that later check-ins will never overwrite.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.surgeries,
              key = { _, s -> s.id },
            ) { index, surgery ->
              SurgeryCard(
                surgery = surgery,
                index = index,
                onEditClick = { selected ->
                  onClearDialogError()
                  editingSurgeryId = selected.id
                  showSurgeryDialog = true
                },
                onDeleteClick = onDeleteSurgery,
              )
            }
          }

          if (uiState.scanReviews.isEmpty()) {
            item(key = "scans_empty") {
              EndoLogCard(modifier = Modifier.testTag("scans_empty_card")) {
                Text("No scans or reviews logged yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Record ultrasounds, MRIs, or clinical reviews along with your next review date and agreed escalation plan.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.scanReviews,
              key = { _, scan -> scan.id },
            ) { index, scan ->
              ScanReviewCard(
                scan = scan,
                index = index,
                onEditClick = { selected ->
                  onClearDialogError()
                  editingScanId = selected.id
                  showScanDialog = true
                },
                onDeleteClick = onDeleteScanReview,
              )
            }
          }
        }

        TimelineSection.CARE_HEALTH -> {
          item(key = "care_fertility_section") {
            CareFertilityStatusCard(
              profile = uiState.profile,
              visibilityState = uiState.visibilityState,
              onSelectFertilityStatus = onUpdateFertilityStatus,
            )
          }

          item(key = "care_comorbidities_section") {
            CareComorbiditiesCard(
              selectedDate = uiState.selectedComorbidityDate,
              todayDate = uiState.todayDate,
              todayComorbidities = uiState.todayComorbidities,
              onToggleFlare = { condition, flaring ->
                onToggleComorbidityFlare(condition, flaring, uiState.selectedComorbidityDate)
              },
              onPreviousDay = onPreviousComorbidityDate,
              onResetToday = onResetComorbidityDateToToday,
              onSelectDate = onSetComorbidityDate,
            )
          }

          item(key = "care_team_physio_actions") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              EndoLogPrimaryButton(
                text = "Add Care Team",
                onClick = {
                  onClearDialogError()
                  editingCareMemberId = null
                  showCareTeamDialog = true
                },
                tag = "care_team_add_button",
                modifier = Modifier.weight(1f),
              )
              EndoLogSecondaryButton(
                text = "Log Physio",
                onClick = {
                  onClearDialogError()
                  editingPhysioId = null
                  showPhysioDialog = true
                },
                tag = "physio_add_button",
                modifier = Modifier.weight(1f),
              )
            }
          }

          if (uiState.careTeamMembers.isEmpty()) {
            item(key = "care_team_empty") {
              EndoLogCard(modifier = Modifier.testTag("care_team_empty_card")) {
                Text("No care team members added yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Keep your GP, gynaecologist, specialist centre, pain clinic, physio, or fertility team contacts in one offline place.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.careTeamMembers,
              key = { _, m -> m.id },
            ) { index, member ->
              CareTeamMemberCard(
                member = member,
                index = index,
                onEditClick = { selected ->
                  onClearDialogError()
                  editingCareMemberId = selected.id
                  showCareTeamDialog = true
                },
                onDeleteClick = onDeleteCareTeamMember,
              )
            }
          }

          if (uiState.physioLogs.isEmpty()) {
            item(key = "physio_empty") {
              EndoLogCard(modifier = Modifier.testTag("physio_empty_card")) {
                Text("No pelvic physio sessions logged yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "Track tightness, exam pain, home exercises, and how each session felt.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            itemsIndexed(
              items = uiState.physioLogs,
              key = { _, log -> log.id },
            ) { index, log ->
              PhysioLogCard(
                log = log,
                index = index,
                onEditClick = { selected ->
                  onClearDialogError()
                  editingPhysioId = selected.id
                  showPhysioDialog = true
                },
                onDeleteClick = onDeletePhysioLog,
              )
            }
          }
        }
      }
    }
  }
}
