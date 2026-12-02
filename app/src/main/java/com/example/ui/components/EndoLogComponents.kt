package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.EndoLogChipShape
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogColors
import com.example.ui.theme.LocalEndoLogSpacing
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TabularNumberStyle

@Composable
fun EndoLogCard(
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  isHero: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val extendedColors = LocalEndoLogColors.current
  val spacing = LocalEndoLogSpacing.current
  val containerColor =
    when {
      isHero -> MaterialTheme.colorScheme.surface
      highlighted -> MaterialTheme.colorScheme.secondaryContainer
      else -> MaterialTheme.colorScheme.surface
    }
  val borderColor =
    when {
      isHero -> extendedColors.heroBorder
      highlighted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
      else -> extendedColors.cardBorder
    }
  val elevation = if (extendedColors.isFlareMode) 0.dp else if (isHero) 2.dp else 1.dp

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = containerColor,
    tonalElevation = elevation,
    shadowElevation = 0.dp,
    border = BorderStroke(1.dp, borderColor),
  ) {
    val contentModifier =
      if (isHero) {
        Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  extendedColors.heroContainer,
                  containerColor,
                ),
            ),
          )
          .padding(spacing.cardPadding)
      } else {
        Modifier.fillMaxWidth().padding(spacing.cardPadding)
      }
    Column(
      modifier = contentModifier,
      verticalArrangement = Arrangement.spacedBy(spacing.labelControlGap),
      content = content,
    )
  }
}

@Composable
fun EndoLogIconBadge(
  icon: ImageVector,
  modifier: Modifier = Modifier,
  contentDescription: String? = null,
  containerColor: Color = LocalEndoLogColors.current.iconBadgeContainer,
  iconTint: Color = MaterialTheme.colorScheme.primary,
) {
  Box(
    modifier =
      modifier
        .size(38.dp)
        .clip(RoundedCornerShape(11.dp))
        .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = iconTint,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
fun EndoLogSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  icon: ImageVector? = null,
  badgeText: String? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      EndoLogIconBadge(icon = icon)
    }
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (!badgeText.isNullOrBlank()) {
      EndoLogStatusPill(text = badgeText)
    }
  }
}

@Composable
fun EndoLogPainBar(
  painScore: Int,
  modifier: Modifier = Modifier,
) {
  val extendedColors = LocalEndoLogColors.current
  val clamped = painScore.coerceIn(0, 10)
  val fraction = clamped / 10f
  val fillColor =
    when {
      clamped >= 7 -> MaterialTheme.colorScheme.error
      clamped >= 4 -> extendedColors.caution
      else -> MaterialTheme.colorScheme.primary
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(EndoLogChipShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
  ) {
    if (fraction > 0f) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth(fraction)
            .fillMaxHeight()
            .clip(EndoLogChipShape)
            .background(fillColor),
      )
    }
  }
}

data class EndoLogFilterOption<T>(
  val value: T,
  val label: String,
  val tag: String,
)

