package com.example

import com.endolog.core.domain.export.ClinicianExportRepository
import com.endolog.core.domain.export.ClinicianPdfResult
import com.endolog.core.domain.export.ExportDateRangePreset
import com.endolog.core.domain.export.ExportSnapshot
import com.endolog.core.domain.export.RedactionConfig
import com.endolog.core.domain.export.RedactionEngine
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.time.AppDispatchers
import com.endolog.core.domain.usecase.GenerateClinicianPdfUseCase
import com.endolog.core.domain.usecase.ObserveExportSnapshotUseCase
import com.example.ui.ExportUiState
import com.example.ui.ExportViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExportViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()
  private val today = LocalDate.of(2026, 12, 1)
  private val fixedClock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC)

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun exportViewModel_defaultsAllTogglesOff_andFreezesSnapshotUponPdfGeneration() = runTest {
    val profileFlow =
      MutableStateFlow<Profile?>(
        Profile(
          onboardingStatePreset = OnboardingStatePreset.STANDARD_CYCLIC,
          menstruationState = OnboardingStatePreset.STANDARD_CYCLIC.defaultMenstruationState,
          fertilityStatus = FertilityStatus.ACTIVELY_TRYING,
          onHrt = false,
          suppressionTherapy = false,
          topGoals = listOf("Pain reduction", "Fertility discussion"),
          createdAt = LocalDateTime.of(today.minusDays(10), LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(today.minusDays(10), LocalTime.of(9, 0)),
        ),
      )
    val profileRepo =
      object : ProfileRepository {
        override fun observeProfile(): Flow<Profile?> = profileFlow
        override suspend fun getProfile(): Profile? = profileFlow.value
        override suspend fun upsertProfile(profile: Profile) {
          profileFlow.value = profile
        }
        override suspend fun updateFertilityStatus(fertilityStatus: FertilityStatus, updatedAt: LocalDateTime) = Unit
      }
    val longitudinalRepo = FakeLongitudinalRepository(fixedClock)
    val tier2Repo = FakeTier2Repository(fixedClock)
    longitudinalRepo.checkInsState.value =
      listOf(
        CheckIn(
          id = "ci-1",
          date = today,
          overallPain = 8,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.STAYED_HOME,
          goodDay = false,
          isPartial = false,
          mood = 3,
          sexualPain = 7,
          freeTextNote = "Initial confidential note",
          createdAt = LocalDateTime.of(today, LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(today, LocalTime.of(9, 0)),
        ),
      )

    val capturedSnapshots = mutableListOf<ExportSnapshot>()
    val fakeExportRepo =
      object : ClinicianExportRepository {
        override suspend fun generateOnePageSummaryPdf(snapshot: ExportSnapshot): ClinicianPdfResult {
          capturedSnapshots += snapshot
          return ClinicianPdfResult.Success(
            uriString = "content://com.example.fileprovider/clinician_exports/${snapshot.snapshotId}/${snapshot.summaryFilename}",
            fileName = snapshot.summaryFilename,
            pageCount = 1,
            generatedAt = snapshot.generatedAt,
            snapshotId = snapshot.snapshotId,
          )
        }

        override suspend fun generateTimelinePdf(snapshot: ExportSnapshot): ClinicianPdfResult {
          capturedSnapshots += snapshot
          return ClinicianPdfResult.Success(
            uriString = "content://com.example.fileprovider/clinician_exports/${snapshot.snapshotId}/${snapshot.timelineFilename}",
            fileName = snapshot.timelineFilename,
            pageCount = 1,
            generatedAt = snapshot.generatedAt,
            snapshotId = snapshot.snapshotId,
          )
        }

        override suspend fun copyPdfToSafUri(sourceUriString: String, targetUriString: String): Boolean = true
      }

    val dispatchers = AppDispatchers(io = dispatcher, default = dispatcher, main = dispatcher)
    val vm =
      ExportViewModel(
        observeExportSnapshotUseCase =
          ObserveExportSnapshotUseCase(
            profileRepository = profileRepo,
            tier2Repository = tier2Repo,
            longitudinalRepository = longitudinalRepo,
            redactionEngine = RedactionEngine(StateResolver(), SignalEngine()),
            clock = fixedClock,
            dispatchers = dispatchers,
          ),
        generateClinicianPdfUseCase = GenerateClinicianPdfUseCase(fakeExportRepo),
        clock = fixedClock,
      )

    val collector = backgroundScope.launch { vm.uiState.collect() }

    val initial =
      vm.uiState.first { it is ExportUiState.Loaded } as ExportUiState.Loaded
    assertEquals(ExportDateRangePreset.LAST_90_DAYS, initial.rangePreset)
    assertFalse(initial.redaction.includeSexualPain)
    assertFalse(initial.redaction.includeFertility)
    assertFalse(initial.redaction.includeMoodAndAnxiety)
    assertFalse(initial.redaction.includeFreeTextAndVoice)
    assertFalse(initial.redaction.includeLifeEvents)
    assertNull(initial.snapshot.fertilityStatusLabel)

    // Generate Version A with all toggles OFF
    vm.generateOnePageSummary()
    val afterGen =
      vm.uiState.first { it is ExportUiState.Loaded && it.generatedSummary != null } as ExportUiState.Loaded
    val summaryArtifact = afterGen.generatedSummary
    assertNotNull(summaryArtifact)
    assertEquals(1, summaryArtifact?.result?.pageCount)

    // Mutate check-in pain + toggle fertility ON -> live snapshot updates, frozen artifact remains unchanged
    longitudinalRepo.checkInsState.value =
      listOf(
        longitudinalRepo.checkInsState.value.single().copy(overallPain = 2, goodDay = true),
      )
    vm.toggleFertility(true)

    val afterMutation =
      vm.uiState.first {
        it is ExportUiState.Loaded &&
          it.snapshot.fertilityStatusLabel == "Actively trying" &&
          it.snapshot.symptomSnapshot.worstPainInPeriod == 2
      } as ExportUiState.Loaded
    assertEquals("Actively trying", afterMutation.snapshot.fertilityStatusLabel)
    assertNull(afterMutation.generatedSummary?.frozenSnapshot?.fertilityStatusLabel)
    assertEquals(8, afterMutation.generatedSummary?.frozenSnapshot?.symptomSnapshot?.worstPainInPeriod)
    assertEquals(2, afterMutation.snapshot.symptomSnapshot.worstPainInPeriod)
    assertNotEquals(afterMutation.generatedSummary?.result?.snapshotId, afterMutation.snapshot.snapshotId)

    collector.cancel()
  }
}
