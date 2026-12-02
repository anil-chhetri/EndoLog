package com.endolog.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.endolog.core.data.backup.Argon2Config
import com.endolog.core.data.backup.BackupCryptoEngine
import com.endolog.core.data.backup.SafBackupAndExportRepository
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.db.EndoLogDatabase
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.db.EndoLogMigrations
import com.endolog.core.data.db.entity.CareTeamMemberEntity
import com.endolog.core.data.db.entity.CheckInEntity
import com.endolog.core.data.db.entity.ComorbidityEntity
import com.endolog.core.data.db.entity.CustomAnswerEntity
import com.endolog.core.data.db.entity.CustomQuestionEntity
import com.endolog.core.data.db.entity.LifeEventEntity
import com.endolog.core.data.db.entity.MedicationDoseEntity
import com.endolog.core.data.db.entity.PhysioLogEntity
import com.endolog.core.data.db.entity.ProfileEntity
import com.endolog.core.data.db.entity.ScanReviewEntity
import com.endolog.core.data.db.entity.SideEffectEventEntity
import com.endolog.core.data.db.entity.SurgeryEntity
import com.endolog.core.data.db.entity.TopQuestionEntity
import com.endolog.core.data.db.entity.TreatmentDoseEventEntity
import com.endolog.core.data.db.entity.TreatmentEntity
import com.endolog.core.data.db.entity.VoiceNoteEntity
import com.endolog.core.data.preferences.DataStoreAppPreferencesRepository
import com.endolog.core.data.repository.RoomProfileRepository
import com.endolog.core.data.security.KeyManager
import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.BackupRestoreResult
import com.endolog.core.domain.model.BackupWriteResult
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.GdprExportResult
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.MenstruationState
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.PermanentDeleteResult
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.time.AppDispatchers
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M1DatabaseMigrationAndBackupTest {

  @get:Rule
  val migrationTestHelper =
    MigrationTestHelper(
      InstrumentationRegistry.getInstrumentation(),
      EndoLogDatabase::class.java,
    )

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-29T10:30:00Z"), ZoneOffset.UTC)
  private val fastArgon2 = Argon2Config(memoryKiB = 4096, iterations = 1, parallelism = 1)

  @Test
  fun migration1To2_preservesExistingProfileFixturesAndAppliesDefaultRegion() {
    val dbName = "migration_test_v1_v2"
    migrationTestHelper.createDatabase(dbName, 1).apply {
      execSQL(
        """
        INSERT INTO profiles (
          id, onboardingStateKey, menstruationState, fertilityStatus,
          onHrt, suppressionTherapy, topGoalsJson, createdAt, updatedAt
        ) VALUES (
          'primary_profile', 'STANDARD_CYCLIC', 'CYCLIC', 'PREVENTING',
          0, 0, '["Track pain"]', '2026-11-01T08:00:00', '2026-11-01T08:00:00'
        )
        """.trimIndent(),
      )
      close()
    }

    val migrated =
      migrationTestHelper.runMigrationsAndValidate(
        dbName,
        2,
        true,
        EndoLogMigrations.MIGRATION_1_2,
      )
    val cursor = migrated.query("SELECT id, onboardingStateKey, preferredEmergencyRegionCode FROM profiles")
    assertTrue(cursor.moveToFirst())
    assertEquals("primary_profile", cursor.getString(0))
    assertEquals("STANDARD_CYCLIC", cursor.getString(1))
    assertEquals("GB", cursor.getString(2))
    cursor.close()
    migrated.close()
  }

  @Test
  fun migration2To3_createsTrackerTablesAndPreservesExistingData() {
    val dbName = "migration_test_v2_v3"
    migrationTestHelper.createDatabase(dbName, 2).apply {
      execSQL(
        """
        INSERT INTO profiles (
          id, onboardingStateKey, menstruationState, fertilityStatus,
          onHrt, suppressionTherapy, topGoalsJson, preferredEmergencyRegionCode,
          createdAt, updatedAt
        ) VALUES (
          'primary_profile', 'STANDARD_CYCLIC', 'CYCLIC', 'PREVENTING',
          0, 0, '["Track pain"]', 'GB', '2026-11-01T08:00:00', '2026-11-01T08:00:00'
        )
        """.trimIndent(),
      )
      close()
    }

    val migrated =
      migrationTestHelper.runMigrationsAndValidate(
        dbName,
        3,
        true,
        EndoLogMigrations.MIGRATION_2_3,
      )
    migrated.execSQL(
      """
      INSERT INTO tracker_items (
        id, title, scheduledTime, daysOfWeek, reminderEnabled,
        showDetailsInNotification, isActive, createdAt, updatedAt
      ) VALUES (
        't-1', 'Vitamin B', '20:00:00', 'MONDAY,TUESDAY', 1, 1, 1,
        '2026-11-30T08:00:00', '2026-11-30T08:00:00'
      )
      """.trimIndent(),
    )
    migrated.execSQL(
      """
      INSERT INTO tracker_logs (
        id, trackerId, date, status, updatedAt
      ) VALUES (
        'tl-1', 't-1', '2026-11-30', 'TAKEN', '2026-11-30T20:05:00'
      )
      """.trimIndent(),
    )
    val cursor = migrated.query("SELECT trackerId, status FROM tracker_logs WHERE date = '2026-11-30'")
    assertTrue(cursor.moveToFirst())
    assertEquals("t-1", cursor.getString(0))
    assertEquals("TAKEN", cursor.getString(1))
    cursor.close()
    migrated.close()
  }

  @Test
  fun all16EntitiesCrud_fertilityChangePreservesTreatments_backupRestoreAndDeleteWorkEndToEnd() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tempDir = Files.createTempDirectory("endolog_m1_full_test").toFile()
    val dispatcher = UnconfinedTestDispatcher(testScheduler)
    val testScope = TestScope(dispatcher)
    val logger = RecordingLogger()
    val masterCipher = InMemoryJvmMasterKeyCipher()
    val keyManager = KeyManager(context, masterCipher)
    val dbProvider = EndoLogDatabaseProvider(context, JvmFrameworkOpenHelperFactoryProvider())
    val prefsDataStore =
      PreferenceDataStoreFactory.create(
        scope = testScope.backgroundScope,
        produceFile = { File(tempDir, "prefs.preferences_pb") },
      )
    val prefsRepo = DataStoreAppPreferencesRepository(prefsDataStore, logger)
    val profileRepo = RoomProfileRepository(dbProvider, logger)
    val backupRepo =
      SafBackupAndExportRepository(
        context = context,
        databaseProvider = dbProvider,
        keyManager = keyManager,
        cryptoEngine = BackupCryptoEngine(),
        preferencesRepository = prefsRepo,
        dispatchers = AppDispatchers(io = dispatcher, default = dispatcher, main = dispatcher),
        clock = fixedClock,
        logger = logger,
      )

    try {
      val db = dbProvider.getDatabase()
      val today = LocalDate.now(fixedClock)
      val now = LocalDateTime.now(fixedClock)

      // Exercise all 16 DAOs
      db.profileDao().upsert(
        ProfileEntity(
          id = Profile.PRIMARY_PROFILE_ID,
          onboardingStateKey = OnboardingStatePreset.CONTINUOUS_HORMONES,
          menstruationState = MenstruationState.NONE_CONTINUOUS_HORMONES,
          fertilityStatus = FertilityStatus.PREVENTING,
          onHrt = false,
          suppressionTherapy = true,
          topGoalsJson = listOf("Reduce flares"),
          preferredEmergencyRegionCode = "GB",
          createdAt = now,
          updatedAt = now,
        ),
      )

      val checkIn =
        CheckInEntity(
          id = "chk-1",
          date = today,
          overallPain = 6,
          painLocationsJson = listOf("Lower left", "Pelvis"),
          functionImpact = FunctionImpact.LIMITED_HOME,
          goodDay = false,
          source = CheckInSource.NORMAL,
          isPartial = false,
          painQualityJson = listOf("Cramping"),
          painPattern = PainPattern.CYCLIC,
          fatigue = 5,
          brainFog = true,
          bleeding = BleedingLevel.SPOTTING,
          giSymptomsJson = listOf("Bloating"),
          bladderSymptomsJson = emptyList(),
          sleepQuality = 5,
          mood = 4,
          anxiety = 5,
          sexualPain = null,
          freeTextNote = "Flare marker",
          rotatingPromptId = "p-1",
          rotatingPromptText = "Sleep check",
          confirmedTagsJson = listOf("sleep"),
          redFlagTriggered = false,
          redFlagDismissedAt = null,
          createdAt = now,
          updatedAt = now,
        )
      db.checkInDao().upsert(checkIn)

      db.treatmentDao().upsert(
        TreatmentEntity(
          id = "trt-1",
          name = "Dienogest",
          dose = "2mg daily",
          regimen = RegimenType.CONTINUOUS,
          cycleActiveDays = null,
          cycleGapDays = null,
          startDate = today.minusDays(30),
          endDate = null,
          changeReason = null,
          isActive = true,
          createdAt = now,
          updatedAt = now,
        ),
      )
      db.treatmentDoseEventDao().upsert(
        TreatmentDoseEventEntity(
          id = "tde-1",
          treatmentId = "trt-1",
          date = today,
          status = DoseEventStatus.TAKEN,
          recordedAt = now,
        ),
      )
      db.sideEffectEventDao().upsert(
        SideEffectEventEntity(
          id = "see-1",
          treatmentId = "trt-1",
          sideEffectType = SideEffectType.HEADACHE,
          severity = 3,
          date = today,
          note = "Mild",
          createdAt = now,
        ),
      )
      db.medicationDoseDao().upsert(
        MedicationDoseEntity(
          id = "med-1",
          date = today,
          drugName = "Ibuprofen",
          doseText = "400mg",
          takenAt = now,
          timing = MedicationTiming.BEFORE_PEAK,
          reliefScore = 7,
          reliefLoggedAt = now.plusHours(2),
          reminderScheduled = true,
          createdAt = now,
        ),
      )
      db.surgeryDao().upsert(
        SurgeryEntity(
          id = "surg-1",
          date = today.minusYears(1),
          procedureName = "Excision laparoscopy",
          findings = "Pelvic sidewall lesions",
          lesionLocationsJson = listOf("Left uterosacral"),
          cystRemoval = true,
          adhesions = false,
          recoveryNotes = "Steady",
          baselinePain = 7,
          baselineFunctionImpact = FunctionImpact.STAYED_HOME,
          baselineGoodDayRate = 0.25f,
          createdAt = now,
          updatedAt = now,
        ),
      )
      db.scanReviewDao().upsert(
        ScanReviewEntity(
          id = "scan-1",
          date = today.minusMonths(2),
          reviewType = ScanReviewType.ULTRASOUND,
          cystSizeMm = 28,
          findingsNotes = "Monitoring",
          nextReviewDate = today.plusMonths(4),
          escalationPlan = "GP review if pain > 8",
          createdAt = now,
          updatedAt = now,
        ),
      )
      db.careTeamMemberDao().upsert(
        CareTeamMemberEntity(
          id = "care-1",
          role = CareTeamRole.GYNAECOLOGIST,
          clinicianOrClinicName = "BSGE Centre",
          lastContactDate = today.minusDays(20),
          notes = "6-month follow-up",
          createdAt = now,
          updatedAt = now,
        ),
      )
      db.physioLogDao().upsert(
        PhysioLogEntity(
          id = "phys-1",
          date = today,
          tightnessLevel = 4,
          painWithExam = 3,
          exercisesDone = true,
          response = PhysioResponse.HELPED,
          notes = null,
          createdAt = now,
        ),
      )
      db.comorbidityDao().upsert(
        ComorbidityEntity(
          id = "comorb-1",
          date = today,
          conditionType = ComorbidityType.IBS,
          isFlaring = true,
          severity = 6,
          note = null,
          createdAt = now,
        ),
      )
      db.voiceNoteDao().upsert(
        VoiceNoteEntity(
          id = "voice-1",
          checkInId = "chk-1",
          date = today,
          encryptedAudioFileName = "note1.enc",
          durationSeconds = 22,
          transcript = "Pain spiked after lunch",
          transcriptStatus = TranscriptStatus.DONE,
          createdAt = now,
          updatedAt = now,
        ),
      )
      db.customQuestionDao().upsert(
        CustomQuestionEntity(
          id = "cq-1",
          promptText = "Did heat pad help?",
          answerType = CustomAnswerType.YES_NO,
          displayOrder = 1,
          isActive = true,
          createdAt = now,
        ),
      )
      db.customAnswerDao().upsert(
        CustomAnswerEntity(
          id = "ca-1",
          questionId = "cq-1",
          checkInId = "chk-1",
          date = today,
          answerValue = "Yes",
          updatedAt = now,
        ),
      )
      db.lifeEventDao().upsert(
        LifeEventEntity(
          id = "life-1",
          date = today,
          title = "Switched medication timing",
          eventType = LifeEventType.LIFE,
          note = null,
          createdAt = now,
        ),
      )
      db.topQuestionDao().setActiveTopQuestion(
        TopQuestionEntity(
          id = "tq-1",
          questionText = "Should I adjust progesterone timing?",
          isActive = true,
          createdAt = now,
          updatedAt = now,
        ),
      )

      // Switching fertility status to ACTIVELY_TRYING preserves Treatment rows
      profileRepo.updateFertilityStatus(FertilityStatus.ACTIVELY_TRYING, now.plusMinutes(5))
      assertEquals(FertilityStatus.ACTIVELY_TRYING, profileRepo.getProfile()?.fertilityStatus)
      assertEquals(1, db.treatmentDao().getAll().size)

      // Create key material and a dummy encrypted audio file to test full wipe later
      keyManager.getOrCreateDatabasePassphrase()
      val audioFile = File(keyManager.encryptedAudioDirectory(), "note1.enc")
      audioFile.writeBytes(byteArrayOf(1, 2, 3, 4))

      // Create encrypted backup
      val backupStream = ByteArrayOutputStream()
      val writeResult =
        backupRepo.createEncryptedBackupToStream(
          outputStream = backupStream,
          passphraseChars = "very-strong-passphrase".toCharArray(),
          argon2Config = fastArgon2,
        )
      assertTrue(writeResult is BackupWriteResult.Success)
      assertEquals(16, (writeResult as BackupWriteResult.Success).totalRecordsExported)

      val encryptedBytes = backupStream.toByteArray()
      assertFalse(encryptedBytes.toString(Charsets.ISO_8859_1).contains("Dienogest"))

      // Export GDPR JSON
      val jsonOut = ByteArrayOutputStream()
      val jsonResult = backupRepo.exportFullGdprJsonToStream(jsonOut)
      assertTrue(jsonResult is GdprExportResult.Success)
      assertTrue(jsonOut.toString(Charsets.UTF_8.name()).contains("Dienogest"))

      // Wrong passphrase fails WITHOUT corrupting live DB
      val wrongRestore =
        backupRepo.restoreEncryptedBackupFromStream(
          inputStream = ByteArrayInputStream(encryptedBytes),
          passphraseChars = "wrong-passphrase-123".toCharArray(),
        )
      assertEquals(BackupRestoreResult.InvalidPassphrase, wrongRestore)
      assertEquals(1, db.treatmentDao().getAll().size)

      // Delete everything locally with typed DELETE
      val mismatch = backupRepo.permanentDeleteAll("delete")
      assertEquals(PermanentDeleteResult.ConfirmationMismatch, mismatch)
      assertTrue(audioFile.exists())

      val deleteResult = backupRepo.permanentDeleteAll("DELETE")
      assertEquals(PermanentDeleteResult.Success, deleteResult)
      assertFalse(audioFile.exists())
      assertFalse(context.getDatabasePath(EndoLogDatabase.DATABASE_NAME).exists())
      assertFalse(File(context.filesDir, "keystore_wrapped_db_key.bin").exists())
      assertFalse(prefsRepo.preferences.first().hasCompletedOnboarding)

      // Restore from encrypted backup recovers all 16 tables
      val restoreResult =
        backupRepo.restoreEncryptedBackupFromStream(
          inputStream = ByteArrayInputStream(encryptedBytes),
          passphraseChars = "very-strong-passphrase".toCharArray(),
        )
      assertTrue(restoreResult is BackupRestoreResult.Success)
      assertEquals(16, (restoreResult as BackupRestoreResult.Success).restoredEntityCount)
      val restoredDb = dbProvider.getDatabase()
      assertNotNull(restoredDb.checkInDao().getByDate(today))
      assertEquals("Dienogest", restoredDb.treatmentDao().getAll().single().name)
      assertEquals("Should I adjust progesterone timing?", restoredDb.topQuestionDao().observeActive().first()?.questionText)
      assertTrue(prefsRepo.preferences.first().hasCompletedOnboarding)
    } finally {
      dbProvider.closeAndDeleteDatabaseFiles()
      tempDir.deleteRecursively()
    }
  }

  private class JvmFrameworkOpenHelperFactoryProvider : DatabaseOpenHelperFactoryProvider {
    override val isSqlCipherEnabled: Boolean = false

    override fun createFactory(): SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory()
  }

  private class InMemoryJvmMasterKeyCipher : MasterKeyCipher {
    override val isKeystoreBacked: Boolean = false
    private val key = KeyGenerator.getInstance("AES").apply { init(256, SecureRandom()) }.generateKey()
    private val random = SecureRandom()

    override fun encrypt(plaintext: ByteArray): ByteArray {
      val iv = ByteArray(12).also { random.nextBytes(it) }
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
      return iv + cipher.doFinal(plaintext)
    }

    override fun decrypt(blob: ByteArray): ByteArray {
      val iv = blob.copyOfRange(0, 12)
      val body = blob.copyOfRange(12, blob.size)
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      return cipher.doFinal(body)
    }

    override fun deleteMasterKey() = Unit
  }

  private class RecordingLogger : AppLogger {
    override fun event(category: String, detail: String?) = Unit
    override fun error(category: String, throwable: Throwable?) = Unit
  }
}
