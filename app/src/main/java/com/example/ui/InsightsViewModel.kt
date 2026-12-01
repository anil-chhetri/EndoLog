package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.signal.InsightsSnapshot
import com.endolog.core.domain.usecase.ObserveInsightsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface InsightsUiState {
  data object Loading : InsightsUiState
  data class Loaded(val snapshot: InsightsSnapshot) : InsightsUiState
}

@HiltViewModel
class InsightsViewModel @Inject constructor(
  observeInsights: ObserveInsightsUseCase,
) : ViewModel() {

  val uiState: StateFlow<InsightsUiState> =
    observeInsights()
      .map { snapshot -> InsightsUiState.Loaded(snapshot) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState.Loading,
      )
}
