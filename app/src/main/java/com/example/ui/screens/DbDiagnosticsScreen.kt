package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DataAndBackupUiState
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.theme.LocalEndoLogSpacing

/**
 * M1 T02 Verification Screen: displays SQLCipher encryption status, DB schema version,
 * and live row counts across all 16 encrypted tables (marked for removal before Release Candidate).
 */
@Composable
fun DbDiagnosticsScreen(
  uiState: DataAndBackupUiState,
  onInsertSampleFixture: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  val diagnostics = uiState.diagnostics
  val rows = diagnostics?.tableRowCounts?.entries?.toList().orEmpty()

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).testTag("db_diagnostics_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "db_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.db_diag_badge))
          Text(
            text = stringResource(R.string.db_diag_title),
            style = MaterialTheme.typography.headlineSmall,
          )
          Text(
            text =
              if (diagnostics != null) {
                "Schema version: v${diagnostics.schemaVersion} · SQLCipher: ${diagnostics.isSqlCipherEnabled} · Keystore-backed: ${diagnostics.isKeystoreBacked} · Total rows: ${diagnostics.totalRows}"
              } else {
                "Loading encrypted database diagnostics..."
              },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("db_diag_summary"),
          )
        }
      }

      if (!uiState.statusMessage.isNullOrBlank()) {
        item(key = "db_status") {
          EndoLogCard(highlighted = true) {
            Text(
              text = uiState.statusMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      item(key = "db_seed_action") {
        EndoLogSecondaryButton(
          text = stringResource(R.string.db_diag_insert_fixture_button),
          onClick = onInsertSampleFixture,
          enabled = !uiState.isBusy,
          tag = "db_diag_insert_fixture_button",
        )
      }

      items(
        items = rows,
        key = { it.key },
      ) { (tableName, count) ->
        EndoLogCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = tableName,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = count.toString(),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}
