package com.endolog.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.endolog.core.data.preferences.DataStoreAppPreferencesRepository
import com.endolog.core.domain.log.AppLogger
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreAppPreferencesRepositoryTest {

  @Test
  fun preferences_shouldPersistAndClearAllNonClinicalFlags() = runTest {
    val tempDir = Files.createTempDirectory("endolog_datastore_test").toFile()
    try {
      val testDispatcher = UnconfinedTestDispatcher(testScheduler)
      val testScope = TestScope(testDispatcher)
      val dataStore =
        PreferenceDataStoreFactory.create(
          scope = testScope.backgroundScope,
          produceFile = { File(tempDir, "test_prefs.preferences_pb") },
        )
      val logger = RecordingLogger()
      val repository = DataStoreAppPreferencesRepository(dataStore, logger)

      val initial = repository.preferences.first()
      assertFalse(initial.isFlareModeEnabled)
      assertFalse(initial.hasCompletedOnboarding)
      assertFalse(initial.isBiometricLockEnabled)
      assertEquals(60L, initial.biometricLockTimeoutSeconds)

      repository.setFlareModeEnabled(true)
      repository.setOnboardingCompleted(true)
      repository.setBiometricLockEnabled(true)
      repository.recordBackgroundTimestamp(123456789L)
      repository.setLastBackupDateIso("2026-11-29T10:00:00")

      val updated = repository.preferences.first()
      assertTrue(updated.isFlareModeEnabled)
      assertTrue(updated.hasCompletedOnboarding)
      assertTrue(updated.isBiometricLockEnabled)
      assertEquals(123456789L, updated.lastBackgroundedAtMillis)
      assertEquals("2026-11-29T10:00:00", updated.lastBackupDateIso)

      repository.recordBackgroundTimestamp(null)
      assertNull(repository.preferences.first().lastBackgroundedAtMillis)

      repository.clearAllPreferences()
      val cleared = repository.preferences.first()
      assertFalse(cleared.isFlareModeEnabled)
      assertFalse(cleared.hasCompletedOnboarding)
      assertFalse(cleared.isBiometricLockEnabled)
      assertNull(cleared.lastBackupDateIso)
      assertTrue(logger.categories.contains("flare_mode_toggled"))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  private class RecordingLogger : AppLogger {
    val categories = mutableListOf<String>()
    override fun event(category: String, detail: String?) {
      categories.add(category)
    }

    override fun error(category: String, throwable: Throwable?) {
      categories.add(category)
    }
  }
}
