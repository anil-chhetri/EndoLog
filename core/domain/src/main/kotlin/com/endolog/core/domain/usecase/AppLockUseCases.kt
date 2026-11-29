package com.endolog.core.domain.usecase

import com.endolog.core.domain.lock.AppLockTimeoutEvaluator
import com.endolog.core.domain.lock.LockEvaluation
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.repository.AppPreferencesRepository
import java.time.Clock

class SetBiometricLockUseCase(
  private val preferencesRepository: AppPreferencesRepository,
) {
  suspend operator fun invoke(enabled: Boolean) {
    preferencesRepository.setBiometricLockEnabled(enabled)
    if (!enabled) {
      preferencesRepository.recordBackgroundTimestamp(null)
    }
  }
}

class RecordBackgroundTimestampUseCase(
  private val preferencesRepository: AppPreferencesRepository,
  private val clock: Clock,
) {
  suspend operator fun invoke() {
    preferencesRepository.recordBackgroundTimestamp(clock.millis())
  }
}

class EvaluateAppLockUseCase(
  private val evaluator: AppLockTimeoutEvaluator,
  private val clock: Clock,
) {
  operator fun invoke(
    preferences: AppPreferences,
    isColdLaunch: Boolean,
  ): LockEvaluation =
    evaluator.evaluateOnForeground(
      isBiometricLockEnabled = preferences.isBiometricLockEnabled,
      isColdLaunch = isColdLaunch,
      lastBackgroundedAtMillis = preferences.lastBackgroundedAtMillis,
      timeoutSeconds = preferences.biometricLockTimeoutSeconds,
      clock = clock,
    )
}
