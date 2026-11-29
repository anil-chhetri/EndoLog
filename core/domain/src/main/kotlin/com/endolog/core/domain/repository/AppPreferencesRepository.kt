package com.endolog.core.domain.repository

import com.endolog.core.domain.model.AppPreferences
import kotlinx.coroutines.flow.Flow

interface AppPreferencesRepository {
  val preferences: Flow<AppPreferences>

  suspend fun setFlareModeEnabled(enabled: Boolean)
}
