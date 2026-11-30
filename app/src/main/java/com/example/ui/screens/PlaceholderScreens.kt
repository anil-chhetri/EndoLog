package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.theme.LocalEndoLogSpacing

@Composable
fun AdaptiveScreenContainer(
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
          EndoLogStatusPill(text = stringResource(R.string.m1_build_badge))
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
          EndoLogStatusPill(text = stringResource(R.string.m1_build_badge))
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
          EndoLogStatusPill(text = stringResource(R.string.m1_build_badge))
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
