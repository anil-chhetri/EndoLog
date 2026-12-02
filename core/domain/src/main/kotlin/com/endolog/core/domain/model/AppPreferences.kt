package com.endolog.core.domain.model

/**
 * Non-clinical (Class C) application preferences only.
 * Never store Class A/B clinical data, check-ins, treatments, or Top Question text here.
 */
data class AppPreferences(
  val isFlareModeEnabled: Boolean = false,
  val hasCompletedOnboarding: Boolean = false,
  val isBiometricLockEnabled: Boolean = false,
  val biometricLockTimeoutSeconds: Long = DEFAULT_LOCK_TIMEOUT_SECONDS,
  val lastBackgroundedAtMillis: Long? = null,
  val lastBackupDateIso: String? = null,
  val showTrackerNotificationDetails: Boolean = true,
) {
  companion object {
    const val DEFAULT_LOCK_TIMEOUT_SECONDS = 60L
  }
}
