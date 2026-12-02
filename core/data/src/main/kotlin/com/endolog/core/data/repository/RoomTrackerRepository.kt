package com.endolog.core.data.repository

import androidx.room.withTransaction
import com.endolog.core.data.db.EndoLogDatabase
import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.db.entity.TrackerItemEntity
import com.endolog.core.data.db.entity.TrackerLogEntity
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerLog
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.repository.TrackerRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomTrackerRepository @Inject constructor(
  private val databaseProvider: EndoLogDatabaseProvider,
  private val logger: AppLogger,
) : TrackerRepository {

  private fun db(): EndoLogDatabase = databaseProvider.getDatabase()

  override fun observeAllTrackers(): Flow<List<TrackerItem>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.trackerItemDao().observeAll().map { list -> list.map { it.toDomain() } }
    }

  override fun observeActiveTrackers(): Flow<List<TrackerItem>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.trackerItemDao().observeActive().map { list -> list.map { it.toDomain() } }
    }

  override suspend fun getActiveTrackers(): List<TrackerItem> =
    db().trackerItemDao().getActive().map { it.toDomain() }

  override suspend fun getTrackerById(id: String): TrackerItem? =
    db().trackerItemDao().getById(id)?.toDomain()

  override fun observeLogsByDate(date: LocalDate): Flow<List<TrackerLog>> =
    databaseProvider.observeWhenAvailable(emptyValue = emptyList()) { database ->
      database.trackerLogDao().observeByDate(date).map { list -> list.map { it.toDomain() } }
    }

  override suspend fun upsertTracker(tracker: TrackerItem) {
    db().trackerItemDao().upsert(tracker.toEntity())
    logger.event("tracker_upserted")
  }

  override suspend fun setTrackerActive(
    trackerId: String,
    isActive: Boolean,
    updatedAt: LocalDateTime,
  ) {
    db().trackerItemDao().setActive(id = trackerId, isActive = isActive, updatedAt = updatedAt)
    logger.event("tracker_active_updated", "isActive=$isActive")
  }

  override suspend fun deleteTracker(trackerId: String) {
    db().trackerItemDao().deleteById(trackerId)
    logger.event("tracker_deleted")
  }

  override suspend fun setTrackerStatusForDate(
    trackerId: String,
    date: LocalDate,
    status: TrackerStatus,
    updatedAt: LocalDateTime,
  ) {
    val database = db()
    database.withTransaction {
      val existing = database.trackerLogDao().getByTrackerAndDate(trackerId, date)
      database.trackerLogDao().upsert(
        TrackerLogEntity(
          id = existing?.id ?: UUID.randomUUID().toString(),
          trackerId = trackerId,
          date = date,
          status = status,
          updatedAt = updatedAt,
        ),
      )
    }
    logger.event("tracker_log_updated", "status=${status.name}")
  }

  private fun TrackerItemEntity.toDomain(): TrackerItem =
    TrackerItem(
      id = id,
      title = title,
      scheduledTime = scheduledTime,
      daysOfWeek = daysOfWeek,
      reminderEnabled = reminderEnabled,
      showDetailsInNotification = showDetailsInNotification,
      isActive = isActive,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun TrackerItem.toEntity(): TrackerItemEntity =
    TrackerItemEntity(
      id = id,
      title = title,
      scheduledTime = scheduledTime,
      daysOfWeek = daysOfWeek,
      reminderEnabled = reminderEnabled,
      showDetailsInNotification = showDetailsInNotification,
      isActive = isActive,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun TrackerLogEntity.toDomain(): TrackerLog =
    TrackerLog(
      id = id,
      trackerId = trackerId,
      date = date,
      status = status,
      updatedAt = updatedAt,
    )
}
