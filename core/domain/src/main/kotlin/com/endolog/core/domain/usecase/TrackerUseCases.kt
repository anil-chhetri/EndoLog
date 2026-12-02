package com.endolog.core.domain.usecase

import com.endolog.core.domain.model.TrackerDayEntry
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.TrackerRepository
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

sealed interface SaveTrackerResult {
  data class Saved(val tracker: TrackerItem) : SaveTrackerResult

  data class ValidationError(val reason: String) : SaveTrackerResult
}

object TrackerEntryResolver {
  fun resolveForDate(
    trackers: List<TrackerItem>,
    logsForDate: Map<String, TrackerStatus>,
    targetDate: LocalDate,
    todayDate: LocalDate,
  ): List<TrackerDayEntry> =
    trackers
      .filter { item ->
        val hasSavedLog = logsForDate.containsKey(item.id)
        item.isScheduledOn(targetDate) || hasSavedLog
      }
      .sortedWith(compareBy<TrackerItem> { it.scheduledTime }.thenBy { it.title.lowercase() })
      .map { item ->
        val savedStatus = logsForDate[item.id]
        val defaultStatus =
          if (targetDate == todayDate) {
            TrackerStatus.NOT_TAKEN
          } else {
            TrackerStatus.BLANK
          }
        TrackerDayEntry(
          tracker = item,
          date = targetDate,
          status = savedStatus ?: defaultStatus,
          hasSavedLog = savedStatus != null,
        )
      }
}

class ObserveTrackersForDateUseCase(
  private val repository: TrackerRepository,
  private val clock: Clock,
) {
  operator fun invoke(date: LocalDate): Flow<List<TrackerDayEntry>> =
    combine(
      repository.observeAllTrackers(),
      repository.observeLogsByDate(date),
    ) { trackers, logs ->
      val logsByTrackerId = logs.associate { it.trackerId to it.status }
      TrackerEntryResolver.resolveForDate(
        trackers = trackers,
        logsForDate = logsByTrackerId,
        targetDate = date,
        todayDate = LocalDate.now(clock),
      )
    }
}

class ObserveAllTrackersUseCase(
  private val repository: TrackerRepository,
) {
  operator fun invoke(): Flow<List<TrackerItem>> = repository.observeAllTrackers()
}

class SaveTrackerUseCase(
  private val repository: TrackerRepository,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    existingId: String? = null,
    title: String,
    scheduledTime: LocalTime,
    daysOfWeek: Set<DayOfWeek>,
    reminderEnabled: Boolean,
    showDetailsInNotification: Boolean,
    isActive: Boolean = true,
  ): SaveTrackerResult {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) {
      return SaveTrackerResult.ValidationError("Enter a tracker name (for example, Vitamin B).")
    }
    if (trimmed.length > TrackerItem.MAX_TITLE_LENGTH) {
      return SaveTrackerResult.ValidationError(
        "Tracker name must be ${TrackerItem.MAX_TITLE_LENGTH} characters or fewer.",
      )
    }
    if (daysOfWeek.isEmpty()) {
      return SaveTrackerResult.ValidationError("Select at least one day of the week.")
    }

    val now = LocalDateTime.now(clock)
    val existing = existingId?.let { repository.getTrackerById(it) }
    val item =
      TrackerItem(
        id = existing?.id ?: UUID.randomUUID().toString(),
        title = trimmed,
        scheduledTime = scheduledTime,
        daysOfWeek = daysOfWeek,
        reminderEnabled = reminderEnabled,
        showDetailsInNotification = showDetailsInNotification,
        isActive = isActive,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    repository.upsertTracker(item)
    return SaveTrackerResult.Saved(item)
  }
}

class SetTrackerStatusForDateUseCase(
  private val repository: TrackerRepository,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    trackerId: String,
    date: LocalDate,
    status: TrackerStatus,
  ) {
    repository.setTrackerStatusForDate(
      trackerId = trackerId,
      date = date,
      status = status,
      updatedAt = LocalDateTime.now(clock),
    )
  }
}

class ToggleTrackerActiveUseCase(
  private val repository: TrackerRepository,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    trackerId: String,
    isActive: Boolean,
  ) {
    repository.setTrackerActive(
      trackerId = trackerId,
      isActive = isActive,
      updatedAt = LocalDateTime.now(clock),
    )
  }
}

class DeleteTrackerUseCase(
  private val repository: TrackerRepository,
) {
  suspend operator fun invoke(trackerId: String) {
    repository.deleteTracker(trackerId)
  }
}

class SetShowTrackerNotificationDetailsUseCase(
  private val preferencesRepository: AppPreferencesRepository,
) {
  suspend operator fun invoke(showDetails: Boolean) {
    preferencesRepository.setShowTrackerNotificationDetails(showDetails)
  }
}
