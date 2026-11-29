package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MainUiState {
  data object Loading : MainUiState

  data class Loaded(
    val isFlareModeEnabled: Boolean,
    val emergencyGuidanceConfig: EmergencyGuidanceConfig,
  ) : MainUiState

  data class Error(val message: String) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
  observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  private val setFlareModeUseCase: SetFlareModeUseCase,
  private val emergencyGuidanceConfig: EmergencyGuidanceConfig,
) : ViewModel() {

  val uiState: StateFlow<MainUiState> =
    observeAppPreferencesUseCase()
      .map<_, MainUiState> { prefs ->
        MainUiState.Loaded(
          isFlareModeEnabled = prefs.isFlareModeEnabled,
          emergencyGuidanceConfig = emergencyGuidanceConfig,
        )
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
}
