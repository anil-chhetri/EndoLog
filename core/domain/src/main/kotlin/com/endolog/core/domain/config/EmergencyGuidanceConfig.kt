package com.endolog.core.domain.config

/**
 * Configurable regional emergency guidance (T00 decision).
 * Defaults to UK NHS 111 / 999; never hard-codes US 911 in UI or domain logic.
 * Emergency actions must always use ACTION_DIAL, never ACTION_CALL.
 */
data class EmergencyGuidanceConfig(
  val regionCode: String,
  val urgentAdviceServiceName: String,
  val urgentAdviceNumber: String,
  val emergencyServiceName: String,
  val emergencyNumber: String,
) {
  companion object {
    fun ukDefault(): EmergencyGuidanceConfig =
      EmergencyGuidanceConfig(
        regionCode = "GB",
        urgentAdviceServiceName = "NHS 111",
        urgentAdviceNumber = "111",
        emergencyServiceName = "Emergency services (999)",
        emergencyNumber = "999",
      )
  }
}
