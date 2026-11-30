package com.example

import androidx.lifecycle.SavedStateHandle
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.redflag.RedFlagCase
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.usecase.ApplySameAsYesterdayUseCase
import com.endolog.core.domain.usecase.DismissRedFlagPromptUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.example.ui.CheckInViewModel
import com.example.ui.Tier1BSection
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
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
class CheckInViewModelTest {

  private val testDispatcher = StandardTestDispatcher()
  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC)
  private val today = LocalDate.now(fixedClock)
  private val yesterday = today.minusDays(1)
  private val now = LocalDateTime.now(fixedClock)

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private fun createViewModel(
    clinicalRepo: FakeClinicalRepo,
    prefsRepo: FakePrefsRepo,
    profileRepo: FakeProfileRepo,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
  ): CheckInViewModel {
    val redFlagEvaluator = RedFlagEvaluator()
    val saveUseCase = SaveCheckInAndEvaluateRedFlagsUseCase(clinicalRepo, redFlagEvaluator, fixedClock)
    return CheckInViewModel(
      observeCheckInByDateUseCase = ObserveCheckInByDateUseCase(clinicalRepo),
      observeMostRecentCheckInUseCase = ObserveMostRecentCheckInUseCase(clinicalRepo),
      observeVisibilityStateUseCase = ObserveVisibilityStateUseCase(profileRepo, StateResolver()),
      observeAppPreferencesUseCase = ObserveAppPreferencesUseCase(prefsRepo),
      saveCheckInAndEvaluateRedFlagsUseCase = saveUseCase,
      applySameAsYesterdayUseCase = ApplySameAsYesterdayUseCase(clinicalRepo, saveUseCase, fixedClock),
      startFlareBadDayCheckInUseCase = StartFlareBadDayCheckInUseCase(clinicalRepo, saveUseCase, fixedClock),
      dismissRedFlagPromptUseCase = DismissRedFlagPromptUseCase(clinicalRepo, fixedClock),
      setFlareModeUseCase = SetFlareModeUseCase(prefsRepo),
      redFlagEvaluator = redFlagEvaluator,
      emergencyGuidanceConfig = EmergencyGuidanceConfig.ukDefault(),
      clock = fixedClock,
      savedStateHandle = savedStateHandle,
    )
  }

  @Test
  fun tier1aImmediatePartialSave_sameAsYesterdayFillEmptyOnly_andFlareSuggestionBehavior() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Seed yesterday check-in
    clinicalRepo.upsertCheckIn(
      CheckIn(
        id = "yday",
        date = yesterday,
        overallPain = 5,
        painLocations = listOf("Pelvis"),
        functionImpact = FunctionImpact.LIMITED_HOME,
        goodDay = false,
        fatigue = 6,
        bleeding = BleedingLevel.LIGHT,
        createdAt = now.minusDays(1),
        updatedAt = now.minusDays(1),
      ),
    )
    advanceUntilIdle()
    assertTrue(vm.uiState.value.hasYesterdayCheckIn)

    // User taps Pain = 8 today -> immediately saved partial, suggests Flare without auto-switching!
    vm.selectOverallPain(8)
    advanceUntilIdle()
    val afterPain = vm.uiState.value
    assertEquals(8, afterPain.todayCheckIn?.overallPain)
    assertTrue(afterPain.todayCheckIn?.isPartial == true)
    assertTrue(afterPain.shouldSuggestFlareMode)
    assertFalse(afterPain.isFlareModeEnabled)

    // User dismisses Flare suggestion once -> stays dismissed
    vm.dismissFlareSuggestion()
    advanceUntilIdle()
    assertFalse(vm.uiState.value.shouldSuggestFlareMode)

    // Tapping "Same as yesterday" fills ONLY empty fields, keeping today's Pain = 8
    vm.applySameAsYesterday()
    advanceUntilIdle()
    val afterYesterdayCopy = vm.uiState.value.todayCheckIn!!
    assertEquals(8, afterYesterdayCopy.overallPain)
    assertEquals(listOf("Pelvis"), afterYesterdayCopy.painLocations)
    assertEquals(FunctionImpact.LIMITED_HOME, afterYesterdayCopy.functionImpact)
    assertEquals(false, afterYesterdayCopy.goodDay)
    assertEquals(6, afterYesterdayCopy.fatigue)
    assertFalse(afterYesterdayCopy.isPartial)

    // Toggling Tier 1B section stores expanded state in SavedStateHandle
    vm.toggleSection(Tier1BSection.BLEEDING)
    advanceUntilIdle()
    assertTrue(Tier1BSection.BLEEDING in vm.uiState.value.expandedSections)

    collectJob.cancel()
  }

  @Test
  fun redFlagTriggerOnFlareQuick_savesFirst_andDismissKeepsEntryWithoutRetriggeringSameCase() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.POST_HYSTERECTOMY)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Post-hysterectomy hides bleeding tracking via StateResolver
    assertEquals(false, vm.uiState.value.visibilityState?.showBleedingTracking)

    // Log a bad day -> pain 7, FLARE_QUICK
    vm.logBadDay()
    advanceUntilIdle()
    assertEquals(CheckInSource.FLARE_QUICK, vm.uiState.value.todayCheckIn?.source)
    assertNull(vm.uiState.value.activeRedFlagAssessment)

    // User toggles Fever -> pain 7 + Fever triggers FEVER_WITH_PELVIC_PAIN
    vm.toggleRedFlagSymptom(null, null, true, null, null, null)
    advanceUntilIdle()
    val assessment = vm.uiState.value.activeRedFlagAssessment
    assertNotNull(assessment)
    assertEquals(listOf(RedFlagCase.FEVER_WITH_PELVIC_PAIN), assessment!!.matches.map { it.caseType })

    // Saved entry exists with redFlagTriggered = true
    assertTrue(clinicalRepo.getCheckInByDate(today)!!.redFlagTriggered)

    // Dismissing preserves saved check-in & writes redFlagDismissedAt
    vm.dismissRedFlagPrompt()
    advanceUntilIdle()
    assertNull(vm.uiState.value.activeRedFlagAssessment)
    val afterDismiss = clinicalRepo.getCheckInByDate(today)!!
    assertNotNull(afterDismiss.redFlagDismissedAt)
    assertEquals(7, afterDismiss.overallPain)

    // Editing another field does NOT annoyingly re-pop same dismissed fever warning
    vm.selectFatigue(6)
    advanceUntilIdle()
    assertNull(vm.uiState.value.activeRedFlagAssessment)

    // New red-flag symptom (Fainting) DOES pop urgent care prompt again
    vm.toggleRedFlagSymptom(null, true, null, null, null, null)
    advanceUntilIdle()
    assertNotNull(vm.uiState.value.activeRedFlagAssessment)

    collectJob.cancel()
  }

  private class FakePrefsRepo : AppPreferencesRepository {
    private val state = MutableStateFlow(AppPreferences(hasCompletedOnboarding = true))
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

    override suspend fun recordBackgroundTimestamp(timestampMillis: Long?) = Unit
    override suspend fun setLastBackupDateIso(dateIso: String?) = Unit
  }

  private class FakeProfileRepo(preset: OnboardingStatePreset) : ProfileRepository {
    private val profileFlow =
      MutableStateFlow<Profile?>(
        StateResolver().presetToProfile(
          preset = preset,
          clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC),
        ),
      )

    override fun observeProfile(): Flow<Profile?> = profileFlow
    override suspend fun getProfile(): Profile? = profileFlow.value
    override suspend fun upsertProfile(profile: Profile) {
      profileFlow.value = profile
    }

    override suspend fun updateFertilityStatus(fertilityStatus: FertilityStatus, updatedAt: LocalDateTime) {
      profileFlow.value = profileFlow.value?.copy(fertilityStatus = fertilityStatus, updatedAt = updatedAt)
    }
  }

  private class FakeClinicalRepo : ClinicalDataRepository {
    private val checkIns = MutableStateFlow<Map<LocalDate, CheckIn>>(emptyMap())

    override fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics> =
      MutableStateFlow(DatabaseDiagnostics(2, false, false, emptyMap()))

    override fun observeTreatments(): Flow<List<Treatment>> = MutableStateFlow(emptyList())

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
      val map = checkIns.value.toMutableMap()
      map[checkIn.date] = checkIn
      checkIns.value = map
      return checkIn
    }

    override suspend fun recordRedFlagDismissal(date: LocalDate, dismissedAt: LocalDateTime) {
      val existing = checkIns.value[date] ?: return
      upsertCheckIn(existing.copy(redFlagTriggered = true, redFlagDismissedAt = dismissedAt))
    }

    override suspend fun insertSampleVerificationFixture(): Int = 0
  }
}
