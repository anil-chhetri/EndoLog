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
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreAppPreferencesRepositoryTest {

  @Test
  fun setFlareModeEnabled_shouldPersistNonClinicalPreference() = runTest {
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

      assertFalse(repository.preferences.first().isFlareModeEnabled)

      repository.setFlareModeEnabled(true)

      assertTrue(repository.preferences.first().isFlareModeEnabled)
      assertEquals(listOf("flare_mode_toggled"), logger.categories)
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
