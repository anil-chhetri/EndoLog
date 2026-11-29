package com.endolog.core.domain.repository

import com.endolog.core.domain.model.BackupRestoreResult
import com.endolog.core.domain.model.BackupWriteResult
import com.endolog.core.domain.model.GdprExportResult
import com.endolog.core.domain.model.PermanentDeleteResult

interface BackupAndDataControlRepository {
  suspend fun createEncryptedBackup(
    targetUriString: String,
    passphraseChars: CharArray,
  ): BackupWriteResult

  suspend fun restoreEncryptedBackup(
    sourceUriString: String,
    passphraseChars: CharArray,
  ): BackupRestoreResult

  suspend fun exportFullGdprJson(targetUriString: String): GdprExportResult

  suspend fun exportFullGdprPdf(targetUriString: String): GdprExportResult

  suspend fun permanentDeleteAll(confirmationInput: String): PermanentDeleteResult
}
