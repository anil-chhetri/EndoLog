package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.checkin.LastLoggedFormatter
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.usecase.EvaluateAppLockUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.RecordBackgroundTimestampUseCase
import com.endolog.core.domain.usecase.SetBiometricLockUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.endolog.core.domain.usecase.UpdateFertilityStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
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
    val todayCheckIn: CheckIn? = null,
    val lastLoggedText: String = "Last logged: not yet started",
    val shouldSuggestFlareMode: Boolean = false,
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

private data class MainCoreBundle(
  val preferences: AppPreferences,
  val profile: Profile?,
  val visibilityState: VisibilityState?,
  val todayCheckIn: CheckIn?,
  val mostRecentCheckIn: CheckIn?,
)

@HiltViewModel
class MainViewModel @Inject constructor(
  private val observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  observeProfileUseCase: ObserveProfileUseCase,
  observeVisibilityStateUseCase: ObserveVisibilityStateUseCase,
  observeCheckInByDateUseCase: ObserveCheckInByDateUseCase,
  observeMostRecentCheckInUseCase: ObserveMostRecentCheckInUseCase,
  private val setFlareModeUseCase: SetFlareModeUseCase,
  private val setBiometricLockUseCase: SetBiometricLockUseCase,
  private val recordBackgroundTimestampUseCase: RecordBackgroundTimestampUseCase,
  private val evaluateAppLockUseCase: EvaluateAppLockUseCase,
  private val updateFertilityStatusUseCase: UpdateFertilityStatusUseCase,
  private val startFlareBadDayCheckInUseCase: StartFlareBadDayCheckInUseCase,
  private val emergencyGuidanceConfig: EmergencyGuidanceConfig,
  private val clock: Clock,
) : ViewModel() {

  private val isLockedState = MutableStateFlow(false)
  private val lockMessageState = MutableStateFlow<String?>(null)
  private val flareSuggestionDismissedState = MutableStateFlow(false)
  private var hasEvaluatedInitialLaunch = false

  private val coreBundle =
    combine(
      observeAppPreferencesUseCase(),
      observeProfileUseCase(),
      observeVisibilityStateUseCase(),
      observeCheckInByDateUseCase(LocalDate.now(clock)),
      observeMostRecentCheckInUseCase(),
    ) { prefs, profile, visibility, todayCheckIn, mostRecentCheckIn ->
      MainCoreBundle(
        preferences = prefs,
        profile = profile,
        visibilityState = visibility,
        todayCheckIn = todayCheckIn,
        mostRecentCheckIn = mostRecentCheckIn,
      )
    }

  val uiState: StateFlow<MainUiState> =
    combine(
      coreBundle,
      isLockedState,
      lockMessageState,
      flareSuggestionDismissedState,
    ) { bundle, isLocked, lockMessage, flareSuggestionDismissed ->
      val prefs = bundle.preferences
      if (!hasEvaluatedInitialLaunch) {
        hasEvaluatedInitialLaunch = true
        val initialLock = evaluateAppLockUseCase(prefs, isColdLaunch = true)
        if (initialLock.shouldLock) {
          isLockedState.value = true
        }
      }
      val today = LocalDate.now(clock)
      val suggestFlare =
        (bundle.todayCheckIn?.overallPain ?: 0) >= 7 &&
          !prefs.isFlareModeEnabled &&
          !flareSuggestionDismissed

      MainUiState.Loaded(
        preferences = prefs,
        profile = bundle.profile,
        visibilityState = bundle.visibilityState,
        emergencyGuidanceConfig = emergencyGuidanceConfig,
        isLocked = isLockedState.value || isLocked,
        lockStatusMessage = lockMessage,
        todayCheckIn = bundle.todayCheckIn,
        lastLoggedText = LastLoggedFormatter.format(bundle.mostRecentCheckIn?.date, today),
        shouldSuggestFlareMode = suggestFlare,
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
    if (enabled) {
      flareSuggestionDismissedState.value = true
    }
    viewModelScope.launch {
      setFlareModeUseCase(enabled)
    }
  }

  fun onDismissFlareSuggestion() {
    flareSuggestionDismissedState.value = true
  }

  fun onStartFlareBadDay(onComplete: () -> Unit) {
    viewModelScope.launch {
      startFlareBadDayCheckInUseCase(targetDate = LocalDate.now(clock))
      onComplete()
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
