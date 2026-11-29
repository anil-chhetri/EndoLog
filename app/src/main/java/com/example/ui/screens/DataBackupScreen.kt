package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DataAndBackupUiState
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.theme.LocalEndoLogSpacing

@Composable
fun DataBackupScreen(
  uiState: DataAndBackupUiState,
  onCreateBackup: (uriString: String, passphrase: String, confirm: String) -> Unit,
  onRestoreFilePicked: (uriString: String) -> Unit,
  onConfirmRestore: (passphrase: String) -> Unit,
  onDismissRestore: () -> Unit,
  onExportGdprJson: (uriString: String) -> Unit,
  onExportGdprPdf: (uriString: String) -> Unit,
  onOpenPermanentDelete: () -> Unit,
  onDismissPermanentDelete: () -> Unit,
  onConfirmPermanentDelete: (typedText: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  var backupPassphrase by remember { mutableStateOf("") }
  var backupConfirmPassphrase by remember { mutableStateOf("") }
  var restorePassphrase by remember { mutableStateOf("") }
  var deleteConfirmationText by remember { mutableStateOf("") }

  val createBackupLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
      if (uri != null) {
        onCreateBackup(uri.toString(), backupPassphrase, backupConfirmPassphrase)
        backupPassphrase = ""
        backupConfirmPassphrase = ""
      }
    }

  val openRestoreLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        restorePassphrase = ""
        onRestoreFilePicked(uri.toString())
      }
    }

  val exportJsonLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      if (uri != null) {
        onExportGdprJson(uri.toString())
      }
    }

  val exportPdfLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
      if (uri != null) {
        onExportGdprPdf(uri.toString())
      }
    }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).testTag("backup_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      if (!uiState.statusMessage.isNullOrBlank()) {
        item(key = "backup_status_banner") {
          EndoLogCard(highlighted = true) {
            Text(
              text = uiState.statusMessage,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.testTag("backup_status_message"),
            )
          }
        }
      }

      if (!uiState.errorMessage.isNullOrBlank()) {
        item(key = "backup_error_banner") {
          EndoLogCard {
            Text(
              text = uiState.errorMessage,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("backup_error_message"),
            )
          }
        }
      }

      item(key = "backup_create_card") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.backup_create_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.backup_create_warning),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          uiState.lastBackupDateIso?.let { dateIso ->
            Text(
              text = stringResource(R.string.backup_last_date_format, dateIso),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          OutlinedTextField(
            value = backupPassphrase,
            onValueChange = { backupPassphrase = it },
            label = { Text(stringResource(R.string.backup_passphrase_label)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_input"),
          )
          OutlinedTextField(
            value = backupConfirmPassphrase,
            onValueChange = { backupConfirmPassphrase = it },
            label = { Text(stringResource(R.string.backup_confirm_passphrase_label)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("backup_confirm_passphrase_input"),
          )
          EndoLogPrimaryButton(
            text = stringResource(R.string.backup_create_button),
            onClick = { createBackupLauncher.launch("EndoLog_Backup.endolog") },
            enabled =
              !uiState.isBusy &&
                backupPassphrase.length >= 12 &&
                backupPassphrase == backupConfirmPassphrase,
            tag = "backup_create_button",
          )
        }
      }

      item(key = "backup_restore_card") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.backup_restore_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.backup_restore_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.backup_restore_button),
            onClick = { openRestoreLauncher.launch(arrayOf("*/*")) },
            enabled = !uiState.isBusy,
            tag = "backup_restore_button",
          )
        }
      }

      item(key = "gdpr_export_card") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.gdpr_export_title),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = stringResource(R.string.gdpr_export_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.gdpr_export_json_button),
            onClick = { exportJsonLauncher.launch("EndoLog_Full_Export.json") },
            enabled = !uiState.isBusy,
            tag = "gdpr_export_json_button",
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.gdpr_export_pdf_button),
            onClick = { exportPdfLauncher.launch("EndoLog_Full_Export.pdf") },
            enabled = !uiState.isBusy,
            tag = "gdpr_export_pdf_button",
          )
        }
      }

      item(key = "permanent_delete_card") {
        EndoLogCard {
          Text(
            text = stringResource(R.string.permanent_delete_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error,
          )
          Text(
            text = stringResource(R.string.permanent_delete_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          EndoLogSecondaryButton(
            text = stringResource(R.string.permanent_delete_button),
            onClick = {
              deleteConfirmationText = ""
              onOpenPermanentDelete()
            },
            enabled = !uiState.isBusy,
            tag = "permanent_delete_open_button",
          )
        }
      }
    }
  }

  if (uiState.pendingRestoreUri != null) {
    AlertDialog(
      onDismissRequest = onDismissRestore,
      title = { Text(stringResource(R.string.backup_restore_dialog_title)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(stringResource(R.string.backup_restore_dialog_warning))
          OutlinedTextField(
            value = restorePassphrase,
            onValueChange = { restorePassphrase = it },
            label = { Text(stringResource(R.string.backup_passphrase_label)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("restore_passphrase_input"),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = { onConfirmRestore(restorePassphrase) },
          enabled = restorePassphrase.isNotEmpty() && !uiState.isBusy,
          modifier = Modifier.testTag("restore_confirm_button"),
        ) {
          Text(stringResource(R.string.backup_restore_confirm_action))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissRestore) {
          Text(stringResource(R.string.dialog_cancel))
        }
      },
    )
  }

  if (uiState.showPermanentDeleteDialog) {
    AlertDialog(
      onDismissRequest = onDismissPermanentDelete,
      title = { Text(stringResource(R.string.permanent_delete_dialog_title)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(stringResource(R.string.permanent_delete_dialog_body))
          OutlinedTextField(
            value = deleteConfirmationText,
            onValueChange = { deleteConfirmationText = it },
            label = { Text(stringResource(R.string.permanent_delete_input_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("permanent_delete_confirm_input"),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = { onConfirmPermanentDelete(deleteConfirmationText) },
          enabled = deleteConfirmationText == "DELETE" && !uiState.isBusy,
          modifier = Modifier.testTag("permanent_delete_confirm_button"),
        ) {
          Text(
            text = stringResource(R.string.permanent_delete_confirm_action),
            color = MaterialTheme.colorScheme.error,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissPermanentDelete) {
          Text(stringResource(R.string.dialog_cancel))
        }
      },
    )
  }
}
