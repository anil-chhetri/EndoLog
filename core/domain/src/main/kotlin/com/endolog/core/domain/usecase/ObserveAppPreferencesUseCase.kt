package com.endolog.core.domain.usecase

import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.repository.AppPreferencesRepository
import kotlinx.coroutines.flow.Flow

class ObserveAppPreferencesUseCase(
  private val repository: AppPreferencesRepository,
) {
  operator fun invoke(): Flow<AppPreferences> = repository.preferences
}
