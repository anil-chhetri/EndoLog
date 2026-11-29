package com.endolog.core.domain.lock

import java.time.Clock

data class LockEvaluation(
  val shouldLock: Boolean,
  val elapsedBackgroundSeconds: Long?,
)

class AppLockTimeoutEvaluator {

  fun evaluateOnForeground(
    isBiometricLockEnabled: Boolean,
    isColdLaunch: Boolean,
    lastBackgroundedAtMillis: Long?,
    timeoutSeconds: Long,
    clock: Clock,
  ): LockEvaluation {
    if (!isBiometricLockEnabled) {
      return LockEvaluation(shouldLock = false, elapsedBackgroundSeconds = null)
    }
    if (isColdLaunch) {
      return LockEvaluation(shouldLock = true, elapsedBackgroundSeconds = null)
    }
    if (lastBackgroundedAtMillis == null) {
      return LockEvaluation(shouldLock = false, elapsedBackgroundSeconds = null)
    }
    val elapsedMillis = (clock.millis() - lastBackgroundedAtMillis).coerceAtLeast(0L)
    val elapsedSeconds = elapsedMillis / 1_000L
    return LockEvaluation(
      shouldLock = elapsedSeconds >= timeoutSeconds,
      elapsedBackgroundSeconds = elapsedSeconds,
    )
  }
}
