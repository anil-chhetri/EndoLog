package com.endolog.core.domain.usecase

import com.endolog.core.domain.repository.AppPreferencesRepository

class SetFlareModeUseCase(
  private val repository: AppPreferencesRepository,
) {
  suspend operator fun invoke(enabled: Boolean) {
    repository.setFlareModeEnabled(enabled)
  }
}
