package com.endolog.core.domain.usecase

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.signal.InsightsSnapshot
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.time.AppDispatchers
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

class ObserveInsightsUseCase(
  private val repository: LongitudinalRepository,
  private val signalEngine: SignalEngine,
  private val signalEngineConfig: SignalEngineConfig,
  private val clock: Clock,
  private val dispatchers: AppDispatchers,
) {
  operator fun invoke(): Flow<InsightsSnapshot> =
    combine(
      repository.observeAllCheckIns(),
      repository.observeTreatments(),
      repository.observeAllSideEffectEvents(),
      repository.observeSurgeries(),
    ) { checkIns, treatments, sideEffects, surgeries ->
      signalEngine.evaluate(
        checkIns = checkIns,
        treatments = treatments,
        sideEffectEvents = sideEffects,
        surgeries = surgeries,
        clock = clock,
        config = signalEngineConfig,
      )
    }.flowOn(dispatchers.default)
}
