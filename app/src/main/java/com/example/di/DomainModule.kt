package com.example.di

import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

  @Provides
  fun provideObserveAppPreferencesUseCase(
    repository: AppPreferencesRepository,
  ): ObserveAppPreferencesUseCase = ObserveAppPreferencesUseCase(repository)

  @Provides
  fun provideSetFlareModeUseCase(
    repository: AppPreferencesRepository,
  ): SetFlareModeUseCase = SetFlareModeUseCase(repository)
}
