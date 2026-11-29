package com.endolog.core.domain.model

data class DatabaseDiagnostics(
  val schemaVersion: Int,
  val isSqlCipherEnabled: Boolean,
  val isKeystoreBacked: Boolean,
  val tableRowCounts: Map<String, Int>,
) {
  val totalRows: Int
    get() = tableRowCounts.values.sum()
}

sealed interface BackupRestoreResult {
  data class Success(
    val restoredEntityCount: Int,
    val backupTimestampIso: String,
  ) : BackupRestoreResult

  data object InvalidPassphrase : BackupRestoreResult

  data object CorruptedOrUnsupportedFile : BackupRestoreResult

  data class Failure(val reason: String) : BackupRestoreResult
}

sealed interface BackupWriteResult {
  data class Success(
    val totalRecordsExported: Int,
    val createdAtIso: String,
  ) : BackupWriteResult

  data class ValidationError(val reason: String) : BackupWriteResult

  data class Failure(val reason: String) : BackupWriteResult
}

sealed interface GdprExportResult {
  data class Success(
    val totalRecordsExported: Int,
    val exportedAtIso: String,
  ) : GdprExportResult

  data class Failure(val reason: String) : GdprExportResult
}

sealed interface PermanentDeleteResult {
  data object Success : PermanentDeleteResult

  data object ConfirmationMismatch : PermanentDeleteResult

  data class Failure(val reason: String) : PermanentDeleteResult
}
