package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.signal.BaselineAndFlareAnalyzer
import com.endolog.core.domain.signal.BaselineSignal
import com.endolog.core.domain.signal.FlareEpisode
import com.endolog.core.domain.signal.FlareTriggerReason
import com.endolog.core.domain.signal.InsightsSnapshot
import com.endolog.core.domain.signal.RecurrenceIndicator
import com.endolog.core.domain.signal.RecurrenceIndicatorType
import com.endolog.core.domain.signal.RecurrenceWatchSignal
import com.endolog.core.domain.signal.SideEffectBurdenSignal
import com.endolog.core.domain.signal.TreatmentComparisonSignal
import com.endolog.core.domain.signal.TreatmentWindowMetrics
import com.endolog.core.domain.signal.TriggerAndSideEffectAnalyzer
import com.endolog.core.domain.signal.TriggerCoOccurrenceSignal
import com.example.R
import com.example.ui.InsightsUiState
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogFilterBar
import com.example.ui.components.EndoLogFilterOption
import com.example.ui.components.EndoLogIconBadge
import com.example.ui.components.EndoLogPainBar
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogColors
import com.example.ui.theme.LocalEndoLogSpacing
import com.example.ui.theme.TabularNumberStyle
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

private enum class InsightsFocusFilter {
  ALL,
  BASELINE_FLARES,
  TREATMENTS,
  WATCH_TRIGGERS,
}

