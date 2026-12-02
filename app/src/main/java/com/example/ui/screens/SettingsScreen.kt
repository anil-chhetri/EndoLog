package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.state.VisibilityState
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogChip
import com.example.ui.components.EndoLogFlareToggleRow
import com.example.ui.components.EndoLogIconBadge
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogSectionHeader
import com.example.ui.theme.LocalEndoLogSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  isFlareModeEnabled: Boolean,
  isBiometricLockEnabled: Boolean,
  lockMessage: String?,
  profile: Profile?,
  visibilityState: VisibilityState?,
  emergencyGuidanceConfig: EmergencyGuidanceConfig,
  onToggleFlareMode: (Boolean) -> Unit,
  onToggleBiometricLock: (Boolean) -> Unit,
  onUpdateFertilityStatus: (FertilityStatus) -> Unit,
  onOpenHelp: () -> Unit,
  onOpenOnboarding: () -> Unit,
  onOpenDataBackup: () -> Unit,
  onOpenDbDiagnostics: () -> Unit,
  showTrackerNotificationDetails: Boolean = true,
  onToggleShowTrackerNotificationDetails: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).testTag("settings_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "settings_help_guide") {
        EndoLogCard(isHero = true) {
          EndoLogSectionHeader(
            title = stringResource(R.string.settings_help_title),
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
          )
          Text(
            text = stringResource(R.string.settings_help_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.settings_help_button),
            onClick = onOpenHelp,
            tag = "settings_help_button",
          )
        }
      }

      item(key = "settings_appearance_label") {
        Text(
          text = stringResource(R.string.settings_appearance_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      item(key = "settings_flare_toggle") {
        EndoLogFlareToggleRow(
          checked = isFlareModeEnabled,
          onCheckedChange = onToggleFlareMode,
          tag = "settings_flare_mode_switch",
        )
      }

      item(key = "settings_security_lock") {
        EndoLogCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            EndoLogIconBadge(icon = Icons.Outlined.Lock)
            androidx.compose.foundation.layout.Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = stringResource(R.string.settings_biometric_lock_title),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = stringResource(R.string.settings_biometric_lock_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = isBiometricLockEnabled,
              onCheckedChange = onToggleBiometricLock,
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("settings_biometric_lock_switch"),
            )
          }
          if (!lockMessage.isNullOrBlank()) {
            Text(
              text = lockMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("settings_lock_message"),
            )
          }
        }
      }

      item(key = "settings_tracker_notification_privacy") {
        EndoLogCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            EndoLogIconBadge(icon = Icons.Outlined.NotificationsActive)
            androidx.compose.foundation.layout.Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = stringResource(R.string.settings_tracker_notif_details_title),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = stringResource(R.string.settings_tracker_notif_details_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = showTrackerNotificationDetails,
              onCheckedChange = onToggleShowTrackerNotificationDetails,
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("settings_tracker_notif_details_switch"),
            )
          }
        }
      }

      item(key = "settings_profile_state") {
        EndoLogCard {
          EndoLogSectionHeader(
            title = stringResource(R.string.settings_profile_title),
            icon = Icons.Outlined.Tune,
          )
          Text(
            text =
              if (profile != null) {
                "State: ${presetTitle(profile.onboardingStatePreset)}\nFertility: ${fertilityStatusLabel(profile.fertilityStatus)}"
              } else {
                "Profile not configured yet."
              },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          visibilityState?.notApplicableReason?.let { reason ->
            Text(
              text = reason,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (profile != null) {
            Text(
              text = stringResource(R.string.settings_fertility_quick_label),
              style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FertilityStatus.entries.forEach { status ->
                EndoLogChip(
                  label = fertilityStatusLabel(status),
                  selected = profile.fertilityStatus == status,
                  onClick = { onUpdateFertilityStatus(status) },
                  tag = "settings_fertility_${status.name.lowercase()}",
                )
              }
            }
          }
          EndoLogSecondaryButton(
            text = stringResource(R.string.settings_edit_profile_button),
            onClick = onOpenOnboarding,
            tag = "settings_edit_profile_button",
          )
        }
      }

      item(key = "settings_data_controls") {
        EndoLogCard {
          EndoLogSectionHeader(
            title = stringResource(R.string.settings_data_controls_title),
            icon = Icons.Outlined.Storage,
          )
          Text(
            text = stringResource(R.string.settings_data_controls_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.settings_open_data_backup_button),
            onClick = onOpenDataBackup,
            tag = "settings_open_data_backup_button",
          )
          if (BuildConfig.DEBUG) {
            EndoLogSecondaryButton(
              text = stringResource(R.string.settings_open_db_diag_button),
              onClick = onOpenDbDiagnostics,
              tag = "settings_open_db_diag_button",
            )
          }
        }
      }

      item(key = "settings_privacy") {
        EndoLogCard {
          EndoLogSectionHeader(
            title = stringResource(R.string.settings_privacy_title),
            icon = Icons.Outlined.Shield,
          )
          Text(
            text = stringResource(R.string.settings_privacy_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "settings_emergency") {
        EndoLogCard {
          EndoLogSectionHeader(
            title = stringResource(R.string.settings_emergency_title),
            icon = Icons.Outlined.MedicalServices,
          )
          Text(
            text =
              stringResource(
                R.string.settings_emergency_format,
                emergencyGuidanceConfig.regionCode,
                emergencyGuidanceConfig.urgentAdviceNumber,
                emergencyGuidanceConfig.emergencyNumber,
              ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "settings_version") {
        Text(
          text = stringResource(R.string.settings_version_label, BuildConfig.VERSION_NAME),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
    }
  }
}
