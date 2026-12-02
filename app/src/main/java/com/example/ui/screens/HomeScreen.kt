package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.state.VisibilityState
import com.example.R
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogFlareSuggestionBanner
import com.example.ui.components.EndoLogFlareToggleRow
import com.example.ui.components.EndoLogIconBadge
import com.example.ui.components.EndoLogPainBar
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogSectionHeader
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.components.TopQuestionEditorDialog
import com.example.ui.components.TopQuestionSummaryCard
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogSpacing
import com.example.ui.theme.TabularNumberStyle

@Composable
fun HomeScreen(
  isFlareModeEnabled: Boolean,
  shouldSuggestFlareMode: Boolean,
  profile: Profile?,
  visibilityState: VisibilityState?,
  todayCheckIn: CheckIn?,
  lastLoggedText: String,
  activeTopQuestion: TopQuestion?,
  topQuestionValidationError: String?,
  onToggleFlareMode: (Boolean) -> Unit,
  onDismissFlareSuggestion: () -> Unit,
  onOpenCheckIn: () -> Unit,
  onLogBadDay: () -> Unit,
  onOpenExportPrep: () -> Unit,
  onOpenDataBackup: () -> Unit,
  onSaveTopQuestion: (questionText: String, onSuccess: () -> Unit) -> Unit,
  onClearTopQuestion: (onComplete: () -> Unit) -> Unit,
  onClearTopQuestionError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  var showTopQuestionDialog by rememberSaveable { mutableStateOf(false) }

  if (showTopQuestionDialog) {
    TopQuestionEditorDialog(
      initialText = activeTopQuestion?.questionText.orEmpty(),
      hasExistingQuestion = activeTopQuestion != null,
      validationError = topQuestionValidationError,
      onSave = { entered ->
        onSaveTopQuestion(entered) {
          showTopQuestionDialog = false
        }
      },
      onClear = {
        onClearTopQuestion {
          showTopQuestionDialog = false
        }
      },
      onDismiss = {
        onClearTopQuestionError()
        showTopQuestionDialog = false
      },
    )
  }

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("home_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "home_status") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = lastLoggedText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).testTag("home_last_logged_label"),
          )
          EndoLogStatusPill(text = stringResource(R.string.m1_build_badge))
        }
      }

      if (shouldSuggestFlareMode) {
        item(key = "home_flare_suggestion") {
          EndoLogFlareSuggestionBanner(
            onEnableFlareMode = { onToggleFlareMode(true) },
            onDismissSuggestion = onDismissFlareSuggestion,
          )
        }
      }

      item(key = "home_today_card") {
        EndoLogCard(isHero = true) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              EndoLogIconBadge(icon = Icons.Outlined.EditNote)
              Text(
                text = stringResource(R.string.home_today_card_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            when {
              todayCheckIn == null -> Unit
              todayCheckIn.isPartial ->
                EndoLogStatusPill(
                  text = stringResource(R.string.checkin_status_partial),
                  isPartial = true,
                  modifier = Modifier.testTag("home_today_status_pill"),
                )
              else ->
                EndoLogStatusPill(
                  text = stringResource(R.string.checkin_status_saved),
                  isSaved = true,
                  modifier = Modifier.testTag("home_today_status_pill"),
                )
            }
          }

          if (todayCheckIn?.overallPain != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Overall Pain: ${todayCheckIn.overallPain} / 10",
                style = TabularNumberStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("home_today_pain_summary"),
              )
              EndoLogPainBar(painScore = todayCheckIn.overallPain!!)
            }
          }

          Text(
            text =
              when {
                todayCheckIn == null -> stringResource(R.string.home_today_card_body)
                todayCheckIn.isPartial -> stringResource(R.string.home_today_partial_body)
                else -> stringResource(R.string.home_today_saved_body)
              },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          EndoLogPrimaryButton(
            text =
              when {
                todayCheckIn == null -> stringResource(R.string.home_action_open_checkin)
                todayCheckIn.isPartial -> stringResource(R.string.home_action_finish_checkin)
                else -> stringResource(R.string.home_action_update_checkin)
              },
            onClick = onOpenCheckIn,
            tag = "home_open_checkin_button",
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EndoLogSecondaryButton(
              text = stringResource(R.string.home_action_log_bad_day),
              onClick = onLogBadDay,
              tag = "home_log_bad_day_button",
              modifier = Modifier.weight(1f),
            )

            EndoLogSecondaryButton(
              text = stringResource(R.string.home_action_export_prep),
              onClick = onOpenExportPrep,
              tag = "home_open_export_button",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      item(key = "home_top_question") {
        TopQuestionSummaryCard(
          activeTopQuestion = activeTopQuestion,
          onEditClick = {
            onClearTopQuestionError()
            showTopQuestionDialog = true
          },
          buttonTag = "home_top_question_edit_button",
          questionTag = "home_top_question_text",
        )
      }

      if (profile != null && visibilityState != null) {
        item(key = "home_profile_state_card") {
          EndoLogCard {
            EndoLogSectionHeader(
              title = stringResource(R.string.home_profile_state_title),
              icon = Icons.Outlined.Tune,
            )
            Text(
              text =
                buildString {
                  append(presetTitle(profile.onboardingStatePreset))
                  append(" · Fertility: ")
                  append(fertilityStatusLabel(profile.fertilityStatus))
                  if (!visibilityState.showBleedingTracking) {
                    append("\nBleeding prompts hidden")
                  } else if (!visibilityState.showCycleLengthPrompts) {
                    append("\nCycle length prompts hidden")
                  }
                  if (visibilityState.shouldPauseSuppressionPrompts) {
                    append("\nSuppression prompts paused while trying (treatments preserved)")
                  }
                },
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("home_profile_state_summary"),
            )
            EndoLogSecondaryButton(
              text = stringResource(R.string.home_action_data_backup),
              onClick = onOpenDataBackup,
              tag = "home_open_data_backup_button",
            )
          }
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
        Text(
          text = stringResource(R.string.m1_build_notice),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Preview(showBackground = true, name = "Home - Light")
@Composable
private fun HomeScreenLightPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      HomeScreen(
        isFlareModeEnabled = false,
        shouldSuggestFlareMode = false,
        profile = null,
        visibilityState = null,
        todayCheckIn = null,
        lastLoggedText = "Last logged: 2 days ago",
        activeTopQuestion = null,
        topQuestionValidationError = null,
        onToggleFlareMode = {},
        onDismissFlareSuggestion = {},
        onOpenCheckIn = {},
        onLogBadDay = {},
        onOpenExportPrep = {},
        onOpenDataBackup = {},
        onSaveTopQuestion = { _, _ -> },
        onClearTopQuestion = {},
        onClearTopQuestionError = {},
      )
    }
  }
}
