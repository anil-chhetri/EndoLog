package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.usecase.EvaluateAppLockUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.RecordBackgroundTimestampUseCase
import com.endolog.core.domain.usecase.SetBiometricLockUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.UpdateFertilityStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MainUiState {
  data object Loading : MainUiState

  data class Loaded(
    val preferences: AppPreferences,
    val profile: Profile?,
    val visibilityState: VisibilityState?,
    val emergencyGuidanceConfig: EmergencyGuidanceConfig,
    val isLocked: Boolean,
    val lockStatusMessage: String? = null,
  ) : MainUiState {
    val isFlareModeEnabled: Boolean
      get() = preferences.isFlareModeEnabled

    val hasCompletedOnboarding: Boolean
      get() = preferences.hasCompletedOnboarding

    val isBiometricLockEnabled: Boolean
      get() = preferences.isBiometricLockEnabled
  }

  data class Error(val message: String) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
  private val observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  observeProfileUseCase: ObserveProfileUseCase,
  observeVisibilityStateUseCase: ObserveVisibilityStateUseCase,
  private val setFlareModeUseCase: SetFlareModeUseCase,
  private val setBiometricLockUseCase: SetBiometricLockUseCase,
  private val recordBackgroundTimestampUseCase: RecordBackgroundTimestampUseCase,
  private val evaluateAppLockUseCase: EvaluateAppLockUseCase,
  private val updateFertilityStatusUseCase: UpdateFertilityStatusUseCase,
  private val emergencyGuidanceConfig: EmergencyGuidanceConfig,
) : ViewModel() {

  private val isLockedState = MutableStateFlow(false)
  private val lockMessageState = MutableStateFlow<String?>(null)
  private var hasEvaluatedInitialLaunch = false

  val uiState: StateFlow<MainUiState> =
    combine(
      observeAppPreferencesUseCase(),
      observeProfileUseCase(),
      observeVisibilityStateUseCase(),
      isLockedState,
      lockMessageState,
    ) { prefs, profile, visibility, isLocked, lockMessage ->
      if (!hasEvaluatedInitialLaunch) {
        hasEvaluatedInitialLaunch = true
        val initialLock = evaluateAppLockUseCase(prefs, isColdLaunch = true)
        if (initialLock.shouldLock) {
          isLockedState.value = true
        }
      }
      MainUiState.Loaded(
        preferences = prefs,
        profile = profile,
        visibilityState = visibility,
        emergencyGuidanceConfig = emergencyGuidanceConfig,
        isLocked = isLockedState.value || isLocked,
        lockStatusMessage = lockMessage,
      ) as MainUiState
    }
      .catch {
        emit(MainUiState.Error("Unable to load app preferences."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState.Loading,
      )

  fun onToggleFlareMode(enabled: Boolean) {
    viewModelScope.launch {
      setFlareModeUseCase(enabled)
    }
  }

  fun onToggleBiometricLock(enabled: Boolean) {
    viewModelScope.launch {
      setBiometricLockUseCase(enabled)
      if (!enabled) {
        isLockedState.value = false
        lockMessageState.value = null
      }
    }
  }

  fun onBiometricHardwareUnavailable(message: String) {
    lockMessageState.value = message
  }

  fun onAppBackgrounded() {
    viewModelScope.launch {
      val prefs = observeAppPreferencesUseCase().first()
      if (prefs.isBiometricLockEnabled) {
        recordBackgroundTimestampUseCase()
      }
    }
  }

  fun onAppForegrounded() {
    viewModelScope.launch {
      val prefs = observeAppPreferencesUseCase().first()
      val evaluation = evaluateAppLockUseCase(prefs, isColdLaunch = false)
      if (evaluation.shouldLock) {
        isLockedState.value = true
        lockMessageState.value = null
      }
    }
  }

  fun onUnlockSucceeded() {
    isLockedState.value = false
    lockMessageState.value = null
  }

  fun onUnlockError(message: String) {
    lockMessageState.value = message
  }

  fun onUpdateFertilityStatus(status: FertilityStatus) {
    viewModelScope.launch {
      updateFertilityStatusUseCase(status)
    }
  }
}
