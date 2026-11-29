package com.endolog.core.domain.config

/**
 * Externalized configuration for Signal Engine thresholds and comparison windows (T00 decision).
 * Changing thresholds or windows must never require a Room database migration.
 */
data class SignalEngineConfig(
  val flarePainDeltaAboveBaseline: Int = 2,
  val flareAbsolutePainThreshold: Int = 7,
  val flareEndWithinBaselinePoints: Int = 1,
  val flareEndStabilityHours: Int = 24,
  val ongoingFlareCapDays: Int = 14,
  val baselineRollingWindowDays: Int = 30,
  val minGoodDaysForBaseline: Int = 5,
  val treatmentPreWindowDays: Int = 30,
  val treatmentPostWindowStartDays: Int = 30,
  val treatmentPostWindowEndDays: Int = 90,
  val triggerLookbackHours: Int = 72,
) {
  init {
    require(flarePainDeltaAboveBaseline > 0) { "flarePainDeltaAboveBaseline must be positive" }
    require(flareAbsolutePainThreshold in 1..10) { "flareAbsolutePainThreshold must be 1..10" }
    require(flareEndStabilityHours > 0) { "flareEndStabilityHours must be positive" }
    require(ongoingFlareCapDays > 0) { "ongoingFlareCapDays must be positive" }
    require(minGoodDaysForBaseline > 0) { "minGoodDaysForBaseline must be positive" }
    require(treatmentPostWindowEndDays > treatmentPostWindowStartDays) {
      "treatmentPostWindowEndDays must exceed treatmentPostWindowStartDays"
    }
  }
}