@Composable
fun InsightsScreen(
  uiState: InsightsUiState,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  var focusFilter by rememberSaveable { mutableStateOf(InsightsFocusFilter.ALL) }

  AdaptiveScreenContainer(modifier = modifier) {
    when (uiState) {
      InsightsUiState.Loading -> {
        LazyColumn(
          modifier = Modifier.testTag("insights_lazy_column"),
          contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
        ) {
          item(key = "insights_loading") {
            EndoLogCard {
              Text(
                text = stringResource(R.string.insights_loading),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      is InsightsUiState.Loaded -> {
        val snapshot = uiState.snapshot
        val showBaselineAndFlares =
          focusFilter == InsightsFocusFilter.ALL || focusFilter == InsightsFocusFilter.BASELINE_FLARES
        val showTreatments =
          focusFilter == InsightsFocusFilter.ALL || focusFilter == InsightsFocusFilter.TREATMENTS
        val showWatchAndTriggers =
          focusFilter == InsightsFocusFilter.ALL || focusFilter == InsightsFocusFilter.WATCH_TRIGGERS

        LazyColumn(
          modifier = Modifier.testTag("insights_lazy_column"),
          contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
        ) {
          item(key = "insights_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              EndoLogStatusPill(text = stringResource(R.string.m1_build_badge))
              Text(
                text = stringResource(R.string.insights_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = stringResource(R.string.insights_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          item(key = "insights_snapshot_strip") {
            InsightsSnapshotStrip(snapshot = snapshot)
          }

          item(key = "insights_filter_bar") {
            EndoLogFilterBar(
              options =
                listOf(
                  EndoLogFilterOption(
                    value = InsightsFocusFilter.ALL,
                    label = stringResource(R.string.insights_filter_all),
                    tag = "insights_filter_all",
                  ),
                  EndoLogFilterOption(
                    value = InsightsFocusFilter.BASELINE_FLARES,
                    label = stringResource(R.string.insights_filter_baseline_flares),
                    tag = "insights_filter_baseline_flares",
                  ),
                  EndoLogFilterOption(
                    value = InsightsFocusFilter.TREATMENTS,
                    label = stringResource(R.string.insights_filter_treatments),
                    tag = "insights_filter_treatments",
                  ),
                  EndoLogFilterOption(
                    value = InsightsFocusFilter.WATCH_TRIGGERS,
                    label = stringResource(R.string.insights_filter_watch_triggers),
                    tag = "insights_filter_watch_triggers",
                  ),
                ),
              selectedValue = focusFilter,
              onSelect = { focusFilter = it },
            )
          }

          if (showBaselineAndFlares) {
            item(key = "insights_baseline") {
              BaselineSignalCard(baseline = snapshot.baseline)
            }

            item(key = "insights_flares") {
              FlaresSignalCard(flares = snapshot.flares)
            }
          }

          if (showTreatments) {
            item(key = "insights_treatments") {
              TreatmentComparisonsCard(comparisons = snapshot.treatmentComparisons)
            }
          }

          if (showWatchAndTriggers) {
            item(key = "insights_recurrence") {
              RecurrenceWatchCard(recurrenceWatch = snapshot.recurrenceWatch)
            }

            item(key = "insights_triggers") {
              TriggerCoOccurrenceCard(triggers = snapshot.triggerCoOccurrences)
            }

            item(key = "insights_side_effects") {
              SideEffectBurdenCard(sideEffects = snapshot.sideEffectBurdens)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InsightsSnapshotStrip(snapshot: InsightsSnapshot) {
  val extendedColors = LocalEndoLogColors.current
  val baselineText =
    when (val b = snapshot.baseline) {
      is BaselineSignal.Available -> "${BaselineAndFlareAnalyzer.formatOneDecimal(b.averagePain)}/10"
      is BaselineSignal.NotEnoughGoodDays -> "${b.goodDaysCount}/${b.requiredGoodDays}"
    }
  Row(
    modifier = Modifier.fillMaxWidth().testTag("insights_snapshot_strip"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    InsightsMetricTile(
      label = stringResource(R.string.insights_metric_logged_days),
      value = snapshot.totalLoggedDays.toString(),
      borderColor = extendedColors.cardBorder,
      modifier = Modifier.weight(1f),
    )
    InsightsMetricTile(
      label = stringResource(R.string.insights_metric_baseline),
      value = baselineText,
      borderColor = extendedColors.cardBorder,
      modifier = Modifier.weight(1f),
    )
    InsightsMetricTile(
      label = stringResource(R.string.insights_metric_flares),
      value = snapshot.flares.size.toString(),
      borderColor = extendedColors.cardBorder,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun InsightsMetricTile(
  label: String,
  value: String,
  borderColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.semantics(mergeDescendants = true) {},
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = TabularNumberStyle.copy(
          fontSize = MaterialTheme.typography.titleMedium.fontSize,
          fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun InsightsSectionHeader(
  icon: ImageVector,
  title: String,
  badge: String? = null,
) {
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
      EndoLogIconBadge(icon = icon)
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    if (badge != null) {
      EndoLogStatusPill(text = badge)
    }
  }
}

@Composable
private fun BaselineSignalCard(baseline: BaselineSignal) {
  EndoLogCard(modifier = Modifier.testTag("insights_baseline_card")) {
    InsightsSectionHeader(
      icon = Icons.Outlined.Analytics,
      title = stringResource(R.string.insights_baseline_title),
    )

    when (baseline) {
      is BaselineSignal.NotEnoughGoodDays -> {
        Text(
          text = baseline.message,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("insights_baseline_status"),
        )
        Text(
          text =
            stringResource(
              R.string.insights_baseline_progress_format,
              baseline.goodDaysCount,
              baseline.requiredGoodDays,
              baseline.windowDays,
            ),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      is BaselineSignal.Available -> {
        Text(
          text = "${BaselineAndFlareAnalyzer.formatOneDecimal(baseline.averagePain)} / 10",
          style = TabularNumberStyle.copy(
            fontSize = MaterialTheme.typography.headlineSmall.fontSize,
            fontWeight = FontWeight.SemiBold,
          ),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("insights_baseline_value"),
        )
        EndoLogPainBar(painScore = baseline.averagePain.roundToInt())
        Text(
          text =
            stringResource(
              R.string.insights_baseline_available_format,
              baseline.windowDays,
              baseline.goodDaysCount,
            ),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Text(
      text = stringResource(R.string.insights_baseline_body),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun FlaresSignalCard(flares: List<FlareEpisode>) {
  val extendedColors = LocalEndoLogColors.current

  EndoLogCard(modifier = Modifier.testTag("insights_flares_card")) {
    InsightsSectionHeader(
      icon = Icons.Outlined.LocalFireDepartment,
      title = stringResource(R.string.insights_flares_title),
      badge = if (flares.isNotEmpty()) "${flares.size}" else null,
    )

    if (flares.isEmpty()) {
      Text(
        text = stringResource(R.string.insights_flares_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("insights_flares_empty"),
      )
    } else {
      flares.forEachIndexed { index, flare ->
        if (index > 0) {
          HorizontalDivider(color = extendedColors.cardBorder)
        }
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .semantics(mergeDescendants = true) {}
              .testTag("insights_flare_item_$index"),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Started ${flare.startDate}",
              style = TabularNumberStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            EndoLogStatusPill(
              text = flare.statusLabel,
              isPartial = flare.isOngoing,
              isSaved = !flare.isOngoing,
              modifier = Modifier.testTag("insights_flare_status_$index"),
            )
          }

          val reasonText =
            when (flare.triggerReason) {
              FlareTriggerReason.ABOVE_BASELINE ->
                flare.baselineUsed?.let {
                  "2+ points above baseline (${BaselineAndFlareAnalyzer.formatOneDecimal(it)})"
                } ?: "2+ points above baseline"
              FlareTriggerReason.SEVERE_PAIN_IMPAIRED_FUNCTION ->
                "Pain 7+ with limited daily function"
            }

          Text(
            text = "Peak pain ${flare.peakPain}/10 · $reasonText",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (flare.isOver14DayCap) {
            Text(
              text = stringResource(R.string.insights_flare_over_14_cap_note),
              style = MaterialTheme.typography.bodySmall,
              color = extendedColors.caution,
            )
          } else if (flare.endDate != null) {
            Text(
              text = "Returned near baseline on ${flare.endDate} · Recovery: ${flare.statusLabel}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TreatmentComparisonsCard(comparisons: List<TreatmentComparisonSignal>) {
  val extendedColors = LocalEndoLogColors.current

  EndoLogCard(modifier = Modifier.testTag("insights_treatments_card")) {
    InsightsSectionHeader(
      icon = Icons.Outlined.Medication,
      title = stringResource(R.string.insights_treatments_title),
    )

    if (comparisons.isEmpty()) {
      Text(
        text = stringResource(R.string.insights_treatments_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("insights_treatments_empty"),
      )
    } else {
      comparisons.forEachIndexed { index, cmp ->
        if (index > 0) {
          HorizontalDivider(color = extendedColors.cardBorder)
        }
        Column(
          modifier = Modifier.fillMaxWidth().testTag("insights_treatment_item_$index"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "${cmp.treatmentName} (${cmp.dose})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (cmp.endDate != null) {
                "Started ${cmp.startDate} · Stopped ${cmp.endDate}"
              } else {
                "Started ${cmp.startDate} · Active"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (cmp.hasOverlappingTreatmentChange && cmp.overlapWarning != null) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, extendedColors.caution),
              modifier = Modifier.fillMaxWidth().testTag("insights_treatment_overlap_$index"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Info,
                  contentDescription = null,
                  tint = extendedColors.caution,
                  modifier = Modifier.size(18.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = cmp.overlapWarning.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  if (cmp.overlappingTreatmentNames.isNotEmpty()) {
                    Text(
                      text = "Overlapping: ${cmp.overlappingTreatmentNames.joinToString(", ")}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }
            }
          }

          TreatmentWindowRow(
            label = "30 days before",
            metrics = cmp.preWindow,
            tag = "insights_treatment_pre_$index",
          )

          if (cmp.isPostWindowStarted) {
            TreatmentWindowRow(
              label = "Days 30–90 after",
              metrics = cmp.postWindow,
              tag = "insights_treatment_post_$index",
            )
          } else {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth().testTag("insights_treatment_post_$index"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Days 30–90 after",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${cmp.postWindow.sampleSizeLabel} · Window starts ${cmp.postWindowStartDate}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TreatmentWindowRow(
  label: String,
  metrics: TreatmentWindowMetrics,
  tag: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = MaterialTheme.shapes.small,
    modifier = Modifier.fillMaxWidth().testTag(tag),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = metrics.sampleSizeLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      val painText =
        metrics.avgPain?.let { "${BaselineAndFlareAnalyzer.formatOneDecimal(it)}/10" } ?: "—"
      val recoveryText =
        metrics.avgFlareRecoveryHours?.let {
          BaselineAndFlareAnalyzer.formatRecoveryDuration(it.toLong())
        } ?: "—"

      Text(
        text = "Avg pain: $painText · Good days: ${metrics.goodDays} · Lost-function days: ${metrics.lostFunctionDays} · Avg recovery: $recoveryText",
        style = TabularNumberStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun RecurrenceWatchCard(recurrenceWatch: RecurrenceWatchSignal) {
  val extendedColors = LocalEndoLogColors.current

  EndoLogCard(modifier = Modifier.testTag("insights_recurrence_card")) {
    InsightsSectionHeader(
      icon = Icons.Outlined.MonitorHeart,
      title = stringResource(R.string.insights_recurrence_title),
      badge =
        if (recurrenceWatch.hasAnyObservedIndicator) {
          stringResource(R.string.insights_recurrence_badge_observed)
        } else {
          null
        },
    )

    if (recurrenceWatch.latestSurgeryDate != null) {
      val baselineNote =
        recurrenceWatch.preSurgeryBaselinePain?.let { " · Frozen pre-op baseline pain: $it/10" }.orEmpty()
      Text(
        text = "Anchored to ${recurrenceWatch.latestSurgeryProcedure ?: "surgery"} (${recurrenceWatch.latestSurgeryDate})$baselineNote",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    Text(
      text = stringResource(R.string.insights_recurrence_helper),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    recurrenceWatch.indicators.forEachIndexed { index, indicator ->
      if (index > 0) {
        HorizontalDivider(color = extendedColors.cardBorder)
      }
      Column(
        modifier = Modifier.fillMaxWidth().testTag("insights_recurrence_item_$index"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = indicator.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          if (indicator.isObserved) {
            EndoLogStatusPill(
              text = stringResource(R.string.insights_indicator_observed),
              isPartial = true,
            )
          }
        }
        Text(
          text = indicator.detail,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun TriggerCoOccurrenceCard(triggers: List<TriggerCoOccurrenceSignal>) {
  val extendedColors = LocalEndoLogColors.current

  EndoLogCard(modifier = Modifier.testTag("insights_triggers_card")) {
    InsightsSectionHeader(
      icon = Icons.AutoMirrored.Outlined.Label,
      title = stringResource(R.string.insights_triggers_title),
    )

    Text(
      text = stringResource(R.string.insights_triggers_helper),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (triggers.isEmpty()) {
      Text(
        text = stringResource(R.string.insights_triggers_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("insights_triggers_empty"),
      )
    } else {
      triggers.forEachIndexed { index, trigger ->
        if (index > 0) {
          HorizontalDivider(color = extendedColors.cardBorder)
        }
        Column(
          modifier = Modifier.fillMaxWidth().testTag("insights_trigger_item_$index"),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = trigger.tag,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = trigger.summaryText,
            style = TabularNumberStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SideEffectBurdenCard(sideEffects: List<SideEffectBurdenSignal>) {
  val extendedColors = LocalEndoLogColors.current

  EndoLogCard(modifier = Modifier.testTag("insights_side_effects_card")) {
    InsightsSectionHeader(
      icon = Icons.Outlined.ReportProblem,
      title = stringResource(R.string.insights_side_effects_title),
    )

    Text(
      text = stringResource(R.string.insights_side_effects_helper),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (sideEffects.isEmpty()) {
      Text(
        text = stringResource(R.string.insights_side_effects_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("insights_side_effects_empty"),
      )
    } else {
      sideEffects.forEachIndexed { index, item ->
        if (index > 0) {
          HorizontalDivider(color = extendedColors.cardBorder)
        }
        Column(
          modifier = Modifier.fillMaxWidth().testTag("insights_side_effect_item_$index"),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${TriggerAndSideEffectAnalyzer.sideEffectDisplayLabel(item.sideEffectType)} · ${item.treatmentName}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = item.summaryText,
            style = TabularNumberStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private fun sampleInsightsSnapshot(): InsightsSnapshot {
  val today = LocalDate.of(2026, 12, 1)
  return InsightsSnapshot(
    asOfDate = today,
    totalLoggedDays = 34,
    baseline = BaselineSignal.Available(averagePain = 2.4, goodDaysCount = 14, windowDays = 30),
    flares =
      listOf(
        FlareEpisode(
          id = "flare_1",
          startDate = today.minusDays(8),
          startTimestamp = LocalDateTime.of(today.minusDays(8), java.time.LocalTime.of(9, 0)),
          endDate = today.minusDays(6),
          endTimestamp = LocalDateTime.of(today.minusDays(6), java.time.LocalTime.of(9, 0)),
          peakPain = 7,
          baselineUsed = 2.4,
          triggerReason = FlareTriggerReason.ABOVE_BASELINE,
          isOngoing = false,
          isOver14DayCap = false,
          recoveryHours = 48L,
          statusLabel = "2 days",
        ),
      ),
    treatmentComparisons =
      listOf(
        TreatmentComparisonSignal(
          treatmentId = "tx-1",
          treatmentName = "Dienogest",
          dose = "2 mg daily",
          startDate = today.minusDays(65),
          endDate = null,
          isActive = true,
          preWindow =
            TreatmentWindowMetrics(
              loggedDays = 18,
              avgPain = 6.2,
              lostFunctionDays = 7,
              goodDays = 3,
              avgFlareRecoveryHours = 72.0,
              sampleSizeLabel = "Based on 18 logged days",
            ),
          postWindow =
            TreatmentWindowMetrics(
              loggedDays = 22,
              avgPain = 3.1,
              lostFunctionDays = 2,
              goodDays = 14,
              avgFlareRecoveryHours = 48.0,
              sampleSizeLabel = "Based on 22 logged days",
            ),
          postWindowStartDate = today.minusDays(35),
          postWindowEndDate = today.plusDays(25),
          isPostWindowStarted = true,
          hasOverlappingTreatmentChange = true,
          overlappingTreatmentNames = listOf("Pelvic Physio"),
          overlapWarning = TreatmentComparisonSignal.OVERLAP_WARNING_TEXT,
        ),
      ),
    recurrenceWatch =
      RecurrenceWatchSignal(
        latestSurgeryDate = today.minusDays(120),
        latestSurgeryProcedure = "Excision laparoscopy",
        preSurgeryBaselinePain = 7,
        hasAnyObservedIndicator = false,
        indicators =
          listOf(
            RecurrenceIndicator(
              type = RecurrenceIndicatorType.PAIN_TRENDING_TO_PRE_SURGERY_BASELINE,
              isObserved = false,
              title = "Pain vs pre-surgery baseline",
              detail = "Recent pain (avg 3.1/10 across 22 logged days) remains below your pre-surgery baseline (7/10).",
              sampleDays = 22,
            ),
          ),
      ),
    triggerCoOccurrences =
      listOf(
        TriggerCoOccurrenceSignal(
          tag = "Poor sleep",
          preFlareCount = 2,
          totalFlaresEvaluated = 3,
          occurrenceCount = 2,
          summaryText = "Often seen before flares · 2 of 3 flares (72h window)",
        ),
      ),
    sideEffectBurdens =
      listOf(
        SideEffectBurdenSignal(
          treatmentId = "tx-1",
          treatmentName = "Dienogest",
          treatmentStartDate = today.minusDays(65),
          sideEffectType = SideEffectType.HEADACHE,
          eventCount = 4,
          distinctDays = 4,
          persistenceSpanDays = 18,
          avgSeverity = 3.2,
          maxSeverity = 4,
          burdenScore = 79.2,
          summaryText = "4 logs across 18 days · avg severity 3.2/5 (since 2026-09-27)",
        ),
      ),
  )
}

@Preview(showBackground = true, name = "Insights - Light")
@Composable
private fun InsightsScreenLightPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      InsightsScreen(uiState = InsightsUiState.Loaded(sampleInsightsSnapshot()))
    }
  }
}

@Preview(showBackground = true, name = "Insights - Flare Mode")
@Composable
private fun InsightsScreenFlarePreview() {
  EndoLogTheme(flareMode = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      InsightsScreen(uiState = InsightsUiState.Loaded(sampleInsightsSnapshot()))
    }
  }
}

@Preview(showBackground = true, fontScale = 1.3f, name = "Insights - 1.3x Font")
@Composable
private fun InsightsScreenLargeFontPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      InsightsScreen(uiState = InsightsUiState.Loaded(sampleInsightsSnapshot()))
    }
  }
}
