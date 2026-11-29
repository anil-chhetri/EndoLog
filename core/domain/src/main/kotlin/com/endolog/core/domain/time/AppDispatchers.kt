package com.endolog.core.domain.time

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Injected coroutine dispatchers so domain and presentation layers remain deterministic in tests.
 */
data class AppDispatchers(
  val io: CoroutineDispatcher,
  val default: CoroutineDispatcher,
  val main: CoroutineDispatcher,
)
