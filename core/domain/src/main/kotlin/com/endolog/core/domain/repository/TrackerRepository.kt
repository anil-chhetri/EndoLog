package com.endolog.core.domain.repository

import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerLog
import com.endolog.core.domain.model.TrackerStatus
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

interface TrackerRepository {
  fun observeAllTrackers(): Flow<List<TrackerItem>>

  fun observeActiveTrackers(): Flow<List<TrackerItem>>

  suspend fun getActiveTrackers(): List<TrackerItem>

  suspend fun getTrackerById(id: String): TrackerItem?

  fun observeLogsByDate(date: LocalDate): Flow<List<TrackerLog>>

  suspend fun upsertTracker(tracker: TrackerItem)

  suspend fun setTrackerActive(
    trackerId: String,
    isActive: Boolean,
    updatedAt: LocalDateTime,
  )

  suspend fun deleteTracker(trackerId: String)

  suspend fun setTrackerStatusForDate(
    trackerId: String,
    date: LocalDate,
    status: TrackerStatus,
    updatedAt: LocalDateTime,
  )
}
