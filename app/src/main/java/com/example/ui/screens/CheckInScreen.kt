package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.endolog.core.domain.checkin.CheckInOptions
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.model.VoiceNote
import com.example.R
import com.example.ui.CheckInUiState
import com.example.ui.Tier1BSection
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogChip
import com.example.ui.components.EndoLogExpandableCard
import com.example.ui.components.EndoLogFilterBar
import com.example.ui.components.EndoLogFilterOption
import com.example.ui.components.EndoLogFlareSuggestionBanner
import com.example.ui.components.EndoLogIconBadge
import com.example.ui.components.EndoLogPainBar
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogScaleSelector
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogSectionHeader
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.components.LifeEventDialog
import com.example.ui.components.ManageCustomQuestionsDialog
import com.example.ui.components.MicPermissionRationaleDialog
import com.example.ui.components.Tier2CustomQuestionsCard
import com.example.ui.components.Tier2PromptAndTagsCard
import com.example.ui.components.Tier2VoiceCaptureCard
import com.example.ui.components.TopQuestionEditorDialog
import com.example.ui.components.TrackerSectionCard
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogSpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class CheckInFocusFilter {
  ALL,
  QUICK_LOG,
  MORE_DETAILS,
  VOICE_AND_NOTES,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckInScreen(
  uiState: CheckInUiState,
  onSelectOverallPain: (Int) -> Unit,
  onTogglePainLocation: (String) -> Unit,
  onSelectFunctionImpact: (FunctionImpact) -> Unit,
  onSelectGoodDay: (Boolean) -> Unit,
  onSameAsYesterday: () -> Unit,
  onLogBadDay: () -> Unit,
  onToggleSection: (Tier1BSection) -> Unit,
  onTogglePainQuality: (String) -> Unit,
  onSelectPainPattern: (PainPattern) -> Unit,
  onSelectFatigue: (Int) -> Unit,
  onSelectBrainFog: (Boolean) -> Unit,
  onSelectBleeding: (BleedingLevel) -> Unit,
  onToggleGiSymptom: (String) -> Unit,
  onToggleBladderSymptom: (String) -> Unit,
  onSelectSleepQuality: (Int) -> Unit,
  onSelectMood: (Int) -> Unit,
  onSelectAnxiety: (Int) -> Unit,
  onSelectSexualPain: (Int) -> Unit,
  onToggleRedFlagSymptom: (
    suddenOnsetPain: Boolean?,
    faintingOrLossOfConsciousness: Boolean?,
    fever: Boolean?,
    inabilityToPassUrineOrStool: Boolean?,
    dizziness: Boolean?,
    positivePregnancyTest: Boolean?,
  ) -> Unit,
  onEnableFlareMode: () -> Unit,
  onDismissFlareSuggestion: () -> Unit,
  onDismissRedFlagPrompt: () -> Unit,
  onStartVoiceRecording: () -> Unit = {},
  onStopAndSaveVoiceRecording: () -> Unit = {},
  onCancelVoiceRecording: () -> Unit = {},
  onMicPermissionDenied: (permanentlyDenied: Boolean) -> Unit = {},
  onUseTextInsteadOfVoice: () -> Unit = {},
  onPlayOrStopVoiceNote: (VoiceNote) -> Unit = {},
  onRetryVoiceTranscription: (VoiceNote) -> Unit = {},
  onDeleteVoiceNote: (String) -> Unit = {},
  onStopAudioPlayback: () -> Unit = {},
  onFreeTextChanged: (String) -> Unit = {},
  onFlushFreeText: () -> Unit = {},
  onRotatePrompt: () -> Unit = {},
  onConfirmSuggestedTag: (String) -> Unit = {},
  onDismissSuggestedTag: (String) -> Unit = {},
  onRemoveConfirmedTag: (String) -> Unit = {},
  onPinCustomQuestion: (String, CustomAnswerType, () -> Unit) -> Unit = { _, _, _ -> },
  onUnpinCustomQuestion: (String) -> Unit = {},
  onClearCustomQuestionError: () -> Unit = {},
  onSaveCustomAnswer: (String, String) -> Unit = { _, _ -> },
  onSetTopQuestionFromPrompt: (String, () -> Unit) -> Unit = { _, _ -> },
  onClearTopQuestionFeedback: () -> Unit = {},
  onSaveLifeEventFromOverflow: (LocalDate, String, LifeEventType, String?, () -> Unit) -> Unit = { _, _, _, _, _ -> },
  onClearLifeEventFeedback: () -> Unit = {},
  onSelectToday: () -> Unit = {},
  onOpenCalendar: () -> Unit = {},
  onSaveCheckIn: () -> Unit = {},
  onTapMarkTrackerTaken: (String) -> Unit = {},
  onSetTrackerStatus: (String, TrackerStatus) -> Unit = { _, _ -> },
  onBackHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  val context = LocalContext.current
  val checkIn = uiState.selectedCheckIn
  val isEditingToday = uiState.selectedDate == uiState.todayDate
  val dateFormatted = uiState.selectedDate.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy"))

  var showMicRationaleDialog by rememberSaveable { mutableStateOf(false) }
  var showManageCustomDialog by rememberSaveable { mutableStateOf(false) }
  var showTopQuestionDialog by rememberSaveable { mutableStateOf(false) }
  var showOverflowMenu by rememberSaveable { mutableStateOf(false) }
  var showLifeEventDialog by rememberSaveable { mutableStateOf(false) }
  var focusFilter by rememberSaveable { mutableStateOf(CheckInFocusFilter.ALL) }

  val quickProgressCount =
    listOf(
      checkIn?.overallPain != null,
      checkIn?.painLocations?.isNotEmpty() == true,
      checkIn?.functionImpact != null,
      checkIn?.goodDay != null,
    ).count { it }
  val detailsProgressCount =
    listOf(
      checkIn?.painQuality?.isNotEmpty() == true || checkIn?.painPattern != null,
      checkIn?.fatigue != null || checkIn?.brainFog != null,
      checkIn?.bleeding != null,
      checkIn?.giSymptoms?.isNotEmpty() == true || checkIn?.bladderSymptoms?.isNotEmpty() == true,
      checkIn?.sleepQuality != null,
      checkIn?.mood != null || checkIn?.anxiety != null || checkIn?.sexualPain != null,
    ).count { it }
  val showQuickLogSections =
    focusFilter == CheckInFocusFilter.ALL || focusFilter == CheckInFocusFilter.QUICK_LOG
  val showMoreDetailsSections =
    focusFilter == CheckInFocusFilter.ALL || focusFilter == CheckInFocusFilter.MORE_DETAILS
  val showVoiceAndNotesSections =
    focusFilter == CheckInFocusFilter.ALL || focusFilter == CheckInFocusFilter.VOICE_AND_NOTES

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        onStartVoiceRecording()
      } else {
        val activity = context.findActivity()
        val shouldShowRationale =
          activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(
              activity,
              Manifest.permission.RECORD_AUDIO,
            )
        onMicPermissionDenied(!shouldShowRationale)
      }
    }

  DisposableEffect(Unit) {
    onDispose {
      onFlushFreeText()
      onStopAudioPlayback()
    }
  }

  uiState.activeRedFlagAssessment?.let { assessment ->
    RedFlagSafetyDialog(
      assessment = assessment,
      config = uiState.emergencyGuidanceConfig,
      onDismiss = onDismissRedFlagPrompt,
    )
  }

  if (showMicRationaleDialog) {
    MicPermissionRationaleDialog(
      onAllowClick = {
        showMicRationaleDialog = false
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      },
      onUseTextClick = {
        showMicRationaleDialog = false
        onUseTextInsteadOfVoice()
      },
      onDismiss = { showMicRationaleDialog = false },
    )
  }

  if (showManageCustomDialog) {
    ManageCustomQuestionsDialog(
      activeQuestions = uiState.activeCustomQuestions,
      errorMessage = uiState.customQuestionError,
      onPinQuestion = onPinCustomQuestion,
      onUnpinQuestion = onUnpinCustomQuestion,
      onDismiss = {
        onClearCustomQuestionError()
        showManageCustomDialog = false
      },
    )
  }

  if (showTopQuestionDialog) {
    TopQuestionEditorDialog(
      initialText = uiState.freeTextNoteInput.trim(),
      hasExistingQuestion = false,
      validationError = uiState.topQuestionValidationError,
      onSave = { entered ->
        onSetTopQuestionFromPrompt(entered) {
          showTopQuestionDialog = false
        }
      },
      onClear = { showTopQuestionDialog = false },
      onDismiss = {
        onClearTopQuestionFeedback()
        showTopQuestionDialog = false
      },
    )
  }

  if (showLifeEventDialog) {
    LifeEventDialog(
      todayDate = uiState.selectedDate,
      validationError = uiState.lifeEventValidationError,
      onSave = { date, title, type, note ->
        onSaveLifeEventFromOverflow(date, title, type, note) {
          showLifeEventDialog = false
        }
      },
      onDismiss = {
        onClearLifeEventFeedback()
        showLifeEventDialog = false
      },
    )
  }

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("checkin_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "checkin_header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            when {
              checkIn == null ->
                EndoLogStatusPill(
                  text =
                    stringResource(
                      if (isEditingToday) R.string.checkin_status_not_started
                      else R.string.checkin_status_not_started_selected,
                    ),
                  modifier = Modifier.testTag("checkin_status_pill"),
                )
              checkIn.isPartial ->
                EndoLogStatusPill(
                  text = stringResource(R.string.checkin_status_partial),
                  isPartial = true,
                  modifier = Modifier.testTag("checkin_status_pill"),
                )
              else ->
                EndoLogStatusPill(
                  text = stringResource(R.string.checkin_status_saved),
                  isSaved = true,
                  modifier = Modifier.testTag("checkin_status_pill"),
                )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (checkIn?.source == CheckInSource.FLARE_QUICK) {
                EndoLogStatusPill(
                  text = "Bad-day quick start",
                  modifier = Modifier.testTag("checkin_source_pill"),
                )
              } else if (checkIn?.source == CheckInSource.SAME_AS_YESTERDAY) {
                EndoLogStatusPill(
                  text = "Copied yesterday",
                  modifier = Modifier.testTag("checkin_source_pill"),
                )
              }
              Box {
                IconButton(
                  onClick = { showOverflowMenu = true },
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("checkin_overflow_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.cd_checkin_more_actions),
                  )
                }
                DropdownMenu(
                  expanded = showOverflowMenu,
                  onDismissRequest = { showOverflowMenu = false },
                ) {
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_plus_life_event)) },
                    onClick = {
                      showOverflowMenu = false
                      onClearLifeEventFeedback()
                      showLifeEventDialog = true
                    },
                    modifier =
                      Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("checkin_overflow_add_life_event"),
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = dateFormatted,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.weight(1f).testTag("checkin_selected_date_label"),
            )
            Text(
              text = stringResource(R.string.checkin_progress_format, quickProgressCount, detailsProgressCount),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("checkin_progress_label"),
            )
          }
          val saveStatusText =
            if (uiState.lastExplicitSaveTimeLabel != null && !uiState.hasUnsavedChangesSinceExplicitSave) {
              stringResource(R.string.checkin_save_status_saved_at, uiState.lastExplicitSaveTimeLabel)
            } else {
              stringResource(R.string.checkin_save_status_pending)
            }
          Text(
            text = "${uiState.lastLoggedLabel} · $saveStatusText",
            style = MaterialTheme.typography.bodySmall,
            color =
              if (uiState.lastExplicitSaveTimeLabel != null && !uiState.hasUnsavedChangesSinceExplicitSave) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            modifier = Modifier.testTag("checkin_last_logged_label"),
          )
          checkIn?.overallPain?.let { pain ->
            EndoLogPainBar(painScore = pain)
          }
          if (!uiState.lifeEventBannerMessage.isNullOrBlank()) {
            Text(
              text = uiState.lifeEventBannerMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("checkin_life_event_banner"),
            )
          }
        }
      }

      if (uiState.shouldSuggestFlareMode) {
        item(key = "checkin_flare_suggestion") {
          EndoLogFlareSuggestionBanner(
            onEnableFlareMode = onEnableFlareMode,
            onDismissSuggestion = onDismissFlareSuggestion,
          )
        }
      }

      item(key = "checkin_focus_filter") {
        EndoLogFilterBar(
          options =
            listOf(
              EndoLogFilterOption(
                value = CheckInFocusFilter.ALL,
                label = stringResource(R.string.checkin_filter_all),
                tag = "checkin_filter_all",
              ),
              EndoLogFilterOption(
                value = CheckInFocusFilter.QUICK_LOG,
                label = stringResource(R.string.checkin_filter_quick),
                tag = "checkin_filter_quick",
              ),
              EndoLogFilterOption(
                value = CheckInFocusFilter.MORE_DETAILS,
                label = stringResource(R.string.checkin_filter_details),
                tag = "checkin_filter_details",
              ),
              EndoLogFilterOption(
                value = CheckInFocusFilter.VOICE_AND_NOTES,
                label = stringResource(R.string.checkin_filter_voice_notes),
                tag = "checkin_filter_voice_notes",
              ),
            ),
          selectedValue = focusFilter,
          onSelect = { focusFilter = it },
        )
      }

      item(key = "checkin_window_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().testTag("checkin_window_header"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              EndoLogStatusPill(
                text =
                  stringResource(
                    if (isEditingToday) R.string.checkin_window_today_badge
                    else R.string.checkin_window_past_badge,
                  ),
                isSaved = isEditingToday,
                isPartial = !isEditingToday,
                modifier = Modifier.testTag("checkin_window_badge"),
              )
              Text(
                text = dateFormatted,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
            OutlinedButton(
              onClick = onOpenCalendar,
              shape = EndoLogButtonShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier =
                Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("checkin_open_calendar_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.checkin_open_calendar_button),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }

          if (!isEditingToday) {
            EndoLogCard(
              highlighted = true,
              modifier = Modifier.testTag("checkin_window_past_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.checkin_window_past_banner, dateFormatted),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
                TextButton(
                  onClick = onSelectToday,
                  modifier =
                    Modifier
                      .defaultMinSize(minHeight = 48.dp)
                      .minimumInteractiveComponentSize()
                      .testTag("checkin_window_jump_today_button"),
                ) {
                  Text(
                    text = stringResource(R.string.checkin_calendar_today_action),
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
              val reviewSummary = buildSelectedDayReviewSummary(checkIn)
              Text(
                text =
                  reviewSummary
                    ?: stringResource(R.string.checkin_window_past_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.testTag("checkin_selected_day_review_summary"),
              )
            }
          }
        }
      }

      if (showQuickLogSections) {
      item(key = "checkin_quick_actions") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EndoLogSecondaryButton(
              text = stringResource(R.string.checkin_same_as_yesterday),
              onClick = onSameAsYesterday,
              enabled = uiState.hasYesterdayCheckIn,
              tag = "checkin_same_as_yesterday_button",
              modifier = Modifier.weight(1f),
            )
            EndoLogSecondaryButton(
              text = stringResource(R.string.home_action_log_bad_day),
              onClick = onLogBadDay,
              tag = "checkin_log_bad_day_button",
              modifier = Modifier.weight(1f),
            )
          }
          if (!uiState.feedbackBannerMessage.isNullOrBlank()) {
            Text(
              text = uiState.feedbackBannerMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("checkin_feedback_banner"),
            )
          }
        }
      }

      item(key = "checkin_trackers") {
        TrackerSectionCard(
          entries = uiState.trackersForSelectedDate,
          tagPrefix = "checkin",
          subtitle = stringResource(R.string.tracker_section_subtitle_checkin),
          emptyMessage = stringResource(R.string.tracker_empty_checkin),
          canCreateOrManage = false,
          onTapMarkTaken = onTapMarkTrackerTaken,
          onSelectStatus = onSetTrackerStatus,
        )
      }

      // Tier 1A Quick-Log (< 60s)
      item(key = "checkin_tier1a_pain") {
        EndoLogCard(modifier = Modifier.testTag("checkin_tier1a_section")) {
          EndoLogScaleSelector(
            title = stringResource(R.string.checkin_label_overall_pain),
            selectedValue = checkIn?.overallPain,
            onSelect = onSelectOverallPain,
            tagPrefix = "checkin_pain",
            lowLabel = "0 No pain",
            highLabel = "10 Worst imaginable",
          )
        }
      }

      item(key = "checkin_tier1a_locations") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.checkin_label_top_pain_locations),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CheckInOptions.PAIN_LOCATIONS.forEach { location ->
              val selected = checkIn?.painLocations?.contains(location) == true
              EndoLogChip(
                label = location,
                selected = selected,
                onClick = { onTogglePainLocation(location) },
                tag = "checkin_location_${location.toTagSuffix()}",
              )
            }
          }
        }
      }

      item(key = "checkin_tier1a_function") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.checkin_label_function_impact),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FunctionImpact.entries.forEach { impact ->
              EndoLogChip(
                label = functionImpactLabel(impact),
                selected = checkIn?.functionImpact == impact,
                onClick = { onSelectFunctionImpact(impact) },
                tag = "checkin_function_${impact.name.lowercase()}",
              )
            }
          }
        }
      }

      item(key = "checkin_tier1a_good_day") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.checkin_label_good_day),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EndoLogChip(
              label = stringResource(R.string.checkin_yes),
              selected = checkIn?.goodDay == true,
              onClick = { onSelectGoodDay(true) },
              tag = "checkin_good_day_yes",
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
            )
            EndoLogChip(
              label = stringResource(R.string.checkin_no),
              selected = checkIn?.goodDay == false,
              onClick = { onSelectGoodDay(false) },
              tag = "checkin_good_day_no",
              modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
            )
          }
        }
      }

      // Red-Flag Urgent Symptom Check (accessible for both NORMAL and FLARE_QUICK without blocking save)
      item(key = "checkin_urgent_safety_check") {
        val rf = uiState.redFlagSymptoms
        val rfSummary =
          if (rf.hasAny()) {
            "Symptoms marked — check-in saved"
          } else {
            null
          }
        EndoLogExpandableCard(
          title = stringResource(R.string.checkin_safety_section_title),
          summary = rfSummary,
          expanded = Tier1BSection.SAFETY_CHECK in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.SAFETY_CHECK) },
          headerTag = "tier1b_header_safety_check",
          icon = Icons.Outlined.WarningAmber,
        ) {
          Text(
            text = stringResource(R.string.checkin_safety_section_helper),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EndoLogChip(
              label = "Sudden severe pelvic onset",
              selected = rf.suddenOnsetPain,
              onClick = { onToggleRedFlagSymptom(!rf.suddenOnsetPain, null, null, null, null, null) },
              tag = "redflag_chip_sudden_onset",
            )
            EndoLogChip(
              label = "Fainting / lost consciousness",
              selected = rf.faintingOrLossOfConsciousness,
              onClick = { onToggleRedFlagSymptom(null, !rf.faintingOrLossOfConsciousness, null, null, null, null) },
              tag = "redflag_chip_fainting",
            )
            EndoLogChip(
              label = "Fever",
              selected = rf.fever,
              onClick = { onToggleRedFlagSymptom(null, null, !rf.fever, null, null, null) },
              tag = "redflag_chip_fever",
            )
            EndoLogChip(
              label = "Unable to pass urine or stool",
              selected = rf.inabilityToPassUrineOrStool,
              onClick = { onToggleRedFlagSymptom(null, null, null, !rf.inabilityToPassUrineOrStool, null, null) },
              tag = "redflag_chip_unable_pass",
            )
            EndoLogChip(
              label = "Dizziness",
              selected = rf.dizziness,
              onClick = { onToggleRedFlagSymptom(null, null, null, null, !rf.dizziness, null) },
              tag = "redflag_chip_dizziness",
            )
            EndoLogChip(
              label = "Positive pregnancy test",
              selected = rf.positivePregnancyTest,
              onClick = { onToggleRedFlagSymptom(null, null, null, null, null, !rf.positivePregnancyTest) },
              tag = "redflag_chip_positive_pregnancy",
            )
          }
        }
      }

      }

      if (showMoreDetailsSections) {
      // Tier 1B Expandable Detail Cards (State-Aware)
      item(key = "checkin_tier1b_heading") {
        EndoLogSectionHeader(
          title = stringResource(R.string.checkin_section_tier1b_title),
          icon = Icons.Outlined.Tune,
          badgeText = "$detailsProgressCount / 6",
        )
      }

      item(key = "checkin_tier1b_pain_details") {
        val summary =
          listOfNotNull(
            checkIn?.painPattern?.let { painPatternLabel(it) },
            checkIn?.painQuality?.takeIf { it.isNotEmpty() }?.joinToString(", "),
          ).joinToString(" · ").ifBlank { null }
        EndoLogExpandableCard(
          title = "${stringResource(R.string.checkin_label_pain_quality)} & ${stringResource(R.string.checkin_label_pain_pattern)}",
          summary = summary,
          expanded = Tier1BSection.PAIN_DETAILS in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.PAIN_DETAILS) },
          headerTag = "tier1b_header_pain_details",
          icon = Icons.Outlined.Healing,
        ) {
          Text(
            text = stringResource(R.string.checkin_label_pain_quality),
            style = MaterialTheme.typography.titleSmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CheckInOptions.PAIN_QUALITIES.forEach { quality ->
              EndoLogChip(
                label = quality,
                selected = checkIn?.painQuality?.contains(quality) == true,
                onClick = { onTogglePainQuality(quality) },
                tag = "tier1b_quality_${quality.toTagSuffix()}",
              )
            }
          }

          Text(
            text = stringResource(R.string.checkin_label_pain_pattern),
            style = MaterialTheme.typography.titleSmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PainPattern.entries.forEach { pattern ->
              EndoLogChip(
                label = painPatternLabel(pattern),
                selected = checkIn?.painPattern == pattern,
                onClick = { onSelectPainPattern(pattern) },
                tag = "tier1b_pattern_${pattern.name.lowercase()}",
              )
            }
          }
        }
      }

      item(key = "checkin_tier1b_fatigue") {
        val summary =
          listOfNotNull(
            checkIn?.fatigue?.let { "Fatigue $it/10" },
            when (checkIn?.brainFog) {
              true -> "Brain fog: Yes"
              false -> "Brain fog: No"
              null -> null
            },
          ).joinToString(" · ").ifBlank { null }

        EndoLogExpandableCard(
          title = "${stringResource(R.string.checkin_label_fatigue)} & ${stringResource(R.string.checkin_label_brain_fog)}",
          summary = summary,
          expanded = Tier1BSection.FATIGUE_BRAIN_FOG in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.FATIGUE_BRAIN_FOG) },
          headerTag = "tier1b_header_fatigue",
          icon = Icons.Outlined.BatteryAlert,
        ) {
          EndoLogScaleSelector(
            title = stringResource(R.string.checkin_label_fatigue),
            selectedValue = checkIn?.fatigue,
            onSelect = onSelectFatigue,
            tagPrefix = "tier1b_fatigue",
            lowLabel = "0 None",
            highLabel = "10 Exhausted",
          )
          Text(
            text = stringResource(R.string.checkin_label_brain_fog),
            style = MaterialTheme.typography.titleSmall,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EndoLogChip(
              label = stringResource(R.string.checkin_yes),
              selected = checkIn?.brainFog == true,
              onClick = { onSelectBrainFog(true) },
              tag = "tier1b_brain_fog_yes",
              modifier = Modifier.weight(1f),
            )
            EndoLogChip(
              label = stringResource(R.string.checkin_no),
              selected = checkIn?.brainFog == false,
              onClick = { onSelectBrainFog(false) },
              tag = "tier1b_brain_fog_no",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      item(key = "checkin_tier1b_bleeding") {
        val visibility = uiState.visibilityState
        val bleedingSummary =
          when {
            visibility != null && !visibility.showBleedingTracking ->
              "Hidden for your profile state"
            checkIn?.bleeding != null -> bleedingLabel(checkIn.bleeding!!)
            else -> null
          }

        EndoLogExpandableCard(
          title = stringResource(R.string.checkin_label_bleeding),
          summary = bleedingSummary,
          expanded = Tier1BSection.BLEEDING in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.BLEEDING) },
          headerTag = "tier1b_header_bleeding",
          icon = Icons.Outlined.WaterDrop,
        ) {
          if (visibility != null && !visibility.showBleedingTracking) {
            Text(
              text =
                visibility.notApplicableReason
                  ?: "Bleeding prompts are hidden for your current tracking setup.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("tier1b_bleeding_hidden_notice"),
            )
          } else {
            val options =
              visibility?.availableBleedingOptions
                ?: com.endolog.core.domain.state.StateResolver.STANDARD_BLEEDING_OPTIONS
            visibility?.notApplicableReason?.let { reason ->
              Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              options.forEach { level ->
                EndoLogChip(
                  label = bleedingLabel(level),
                  selected = checkIn?.bleeding == level,
                  onClick = { onSelectBleeding(level) },
                  tag = "tier1b_bleeding_${level.name.lowercase()}",
                )
              }
            }
          }
        }
      }

      item(key = "checkin_tier1b_gi_bladder") {
        val combined =
          (checkIn?.giSymptoms.orEmpty() + checkIn?.bladderSymptoms.orEmpty())
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
        EndoLogExpandableCard(
          title = stringResource(R.string.checkin_label_gi_bladder),
          summary = combined,
          expanded = Tier1BSection.GI_BLADDER in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.GI_BLADDER) },
          headerTag = "tier1b_header_gi_bladder",
          icon = Icons.Outlined.MedicalInformation,
        ) {
          Text(
            text = stringResource(R.string.checkin_label_gi_group),
            style = MaterialTheme.typography.titleSmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CheckInOptions.GI_SYMPTOMS.forEach { symptom ->
              EndoLogChip(
                label = symptom,
                selected = checkIn?.giSymptoms?.contains(symptom) == true,
                onClick = { onToggleGiSymptom(symptom) },
                tag = "tier1b_gi_${symptom.toTagSuffix()}",
              )
            }
          }

          Text(
            text = stringResource(R.string.checkin_label_bladder_group),
            style = MaterialTheme.typography.titleSmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CheckInOptions.BLADDER_SYMPTOMS.forEach { symptom ->
              EndoLogChip(
                label = symptom,
                selected = checkIn?.bladderSymptoms?.contains(symptom) == true,
                onClick = { onToggleBladderSymptom(symptom) },
                tag = "tier1b_bladder_${symptom.toTagSuffix()}",
              )
            }
          }
        }
      }

      item(key = "checkin_tier1b_sleep") {
        EndoLogExpandableCard(
          title = stringResource(R.string.checkin_label_sleep),
          summary = checkIn?.sleepQuality?.let { "Sleep quality $it/10" },
          expanded = Tier1BSection.SLEEP in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.SLEEP) },
          headerTag = "tier1b_header_sleep",
          icon = Icons.Outlined.Bedtime,
        ) {
          EndoLogScaleSelector(
            title = stringResource(R.string.checkin_label_sleep),
            selectedValue = checkIn?.sleepQuality,
            onSelect = onSelectSleepQuality,
            tagPrefix = "tier1b_sleep",
            lowLabel = "0 Unrested",
            highLabel = "10 Restorative",
          )
        }
      }

      item(key = "checkin_tier1b_mood_optional") {
        val summary =
          listOfNotNull(
            checkIn?.mood?.let { "Mood $it/10" },
            checkIn?.anxiety?.let { "Anxiety $it/10" },
            checkIn?.sexualPain?.let { "Sexual pain $it/10" },
          ).joinToString(" · ").ifBlank { null }

        EndoLogExpandableCard(
          title = stringResource(R.string.checkin_label_mood),
          summary = summary,
          expanded = Tier1BSection.MOOD_SEXUAL_PAIN in uiState.expandedSections,
          onToggleExpand = { onToggleSection(Tier1BSection.MOOD_SEXUAL_PAIN) },
          headerTag = "tier1b_header_mood_optional",
          icon = Icons.Outlined.Psychology,
        ) {
          Text(
            text = stringResource(R.string.checkin_mood_helper),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogScaleSelector(
            title = stringResource(R.string.checkin_label_mood),
            selectedValue = checkIn?.mood,
            onSelect = onSelectMood,
            tagPrefix = "tier1b_mood",
            lowLabel = "0 Very low",
            highLabel = "10 Steady / calm",
          )
          EndoLogScaleSelector(
            title = stringResource(R.string.checkin_label_anxiety),
            selectedValue = checkIn?.anxiety,
            onSelect = onSelectAnxiety,
            tagPrefix = "tier1b_anxiety",
            lowLabel = "0 Calm",
            highLabel = "10 Intense",
          )
          EndoLogScaleSelector(
            title = stringResource(R.string.checkin_label_sexual_pain),
            selectedValue = checkIn?.sexualPain,
            onSelect = onSelectSexualPain,
            tagPrefix = "tier1b_sexual_pain",
            lowLabel = "0 None",
            highLabel = "10 Severe",
          )
        }
      }
      }

      if (showVoiceAndNotesSections) {
      item(key = "checkin_tier2_heading") {
        EndoLogSectionHeader(
          title = stringResource(R.string.tier2_section_heading),
          icon = Icons.Outlined.RecordVoiceOver,
        )
      }

      item(key = "checkin_tier2_voice") {
        Tier2VoiceCaptureCard(
          voiceNotes = uiState.voiceNotes,
          isRecording = uiState.isRecordingVoice,
          elapsedSeconds = uiState.recordingElapsedSeconds,
          playingNoteId = uiState.playingVoiceNoteId,
          voiceFeedbackMessage = uiState.voiceFeedbackMessage,
          micPermissionDeniedPermanently = uiState.micPermissionDeniedPermanently,
          onRecordClick = {
            val granted =
              ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) {
              onStartVoiceRecording()
            } else {
              showMicRationaleDialog = true
            }
          },
          onStopAndSaveClick = onStopAndSaveVoiceRecording,
          onCancelRecordingClick = onCancelVoiceRecording,
          onOpenAppSettingsClick = {
            val intent =
              Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
              )
            runCatching { context.startActivity(intent) }
          },
          onPlayOrStopNote = onPlayOrStopVoiceNote,
          onRetryTranscription = onRetryVoiceTranscription,
          onDeleteNote = onDeleteVoiceNote,
        )
      }

      item(key = "checkin_tier2_prompts_tags") {
        Tier2PromptAndTagsCard(
          activePrompt = uiState.activePrompt,
          freeTextNoteInput = uiState.freeTextNoteInput,
          suggestedTags = uiState.suggestedTags,
          confirmedTags = uiState.confirmedTags,
          topQuestionBannerMessage = uiState.topQuestionBannerMessage,
          onRotatePrompt = onRotatePrompt,
          onFreeTextChanged = onFreeTextChanged,
          onSetTopQuestionFromPrompt = {
            onClearTopQuestionFeedback()
            showTopQuestionDialog = true
          },
          onConfirmSuggestedTag = onConfirmSuggestedTag,
          onDismissSuggestedTag = onDismissSuggestedTag,
          onRemoveConfirmedTag = onRemoveConfirmedTag,
        )
      }

      item(key = "checkin_tier2_custom_questions") {
        Tier2CustomQuestionsCard(
          activeQuestions = uiState.activeCustomQuestions,
          answersByQuestionId = uiState.customAnswers,
          onManageClick = {
            onClearCustomQuestionError()
            showManageCustomDialog = true
          },
          onSaveAnswer = onSaveCustomAnswer,
        )
      }
      }

      item(key = "checkin_save_footer") {
        val isSavedExplicitly =
          !uiState.explicitSaveBannerMessage.isNullOrBlank() &&
            !uiState.hasUnsavedChangesSinceExplicitSave
        EndoLogCard(
          isHero = isSavedExplicitly,
          modifier = Modifier.testTag("checkin_save_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            EndoLogIconBadge(icon = Icons.Outlined.CheckCircle)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = stringResource(R.string.checkin_save_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.checkin_save_card_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (!uiState.explicitSaveBannerMessage.isNullOrBlank()) {
            Text(
              text = uiState.explicitSaveBannerMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("checkin_save_confirmation_banner"),
            )
          }

          EndoLogPrimaryButton(
            text = stringResource(R.string.checkin_save_button),
            onClick = onSaveCheckIn,
            tag = "checkin_save_button",
          )
        }
      }

      item(key = "checkin_back_home") {
        EndoLogSecondaryButton(
          text = stringResource(R.string.checkin_action_back_home),
          onClick = onBackHome,
          tag = "checkin_back_home_button",
        )
      }
    }
  }
}

