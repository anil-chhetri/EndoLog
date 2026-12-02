package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.tier2.RotatingPrompt
import com.endolog.core.domain.tier2.SuggestedTag
import com.endolog.core.domain.tier2.VoiceCaptureCopy
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.EndoLogChipShape
import com.example.ui.theme.TabularNumberStyle

@Composable
fun TopQuestionSummaryCard(
  activeTopQuestion: TopQuestion?,
  onEditClick: () -> Unit,
  buttonTag: String,
  questionTag: String,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(highlighted = true, modifier = modifier) {
    Text(
      text = stringResource(R.string.home_top_question_title),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    Text(
      text = activeTopQuestion?.questionText ?: stringResource(R.string.home_top_question_empty),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.testTag(questionTag),
    )
    Text(
      text = stringResource(R.string.home_top_question_helper),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    EndoLogSecondaryButton(
      text =
        stringResource(
          if (activeTopQuestion == null) {
            R.string.home_top_question_set_button
          } else {
            R.string.home_top_question_edit_button
          },
        ),
      onClick = onEditClick,
      tag = buttonTag,
    )
  }
}

@Composable
fun Tier2VoiceCaptureCard(
  voiceNotes: List<VoiceNote>,
  isRecording: Boolean,
  elapsedSeconds: Int,
  playingNoteId: String?,
  voiceFeedbackMessage: String?,
  micPermissionDeniedPermanently: Boolean,
  onRecordClick: () -> Unit,
  onStopAndSaveClick: () -> Unit,
  onCancelRecordingClick: () -> Unit,
  onOpenAppSettingsClick: () -> Unit,
  onPlayOrStopNote: (VoiceNote) -> Unit,
  onRetryTranscription: (VoiceNote) -> Unit,
  onDeleteNote: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(modifier = modifier.testTag("tier2_voice_card")) {
    Text(
      text = stringResource(R.string.tier2_voice_title),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = stringResource(R.string.tier2_voice_helper),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (isRecording) {
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("tier2_voice_recording_banner"),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.tier2_voice_recording_active),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text = formatDurationSeconds(elapsedSeconds),
              style = TabularNumberStyle,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("tier2_voice_recording_timer"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onStopAndSaveClick,
              shape = EndoLogButtonShape,
              modifier =
                Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("tier2_voice_stop_save_button"),
            ) {
              Icon(imageVector = Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.tier2_voice_stop_save_button))
            }
            OutlinedButton(
              onClick = onCancelRecordingClick,
              shape = EndoLogButtonShape,
              modifier =
                Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("tier2_voice_cancel_button"),
            ) {
              Text(text = stringResource(R.string.tier2_voice_cancel_button))
            }
          }
        }
      }
    } else {
      Button(
        onClick = onRecordClick,
        shape = EndoLogButtonShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier =
          Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tier2_voice_record_button"),
      ) {
        Icon(imageVector = Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.tier2_voice_record_button))
      }
    }

    if (!voiceFeedbackMessage.isNullOrBlank()) {
      Text(
        text = voiceFeedbackMessage,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("tier2_voice_feedback_banner"),
      )
    }

    if (micPermissionDeniedPermanently) {
      OutlinedButton(
        onClick = onOpenAppSettingsClick,
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tier2_voice_open_settings_button"),
      ) {
        Text(text = stringResource(R.string.tier2_voice_open_settings))
      }
    }

    voiceNotes.forEachIndexed { index, note ->
      val isPlaying = playingNoteId == note.id
      val statusLabel =
        when (note.transcriptStatus) {
          TranscriptStatus.PENDING -> stringResource(R.string.tier2_voice_status_pending)
          TranscriptStatus.DONE -> stringResource(R.string.tier2_voice_status_done)
          TranscriptStatus.FAILED,
          TranscriptStatus.DECLINED,
          -> stringResource(R.string.tier2_voice_status_saved)
        }
      val displayTranscript =
        when (note.transcriptStatus) {
          TranscriptStatus.PENDING -> stringResource(R.string.tier2_voice_status_pending)
          TranscriptStatus.DONE -> note.transcript ?: VoiceCaptureCopy.TRANSCRIPT_UNAVAILABLE
          TranscriptStatus.FAILED -> VoiceCaptureCopy.TRANSCRIPT_UNAVAILABLE
          TranscriptStatus.DECLINED -> VoiceCaptureCopy.TRANSCRIPT_DECLINED
        }

      Surface(
        modifier = Modifier.fillMaxWidth().testTag("tier2_voice_note_card_$index"),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = formatDurationSeconds(note.durationSeconds),
              style = TabularNumberStyle,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("tier2_voice_note_duration_$index"),
            )
            EndoLogStatusPill(
              text = statusLabel,
              isSaved = note.transcriptStatus == TranscriptStatus.DONE,
              isPartial = note.transcriptStatus == TranscriptStatus.PENDING,
            )
          }

          Text(
            text = displayTranscript,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("tier2_voice_note_text_$index"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = { onPlayOrStopNote(note) },
              shape = EndoLogButtonShape,
              modifier =
                Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("tier2_voice_play_button_$index"),
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  stringResource(
                    if (isPlaying) R.string.tier2_voice_stop else R.string.tier2_voice_play,
                  ),
              )
            }

            if (note.transcriptStatus == TranscriptStatus.FAILED) {
              TextButton(
                onClick = { onRetryTranscription(note) },
                modifier =
                  Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("tier2_voice_retry_button_$index"),
              ) {
                Text(text = stringResource(R.string.tier2_voice_retry_transcript))
              }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
              onClick = { onDeleteNote(note.id) },
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("tier2_voice_delete_button_$index"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.tier2_voice_delete),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Tier2PromptAndTagsCard(
  activePrompt: RotatingPrompt,
  freeTextNoteInput: String,
  suggestedTags: List<SuggestedTag>,
  confirmedTags: List<String>,
  topQuestionBannerMessage: String?,
  onRotatePrompt: () -> Unit,
  onFreeTextChanged: (String) -> Unit,
  onSetTopQuestionFromPrompt: () -> Unit,
  onConfirmSuggestedTag: (String) -> Unit,
  onDismissSuggestedTag: (String) -> Unit,
  onRemoveConfirmedTag: (String) -> Unit,
  modifier: Modifier = Modifier,
  isEditingToday: Boolean = true,
) {
  EndoLogCard(modifier = modifier.testTag("tier2_prompt_card")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.tier2_prompt_card_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      TextButton(
        onClick = onRotatePrompt,
        modifier =
          Modifier
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tier2_prompt_next_button"),
      ) {
        Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.tier2_prompt_next_button))
      }
    }

    Text(
      text = activePrompt.text,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.testTag("tier2_rotating_prompt_text"),
    )

    OutlinedTextField(
      value = freeTextNoteInput,
      onValueChange = onFreeTextChanged,
      label = { Text(stringResource(R.string.tier2_free_text_label)) },
      placeholder = { Text(stringResource(R.string.tier2_free_text_hint)) },
      minLines = 3,
      maxLines = 6,
      modifier = Modifier.fillMaxWidth().testTag("tier2_free_text_input"),
    )

    if (activePrompt.supportsTopQuestionAction) {
      OutlinedButton(
        onClick = onSetTopQuestionFromPrompt,
        shape = EndoLogButtonShape,
        modifier =
          Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .testTag("tier2_set_top_question_button"),
      ) {
        Text(text = stringResource(R.string.tier2_prompt_set_top_question))
      }
    }

    if (!topQuestionBannerMessage.isNullOrBlank()) {
      Text(
        text = topQuestionBannerMessage,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("tier2_top_question_saved_banner"),
      )
    }

    if (suggestedTags.isNotEmpty()) {
      Text(
        text = stringResource(R.string.tier2_suggested_tags_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.tier2_suggested_tags_helper),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        suggestedTags.forEach { tag ->
          val suffix = tag.label.toTier2TagSuffix()
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Surface(
              onClick = { onConfirmSuggestedTag(tag.label) },
              shape = EndoLogChipShape,
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              modifier =
                Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("tier2_suggested_tag_$suffix"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Add,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "${tag.category.displayLabel}: ${tag.label}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
            IconButton(
              onClick = { onDismissSuggestedTag(tag.label) },
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("tier2_dismiss_tag_$suffix"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss ${tag.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (confirmedTags.isNotEmpty()) {
      Text(
        text = stringResource(R.string.tier2_confirmed_tags_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        confirmedTags.forEach { label ->
          val suffix = label.toTier2TagSuffix()
          Surface(
            onClick = { onRemoveConfirmedTag(label) },
            shape = EndoLogChipShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier =
              Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("tier2_confirmed_tag_$suffix"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(text = label, style = MaterialTheme.typography.labelLarge)
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Remove $label",
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun Tier2CustomQuestionsCard(
  activeQuestions: List<CustomQuestion>,
  answersByQuestionId: Map<String, String>,
  onManageClick: () -> Unit,
  onSaveAnswer: (questionId: String, value: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  EndoLogCard(modifier = modifier.testTag("tier2_custom_questions_card")) {
    Text(
      text = stringResource(R.string.tier2_custom_questions_title),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )

    if (activeQuestions.isEmpty()) {
      Text(
        text = stringResource(R.string.tier2_custom_questions_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("tier2_custom_questions_empty"),
      )
    } else {
      activeQuestions.forEachIndexed { index, question ->
        val currentAnswer = answersByQuestionId[question.id].orEmpty()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = question.promptText,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("tier2_custom_question_prompt_$index"),
          )
          when (question.answerType) {
            CustomAnswerType.YES_NO -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                EndoLogChip(
                  label = stringResource(R.string.checkin_yes),
                  selected = currentAnswer == "Yes",
                  onClick = {
                    val next = if (currentAnswer == "Yes") "" else "Yes"
                    onSaveAnswer(question.id, next)
                  },
                  tag = "tier2_custom_yes_$index",
                  modifier = Modifier.weight(1f),
                )
                EndoLogChip(
                  label = stringResource(R.string.checkin_no),
                  selected = currentAnswer == "No",
                  onClick = {
                    val next = if (currentAnswer == "No") "" else "No"
                    onSaveAnswer(question.id, next)
                  },
                  tag = "tier2_custom_no_$index",
                  modifier = Modifier.weight(1f),
                )
              }
            }
            CustomAnswerType.SCALE_0_10 -> {
              EndoLogScaleSelector(
                title = question.promptText,
                selectedValue = currentAnswer.toIntOrNull(),
                onSelect = { score -> onSaveAnswer(question.id, score.toString()) },
                tagPrefix = "tier2_custom_scale_$index",
                lowLabel = "0 None",
                highLabel = "10 High",
              )
            }
            CustomAnswerType.SHORT_TEXT -> {
              OutlinedTextField(
                value = currentAnswer,
                onValueChange = { onSaveAnswer(question.id, it) },
                placeholder = { Text(stringResource(R.string.tier2_custom_short_answer_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tier2_custom_text_$index"),
              )
            }
          }
        }
      }
    }

    EndoLogSecondaryButton(
      text = "${stringResource(R.string.tier2_custom_questions_manage)} (${activeQuestions.size}/3)",
      onClick = onManageClick,
      tag = "tier2_manage_custom_questions_button",
    )
  }
}

private fun formatDurationSeconds(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return "%02d:%02d".format(mins, secs)
}

private fun String.toTier2TagSuffix(): String =
  lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
