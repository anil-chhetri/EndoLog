package com.endolog.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.repository.AppPreferencesRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * DataStore implementation for non-clinical (Class C) preferences only.
 * Clinical entities (Profile, CheckIn, Treatment, VoiceNote, TopQuestion) belong exclusively in
 * encrypted SQLCipher Room and must NEVER be written to DataStore.
 */
@Singleton
class DataStoreAppPreferencesRepository @Inject constructor(
  private val dataStore: DataStore<Preferences>,
  private val logger: AppLogger,
) : AppPreferencesRepository {

  private object Keys {
    val FLARE_MODE_ENABLED = booleanPreferencesKey("flare_mode_enabled")
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
    val BIOMETRIC_LOCK_TIMEOUT_SECONDS = longPreferencesKey("biometric_lock_timeout_seconds")
    val LAST_BACKGROUNDED_AT_MILLIS = longPreferencesKey("last_backgrounded_at_millis")
    val LAST_BACKUP_DATE_ISO = stringPreferencesKey("last_backup_date_iso")
    val SHOW_TRACKER_NOTIFICATION_DETAILS = booleanPreferencesKey("show_tracker_notification_details")
  }

  override val preferences: Flow<AppPreferences> =
    dataStore.data
      .catch { exception ->
        if (exception is IOException) {
          logger.error("preferences_read_io_error", exception)
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        AppPreferences(
          isFlareModeEnabled = prefs[Keys.FLARE_MODE_ENABLED] ?: false,
          hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
          isBiometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
          biometricLockTimeoutSeconds =
            prefs[Keys.BIOMETRIC_LOCK_TIMEOUT_SECONDS] ?: AppPreferences.DEFAULT_LOCK_TIMEOUT_SECONDS,
          lastBackgroundedAtMillis = prefs[Keys.LAST_BACKGROUNDED_AT_MILLIS],
          lastBackupDateIso = prefs[Keys.LAST_BACKUP_DATE_ISO],
          showTrackerNotificationDetails = prefs[Keys.SHOW_TRACKER_NOTIFICATION_DETAILS] ?: true,
        )
      }

  override suspend fun setFlareModeEnabled(enabled: Boolean) {
    dataStore.edit { prefs ->
      prefs[Keys.FLARE_MODE_ENABLED] = enabled
    }
    logger.event("flare_mode_toggled", "enabled=$enabled")
  }

  override suspend fun setOnboardingCompleted(completed: Boolean) {
    dataStore.edit { prefs ->
      prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
    }
    logger.event("onboarding_completed_updated", "completed=$completed")
  }

  override suspend fun setBiometricLockEnabled(enabled: Boolean) {
    dataStore.edit { prefs ->
      prefs[Keys.BIOMETRIC_LOCK_ENABLED] = enabled
    }
    logger.event("biometric_lock_toggled", "enabled=$enabled")
  }

  override suspend fun recordBackgroundTimestamp(timestampMillis: Long?) {
    dataStore.edit { prefs ->
      if (timestampMillis == null) {
        prefs.remove(Keys.LAST_BACKGROUNDED_AT_MILLIS)
      } else {
        prefs[Keys.LAST_BACKGROUNDED_AT_MILLIS] = timestampMillis
      }
    }
  }

  override suspend fun setLastBackupDateIso(dateIso: String?) {
    dataStore.edit { prefs ->
      if (dateIso == null) {
        prefs.remove(Keys.LAST_BACKUP_DATE_ISO)
      } else {
        prefs[Keys.LAST_BACKUP_DATE_ISO] = dateIso
      }
    }
    logger.event("backup_metadata_updated")
  }

  override suspend fun setShowTrackerNotificationDetails(showDetails: Boolean) {
    dataStore.edit { prefs ->
      prefs[Keys.SHOW_TRACKER_NOTIFICATION_DETAILS] = showDetails
    }
    logger.event("tracker_notification_privacy_updated", "showDetails=$showDetails")
  }

  suspend fun clearAllPreferences() {
    dataStore.edit { prefs ->
      prefs.clear()
    }
    logger.event("non_clinical_preferences_cleared")
  }
}
