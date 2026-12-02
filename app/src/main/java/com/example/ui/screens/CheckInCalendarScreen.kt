package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.endolog.core.domain.checkin.CalendarDayStatus
import com.example.R
import com.example.ui.CheckInUiState
import com.example.ui.components.CheckInCalendarCard
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogIconBadge
import com.example.ui.components.EndoLogPrimaryButton
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogStatusPill
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogSpacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CheckInCalendarScreen(
  uiState: CheckInUiState,
  onSelectDateAndOpenLog: (LocalDate) -> Unit,
  onSelectTodayAndOpenLog: () -> Unit,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onOpenSelectedDayLog: () -> Unit,
  onBackToCheckIn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  val isSelectedToday = uiState.selectedDate == uiState.todayDate
  val selectedDateLabel =
    uiState.selectedDate.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy"))
  val selectedDaySummary = buildSelectedDayReviewSummary(uiState.selectedCheckIn)

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("checkin_calendar_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "calendar_intro") {
        EndoLogCard(isHero = true) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            EndoLogIconBadge(icon = Icons.Outlined.CalendarMonth)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.checkin_calendar_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.checkin_calendar_screen_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item(key = "calendar_month_grid") {
        CheckInCalendarCard(
          todayDate = uiState.todayDate,
          selectedDate = uiState.selectedDate,
          visibleMonth = uiState.visibleMonth,
          loggedDaysByDate = uiState.loggedDaysByDate,
          onSelectDate = onSelectDateAndOpenLog,
          onSelectToday = onSelectTodayAndOpenLog,
          onPreviousMonth = onPreviousMonth,
          onNextMonth = onNextMonth,
        )
      }

      item(key = "calendar_selected_day_summary") {
        EndoLogCard(modifier = Modifier.testTag("checkin_calendar_selected_summary_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              EndoLogIconBadge(icon = Icons.Outlined.EditCalendar)
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = stringResource(R.string.checkin_calendar_selected_day_heading),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = selectedDateLabel,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
            EndoLogStatusPill(
              text =
                stringResource(
                  if (isSelectedToday) R.string.checkin_window_today_badge
                  else R.string.checkin_window_past_badge,
                ),
              isSaved = isSelectedToday,
              isPartial = !isSelectedToday,
            )
          }

          Text(
            text =
              selectedDaySummary
                ?: stringResource(R.string.checkin_calendar_empty_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("checkin_calendar_selected_day_summary_text"),
          )

          EndoLogPrimaryButton(
            text = stringResource(R.string.checkin_calendar_open_selected, selectedDateLabel),
            onClick = onOpenSelectedDayLog,
            tag = "checkin_calendar_open_log_button",
          )
        }
      }

      item(key = "calendar_back_button") {
        EndoLogSecondaryButton(
          text = stringResource(R.string.checkin_calendar_back_to_log),
          onClick = onBackToCheckIn,
          tag = "checkin_calendar_back_button",
        )
      }
    }
  }
}

@Preview(showBackground = true, name = "Check-In Calendar Screen")
@Composable
private fun CheckInCalendarScreenPreview() {
  val today = LocalDate.of(2026, 12, 2)
  EndoLogTheme(flareMode = false) {
    CheckInCalendarScreen(
      uiState =
        CheckInUiState(
          todayDate = today,
          selectedDate = today.minusDays(1),
          visibleMonth = YearMonth.from(today),
          loggedDaysByDate =
            mapOf(
              today.minusDays(2) to CalendarDayStatus(today.minusDays(2), 4, isPartial = false, isFlare = false),
              today.minusDays(1) to CalendarDayStatus(today.minusDays(1), 8, isPartial = false, isFlare = true),
            ),
        ),
      onSelectDateAndOpenLog = {},
      onSelectTodayAndOpenLog = {},
      onPreviousMonth = {},
      onNextMonth = {},
      onOpenSelectedDayLog = {},
      onBackToCheckIn = {},
    )
  }
}
