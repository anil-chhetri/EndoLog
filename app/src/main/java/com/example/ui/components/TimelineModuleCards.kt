package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.m4.TimelineEntry
import com.endolog.core.domain.m4.TimelineItemType
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.Comorbidity
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.PhysioLog
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.usecase.TreatmentWithAdherence
import com.example.ui.screens.fertilityStatusLabel
import com.example.ui.screens.functionImpactLabel
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.TabularNumberStyle
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TimelineEntryCard(
  entry: TimelineEntry,
  index: Int,
  onDeleteLifeEvent: ((String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(
    highlighted = entry.isLifeEvent,
    modifier = modifier.testTag("timeline_entry_card_$index"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EndoLogStatusPill(text = timelineTypeLabel(entry.type))
      Text(
        text = entry.date.toString(),
        style = TabularNumberStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = entry.title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    entry.subtitle?.let { sub ->
      Text(
        text = sub,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    entry.detailLines.forEach { detail ->
      Text(
        text = detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (entry.isLifeEvent && onDeleteLifeEvent != null) {
      TextButton(
        onClick = { onDeleteLifeEvent(entry.id.removePrefix("life_")) },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("timeline_life_event_delete_$index"),
      ) {
        Text("Delete")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TreatmentCard(
  item: TreatmentWithAdherence,
  index: Int,
  onLogDose: (DoseEventStatus) -> Unit,
  onEditClick: (Treatment) -> Unit,
  onLogSideEffectClick: (Treatment) -> Unit,
  onDeleteSideEffect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val treatment = item.treatment
  EndoLogCard(modifier = modifier.testTag("treatment_card_$index")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "${treatment.name} · ${treatment.dose}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            buildString {
              append(regimenLabel(treatment.regimen))
              if (treatment.regimen == RegimenType.CYCLIC &&
                treatment.cycleActiveDays != null &&
                treatment.cycleGapDays != null
              ) {
                append(" (${treatment.cycleActiveDays}d on / ${treatment.cycleGapDays}d gap)")
              }
              append(" · Started ${treatment.startDate}")
              treatment.endDate?.let { append(" · Stopped $it") }
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      EndoLogStatusPill(
        text = if (treatment.isActive) "Active" else "Stopped",
        isSaved = treatment.isActive,
      )
    }

    Text(
      text = item.adherence.summaryText,
      style = TabularNumberStyle,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.testTag("treatment_adherence_$index"),
    )

    treatment.changeReason?.takeIf { it.isNotBlank() }?.let { reason ->
      Text(
        text = "Change reason: $reason",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("treatment_change_reason_$index"),
      )
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { onLogDose(DoseEventStatus.TAKEN) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("treatment_log_taken_$index"),
      ) {
        Text("Taken")
      }
      if (treatment.regimen != RegimenType.PRN) {
        OutlinedButton(
          onClick = { onLogDose(DoseEventStatus.MISSED) },
          shape = EndoLogButtonShape,
          modifier =
            Modifier
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("treatment_log_missed_$index"),
        ) {
          Text("Missed")
        }
      }
      if (treatment.regimen == RegimenType.CYCLIC) {
        OutlinedButton(
          onClick = { onLogDose(DoseEventStatus.CYCLIC_GAP) },
          shape = EndoLogButtonShape,
          modifier =
            Modifier
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("treatment_log_gap_$index"),
        ) {
          Text("Cyclic gap")
        }
      }
    }

    if (item.sideEffects.isNotEmpty()) {
      Text(
        text = "Side effects (${item.sideEffects.size}):",
        style = MaterialTheme.typography.titleSmall,
      )
      item.sideEffects.forEachIndexed { seIdx, effect ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${effect.date} · ${sideEffectLabel(effect.sideEffectType)} (${effect.severity}/5)" +
              (effect.note?.let { " — $it" }.orEmpty()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = { onDeleteSideEffect(effect.id) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("treatment_se_del_${index}_$seIdx"),
          ) {
            Text("Remove")
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { onLogSideEffectClick(treatment) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("treatment_add_side_effect_$index"),
      ) {
        Text("Side effect")
      }
      OutlinedButton(
        onClick = { onEditClick(treatment) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("treatment_edit_$index"),
      ) {
        Text("Edit / Stop")
      }
    }
  }
}

@Composable
fun RescueMedicationCard(
  dose: MedicationDose,
  index: Int,
  onLogReliefClick: (MedicationDose) -> Unit,
  onDeleteClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val timeText = dose.takenAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
  val timingLabel =
    when (dose.timing) {
      MedicationTiming.BEFORE_PEAK -> "Before pain peak"
      MedicationTiming.AFTER_PEAK -> "After pain peak"
    }

  EndoLogCard(modifier = modifier.testTag("rescue_med_card_$index")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${dose.drugName} (${dose.doseText})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "$timeText · $timingLabel",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (dose.reminderScheduled) {
        EndoLogStatusPill(text = "Reminder set")
      }
    }

    Text(
      text = dose.reliefScore?.let { "Relief logged: $it / 10" } ?: "Relief not logged yet",
      style = TabularNumberStyle,
      color =
        if (dose.reliefScore != null) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
      modifier = Modifier.testTag("rescue_med_relief_label_$index"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { onLogReliefClick(dose) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("rescue_med_log_relief_$index"),
      ) {
        Text(if (dose.reliefScore == null) "Log relief" else "Update relief")
      }
      TextButton(
        onClick = { onDeleteClick(dose.id) },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("rescue_med_delete_$index"),
      ) {
        Text("Delete")
      }
    }
  }
}

@Composable
fun SurgeryCard(
  surgery: Surgery,
  index: Int,
  onEditClick: (Surgery) -> Unit,
  onDeleteClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(modifier = modifier.testTag("surgery_card_$index")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = surgery.procedureName,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = surgery.date.toString(),
        style = TabularNumberStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (surgery.lesionLocations.isNotEmpty()) {
      Text(
        text = "Lesions: ${surgery.lesionLocations.joinToString(", ")}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (surgery.cystRemoval || surgery.adhesions) {
      Text(
        text =
          listOfNotNull(
            if (surgery.cystRemoval) "Cyst removal" else null,
            if (surgery.adhesions) "Adhesions treated" else null,
          ).joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    surgery.findings?.let {
      Text(text = "Findings: $it", style = MaterialTheme.typography.bodySmall)
    }
    surgery.recoveryNotes?.let {
      Text(text = "Recovery: $it", style = MaterialTheme.typography.bodySmall)
    }
    val baselineParts =
      listOfNotNull(
        surgery.baselinePain?.let { "Pain $it/10" },
        surgery.baselineFunctionImpact?.let { functionImpactLabel(it) },
        surgery.baselineGoodDayRate?.let { "Good days ${(it * 100f).roundToInt()}%" },
      )
    if (baselineParts.isNotEmpty()) {
      Text(
        text = "Pre-surgery baseline: ${baselineParts.joinToString(" · ")}",
        style = TabularNumberStyle,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("surgery_baseline_text_$index"),
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { onEditClick(surgery) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("surgery_edit_$index"),
      ) {
        Text("Edit")
      }
      TextButton(
        onClick = { onDeleteClick(surgery.id) },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("surgery_delete_$index"),
      ) {
        Text("Delete")
      }
    }
  }
}

@Composable
fun ScanReviewCard(
  scan: ScanReview,
  index: Int,
  onEditClick: (ScanReview) -> Unit,
  onDeleteClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(modifier = modifier.testTag("scan_card_$index")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = scanReviewLabel(scan.reviewType),
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = scan.date.toString(),
        style = TabularNumberStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    scan.cystSizeMm?.let {
      Text(text = "Cyst size: $it mm", style = TabularNumberStyle, color = MaterialTheme.colorScheme.primary)
    }
    scan.findingsNotes?.let {
      Text(text = it, style = MaterialTheme.typography.bodySmall)
    }
    scan.nextReviewDate?.let {
      Text(
        text = "Next review: $it",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    scan.escalationPlan?.let {
      Text(
        text = "Escalation plan: $it",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { onEditClick(scan) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("scan_edit_$index"),
      ) {
        Text("Edit")
      }
      TextButton(
        onClick = { onDeleteClick(scan.id) },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("scan_delete_$index"),
      ) {
        Text("Delete")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareFertilityStatusCard(
  profile: Profile?,
  visibilityState: VisibilityState?,
  onSelectFertilityStatus: (FertilityStatus) -> Unit,
) {
  EndoLogCard(modifier = Modifier.testTag("care_fertility_card")) {
    Text(
      text = "Fertility & Cycle State",
      style = MaterialTheme.typography.titleMedium,
    )
    if (profile == null) {
      Text(
        text = "Complete onboarding to manage fertility status.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Text(
        text = "Current: ${fertilityStatusLabel(profile.fertilityStatus)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("care_fertility_current_label"),
      )
      if (visibilityState?.shouldPauseSuppressionPrompts == true) {
        Text(
          text = "Suppression prompts paused while trying (existing treatments preserved).",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("care_fertility_suppression_paused_notice"),
        )
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FertilityStatus.entries.forEach { status ->
          EndoLogChip(
            label = fertilityStatusLabel(status),
            selected = profile.fertilityStatus == status,
            onClick = { onSelectFertilityStatus(status) },
            tag = "care_fertility_${status.name.lowercase()}",
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareComorbiditiesCard(
  todayComorbidities: Map<ComorbidityType, Comorbidity>,
  onToggleFlare: (ComorbidityType, Boolean) -> Unit,
) {
  EndoLogCard(modifier = Modifier.testTag("care_comorbidities_card")) {
    Text(
      text = "Daily Comorbidity Flares (Today)",
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      text = "Toggle any conditions flaring today. Only active flares appear on your Timeline.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ComorbidityType.entries.forEach { condition ->
        val flaring = todayComorbidities[condition]?.isFlaring == true
        EndoLogChip(
          label = comorbidityLabel(condition),
          selected = flaring,
          onClick = { onToggleFlare(condition, !flaring) },
          tag = "comorbidity_toggle_${condition.name.lowercase()}",
        )
      }
    }
  }
}

@Composable
fun CareTeamMemberCard(
  member: CareTeamMember,
  index: Int,
  onEditClick: (CareTeamMember) -> Unit,
  onDeleteClick: (String) -> Unit,
) {
  EndoLogCard(modifier = Modifier.testTag("care_team_card_$index")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = member.clinicianOrClinicName, style = MaterialTheme.typography.titleMedium)
      EndoLogStatusPill(text = careTeamRoleLabel(member.role))
    }
    member.lastContactDate?.let {
      Text(
        text = "Last contact: $it",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    member.notes?.let {
      Text(text = it, style = MaterialTheme.typography.bodySmall)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { onEditClick(member) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("care_team_edit_$index"),
      ) {
        Text("Edit")
      }
      TextButton(
        onClick = { onDeleteClick(member.id) },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("care_team_delete_$index"),
      ) {
        Text("Delete")
      }
    }
  }
}

@Composable
fun PhysioLogCard(
  log: PhysioLog,
  index: Int,
  onEditClick: (PhysioLog) -> Unit,
  onDeleteClick: (String) -> Unit,
) {
  EndoLogCard(modifier = modifierTag(index)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = "Pelvic Physio Session", style = MaterialTheme.typography.titleMedium)
      Text(
        text = log.date.toString(),
        style = TabularNumberStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    val summaryParts =
      listOfNotNull(
        log.tightnessLevel?.let { "Tightness $it/10" },
        log.painWithExam?.let { "Exam pain $it/10" },
        if (log.exercisesDone) "Exercises done" else null,
        log.response?.let {
          when (it) {
            PhysioResponse.HELPED -> "Helped"
            PhysioResponse.NEUTRAL -> "Neutral"
            PhysioResponse.INCREASED_PAIN -> "Increased pain"
          }
        },
      )
    if (summaryParts.isNotEmpty()) {
      Text(
        text = summaryParts.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    log.notes?.let {
      Text(text = it, style = MaterialTheme.typography.bodySmall)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { onEditClick(log) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("physio_edit_$index"),
      ) {
        Text("Edit")
      }
      TextButton(
        onClick = { onDeleteClick(log.id) },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("physio_delete_$index"),
      ) {
        Text("Delete")
      }
    }
  }
}

private fun modifierTag(index: Int): Modifier = Modifier.testTag("physio_card_$index")

fun timelineTypeLabel(type: TimelineItemType): String =
  when (type) {
    TimelineItemType.CHECK_IN -> "Check-In"
    TimelineItemType.TREATMENT -> "Treatment"
    TimelineItemType.MEDICATION_DOSE -> "Rescue Med"
    TimelineItemType.SURGERY -> "Surgery"
    TimelineItemType.SCAN_REVIEW -> "Scan / Review"
    TimelineItemType.PHYSIO -> "Pelvic Physio"
    TimelineItemType.COMORBIDITY -> "Comorbidity"
    TimelineItemType.LIFE_EVENT -> "Life Event"
  }
