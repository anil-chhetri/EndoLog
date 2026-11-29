package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogFlareToggleRow
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogSpacing

@Composable
private fun AdaptiveScreenContainer(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
    ) {
      content()
    }
  }
}

@Composable
fun HomePlaceholderScreen(
  isFlareModeEnabled: Boolean,
  onToggleFlareMode: (Boolean) -> Unit,
  onOpenCheckIn: () -> Unit,
  onOpenExportPrep: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("home_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "home_status") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.m0_scaffolding_badge))
          Text(
            text = stringResource(R.string.home_last_logged_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "home_today_card") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.home_today_card_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.home_today_card_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogPrimaryButton(
            text = stringResource(R.string.home_action_open_checkin),
            onClick = onOpenCheckIn,
            tag = "home_open_checkin_button",
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.home_action_export_prep),
            onClick = onOpenExportPrep,
            tag = "home_open_export_button",
          )
        }
      }

      item(key = "home_top_question") {
        EndoLogCard(highlighted = true) {
          Text(
            text = stringResource(R.string.home_top_question_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text = stringResource(R.string.home_top_question_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text = stringResource(R.string.home_top_question_helper),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "home_flare_toggle") {
        EndoLogFlareToggleRow(
          checked = isFlareModeEnabled,
          onCheckedChange = onToggleFlareMode,
          tag = "home_flare_mode_switch",
        )
      }

      item(key = "home_scaffolding_notice") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.m0_scaffolding_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun CheckInPlaceholderScreen(
  onBackHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("checkin_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "checkin_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.m0_scaffolding_badge))
          Text(
            text = stringResource(R.string.checkin_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.checkin_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "checkin_tier1a") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.checkin_card_tier1a_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.checkin_card_tier1a_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "checkin_tier1b") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.checkin_card_tier1b_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.checkin_card_tier1b_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "checkin_tier2") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.checkin_card_tier2_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.checkin_card_tier2_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "checkin_action") {
        EndoLogSecondaryButton(
          text = stringResource(R.string.checkin_action_back_home),
          onClick = onBackHome,
          tag = "checkin_back_home_button",
        )
      }
    }
  }
}

@Composable
fun TimelinePlaceholderScreen(
  onOpenExportPrep: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("timeline_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "timeline_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.m0_scaffolding_badge))
          Text(
            text = stringResource(R.string.timeline_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.timeline_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "timeline_empty") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.timeline_empty_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.timeline_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.timeline_action_export_prep),
            onClick = onOpenExportPrep,
            tag = "timeline_open_export_button",
          )
        }
      }
    }
  }
}

@Composable
fun InsightsPlaceholderScreen(
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("insights_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "insights_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.m0_scaffolding_badge))
          Text(
            text = stringResource(R.string.insights_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.insights_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "insights_baseline") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.insights_baseline_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.insights_baseline_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(R.string.insights_baseline_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "insights_signals") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.insights_signals_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.insights_signals_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun ExportPlaceholderScreen(
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("export_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "export_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.m0_scaffolding_badge))
          Text(
            text = stringResource(R.string.export_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.export_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "export_toggles") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.export_toggles_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.export_toggles_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "export_outputs") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.export_outputs_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.export_outputs_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "export_done") {
        EndoLogPrimaryButton(
          text = stringResource(R.string.export_action_done),
          onClick = onNavigateBack,
          tag = "export_close_button",
        )
      }
    }
  }
}

@Composable
fun SettingsPlaceholderScreen(
  isFlareModeEnabled: Boolean,
  emergencyGuidanceConfig: EmergencyGuidanceConfig,
  onToggleFlareMode: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("settings_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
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

      item(key = "settings_privacy") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.settings_privacy_title),
            style = MaterialTheme.typography.titleMedium,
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
          Text(
            text = stringResource(R.string.settings_emergency_title),
            style = MaterialTheme.typography.titleMedium,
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

@Preview(showBackground = true, name = "Home - Light")
@Composable
private fun HomePlaceholderLightPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      HomePlaceholderScreen(
        isFlareModeEnabled = false,
        onToggleFlareMode = {},
        onOpenCheckIn = {},
        onOpenExportPrep = {},
      )
    }
  }
}

@Preview(showBackground = true, name = "Home - Flare Mode")
@Composable
private fun HomePlaceholderFlarePreview() {
  EndoLogTheme(flareMode = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      HomePlaceholderScreen(
        isFlareModeEnabled = true,
        onToggleFlareMode = {},
        onOpenCheckIn = {},
        onOpenExportPrep = {},
      )
    }
  }
}

@Preview(showBackground = true, fontScale = 1.3f, name = "Home - 1.3x Font")
@Composable
private fun HomePlaceholderFontScalePreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      HomePlaceholderScreen(
        isFlareModeEnabled = false,
        onToggleFlareMode = {},
        onOpenCheckIn = {},
        onOpenExportPrep = {},
      )
    }
  }
}
