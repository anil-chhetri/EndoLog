package com.endolog.core.data.backup

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.room.withTransaction
import com.endolog.core.data.db.EndoLogDatabase
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.preferences.DataStoreAppPreferencesRepository
import com.endolog.core.data.security.KeyManager
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.BackupRestoreResult
import com.endolog.core.domain.model.BackupWriteResult
import com.endolog.core.domain.model.GdprExportResult
import com.endolog.core.domain.model.PermanentDeleteResult
import com.endolog.core.domain.repository.BackupAndDataControlRepository
import com.endolog.core.domain.time.AppDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class SafBackupAndExportRepository @Inject constructor(
  @ApplicationContext private val context: Context,
  private val databaseProvider: EndoLogDatabaseProvider,
  private val keyManager: KeyManager,
  private val cryptoEngine: BackupCryptoEngine,
  private val preferencesRepository: DataStoreAppPreferencesRepository,
  private val dispatchers: AppDispatchers,
  private val clock: Clock,
  private val logger: AppLogger,
) : BackupAndDataControlRepository {

  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  override suspend fun createEncryptedBackup(
    targetUriString: String,
    passphraseChars: CharArray,
  ): BackupWriteResult =
    withContext(dispatchers.io) {
      try {
        val uri = Uri.parse(targetUriString)
        val output =
          context.contentResolver.openOutputStream(uri)
            ?: return@withContext BackupWriteResult.Failure("Unable to open chosen backup file.")
        output.use { stream ->
          createEncryptedBackupToStream(stream, passphraseChars)
        }
      } catch (e: Exception) {
        logger.error("backup_write_failed", e)
        BackupWriteResult.Failure("Unable to save encrypted backup. Please try another location.")
      } finally {
        passphraseChars.fill('\u0000')
      }
    }

  suspend fun createEncryptedBackupToStream(
    outputStream: OutputStream,
    passphraseChars: CharArray,
    argon2Config: Argon2Config = Argon2Config(),
  ): BackupWriteResult {
    return try {
      val archive = snapshotAllTables()
      val plaintext = json.encodeToString(archive).toByteArray(Charsets.UTF_8)
      val encryptedBytes = cryptoEngine.encrypt(plaintext, passphraseChars, argon2Config)
      plaintext.fill(0)
      outputStream.write(encryptedBytes)
      outputStream.flush()
      preferencesRepository.setLastBackupDateIso(archive.exportedAtIso)
      logger.event("encrypted_backup_created", "records=${archive.totalRecordCount()}")
      BackupWriteResult.Success(
        totalRecordsExported = archive.totalRecordCount(),
        createdAtIso = archive.exportedAtIso,
      )
    } finally {
      passphraseChars.fill('\u0000')
    }
  }

  override suspend fun restoreEncryptedBackup(
    sourceUriString: String,
    passphraseChars: CharArray,
  ): BackupRestoreResult =
    withContext(dispatchers.io) {
      try {
        val uri = Uri.parse(sourceUriString)
        val input =
          context.contentResolver.openInputStream(uri)
            ?: return@withContext BackupRestoreResult.Failure("Unable to open selected backup file.")
        input.use { stream ->
          restoreEncryptedBackupFromStream(stream, passphraseChars)
        }
      } catch (e: Exception) {
        logger.error("backup_restore_failed", e)
        BackupRestoreResult.Failure("Unable to read backup file.")
      } finally {
        passphraseChars.fill('\u0000')
      }
    }

  suspend fun restoreEncryptedBackupFromStream(
    inputStream: InputStream,
    passphraseChars: CharArray,
  ): BackupRestoreResult {
    return try {
      val encryptedBlob = inputStream.readBytes()
      when (val decrypted = cryptoEngine.decrypt(encryptedBlob, passphraseChars)) {
        DecryptedBackupPayload.InvalidPassphrase -> {
          logger.event("backup_restore_invalid_passphrase")
          BackupRestoreResult.InvalidPassphrase
        }
        DecryptedBackupPayload.CorruptedOrUnsupportedFile -> {
          logger.event("backup_restore_corrupted_file")
          BackupRestoreResult.CorruptedOrUnsupportedFile
        }
        is DecryptedBackupPayload.Success -> {
          val archiveJson = decrypted.plaintextBytes.toString(Charsets.UTF_8)
          decrypted.plaintextBytes.fill(0)
          val archive =
            try {
              json.decodeFromString<EndoLogBackupArchive>(archiveJson)
            } catch (_: Exception) {
              return BackupRestoreResult.CorruptedOrUnsupportedFile
            }
          applyArchiveTransactionally(archive)
          if (archive.profiles.isNotEmpty()) {
            preferencesRepository.setOnboardingCompleted(true)
          }
          logger.event("backup_restore_succeeded", "records=${archive.totalRecordCount()}")
          BackupRestoreResult.Success(
            restoredEntityCount = archive.totalRecordCount(),
            backupTimestampIso = archive.exportedAtIso,
          )
        }
      }
    } finally {
      passphraseChars.fill('\u0000')
    }
  }

  override suspend fun exportFullGdprJson(targetUriString: String): GdprExportResult =
    withContext(dispatchers.io) {
      try {
        val uri = Uri.parse(targetUriString)
        val output =
          context.contentResolver.openOutputStream(uri)
            ?: return@withContext GdprExportResult.Failure("Unable to open destination file.")
        output.use { stream ->
          exportFullGdprJsonToStream(stream)
        }
      } catch (e: Exception) {
        logger.error("gdpr_json_export_failed", e)
        GdprExportResult.Failure("Unable to export JSON archive.")
      }
    }

  suspend fun exportFullGdprJsonToStream(outputStream: OutputStream): GdprExportResult {
    val archive = snapshotAllTables()
    val payload = json.encodeToString(archive).toByteArray(Charsets.UTF_8)
    outputStream.write(payload)
    outputStream.flush()
    logger.event("gdpr_json_exported", "records=${archive.totalRecordCount()}")
    return GdprExportResult.Success(
      totalRecordsExported = archive.totalRecordCount(),
      exportedAtIso = archive.exportedAtIso,
    )
  }

  override suspend fun exportFullGdprPdf(targetUriString: String): GdprExportResult =
    withContext(dispatchers.io) {
      try {
        val uri = Uri.parse(targetUriString)
        val output =
          context.contentResolver.openOutputStream(uri)
            ?: return@withContext GdprExportResult.Failure("Unable to open destination PDF file.")
        output.use { stream ->
          exportFullGdprPdfToStream(stream)
        }
      } catch (e: Exception) {
        logger.error("gdpr_pdf_export_failed", e)
        GdprExportResult.Failure("Unable to generate GDPR PDF summary.")
      }
    }

  suspend fun exportFullGdprPdfToStream(outputStream: OutputStream): GdprExportResult {
    val archive = snapshotAllTables()
    val document = PdfDocument()
    try {
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = document.startPage(pageInfo)
      val canvas = page.canvas
      val titlePaint =
        Paint().apply {
          textSize = 18f
          isFakeBoldText = true
          isAntiAlias = true
        }
      val bodyPaint =
        Paint().apply {
          textSize = 12f
          isAntiAlias = true
        }

      var y = 56f
      canvas.drawText("EndoLog — Full Data Export (GDPR Summary)", 40f, y, titlePaint)
      y += 26f
      canvas.drawText("Exported at: ${archive.exportedAtIso}", 40f, y, bodyPaint)
      y += 18f
      canvas.drawText("Database schema version: v${archive.schemaVersion}", 40f, y, bodyPaint)
      y += 28f

      val summaryLines =
        listOf(
          "Profiles: ${archive.profiles.size}",
          "Check-ins: ${archive.checkIns.size}",
          "Treatments: ${archive.treatments.size}",
          "Treatment dose events: ${archive.treatmentDoseEvents.size}",
          "Side-effect events: ${archive.sideEffectEvents.size}",
          "Rescue medication doses: ${archive.medicationDoses.size}",
          "Surgeries: ${archive.surgeries.size}",
          "Scans / reviews: ${archive.scanReviews.size}",
          "Care team members: ${archive.careTeamMembers.size}",
          "Physio logs: ${archive.physioLogs.size}",
          "Comorbidities: ${archive.comorbidities.size}",
          "Voice notes: ${archive.voiceNotes.size}",
          "Custom questions: ${archive.customQuestions.size}",
          "Custom answers: ${archive.customAnswers.size}",
          "Life events: ${archive.lifeEvents.size}",
          "Top questions: ${archive.topQuestions.size}",
          "Trackers: ${archive.trackerItems.size}",
          "Tracker logs: ${archive.trackerLogs.size}",
        )
      summaryLines.forEach { line ->
        canvas.drawText(line, 40f, y, bodyPaint)
        y += 20f
      }

      archive.profiles.firstOrNull()?.let { profile ->
        y += 16f
        canvas.drawText("Active Profile State: ${profile.onboardingStateKey}", 40f, y, bodyPaint)
        y += 18f
        canvas.drawText("Menstruation state: ${profile.menstruationState}", 40f, y, bodyPaint)
        y += 18f
        canvas.drawText("Fertility status: ${profile.fertilityStatus}", 40f, y, bodyPaint)
      }

      document.finishPage(page)
      document.writeTo(outputStream)
      outputStream.flush()
    } finally {
      document.close()
    }
    logger.event("gdpr_pdf_exported", "records=${archive.totalRecordCount()}")
    return GdprExportResult.Success(
      totalRecordsExported = archive.totalRecordCount(),
      exportedAtIso = archive.exportedAtIso,
    )
  }

  override suspend fun permanentDeleteAll(confirmationInput: String): PermanentDeleteResult =
    withContext(dispatchers.io) {
      if (confirmationInput != REQUIRED_DELETE_CONFIRMATION) {
        return@withContext PermanentDeleteResult.ConfirmationMismatch
      }
      try {
        databaseProvider.closeAndDeleteDatabaseFiles()
        keyManager.deleteAllKeyMaterialAndAudio()
        preferencesRepository.clearAllPreferences()
        logger.event("permanent_delete_completed")
        PermanentDeleteResult.Success
      } catch (e: Exception) {
        logger.error("permanent_delete_failed", e)
        PermanentDeleteResult.Failure("Unable to complete permanent deletion.")
      }
    }

  private suspend fun snapshotAllTables(): EndoLogBackupArchive {
    val db = databaseProvider.getDatabase()
    return EndoLogBackupArchive(
      schemaVersion = EndoLogDatabase.CURRENT_VERSION,
      exportedAtIso = LocalDateTime.now(clock).toString(),
      profiles = db.profileDao().getAll().map { it.toBackupRecord() },
      checkIns = db.checkInDao().getAll().map { it.toBackupRecord() },
      treatments = db.treatmentDao().getAll().map { it.toBackupRecord() },
      treatmentDoseEvents = db.treatmentDoseEventDao().getAll().map { it.toBackupRecord() },
      sideEffectEvents = db.sideEffectEventDao().getAll().map { it.toBackupRecord() },
      medicationDoses = db.medicationDoseDao().getAll().map { it.toBackupRecord() },
      surgeries = db.surgeryDao().getAll().map { it.toBackupRecord() },
      scanReviews = db.scanReviewDao().getAll().map { it.toBackupRecord() },
      careTeamMembers = db.careTeamMemberDao().getAll().map { it.toBackupRecord() },
      physioLogs = db.physioLogDao().getAll().map { it.toBackupRecord() },
      comorbidities = db.comorbidityDao().getAll().map { it.toBackupRecord() },
      voiceNotes = db.voiceNoteDao().getAll().map { it.toBackupRecord() },
      customQuestions = db.customQuestionDao().getAll().map { it.toBackupRecord() },
      customAnswers = db.customAnswerDao().getAll().map { it.toBackupRecord() },
      lifeEvents = db.lifeEventDao().getAll().map { it.toBackupRecord() },
      topQuestions = db.topQuestionDao().getAll().map { it.toBackupRecord() },
      trackerItems = db.trackerItemDao().getAll().map { it.toBackupRecord() },
      trackerLogs = db.trackerLogDao().getAll().map { it.toBackupRecord() },
    )
  }

  private suspend fun applyArchiveTransactionally(archive: EndoLogBackupArchive) {
    val db = databaseProvider.getDatabase()
    db.withTransaction {
      // Clear child tables before parents to satisfy foreign keys cleanly
      db.trackerLogDao().deleteAll()
      db.customAnswerDao().deleteAll()
      db.voiceNoteDao().deleteAll()
      db.treatmentDoseEventDao().deleteAll()
      db.sideEffectEventDao().deleteAll()
      db.trackerItemDao().deleteAll()
      db.customQuestionDao().deleteAll()
      db.treatmentDao().deleteAll()
      db.checkInDao().deleteAll()
      db.medicationDoseDao().deleteAll()
      db.surgeryDao().deleteAll()
      db.scanReviewDao().deleteAll()
      db.careTeamMemberDao().deleteAll()
      db.physioLogDao().deleteAll()
      db.comorbidityDao().deleteAll()
      db.lifeEventDao().deleteAll()
      db.topQuestionDao().deleteAll()
      db.profileDao().deleteAll()

      // Re-insert parents before children
      db.profileDao().upsertAll(archive.profiles.map { it.toEntity() })
      db.checkInDao().upsertAll(archive.checkIns.map { it.toEntity() })
      db.treatmentDao().upsertAll(archive.treatments.map { it.toEntity() })
      db.customQuestionDao().upsertAll(archive.customQuestions.map { it.toEntity() })
      db.trackerItemDao().upsertAll(archive.trackerItems.map { it.toEntity() })
      db.medicationDoseDao().upsertAll(archive.medicationDoses.map { it.toEntity() })
      db.surgeryDao().upsertAll(archive.surgeries.map { it.toEntity() })
      db.scanReviewDao().upsertAll(archive.scanReviews.map { it.toEntity() })
      db.careTeamMemberDao().upsertAll(archive.careTeamMembers.map { it.toEntity() })
      db.physioLogDao().upsertAll(archive.physioLogs.map { it.toEntity() })
      db.comorbidityDao().upsertAll(archive.comorbidities.map { it.toEntity() })
      db.lifeEventDao().upsertAll(archive.lifeEvents.map { it.toEntity() })
      db.topQuestionDao().upsertAll(archive.topQuestions.map { it.toEntity() })
      db.treatmentDoseEventDao().upsertAll(archive.treatmentDoseEvents.map { it.toEntity() })
      db.sideEffectEventDao().upsertAll(archive.sideEffectEvents.map { it.toEntity() })
      db.voiceNoteDao().upsertAll(archive.voiceNotes.map { it.toEntity() })
      db.customAnswerDao().upsertAll(archive.customAnswers.map { it.toEntity() })
      db.trackerLogDao().upsertAll(archive.trackerLogs.map { it.toEntity() })
    }
  }

  companion object {
    const val REQUIRED_DELETE_CONFIRMATION = "DELETE"
  }
}