@Composable
fun <T> EndoLogFilterBar(
  options: List<EndoLogFilterOption<T>>,
  selectedValue: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    options.forEach { option ->
      val isSelected = option.value == selectedValue
      Surface(
        onClick = { onSelect(option.value) },
        shape = EndoLogChipShape,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.surface,
        contentColor =
          if (isSelected) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        border =
          BorderStroke(
            width = 1.dp,
            color =
              if (isSelected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
          ),
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .semantics {
              role = Role.Tab
              selected = isSelected
            }
            .testTag(option.tag),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = option.label,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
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
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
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
    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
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
  isSaved: Boolean = false,
  isPartial: Boolean = false,
) {
  val containerColor =
    when {
      isSaved -> MaterialTheme.colorScheme.primaryContainer
      isPartial -> MaterialTheme.colorScheme.secondaryContainer
      else -> MaterialTheme.colorScheme.surfaceVariant
    }
  val contentColor =
    when {
      isSaved -> MaterialTheme.colorScheme.onPrimaryContainer
      isPartial -> MaterialTheme.colorScheme.onSecondaryContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val icon =
    when {
      isSaved -> Icons.Outlined.CheckCircle
      isPartial -> Icons.Outlined.EditNote
      else -> null
    }

  Surface(
    modifier = modifier.semantics(mergeDescendants = true) {},
    shape = EndoLogChipShape,
    color = containerColor,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndoLogScaleSelector(
  title: String,
  selectedValue: Int?,
  onSelect: (Int) -> Unit,
  tagPrefix: String,
  lowLabel: String,
  highLabel: String,
  modifier: Modifier = Modifier,
) {
  val selectedText = stringResource(R.string.cd_selected_check)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      if (selectedValue != null) {
        Surface(
          shape = EndoLogChipShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "$selectedValue / 10",
            style = TabularNumberStyle.copy(fontSize = 15.sp),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).testTag("${tagPrefix}_value"),
          )
        }
      }
    }

    if (selectedValue != null) {
      EndoLogPainBar(painScore = selectedValue)
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      (0..10).forEach { score ->
        val selected = selectedValue == score
        Surface(
          onClick = { onSelect(score) },
          shape = EndoLogButtonShape,
          color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
          contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
          border =
            BorderStroke(
              width = if (selected) 2.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
          modifier =
            Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .semantics {
                role = Role.RadioButton
                contentDescription = "$title $score out of 10"
                stateDescription = if (selected) selectedText else ""
              }
              .testTag("${tagPrefix}_$score"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
          ) {
            Text(
              text = score.toString(),
              style = TabularNumberStyle.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = lowLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = highLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun EndoLogExpandableCard(
  title: String,
  summary: String?,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
  headerTag: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val reduceMotion = LocalReducedMotion.current
  val spacing = LocalEndoLogSpacing.current
  val extendedColors = LocalEndoLogColors.current
  val expandActionDesc =
    stringResource(
      if (expanded) R.string.cd_collapse_section else R.string.cd_expand_section,
      title,
    )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = if (extendedColors.isFlareMode) 0.dp else 1.dp,
    shadowElevation = 0.dp,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else extendedColors.cardBorder,
      ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggleExpand)
            .semantics { contentDescription = expandActionDesc }
            .testTag(headerTag)
            .padding(horizontal = spacing.cardPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (icon != null) {
          EndoLogIconBadge(icon = icon)
        }
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (!summary.isNullOrBlank()) {
            Text(
              text = summary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(24.dp),
        )
      }

      if (reduceMotion) {
        if (expanded) {
          HorizontalDivider(color = extendedColors.cardBorder)
          Column(
            modifier = Modifier.padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
            content = content,
          )
        }
      } else {
        AnimatedVisibility(
          visible = expanded,
          enter =
            expandVertically(
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ) + fadeIn(tween(150)),
          exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = extendedColors.cardBorder)
            Column(
              modifier = Modifier.padding(spacing.cardPadding),
              verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
              content = content,
            )
          }
        }
      }
    }
  }
}

@Composable
fun EndoLogFlareSuggestionBanner(
  onEnableFlareMode: () -> Unit,
  onDismissSuggestion: () -> Unit,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(
    highlighted = true,
    modifier = modifier.testTag("flare_suggestion_banner"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.DarkMode,
        contentDescription = stringResource(R.string.cd_flare_mode_icon),
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = stringResource(R.string.flare_suggestion_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
    Text(
      text = stringResource(R.string.flare_suggestion_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = onEnableFlareMode,
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .weight(1f)
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("flare_suggestion_accept_button"),
      ) {
        Text(
          text = stringResource(R.string.flare_suggestion_accept),
          style = MaterialTheme.typography.labelLarge,
        )
      }
      TextButton(
        onClick = onDismissSuggestion,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("flare_suggestion_dismiss_button"),
      ) {
        Text(
          text = stringResource(R.string.flare_suggestion_dismiss),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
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
      EndoLogIconBadge(
        icon = Icons.Outlined.DarkMode,
        contentDescription = stringResource(R.string.cd_flare_mode_icon),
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

private val Number.sp
  get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Preview(showBackground = true, name = "Components - Light")
@Composable
private fun EndoLogComponentsLightPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        EndoLogStatusPill(text = "Saved", isSaved = true)
        EndoLogScaleSelector(
          title = "Overall Pain",
          selectedValue = 6,
          onSelect = {},
          tagPrefix = "preview_pain",
          lowLabel = "0 No pain",
          highLabel = "10 Worst imaginable",
        )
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
        EndoLogPrimaryButton(text = "Log a bad day", onClick = {}, tag = "preview_flare_primary")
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
        EndoLogFlareSuggestionBanner(onEnableFlareMode = {}, onDismissSuggestion = {})
      }
    }
  }
}
