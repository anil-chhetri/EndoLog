package com.example

import com.endolog.core.domain.tier2.VoiceTranscriptResult
import com.example.audio.OnDeviceSpeechTranscriber
import com.example.audio.RecordedAudio
import com.example.audio.VoiceAudioPlayer
import com.example.audio.VoiceAudioRecorder
import com.example.di.AudioModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Module
@TestInstallIn(
  components = [SingletonComponent::class],
  replaces = [AudioModule::class],
)
object TestAudioModule {

  @Provides
  @Singleton
  fun provideFakeRecorderImpl(): FakeTestVoiceAudioRecorder = FakeTestVoiceAudioRecorder()

  @Provides
  @Singleton
  fun provideVoiceAudioRecorder(impl: FakeTestVoiceAudioRecorder): VoiceAudioRecorder = impl

  @Provides
  @Singleton
  fun provideFakePlayerImpl(): FakeTestVoiceAudioPlayer = FakeTestVoiceAudioPlayer()

  @Provides
  @Singleton
  fun provideVoiceAudioPlayer(impl: FakeTestVoiceAudioPlayer): VoiceAudioPlayer = impl

  @Provides
  @Singleton
  fun provideFakeTranscriberImpl(): FakeTestOnDeviceSpeechTranscriber =
    FakeTestOnDeviceSpeechTranscriber()

  @Provides
  @Singleton
  fun provideTranscriber(impl: FakeTestOnDeviceSpeechTranscriber): OnDeviceSpeechTranscriber = impl
}

class FakeTestVoiceAudioRecorder : VoiceAudioRecorder {
  private val _isRecording = MutableStateFlow(false)
  override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

  private val _elapsedSeconds = MutableStateFlow(0)
  override val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

  var nextAudio: RecordedAudio = RecordedAudio(ByteArray(320) { 0x2A }, durationSeconds = 65)

  override fun startRecording(): Result<Unit> {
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

class FakeTestVoiceAudioPlayer : VoiceAudioPlayer {
  private val _playingNoteId = MutableStateFlow<String?>(null)
  override val playingNoteId: StateFlow<String?> = _playingNoteId.asStateFlow()

  override fun play(
    noteId: String,
    pcmBytes: ByteArray,
    onComplete: () -> Unit,
  ) {
    _playingNoteId.value = noteId
  }

  override fun stop() {
    _playingNoteId.value = null
  }
}

class FakeTestOnDeviceSpeechTranscriber : OnDeviceSpeechTranscriber {
  var nextResult: VoiceTranscriptResult =
    VoiceTranscriptResult.Done("Had sharp pelvic cramping after coffee, heat pad helped")

  override suspend fun transcribePcm16kMono(pcmBytes: ByteArray): VoiceTranscriptResult = nextResult
}
