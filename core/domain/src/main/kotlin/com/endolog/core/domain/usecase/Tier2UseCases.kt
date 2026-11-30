package com.endolog.core.domain.usecase

import com.endolog.core.domain.model.CustomAnswer
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.repository.CustomQuestionSaveResult
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.repository.TopQuestionSaveResult
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ObserveVoiceNotesUseCase(
  private val repository: Tier2Repository,
) {
  operator fun invoke(checkInId: String): Flow<List<VoiceNote>> =
    repository.observeVoiceNotesByCheckIn(checkInId)
}

class SaveVoiceNoteUseCase(
  private val repository: Tier2Repository,
  private val clock: Clock,
) {
  suspend fun createPendingNote(
    checkInId: String,
    date: LocalDate,
    encryptedAudioFileName: String,
    durationSeconds: Int,
  ): VoiceNote {
    val now = LocalDateTime.now(clock)
    val note =
      VoiceNote(
        id = UUID.randomUUID().toString(),
        checkInId = checkInId,
        date = date,
        encryptedAudioFileName = encryptedAudioFileName,
        durationSeconds = durationSeconds.coerceAtLeast(0),
        transcript = null,
        transcriptStatus = TranscriptStatus.PENDING,
        createdAt = now,
        updatedAt = now,
      )
    repository.upsertVoiceNote(note)
    return note
  }

  suspend fun updateTranscription(
    voiceNote: VoiceNote,
    status: TranscriptStatus,
    transcript: String?,
  ): VoiceNote {
    val updated =
      voiceNote.copy(
        transcript = transcript?.takeIf { it.isNotBlank() },
        transcriptStatus = status,
        updatedAt = LocalDateTime.now(clock),
      )
    repository.upsertVoiceNote(updated)
    return updated
  }
}

class DeleteVoiceNoteUseCase(
  private val repository: Tier2Repository,
) {
  suspend operator fun invoke(voiceNoteId: String) {
    repository.deleteVoiceNote(voiceNoteId)
  }
}

class ObserveActiveCustomQuestionsUseCase(
  private val repository: Tier2Repository,
) {
  operator fun invoke(): Flow<List<CustomQuestion>> =
    repository.observeActiveCustomQuestions()
}

class AddCustomQuestionUseCase(
  private val repository: Tier2Repository,
) {
  suspend operator fun invoke(
    promptText: String,
    answerType: CustomAnswerType,
  ): CustomQuestionSaveResult {
    val trimmed = promptText.trim()
    if (trimmed.isEmpty()) {
      return CustomQuestionSaveResult.ValidationError("Please enter a question to pin.")
    }
    return repository.addCustomQuestion(trimmed, answerType)
  }
}

class DeactivateCustomQuestionUseCase(
  private val repository: Tier2Repository,
) {
  suspend operator fun invoke(questionId: String) {
    repository.deactivateCustomQuestion(questionId)
  }
}

class ObserveCustomAnswersUseCase(
  private val repository: Tier2Repository,
) {
  operator fun invoke(checkInId: String): Flow<List<CustomAnswer>> =
    repository.observeCustomAnswersByCheckIn(checkInId)
}

class SaveCustomAnswerUseCase(
  private val repository: Tier2Repository,
) {
  suspend operator fun invoke(
    questionId: String,
    checkInId: String,
    date: LocalDate,
    answerValue: String,
  ) {
    val trimmed = answerValue.trim()
    if (trimmed.isEmpty()) {
      repository.deleteCustomAnswer(questionId = questionId, checkInId = checkInId)
    } else {
      repository.upsertCustomAnswer(
        questionId = questionId,
        checkInId = checkInId,
        date = date,
        answerValue = trimmed,
      )
    }
  }
}

class ObserveActiveTopQuestionUseCase(
  private val repository: Tier2Repository,
) {
  operator fun invoke(): Flow<TopQuestion?> =
    repository.observeActiveTopQuestion()
}

class SetTopQuestionUseCase(
  private val repository: Tier2Repository,
) {
  suspend operator fun invoke(questionText: String): TopQuestionSaveResult {
    val trimmed = questionText.trim()
    if (trimmed.isEmpty()) {
      return TopQuestionSaveResult.ValidationError("Please enter a question to save.")
    }
    if (trimmed.length > TopQuestion.MAX_QUESTION_LENGTH) {
      return TopQuestionSaveResult.ValidationError(
        "Top Question must be ${TopQuestion.MAX_QUESTION_LENGTH} characters or fewer (${trimmed.length}/${TopQuestion.MAX_QUESTION_LENGTH}).",
      )
    }
    return repository.setTopQuestion(trimmed)
  }
}

class ClearTopQuestionUseCase(
  private val repository: Tier2Repository,
) {
  suspend operator fun invoke() {
    repository.clearTopQuestion()
  }
}
