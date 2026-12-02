package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.TrackerLogEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerLogDao {
  @Query("SELECT * FROM tracker_logs WHERE date = :date")
  fun observeByDate(date: LocalDate): Flow<List<TrackerLogEntity>>

  @Query("SELECT * FROM tracker_logs WHERE trackerId = :trackerId AND date = :date LIMIT 1")
  suspend fun getByTrackerAndDate(trackerId: String, date: LocalDate): TrackerLogEntity?

  @Query("SELECT * FROM tracker_logs ORDER BY date DESC")
  suspend fun getAll(): List<TrackerLogEntity>

  @Upsert
  suspend fun upsert(log: TrackerLogEntity)

  @Upsert
  suspend fun upsertAll(logs: List<TrackerLogEntity>)

  @Query("DELETE FROM tracker_logs WHERE trackerId = :trackerId AND date = :date")
  suspend fun deleteByTrackerAndDate(trackerId: String, date: LocalDate)

  @Query("SELECT COUNT(*) FROM tracker_logs")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM tracker_logs")
  suspend fun deleteAll()
}
