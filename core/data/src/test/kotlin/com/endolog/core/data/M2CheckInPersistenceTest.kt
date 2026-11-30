package com.endolog.core.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.repository.RoomClinicalDataRepository
import com.endolog.core.data.security.KeyManager
import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.FunctionImpact
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M2CheckInPersistenceTest {

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T11:00:00Z"), ZoneOffset.UTC)

  @Test
  fun upsertByDate_preservesIdAndCreatedAt_persistsPartialMidCheckIn_andRecordsRedFlagDismissal() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbProvider = EndoLogDatabaseProvider(context, JvmFrameworkOpenHelperFactoryProvider())
    val keyManager = KeyManager(context, InMemoryJvmMasterKeyCipher())
    val repo =
      RoomClinicalDataRepository(
        databaseProvider = dbProvider,
        keyManager = keyManager,
        clock = fixedClock,
        logger = RecordingLogger(),
      )

    try {
      val today = LocalDate.now(fixedClock)
      val yesterday = today.minusDays(1)
      val now = LocalDateTime.now(fixedClock)

      // Save yesterday check-in
      repo.upsertCheckIn(
        CheckIn(
          id = "chk-yesterday",
          date = yesterday,
          overallPain = 8,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.STAYED_HOME,
          goodDay = false,
          source = CheckInSource.NORMAL,
          isPartial = false,
          createdAt = now.minusDays(1),
          updatedAt = now.minusDays(1),
        ),
      )

      assertEquals(8, repo.getMostRecentPainBefore(today))

      // Partial save on today (kills app mid-check-in simulation)
      val firstSave =
        repo.upsertCheckIn(
          CheckIn(
            id = "chk-today-original",
            date = today,
            overallPain = 7,
            source = CheckInSource.FLARE_QUICK,
            isPartial = true,
            createdAt = now,
            updatedAt = now,
          ),
        )
      assertTrue(firstSave.isPartial)

      // Second upsert for same date using a new candidate id must keep "chk-today-original" & createdAt
      val secondSave =
        repo.upsertCheckIn(
          firstSave.copy(
            id = "chk-ignored-duplicate-id",
            painLocations = listOf("Pelvis"),
            functionImpact = FunctionImpact.BEDBOUND,
            goodDay = false,
            bleeding = BleedingLevel.HEAVY,
            redFlagTriggered = true,
          ),
        )
      assertEquals("chk-today-original", secondSave.id)
      assertFalse(secondSave.isPartial)
      assertTrue(secondSave.redFlagTriggered)
      assertEquals(1, dbProvider.getDatabase().checkInDao().getAll().count { it.date == today })

      // Red-flag dismissal writes timestamp without deleting entry
      repo.recordRedFlagDismissal(today, now.plusMinutes(2))
      val loaded = repo.observeCheckInByDate(today).first()
      assertNotNull(loaded)
      assertNotNull(loaded!!.redFlagDismissedAt)
      assertEquals(7, loaded.overallPain)
      assertEquals(BleedingLevel.HEAVY, loaded.bleeding)
    } finally {
      dbProvider.closeAndDeleteDatabaseFiles()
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
