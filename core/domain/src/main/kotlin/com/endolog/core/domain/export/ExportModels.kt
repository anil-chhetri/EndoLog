package com.endolog.core.domain.export

import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.FunctionImpact
import java.time.LocalDate
import java.time.LocalDateTime

enum class ExportDateRangePreset(
  val label: String,
  val windowDays: Long?,
) {
  LAST_30_DAYS("Last 30 days", 30L),
  LAST_90_DAYS("Last 90 days", 90L),
  ALL_LOGGED_DATA("All logged data", null),
}

/**
 * M6 T26: 5 granular redaction toggles.
 * All 5 default to false (excluded by default / fail-closed, no prechecked sharing per UX Guide §0).
 */
data class RedactionConfig(
  val includeSexualPain: Boolean = false,
  val includeFertility: Boolean = false,
  val includeMoodAndAnxiety: Boolean = false,
  val includeFreeTextAndVoice: Boolean = false,
  val includeLifeEvents: Boolean = false,
)

data class ExportPdfMetadata(
  val title: String,
  val author: String? = null,
  val subject: String? = null,
  val keywords: List<String> = emptyList(),
)

data class SymptomFrequency(
  val label: String,
  val count: Int,
)

data class RedactedCareTeamMember(
  val roleLabel: String,
  val clinicianOrClinicName: String,
  val lastContactDate: LocalDate?,
)

data class RedactedTreatmentSummary(
  val name: String,
  val dose: String,
  val regimenLabel: String,
  val startDate: LocalDate,
  val endDate: LocalDate?,
  val isActive: Boolean,
  val adherenceText: String,
)

data class RedactedSideEffectSummary(
  val sideEffectLabel: String,
  val treatmentName: String,
  val summaryText: String,
)

data class RescueMedicationExportSummary(
  val totalDoses: Int,
  val distinctDrugs: List<String>,
  val dosesWithReliefCount: Int,
  val avgReliefScore: Double?,
  val frequencyLabel: String,
)

data class SymptomImpactSnapshot(
  val totalLoggedDays: Int,
  val worstDaysCount: Int,
  val goodDaysCount: Int,
  val lostFunctionDaysCount: Int,
  val topSymptoms: List<SymptomFrequency>,
  val baselinePainText: String,
  val avgFlareRecoveryText: String,
  val flareCount: Int,
  val ongoingFlareCount: Int,
  val worstPainInPeriod: Int?,
  val avgPainInPeriod: Double?,
  val moodAnxietySummary: String? = null,
  val sexualPainSummary: String? = null,
)

data class RedactedDailyCheckIn(
  val date: LocalDate,
  val overallPain: Int?,
  val bleedingLevel: BleedingLevel?,
  val isGoodDay: Boolean?,
  val isFlareDay: Boolean,
  val functionImpact: FunctionImpact?,
)

enum class ExportTimelineMarkerType {
  FLARE_START,
  TREATMENT_CHANGE,
  SURGERY,
  SCAN_REVIEW,
  RESCUE_MED,
  LIFE_EVENT,
}

data class RedactedTimelineMarker(
  val date: LocalDate,
  val type: ExportTimelineMarkerType,
  val label: String,
  val detail: String? = null,
)

data class RedactedNoteEntry(
  val date: LocalDate,
  val sourceLabel: String,
  val text: String,
)

data class ExportSnapshot(
  val snapshotId: String,
  val rangePreset: ExportDateRangePreset,
  val startDate: LocalDate,
  val endDate: LocalDate,
  val generatedAt: LocalDateTime,
  val redaction: RedactionConfig,
  val topQuestionText: String?,
  val topGoals: List<String>,
  val careTeam: List<RedactedCareTeamMember>,
  val fertilityStatusLabel: String?,
  val showBleedingTrack: Boolean,
  val symptomSnapshot: SymptomImpactSnapshot,
  val treatments: List<RedactedTreatmentSummary>,
  val topSideEffects: List<RedactedSideEffectSummary>,
  val rescueMedSummary: RescueMedicationExportSummary,
  val dailyCheckIns: List<RedactedDailyCheckIn>,
  val timelineMarkers: List<RedactedTimelineMarker>,
  val includedNotes: List<RedactedNoteEntry>,
  val metadata: ExportPdfMetadata,
  val summaryFilename: String,
  val timelineFilename: String,
)

sealed interface ClinicianPdfResult {
  data class Success(
    val uriString: String,
    val fileName: String,
    val pageCount: Int,
    val generatedAt: LocalDateTime,
    val snapshotId: String,
  ) : ClinicianPdfResult

  data class Failure(val reason: String) : ClinicianPdfResult
}

interface ClinicianExportRepository {
  suspend fun generateOnePageSummaryPdf(snapshot: ExportSnapshot): ClinicianPdfResult

  suspend fun generateTimelinePdf(snapshot: ExportSnapshot): ClinicianPdfResult

  suspend fun copyPdfToSafUri(
    sourceUriString: String,
    targetUriString: String,
  ): Boolean
}
