package com.endolog.core.data.repository

import androidx.room.withTransaction
import com.endolog.core.data.db.EndoLogDatabase
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.db.entity.CheckInEntity
import com.endolog.core.data.db.entity.TreatmentEntity
import com.endolog.core.data.security.KeyManager
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.repository.ClinicalDataRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class RoomClinicalDataRepository @Inject constructor(
  private val databaseProvider: EndoLogDatabaseProvider,
  private val keyManager: KeyManager,
  private val clock: Clock,
  private val logger: AppLogger,
) : ClinicalDataRepository {

  private fun db(): EndoLogDatabase = databaseProvider.getDatabase()

  override fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics> =
    databaseProvider.observeWhenAvailable(
      emptyValue =
        DatabaseDiagnostics(
          schemaVersion = EndoLogDatabase.CURRENT_VERSION,
          isSqlCipherEnabled = databaseProvider.isSqlCipherEnabled,
          isKeystoreBacked = keyManager.isKeystoreBacked,
          tableRowCounts = emptyMap(),
        ),
    ) { database ->
      val countFlows: List<Flow<Pair<String, Int>>> =
        listOf(
          database.profileDao().observeCount().map { "profiles" to it },
          database.checkInDao().observeCount().map { "check_ins" to it },
          database.treatmentDao().observeCount().map { "treatments" to it },
          database.treatmentDoseEventDao().observeCount().map { "treatment_dose_events" to it },
          database.sideEffectEventDao().observeCount().map { "side_effect_events" to it },
          database.medicationDoseDao().observeCount().map { "medication_doses" to it },
          database.surgeryDao().observeCount().map { "surgeries" to it },
          database.scanReviewDao().observeCount().map { "scan_reviews" to it },
          database.careTeamMemberDao().observeCount().map { "care_team_members" to it },
          database.physioLogDao().observeCount().map { "physio_logs" to it },
          database.comorbidityDao().observeCount().map { "comorbidities" to it },
          database.voiceNoteDao().observeCount().map { "voice_notes" to it },
          database.customQuestionDao().observeCount().map { "custom_questions" to it },
          database.customAnswerDao().observeCount().map { "custom_answers" to it },
          database.lifeEventDao().observeCount().map { "life_events" to it },
          database.topQuestionDao().observeCount().map { "top_questions" to it },
        )
      combine(countFlows) { pairs ->
        DatabaseDiagnostics(
          schemaVersion = EndoLogDatabase.CURRENT_VERSION,
          isSqlCipherEnabled = databaseProvider.isSqlCipherEnabled,
          isKeystoreBacked = keyManager.isKeystoreBacked,
          tableRowCounts = linkedMapOf(*pairs),
        )
      }
    }

  override fun observeTreatments(): Flow<List<Treatment>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.treatmentDao().observeAll().map { entities -> entities.map { it.toDomain() } }
    }

  override suspend fun insertSampleVerificationFixture(): Int {
    val database = db()
    val today = LocalDate.now(clock)
    val now = LocalDateTime.now(clock)
    database.withTransaction {
      val checkInId = UUID.randomUUID().toString()
      val existingCheckIn = database.checkInDao().getByDate(today)
      if (existingCheckIn == null) {
        database.checkInDao().upsert(
          CheckInEntity(
            id = checkInId,
            date = today,
            overallPain = 4,
            painLocationsJson = listOf("Lower abdomen"),
            functionImpact = FunctionImpact.MILD_WORK_AFFECTED,
            goodDay = true,
            source = CheckInSource.NORMAL,
            isPartial = false,
            painQualityJson = emptyList(),
            painPattern = null,
            fatigue = 3,
            brainFog = false,
            bleeding = null,
            giSymptomsJson = emptyList(),
            bladderSymptomsJson = emptyList(),
            sleepQuality = 7,
            mood = null,
            anxiety = null,
            sexualPain = null,
            freeTextNote = null,
            rotatingPromptId = null,
            rotatingPromptText = null,
            confirmedTagsJson = emptyList(),
            redFlagTriggered = false,
            redFlagDismissedAt = null,
            createdAt = now,
            updatedAt = now,
          ),
        )
      }

      if (database.treatmentDao().getAll().isEmpty()) {
        database.treatmentDao().upsert(
          TreatmentEntity(
            id = UUID.randomUUID().toString(),
            name = "Sample Hormone Regimen",
            dose = "1 daily",
            regimen = RegimenType.CONTINUOUS,
            cycleActiveDays = null,
            cycleGapDays = null,
            startDate = today.minusDays(14),
            endDate = null,
            changeReason = null,
            isActive = true,
            createdAt = now,
            updatedAt = now,
          ),
        )
      }
    }
    logger.event("m1_verification_fixture_inserted")
    return 1
  }

  private fun TreatmentEntity.toDomain(): Treatment =
    Treatment(
      id = id,
      name = name,
      dose = dose,
      regimen = regimen,
      cycleActiveDays = cycleActiveDays,
      cycleGapDays = cycleGapDays,
      startDate = startDate,
      endDate = endDate,
      changeReason = changeReason,
      isActive = isActive,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )
}
