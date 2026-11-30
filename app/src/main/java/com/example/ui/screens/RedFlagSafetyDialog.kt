package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.redflag.RedFlagAssessment
import com.example.R
import com.example.ui.components.EndoLogCard
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.LocalEndoLogSpacing

/**
 * Calm full-screen red-flag safety prompt (M2 T10).
 * Always uses Intent.ACTION_DIAL (never ACTION_CALL) and never deletes or blocks saving the Check-In.
 */
@Composable
fun RedFlagSafetyDialog(
  assessment: RedFlagAssessment,
  config: EmergencyGuidanceConfig,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val spacing = LocalEndoLogSpacing.current
  var dialerError by remember { mutableStateOf<String?>(null) }

  fun launchDialer(phoneNumber: String) {
    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
    runCatching {
      context.startActivity(dialIntent)
      dialerError = null
    }.onFailure {
      dialerError = context.getString(R.string.red_flag_dialer_unavailable, phoneNumber)
    }
  }

  Dialog(
    onDismissRequest = {},
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
      ),
  ) {
    Surface(
      modifier = modifier.fillMaxSize().testTag("red_flag_safety_dialog"),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = spacing.screenHorizontal, vertical = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.HealthAndSafety,
              contentDescription = stringResource(R.string.cd_urgent_care_icon),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(32.dp),
            )
            Text(
              text = stringResource(R.string.red_flag_title),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.testTag("red_flag_title"),
            )
          }

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
          ) {
            Column(
              modifier = Modifier.padding(spacing.cardPadding),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.red_flag_saved_reassurance),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Column(
                modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("red_flag_summary"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                assessment.matches.forEach { match ->
                  Text(
                    text = "• ${match.summaryLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }

          EndoLogCard {
            Text(
              text = "${config.urgentAdviceServiceName} & ${config.emergencyServiceName}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                "For urgent clinical advice, contact ${config.urgentAdviceServiceName} (${config.urgentAdviceNumber}). " +
                  "If pain or bleeding feels sudden, severe, or accompanied by fainting, contact ${config.emergencyServiceName}.",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.red_flag_disclaimer),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (!dialerError.isNullOrBlank()) {
            Text(
              text = dialerError!!,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("red_flag_dialer_error"),
            )
          }

          Spacer(modifier = Modifier.weight(1f, fill = false))

          Button(
            onClick = { launchDialer(config.emergencyNumber) },
            shape = EndoLogButtonShape,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
            modifier =
              Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .minimumInteractiveComponentSize()
                .testTag("red_flag_call_emergency_button"),
          ) {
            Text(
              text = stringResource(R.string.red_flag_call_emergency, config.emergencyNumber),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          OutlinedButton(
            onClick = { launchDialer(config.urgentAdviceNumber) },
            shape = EndoLogButtonShape,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("red_flag_call_advice_button"),
          ) {
            Text(
              text =
                stringResource(
                  R.string.red_flag_call_advice,
                  config.urgentAdviceServiceName,
                  config.urgentAdviceNumber,
                ),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          OutlinedButton(
            onClick = onDismiss,
            shape = EndoLogButtonShape,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("red_flag_dismiss_button"),
          ) {
            Text(
              text = stringResource(R.string.red_flag_dismiss),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
