package com.endolog.core.domain.repository

import com.endolog.core.domain.model.AppPreferences
import kotlinx.coroutines.flow.Flow

interface AppPreferencesRepository {
  val preferences: Flow<AppPreferences>

  suspend fun setFlareModeEnabled(enabled: Boolean)

  suspend fun setOnboardingCompleted(completed: Boolean)

  suspend fun setBiometricLockEnabled(enabled: Boolean)

  suspend fun recordBackgroundTimestamp(timestampMillis: Long?)

  suspend fun setLastBackupDateIso(dateIso: String?)

  suspend fun setShowTrackerNotificationDetails(showDetails: Boolean)
}
