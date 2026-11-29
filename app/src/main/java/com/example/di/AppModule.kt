package com.example.di

import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.time.AppDispatchers
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

  @Provides
  @Singleton
  fun provideClock(): Clock = Clock.systemDefaultZone()

  @Provides
  @Singleton
  fun provideAppDispatchers(): AppDispatchers =
    AppDispatchers(
      io = Dispatchers.IO,
      default = Dispatchers.Default,
      main = Dispatchers.Main,
    )

  @Provides
  @Singleton
  fun provideSignalEngineConfig(): SignalEngineConfig = SignalEngineConfig()

  @Provides
  @Singleton
  fun provideEmergencyGuidanceConfig(): EmergencyGuidanceConfig =
    EmergencyGuidanceConfig.ukDefault()
}
