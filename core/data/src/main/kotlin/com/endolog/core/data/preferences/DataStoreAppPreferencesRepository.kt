package com.endolog.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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
 * Clinical entities (CheckIn, Treatment, VoiceNote, TopQuestion) belong exclusively in
 * encrypted SQLCipher Room (M1 T02) and must NEVER be written to DataStore.
 */
@Singleton
class DataStoreAppPreferencesRepository @Inject constructor(
  private val dataStore: DataStore<Preferences>,
  private val logger: AppLogger,
) : AppPreferencesRepository {

  private object Keys {
    val FLARE_MODE_ENABLED = booleanPreferencesKey("flare_mode_enabled")
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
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
        )
      }

  override suspend fun setFlareModeEnabled(enabled: Boolean) {
    dataStore.edit { prefs ->
      prefs[Keys.FLARE_MODE_ENABLED] = enabled
    }
    logger.event("flare_mode_toggled", "enabled=$enabled")
  }
}
