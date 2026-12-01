package com.endolog.core.data.repository

import androidx.room.withTransaction
import com.endolog.core.data.db.EndoLogDatabase
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.db.entity.CustomAnswerEntity
import com.endolog.core.data.db.entity.CustomQuestionEntity
import com.endolog.core.data.db.entity.TopQuestionEntity
import com.endolog.core.data.db.entity.VoiceNoteEntity
import com.endolog.core.data.security.EncryptedAudioStorage
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.CustomAnswer
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.repository.CustomQuestionSaveResult
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.repository.TopQuestionSaveResult
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomTier2Repository @Inject constructor(
  private val databaseProvider: EndoLogDatabaseProvider,
  private val encryptedAudioStorage: EncryptedAudioStorage,
  private val clock: Clock,
  private val logger: AppLogger,
) : Tier2Repository {

  private fun db(): EndoLogDatabase = databaseProvider.getDatabase()

  override fun observeVoiceNotesByCheckIn(checkInId: String): Flow<List<VoiceNote>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.voiceNoteDao().observeByCheckIn(checkInId).map { list -> list.map { it.toDomain() } }
    }

  override fun observeAllVoiceNotes(): Flow<List<VoiceNote>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.voiceNoteDao().observeAll().map { list -> list.map { it.toDomain() } }
    }

  override suspend fun upsertVoiceNote(voiceNote: VoiceNote) {
    db().voiceNoteDao().upsert(voiceNote.toEntity())
    logger.event("voice_note_upserted")
  }

  override suspend fun deleteVoiceNote(voiceNoteId: String) {
    val database = db()
    val existing = database.voiceNoteDao().getById(voiceNoteId)
    database.voiceNoteDao().deleteById(voiceNoteId)
    if (existing != null) {
      encryptedAudioStorage.deleteAudioFile(existing.encryptedAudioFileName)
    }
    logger.event("voice_note_deleted")
  }

  override fun observeActiveCustomQuestions(): Flow<List<CustomQuestion>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.customQuestionDao().observeActive().map { list -> list.map { it.toDomain() } }
    }

  override suspend fun addCustomQuestion(
    promptText: String,
    answerType: CustomAnswerType,
  ): CustomQuestionSaveResult {
    val trimmed = promptText.trim()
    if (trimmed.isEmpty()) {
      return CustomQuestionSaveResult.ValidationError("Please enter a question to pin.")
    }
    val database = db()
    val now = LocalDateTime.now(clock)
    val result =
      database.withTransaction {
        val active = database.customQuestionDao().getActive()
        if (active.size >= Tier2Repository.MAX_ACTIVE_CUSTOM_QUESTIONS) {
          return@withTransaction CustomQuestionSaveResult.MaxActiveLimitReached
        }
        val nextOrder = (active.maxOfOrNull { it.displayOrder } ?: 0) + 1
        val entity =
          CustomQuestionEntity(
            id = UUID.randomUUID().toString(),
            promptText = trimmed,
            answerType = answerType,
            displayOrder = nextOrder,
            isActive = true,
            createdAt = now,
          )
        database.customQuestionDao().upsert(entity)
        CustomQuestionSaveResult.Saved(entity.toDomain())
      }
    if (result is CustomQuestionSaveResult.Saved) {
      logger.event("custom_question_added")
    }
    return result
  }

  override suspend fun deactivateCustomQuestion(questionId: String) {
    db().customQuestionDao().deactivateById(questionId)
    logger.event("custom_question_deactivated")
  }

  override fun observeCustomAnswersByCheckIn(checkInId: String): Flow<List<CustomAnswer>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.customAnswerDao().observeByCheckIn(checkInId).map { list -> list.map { it.toDomain() } }
    }

  override suspend fun upsertCustomAnswer(
    questionId: String,
    checkInId: String,
    date: LocalDate,
    answerValue: String,
  ) {
    val database = db()
    val now = LocalDateTime.now(clock)
    database.withTransaction {
      val existing =
        database.customAnswerDao().getAll().firstOrNull {
          it.questionId == questionId && it.checkInId == checkInId
        }
      database.customAnswerDao().upsert(
        CustomAnswerEntity(
          id = existing?.id ?: UUID.randomUUID().toString(),
          questionId = questionId,
          checkInId = checkInId,
          date = date,
          answerValue = answerValue,
          updatedAt = now,
        ),
      )
    }
    logger.event("custom_answer_upserted")
  }

  override suspend fun deleteCustomAnswer(
    questionId: String,
    checkInId: String,
  ) {
    db().customAnswerDao().deleteByQuestionAndCheckIn(questionId = questionId, checkInId = checkInId)
    logger.event("custom_answer_deleted")
  }

  override fun observeActiveTopQuestion(): Flow<TopQuestion?> =
    databaseProvider.observeWhenAvailable(emptyValue = null) { database ->
      database.topQuestionDao().observeActive().map { it?.toDomain() }
    }

  override suspend fun setTopQuestion(questionText: String): TopQuestionSaveResult {
    val trimmed = questionText.trim()
    if (trimmed.isEmpty()) {
      return TopQuestionSaveResult.ValidationError("Please enter a question to save.")
    }
    if (trimmed.length > TopQuestion.MAX_QUESTION_LENGTH) {
      return TopQuestionSaveResult.ValidationError(
        "Top Question must be ${TopQuestion.MAX_QUESTION_LENGTH} characters or fewer.",
      )
    }
    val now = LocalDateTime.now(clock)
    val entity =
      TopQuestionEntity(
        id = UUID.randomUUID().toString(),
        questionText = trimmed,
        isActive = true,
        createdAt = now,
        updatedAt = now,
      )
    db().topQuestionDao().setActiveTopQuestion(entity)
    logger.event("top_question_updated")
    return TopQuestionSaveResult.Saved(entity.toDomain())
  }

  override suspend fun clearTopQuestion() {
    db().topQuestionDao().deactivateAll()
    logger.event("top_question_cleared")
  }

  private fun VoiceNoteEntity.toDomain(): VoiceNote =
    VoiceNote(
      id = id,
      checkInId = checkInId,
      date = date,
      encryptedAudioFileName = encryptedAudioFileName,
      durationSeconds = durationSeconds,
      transcript = transcript,
      transcriptStatus = transcriptStatus,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun VoiceNote.toEntity(): VoiceNoteEntity =
    VoiceNoteEntity(
      id = id,
      checkInId = checkInId,
      date = date,
      encryptedAudioFileName = encryptedAudioFileName,
      durationSeconds = durationSeconds,
      transcript = transcript,
      transcriptStatus = transcriptStatus,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun CustomQuestionEntity.toDomain(): CustomQuestion =
    CustomQuestion(
      id = id,
      promptText = promptText,
      answerType = answerType,
      displayOrder = displayOrder,
      isActive = isActive,
      createdAt = createdAt,
    )

  private fun CustomAnswerEntity.toDomain(): CustomAnswer =
    CustomAnswer(
      id = id,
      questionId = questionId,
      checkInId = checkInId,
      date = date,
      answerValue = answerValue,
      updatedAt = updatedAt,
    )

  private fun TopQuestionEntity.toDomain(): TopQuestion =
    TopQuestion(
      id = id,
      questionText = questionText,
      isActive = isActive,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )
}
