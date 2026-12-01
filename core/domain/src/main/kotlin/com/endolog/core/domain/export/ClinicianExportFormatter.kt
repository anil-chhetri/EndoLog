package com.endolog.core.domain.export

import com.endolog.core.domain.signal.BaselineAndFlareAnalyzer
import java.time.format.DateTimeFormatter

/**
 * Pure domain text/plan formatter for Version A (One-Page Clinician Summary)
 * and Version B (90-Day Visual Timeline).
 * Consumed by Android PdfDocument renderer in :core:data and verified directly in domain unit tests.
 */
object ClinicianExportFormatter {

  private val TIMESTAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

  const val NO_TOP_QUESTION_COPY = "No top question set"

  fun formatVersionASections(snapshot: ExportSnapshot): VersionADocumentPlan {
    val headerLines = mutableListOf<String>()
    headerLines += "Date range: ${snapshot.startDate} to ${snapshot.endDate}"
    headerLines += "Snapshot generated: ${snapshot.generatedAt.format(TIMESTAMP_FMT)}"
    val careTeamText =
      if (snapshot.careTeam.isEmpty()) {
        "None listed"
      } else {
        snapshot.careTeam.joinToString("; ") { "${it.roleLabel}: ${it.clinicianOrClinicName}" }
      }
    headerLines += "Care team: $careTeamText"
    snapshot.fertilityStatusLabel?.let { fertility ->
      headerLines += "Fertility status: $fertility"
    }
    val goalsText =
      if (snapshot.topGoals.isEmpty()) "None set" else snapshot.topGoals.joinToString("; ")
    headerLines += "Top Goals: $goalsText"

    val topQuestionText = snapshot.topQuestionText ?: NO_TOP_QUESTION_COPY

    val impact = snapshot.symptomSnapshot
    val symptomLines = mutableListOf<String>()
    symptomLines +=
      "Logged days: ${impact.totalLoggedDays} · Good days: ${impact.goodDaysCount} · Worst days: ${impact.worstDaysCount} · Lost-function days: ${impact.lostFunctionDaysCount}"
    val avgPainText =
      impact.avgPainInPeriod?.let { "${BaselineAndFlareAnalyzer.formatOneDecimal(it)}/10" } ?: "—"
    val worstPainText = impact.worstPainInPeriod?.let { "$it/10" } ?: "—"
    symptomLines +=
      "Personal baseline: ${impact.baselinePainText} · Period pain avg: $avgPainText (worst $worstPainText)"
    symptomLines +=
      "Flares in range: ${impact.flareCount} (${impact.ongoingFlareCount} ongoing) · Avg flare recovery: ${impact.avgFlareRecoveryText}"
    val top3Text =
      if (impact.topSymptoms.isEmpty()) {
        "No symptoms recorded in range"
      } else {
        impact.topSymptoms.joinToString(" · ") { "${it.label} (${it.count}d)" }
      }
    symptomLines += "Top 3 symptoms: $top3Text"
    impact.moodAnxietySummary?.let { symptomLines += it }
    impact.sexualPainSummary?.let { symptomLines += it }

    val treatmentLines = mutableListOf<String>()
    if (snapshot.treatments.isEmpty()) {
      treatmentLines += "Treatments: None logged"
    } else {
      snapshot.treatments.take(4).forEach { tx ->
        val status = if (tx.isActive) "Active" else "Stopped ${tx.endDate ?: ""}".trim()
        treatmentLines +=
          "${tx.name} (${tx.dose}, ${tx.regimenLabel}, started ${tx.startDate}, $status) — ${tx.adherenceText}"
      }
    }
    val sideEffectsText =
      if (snapshot.topSideEffects.isEmpty()) {
        "None logged"
      } else {
        snapshot.topSideEffects.take(3).joinToString("; ") {
          "${it.sideEffectLabel} (${it.treatmentName}: ${it.summaryText})"
        }
      }
    treatmentLines += "Top side effects: $sideEffectsText"
    val rescueDrugs =
      if (snapshot.rescueMedSummary.distinctDrugs.isEmpty()) {
        ""
      } else {
        " (${snapshot.rescueMedSummary.distinctDrugs.joinToString(", ")})"
      }
    treatmentLines += "Rescue medication: ${snapshot.rescueMedSummary.frequencyLabel}$rescueDrugs"

    val optionalLines = mutableListOf<String>()
    if (snapshot.redaction.includeFreeTextAndVoice && snapshot.includedNotes.isNotEmpty()) {
      snapshot.includedNotes.take(3).forEach { note ->
        optionalLines += "${note.date} [${note.sourceLabel}]: ${note.text}"
      }
    }
    if (snapshot.redaction.includeLifeEvents) {
      val lifeMarkers =
        snapshot.timelineMarkers.filter { it.type == ExportTimelineMarkerType.LIFE_EVENT }
      if (lifeMarkers.isNotEmpty()) {
        optionalLines +=
          "Life events: ${lifeMarkers.take(3).joinToString("; ") { "${it.date} ${it.label.removePrefix("Life event: ")}" }}"
      }
    }

    return VersionADocumentPlan(
      title = "EndoLog — One-Page Clinician Summary",
      headerLines = headerLines,
      topQuestionText = topQuestionText,
      symptomLines = symptomLines,
      treatmentLines = treatmentLines,
      optionalLines = optionalLines,
      metadata = snapshot.metadata,
      filename = snapshot.summaryFilename,
    )
  }

  fun formatVersionBPlan(snapshot: ExportSnapshot): VersionBDocumentPlan {
    val eventRows =
      snapshot.timelineMarkers.map { marker ->
        val detail = marker.detail?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
        "${marker.date} · ${marker.label}$detail"
      }

    return VersionBDocumentPlan(
      title = "EndoLog — 90-Day Visual Timeline",
      subtitle =
        "Range: ${snapshot.startDate} to ${snapshot.endDate} · Generated: ${snapshot.generatedAt.format(TIMESTAMP_FMT)}",
      topQuestionLine = "Top Question: ${snapshot.topQuestionText ?: NO_TOP_QUESTION_COPY}",
      showBleedingTrack = snapshot.showBleedingTrack,
      showLifeEventsTrack = snapshot.redaction.includeLifeEvents,
      eventRows = eventRows,
      metadata = snapshot.metadata,
      filename = snapshot.timelineFilename,
    )
  }
}

data class VersionADocumentPlan(
  val title: String,
  val headerLines: List<String>,
  val topQuestionText: String,
  val symptomLines: List<String>,
  val treatmentLines: List<String>,
  val optionalLines: List<String>,
  val metadata: ExportPdfMetadata,
  val filename: String,
)

data class VersionBDocumentPlan(
  val title: String,
  val subtitle: String,
  val topQuestionLine: String,
  val showBleedingTrack: Boolean,
  val showLifeEventsTrack: Boolean,
  val eventRows: List<String>,
  val metadata: ExportPdfMetadata,
  val filename: String,
)
