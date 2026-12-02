package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.TrackerItemEntity
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerItemDao {
  @Query("SELECT * FROM tracker_items ORDER BY scheduledTime ASC, title ASC")
  fun observeAll(): Flow<List<TrackerItemEntity>>

  @Query("SELECT * FROM tracker_items WHERE isActive = 1 ORDER BY scheduledTime ASC, title ASC")
  fun observeActive(): Flow<List<TrackerItemEntity>>

  @Query("SELECT * FROM tracker_items WHERE isActive = 1 ORDER BY scheduledTime ASC, title ASC")
  suspend fun getActive(): List<TrackerItemEntity>

  @Query("SELECT * FROM tracker_items WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): TrackerItemEntity?

  @Query("SELECT * FROM tracker_items ORDER BY scheduledTime ASC, title ASC")
  suspend fun getAll(): List<TrackerItemEntity>

  @Upsert
  suspend fun upsert(item: TrackerItemEntity)

  @Upsert
  suspend fun upsertAll(items: List<TrackerItemEntity>)

  @Query("UPDATE tracker_items SET isActive = :isActive, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setActive(id: String, isActive: Boolean, updatedAt: LocalDateTime)

  @Query("DELETE FROM tracker_items WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM tracker_items")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM tracker_items")
  suspend fun deleteAll()
}
