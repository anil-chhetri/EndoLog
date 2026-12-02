package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.endolog.core.domain.model.TrackerDayEntry
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerStatus
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.EndoLogChipShape
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogColors
import com.example.ui.theme.LocalEndoLogSpacing
import com.example.ui.theme.TabularNumberStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val TRACKER_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

@Composable
fun TrackerSectionCard(
  entries: List<TrackerDayEntry>,
  tagPrefix: String,
  subtitle: String,
  onTapMarkTaken: (String) -> Unit,
  onSelectStatus: (String, TrackerStatus) -> Unit,
  modifier: Modifier = Modifier,
  emptyMessage: String = stringResource(R.string.tracker_empty_home),
  canCreateOrManage: Boolean = false,
  totalTrackersCount: Int = entries.size,
  hasNotificationPermission: Boolean = true,
  canScheduleExactAlarms: Boolean = true,
  scheduleNoticeMessage: String? = null,
  onAddTrackerClick: () -> Unit = {},
  onManageTrackersClick: () -> Unit = {},
  onEditTrackerClick: (TrackerItem) -> Unit = {},
  onRequestNotificationPermission: () -> Unit = {},
  onRequestExactAlarmPermission: () -> Unit = {},
) {
  val extendedColors = LocalEndoLogColors.current
  val takenCount = entries.count { it.status == TrackerStatus.TAKEN }
  val badgeText =
    if (entries.isNotEmpty()) {
      stringResource(R.string.tracker_count_taken_format, takenCount, entries.size)
    } else {
      null
    }

  EndoLogCard(modifier = modifier.testTag("${tagPrefix}_tracker_card")) {
    EndoLogSectionHeader(
      title = stringResource(R.string.tracker_section_title),
      subtitle = subtitle,
      icon = Icons.Outlined.EventRepeat,
      badgeText = badgeText,
    )

    if (canCreateOrManage) {
      val hasActiveReminders =
        entries.any { it.tracker.isActive && it.tracker.reminderEnabled } || totalTrackersCount > 0
      if (hasActiveReminders && !hasNotificationPermission) {
        TrackerPermissionBanner(
          message = stringResource(R.string.tracker_perm_notif_missing),
          actionLabel = stringResource(R.string.tracker_perm_notif_action),
          onAction = onRequestNotificationPermission,
          tag = "${tagPrefix}_tracker_notif_perm_button",
        )
      } else if (hasActiveReminders && !canScheduleExactAlarms) {
        TrackerPermissionBanner(
          message = stringResource(R.string.tracker_perm_exact_missing),
          actionLabel = stringResource(R.string.tracker_perm_exact_action),
          onAction = onRequestExactAlarmPermission,
          tag = "${tagPrefix}_tracker_exact_perm_button",
        )
      }
    }

    if (!scheduleNoticeMessage.isNullOrBlank()) {
      Text(
        text = scheduleNoticeMessage,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("${tagPrefix}_tracker_notice"),
      )
    }

    if (entries.isEmpty()) {
      Text(
        text = emptyMessage,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("${tagPrefix}_tracker_empty_text"),
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEachIndexed { index, entry ->
          TrackerDayRow(
            entry = entry,
            tagPrefix = tagPrefix,
            showEditButton = canCreateOrManage,
            onTapMarkTaken = { onTapMarkTaken(entry.tracker.id) },
            onSelectStatus = { status -> onSelectStatus(entry.tracker.id, status) },
            onEditClick = { onEditTrackerClick(entry.tracker) },
          )
          if (index < entries.lastIndex) {
            HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.65f))
          }
        }
      }
    }

    if (canCreateOrManage) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EndoLogSecondaryButton(
          text = stringResource(R.string.tracker_add_button),
          onClick = onAddTrackerClick,
          tag = "${tagPrefix}_add_tracker_button",
          modifier = Modifier.weight(1f),
        )
        if (totalTrackersCount > 0) {
          EndoLogSecondaryButton(
            text = stringResource(R.string.tracker_manage_button, totalTrackersCount),
            onClick = onManageTrackersClick,
            tag = "${tagPrefix}_manage_trackers_button",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun TrackerPermissionBanner(
  message: String,
  actionLabel: String,
  onAction: () -> Unit,
  tag: String,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.secondaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.weight(1f),
        )
      }
      OutlinedButton(
        onClick = onAction,
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag(tag),
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
fun TrackerDayRow(
  entry: TrackerDayEntry,
  tagPrefix: String,
  showEditButton: Boolean,
  onTapMarkTaken: () -> Unit,
  onSelectStatus: (TrackerStatus) -> Unit,
  onEditClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tracker = entry.tracker
  val timeText = tracker.scheduledTime.format(TRACKER_TIME_FORMATTER)
  val daysSummary = formatTrackerDaysSummary(tracker.daysOfWeek)
  val tapCd = stringResource(R.string.tracker_tap_to_mark_taken_cd, tracker.title)
  var dropdownExpanded by rememberSaveable(tracker.id, entry.date.toString()) { mutableStateOf(false) }

  val statusLabel = trackerStatusLabel(entry.status)
  val statusContainerColor =
    when (entry.status) {
      TrackerStatus.TAKEN -> MaterialTheme.colorScheme.primaryContainer
      TrackerStatus.NOT_TAKEN -> MaterialTheme.colorScheme.secondaryContainer
      TrackerStatus.BLANK -> MaterialTheme.colorScheme.surfaceVariant
    }
  val statusContentColor =
    when (entry.status) {
      TrackerStatus.TAKEN -> MaterialTheme.colorScheme.onPrimaryContainer
      TrackerStatus.NOT_TAKEN -> MaterialTheme.colorScheme.onSecondaryContainer
      TrackerStatus.BLANK -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val statusBorderColor =
    when (entry.status) {
      TrackerStatus.TAKEN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
      TrackerStatus.NOT_TAKEN -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
      TrackerStatus.BLANK -> MaterialTheme.colorScheme.outline
    }
  val leadingIcon =
    when (entry.status) {
      TrackerStatus.TAKEN -> Icons.Outlined.CheckCircle
      TrackerStatus.NOT_TAKEN -> Icons.Outlined.RemoveCircleOutline
      TrackerStatus.BLANK -> Icons.Outlined.RadioButtonUnchecked
    }
  val leadingTint =
    when (entry.status) {
      TrackerStatus.TAKEN -> MaterialTheme.colorScheme.primary
      TrackerStatus.NOT_TAKEN -> MaterialTheme.colorScheme.secondary
      TrackerStatus.BLANK -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 56.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier =
        Modifier
          .weight(1f)
          .defaultMinSize(minHeight = 48.dp)
          .clip(MaterialTheme.shapes.small)
          .clickable(onClick = onTapMarkTaken)
          .semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = "$tapCd. Current status: $statusLabel"
          }
          .testTag("${tagPrefix}_tracker_row_${tracker.id}")
          .padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = leadingTint,
        modifier = Modifier.size(22.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = tracker.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = timeText,
            style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "· $daysSummary",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (showEditButton) {
      IconButton(
        onClick = onEditClick,
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .testTag("${tagPrefix}_tracker_edit_${tracker.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Edit,
          contentDescription = stringResource(R.string.tracker_edit_cd, tracker.title),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Box {
      val menuCd = stringResource(R.string.tracker_status_menu_cd, tracker.title)
      Surface(
        onClick = { dropdownExpanded = true },
        shape = EndoLogChipShape,
        color = statusContainerColor,
        contentColor = statusContentColor,
        border = BorderStroke(1.dp, statusBorderColor),
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .semantics {
              contentDescription = "$menuCd: $statusLabel"
            }
            .testTag("${tagPrefix}_tracker_dropdown_${tracker.id}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Icon(
            imageVector = Icons.Outlined.ArrowDropDown,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      DropdownMenu(
        expanded = dropdownExpanded,
        onDismissRequest = { dropdownExpanded = false },
      ) {
        listOf(TrackerStatus.TAKEN, TrackerStatus.NOT_TAKEN, TrackerStatus.BLANK).forEach { statusOption ->
          DropdownMenuItem(
            text = {
              Text(
                text = trackerStatusLabel(statusOption),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight =
                  if (statusOption == entry.status) FontWeight.Bold else FontWeight.Normal,
              )
            },
            onClick = {
              dropdownExpanded = false
              onSelectStatus(statusOption)
            },
            modifier =
              Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("${tagPrefix}_tracker_option_${statusOption.name.lowercase()}_${tracker.id}"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackerEditorDialog(
  initialTracker: TrackerItem?,
  defaultShowDetailsGlobally: Boolean,
  validationError: String?,
  onSave: (
    existingId: String?,
    title: String,
    scheduledTime: LocalTime,
    daysOfWeek: Set<DayOfWeek>,
    reminderEnabled: Boolean,
    showDetailsInNotification: Boolean,
    isActive: Boolean,
  ) -> Unit,
  onDelete: ((String) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  var title by rememberSaveable(initialTracker?.id) {
    mutableStateOf(initialTracker?.title.orEmpty())
  }
  var hour by rememberSaveable(initialTracker?.id) {
    mutableStateOf(initialTracker?.scheduledTime?.hour ?: 20)
  }
  var minute by rememberSaveable(initialTracker?.id) {
    mutableStateOf(initialTracker?.scheduledTime?.minute ?: 0)
  }
  var selectedDays by rememberSaveable(initialTracker?.id) {
    mutableStateOf(
      (initialTracker?.daysOfWeek ?: DayOfWeek.entries.toSet()).map { it.name }.toSet(),
    )
  }
  var reminderEnabled by rememberSaveable(initialTracker?.id) {
    mutableStateOf(initialTracker?.reminderEnabled ?: true)
  }
  var showDetails by rememberSaveable(initialTracker?.id) {
    mutableStateOf(initialTracker?.showDetailsInNotification ?: defaultShowDetailsGlobally)
  }

  val currentTime = remember(hour, minute) { LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)) }
  val daysSet =
    remember(selectedDays) {
      selectedDays.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }.toSet()
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.widthIn(min = 280.dp, max = 520.dp).padding(horizontal = 24.dp, vertical = 16.dp),
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text =
          stringResource(
            if (initialTracker == null) R.string.tracker_editor_add_title
            else R.string.tracker_editor_edit_title,
          ),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= TrackerItem.MAX_TITLE_LENGTH) title = it },
          label = { Text(stringResource(R.string.tracker_editor_name_label)) },
          placeholder = { Text(stringResource(R.string.tracker_editor_name_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("tracker_editor_title_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.tracker_editor_time_label),
            style = MaterialTheme.typography.titleSmall,
          )
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = currentTime.format(TRACKER_TIME_FORMATTER),
                    style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("tracker_editor_time_display"),
                  )
                }
                OutlinedButton(
                  onClick = { hour = (hour + 12) % 24 },
                  shape = EndoLogButtonShape,
                  modifier =
                    Modifier
                      .defaultMinSize(minHeight = 48.dp)
                      .minimumInteractiveComponentSize()
                      .testTag("tracker_editor_ampm_button"),
                ) {
                  Text(if (hour < 12) "AM → PM" else "PM → AM")
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                TimeStepButton(
                  label = "-1h",
                  tag = "tracker_editor_hour_minus",
                  onClick = { hour = (hour + 23) % 24 },
                )
                TimeStepButton(
                  label = "+1h",
                  tag = "tracker_editor_hour_plus",
                  onClick = { hour = (hour + 1) % 24 },
                )
                TimeStepButton(
                  label = "-15m",
                  tag = "tracker_editor_min_minus15",
                  onClick = {
                    val total = (hour * 60 + minute - 15 + 1440) % 1440
                    hour = total / 60
                    minute = total % 60
                  },
                )
                TimeStepButton(
                  label = "+15m",
                  tag = "tracker_editor_min_plus15",
                  onClick = {
                    val total = (hour * 60 + minute + 15) % 1440
                    hour = total / 60
                    minute = total % 60
                  },
                )
                TimeStepButton(
                  label = "-1m",
                  tag = "tracker_editor_min_minus1",
                  onClick = {
                    val total = (hour * 60 + minute - 1 + 1440) % 1440
                    hour = total / 60
                    minute = total % 60
                  },
                )
                TimeStepButton(
                  label = "+1m",
                  tag = "tracker_editor_min_plus1",
                  onClick = {
                    val total = (hour * 60 + minute + 1) % 1440
                    hour = total / 60
                    minute = total % 60
                  },
                )
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(
                  LocalTime.of(8, 0),
                  LocalTime.of(12, 0),
                  LocalTime.of(20, 0),
                  LocalTime.of(22, 0),
                ).forEach { preset ->
                  val isSelected = currentTime == preset
                  EndoLogChip(
                    label = preset.format(TRACKER_TIME_FORMATTER),
                    selected = isSelected,
                    onClick = {
                      hour = preset.hour
                      minute = preset.minute
                    },
                    tag = "tracker_editor_preset_${preset.hour}_${preset.minute}",
                  )
                }
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.tracker_editor_days_label),
              style = MaterialTheme.typography.titleSmall,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = { selectedDays = DayOfWeek.entries.map { it.name }.toSet() },
              modifier =
                Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("tracker_editor_select_all_days"),
            ) {
              Text(
                text = stringResource(R.string.tracker_editor_days_daily_shortcut),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DayOfWeek.entries.forEach { day ->
              val isSelected = day.name in selectedDays
              EndoLogChip(
                label = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                selected = isSelected,
                onClick = {
                  selectedDays =
                    if (isSelected) selectedDays - day.name else selectedDays + day.name
                },
                tag = "tracker_editor_day_${day.name.lowercase()}",
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.tracker_editor_reminder_toggle),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = reminderEnabled,
            onCheckedChange = { reminderEnabled = it },
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .testTag("tracker_editor_reminder_switch"),
          )
        }

        if (reminderEnabled) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.tracker_editor_details_toggle),
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = stringResource(R.string.tracker_editor_details_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = showDetails,
              onCheckedChange = { showDetails = it },
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("tracker_editor_details_switch"),
            )
          }
        }

        if (!validationError.isNullOrBlank()) {
          Text(
            text = validationError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("tracker_editor_error"),
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onSave(
            initialTracker?.id,
            title,
            currentTime,
            daysSet,
            reminderEnabled,
            showDetails,
            initialTracker?.isActive ?: true,
          )
        },
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tracker_editor_save_button"),
      ) {
        Text(stringResource(R.string.tracker_editor_save_button))
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (initialTracker != null && onDelete != null) {
          TextButton(
            onClick = { onDelete(initialTracker.id) },
            modifier =
              Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("tracker_editor_delete_button"),
          ) {
            Text(
              text = stringResource(R.string.tracker_editor_delete_button),
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
        TextButton(
          onClick = onDismiss,
          modifier =
            Modifier
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("tracker_editor_cancel_button"),
        ) {
          Text(stringResource(R.string.dialog_cancel))
        }
      }
    },
  )
}

@Composable
private fun TimeStepButton(
  label: String,
  tag: String,
  onClick: () -> Unit,
) {
  OutlinedButton(
    onClick = onClick,
    shape = EndoLogButtonShape,
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    modifier =
      Modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .testTag(tag),
  ) {
    Text(
      text = label,
      style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
    )
  }
}

@Composable
fun ManageTrackersDialog(
  trackers: List<TrackerItem>,
  onAddNew: () -> Unit,
  onEditTracker: (TrackerItem) -> Unit,
  onToggleActive: (trackerId: String, active: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.widthIn(min = 280.dp, max = 520.dp).padding(horizontal = 24.dp, vertical = 16.dp),
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text = stringResource(R.string.tracker_manage_dialog_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (trackers.isEmpty()) {
          Text(
            text = stringResource(R.string.tracker_empty_home),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          trackers.forEach { tracker ->
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = tracker.title,
                      style = MaterialTheme.typography.titleSmall,
                    )
                    if (!tracker.isActive) {
                      EndoLogStatusPill(
                        text = stringResource(R.string.tracker_manage_paused_badge),
                      )
                    }
                  }
                  Text(
                    text = "${tracker.scheduledTime.format(TRACKER_TIME_FORMATTER)} · ${formatTrackerDaysSummary(tracker.daysOfWeek)}",
                    style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onEditTracker(tracker) },
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("tracker_manage_edit_${tracker.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.tracker_edit_cd, tracker.title),
                  )
                }
                Switch(
                  checked = tracker.isActive,
                  onCheckedChange = { active -> onToggleActive(tracker.id, active) },
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("tracker_manage_active_${tracker.id}"),
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onAddNew,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tracker_manage_add_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.tracker_add_button))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tracker_manage_done_button"),
      ) {
        Text(stringResource(R.string.tracker_manage_close))
      }
    },
  )
}

@Composable
fun trackerStatusLabel(status: TrackerStatus): String =
  when (status) {
    TrackerStatus.TAKEN -> stringResource(R.string.tracker_status_taken)
    TrackerStatus.NOT_TAKEN -> stringResource(R.string.tracker_status_not_taken)
    TrackerStatus.BLANK -> stringResource(R.string.tracker_status_blank)
  }

@Composable
fun formatTrackerDaysSummary(days: Set<DayOfWeek>): String {
  if (days.size == DayOfWeek.entries.size) {
    return stringResource(R.string.tracker_daily_label)
  }
  return DayOfWeek.entries
    .filter { it in days }
    .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}

@Preview(showBackground = true, name = "Trackers - Light")
@Composable
private fun TrackerSectionLightPreview() {
  val now = LocalDateTime.of(2026, 11, 30, 8, 0)
  val today = LocalDate.of(2026, 11, 30)
  val entries =
    listOf(
      TrackerDayEntry(
        tracker =
          TrackerItem(
            id = "t1",
            title = "Vitamin B",
            scheduledTime = LocalTime.of(20, 0),
            createdAt = now,
            updatedAt = now,
          ),
        date = today,
        status = TrackerStatus.NOT_TAKEN,
        hasSavedLog = false,
      ),
      TrackerDayEntry(
        tracker =
          TrackerItem(
            id = "t2",
            title = "Magnesium",
            scheduledTime = LocalTime.of(9, 0),
            createdAt = now,
            updatedAt = now,
          ),
        date = today,
        status = TrackerStatus.TAKEN,
        hasSavedLog = true,
      ),
    )
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Column(modifier = Modifier.padding(16.dp)) {
        TrackerSectionCard(
          entries = entries,
          tagPrefix = "preview",
          subtitle = "Tap a row to mark Taken, or open the menu to switch states.",
          canCreateOrManage = true,
          onTapMarkTaken = {},
          onSelectStatus = { _, _ -> },
        )
      }
    }
  }
}

@Preview(showBackground = true, fontScale = 1.3f, name = "Trackers - Flare 1.3x")
@Composable
private fun TrackerSectionFlareLargeFontPreview() {
  val now = LocalDateTime.of(2026, 11, 30, 8, 0)
  val today = LocalDate.of(2026, 11, 30)
  val entries =
    listOf(
      TrackerDayEntry(
        tracker =
          TrackerItem(
            id = "t1",
            title = "Vitamin B",
            scheduledTime = LocalTime.of(20, 0),
            createdAt = now,
            updatedAt = now,
          ),
        date = today,
        status = TrackerStatus.BLANK,
        hasSavedLog = false,
      ),
    )
  EndoLogTheme(flareMode = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Column(modifier = Modifier.padding(16.dp)) {
        TrackerSectionCard(
          entries = entries,
          tagPrefix = "preview_flare",
          subtitle = "Scheduled items for this date.",
          canCreateOrManage = false,
          onTapMarkTaken = {},
          onSelectStatus = { _, _ -> },
        )
      }
    }
  }
}
