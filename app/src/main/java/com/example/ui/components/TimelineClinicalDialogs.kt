package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Treatment
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TreatmentEditorDialog(
  existing: Treatment?,
  todayDate: LocalDate,
  validationError: String?,
  onSave: (
    existingId: String?,
    name: String,
    dose: String,
    regimen: RegimenType,
    cycleActiveDays: Int?,
    cycleGapDays: Int?,
    startDate: LocalDate,
    endDate: LocalDate?,
    changeReason: String?,
    isActive: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
  var dose by rememberSaveable(existing?.id) { mutableStateOf(existing?.dose.orEmpty()) }
  var regimen by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.regimen ?: RegimenType.CONTINUOUS)
  }
  var activeDaysText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.cycleActiveDays?.toString() ?: "21")
  }
  var gapDaysText by rememberSaveable(existing?.id) {
    mutableStateOf(existing?.cycleGapDays?.toString() ?: "7")
  }
  var startDateText by rememberSaveable(existing?.id) {
    mutableStateOf((existing?.startDate ?: todayDate).toString())
  }
  var isActive by rememberSaveable(existing?.id) { mutableStateOf(existing?.isActive ?: true) }
  var endDateText by rememberSaveable(existing?.id) {
    mutableStateOf((existing?.endDate ?: todayDate).toString())
  }
  var changeReason by rememberSaveable(existing?.id) {
    mutableStateOf(if (existing == null) "" else existing.changeReason.orEmpty())
  }
  var localDateError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("treatment_editor_dialog"),
    title = {
      Text(
        text =
          if (existing == null) {
            stringResource(R.string.treatment_dialog_add_title)
          } else {
            stringResource(R.string.treatment_dialog_edit_title)
          },
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.treatment_input_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("treatment_name_input"),
        )
        OutlinedTextField(
          value = dose,
          onValueChange = { dose = it },
          label = { Text(stringResource(R.string.treatment_input_dose)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("treatment_dose_input"),
        )
        Text(
          text = stringResource(R.string.treatment_input_regimen),
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RegimenType.entries.forEach { option ->
            EndoLogChip(
              label = regimenLabel(option),
              selected = regimen == option,
              onClick = { regimen = option },
              tag = "treatment_regimen_${option.name.lowercase()}",
            )
          }
        }
        if (regimen == RegimenType.CYCLIC) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = activeDaysText,
              onValueChange = { activeDaysText = it.filter(Char::isDigit) },
              label = { Text("Active days") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("treatment_cycle_active_input"),
            )
            OutlinedTextField(
              value = gapDaysText,
              onValueChange = { gapDaysText = it.filter(Char::isDigit) },
              label = { Text("Gap days") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("treatment_cycle_gap_input"),
            )
          }
        }
        OutlinedTextField(
          value = startDateText,
          onValueChange = {
            startDateText = it
            localDateError = null
          },
          label = { Text("Start date (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("treatment_start_date_input"),
        )
        if (existing != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (isActive) "Active treatment" else "Stopped treatment",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = isActive,
              onCheckedChange = {
                isActive = it
                localDateError = null
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("treatment_active_switch"),
            )
          }
          if (!isActive) {
            OutlinedTextField(
              value = endDateText,
              onValueChange = {
                endDateText = it
                localDateError = null
              },
              label = { Text("Stop date (YYYY-MM-DD)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("treatment_end_date_input"),
            )
          }
          OutlinedTextField(
            value = changeReason,
            onValueChange = { changeReason = it },
            label = { Text(stringResource(R.string.treatment_input_change_reason)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("treatment_change_reason_input"),
          )
        }
        val combinedError = localDateError ?: validationError
        if (!combinedError.isNullOrBlank()) {
          Text(
            text = combinedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("treatment_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedStart = runCatching { LocalDate.parse(startDateText.trim()) }.getOrNull()
          if (parsedStart == null) {
            localDateError = "Enter a valid start date in YYYY-MM-DD format."
            return@Button
          }
          val resolvedEndDate =
            if (!isActive) {
              val parsedEnd = runCatching { LocalDate.parse(endDateText.trim()) }.getOrNull()
              if (parsedEnd == null) {
                localDateError = "Enter a valid stop date in YYYY-MM-DD format."
                return@Button
              }
              if (parsedEnd.isBefore(parsedStart)) {
                localDateError = "Stop date cannot be before start date."
                return@Button
              }
              parsedEnd
            } else {
              null
            }
          onSave(
            existing?.id,
            name,
            dose,
            regimen,
            if (regimen == RegimenType.CYCLIC) activeDaysText.toIntOrNull() else null,
            if (regimen == RegimenType.CYCLIC) gapDaysText.toIntOrNull() else null,
            parsedStart,
            resolvedEndDate,
            if (existing != null) changeReason else null,
            isActive,
          )
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("treatment_save_button"),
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
fun SideEffectDialog(
  treatmentName: String,
  todayDate: LocalDate,
  validationError: String?,
  onSave: (type: SideEffectType, severity: Int, date: LocalDate, note: String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedType by rememberSaveable { mutableStateOf(SideEffectType.NAUSEA) }
  var severity by rememberSaveable { mutableIntStateOf(3) }
  var dateText by rememberSaveable { mutableStateOf(todayDate.toString()) }
  var note by rememberSaveable { mutableStateOf("") }
  var localDateError by rememberSaveable { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("side_effect_dialog"),
    title = {
      Text(
        text = "Log Side Effect · $treatmentName",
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
            localDateError = null
          },
          label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("side_effect_date_input"),
        )
        Text(
          text = "Side effect (8 options)",
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SideEffectType.entries.forEach { type ->
            EndoLogChip(
              label = sideEffectLabel(type),
              selected = selectedType == type,
              onClick = { selectedType = type },
              tag = "side_effect_type_${type.name.lowercase()}",
            )
          }
        }
        Text(
          text = "Severity (1 mild – 5 severe)",
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          (1..5).forEach { level ->
            EndoLogChip(
              label = level.toString(),
              selected = severity == level,
              onClick = { severity = level },
              tag = "side_effect_severity_$level",
            )
          }
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(stringResource(R.string.label_note_optional)) },
          minLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("side_effect_note_input"),
        )
        val combinedError = localDateError ?: validationError
        if (!combinedError.isNullOrBlank()) {
          Text(
            text = combinedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("side_effect_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
          if (parsedDate == null) {
            localDateError = "Enter a valid date in YYYY-MM-DD format."
            return@Button
          }
          if (parsedDate.isAfter(todayDate)) {
            localDateError = "Date cannot be in the future."
            return@Button
          }
          onSave(selectedType, severity, parsedDate, note.ifBlank { null })
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("side_effect_save_button"),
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
fun RescueMedicationDialog(
  todayDate: LocalDate,
  validationError: String?,
  onSave: (
    drugName: String,
    doseText: String,
    takenDate: LocalDate,
    timing: MedicationTiming,
    reliefScore: Int?,
    scheduleReminder: Boolean,
    delayMinutes: Long,
    notificationPermissionGranted: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var drugName by rememberSaveable { mutableStateOf("") }
  var doseText by rememberSaveable { mutableStateOf("") }
  var dateText by rememberSaveable { mutableStateOf(todayDate.toString()) }
  var timing by rememberSaveable { mutableStateOf(MedicationTiming.BEFORE_PEAK) }
  var logReliefNow by rememberSaveable { mutableStateOf(false) }
  var reliefScore by rememberSaveable { mutableIntStateOf(5) }
  var wantsReminder by rememberSaveable { mutableStateOf(false) }
  var delayMinutes by rememberSaveable { mutableStateOf(90L) }
  var showNotificationRationale by rememberSaveable { mutableStateOf(false) }
  var localError by rememberSaveable { mutableStateOf<String?>(null) }

  val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
  val isBackDated = parsedDate != null && parsedDate.isBefore(todayDate)

  fun hasPostNotificationsPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      val saveDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() ?: todayDate
      onSave(
        drugName,
        doseText,
        saveDate,
        timing,
        if (logReliefNow) reliefScore else null,
        saveDate == todayDate,
        delayMinutes,
        granted,
      )
    }

  if (showNotificationRationale) {
    AlertDialog(
      onDismissRequest = { showNotificationRationale = false },
      modifier = Modifier.testTag("notification_rationale_dialog"),
      title = {
        Text(
          text = stringResource(R.string.med_reminder_rationale_title),
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.med_reminder_rationale_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showNotificationRationale = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              val saveDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() ?: todayDate
              onSave(
                drugName,
                doseText,
                saveDate,
                timing,
                if (logReliefNow) reliefScore else null,
                saveDate == todayDate,
                delayMinutes,
                true,
              )
            }
          },
          shape = EndoLogButtonShape,
          modifier =
            Modifier
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("notification_rationale_allow_button"),
        ) {
          Text(stringResource(R.string.med_reminder_allow))
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showNotificationRationale = false
            val saveDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() ?: todayDate
            onSave(
              drugName,
              doseText,
              saveDate,
              timing,
              if (logReliefNow) reliefScore else null,
              false,
              delayMinutes,
              false,
            )
          },
          modifier =
            Modifier
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("notification_rationale_skip_button"),
        ) {
          Text(stringResource(R.string.med_reminder_skip))
        }
      },
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("rescue_med_dialog"),
    title = {
      Text(
        text = stringResource(R.string.med_dialog_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = drugName,
          onValueChange = {
            drugName = it
            localError = null
          },
          label = { Text(stringResource(R.string.med_input_drug)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("med_drug_input"),
        )
        OutlinedTextField(
          value = doseText,
          onValueChange = {
            doseText = it
            localError = null
          },
          label = { Text(stringResource(R.string.med_input_dose)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("med_dose_input"),
        )
        OutlinedTextField(
          value = dateText,
          onValueChange = {
            dateText = it
            localError = null
            val nextParsed = runCatching { LocalDate.parse(it.trim()) }.getOrNull()
            if (nextParsed != null && nextParsed.isBefore(todayDate)) {
              wantsReminder = false
            }
          },
          label = { Text(stringResource(R.string.label_date_yyyy_mm_dd)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("med_date_input"),
        )
        Text(
          text = stringResource(R.string.med_input_timing),
          style = MaterialTheme.typography.titleSmall,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          EndoLogChip(
            label = "Before peak",
            selected = timing == MedicationTiming.BEFORE_PEAK,
            onClick = { timing = MedicationTiming.BEFORE_PEAK },
            tag = "med_timing_before_peak",
            modifier = Modifier.weight(1f),
          )
          EndoLogChip(
            label = "After peak",
            selected = timing == MedicationTiming.AFTER_PEAK,
            onClick = { timing = MedicationTiming.AFTER_PEAK },
            tag = "med_timing_after_peak",
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.med_log_relief_now),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = logReliefNow,
            onCheckedChange = { logReliefNow = it },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("med_relief_now_switch"),
          )
        }
        if (logReliefNow) {
          EndoLogScaleSelector(
            title = "Relief (0 none – 10 full)",
            selectedValue = reliefScore,
            onSelect = { reliefScore = it },
            tagPrefix = "med_initial_relief",
            lowLabel = "0 None",
            highLabel = "10 Full relief",
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.med_reminder_toggle_title),
              style = MaterialTheme.typography.bodyMedium,
            )
            Text(
              text =
                if (isBackDated) {
                  "Reminders only apply to Today's doses."
                } else {
                  stringResource(R.string.med_reminder_toggle_helper)
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = wantsReminder && !isBackDated,
            enabled = !isBackDated,
            onCheckedChange = { wantsReminder = it },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("med_reminder_switch"),
          )
        }
        if (wantsReminder && !isBackDated) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(60L to "1 hour", 90L to "1.5 hours", 120L to "2 hours").forEach { (mins, label) ->
              EndoLogChip(
                label = label,
                selected = delayMinutes == mins,
                onClick = { delayMinutes = mins },
                tag = "med_reminder_delay_$mins",
              )
            }
          }
        }
        val combinedError = localError ?: validationError
        if (!combinedError.isNullOrBlank()) {
          Text(
            text = combinedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("med_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (drugName.trim().isEmpty()) {
            localError = "Please enter a medication name."
            return@Button
          }
          if (doseText.trim().isEmpty()) {
            localError = "Please enter the dose taken."
            return@Button
          }
          val saveDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
          if (saveDate == null) {
            localError = "Enter a valid date in YYYY-MM-DD format."
            return@Button
          }
          if (saveDate.isAfter(todayDate)) {
            localError = "Date cannot be in the future."
            return@Button
          }
          val allowReminder = wantsReminder && saveDate == todayDate
          if (allowReminder && !hasPostNotificationsPermission()) {
            showNotificationRationale = true
          } else {
            onSave(
              drugName,
              doseText,
              saveDate,
              timing,
              if (logReliefNow) reliefScore else null,
              allowReminder,
              delayMinutes,
              hasPostNotificationsPermission(),
            )
          }
        },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("med_save_button"),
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

@Composable
fun LogReliefLaterDialog(
  doseTitle: String,
  validationError: String?,
  onSave: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var reliefScore by rememberSaveable { mutableIntStateOf(6) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("log_relief_later_dialog"),
    title = {
      Text(
        text = "Log Relief · $doseTitle",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        EndoLogScaleSelector(
          title = "How much relief did this dose give?",
          selectedValue = reliefScore,
          onSelect = { reliefScore = it },
          tagPrefix = "med_later_relief",
          lowLabel = "0 None",
          highLabel = "10 Full relief",
        )
        if (!validationError.isNullOrBlank()) {
          Text(
            text = validationError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(reliefScore) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("med_later_relief_save_button"),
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

fun regimenLabel(regimen: RegimenType): String =
  when (regimen) {
    RegimenType.CONTINUOUS -> "Continuous"
    RegimenType.CYCLIC -> "Cyclic"
    RegimenType.PRN -> "PRN (as needed)"
  }

fun sideEffectLabel(type: SideEffectType): String =
  when (type) {
    SideEffectType.NAUSEA -> "Nausea"
    SideEffectType.HEADACHE -> "Headache"
    SideEffectType.MOOD_CHANGE -> "Mood change"
    SideEffectType.BLEEDING_SPOTTING -> "Bleeding / spotting"
    SideEffectType.WEIGHT_CHANGE -> "Weight change"
    SideEffectType.HOT_FLUSHES -> "Hot flushes"
    SideEffectType.FATIGUE -> "Fatigue"
    SideEffectType.LOCAL_IRRITATION -> "Local irritation"
  }
