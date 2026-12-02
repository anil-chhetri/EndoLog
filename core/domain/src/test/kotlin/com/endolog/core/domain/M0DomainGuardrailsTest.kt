package com.endolog.core.domain

import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M0DomainGuardrailsTest {

  @Test
  fun emergencyGuidance_shouldDefaultToUkNhs111And999_whenUsingUkDefault() {
    // Given / When
    val config = EmergencyGuidanceConfig.ukDefault()

    // Then
    assertEquals("GB", config.regionCode)
    assertEquals("111", config.urgentAdviceNumber)
    assertEquals("999", config.emergencyNumber)
  }

  @Test
  fun signalEngineConfig_shouldExposeSpecDefaultsWithoutMigration() {
    // Given / When
    val config = SignalEngineConfig()

    // Then
    assertEquals(2, config.flarePainDeltaAboveBaseline)
    assertEquals(7, config.flareAbsolutePainThreshold)
    assertEquals(1, config.flareEndWithinBaselinePoints)
    assertEquals(24, config.flareEndStabilityHours)
    assertEquals(14, config.ongoingFlareCapDays)
    assertEquals(30, config.baselineRollingWindowDays)
    assertEquals(5, config.minGoodDaysForBaseline)
    assertEquals(30, config.treatmentPreWindowDays)
    assertEquals(30, config.treatmentPostWindowStartDays)
    assertEquals(90, config.treatmentPostWindowEndDays)
    assertEquals(72, config.triggerLookbackHours)
  }

  @Test
  fun setFlareModeUseCase_shouldUpdateObservedPreferences() = runTest {
    // Given
    val fakeRepo = FakeAppPreferencesRepository()
    val observe = ObserveAppPreferencesUseCase(fakeRepo)
    val setFlareMode = SetFlareModeUseCase(fakeRepo)

    assertFalse(observe().first().isFlareModeEnabled)

    // When
    setFlareMode(true)

    // Then
    assertTrue(observe().first().isFlareModeEnabled)
  }

  private class FakeAppPreferencesRepository : AppPreferencesRepository {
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
}
