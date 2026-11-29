package com.example

import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.lock.AppLockTimeoutEvaluator
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.usecase.EvaluateAppLockUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.RecordBackgroundTimestampUseCase
import com.endolog.core.domain.usecase.SetBiometricLockUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.UpdateFertilityStatusUseCase
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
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
  private var currentMillis = Instant.parse("2026-11-29T10:00:00Z").toEpochMilli()
  private val mutableClock =
    object : Clock() {
      override fun getZone(): ZoneId = ZoneOffset.UTC
      override fun withZone(zone: ZoneId?): Clock = this
      override fun instant(): Instant = Instant.ofEpochMilli(currentMillis)
    }

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun uiState_handlesFlareModeToggleAnd60sBiometricTimeoutAndUnlock() = runTest {
    val fakePrefsRepo = FakePreferencesRepository()
    val fakeProfileRepo = FakeProfileRepository()
    val viewModel =
      MainViewModel(
        observeAppPreferencesUseCase = ObserveAppPreferencesUseCase(fakePrefsRepo),
        observeProfileUseCase = ObserveProfileUseCase(fakeProfileRepo),
        observeVisibilityStateUseCase = ObserveVisibilityStateUseCase(fakeProfileRepo, StateResolver()),
        setFlareModeUseCase = SetFlareModeUseCase(fakePrefsRepo),
        setBiometricLockUseCase = SetBiometricLockUseCase(fakePrefsRepo),
        recordBackgroundTimestampUseCase = RecordBackgroundTimestampUseCase(fakePrefsRepo, mutableClock),
        evaluateAppLockUseCase = EvaluateAppLockUseCase(AppLockTimeoutEvaluator(), mutableClock),
        updateFertilityStatusUseCase = UpdateFertilityStatusUseCase(fakeProfileRepo, mutableClock),
        emergencyGuidanceConfig = EmergencyGuidanceConfig.ukDefault(),
      )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val initial = viewModel.uiState.value as MainUiState.Loaded
    assertFalse(initial.isFlareModeEnabled)
    assertFalse(initial.isLocked)
    assertEquals("GB", initial.emergencyGuidanceConfig.regionCode)
    assertEquals("999", initial.emergencyGuidanceConfig.emergencyNumber)

    viewModel.onToggleFlareMode(true)
    advanceUntilIdle()
    assertTrue((viewModel.uiState.value as MainUiState.Loaded).isFlareModeEnabled)

    // Enable biometric lock, background for 30s -> stays unlocked
    viewModel.onToggleBiometricLock(true)
    advanceUntilIdle()
    viewModel.onAppBackgrounded()
    advanceUntilIdle()

    currentMillis += 30_000L
    viewModel.onAppForegrounded()
    advanceUntilIdle()
    assertFalse((viewModel.uiState.value as MainUiState.Loaded).isLocked)

    // Background 61s -> must lock
    viewModel.onAppBackgrounded()
    advanceUntilIdle()
    currentMillis += 61_000L
    viewModel.onAppForegrounded()
    advanceUntilIdle()
    assertTrue((viewModel.uiState.value as MainUiState.Loaded).isLocked)

    // Successful unlock clears lock
    viewModel.onUnlockSucceeded()
    advanceUntilIdle()
    assertFalse((viewModel.uiState.value as MainUiState.Loaded).isLocked)

    collectJob.cancel()
  }

  private class FakePreferencesRepository : AppPreferencesRepository {
    private val state = MutableStateFlow(AppPreferences())
    override val preferences: Flow<AppPreferences> = state

    override suspend fun setFlareModeEnabled(enabled: Boolean) {
      state.value = state.value.copy(isFlareModeEnabled = enabled)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
      state.value = state.value.copy(hasCompletedOnboarding = completed)
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
      state.value = state.value.copy(isBiometricLockEnabled = enabled)
    }

    override suspend fun recordBackgroundTimestamp(timestampMillis: Long?) {
      state.value = state.value.copy(lastBackgroundedAtMillis = timestampMillis)
    }

    override suspend fun setLastBackupDateIso(dateIso: String?) {
      state.value = state.value.copy(lastBackupDateIso = dateIso)
    }
  }

  private class FakeProfileRepository : ProfileRepository {
    private val profileFlow = MutableStateFlow<Profile?>(null)
    override fun observeProfile(): Flow<Profile?> = profileFlow
    override suspend fun getProfile(): Profile? = profileFlow.value
    override suspend fun upsertProfile(profile: Profile) {
      profileFlow.value = profile
    }

    override suspend fun updateFertilityStatus(
      fertilityStatus: FertilityStatus,
      updatedAt: LocalDateTime,
    ) {
      profileFlow.value =
        profileFlow.value?.copy(fertilityStatus = fertilityStatus, updatedAt = updatedAt)
    }
  }
}
