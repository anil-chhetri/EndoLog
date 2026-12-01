package com.example

import com.endolog.core.data.security.MasterKeyCipher
import com.endolog.core.domain.model.CustomAnswer
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.repository.CustomQuestionSaveResult
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.repository.TopQuestionSaveResult
import com.endolog.core.domain.tier2.VoiceTranscriptResult
import com.example.audio.OnDeviceSpeechTranscriber
import com.example.audio.RecordedAudio
import com.example.audio.VoiceAudioPlayer
import com.example.audio.VoiceAudioRecorder
import java.security.SecureRandom
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakeTier2Repository(
  private val clock: Clock,
  private val onDeleteAudioFile: (String) -> Unit = {},
) : Tier2Repository {
  val voiceNotesState = MutableStateFlow<List<VoiceNote>>(emptyList())
  val customQuestionsState = MutableStateFlow<List<CustomQuestion>>(emptyList())
  val customAnswersState = MutableStateFlow<List<CustomAnswer>>(emptyList())
  val topQuestionsHistory = MutableStateFlow<List<TopQuestion>>(emptyList())

  override fun observeVoiceNotesByCheckIn(checkInId: String): Flow<List<VoiceNote>> =
    voiceNotesState.map { list -> list.filter { it.checkInId == checkInId } }

  override fun observeAllVoiceNotes(): Flow<List<VoiceNote>> = voiceNotesState

  override suspend fun upsertVoiceNote(voiceNote: VoiceNote) {
    val next = voiceNotesState.value.filterNot { it.id == voiceNote.id } + voiceNote
    voiceNotesState.value = next.sortedByDescending { it.createdAt }
  }

  override suspend fun deleteVoiceNote(voiceNoteId: String) {
    val existing = voiceNotesState.value.firstOrNull { it.id == voiceNoteId }
    voiceNotesState.value = voiceNotesState.value.filterNot { it.id == voiceNoteId }
    if (existing != null) {
      onDeleteAudioFile(existing.encryptedAudioFileName)
    }
  }

  override fun observeActiveCustomQuestions(): Flow<List<CustomQuestion>> =
    customQuestionsState.map { list -> list.filter { it.isActive }.sortedBy { it.displayOrder } }

  override suspend fun addCustomQuestion(
    promptText: String,
    answerType: CustomAnswerType,
  ): CustomQuestionSaveResult {
    val trimmed = promptText.trim()
    if (trimmed.isEmpty()) {
      return CustomQuestionSaveResult.ValidationError("Please enter a question to pin.")
    }
    val active = customQuestionsState.value.filter { it.isActive }
    if (active.size >= Tier2Repository.MAX_ACTIVE_CUSTOM_QUESTIONS) {
      return CustomQuestionSaveResult.MaxActiveLimitReached
    }
    val q =
      CustomQuestion(
        id = UUID.randomUUID().toString(),
        promptText = trimmed,
        answerType = answerType,
        displayOrder = (active.maxOfOrNull { it.displayOrder } ?: 0) + 1,
        isActive = true,
        createdAt = LocalDateTime.now(clock),
      )
    customQuestionsState.value = customQuestionsState.value + q
    return CustomQuestionSaveResult.Saved(q)
  }

  override suspend fun deactivateCustomQuestion(questionId: String) {
    customQuestionsState.value =
      customQuestionsState.value.map { if (it.id == questionId) it.copy(isActive = false) else it }
  }

  override fun observeCustomAnswersByCheckIn(checkInId: String): Flow<List<CustomAnswer>> =
    customAnswersState.map { list -> list.filter { it.checkInId == checkInId } }

  override suspend fun upsertCustomAnswer(
    questionId: String,
    checkInId: String,
    date: LocalDate,
    answerValue: String,
  ) {
    val now = LocalDateTime.now(clock)
    val existing =
      customAnswersState.value.firstOrNull { it.questionId == questionId && it.checkInId == checkInId }
    val nextItem =
      CustomAnswer(
        id = existing?.id ?: UUID.randomUUID().toString(),
        questionId = questionId,
        checkInId = checkInId,
        date = date,
        answerValue = answerValue,
        updatedAt = now,
      )
    customAnswersState.value =
      customAnswersState.value.filterNot { it.questionId == questionId && it.checkInId == checkInId } + nextItem
  }

  override suspend fun deleteCustomAnswer(
    questionId: String,
    checkInId: String,
  ) {
    customAnswersState.value =
      customAnswersState.value.filterNot { it.questionId == questionId && it.checkInId == checkInId }
  }

  override fun observeActiveTopQuestion(): Flow<TopQuestion?> =
    topQuestionsHistory.map { list -> list.firstOrNull { it.isActive } }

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
    val next =
      TopQuestion(
        id = UUID.randomUUID().toString(),
        questionText = trimmed,
        isActive = true,
        createdAt = now,
        updatedAt = now,
      )
    topQuestionsHistory.value =
      topQuestionsHistory.value.map { it.copy(isActive = false) } + next
    return TopQuestionSaveResult.Saved(next)
  }

  override suspend fun clearTopQuestion() {
    topQuestionsHistory.value = topQuestionsHistory.value.map { it.copy(isActive = false) }
  }
}

class JvmTestMasterKeyCipher : MasterKeyCipher {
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

class JvmFakeVoiceRecorder : VoiceAudioRecorder {
  private val _isRecording = MutableStateFlow(false)
  override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
  private val _elapsedSeconds = MutableStateFlow(0)
  override val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

  var nextAudio: RecordedAudio = RecordedAudio("SAMPLE_AUDIO".encodeToByteArray(), 65)
  var shouldFailStart: Boolean = false

  override fun startRecording(): Result<Unit> {
    if (shouldFailStart) return Result.failure(SecurityException("Denied"))
    _elapsedSeconds.value = nextAudio.durationSeconds
    _isRecording.value = true
    return Result.success(Unit)
  }

  override fun stopRecording(): RecordedAudio {
    _isRecording.value = false
    _elapsedSeconds.value = 0
    return nextAudio
  }

  override fun cancelRecording() {
    _isRecording.value = false
    _elapsedSeconds.value = 0
  }
}

class JvmFakeVoicePlayer : VoiceAudioPlayer {
  private val _playingNoteId = MutableStateFlow<String?>(null)
  override val playingNoteId: StateFlow<String?> = _playingNoteId.asStateFlow()
  var lastPlayedBytes: ByteArray? = null

  override fun play(noteId: String, pcmBytes: ByteArray, onComplete: () -> Unit) {
    lastPlayedBytes = pcmBytes
    _playingNoteId.value = noteId
  }

  override fun stop() {
    _playingNoteId.value = null
  }
}

class JvmFakeSpeechTranscriber : OnDeviceSpeechTranscriber {
  var nextResult: VoiceTranscriptResult =
    VoiceTranscriptResult.Done("Cramping and pelvic pain eased slightly with heat pad")

  override suspend fun transcribePcm16kMono(pcmBytes: ByteArray): VoiceTranscriptResult = nextResult
}
