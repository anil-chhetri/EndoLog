package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.export.ClinicianExportFormatter
import com.endolog.core.domain.export.ClinicianPdfResult
import com.endolog.core.domain.export.ExportDateRangePreset
import com.endolog.core.domain.export.ExportPdfMetadata
import com.endolog.core.domain.export.ExportSnapshot
import com.endolog.core.domain.export.RedactionConfig
import com.endolog.core.domain.export.RescueMedicationExportSummary
import com.endolog.core.domain.export.SymptomFrequency
import com.endolog.core.domain.export.SymptomImpactSnapshot
import com.endolog.core.domain.model.TopQuestion
import com.example.R
import com.example.ui.ExportUiState
import com.example.ui.GeneratedPdfArtifact
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogChip
import com.example.ui.components.EndoLogFilterBar
import com.example.ui.components.EndoLogFilterOption
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogSectionHeader
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.components.TopQuestionEditorDialog
import com.example.ui.components.TopQuestionSummaryCard
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogSpacing
import java.time.LocalDate
import java.time.LocalDateTime

private enum class ExportFocusFilter {
  ALL,
  CONFIGURE,
  PREVIEW,
  PDFS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportPrepScreen(
  uiState: ExportUiState,
  activeTopQuestion: TopQuestion?,
  topQuestionValidationError: String?,
  onSelectRangePreset: (ExportDateRangePreset) -> Unit,
  onToggleSexualPain: (Boolean) -> Unit,
  onToggleFertility: (Boolean) -> Unit,
  onToggleMoodAndAnxiety: (Boolean) -> Unit,
  onToggleFreeTextAndVoice: (Boolean) -> Unit,
  onToggleLifeEvents: (Boolean) -> Unit,
  onGenerateSummary: () -> Unit,
  onGenerateTimeline: () -> Unit,
  onSavePdfToSaf: (sourceUriString: String, targetUriString: String) -> Unit,
  onShareError: (String) -> Unit,
  onSaveTopQuestion: (questionText: String, onSuccess: () -> Unit) -> Unit,
  onClearTopQuestion: (onComplete: () -> Unit) -> Unit,
  onClearTopQuestionError: () -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  val context = LocalContext.current
  var showTopQuestionDialog by rememberSaveable { mutableStateOf(false) }
  var pendingSafSourceUri by remember { mutableStateOf<String?>(null) }
  var focusFilter by rememberSaveable { mutableStateOf(ExportFocusFilter.ALL) }
  val showConfigure = focusFilter == ExportFocusFilter.ALL || focusFilter == ExportFocusFilter.CONFIGURE
  val showPreview = focusFilter == ExportFocusFilter.ALL || focusFilter == ExportFocusFilter.PREVIEW
  val showPdfs = focusFilter == ExportFocusFilter.ALL || focusFilter == ExportFocusFilter.PDFS

  val createDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri: Uri? ->
      val sourceUri = pendingSafSourceUri
      pendingSafSourceUri = null
      if (sourceUri != null && targetUri != null) {
        onSavePdfToSaf(sourceUri, targetUri.toString())
      }
    }

