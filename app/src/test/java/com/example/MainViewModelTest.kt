package com.example

import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.lock.AppLockTimeoutEvaluator
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.usecase.ClearTopQuestionUseCase
import com.endolog.core.domain.usecase.EvaluateAppLockUseCase
import com.endolog.core.domain.usecase.ObserveActiveTopQuestionUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.RecordBackgroundTimestampUseCase
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.SetBiometricLockUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.SetTopQuestionUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.endolog.core.domain.usecase.UpdateFertilityStatusUseCase
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

  private val testDispatcher = StandardTestDispatcher()
  private var currentMillis = Instant.parse("2026-11-30T10:00:00Z").toEpochMilli()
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
  fun uiState_handlesFlareModeToggle_suggestsFlareWithoutAutoSwitch_andLocksOn60sTimeout() = runTest {
    val fakePrefsRepo = FakePreferencesRepository()
    val fakeProfileRepo = FakeProfileRepository()
    val fakeClinicalRepo = FakeClinicalDataRepository()
    val fakeTier2Repo = FakeTier2Repository(mutableClock)
    val redFlagEvaluator = RedFlagEvaluator()
    val saveUseCase = SaveCheckInAndEvaluateRedFlagsUseCase(fakeClinicalRepo, redFlagEvaluator, mutableClock)

    val viewModel =
      MainViewModel(
        observeAppPreferencesUseCase = ObserveAppPreferencesUseCase(fakePrefsRepo),
        observeProfileUseCase = ObserveProfileUseCase(fakeProfileRepo),
        observeVisibilityStateUseCase = ObserveVisibilityStateUseCase(fakeProfileRepo, StateResolver()),
        observeCheckInByDateUseCase = ObserveCheckInByDateUseCase(fakeClinicalRepo),
        observeMostRecentCheckInUseCase = ObserveMostRecentCheckInUseCase(fakeClinicalRepo),
        observeActiveTopQuestionUseCase = ObserveActiveTopQuestionUseCase(fakeTier2Repo),
        setFlareModeUseCase = SetFlareModeUseCase(fakePrefsRepo),
        setBiometricLockUseCase = SetBiometricLockUseCase(fakePrefsRepo),
        recordBackgroundTimestampUseCase = RecordBackgroundTimestampUseCase(fakePrefsRepo, mutableClock),
        evaluateAppLockUseCase = EvaluateAppLockUseCase(AppLockTimeoutEvaluator(), mutableClock),
        updateFertilityStatusUseCase = UpdateFertilityStatusUseCase(fakeProfileRepo, mutableClock),
        startFlareBadDayCheckInUseCase = StartFlareBadDayCheckInUseCase(fakeClinicalRepo, saveUseCase, mutableClock),
        setTopQuestionUseCase = SetTopQuestionUseCase(fakeTier2Repo),
        clearTopQuestionUseCase = ClearTopQuestionUseCase(fakeTier2Repo),
        emergencyGuidanceConfig = EmergencyGuidanceConfig.ukDefault(),
        clock = mutableClock,
      )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val initial = viewModel.uiState.value as MainUiState.Loaded
    assertFalse(initial.isFlareModeEnabled)
    assertFalse(initial.shouldSuggestFlareMode)
    assertEquals("Last logged: not yet started", initial.lastLoggedText)
    assertFalse(initial.isLocked)
    assertNull(initial.activeTopQuestion)
    assertEquals("GB", initial.emergencyGuidanceConfig.regionCode)
    assertEquals("999", initial.emergencyGuidanceConfig.emergencyNumber)

    // Starting bad day sets pain=7 -> suggests Flare Mode WITHOUT auto-switching!
    var callbackFired = false
    viewModel.onStartFlareBadDay { callbackFired = true }
    advanceUntilIdle()
    assertTrue(callbackFired)

    val afterBadDay = viewModel.uiState.value as MainUiState.Loaded
    assertEquals(7, afterBadDay.todayCheckIn?.overallPain)
    assertTrue(afterBadDay.shouldSuggestFlareMode)
    assertFalse(afterBadDay.isFlareModeEnabled) // Never auto-switches!
    assertEquals("Last logged: today", afterBadDay.lastLoggedText)

    viewModel.onToggleFlareMode(true)
    advanceUntilIdle()
    assertTrue((viewModel.uiState.value as MainUiState.Loaded).isFlareModeEnabled)
    assertFalse((viewModel.uiState.value as MainUiState.Loaded).shouldSuggestFlareMode)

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

    // Top Question: reject 281 chars, accept valid, replace keeps one active, clear sets null
    viewModel.saveTopQuestion("x".repeat(281))
    advanceUntilIdle()
    val errorState = viewModel.uiState.value as MainUiState.Loaded
    assertNotNull(errorState.topQuestionValidationError)
    assertNull(errorState.activeTopQuestion)

    viewModel.saveTopQuestion("Should we review pelvic floor physio timing?")
    advanceUntilIdle()
    val savedState = viewModel.uiState.value as MainUiState.Loaded
    assertNull(savedState.topQuestionValidationError)
    assertEquals(
      "Should we review pelvic floor physio timing?",
      savedState.activeTopQuestion?.questionText,
    )

    viewModel.clearTopQuestion()
    advanceUntilIdle()
    assertNull((viewModel.uiState.value as MainUiState.Loaded).activeTopQuestion)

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

    override suspend fun setShowTrackerNotificationDetails(showDetails: Boolean) {
      state.value = state.value.copy(showTrackerNotificationDetails = showDetails)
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

  private class FakeClinicalDataRepository : ClinicalDataRepository {
    private val checkIns = MutableStateFlow<Map<LocalDate, CheckIn>>(emptyMap())

    override fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics> =
      MutableStateFlow(DatabaseDiagnostics(2, false, false, emptyMap()))

    override fun observeTreatments(): Flow<List<Treatment>> = MutableStateFlow(emptyList())

    override fun observeAllCheckIns(): Flow<List<CheckIn>> =
      checkIns.map { it.values.sortedByDescending { entry -> entry.date } }

    override fun observeCheckInByDate(date: LocalDate): Flow<CheckIn?> =
      checkIns.map { it[date] }

    override fun observeMostRecentCheckIn(): Flow<CheckIn?> =
      checkIns.map { map -> map.values.maxByOrNull { it.date } }

    override suspend fun getCheckInByDate(date: LocalDate): CheckIn? = checkIns.value[date]

    override suspend fun getMostRecentPainBefore(date: LocalDate): Int? =
      checkIns.value.values
        .filter { it.date.isBefore(date) && it.overallPain != null }
        .maxByOrNull { it.date }
        ?.overallPain

    override suspend fun upsertCheckIn(checkIn: CheckIn): CheckIn {
      val next = checkIns.value.toMutableMap()
      next[checkIn.date] = checkIn
      checkIns.value = next
      return checkIn
    }

    override suspend fun recordRedFlagDismissal(date: LocalDate, dismissedAt: LocalDateTime) {
      val existing = checkIns.value[date] ?: return
      upsertCheckIn(existing.copy(redFlagTriggered = true, redFlagDismissedAt = dismissedAt))
    }

    override suspend fun insertSampleVerificationFixture(): Int = 0
  }
}
