package com.example

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.signal.BaselineSignal
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.time.AppDispatchers
import com.endolog.core.domain.usecase.ObserveInsightsUseCase
import com.example.ui.InsightsUiState
import com.example.ui.InsightsViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()
  private val today = LocalDate.of(2026, 12, 1)
  private val now = LocalDateTime.of(today, LocalTime.of(10, 0))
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
  fun insightsViewModel_emitsAllSignalSectionsFromRepositoryFlows() = runTest {
    val repo = FakeLongitudinalRepository(fixedClock)
    val dispatchers = AppDispatchers(io = dispatcher, default = dispatcher, main = dispatcher)
    val useCase =
      ObserveInsightsUseCase(
        repository = repo,
        signalEngine = SignalEngine(),
        signalEngineConfig = SignalEngineConfig(),
        clock = fixedClock,
        dispatchers = dispatchers,
      )
    val viewModel = InsightsViewModel(useCase)

    // Initial empty state
    val initial = viewModel.uiState.first { it is InsightsUiState.Loaded } as InsightsUiState.Loaded
    assertTrue(initial.snapshot.baseline is BaselineSignal.NotEnoughGoodDays)

    // Populate good days, a flare preceded by Stress tag, a treatment, side effects, and surgery
    val checkIns =
      (20L downTo 16L).map { d ->
        val date = today.minusDays(d)
        CheckIn(
          id = "g-$d",
          date = date,
          overallPain = 2,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
          isPartial = false,
          createdAt = LocalDateTime.of(date, LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(date, LocalTime.of(9, 0)),
        )
      } + listOf(
        CheckIn(
          id = "pre-flare",
          date = today.minusDays(5),
          overallPain = 3,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.NONE,
          goodDay = false,
          isPartial = false,
          confirmedTags = listOf("Stress"),
          createdAt = LocalDateTime.of(today.minusDays(5), LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(today.minusDays(5), LocalTime.of(9, 0)),
        ),
        CheckIn(
          id = "flare-day",
          date = today.minusDays(4),
          overallPain = 7,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.STAYED_HOME,
          goodDay = false,
          isPartial = false,
          painPattern = PainPattern.CONSTANT,
          createdAt = LocalDateTime.of(today.minusDays(4), LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(today.minusDays(4), LocalTime.of(9, 0)),
        ),
        CheckIn(
          id = "calm-1",
          date = today.minusDays(3),
          overallPain = 2,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
          isPartial = false,
          createdAt = LocalDateTime.of(today.minusDays(3), LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(today.minusDays(3), LocalTime.of(9, 0)),
        ),
        CheckIn(
          id = "calm-2",
          date = today.minusDays(2),
          overallPain = 2,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
          isPartial = false,
          createdAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(9, 0)),
          updatedAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(9, 0)),
        ),
      )

    repo.checkInsState.value = checkIns
    repo.treatmentsState.value =
      listOf(
        Treatment(
          id = "tx-1",
          name = "Dienogest",
          dose = "2 mg",
          regimen = RegimenType.CONTINUOUS,
          startDate = today.minusDays(45),
          isActive = true,
          createdAt = now,
          updatedAt = now,
        ),
      )
    repo.sideEffectEventsState.value =
      listOf(
        SideEffectEvent(
          id = "se-1",
          treatmentId = "tx-1",
          sideEffectType = SideEffectType.HEADACHE,
          severity = 3,
          date = today.minusDays(10),
          createdAt = now,
        ),
      )
    repo.surgeriesState.value =
      listOf(
        Surgery(
          id = "sx-1",
          date = today.minusDays(90),
          procedureName = "Excision laparoscopy",
          baselinePain = 7,
          createdAt = now,
          updatedAt = now,
        ),
      )

    val loaded =
      viewModel.uiState.first {
        it is InsightsUiState.Loaded && it.snapshot.flares.isNotEmpty()
      } as InsightsUiState.Loaded

    assertTrue(loaded.snapshot.baseline is BaselineSignal.Available)
    assertEquals(1, loaded.snapshot.flares.size)
    assertEquals(1, loaded.snapshot.treatmentComparisons.size)
    assertEquals(1, loaded.snapshot.triggerCoOccurrences.size)
    assertEquals("Stress", loaded.snapshot.triggerCoOccurrences.first().tag)
    assertEquals(1, loaded.snapshot.sideEffectBurdens.size)
    assertEquals(7, loaded.snapshot.recurrenceWatch.preSurgeryBaselinePain)
  }
}