fun functionImpactLabel(impact: FunctionImpact): String =
  when (impact) {
    FunctionImpact.NONE -> "None"
    FunctionImpact.MILD_WORK_AFFECTED -> "Mild / work affected"
    FunctionImpact.LIMITED_HOME -> "Limited at home"
    FunctionImpact.STAYED_HOME -> "Stayed home"
    FunctionImpact.BEDBOUND -> "Bedbound"
  }

fun painPatternLabel(pattern: PainPattern): String =
  when (pattern) {
    PainPattern.CYCLIC -> "Cyclic"
    PainPattern.CONSTANT -> "Constant"
    PainPattern.INTERMITTENT -> "Intermittent"
    PainPattern.POST_ACTIVITY -> "Post-activity"
  }

fun bleedingLabel(level: BleedingLevel): String =
  when (level) {
    BleedingLevel.NONE -> "None"
    BleedingLevel.SPOTTING -> "Spotting"
    BleedingLevel.LIGHT -> "Light"
    BleedingLevel.MODERATE -> "Moderate"
    BleedingLevel.HEAVY -> "Heavy"
    BleedingLevel.CLOTS -> "Clots"
    BleedingLevel.AFTER_SEX -> "After sex"
    BleedingLevel.NOT_APPLICABLE -> "Not applicable"
  }

