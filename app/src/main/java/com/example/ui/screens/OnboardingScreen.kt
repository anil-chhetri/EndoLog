package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.OnboardingStatePreset
import com.example.R
import com.example.ui.OnboardingUiState
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogChip
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.theme.LocalEndoLogColors
import com.example.ui.theme.LocalEndoLogSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
  uiState: OnboardingUiState,
  onSelectPreset: (OnboardingStatePreset) -> Unit,
  onSelectFertilityStatus: (FertilityStatus) -> Unit,
  onSetOnHrt: (Boolean) -> Unit,
  onSetSuppressionTherapy: (Boolean) -> Unit,
  onTopGoalsChanged: (String) -> Unit,
  onSaveClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).testTag("onboarding_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "onboarding_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EndoLogStatusPill(text = stringResource(R.string.m1_build_badge))
          Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(
        items = OnboardingStatePreset.entries,
        key = { it.name },
      ) { preset ->
        OnboardingPresetCard(
          preset = preset,
          selected = uiState.selectedPreset == preset,
          onClick = { onSelectPreset(preset) },
        )
      }

      if (uiState.selectedPreset != null) {
        item(key = "onboarding_details") {
          EndoLogCard {
            Text(
              text = stringResource(R.string.onboarding_fertility_title),
              style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FertilityStatus.entries.forEach { status ->
                EndoLogChip(
                  label = fertilityStatusLabel(status),
                  selected = uiState.fertilityStatus == status,
                  onClick = { onSelectFertilityStatus(status) },
                  tag = "onboarding_fertility_${status.name.lowercase()}",
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.onboarding_hrt_label),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = uiState.onHrt,
                onCheckedChange = onSetOnHrt,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("onboarding_hrt_switch"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.onboarding_suppression_label),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = uiState.suppressionTherapy,
                onCheckedChange = onSetSuppressionTherapy,
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("onboarding_suppression_switch"),
              )
            }

            OutlinedTextField(
              value = uiState.topGoalsText,
              onValueChange = onTopGoalsChanged,
              label = { Text(stringResource(R.string.onboarding_goals_label)) },
              placeholder = { Text(stringResource(R.string.onboarding_goals_hint)) },
              modifier = Modifier.fillMaxWidth().testTag("onboarding_goals_input"),
            )
          }
        }
      }

      uiState.previewVisibility?.let { visibility ->
        item(key = "onboarding_preview") {
          EndoLogCard(highlighted = true) {
            Text(
              text = stringResource(R.string.onboarding_visibility_preview_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text =
                buildString {
                  append(
                    if (visibility.showBleedingTracking) {
                      "Bleeding prompts: shown"
                    } else {
                      "Bleeding prompts: hidden (not applicable)"
                    },
                  )
                  append("\n")
                  append(
                    if (visibility.showCycleLengthPrompts) {
                      "Cycle tracking: cyclic"
                    } else {
                      "Cycle length prompts: hidden"
                    },
                  )
                  append("\n")
                  append(
                    if (visibility.shouldPauseSuppressionPrompts) {
                      "Suppression prompts: paused while trying to conceive (treatments preserved)"
                    } else if (visibility.showHormoneSuppressionPrompts) {
                      "Hormone suppression tracking: active"
                    } else {
                      "Hormone suppression prompts: off"
                    },
                  )
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.testTag("onboarding_visibility_summary"),
            )
          }
        }
      }

      if (!uiState.errorMessage.isNullOrBlank()) {
        item(key = "onboarding_error") {
          Text(
            text = uiState.errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }

      item(key = "onboarding_submit") {
        EndoLogPrimaryButton(
          text = stringResource(R.string.onboarding_save_button),
          onClick = onSaveClick,
          enabled = uiState.canSubmit,
          tag = "onboarding_save_button",
        )
      }
    }
  }
}

@Composable
private fun OnboardingPresetCard(
  preset: OnboardingStatePreset,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val extendedColors = LocalEndoLogColors.current
  val containerColor =
    if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder

  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.medium,
    color = containerColor,
    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .semantics { role = Role.RadioButton }
        .testTag("onboarding_preset_${preset.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      RadioButton(
        selected = selected,
        onClick = null,
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = presetTitle(preset),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = presetSubtitle(preset),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

fun presetTitle(preset: OnboardingStatePreset): String =
  when (preset) {
    OnboardingStatePreset.POST_HYSTERECTOMY -> "Post-hysterectomy"
    OnboardingStatePreset.CONTINUOUS_HORMONES -> "Continuous hormones / suppression"
    OnboardingStatePreset.ACTIVELY_TRYING_OR_PAUSING -> "Actively trying / pausing to try"
    OnboardingStatePreset.PERIMENOPAUSE_MENOPAUSE -> "Perimenopause or menopause"
    OnboardingStatePreset.STANDARD_CYCLIC -> "Standard / cyclic periods"
  }

fun presetSubtitle(preset: OnboardingStatePreset): String =
  when (preset) {
    OnboardingStatePreset.POST_HYSTERECTOMY ->
      "Period and cycle prompts stay hidden; pain, function, treatments, and HRT remain supported."
    OnboardingStatePreset.CONTINUOUS_HORMONES ->
      "Cycle length prompts hidden; breakthrough spotting/bleeding can still be logged."
    OnboardingStatePreset.ACTIVELY_TRYING_OR_PAUSING ->
      "Suppression prompts pause while preconception prompts appear; prior treatments are preserved."
    OnboardingStatePreset.PERIMENOPAUSE_MENOPAUSE ->
      "Irregular or absent cycles without 28-day assumptions; HRT and symptom patterns tracked."
    OnboardingStatePreset.STANDARD_CYCLIC ->
      "Tracks bleeding, cycle patterns, symptoms, and treatments side-by-side."
  }

fun fertilityStatusLabel(status: FertilityStatus): String =
  when (status) {
    FertilityStatus.NOT_APPLICABLE -> "Not applicable"
    FertilityStatus.PREVENTING -> "Preventing"
    FertilityStatus.ACTIVELY_TRYING -> "Actively trying"
    FertilityStatus.PAUSING_SUPPRESSION_TO_TRY -> "Pausing treatment to try"
    FertilityStatus.FERTILITY_TREATMENT -> "Fertility treatment"
    FertilityStatus.UNDECIDED -> "Undecided"
  }
