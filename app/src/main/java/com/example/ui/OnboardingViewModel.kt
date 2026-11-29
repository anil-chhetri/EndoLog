package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.usecase.CompleteOnboardingUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
  val selectedPreset: OnboardingStatePreset? = null,
  val fertilityStatus: FertilityStatus = FertilityStatus.UNDECIDED,
  val onHrt: Boolean = false,
  val suppressionTherapy: Boolean = false,
  val topGoalsText: String = "",
  val previewVisibility: VisibilityState? = null,
  val isSaving: Boolean = false,
  val errorMessage: String? = null,
) {
  val canSubmit: Boolean
    get() = selectedPreset != null && !isSaving
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
  private val observeProfileUseCase: ObserveProfileUseCase,
  private val completeOnboardingUseCase: CompleteOnboardingUseCase,
  private val stateResolver: StateResolver,
  private val clock: Clock,
) : ViewModel() {

  private val _uiState = MutableStateFlow(OnboardingUiState())
  val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val existing = observeProfileUseCase().first()
      if (existing != null) {
        _uiState.update {
          val updated =
            it.copy(
              selectedPreset = existing.onboardingStatePreset,
              fertilityStatus = existing.fertilityStatus,
              onHrt = existing.onHrt,
              suppressionTherapy = existing.suppressionTherapy,
              topGoalsText = existing.topGoals.joinToString(", "),
            )
          updated.copy(previewVisibility = computePreview(updated))
        }
      }
    }
  }

  fun selectPreset(preset: OnboardingStatePreset) {
    _uiState.update {
      val updated =
        it.copy(
          selectedPreset = preset,
          fertilityStatus = preset.defaultFertilityStatus,
          onHrt = preset.defaultOnHrt,
          suppressionTherapy = preset.defaultSuppressionTherapy,
          errorMessage = null,
        )
      updated.copy(previewVisibility = computePreview(updated))
    }
  }

  fun selectFertilityStatus(status: FertilityStatus) {
    _uiState.update {
      val updated = it.copy(fertilityStatus = status, errorMessage = null)
      updated.copy(previewVisibility = computePreview(updated))
    }
  }

  fun setOnHrt(enabled: Boolean) {
    _uiState.update {
      val updated = it.copy(onHrt = enabled)
      updated.copy(previewVisibility = computePreview(updated))
    }
  }

  fun setSuppressionTherapy(enabled: Boolean) {
    _uiState.update {
      val updated = it.copy(suppressionTherapy = enabled)
      updated.copy(previewVisibility = computePreview(updated))
    }
  }

  fun updateTopGoalsText(text: String) {
    _uiState.update { it.copy(topGoalsText = text) }
  }

  fun saveOnboarding(onCompleted: () -> Unit) {
    val current = _uiState.value
    val preset = current.selectedPreset
    if (preset == null) {
      _uiState.update {
        it.copy(errorMessage = "Please choose the option that best matches your current situation.")
      }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, errorMessage = null) }
      try {
        val goals =
          current.topGoalsText
            .split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        completeOnboardingUseCase(
          preset = preset,
          fertilityOverride = current.fertilityStatus,
          onHrtOverride = current.onHrt,
          suppressionOverride = current.suppressionTherapy,
          topGoals = goals,
        )
        _uiState.update { it.copy(isSaving = false) }
        onCompleted()
      } catch (_: Exception) {
        _uiState.update {
          it.copy(isSaving = false, errorMessage = "Could not save profile right now. Please try again.")
        }
      }
    }
  }

  private fun computePreview(state: OnboardingUiState): VisibilityState? {
    val preset = state.selectedPreset ?: return null
    val previewProfile =
      stateResolver.presetToProfile(
        preset = preset,
        fertilityOverride = state.fertilityStatus,
        onHrtOverride = state.onHrt,
        suppressionOverride = state.suppressionTherapy,
        clock = clock,
      )
    return stateResolver.resolve(previewProfile)
  }
}
