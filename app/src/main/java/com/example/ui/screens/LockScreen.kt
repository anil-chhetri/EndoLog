package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.ui.theme.LocalEndoLogSpacing

/**
 * Neutral app lock screen (Security Guide §5, M1 T04).
 * Must display ZERO clinical data, check-in status, or user profile details.
 */
@Composable
fun LockScreen(
  statusMessage: String?,
  onUnlockClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  Surface(
    modifier = modifier.fillMaxSize().testTag("lock_screen_root"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier.fillMaxSize().padding(spacing.screenHorizontal),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
      ) {
        EndoLogCard {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = stringResource(R.string.cd_lock_icon),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
          )
          Text(
            text = stringResource(R.string.lock_screen_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.lock_screen_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!statusMessage.isNullOrBlank()) {
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("lock_screen_message"),
            )
          }
          EndoLogPrimaryButton(
            text = stringResource(R.string.lock_screen_unlock_button),
            onClick = onUnlockClick,
            tag = "lock_unlock_button",
          )
        }
      }
    }
  }
}
