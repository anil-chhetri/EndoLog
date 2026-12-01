package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.export.ClinicianPdfResult
import com.endolog.core.domain.export.ExportDateRangePreset
import com.endolog.core.domain.export.ExportSnapshot
import com.endolog.core.domain.export.RedactionConfig
import com.endolog.core.domain.usecase.GenerateClinicianPdfUseCase
import com.endolog.core.domain.usecase.ObserveExportSnapshotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GeneratedPdfArtifact(
  val result: ClinicianPdfResult.Success,
  val frozenSnapshot: ExportSnapshot,
)

sealed interface ExportUiState {
  data object Loading : ExportUiState

  data class Loaded(
    val rangePreset: ExportDateRangePreset,
    val redaction: RedactionConfig,
    val snapshot: ExportSnapshot,
    val isGeneratingSummary: Boolean = false,
    val isGeneratingTimeline: Boolean = false,
    val generatedSummary: GeneratedPdfArtifact? = null,
    val generatedTimeline: GeneratedPdfArtifact? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
  ) : ExportUiState

  data class Error(val message: String) : ExportUiState
}

@HiltViewModel
class ExportViewModel @Inject constructor(
  observeExportSnapshotUseCase: ObserveExportSnapshotUseCase,
  private val generateClinicianPdfUseCase: GenerateClinicianPdfUseCase,
  private val clock: Clock,
) : ViewModel() {

  private data class ExportOpState(
    val isGeneratingSummary: Boolean = false,
    val isGeneratingTimeline: Boolean = false,
    val generatedSummary: GeneratedPdfArtifact? = null,
    val generatedTimeline: GeneratedPdfArtifact? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
  )

  private val rangePresetState = MutableStateFlow(ExportDateRangePreset.LAST_90_DAYS)
  private val redactionState = MutableStateFlow(RedactionConfig())
  private val opState = MutableStateFlow(ExportOpState())

  val uiState: StateFlow<ExportUiState> =
    combine(
      rangePresetState,
      redactionState,
      observeExportSnapshotUseCase(rangePresetState, redactionState),
      opState,
    ) { rangePreset, redaction, snapshot, op ->
      ExportUiState.Loaded(
        rangePreset = rangePreset,
        redaction = redaction,
        snapshot = snapshot,
        isGeneratingSummary = op.isGeneratingSummary,
        isGeneratingTimeline = op.isGeneratingTimeline,
        generatedSummary = op.generatedSummary,
        generatedTimeline = op.generatedTimeline,
        statusMessage = op.statusMessage,
        errorMessage = op.errorMessage,
      ) as ExportUiState
    }
      .catch {
        emit(ExportUiState.Error("Unable to prepare export preview."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExportUiState.Loading,
      )

  fun selectRangePreset(preset: ExportDateRangePreset) {
    rangePresetState.value = preset
    clearMessages()
  }

  fun toggleSexualPain(include: Boolean) {
    redactionState.update { it.copy(includeSexualPain = include) }
    clearMessages()
  }

  fun toggleFertility(include: Boolean) {
    redactionState.update { it.copy(includeFertility = include) }
    clearMessages()
  }

  fun toggleMoodAndAnxiety(include: Boolean) {
    redactionState.update { it.copy(includeMoodAndAnxiety = include) }
    clearMessages()
  }

  fun toggleFreeTextAndVoice(include: Boolean) {
    redactionState.update { it.copy(includeFreeTextAndVoice = include) }
    clearMessages()
  }

  fun toggleLifeEvents(include: Boolean) {
    redactionState.update { it.copy(includeLifeEvents = include) }
    clearMessages()
  }

  fun generateOnePageSummary() {
    val current = (uiState.value as? ExportUiState.Loaded)?.snapshot ?: return
    val frozen =
      current.copy(
        snapshotId = UUID.randomUUID().toString(),
        generatedAt = LocalDateTime.now(clock),
      )
    viewModelScope.launch {
      opState.update { it.copy(isGeneratingSummary = true, statusMessage = null, errorMessage = null) }
      when (val result = generateClinicianPdfUseCase.generateOnePageSummary(frozen)) {
        is ClinicianPdfResult.Success ->
          opState.update {
            it.copy(
              isGeneratingSummary = false,
              generatedSummary = GeneratedPdfArtifact(result = result, frozenSnapshot = frozen),
              statusMessage = "One-Page Clinician Summary ready (${result.fileName}).",
              errorMessage = null,
            )
          }
        is ClinicianPdfResult.Failure ->
          opState.update {
            it.copy(
              isGeneratingSummary = false,
              errorMessage = result.reason,
            )
          }
      }
    }
  }

  fun generateTimeline() {
    val current = (uiState.value as? ExportUiState.Loaded)?.snapshot ?: return
    val frozen =
      current.copy(
        snapshotId = UUID.randomUUID().toString(),
        generatedAt = LocalDateTime.now(clock),
      )
    viewModelScope.launch {
      opState.update { it.copy(isGeneratingTimeline = true, statusMessage = null, errorMessage = null) }
      when (val result = generateClinicianPdfUseCase.generateTimeline(frozen)) {
        is ClinicianPdfResult.Success ->
          opState.update {
            it.copy(
              isGeneratingTimeline = false,
              generatedTimeline = GeneratedPdfArtifact(result = result, frozenSnapshot = frozen),
              statusMessage = "90-Day Visual Timeline ready (${result.fileName}, ${result.pageCount} page(s)).",
              errorMessage = null,
            )
          }
        is ClinicianPdfResult.Failure ->
          opState.update {
            it.copy(
              isGeneratingTimeline = false,
              errorMessage = result.reason,
            )
          }
      }
    }
  }

  fun saveGeneratedPdfToSaf(
    sourceUriString: String,
    targetUriString: String,
  ) {
    viewModelScope.launch {
      val copied = generateClinicianPdfUseCase.copyToSafUri(sourceUriString, targetUriString)
      opState.update {
        if (copied) {
          it.copy(statusMessage = "PDF saved to your chosen folder.", errorMessage = null)
        } else {
          it.copy(errorMessage = "Unable to save PDF to the selected folder.")
        }
      }
    }
  }

  fun reportShareError(message: String) {
    opState.update { it.copy(errorMessage = message) }
  }

  fun clearMessages() {
    opState.update { it.copy(statusMessage = null, errorMessage = null) }
  }
}
