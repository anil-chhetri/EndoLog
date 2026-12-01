package com.endolog.core.domain.repository

import com.endolog.core.domain.model.CustomAnswer
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.VoiceNote
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

sealed interface CustomQuestionSaveResult {
  data class Saved(val question: CustomQuestion) : CustomQuestionSaveResult

  data object MaxActiveLimitReached : CustomQuestionSaveResult

  data class ValidationError(val reason: String) : CustomQuestionSaveResult
}

sealed interface TopQuestionSaveResult {
  data class Saved(val topQuestion: TopQuestion) : TopQuestionSaveResult

  data class ValidationError(val reason: String) : TopQuestionSaveResult
}

interface Tier2Repository {
  fun observeVoiceNotesByCheckIn(checkInId: String): Flow<List<VoiceNote>>

  fun observeAllVoiceNotes(): Flow<List<VoiceNote>>

  suspend fun upsertVoiceNote(voiceNote: VoiceNote)

  suspend fun deleteVoiceNote(voiceNoteId: String)

  fun observeActiveCustomQuestions(): Flow<List<CustomQuestion>>

  suspend fun addCustomQuestion(
    promptText: String,
    answerType: CustomAnswerType,
  ): CustomQuestionSaveResult

  suspend fun deactivateCustomQuestion(questionId: String)

  fun observeCustomAnswersByCheckIn(checkInId: String): Flow<List<CustomAnswer>>

  suspend fun upsertCustomAnswer(
    questionId: String,
    checkInId: String,
    date: LocalDate,
    answerValue: String,
  )

  suspend fun deleteCustomAnswer(
    questionId: String,
    checkInId: String,
  )

  fun observeActiveTopQuestion(): Flow<TopQuestion?>

  suspend fun setTopQuestion(questionText: String): TopQuestionSaveResult

  suspend fun clearTopQuestion()

  companion object {
    const val MAX_ACTIVE_CUSTOM_QUESTIONS = 3
  }
}
