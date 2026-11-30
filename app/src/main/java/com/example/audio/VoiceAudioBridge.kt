package com.example.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.tier2.VoiceTranscriptResult
import com.endolog.core.domain.time.AppDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class RecordedAudio(
  val pcmBytes: ByteArray,
  val durationSeconds: Int,
)

interface VoiceAudioRecorder {
  val isRecording: StateFlow<Boolean>
  val elapsedSeconds: StateFlow<Int>

  fun startRecording(): Result<Unit>

  fun stopRecording(): RecordedAudio?

  fun cancelRecording()
}

interface VoiceAudioPlayer {
  val playingNoteId: StateFlow<String?>

  fun play(
    noteId: String,
    pcmBytes: ByteArray,
    onComplete: () -> Unit = {},
  )

  fun stop()
}

interface OnDeviceSpeechTranscriber {
  suspend fun transcribePcm16kMono(pcmBytes: ByteArray): VoiceTranscriptResult
}

@Singleton
class AndroidVoiceAudioRecorder @Inject constructor(
  @ApplicationContext private val context: Context,
  private val dispatchers: AppDispatchers,
  private val logger: AppLogger,
) : VoiceAudioRecorder {

  private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
  private val _isRecording = MutableStateFlow(false)
  override val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

  private val _elapsedSeconds = MutableStateFlow(0)
  override val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

  private var audioRecord: AudioRecord? = null
  private var recordJob: Job? = null
  private var timerJob: Job? = null
  private val pcmBuffer = ByteArrayOutputStream()

  @SuppressLint("MissingPermission")
  override fun startRecording(): Result<Unit> {
    if (_isRecording.value) return Result.success(Unit)
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    if (!granted) {
      return Result.failure(SecurityException("Microphone permission not granted."))
    }

    val minBuffer =
      AudioRecord.getMinBufferSize(
        SAMPLE_RATE_HZ,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      ).coerceAtLeast(SAMPLE_RATE_HZ)

    val recorder =
      try {
        AudioRecord(
          MediaRecorder.AudioSource.MIC,
          SAMPLE_RATE_HZ,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          minBuffer * 2,
        )
      } catch (e: Exception) {
        logger.error("voice_recorder_init_failed", e)
        return Result.failure(e)
      }

    if (recorder.state != AudioRecord.STATE_INITIALIZED) {
      recorder.release()
      return Result.failure(IllegalStateException("AudioRecord failed to initialize."))
    }

    synchronized(pcmBuffer) {
      pcmBuffer.reset()
    }
    _elapsedSeconds.value = 0
    _isRecording.value = true
    audioRecord = recorder

    return try {
      recorder.startRecording()
      recordJob =
        scope.launch {
          val chunk = ByteArray(minBuffer)
          while (isActive && _isRecording.value) {
            val read = recorder.read(chunk, 0, chunk.size)
            if (read > 0) {
              synchronized(pcmBuffer) {
                pcmBuffer.write(chunk, 0, read)
              }
            }
          }
        }
      timerJob =
        scope.launch {
          while (isActive && _isRecording.value) {
            delay(1_000L)
            if (_isRecording.value) {
              _elapsedSeconds.value = _elapsedSeconds.value + 1
            }
          }
        }
      logger.event("voice_recording_started")
      Result.success(Unit)
    } catch (e: Exception) {
      logger.error("voice_recorder_start_failed", e)
      cancelRecording()
      Result.failure(e)
    }
  }

  override fun stopRecording(): RecordedAudio? {
    if (!_isRecording.value && audioRecord == null) return null
    _isRecording.value = false
    timerJob?.cancel()
    timerJob = null
    recordJob?.cancel()
    recordJob = null

    val recorder = audioRecord
    audioRecord = null
    runCatching {
      recorder?.stop()
    }
    runCatching {
      recorder?.release()
    }

    val bytes =
      synchronized(pcmBuffer) {
        val data = pcmBuffer.toByteArray()
        pcmBuffer.reset()
        data
      }
    val bytesDuration = (bytes.size / (SAMPLE_RATE_HZ * BYTES_PER_SAMPLE)).coerceAtLeast(0)
    val duration = maxOf(bytesDuration, _elapsedSeconds.value).coerceAtLeast(if (bytes.isNotEmpty()) 1 else 0)
    _elapsedSeconds.value = 0
    logger.event("voice_recording_stopped", "duration_s=$duration")
    return if (bytes.isEmpty()) null else RecordedAudio(pcmBytes = bytes, durationSeconds = duration)
  }

  override fun cancelRecording() {
    _isRecording.value = false
    timerJob?.cancel()
    timerJob = null
    recordJob?.cancel()
    recordJob = null
    val recorder = audioRecord
    audioRecord = null
    runCatching { recorder?.stop() }
    runCatching { recorder?.release() }
    synchronized(pcmBuffer) {
      pcmBuffer.reset()
    }
    _elapsedSeconds.value = 0
    logger.event("voice_recording_cancelled")
  }

  companion object {
    const val SAMPLE_RATE_HZ = 16_000
    const val BYTES_PER_SAMPLE = 2
  }
}

