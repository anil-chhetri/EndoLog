package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.repository.Tier2Repository
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.TabularNumberStyle

@Composable
fun MicPermissionRationaleDialog(
  onAllowClick: () -> Unit,
  onUseTextClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("mic_permission_rationale_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Outlined.Mic,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.mic_rationale_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.mic_rationale_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onAllowClick,
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("mic_rationale_allow_button"),
      ) {
        Text(text = stringResource(R.string.mic_rationale_allow))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onUseTextClick,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("mic_rationale_text_fallback_button"),
      ) {
        Text(text = stringResource(R.string.mic_rationale_text_fallback))
      }
    },
  )
}

@Composable
fun TopQuestionEditorDialog(
  initialText: String,
  hasExistingQuestion: Boolean,
  validationError: String?,
  onSave: (String) -> Unit,
  onClear: () -> Unit,
  onDismiss: () -> Unit,
) {
  var text by rememberSaveable(initialText) { mutableStateOf(initialText) }
  val charCount = text.trim().length
  val overLimit = charCount > TopQuestion.MAX_QUESTION_LENGTH

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("top_question_editor_dialog"),
    title = {
      Text(
        text = stringResource(R.string.top_question_dialog_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.top_question_dialog_helper),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text(stringResource(R.string.top_question_input_label)) },
          isError = overLimit || !validationError.isNullOrBlank(),
          minLines = 2,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("top_question_input"),
        )
        Text(
          text = "$charCount / ${TopQuestion.MAX_QUESTION_LENGTH}",
          style = TabularNumberStyle,
          color =
            if (overLimit) {
              MaterialTheme.colorScheme.error
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          modifier = Modifier.testTag("top_question_char_count"),
        )
        if (!validationError.isNullOrBlank()) {
          Text(
            text = validationError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("top_question_error"),
          )
        }
        if (hasExistingQuestion) {
          OutlinedButton(
            onClick = onClear,
            shape = EndoLogButtonShape,
            modifier =
              Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("top_question_clear_button"),
          ) {
            Text(text = stringResource(R.string.top_question_clear_action))
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(text) },
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("top_question_save_button"),
      ) {
        Text(text = stringResource(R.string.top_question_save_action))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("top_question_cancel_button"),
      ) {
        Text(text = stringResource(R.string.dialog_cancel))
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageCustomQuestionsDialog(
  activeQuestions: List<CustomQuestion>,
  errorMessage: String?,
  onPinQuestion: (promptText: String, answerType: CustomAnswerType, onSuccess: () -> Unit) -> Unit,
  onUnpinQuestion: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var draftPrompt by rememberSaveable { mutableStateOf("") }
  var selectedType by rememberSaveable { mutableStateOf(CustomAnswerType.YES_NO) }
  val suggestedExamples =
    remember {
      listOf(
        "Pain during intimacy" to CustomAnswerType.SCALE_0_10,
        "Pelvic floor exercises" to CustomAnswerType.YES_NO,
        "Magnesium taken" to CustomAnswerType.YES_NO,
      )
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("manage_custom_questions_dialog"),
    title = {
      Text(
        text = stringResource(R.string.tier2_custom_question_dialog_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "${activeQuestions.size} / ${Tier2Repository.MAX_ACTIVE_CUSTOM_QUESTIONS} pinned",
          style = TabularNumberStyle,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("custom_question_count_label"),
        )
        activeQuestions.forEachIndexed { index, question ->
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("custom_question_pinned_row_$index"),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = question.promptText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = customAnswerTypeLabel(question.answerType),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              TextButton(
                onClick = { onUnpinQuestion(question.id) },
                modifier =
                  Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("custom_question_unpin_$index"),
              ) {
                Text(stringResource(R.string.tier2_custom_question_unpin_button))
              }
            }
          }
        }

        Text(
          text = stringResource(R.string.tier2_custom_question_input_label),
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          suggestedExamples.forEachIndexed { idx, (label, type) ->
            EndoLogChip(
              label = label,
              selected = draftPrompt == label,
              onClick = {
                draftPrompt = label
                selectedType = type
              },
              tag = "custom_question_preset_$idx",
            )
          }
        }
        OutlinedTextField(
          value = draftPrompt,
          onValueChange = { draftPrompt = it },
          label = { Text(stringResource(R.string.tier2_custom_question_input_label)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_question_input"),
        )
        Text(
          text = stringResource(R.string.tier2_custom_question_type_label),
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CustomAnswerType.entries.forEach { type ->
            EndoLogChip(
              label = customAnswerTypeLabel(type),
              selected = selectedType == type,
              onClick = { selectedType = type },
              tag = "custom_question_type_${type.name.lowercase()}",
            )
          }
        }
        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("custom_question_error"),
          )
        }
        Button(
          onClick = {
            onPinQuestion(draftPrompt, selectedType) {
              draftPrompt = ""
            }
          },
          shape = EndoLogButtonShape,
          modifier =
            Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("custom_question_add_button"),
        ) {
          Text(stringResource(R.string.tier2_custom_question_pin_button))
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("custom_question_done_button"),
      ) {
        Text("Done")
      }
    },
  )
}

fun customAnswerTypeLabel(type: CustomAnswerType): String =
  when (type) {
    CustomAnswerType.YES_NO -> "Yes / No"
    CustomAnswerType.SCALE_0_10 -> "0–10 Scale"
    CustomAnswerType.SHORT_TEXT -> "Short text"
  }