internal fun buildSelectedDayReviewSummary(checkIn: CheckIn?): String? {
  if (checkIn == null) return null
  val parts =
    buildList {
      checkIn.overallPain?.let { add("Pain $it/10") }
      checkIn.goodDay?.let { add(if (it) "Good day" else "Tough day") }
      checkIn.functionImpact?.let { add(functionImpactLabel(it)) }
      if (checkIn.painLocations.isNotEmpty()) {
        add(checkIn.painLocations.joinToString(", "))
      }
      checkIn.fatigue?.let { add("Fatigue $it/10") }
      checkIn.bleeding?.let { add("Bleeding: ${bleedingLabel(it)}") }
      checkIn.freeTextNote?.takeIf { it.isNotBlank() }?.let { note ->
        val preview = if (note.length > 60) "${note.take(57)}..." else note
        add("Note: $preview")
      }
    }
  return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun String.toTagSuffix(): String =
  lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Preview(showBackground = true, name = "Check-In Flare Mode")
@Composable
private fun CheckInFlarePreview() {
  EndoLogTheme(flareMode = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      CheckInScreen(
        uiState = CheckInUiState(todayDate = LocalDate.of(2026, 11, 30), isFlareModeEnabled = true),
        onSelectOverallPain = {},
        onTogglePainLocation = {},
        onSelectFunctionImpact = {},
        onSelectGoodDay = {},
        onSameAsYesterday = {},
        onLogBadDay = {},
        onToggleSection = {},
        onTogglePainQuality = {},
        onSelectPainPattern = {},
        onSelectFatigue = {},
        onSelectBrainFog = {},
        onSelectBleeding = {},
        onToggleGiSymptom = {},
        onToggleBladderSymptom = {},
        onSelectSleepQuality = {},
        onSelectMood = {},
        onSelectAnxiety = {},
        onSelectSexualPain = {},
        onToggleRedFlagSymptom = { _, _, _, _, _, _ -> },
        onEnableFlareMode = {},
        onDismissFlareSuggestion = {},
        onDismissRedFlagPrompt = {},
        onBackHome = {},
      )
    }
  }
}