@Singleton
class AndroidVoiceAudioPlayer @Inject constructor(
  private val dispatchers: AppDispatchers,
  private val logger: AppLogger,
) : VoiceAudioPlayer {

  private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
  private val _playingNoteId = MutableStateFlow<String?>(null)
  override val playingNoteId: StateFlow<String?> = _playingNoteId.asStateFlow()

  private var playJob: Job? = null
  private var activeTrack: AudioTrack? = null

  override fun play(
    noteId: String,
    pcmBytes: ByteArray,
    onComplete: () -> Unit,
  ) {
    stop()
    if (pcmBytes.isEmpty()) {
      onComplete()
      return
    }
    _playingNoteId.value = noteId
    playJob =
      scope.launch {
        val minBuf =
          AudioTrack.getMinBufferSize(
            AndroidVoiceAudioRecorder.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
          ).coerceAtLeast(4096)

        val track =
          try {
            AudioTrack.Builder()
              .setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_MEDIA)
                  .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                  .build(),
              )
              .setAudioFormat(
                AudioFormat.Builder()
                  .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                  .setSampleRate(AndroidVoiceAudioRecorder.SAMPLE_RATE_HZ)
                  .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                  .build(),
              )
              .setTransferMode(AudioTrack.MODE_STREAM)
              .setBufferSizeInBytes(minBuf)
              .build()
          } catch (e: Exception) {
            logger.error("voice_playback_init_failed", e)
            _playingNoteId.value = null
            onComplete()
            return@launch
          }

        activeTrack = track
        try {
          track.play()
          var offset = 0
          while (isActive && offset < pcmBytes.size) {
            val length = minOf(minBuf, pcmBytes.size - offset)
            val written = track.write(pcmBytes, offset, length)
            if (written <= 0) break
            offset += written
          }
          runCatching { track.stop() }
        } finally {
          runCatching { track.release() }
          if (activeTrack === track) {
            activeTrack = null
          }
          if (_playingNoteId.value == noteId) {
            _playingNoteId.value = null
          }
          withContext(dispatchers.main) {
            onComplete()
          }
        }
      }
  }

  override fun stop() {
    playJob?.cancel()
    playJob = null
    val track = activeTrack
    activeTrack = null
    runCatching { track?.pause() }
    runCatching { track?.flush() }
    runCatching { track?.release() }
    _playingNoteId.value = null
  }
}

/**
 * T00 Option A: On-device offline speech transcription with graceful fallback.
 * Uses API 33+ on-device SpeechRecognizer with ParcelFileDescriptor audio pipe so plaintext audio
 * never touches disk and works in airplane mode when an on-device language pack is installed.
 * When unavailable (API < 33, missing offline pack, or error), returns Unavailable cleanly.
 */
