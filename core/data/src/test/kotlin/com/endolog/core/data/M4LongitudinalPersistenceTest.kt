package com.endolog.core.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.repository.RoomClinicalDataRepository
import com.endolog.core.data.repository.RoomLongitudinalRepository
import com.endolog.core.data.repository.RoomProfileRepository
import com.endolog.core.data.security.KeyManager
import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.repository.LongitudinalSaveResult
import com.endolog.core.domain.state.StateResolver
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
class M4LongitudinalPersistenceTest {

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC)

  @Test
  fun longitudinalModules_persistAcrossAllEightModulesAndLifeEventsWithInvariants() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbProvider = EndoLogDatabaseProvider(context, JvmFrameworkOpenHelperFactoryProvider())
    val cipher = InMemoryJvmMasterKeyCipher()
    val keyManager = KeyManager(context, cipher)
    val logger = RecordingLogger()
    val longitudinalRepo = RoomLongitudinalRepository(dbProvider, fixedClock, logger)
    val clinicalRepo = RoomClinicalDataRepository(dbProvider, keyManager, fixedClock, logger)
    val profileRepo = RoomProfileRepository(dbProvider, logger)

    try {
      val today = LocalDate.now(fixedClock)
      val now = LocalDateTime.now(fixedClock)

      // T16: Save treatment, log doses + side effects, enforce required changeReason on edit/stop
      val txSave =
        longitudinalRepo.saveTreatment(
          name = "Dienogest",
          dose = "2 mg daily",
          regimen = RegimenType.CONTINUOUS,
          startDate = today.minusDays(10),
        )
      assertTrue(txSave is LongitudinalSaveResult.Saved)
      val tx = (txSave as LongitudinalSaveResult.Saved).value

      // Editing without changeReason is rejected
      val missingReason =
        longitudinalRepo.saveTreatment(
          existingId = tx.id,
          name = "Dienogest",
          dose = "2 mg daily",
          regimen = RegimenType.CONTINUOUS,
          startDate = tx.startDate,
          isActive = false,
          changeReason = "  ",
        )
      assertTrue(missingReason is LongitudinalSaveResult.ValidationError)

      val stoppedWithReason =
        longitudinalRepo.saveTreatment(
          existingId = tx.id,
          name = "Dienogest",
          dose = "2 mg daily",
          regimen = RegimenType.CONTINUOUS,
          startDate = tx.startDate,
          endDate = today,
          changeReason = "Switched while trying to conceive",
          isActive = false,
        )
      assertTrue(stoppedWithReason is LongitudinalSaveResult.Saved)
      assertEquals("Switched while trying to conceive", longitudinalRepo.observeTreatments().first().first().changeReason)

      longitudinalRepo.logTreatmentDoseEvent(tx.id, today.minusDays(1), DoseEventStatus.TAKEN)
      longitudinalRepo.logTreatmentDoseEvent(tx.id, today, DoseEventStatus.MISSED)
      assertEquals(2, longitudinalRepo.observeAllTreatmentDoseEvents().first().size)

      val se =
        longitudinalRepo.logSideEffectEvent(
          treatmentId = tx.id,
          sideEffectType = SideEffectType.NAUSEA,
          severity = 3,
          date = today,
          note = "Mild evening nausea",
        )
      assertTrue(se is LongitudinalSaveResult.Saved)
      assertEquals(1, longitudinalRepo.observeAllSideEffectEvents().first().size)

      // T17: Multiple rescue meds same day + delayed relief attached to exact dose
      val med1 =
        (longitudinalRepo.addMedicationDose(
          drugName = "Ibuprofen",
          doseText = "400 mg",
          takenAt = now.minusHours(3),
          timing = MedicationTiming.BEFORE_PEAK,
        ) as LongitudinalSaveResult.Saved).value
      val med2 =
        (longitudinalRepo.addMedicationDose(
          drugName = "Naproxen",
          doseText = "250 mg",
          takenAt = now.minusHours(1),
          timing = MedicationTiming.AFTER_PEAK,
        ) as LongitudinalSaveResult.Saved).value

      val updatedMed1 = longitudinalRepo.logMedicationRelief(med1.id, 8)
      assertTrue(updatedMed1 is LongitudinalSaveResult.Saved)
      val storedMeds = longitudinalRepo.observeMedicationDoses().first()
      assertEquals(2, storedMeds.size)
      assertEquals(8, storedMeds.first { it.id == med1.id }.reliefScore)
      assertEquals(null, storedMeds.first { it.id == med2.id }.reliefScore)

      // T18: Surgery frozen pre-surgery baseline is NEVER overwritten by later CheckIns
      val surgery =
        (longitudinalRepo.saveSurgery(
          date = today.minusDays(7),
          procedureName = "Diagnostic & excision laparoscopy",
          lesionLocations = listOf("Right ovary", "Pouch of Douglas"),
          cystRemoval = true,
          adhesions = true,
          baselinePain = 8,
          baselineFunctionImpact = FunctionImpact.BEDBOUND,
          baselineGoodDayRate = 0.2f,
        ) as LongitudinalSaveResult.Saved).value

      clinicalRepo.upsertCheckIn(
        CheckIn(
          id = "chk-post-surg",
          date = today,
          overallPain = 2,
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
          isPartial = false,
          createdAt = now,
          updatedAt = now,
        ),
      )
      val persistedSurgery = longitudinalRepo.observeSurgeries().first().first { it.id == surgery.id }
      assertEquals(8, persistedSurgery.baselinePain)
      assertEquals(FunctionImpact.BEDBOUND, persistedSurgery.baselineFunctionImpact)
      assertEquals(0.2f, persistedSurgery.baselineGoodDayRate)

      val scan =
        longitudinalRepo.saveScanReview(
          date = today.minusDays(2),
          reviewType = ScanReviewType.ULTRASOUND,
          cystSizeMm = 28,
          findingsNotes = "Stable endometrioma",
          nextReviewDate = today.plusDays(90),
          escalationPlan = "Escalate to specialist if fever or severe acute pain",
        )
      assertTrue(scan is LongitudinalSaveResult.Saved)
      assertEquals(28, longitudinalRepo.observeScanReviews().first().first().cystSizeMm)

      // T19: Care Team, Physio, Comorbidities (unique per date+condition), and Fertility update preserving treatments
      val member =
        longitudinalRepo.saveCareTeamMember(
          role = CareTeamRole.SPECIALIST_CENTRE,
          clinicianOrClinicName = "BSGE Endometriosis Centre",
          lastContactDate = today.minusDays(14),
        )
      assertTrue(member is LongitudinalSaveResult.Saved)

      val physio =
        longitudinalRepo.savePhysioLog(
          date = today.minusDays(1),
          tightnessLevel = 6,
          painWithExam = 4,
          exercisesDone = true,
          response = PhysioResponse.HELPED,
          notes = "Breathing & gentle release helped",
        )
      assertTrue(physio is LongitudinalSaveResult.Saved)

      longitudinalRepo.upsertComorbidity(today, ComorbidityType.MIGRAINE, isFlaring = true)
      longitudinalRepo.upsertComorbidity(today, ComorbidityType.MIGRAINE, isFlaring = false)
      longitudinalRepo.upsertComorbidity(today, ComorbidityType.IBS, isFlaring = true)
      val dayComorbidities = longitudinalRepo.observeComorbiditiesByDate(today).first()
      assertEquals(2, dayComorbidities.size)
      assertFalse(dayComorbidities.first { it.conditionType == ComorbidityType.MIGRAINE }.isFlaring)
      assertTrue(dayComorbidities.first { it.conditionType == ComorbidityType.IBS }.isFlaring)

      val resolver = StateResolver()
      val initialProfile = resolver.presetToProfile(OnboardingStatePreset.CONTINUOUS_HORMONES, clock = fixedClock)
      profileRepo.upsertProfile(initialProfile)
      profileRepo.updateFertilityStatus(FertilityStatus.ACTIVELY_TRYING, now.plusMinutes(5))
      val updatedProfile = profileRepo.getProfile()!!
      assertEquals(FertilityStatus.ACTIVELY_TRYING, updatedProfile.fertilityStatus)
      assertTrue(resolver.resolve(updatedProfile).shouldPauseSuppressionPrompts)
      // Existing treatments must still be preserved!
      assertEquals(1, longitudinalRepo.observeTreatments().first().size)

      // T20: Life Event 121-char rejection & valid save
      val invalidLifeEvent =
        longitudinalRepo.saveLifeEvent(
          date = today,
          title = "a".repeat(121),
          eventType = LifeEventType.TRAVEL,
        )
      assertTrue(invalidLifeEvent is LongitudinalSaveResult.ValidationError)

      val validLifeEvent =
        longitudinalRepo.saveLifeEvent(
          date = today,
          title = "Started new flexible work schedule",
          eventType = LifeEventType.WORK,
          note = "Less commuting strain",
        )
      assertTrue(validLifeEvent is LongitudinalSaveResult.Saved)
      assertNotNull(longitudinalRepo.observeLifeEvents().first().firstOrNull())
    } finally {
      dbProvider.closeAndDeleteDatabaseFiles()
      keyManager.deleteAllKeyMaterialAndAudio()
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
