package com.example.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Compose Navigation routes (Developer Guide §5.3).
 * Pass primitive IDs or ISO date strings only; never pass clinical payloads across routes.
 */
@Serializable
data object OnboardingRoute

@Serializable
data object HomeRoute

@Serializable
data object CheckInRoute

@Serializable
data object CheckInCalendarRoute

@Serializable
data object TimelineRoute

@Serializable
data object InsightsRoute

@Serializable
data object ExportRoute

@Serializable
data object SettingsRoute

@Serializable
data object DataBackupRoute

@Serializable
data object HelpRoute

@Serializable
data object DbDiagnosticsRoute
