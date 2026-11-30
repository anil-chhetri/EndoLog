package com.example.di

import com.example.audio.AndroidOnDeviceSpeechTranscriber
import com.example.audio.AndroidVoiceAudioPlayer
import com.example.audio.AndroidVoiceAudioRecorder
import com.example.audio.OnDeviceSpeechTranscriber
import com.example.audio.VoiceAudioPlayer
import com.example.audio.VoiceAudioRecorder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioModule {

  @Binds
  @Singleton
  abstract fun bindVoiceAudioRecorder(
    impl: AndroidVoiceAudioRecorder,
  ): VoiceAudioRecorder

  @Binds
  @Singleton
  abstract fun bindVoiceAudioPlayer(
    impl: AndroidVoiceAudioPlayer,
  ): VoiceAudioPlayer

  @Binds
  @Singleton
  abstract fun bindOnDeviceSpeechTranscriber(
    impl: AndroidOnDeviceSpeechTranscriber,
  ): OnDeviceSpeechTranscriber
}