@Singleton
class AndroidOnDeviceSpeechTranscriber @Inject constructor(
  @ApplicationContext private val context: Context,
  private val dispatchers: AppDispatchers,
  private val logger: AppLogger,
) : OnDeviceSpeechTranscriber {

  override suspend fun transcribePcm16kMono(pcmBytes: ByteArray): VoiceTranscriptResult {
    if (pcmBytes.isEmpty()) return VoiceTranscriptResult.Unavailable
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      logger.event("voice_transcription_unavailable", "reason=api_below_33")
      return VoiceTranscriptResult.Unavailable
    }
    val onDeviceAvailable =
      runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
    if (!onDeviceAvailable) {
      logger.event("voice_transcription_unavailable", "reason=on_device_model_unavailable")
      return VoiceTranscriptResult.Unavailable
    }

    return withTimeoutOrNull(TRANSCRIPTION_TIMEOUT_MS) {
      runCatching {
        transcribeViaOnDeviceRecognizer(pcmBytes)
      }.getOrElse { e ->
        logger.error("voice_transcription_exception", e)
        VoiceTranscriptResult.Unavailable
      }
    } ?: run {
      logger.event("voice_transcription_unavailable", "reason=timeout")
      VoiceTranscriptResult.Unavailable
    }
  }

  private suspend fun transcribeViaOnDeviceRecognizer(pcmBytes: ByteArray): VoiceTranscriptResult {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      return VoiceTranscriptResult.Unavailable
    }
    val pipe = ParcelFileDescriptor.createPipe()
    val readSide = pipe[0]
    val writeSide = pipe[1]

    return withContext(dispatchers.main) {
      val writerJob =
        CoroutineScope(dispatchers.io).launch {
          runCatching {
            ParcelFileDescriptor.AutoCloseOutputStream(writeSide).use { out ->
              out.write(pcmBytes)
              out.flush()
            }
          }
        }

      try {
        suspendCancellableCoroutine { cont ->
          val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
          val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
              putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
              )
              putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
              putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
              putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readSide)
              putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
              putExtra(
                RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING,
                AudioFormat.ENCODING_PCM_16BIT,
              )
              putExtra(
                RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE,
                AndroidVoiceAudioRecorder.SAMPLE_RATE_HZ,
              )
            }

          recognizer.setRecognitionListener(
            object : RecognitionListener {
              override fun onReadyForSpeech(params: Bundle?) = Unit
              override fun onBeginningOfSpeech() = Unit
              override fun onRmsChanged(rmsdB: Float) = Unit
              override fun onBufferReceived(buffer: ByteArray?) = Unit
              override fun onEndOfSpeech() = Unit
              override fun onPartialResults(partialResults: Bundle?) = Unit
              override fun onEvent(eventType: Int, params: Bundle?) = Unit

              override fun onError(error: Int) {
                runCatching { recognizer.destroy() }
                logger.event("voice_transcription_unavailable", "code=$error")
                if (cont.isActive) cont.resume(VoiceTranscriptResult.Unavailable)
              }

              override fun onResults(results: Bundle?) {
                val matches =
                  results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val text = matches.firstOrNull()?.trim().orEmpty()
                runCatching { recognizer.destroy() }
                if (text.isNotEmpty()) {
                  logger.event("voice_transcription_done")
                  if (cont.isActive) cont.resume(VoiceTranscriptResult.Done(text))
                } else {
                  logger.event("voice_transcription_unavailable", "reason=empty_result")
                  if (cont.isActive) cont.resume(VoiceTranscriptResult.Unavailable)
                }
              }
            },
          )

          cont.invokeOnCancellation {
            runCatching { recognizer.cancel() }
            runCatching { recognizer.destroy() }
          }

          recognizer.startListening(intent)
        }
      } finally {
        writerJob.cancel()
        runCatching { readSide.close() }
        runCatching { writeSide.close() }
      }
    }
  }

  companion object {
    private const val TRANSCRIPTION_TIMEOUT_MS = 15_000L
  }
}
