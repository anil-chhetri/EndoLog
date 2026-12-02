package com.endolog.core.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class TrackerItem(
  val id: String,
  val title: String,
  val scheduledTime: LocalTime,
  val daysOfWeek: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
  val reminderEnabled: Boolean = true,
  val showDetailsInNotification: Boolean = true,
  val isActive: Boolean = true,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
) {
  init {
    require(title.isNotBlank() && title.length <= MAX_TITLE_LENGTH) {
      "Tracker title must be 1..$MAX_TITLE_LENGTH chars."
    }
    require(daysOfWeek.isNotEmpty()) {
      "Tracker must repeat on at least one day of the week."
    }
  }

  fun isScheduledOn(date: LocalDate): Boolean =
    isActive && date.dayOfWeek in daysOfWeek

  companion object {
    const val MAX_TITLE_LENGTH = 80
  }
}

data class TrackerLog(
  val id: String,
  val trackerId: String,
  val date: LocalDate,
  val status: TrackerStatus,
  val updatedAt: LocalDateTime,
)

data class TrackerDayEntry(
  val tracker: TrackerItem,
  val date: LocalDate,
  val status: TrackerStatus,
  val hasSavedLog: Boolean,
)
