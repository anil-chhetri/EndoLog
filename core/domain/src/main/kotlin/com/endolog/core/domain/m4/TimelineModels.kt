package com.endolog.core.domain.m4

import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.Comorbidity
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.PhysioLog
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class TimelineItemType {
  CHECK_IN,
  TREATMENT,
  MEDICATION_DOSE,
  SURGERY,
  SCAN_REVIEW,
  PHYSIO,
  COMORBIDITY,
  LIFE_EVENT,
}

data class TimelineEntry(
  val id: String,
  val date: LocalDate,
  val sortTimestamp: LocalDateTime,
  val type: TimelineItemType,
  val title: String,
  val subtitle: String? = null,
  val detailLines: List<String> = emptyList(),
  val isLifeEvent: Boolean = false,
)

object TimelineBuilder {

  fun build(
    checkIns: List<CheckIn>,
    treatments: List<Treatment>,
    medicationDoses: List<MedicationDose>,
    surgeries: List<Surgery>,
    scanReviews: List<ScanReview>,
    physioLogs: List<PhysioLog>,
    comorbidities: List<Comorbidity>,
    lifeEvents: List<LifeEvent>,
  ): List<TimelineEntry> {
    val entries = mutableListOf<TimelineEntry>()

    checkIns.forEach { checkIn ->
      val parts = mutableListOf<String>()
      checkIn.overallPain?.let { parts += "Overall Pain $it/10" }
      if (checkIn.painLocations.isNotEmpty()) {
        parts += checkIn.painLocations.joinToString(", ")
      }
      if (checkIn.goodDay == true) parts += "Good Day"
      if (checkIn.isPartial) parts += "Partial"

      val details = mutableListOf<String>()
      checkIn.fatigue?.let { details += "Fatigue $it/10" }
      checkIn.bleeding?.let { details += "Bleeding: ${it.name.lowercase().replace('_', ' ')}" }
      if (checkIn.confirmedTags.isNotEmpty()) {
        details += "Tags: ${checkIn.confirmedTags.joinToString(", ")}"
      }
      if (!checkIn.freeTextNote.isNullOrBlank()) {
        details += checkIn.freeTextNote
      }

      entries +=
        TimelineEntry(
          id = "checkin_${checkIn.id}",
          date = checkIn.date,
          sortTimestamp = checkIn.updatedAt,
          type = TimelineItemType.CHECK_IN,
          title = "Daily Check-In",
          subtitle = parts.joinToString(" · ").ifBlank { "Entry saved" },
          detailLines = details,
        )
    }

    treatments.forEach { treatment ->
      val statusLabel = if (treatment.isActive) "Active" else "Stopped"
      val details = mutableListOf<String>()
      treatment.endDate?.let { details += "Stopped: $it" }
      treatment.changeReason?.takeIf { it.isNotBlank() }?.let { details += "Reason: $it" }

      entries +=
        TimelineEntry(
          id = "treatment_${treatment.id}",
          date = treatment.startDate,
          sortTimestamp = LocalDateTime.of(treatment.startDate, LocalTime.NOON),
          type = TimelineItemType.TREATMENT,
          title = "${treatment.name} (${treatment.dose})",
          subtitle = "${treatment.regimen.name.lowercase().replaceFirstChar { it.uppercase() }} · $statusLabel",
          detailLines = details,
        )
    }

    medicationDoses.forEach { dose ->
      val timingLabel =
        when (dose.timing) {
          MedicationTiming.BEFORE_PEAK -> "Before pain peak"
          MedicationTiming.AFTER_PEAK -> "After pain peak"
        }
      val reliefLabel =
        dose.reliefScore?.let { "Relief $it/10" } ?: "Relief not logged yet"

      entries +=
        TimelineEntry(
          id = "med_${dose.id}",
          date = dose.date,
          sortTimestamp = dose.takenAt,
          type = TimelineItemType.MEDICATION_DOSE,
          title = "${dose.drugName} (${dose.doseText})",
          subtitle = "$timingLabel · $reliefLabel",
          detailLines = emptyList(),
        )
    }

    surgeries.forEach { surgery ->
      val details = mutableListOf<String>()
      if (surgery.lesionLocations.isNotEmpty()) {
        details += "Lesions: ${surgery.lesionLocations.joinToString(", ")}"
      }
      if (surgery.cystRemoval) details += "Cyst removal"
      if (surgery.adhesions) details += "Adhesions treated"
      surgery.findings?.takeIf { it.isNotBlank() }?.let { details += "Findings: $it" }
      surgery.recoveryNotes?.takeIf { it.isNotBlank() }?.let { details += "Recovery: $it" }

      val baselineParts = mutableListOf<String>()
      surgery.baselinePain?.let { baselineParts += "Pain $it/10" }
      surgery.baselineFunctionImpact?.let { baselineParts += "Function: ${it.name.lowercase().replace('_', ' ')}" }
      surgery.baselineGoodDayRate?.let { baselineParts += "Good days: ${(it * 100).toInt()}%" }
      if (baselineParts.isNotEmpty()) {
        details += "Pre-surgery baseline: ${baselineParts.joinToString(" · ")}"
      }

      entries +=
        TimelineEntry(
          id = "surgery_${surgery.id}",
          date = surgery.date,
          sortTimestamp = LocalDateTime.of(surgery.date, LocalTime.of(14, 0)),
          type = TimelineItemType.SURGERY,
          title = "Surgery: ${surgery.procedureName}",
          subtitle =
            if (baselineParts.isNotEmpty()) {
              "Pre-op baseline recorded"
            } else {
              "Surgical record"
            },
          detailLines = details,
        )
    }

    scanReviews.forEach { scan ->
      val typeLabel =
        when (scan.reviewType) {
          ScanReviewType.ULTRASOUND -> "Ultrasound"
          ScanReviewType.MRI -> "MRI"
          ScanReviewType.CLINICAL_REVIEW -> "Clinical Review"
        }
      val details = mutableListOf<String>()
      scan.cystSizeMm?.let { details += "Cyst size: ${it} mm" }
      scan.findingsNotes?.takeIf { it.isNotBlank() }?.let { details += it }
      scan.nextReviewDate?.let { details += "Next review: $it" }
      scan.escalationPlan?.takeIf { it.isNotBlank() }?.let { details += "Escalation plan: $it" }

      entries +=
        TimelineEntry(
          id = "scan_${scan.id}",
          date = scan.date,
          sortTimestamp = LocalDateTime.of(scan.date, LocalTime.of(13, 0)),
          type = TimelineItemType.SCAN_REVIEW,
          title = typeLabel,
          subtitle = scan.cystSizeMm?.let { "Cyst ${it} mm" } ?: scan.nextReviewDate?.let { "Next review $it" },
          detailLines = details,
        )
    }

    physioLogs.forEach { log ->
      val parts = mutableListOf<String>()
      log.tightnessLevel?.let { parts += "Tightness $it/10" }
      log.painWithExam?.let { parts += "Exam pain $it/10" }
      if (log.exercisesDone) parts += "Exercises done"
      val responseText =
        when (log.response) {
          PhysioResponse.HELPED -> "Helped"
          PhysioResponse.NEUTRAL -> "Neutral"
          PhysioResponse.INCREASED_PAIN -> "Increased pain"
          null -> null
        }
      responseText?.let { parts += it }

      entries +=
        TimelineEntry(
          id = "physio_${log.id}",
          date = log.date,
          sortTimestamp = LocalDateTime.of(log.date, LocalTime.of(11, 0)),
          type = TimelineItemType.PHYSIO,
          title = "Pelvic Physio",
          subtitle = parts.joinToString(" · ").ifBlank { "Session logged" },
          detailLines = listOfNotNull(log.notes?.takeIf { it.isNotBlank() }),
        )
    }

    val flaringComorbiditiesByDate =
      comorbidities
        .filter { it.isFlaring }
        .groupBy { it.date }
    flaringComorbiditiesByDate.forEach { (date, items) ->
      val names = items.joinToString(", ") { comorbidityLabel(it.conditionType) }
      entries +=
        TimelineEntry(
          id = "comorbidity_$date",
          date = date,
          sortTimestamp = LocalDateTime.of(date, LocalTime.of(10, 0)),
          type = TimelineItemType.COMORBIDITY,
          title = "Comorbidity Flares",
          subtitle = names,
          detailLines =
            items.mapNotNull { item ->
              val sev = item.severity?.let { " ($it/10)" }.orEmpty()
              val note = item.note?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
              if (sev.isNotEmpty() || note.isNotEmpty()) {
                "${comorbidityLabel(item.conditionType)}$sev$note"
              } else {
                null
              }
            },
        )
    }

    lifeEvents.forEach { event ->
      val typeLabel =
        when (event.eventType) {
          LifeEventType.LIFE -> "Life"
          LifeEventType.WORK -> "Work"
          LifeEventType.TRAVEL -> "Travel"
          LifeEventType.ILLNESS -> "Illness"
          LifeEventType.OTHER -> "Other"
        }
      entries +=
        TimelineEntry(
          id = "life_${event.id}",
          date = event.date,
          sortTimestamp = LocalDateTime.of(event.date, LocalTime.of(9, 0)),
          type = TimelineItemType.LIFE_EVENT,
          title = event.title,
          subtitle = "Life event · $typeLabel",
          detailLines = listOfNotNull(event.note?.takeIf { it.isNotBlank() }),
          isLifeEvent = true,
        )
    }

    return entries.sortedWith(
      compareByDescending<TimelineEntry> { it.date }
        .thenByDescending { it.sortTimestamp }
        .thenBy { it.id },
    )
  }

  private fun comorbidityLabel(type: ComorbidityType): String =
    when (type) {
      ComorbidityType.MIGRAINE -> "Migraine"
      ComorbidityType.IBS -> "IBS"
      ComorbidityType.PAINFUL_BLADDER_IC -> "Painful bladder / IC"
      ComorbidityType.FIBROMYALGIA -> "Fibromyalgia"
      ComorbidityType.ANXIETY -> "Anxiety"
      ComorbidityType.DEPRESSION -> "Depression"
      ComorbidityType.AUTOIMMUNE -> "Autoimmune"
    }
}
