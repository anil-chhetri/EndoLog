package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.endolog.core.domain.checkin.CalendarDayStatus
import com.example.R
import com.example.ui.theme.EndoLogButtonShape
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.TabularNumberStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MONTH_YEAR_FORMATTER: DateTimeFormatter =
  DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

private val ACCESSIBLE_DATE_FORMATTER: DateTimeFormatter =
  DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckInCalendarCard(
  todayDate: LocalDate,
  selectedDate: LocalDate,
  visibleMonth: YearMonth,
  loggedDaysByDate: Map<LocalDate, CalendarDayStatus>,
  onSelectDate: (LocalDate) -> Unit,
  onSelectToday: () -> Unit,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentMonth = YearMonth.from(todayDate)
  val canGoNextMonth = visibleMonth.isBefore(currentMonth)
  val showTodayShortcut = selectedDate != todayDate || visibleMonth != currentMonth

  val calendarWeeks = remember(visibleMonth) { buildMonthWeeks(visibleMonth) }
  val loggedCountInMonth =
    remember(visibleMonth, loggedDaysByDate) {
      loggedDaysByDate.keys.count { YearMonth.from(it) == visibleMonth }
    }
  var isExpanded by rememberSaveable { mutableStateOf(true) }

  EndoLogCard(modifier = modifier.testTag("checkin_calendar_card")) {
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
        EndoLogIconBadge(icon = Icons.Outlined.CalendarMonth)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.checkin_calendar_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.checkin_calendar_month_summary, loggedCountInMonth),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("checkin_calendar_month_summary"),
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showTodayShortcut) {
          OutlinedButton(
            onClick = onSelectToday,
            shape = EndoLogButtonShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier
                .defaultMinSize(minHeight = 48.dp)
                .minimumInteractiveComponentSize()
                .testTag("checkin_calendar_today_button"),
          ) {
            Text(
              text = stringResource(R.string.checkin_calendar_today_action),
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }
        TextButton(
          onClick = { isExpanded = !isExpanded },
          modifier =
            Modifier
              .defaultMinSize(minHeight = 48.dp)
              .minimumInteractiveComponentSize()
              .testTag("checkin_calendar_toggle_button"),
        ) {
          Text(
            text = stringResource(if (isExpanded) R.string.checkin_calendar_hide else R.string.checkin_calendar_show),
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }

    if (isExpanded) {
      Text(
        text = stringResource(R.string.checkin_calendar_helper),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onPreviousMonth,
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .testTag("checkin_calendar_prev_month"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.checkin_calendar_prev_month_cd),
          )
        }

        Text(
          text = visibleMonth.format(MONTH_YEAR_FORMATTER),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("checkin_calendar_month_label"),
        )

        IconButton(
          onClick = onNextMonth,
          enabled = canGoNextMonth,
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .testTag("checkin_calendar_next_month"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = stringResource(R.string.checkin_calendar_next_month_cd),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        DayOfWeek.entries.forEach { dayOfWeek ->
          Text(
            text = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        calendarWeeks.forEach { week ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            week.forEach { date ->
              if (date == null) {
                Spacer(modifier = Modifier.weight(1f).height(48.dp))
              } else {
                val dayStatus = loggedDaysByDate[date]
                val isFuture = date.isAfter(todayDate)
                val isToday = date == todayDate
                val isSelected = date == selectedDate
                CalendarDayCell(
                  date = date,
                  status = dayStatus,
                  isToday = isToday,
                  isSelected = isSelected,
                  isFuture = isFuture,
                  onClick = { onSelectDate(date) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CalendarLegendItem(
          dotColor = MaterialTheme.colorScheme.primary,
          label = stringResource(R.string.checkin_calendar_legend_saved),
        )
        CalendarLegendItem(
          dotColor = MaterialTheme.colorScheme.secondary,
          label = stringResource(R.string.checkin_calendar_legend_partial),
        )
        CalendarLegendItem(
          dotColor = MaterialTheme.colorScheme.error,
          label = stringResource(R.string.checkin_calendar_legend_flare),
        )
      }
    }
  }
}

@Composable
private fun CalendarDayCell(
  date: LocalDate,
  status: CalendarDayStatus?,
  isToday: Boolean,
  isSelected: Boolean,
  isFuture: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerColor =
    when {
      isSelected -> MaterialTheme.colorScheme.primary
      isFuture -> Color.Transparent
      status != null -> MaterialTheme.colorScheme.surfaceVariant
      isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else -> Color.Transparent
    }
  val contentColor =
    when {
      isSelected -> MaterialTheme.colorScheme.onPrimary
      isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
      else -> MaterialTheme.colorScheme.onSurface
    }
  val border =
    when {
      isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
      isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      status != null && !isFuture -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
      else -> null
    }
  val indicatorColor =
    when {
      status == null || isFuture -> null
      isSelected -> MaterialTheme.colorScheme.onPrimary
      status.isFlare -> MaterialTheme.colorScheme.error
      status.isPartial -> MaterialTheme.colorScheme.secondary
      else -> MaterialTheme.colorScheme.primary
    }

  val statusDescription =
    when {
      isFuture -> "Unavailable future date"
      status == null -> "Not logged"
      status.isFlare && status.isPartial -> "Partial flare log"
      status.isFlare -> "Saved flare log"
      status.isPartial -> "Partial log"
      else -> "Saved log"
    }
  val fullDescription =
    buildString {
      append(date.format(ACCESSIBLE_DATE_FORMATTER))
      if (isToday) append(", Today")
      append(", ")
      append(statusDescription)
    }

  Surface(
    onClick = onClick,
    enabled = !isFuture,
    shape = EndoLogButtonShape,
    color = containerColor,
    contentColor = contentColor,
    border = border,
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .semantics {
          role = Role.Button
          selected = isSelected
          contentDescription = fullDescription
        }
        .testTag("checkin_calendar_day_$date"),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = date.dayOfMonth.toString(),
        maxLines = 1,
        softWrap = false,
        style =
          TabularNumberStyle.copy(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
          ),
      )
      Spacer(modifier = Modifier.height(3.dp))
      if (indicatorColor != null) {
        Box(
          modifier =
            Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(indicatorColor),
        )
      } else {
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}

@Composable
private fun CalendarLegendItem(
  dotColor: Color,
  label: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(dotColor),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private fun buildMonthWeeks(month: YearMonth): List<List<LocalDate?>> {
  val firstDay = month.atDay(1)
  val leadingEmpty = firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value
  val cells = mutableListOf<LocalDate?>()
  repeat(leadingEmpty) { cells.add(null) }
  for (day in 1..month.lengthOfMonth()) {
    cells.add(month.atDay(day))
  }
  while (cells.size % 7 != 0) {
    cells.add(null)
  }
  return cells.chunked(7)
}

@Preview(showBackground = true, name = "Check-In Calendar Light")
@Composable
private fun CheckInCalendarCardLightPreview() {
  val today = LocalDate.of(2026, 11, 30)
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      CheckInCalendarCard(
        todayDate = today,
        selectedDate = today.minusDays(2),
        visibleMonth = YearMonth.from(today),
        loggedDaysByDate =
          mapOf(
            today.minusDays(4) to CalendarDayStatus(today.minusDays(4), 3, isPartial = false, isFlare = false),
            today.minusDays(2) to CalendarDayStatus(today.minusDays(2), 8, isPartial = false, isFlare = true),
            today.minusDays(1) to CalendarDayStatus(today.minusDays(1), 5, isPartial = true, isFlare = false),
          ),
        onSelectDate = {},
        onSelectToday = {},
        onPreviousMonth = {},
        onNextMonth = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}

@Preview(showBackground = true, name = "Check-In Calendar Flare")
@Composable
private fun CheckInCalendarCardFlarePreview() {
  val today = LocalDate.of(2026, 11, 30)
  EndoLogTheme(flareMode = true) {
    Surface(color = MaterialTheme.colorScheme.background) {
      CheckInCalendarCard(
        todayDate = today,
        selectedDate = today,
        visibleMonth = YearMonth.from(today),
        loggedDaysByDate =
          mapOf(
            today to CalendarDayStatus(today, 7, isPartial = true, isFlare = true),
          ),
        onSelectDate = {},
        onSelectToday = {},
        onPreviousMonth = {},
        onNextMonth = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
