package com.endolog.core.domain.tier2

sealed interface VoiceTranscriptResult {
  data class Done(val transcript: String) : VoiceTranscriptResult

  data object Unavailable : VoiceTranscriptResult

  data object Declined : VoiceTranscriptResult
}

object VoiceCaptureCopy {
  const val TRANSCRIPT_UNAVAILABLE = "Transcript unavailable — audio saved"
  const val TRANSCRIPT_DECLINED = "Transcription skipped — audio saved"
}
