package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.EndoLogChipShape
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogColors
import com.example.ui.theme.LocalEndoLogSpacing

@Composable
fun EndoLogCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val extendedColors = LocalEndoLogColors.current
  val spacing = LocalEndoLogSpacing.current
  val containerColor =
    if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
  val borderColor =
    if (highlighted) MaterialTheme.colorScheme.secondary else extendedColors.cardBorder

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = containerColor,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier.padding(spacing.cardPadding),
      verticalArrangement = Arrangement.spacedBy(spacing.labelControlGap),
      content = content,
    )
  }
}

@Composable
fun EndoLogPrimaryButton(
  text: String,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = EndoLogButtonShape,
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .testTag(tag),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
    )
  }
}

@Composable
fun EndoLogSecondaryButton(
  text: String,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    shape = EndoLogButtonShape,
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    colors =
      ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.primary,
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .testTag(tag),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
    )
  }
}

@Composable
fun EndoLogChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  val containerColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
  val contentColor =
    if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
  val selectedText = stringResource(R.string.cd_selected_check)

  Surface(
    onClick = onClick,
    shape = EndoLogChipShape,
    color = containerColor,
    contentColor = contentColor,
    border = BorderStroke(1.dp, borderColor),
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .semantics {
          role = Role.Checkbox
          stateDescription = if (selected) selectedText else ""
        }
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Outlined.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
fun EndoLogStatusPill(
  text: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = EndoLogChipShape,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
  }
}

@Composable
fun EndoLogFlareToggleRow(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  val stateText = stringResource(if (checked) R.string.toggle_state_on else R.string.toggle_state_off)
  val title = stringResource(R.string.home_flare_mode_title)
  val subtitle = stringResource(R.string.home_flare_mode_subtitle)

  EndoLogCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.DarkMode,
        contentDescription = stringResource(R.string.cd_flare_mode_icon),
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "$title: $stateText",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .semantics {
              contentDescription = "$title $stateText"
            }
            .testTag(tag),
      )
    }
  }
}

@Preview(showBackground = true, name = "Components - Light")
@Composable
private fun EndoLogComponentsLightPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        EndoLogStatusPill(text = "Build 0 · Scaffolding only")
        EndoLogCard {
          Text("Today", style = MaterialTheme.typography.titleMedium)
          Text("Calm paper card with 1dp border.", style = MaterialTheme.typography.bodyLarge)
          Spacer(modifier = Modifier.height(4.dp))
          EndoLogPrimaryButton(text = "Open Check-In", onClick = {}, tag = "preview_primary")
          EndoLogSecondaryButton(text = "Open Export Prep", onClick = {}, tag = "preview_secondary")
        }
        EndoLogChip(label = "Lower abdomen", selected = true, onClick = {}, tag = "preview_chip")
      }
    }
  }
}

@Preview(showBackground = true, name = "Components - Flare Mode")
@Composable
private fun EndoLogComponentsFlarePreview() {
  EndoLogTheme(flareMode = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        EndoLogFlareToggleRow(checked = true, onCheckedChange = {}, tag = "preview_flare_toggle")
        EndoLogPrimaryButton(text = "Open Check-In", onClick = {}, tag = "preview_flare_primary")
      }
    }
  }
}

@Preview(showBackground = true, fontScale = 1.3f, name = "Components - 1.3x Font")
@Composable
private fun EndoLogComponentsLargeFontPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        EndoLogFlareToggleRow(checked = false, onCheckedChange = {}, tag = "preview_font_toggle")
        EndoLogPrimaryButton(text = "Open Check-In", onClick = {}, tag = "preview_font_primary")
      }
    }
  }
}
