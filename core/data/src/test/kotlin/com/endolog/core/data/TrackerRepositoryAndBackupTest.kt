package com.endolog.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.data.backup.Argon2Config
import com.endolog.core.data.backup.BackupCryptoEngine
import com.endolog.core.data.backup.SafBackupAndExportRepository
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.preferences.DataStoreAppPreferencesRepository
import com.endolog.core.data.repository.RoomTrackerRepository
import com.endolog.core.data.security.KeyManager
import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.BackupRestoreResult
import com.endolog.core.domain.model.BackupWriteResult
import com.endolog.core.domain.model.GdprExportResult
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.time.AppDispatchers
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.security.SecureRandom
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackerRepositoryAndBackupTest {

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC)
  private val fastArgon2 = Argon2Config(memoryKiB = 4096, iterations = 1, parallelism = 1)

  @Test
  fun trackerCrud_perDateLogIsolation_andEncryptedBackupRestore() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tempDir = Files.createTempDirectory("endolog_tracker_repo_test").toFile()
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
    val trackerRepo = RoomTrackerRepository(dbProvider, logger)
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
      val today = LocalDate.now(fixedClock)
      val yesterday = today.minusDays(1)
      val now = LocalDateTime.now(fixedClock)

      val vitaminB =
        TrackerItem(
          id = "vit-b",
          title = "Vitamin B",
          scheduledTime = LocalTime.of(20, 0),
          daysOfWeek = DayOfWeek.entries.toSet(),
          reminderEnabled = true,
          showDetailsInNotification = true,
          isActive = true,
          createdAt = now,
          updatedAt = now,
        )
      trackerRepo.upsertTracker(vitaminB)
      trackerRepo.setTrackerStatusForDate("vit-b", today, TrackerStatus.TAKEN, now)
      trackerRepo.setTrackerStatusForDate("vit-b", yesterday, TrackerStatus.BLANK, now)

      assertEquals(TrackerStatus.TAKEN, trackerRepo.observeLogsByDate(today).first().firstOrNull { it.trackerId == "vit-b" }?.status)
      assertEquals(TrackerStatus.BLANK, trackerRepo.observeLogsByDate(yesterday).first().firstOrNull { it.trackerId == "vit-b" }?.status)
      assertNull(trackerRepo.observeLogsByDate(today.minusDays(3)).first().firstOrNull { it.trackerId == "vit-b" })

      val backupOut = ByteArrayOutputStream()
      val backupResult =
        backupRepo.createEncryptedBackupToStream(
          outputStream = backupOut,
          passphraseChars = "tracker-backup-pass-123".toCharArray(),
          argon2Config = fastArgon2,
        )
      assertTrue(backupResult is BackupWriteResult.Success)
      assertEquals(3, (backupResult as BackupWriteResult.Success).totalRecordsExported)

      val gdprOut = ByteArrayOutputStream()
      val gdprResult = backupRepo.exportFullGdprJsonToStream(gdprOut)
      assertTrue(gdprResult is GdprExportResult.Success)
      assertTrue(gdprOut.toString(Charsets.UTF_8.name()).contains("Vitamin B"))

      backupRepo.permanentDeleteAll("DELETE")
      assertTrue(trackerRepo.observeAllTrackers().first().isEmpty())

      val restoreResult =
        backupRepo.restoreEncryptedBackupFromStream(
          inputStream = ByteArrayInputStream(backupOut.toByteArray()),
          passphraseChars = "tracker-backup-pass-123".toCharArray(),
        )
      assertTrue(restoreResult is BackupRestoreResult.Success)
      assertEquals("Vitamin B", trackerRepo.getTrackerById("vit-b")?.title)
      assertEquals(TrackerStatus.TAKEN, trackerRepo.observeLogsByDate(today).first().firstOrNull { it.trackerId == "vit-b" }?.status)
      assertEquals(TrackerStatus.BLANK, trackerRepo.observeLogsByDate(yesterday).first().firstOrNull { it.trackerId == "vit-b" }?.status)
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
