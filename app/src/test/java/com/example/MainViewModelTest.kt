package com.example

import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun uiState_shouldEmitLoadedWithFlareModeToggleAndUkDefaultConfig() = runTest {
    val fakeRepo = FakePreferencesRepository()
    val viewModel =
      MainViewModel(
        observeAppPreferencesUseCase = ObserveAppPreferencesUseCase(fakeRepo),
        setFlareModeUseCase = SetFlareModeUseCase(fakeRepo),
        emergencyGuidanceConfig = EmergencyGuidanceConfig.ukDefault(),
      )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val initial = viewModel.uiState.value as MainUiState.Loaded
    assertFalse(initial.isFlareModeEnabled)
    assertEquals("GB", initial.emergencyGuidanceConfig.regionCode)
    assertEquals("999", initial.emergencyGuidanceConfig.emergencyNumber)

    viewModel.onToggleFlareMode(true)
    advanceUntilIdle()

    val updated = viewModel.uiState.value as MainUiState.Loaded
    assertTrue(updated.isFlareModeEnabled)

    collectJob.cancel()
  }

  private class FakePreferencesRepository : AppPreferencesRepository {
    private val state = MutableStateFlow(AppPreferences())
    override val preferences: Flow<AppPreferences> = state

    override suspend fun setFlareModeEnabled(enabled: Boolean) {
      state.value = state.value.copy(isFlareModeEnabled = enabled)
    }
  }
}
