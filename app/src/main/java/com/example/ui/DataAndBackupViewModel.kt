package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.model.BackupRestoreResult
import com.endolog.core.domain.model.BackupWriteResult
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.GdprExportResult
import com.endolog.core.domain.model.PermanentDeleteResult
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.usecase.CreateEncryptedBackupUseCase
import com.endolog.core.domain.usecase.ExportFullGdprDataUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveDatabaseDiagnosticsUseCase
import com.endolog.core.domain.usecase.ObserveTreatmentsUseCase
import com.endolog.core.domain.usecase.PermanentDeleteAllDataUseCase
import com.endolog.core.domain.usecase.RestoreEncryptedBackupUseCase
import com.endolog.core.domain.usecase.SeedM1VerificationFixtureUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DataAndBackupUiState(
  val diagnostics: DatabaseDiagnostics? = null,
  val treatments: List<Treatment> = emptyList(),
  val lastBackupDateIso: String? = null,
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
  val pendingRestoreUri: String? = null,
  val showPermanentDeleteDialog: Boolean = false,
)

@HiltViewModel
class DataAndBackupViewModel @Inject constructor(
  observeDatabaseDiagnosticsUseCase: ObserveDatabaseDiagnosticsUseCase,
  observeTreatmentsUseCase: ObserveTreatmentsUseCase,
  observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  private val seedM1VerificationFixtureUseCase: SeedM1VerificationFixtureUseCase,
  private val createEncryptedBackupUseCase: CreateEncryptedBackupUseCase,
  private val restoreEncryptedBackupUseCase: RestoreEncryptedBackupUseCase,
  private val exportFullGdprDataUseCase: ExportFullGdprDataUseCase,
  private val permanentDeleteAllDataUseCase: PermanentDeleteAllDataUseCase,
) : ViewModel() {

  private data class OperationState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pendingRestoreUri: String? = null,
    val showPermanentDeleteDialog: Boolean = false,
  )

  private val opState = MutableStateFlow(OperationState())

  val uiState: StateFlow<DataAndBackupUiState> =
    combine(
      observeDatabaseDiagnosticsUseCase(),
      observeTreatmentsUseCase(),
      observeAppPreferencesUseCase(),
      opState,
    ) { diagnostics, treatments, prefs, op ->
      DataAndBackupUiState(
        diagnostics = diagnostics,
        treatments = treatments,
        lastBackupDateIso = prefs.lastBackupDateIso,
        isBusy = op.isBusy,
        statusMessage = op.statusMessage,
        errorMessage = op.errorMessage,
        pendingRestoreUri = op.pendingRestoreUri,
        showPermanentDeleteDialog = op.showPermanentDeleteDialog,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = DataAndBackupUiState(),
    )

  fun insertVerificationFixture() {
    viewModelScope.launch {
      opState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
      seedM1VerificationFixtureUseCase()
      opState.update {
        it.copy(
          isBusy = false,
          statusMessage = "Sample encrypted records saved offline (check-in + treatment).",
        )
      }
    }
  }

  fun createEncryptedBackup(
    targetUriString: String,
    passphrase: String,
    confirmPassphrase: String,
  ) {
    if (passphrase != confirmPassphrase) {
      opState.update { it.copy(errorMessage = "Passphrases do not match.") }
      return
    }
    val chars = passphrase.toCharArray()
    viewModelScope.launch {
      opState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
      when (val result = createEncryptedBackupUseCase(targetUriString, chars)) {
        is BackupWriteResult.Success ->
          opState.update {
            it.copy(
              isBusy = false,
              statusMessage = "Encrypted backup created (${result.totalRecordsExported} records).",
            )
          }
        is BackupWriteResult.ValidationError ->
          opState.update { it.copy(isBusy = false, errorMessage = result.reason) }
        is BackupWriteResult.Failure ->
          opState.update { it.copy(isBusy = false, errorMessage = result.reason) }
      }
    }
  }

  fun onRestoreFileSelected(sourceUriString: String) {
    opState.update {
      it.copy(pendingRestoreUri = sourceUriString, errorMessage = null, statusMessage = null)
    }
  }

  fun dismissRestoreDialog() {
    opState.update { it.copy(pendingRestoreUri = null) }
  }

  fun confirmRestoreEncryptedBackup(passphrase: String) {
    val uriString = opState.value.pendingRestoreUri ?: return
    val chars = passphrase.toCharArray()
    viewModelScope.launch {
      opState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
      when (val result = restoreEncryptedBackupUseCase(uriString, chars)) {
        is BackupRestoreResult.Success ->
          opState.update {
            it.copy(
              isBusy = false,
              pendingRestoreUri = null,
              statusMessage =
                "Backup restored (${result.restoredEntityCount} records from ${result.backupTimestampIso}).",
            )
          }
        BackupRestoreResult.InvalidPassphrase ->
          opState.update {
            it.copy(
              isBusy = false,
              errorMessage = "Incorrect passphrase. Your existing local data was not changed.",
            )
          }
        BackupRestoreResult.CorruptedOrUnsupportedFile ->
          opState.update {
            it.copy(
              isBusy = false,
              errorMessage = "This file is not a valid EndoLog encrypted backup. Existing data unchanged.",
            )
          }
        is BackupRestoreResult.Failure ->
          opState.update { it.copy(isBusy = false, errorMessage = result.reason) }
      }
    }
  }

  fun exportFullGdprJson(targetUriString: String) {
    viewModelScope.launch {
      opState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
      when (val result = exportFullGdprDataUseCase.exportJson(targetUriString)) {
        is GdprExportResult.Success ->
          opState.update {
            it.copy(
              isBusy = false,
              statusMessage = "Full GDPR JSON exported (${result.totalRecordsExported} records).",
            )
          }
        is GdprExportResult.Failure ->
          opState.update { it.copy(isBusy = false, errorMessage = result.reason) }
      }
    }
  }

  fun exportFullGdprPdf(targetUriString: String) {
    viewModelScope.launch {
      opState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
      when (val result = exportFullGdprDataUseCase.exportPdf(targetUriString)) {
        is GdprExportResult.Success ->
          opState.update {
            it.copy(
              isBusy = false,
              statusMessage = "Full GDPR PDF summary saved (${result.totalRecordsExported} records).",
            )
          }
        is GdprExportResult.Failure ->
          opState.update { it.copy(isBusy = false, errorMessage = result.reason) }
      }
    }
  }

  fun openPermanentDeleteDialog() {
    opState.update {
      it.copy(showPermanentDeleteDialog = true, errorMessage = null, statusMessage = null)
    }
  }

  fun dismissPermanentDeleteDialog() {
    opState.update { it.copy(showPermanentDeleteDialog = false) }
  }

  fun confirmPermanentDelete(
    typedConfirmation: String,
    onDeleted: () -> Unit,
  ) {
    viewModelScope.launch {
      opState.update { it.copy(isBusy = true, errorMessage = null) }
      when (val result = permanentDeleteAllDataUseCase(typedConfirmation)) {
        PermanentDeleteResult.Success -> {
          opState.update {
            it.copy(
              isBusy = false,
              showPermanentDeleteDialog = false,
              statusMessage = "All local database, audio, and encryption keys have been permanently deleted.",
            )
          }
          onDeleted()
        }
        PermanentDeleteResult.ConfirmationMismatch ->
          opState.update {
            it.copy(
              isBusy = false,
              errorMessage = "Type DELETE in all capitals to confirm permanent deletion.",
            )
          }
        is PermanentDeleteResult.Failure ->
          opState.update { it.copy(isBusy = false, errorMessage = result.reason) }
      }
    }
  }

  fun clearMessages() {
    opState.update { it.copy(statusMessage = null, errorMessage = null) }
  }
}
