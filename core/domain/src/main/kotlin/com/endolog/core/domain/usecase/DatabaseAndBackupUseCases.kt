package com.endolog.core.domain.usecase

import com.endolog.core.domain.model.BackupRestoreResult
import com.endolog.core.domain.model.BackupWriteResult
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.GdprExportResult
import com.endolog.core.domain.model.PermanentDeleteResult
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.repository.BackupAndDataControlRepository
import com.endolog.core.domain.repository.ClinicalDataRepository
import kotlinx.coroutines.flow.Flow

class ObserveDatabaseDiagnosticsUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  operator fun invoke(): Flow<DatabaseDiagnostics> =
    clinicalDataRepository.observeDatabaseDiagnostics()
}

class ObserveTreatmentsUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  operator fun invoke(): Flow<List<Treatment>> = clinicalDataRepository.observeTreatments()
}

class SeedM1VerificationFixtureUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  suspend operator fun invoke(): Int = clinicalDataRepository.insertSampleVerificationFixture()
}

class CreateEncryptedBackupUseCase(
  private val repository: BackupAndDataControlRepository,
) {
  suspend operator fun invoke(
    targetUriString: String,
    passphraseChars: CharArray,
  ): BackupWriteResult {
    if (passphraseChars.size < MIN_PASSPHRASE_LENGTH) {
      return BackupWriteResult.ValidationError(
        "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters.",
      )
    }
    return repository.createEncryptedBackup(
      targetUriString = targetUriString,
      passphraseChars = passphraseChars,
    )
  }

  companion object {
    const val MIN_PASSPHRASE_LENGTH = 12
  }
}

class RestoreEncryptedBackupUseCase(
  private val repository: BackupAndDataControlRepository,
) {
  suspend operator fun invoke(
    sourceUriString: String,
    passphraseChars: CharArray,
  ): BackupRestoreResult {
    if (passphraseChars.isEmpty()) {
      return BackupRestoreResult.InvalidPassphrase
    }
    return repository.restoreEncryptedBackup(
      sourceUriString = sourceUriString,
      passphraseChars = passphraseChars,
    )
  }
}

class ExportFullGdprDataUseCase(
  private val repository: BackupAndDataControlRepository,
) {
  suspend fun exportJson(targetUriString: String): GdprExportResult =
    repository.exportFullGdprJson(targetUriString)

  suspend fun exportPdf(targetUriString: String): GdprExportResult =
    repository.exportFullGdprPdf(targetUriString)
}

class PermanentDeleteAllDataUseCase(
  private val repository: BackupAndDataControlRepository,
) {
  suspend operator fun invoke(confirmationInput: String): PermanentDeleteResult =
    repository.permanentDeleteAll(confirmationInput)
}