  if (showTopQuestionDialog) {
    TopQuestionEditorDialog(
      initialText = activeTopQuestion?.questionText.orEmpty(),
      hasExistingQuestion = activeTopQuestion != null,
      validationError = topQuestionValidationError,
      onSave = { entered ->
        onSaveTopQuestion(entered) {
          showTopQuestionDialog = false
        }
      },
      onClear = {
        onClearTopQuestion {
          showTopQuestionDialog = false
        }
      },
      onDismiss = {
        onClearTopQuestionError()
        showTopQuestionDialog = false
      },
    )
  }

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("export_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "export_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.export_offline_badge))
          Text(
            text = stringResource(R.string.export_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.export_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "export_filter_bar") {
        EndoLogFilterBar(
          options =
            listOf(
              EndoLogFilterOption(
                value = ExportFocusFilter.ALL,
                label = stringResource(R.string.export_filter_all),
                tag = "export_filter_all",
              ),
              EndoLogFilterOption(
                value = ExportFocusFilter.CONFIGURE,
                label = stringResource(R.string.export_filter_configure),
                tag = "export_filter_configure",
              ),
              EndoLogFilterOption(
                value = ExportFocusFilter.PREVIEW,
                label = stringResource(R.string.export_filter_preview),
                tag = "export_filter_preview",
              ),
              EndoLogFilterOption(
                value = ExportFocusFilter.PDFS,
                label = stringResource(R.string.export_filter_pdfs),
                tag = "export_filter_pdfs",
              ),
            ),
          selectedValue = focusFilter,
          onSelect = { focusFilter = it },
        )
      }

      if (showPdfs) {
        item(key = "export_privacy_notice") {
          EndoLogCard(highlighted = true) {
            EndoLogSectionHeader(
              title = stringResource(R.string.export_privacy_warning_title),
              icon = Icons.Outlined.Shield,
            )
            Text(
              text = stringResource(R.string.export_privacy_warning_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      if (showConfigure) {
        item(key = "export_top_question") {
          TopQuestionSummaryCard(
            activeTopQuestion = activeTopQuestion,
            onEditClick = {
              onClearTopQuestionError()
              showTopQuestionDialog = true
            },
            buttonTag = "export_top_question_edit_button",
            questionTag = "export_top_question_text",
          )
        }
      }

      when (uiState) {
        ExportUiState.Loading -> {
          item(key = "export_loading") {
            EndoLogCard {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text(
                  text = stringResource(R.string.export_loading),
                  style = MaterialTheme.typography.bodyLarge,
                )
              }
            }
          }
        }

        is ExportUiState.Error -> {
          item(key = "export_error_state") {
            EndoLogCard {
              Text(
                text = uiState.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        is ExportUiState.Loaded -> {
          if (showConfigure) {
          item(key = "export_date_range") {
            EndoLogCard {
              EndoLogSectionHeader(
                title = stringResource(R.string.export_range_title),
                icon = Icons.Outlined.DateRange,
              )
              Text(
                text =
                  stringResource(
                    R.string.export_range_window_format,
                    uiState.snapshot.startDate.toString(),
                    uiState.snapshot.endDate.toString(),
                  ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("export_range_window_text"),
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ExportDateRangePreset.entries.forEach { preset ->
                  EndoLogChip(
                    label = preset.label,
                    selected = uiState.rangePreset == preset,
                    onClick = { onSelectRangePreset(preset) },
                    tag = "export_range_${preset.name.lowercase()}",
                  )
                }
              }
            }
          }

          item(key = "export_toggles") {
            EndoLogCard {
              EndoLogSectionHeader(
                title = stringResource(R.string.export_toggles_title),
                icon = Icons.Outlined.Shield,
              )
              Text(
                text = stringResource(R.string.export_toggles_helper),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              RedactionToggleRow(
                title = stringResource(R.string.export_toggle_sexual_pain_title),
                subtitle = stringResource(R.string.export_toggle_sexual_pain_body),
                checked = uiState.redaction.includeSexualPain,
                onCheckedChange = onToggleSexualPain,
                tag = "export_toggle_sexual_pain",
              )
              HorizontalDivider()
              RedactionToggleRow(
                title = stringResource(R.string.export_toggle_fertility_title),
                subtitle = stringResource(R.string.export_toggle_fertility_body),
                checked = uiState.redaction.includeFertility,
                onCheckedChange = onToggleFertility,
                tag = "export_toggle_fertility",
              )
              HorizontalDivider()
              RedactionToggleRow(
                title = stringResource(R.string.export_toggle_mood_title),
                subtitle = stringResource(R.string.export_toggle_mood_body),
                checked = uiState.redaction.includeMoodAndAnxiety,
                onCheckedChange = onToggleMoodAndAnxiety,
                tag = "export_toggle_mood_anxiety",
              )
              HorizontalDivider()
              RedactionToggleRow(
                title = stringResource(R.string.export_toggle_notes_title),
                subtitle = stringResource(R.string.export_toggle_notes_body),
                checked = uiState.redaction.includeFreeTextAndVoice,
                onCheckedChange = onToggleFreeTextAndVoice,
                tag = "export_toggle_free_text_voice",
              )
              HorizontalDivider()
              RedactionToggleRow(
                title = stringResource(R.string.export_toggle_life_events_title),
                subtitle = stringResource(R.string.export_toggle_life_events_body),
                checked = uiState.redaction.includeLifeEvents,
                onCheckedChange = onToggleLifeEvents,
                tag = "export_toggle_life_events",
              )
            }
          }
          }

          if (showPreview) {
          item(key = "export_preview") {
            ExportSnapshotPreviewCard(snapshot = uiState.snapshot)
          }
          }

          if (!uiState.statusMessage.isNullOrBlank()) {
            item(key = "export_status_banner") {
              EndoLogCard(highlighted = true) {
                Text(
                  text = uiState.statusMessage,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.testTag("export_status_message"),
                )
              }
            }
          }

          if (!uiState.errorMessage.isNullOrBlank()) {
            item(key = "export_error_banner") {
              EndoLogCard {
                Text(
                  text = uiState.errorMessage,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.testTag("export_error_message"),
                )
              }
            }
          }

          if (showPdfs) {
          item(key = "export_outputs") {
            EndoLogCard {
              EndoLogSectionHeader(
                title = stringResource(R.string.export_outputs_title),
                icon = Icons.Outlined.PictureAsPdf,
              )
              Text(
                text = stringResource(R.string.export_outputs_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              EndoLogPrimaryButton(
                text =
                  if (uiState.isGeneratingSummary) {
                    stringResource(R.string.export_generating_label)
                  } else {
                    stringResource(R.string.export_generate_summary_button)
                  },
                onClick = onGenerateSummary,
                enabled = !uiState.isGeneratingSummary && !uiState.isGeneratingTimeline,
                tag = "export_generate_summary_button",
              )

              uiState.generatedSummary?.let { artifact ->
                GeneratedPdfSection(
                  label = stringResource(R.string.export_version_a_ready_label),
                  artifact = artifact,
                  shareTag = "export_share_summary_button",
                  saveSafTag = "export_save_summary_saf_button",
                  fileNameTag = "export_summary_filename_text",
                  onShare = {
                    launchPdfShareSheet(
                      context = context,
                      uriString = artifact.result.uriString,
                      fileName = artifact.result.fileName,
                      chooserTitle = context.getString(R.string.export_share_chooser_title),
                      onNoHandler = {
                        onShareError(context.getString(R.string.export_share_unavailable))
                      },
                    )
                  },
                  onSaveSaf = {
                    pendingSafSourceUri = artifact.result.uriString
                    createDocumentLauncher.launch(artifact.result.fileName)
                  },
                )
              }

              HorizontalDivider()

              EndoLogSecondaryButton(
                text =
                  if (uiState.isGeneratingTimeline) {
                    stringResource(R.string.export_generating_label)
                  } else {
                    stringResource(R.string.export_generate_timeline_button)
                  },
                onClick = onGenerateTimeline,
                enabled = !uiState.isGeneratingSummary && !uiState.isGeneratingTimeline,
                tag = "export_generate_timeline_button",
              )

              uiState.generatedTimeline?.let { artifact ->
                GeneratedPdfSection(
                  label = stringResource(R.string.export_version_b_ready_label),
                  artifact = artifact,
                  shareTag = "export_share_timeline_button",
                  saveSafTag = "export_save_timeline_saf_button",
                  fileNameTag = "export_timeline_filename_text",
                  onShare = {
                    launchPdfShareSheet(
                      context = context,
                      uriString = artifact.result.uriString,
                      fileName = artifact.result.fileName,
                      chooserTitle = context.getString(R.string.export_share_chooser_title),
                      onNoHandler = {
                        onShareError(context.getString(R.string.export_share_unavailable))
                      },
                    )
                  },
                  onSaveSaf = {
                    pendingSafSourceUri = artifact.result.uriString
                    createDocumentLauncher.launch(artifact.result.fileName)
                  },
                )
              }
            }
          }
          }
        }
      }

      item(key = "export_done") {
        EndoLogSecondaryButton(
          text = stringResource(R.string.export_action_done),
          onClick = onNavigateBack,
          tag = "export_close_button",
        )
      }
    }
  }
}

@Composable
private fun RedactionToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  val stateText = stringResource(if (checked) R.string.toggle_state_on else R.string.toggle_state_off)
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .semantics { contentDescription = "$title $stateText" }
          .testTag(tag),
    )
  }
}

@Composable
private fun ExportSnapshotPreviewCard(snapshot: ExportSnapshot) {
  val plan = ClinicianExportFormatter.formatVersionASections(snapshot)
  EndoLogCard(modifier = Modifier.testTag("export_preview_card")) {
    EndoLogSectionHeader(
      title = stringResource(R.string.export_preview_title),
      icon = Icons.Outlined.Preview,
    )
    Text(
      text = stringResource(R.string.export_preview_neutral_filenames, snapshot.summaryFilename, snapshot.timelineFilename),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.primary,
    )
    HorizontalDivider()
    Text(
      text = stringResource(R.string.export_preview_header_section),
      style = MaterialTheme.typography.labelLarge,
    )
    plan.headerLines.forEach { line ->
      Text(
        text = line,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = "Top Question: ${plan.topQuestionText}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    HorizontalDivider()
    Text(
      text = stringResource(R.string.export_preview_symptom_section),
      style = MaterialTheme.typography.labelLarge,
    )
    plan.symptomLines.forEach { line ->
      Text(
        text = line,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    HorizontalDivider()
    Text(
      text = stringResource(R.string.export_preview_treatment_section),
      style = MaterialTheme.typography.labelLarge,
    )
    plan.treatmentLines.forEach { line ->
      Text(
        text = line,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (plan.optionalLines.isNotEmpty()) {
      HorizontalDivider()
      Text(
        text = stringResource(R.string.export_preview_optional_section),
        style = MaterialTheme.typography.labelLarge,
      )
      plan.optionalLines.forEach { line ->
        Text(
          text = line,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun GeneratedPdfSection(
  label: String,
  artifact: GeneratedPdfArtifact,
  shareTag: String,
  saveSafTag: String,
  fileNameTag: String,
  onShare: () -> Unit,
  onSaveSaf: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text =
        "${artifact.result.fileName} · ${artifact.result.pageCount} page(s) · frozen ${artifact.frozenSnapshot.startDate} to ${artifact.frozenSnapshot.endDate}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.testTag(fileNameTag),
    )
    EndoLogPrimaryButton(
      text = stringResource(R.string.export_share_button),
      onClick = onShare,
      tag = shareTag,
    )
    EndoLogSecondaryButton(
      text = stringResource(R.string.export_save_to_folder_button),
      onClick = onSaveSaf,
      tag = saveSafTag,
    )
  }
}

private fun launchPdfShareSheet(
  context: Context,
  uriString: String,
  fileName: String,
  chooserTitle: String,
  onNoHandler: () -> Unit,
) {
  val uri = Uri.parse(uriString)
  val shareIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = ClipData.newUri(context.contentResolver, fileName, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  val chooser =
    Intent.createChooser(shareIntent, chooserTitle).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  try {
    context.startActivity(chooser)
  } catch (_: ActivityNotFoundException) {
    onNoHandler()
  }
}

private fun previewSnapshot(): ExportSnapshot =
  ExportSnapshot(
    snapshotId = "preview-snapshot",
    rangePreset = ExportDateRangePreset.LAST_90_DAYS,
    startDate = LocalDate.of(2026, 9, 2),
    endDate = LocalDate.of(2026, 12, 1),
    generatedAt = LocalDateTime.of(2026, 12, 1, 9, 30),
    redaction = RedactionConfig(),
    topQuestionText = "Should we review flare frequency since starting dienogest?",
    topGoals = listOf("Reduce lost-function days"),
    careTeam = emptyList(),
    fertilityStatusLabel = null,
    showBleedingTrack = true,
    symptomSnapshot =
      SymptomImpactSnapshot(
        totalLoggedDays = 42,
        worstDaysCount = 6,
        goodDaysCount = 19,
        lostFunctionDaysCount = 8,
        topSymptoms = listOf(SymptomFrequency("Pelvic / overall pain (>=5)", 11)),
        baselinePainText = "2.4/10 (8 good days / 30d)",
        avgFlareRecoveryText = "2d 6h",
        flareCount = 2,
        ongoingFlareCount = 0,
        worstPainInPeriod = 8,
        avgPainInPeriod = 4.1,
      ),
    treatments = emptyList(),
    topSideEffects = emptyList(),
    rescueMedSummary =
      RescueMedicationExportSummary(
        totalDoses = 5,
        distinctDrugs = listOf("Ibuprofen"),
        dosesWithReliefCount = 4,
        avgReliefScore = 6.5,
        frequencyLabel = "5 doses in period · avg relief 6.5/10",
      ),
    dailyCheckIns = emptyList(),
    timelineMarkers = emptyList(),
    includedNotes = emptyList(),
    metadata = ExportPdfMetadata(title = "EndoLog Clinician Report"),
    summaryFilename = "EndoLog_2026-12-01_Summary.pdf",
    timelineFilename = "EndoLog_2026-12-01_Timeline.pdf",
  )

@Preview(showBackground = true, name = "Export Prep - Light")
@Composable
private fun ExportPrepLightPreview() {
  EndoLogTheme(flareMode = false) {
    ExportPrepScreen(
      uiState =
        ExportUiState.Loaded(
          rangePreset = ExportDateRangePreset.LAST_90_DAYS,
          redaction = RedactionConfig(),
          snapshot = previewSnapshot(),
        ),
      activeTopQuestion = null,
      topQuestionValidationError = null,
      onSelectRangePreset = {},
      onToggleSexualPain = {},
      onToggleFertility = {},
      onToggleMoodAndAnxiety = {},
      onToggleFreeTextAndVoice = {},
      onToggleLifeEvents = {},
      onGenerateSummary = {},
      onGenerateTimeline = {},
      onSavePdfToSaf = { _, _ -> },
      onShareError = {},
      onSaveTopQuestion = { _, _ -> },
      onClearTopQuestion = {},
      onClearTopQuestionError = {},
      onNavigateBack = {},
    )
  }
}

@Preview(showBackground = true, name = "Export Prep - Flare Mode")
@Composable
private fun ExportPrepFlarePreview() {
  EndoLogTheme(flareMode = true) {
    ExportPrepScreen(
      uiState =
        ExportUiState.Loaded(
          rangePreset = ExportDateRangePreset.LAST_90_DAYS,
          redaction = RedactionConfig(),
          snapshot = previewSnapshot(),
        ),
      activeTopQuestion = null,
      topQuestionValidationError = null,
      onSelectRangePreset = {},
      onToggleSexualPain = {},
      onToggleFertility = {},
      onToggleMoodAndAnxiety = {},
      onToggleFreeTextAndVoice = {},
      onToggleLifeEvents = {},
      onGenerateSummary = {},
      onGenerateTimeline = {},
      onSavePdfToSaf = { _, _ -> },
      onShareError = {},
      onSaveTopQuestion = { _, _ -> },
      onClearTopQuestion = {},
      onClearTopQuestionError = {},
      onNavigateBack = {},
    )
  }
}

@Preview(showBackground = true, fontScale = 1.3f, name = "Export Prep - 1.3x Font")
@Composable
private fun ExportPrepLargeFontPreview() {
  EndoLogTheme(flareMode = false) {
    ExportPrepScreen(
      uiState =
        ExportUiState.Loaded(
          rangePreset = ExportDateRangePreset.LAST_90_DAYS,
          redaction = RedactionConfig(),
          snapshot = previewSnapshot(),
        ),
      activeTopQuestion = null,
      topQuestionValidationError = null,
      onSelectRangePreset = {},
      onToggleSexualPain = {},
      onToggleFertility = {},
      onToggleMoodAndAnxiety = {},
      onToggleFreeTextAndVoice = {},
      onToggleLifeEvents = {},
      onGenerateSummary = {},
      onGenerateTimeline = {},
      onSavePdfToSaf = { _, _ -> },
      onShareError = {},
      onSaveTopQuestion = { _, _ -> },
      onClearTopQuestion = {},
      onClearTopQuestionError = {},
      onNavigateBack = {},
    )
  }
}
