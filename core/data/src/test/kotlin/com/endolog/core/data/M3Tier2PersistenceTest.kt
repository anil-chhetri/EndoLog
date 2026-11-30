package com.endolog.core.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.repository.RoomClinicalDataRepository
import com.endolog.core.data.repository.RoomTier2Repository
import com.endolog.core.data.security.EncryptedAudioStorage
import com.endolog.core.data.security.KeyManager
import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.repository.CustomQuestionSaveResult
import com.endolog.core.domain.repository.TopQuestionSaveResult
import java.io.File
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
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M3Tier2PersistenceTest {

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T11:00:00Z"), ZoneOffset.UTC)

  @Test
  fun encryptedAudio_roundTripsAndDeletesFileWithVoiceNote_andCustomLimitsAndTopQuestionEnforced() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbProvider = EndoLogDatabaseProvider(context, JvmFrameworkOpenHelperFactoryProvider())
    val cipher = InMemoryJvmMasterKeyCipher()
    val sharedKeyManager = KeyManager(context, cipher)
    val storage = EncryptedAudioStorage(sharedKeyManager, cipher)
    val logger = RecordingLogger()
    val clinicalRepo = RoomClinicalDataRepository(dbProvider, sharedKeyManager, fixedClock, logger)
    val tier2Repo = RoomTier2Repository(dbProvider, storage, fixedClock, logger)

    try {
      val today = LocalDate.now(fixedClock)
      val now = LocalDateTime.now(fixedClock)
      val checkIn =
        clinicalRepo.upsertCheckIn(
          CheckIn(
            id = "chk-tier2-1",
            date = today,
            freeTextNote = "Pelvic cramping after coffee",
            rotatingPromptId = "prompt_different_today",
            rotatingPromptText = "What felt different today?",
            confirmedTags = listOf("Caffeine"),
            createdAt = now,
            updatedAt = now,
          ),
        )

      // 1. Encrypted audio saved cleanly (no plaintext bytes on disk), decrypts, and deletes with VoiceNote
      val rawPcm = "PLAINTEXT_MARKER_AUDIO_SAMPLES_65_SECONDS".encodeToByteArray()
      val fileName = storage.saveEncryptedAudio(rawPcm)
      assertTrue(fileName.endsWith(".enc"))
      val diskFile = File(sharedKeyManager.encryptedAudioDirectory(), fileName)
      assertTrue(diskFile.exists())
      assertFalse(diskFile.readBytes().decodeToString().contains("PLAINTEXT_MARKER"))
      assertArrayEquals(rawPcm, storage.readDecryptedAudio(fileName))

      val note =
        VoiceNote(
          id = "vn-1",
          checkInId = checkIn.id,
          date = today,
          encryptedAudioFileName = fileName,
          durationSeconds = 65,
          transcript = null,
          transcriptStatus = TranscriptStatus.FAILED,
          createdAt = now,
          updatedAt = now,
        )
      tier2Repo.upsertVoiceNote(note)
      assertEquals(1, tier2Repo.observeVoiceNotesByCheckIn(checkIn.id).first().size)
      assertEquals(TranscriptStatus.FAILED, tier2Repo.observeVoiceNotesByCheckIn(checkIn.id).first().first().transcriptStatus)

      tier2Repo.deleteVoiceNote(note.id)
      assertTrue(tier2Repo.observeVoiceNotesByCheckIn(checkIn.id).first().isEmpty())
      assertFalse(diskFile.exists())

      // 2. Custom Pinned Questions max 3 enforced; 4th blocked; deactivating unlocks a slot
      val q1 = tier2Repo.addCustomQuestion("Pain during intimacy", CustomAnswerType.SCALE_0_10)
      val q2 = tier2Repo.addCustomQuestion("Pelvic floor exercises", CustomAnswerType.YES_NO)
      val q3 = tier2Repo.addCustomQuestion("Magnesium taken", CustomAnswerType.YES_NO)
      assertTrue(q1 is CustomQuestionSaveResult.Saved)
      assertTrue(q2 is CustomQuestionSaveResult.Saved)
      assertTrue(q3 is CustomQuestionSaveResult.Saved)

      val q4 = tier2Repo.addCustomQuestion("Hydration level", CustomAnswerType.SHORT_TEXT)
      assertEquals(CustomQuestionSaveResult.MaxActiveLimitReached, q4)

      val activeQuestions = tier2Repo.observeActiveCustomQuestions().first()
      assertEquals(3, activeQuestions.size)

      val q1Id = (q1 as CustomQuestionSaveResult.Saved).question.id
      tier2Repo.upsertCustomAnswer(q1Id, checkIn.id, today, "4")
      assertEquals("4", tier2Repo.observeCustomAnswersByCheckIn(checkIn.id).first().first().answerValue)

      tier2Repo.deactivateCustomQuestion(q1Id)
      assertEquals(2, tier2Repo.observeActiveCustomQuestions().first().size)
      assertTrue(
        tier2Repo.addCustomQuestion("Sleep uninterrupted", CustomAnswerType.YES_NO) is CustomQuestionSaveResult.Saved,
      )

      // 3. Top Question one-active invariant + 280-char limit
      assertTrue(tier2Repo.setTopQuestion("a".repeat(281)) is TopQuestionSaveResult.ValidationError)
      assertTrue(tier2Repo.setTopQuestion("First question?") is TopQuestionSaveResult.Saved)
      assertTrue(tier2Repo.setTopQuestion("Second active question?") is TopQuestionSaveResult.Saved)
      val activeTop = tier2Repo.observeActiveTopQuestion().first()
      assertNotNull(activeTop)
      assertEquals("Second active question?", activeTop!!.questionText)
      assertEquals(1, dbProvider.getDatabase().topQuestionDao().getAll().count { it.isActive })

      tier2Repo.clearTopQuestion()
      assertNull(tier2Repo.observeActiveTopQuestion().first())
    } finally {
      dbProvider.closeAndDeleteDatabaseFiles()
      sharedKeyManager.deleteAllKeyMaterialAndAudio()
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
