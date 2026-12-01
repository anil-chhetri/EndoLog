package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.PhysioLog
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.usecase.PreSurgeryBaselineSuggestion
import com.example.R
import com.example.ui.screens.functionImpactLabel
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.TabularNumberStyle
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurgeryEditorDialog(
  existing: Surgery?,
  todayDate: LocalDate,
  baselineSuggestion: PreSurgeryBaselineSuggestion?,
  validationError: String?,
  onRequestBaselineSuggestion: (LocalDate) -> Unit,
  onSave: (
    existingId: String?,
    date: LocalDate,
    procedureName: String,
    findings: String?,
    lesionLocations: List<String>,
    cystRemoval: Boolean,
    adhesions: Boolean,
    recoveryNotes: String?,
    baselinePain: Int?,
    baselineFunctionImpact: FunctionImpact?,
    baselineGoodDayRate: Float?,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var dateText by rememberSaveable(existing?.id) {
    mutableStateOf((existing?.date ?: todayDate).toString())
  }
  var procedureName by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.procedureName.orEmpty())
  }
  var lesionsText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.lesionLocations?.joinToString(", ").orEmpty())
  }
  var cystRemoval by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.cystRemoval ?: false)
  }
  var adhesions by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.adhesions ?: false)
  }
  var findings by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.findings.orEmpty())
  }
  var recoveryNotes by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.recoveryNotes.orEmpty())
  }
  var baselinePainText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.baselinePain?.toString().orEmpty())
  }
  var baselineImpact by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.baselineFunctionImpact)
  }
  var baselineGoodDayPercentText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.baselineGoodDayRate?.let { (it * 100f).roundToInt().toString() }.orEmpty())
  }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  LaunchedEffect(dateText) {
    runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()?.let(onRequestBaselineSuggestion)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("surgery_editor_dialog"),
    title = {
      Text(
        text = if (existing == null) "Add Surgery" else "Edit Surgery",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = dateText,
          onValueChange = {
            dateText = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("surgery_date_input"),
        )
        OutlinedTextField(
          value = procedureName,
          onValueChange = { procedureName = it },
          label = { Text("Procedure (e.g. Excision laparoscopy)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("surgery_procedure_input"),
        )
        OutlinedTextField(
          value = lesionsText,
          onValueChange = { lesionsText = it },
          label = { Text("Lesion locations (comma-separated)") },
          modifier = Modifier.fillMaxWidth().testTag("surgery_lesions_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Cyst removal", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = cystRemoval,
            onCheckedChange = { cystRemoval = it },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("surgery_cyst_switch"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Adhesions treated", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = adhesions,
            onCheckedChange = { adhesions = it },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("surgery_adhesions_switch"),
          )
        }
        OutlinedTextField(
          value = findings,
          onValueChange = { findings = it },
          label = { Text("Findings notes (optional)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("surgery_findings_input"),
        )
        OutlinedTextField(
          value = recoveryNotes,
          onValueChange = { recoveryNotes = it },
          label = { Text("Recovery notes (optional)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("surgery_recovery_input"),
        )
        Text(
          text = "Pre-surgery baseline (frozen snapshot)",
          style = MaterialTheme.typography.titleSmall,
        )
        if (baselineSuggestion != null && baselineSuggestion.sampleDays > 0) {
          OutlinedButton(
            onClick = {
              baselineSuggestion.averagePain?.let { baselinePainText = it.toString() }
              baselineSuggestion.mostCommonFunctionImpact?.let { baselineImpact = it }
              baselineSuggestion.goodDayRate?.let {
                baselineGoodDayPercentText = (it * 100f).roundToInt().toString()
              }
            },
            shape = EndoLogButtonShape,
            modifier =
              Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("surgery_prefill_baseline_button"),
          ) {
            Text("Prefill from ${baselineSuggestion.sampleDays} prior check-in day(s)")
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = baselinePainText,
            onValueChange = { baselinePainText = it.filter(Char::isDigit) },
            label = { Text("Pain (0–10)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("surgery_baseline_pain_input"),
          )
          OutlinedTextField(
            value = baselineGoodDayPercentText,
            onValueChange = { baselineGoodDayPercentText = it.filter(Char::isDigit) },
            label = { Text("Good days %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("surgery_baseline_good_rate_input"),
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FunctionImpact.entries.forEach { impact ->
            EndoLogChip(
              label = functionImpactLabel(impact),
              selected = baselineImpact == impact,
              onClick = { baselineImpact = if (baselineImpact == impact) null else impact },
              tag = "surgery_baseline_impact_${impact.name.lowercase()}",
            )
          }
        }
        val err = localError ?: validationError
        if (!err.isNullOrBlank()) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("surgery_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
          if (parsedDate == null) {
            localError = "Enter surgery date in YYYY-MM-DD format."
            return@Button
          }
          val goodRate =
            baselineGoodDayPercentText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()?.let { pct ->
              pct.coerceIn(0, 100) / 100f
            }
          onSave(
            existing?.id,
            parsedDate,
            procedureName,
            findings.ifBlank { null },
            lesionsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            cystRemoval,
            adhesions,
            recoveryNotes.ifBlank { null },
            baselinePainText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull(),
            baselineImpact,
            goodRate,
          )
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("surgery_save_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
      ) {
        Text(stringResource(R.string.dialog_cancel))
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanReviewEditorDialog(
  existing: ScanReview?,
  todayDate: LocalDate,
  validationError: String?,
  onSave: (
    existingId: String?,
    date: LocalDate,
    reviewType: ScanReviewType,
    cystSizeMm: Int?,
    findingsNotes: String?,
    nextReviewDate: LocalDate?,
    escalationPlan: String?,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var dateText by rememberSaveable(existing?.id) {
    mutableStateOf((existing?.date ?: todayDate).toString())
  }
  var reviewType by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.reviewType ?: ScanReviewType.ULTRASOUND)
  }
  var cystSizeText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.cystSizeMm?.toString().orEmpty())
  }
  var findingsNotes by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.findingsNotes.orEmpty())
  }
  var nextReviewText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.nextReviewDate?.toString().orEmpty())
  }
  var escalationPlan by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.escalationPlan.orEmpty())
  }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("scan_review_editor_dialog"),
    title = {
      Text(
        text = if (existing == null) "Add Scan / Review" else "Edit Scan / Review",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = dateText,
          onValueChange = {
            dateText = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("scan_date_input"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ScanReviewType.entries.forEach { type ->
            EndoLogChip(
              label = scanReviewLabel(type),
              selected = reviewType == type,
              onClick = { reviewType = type },
              tag = "scan_type_${type.name.lowercase()}",
            )
          }
        }
        OutlinedTextField(
          value = cystSizeText,
          onValueChange = { cystSizeText = it.filter(Char::isDigit) },
          label = { Text("Cyst size in mm (optional)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("scan_cyst_size_input"),
        )
        OutlinedTextField(
          value = findingsNotes,
          onValueChange = { findingsNotes = it },
          label = { Text("Scan / review notes (optional)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("scan_notes_input"),
        )
        OutlinedTextField(
          value = nextReviewText,
          onValueChange = {
            nextReviewText = it
            localError = null
          },
          label = { Text("Next review date YYYY-MM-DD (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("scan_next_review_input"),
        )
        OutlinedTextField(
          value = escalationPlan,
          onValueChange = { escalationPlan = it },
          label = { Text("Escalation plan (optional)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("scan_escalation_input"),
        )
        val err = localError ?: validationError
        if (!err.isNullOrBlank()) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("scan_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
          if (parsedDate == null) {
            localError = "Enter scan date in YYYY-MM-DD format."
            return@Button
          }
          val parsedNext =
            if (nextReviewText.isBlank()) {
              null
            } else {
              runCatching { LocalDate.parse(nextReviewText.trim()) }.getOrNull()
                ?: run {
                  localError = "Enter next review date in YYYY-MM-DD format."
                  return@Button
                }
            }
          onSave(
            existing?.id,
            parsedDate,
            reviewType,
            cystSizeText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull(),
            findingsNotes.ifBlank { null },
            parsedNext,
            escalationPlan.ifBlank { null },
          )
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("scan_save_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
      ) {
        Text(stringResource(R.string.dialog_cancel))
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareTeamEditorDialog(
  existing: CareTeamMember?,
  todayDate: LocalDate,
  validationError: String?,
  onSave: (
    existingId: String?,
    role: CareTeamRole,
    clinicianOrClinicName: String,
    lastContactDate: LocalDate?,
    notes: String?,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var role by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.role ?: CareTeamRole.GYNAECOLOGIST)
  }
  var name by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.clinicianOrClinicName.orEmpty())
  }
  var lastContactText by rememberSaveable(existing?.id) {
    mutableStateOf((existing?.lastContactDate ?: todayDate).toString())
  }
  var notes by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.notes.orEmpty())
  }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("care_team_editor_dialog"),
    title = {
      Text(
        text = if (existing == null) "Add Care Team Member" else "Edit Care Team Member",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CareTeamRole.entries.forEach { option ->
            EndoLogChip(
              label = careTeamRoleLabel(option),
              selected = role == option,
              onClick = { role = option },
              tag = "care_role_${option.name.lowercase()}",
            )
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Clinician or clinic label") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("care_team_name_input"),
        )
        OutlinedTextField(
          value = lastContactText,
          onValueChange = {
            lastContactText = it
            localError = null
          },
          label = { Text("Last contact YYYY-MM-DD (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("care_team_last_contact_input"),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(stringResource(R.string.label_note_optional)) },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("care_team_notes_input"),
        )
        val err = localError ?: validationError
        if (!err.isNullOrBlank()) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("care_team_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedContact =
            if (lastContactText.isBlank()) {
              null
            } else {
              runCatching { LocalDate.parse(lastContactText.trim()) }.getOrNull()
                ?: run {
                  localError = "Enter last contact date in YYYY-MM-DD format."
                  return@Button
                }
            }
          onSave(existing?.id, role, name, parsedContact, notes.ifBlank { null })
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("care_team_save_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
      ) {
        Text(stringResource(R.string.dialog_cancel))
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhysioLogDialog(
  existing: PhysioLog? = null,
  todayDate: LocalDate,
  validationError: String?,
  onSave: (
    existingId: String?,
    date: LocalDate,
    tightnessLevel: Int?,
    painWithExam: Int?,
    exercisesDone: Boolean,
    response: PhysioResponse?,
    notes: String?,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var dateText by rememberSaveable(existing?.id) {
    mutableStateOf((existing?.date ?: todayDate).toString())
  }
  var tightnessText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.tightnessLevel?.toString() ?: if (existing == null) "5" else "")
  }
  var examPainText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.painWithExam?.toString().orEmpty())
  }
  var exercisesDone by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.exercisesDone ?: true)
  }
  var response by rememberSaveable(existing?.id) {
    mutableStateOf(if (existing == null) PhysioResponse.HELPED else existing.response)
  }
  var notes by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.notes.orEmpty())
  }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("physio_log_dialog"),
    title = {
      Text(
        text = if (existing == null) "Log Pelvic Physio" else "Edit Pelvic Physio",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = dateText,
          onValueChange = {
            dateText = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("physio_date_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = tightnessText,
            onValueChange = { tightnessText = it.filter(Char::isDigit) },
            label = { Text("Tightness (0–10)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("physio_tightness_input"),
          )
          OutlinedTextField(
            value = examPainText,
            onValueChange = { examPainText = it.filter(Char::isDigit) },
            label = { Text("Exam pain (0–10)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("physio_exam_pain_input"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Exercises done", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
          Switch(
            checked = exercisesDone,
            onCheckedChange = { exercisesDone = it },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("physio_exercises_switch"),
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PhysioResponse.entries.forEach { option ->
            EndoLogChip(
              label = physioResponseLabel(option),
              selected = response == option,
              onClick = { response = if (response == option) null else option },
              tag = "physio_response_${option.name.lowercase()}",
            )
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(stringResource(R.string.label_note_optional)) },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("physio_notes_input"),
        )
        val err = localError ?: validationError
        if (!err.isNullOrBlank()) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("physio_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
          if (parsedDate == null) {
            localError = "Enter session date in YYYY-MM-DD format."
            return@Button
          }
          onSave(
            existing?.id,
            parsedDate,
            tightnessText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull(),
            examPainText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull(),
            exercisesDone,
            response,
            notes.ifBlank { null },
          )
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("physio_save_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
      ) {
        Text(stringResource(R.string.dialog_cancel))
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeEventDialog(
  todayDate: LocalDate,
  validationError: String?,
  onSave: (
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String?,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var dateText by rememberSaveable { mutableStateOf(todayDate.toString()) }
  var title by rememberSaveable { mutableStateOf("") }
  var eventType by rememberSaveable { mutableStateOf(LifeEventType.LIFE) }
  var note by rememberSaveable { mutableStateOf("") }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }
  val charCount = title.trim().length
  val overLimit = charCount > LifeEvent.MAX_TITLE_LENGTH

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("life_event_dialog"),
    title = {
      Text(
        text = stringResource(R.string.life_event_dialog_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = dateText,
          onValueChange = {
            dateText = it
            localError = null
          },
          label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("life_event_date_input"),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.life_event_input_title)) },
          isError = overLimit || !validationError.isNullOrBlank(),
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("life_event_title_input"),
        )
        Text(
          text = "$charCount / ${LifeEvent.MAX_TITLE_LENGTH}",
          style = TabularNumberStyle,
          color = if (overLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("life_event_char_count"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LifeEventType.entries.forEach { option ->
            EndoLogChip(
              label = lifeEventTypeLabel(option),
              selected = eventType == option,
              onClick = { eventType = option },
              tag = "life_event_type_${option.name.lowercase()}",
            )
          }
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(stringResource(R.string.label_note_optional)) },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("life_event_note_input"),
        )
        val err = localError ?: validationError
        if (!err.isNullOrBlank()) {
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("life_event_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
          if (parsedDate == null) {
            localError = "Enter date in YYYY-MM-DD format."
            return@Button
          }
          onSave(parsedDate, title, eventType, note.ifBlank { null })
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("life_event_save_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).minimumInteractiveComponentSize(),
      ) {
        Text(stringResource(R.string.dialog_cancel))
      }
    },
  )
}

fun scanReviewLabel(type: ScanReviewType): String =
  when (type) {
    ScanReviewType.ULTRASOUND -> "Ultrasound"
    ScanReviewType.MRI -> "MRI"
    ScanReviewType.CLINICAL_REVIEW -> "Clinical Review"
  }

fun careTeamRoleLabel(role: CareTeamRole): String =
  when (role) {
    CareTeamRole.GP -> "GP"
    CareTeamRole.GYNAECOLOGIST -> "Gynaecologist"
    CareTeamRole.SPECIALIST_CENTRE -> "Specialist Centre"
    CareTeamRole.PAIN_CLINIC -> "Pain Clinic"
    CareTeamRole.PHYSIO -> "Physio"
    CareTeamRole.FERTILITY_TEAM -> "Fertility Team"
    CareTeamRole.OTHER -> "Other"
  }

fun physioResponseLabel(response: PhysioResponse): String =
  when (response) {
    PhysioResponse.HELPED -> "Helped"
    PhysioResponse.NEUTRAL -> "Neutral"
    PhysioResponse.INCREASED_PAIN -> "Increased pain"
  }

fun comorbidityLabel(type: ComorbidityType): String =
  when (type) {
    ComorbidityType.MIGRAINE -> "Migraine"
    ComorbidityType.IBS -> "IBS"
    ComorbidityType.PAINFUL_BLADDER_IC -> "Painful bladder / IC"
    ComorbidityType.FIBROMYALGIA -> "Fibromyalgia"
    ComorbidityType.ANXIETY -> "Anxiety"
    ComorbidityType.DEPRESSION -> "Depression"
    ComorbidityType.AUTOIMMUNE -> "Autoimmune"
  }

fun lifeEventTypeLabel(type: LifeEventType): String =
  when (type) {
    LifeEventType.LIFE -> "Life"
    LifeEventType.WORK -> "Work"
    LifeEventType.TRAVEL -> "Travel"
    LifeEventType.ILLNESS -> "Illness"
    LifeEventType.OTHER -> "Other"
  }
