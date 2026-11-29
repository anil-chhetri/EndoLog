package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.LifeEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeEventDao {
  @Query("SELECT * FROM life_events ORDER BY date DESC")
  fun observeAll(): Flow<List<LifeEventEntity>>

  @Query("SELECT * FROM life_events ORDER BY date DESC")
  suspend fun getAll(): List<LifeEventEntity>

  @Upsert
  suspend fun upsert(event: LifeEventEntity)

  @Upsert
  suspend fun upsertAll(events: List<LifeEventEntity>)

  @Query("DELETE FROM life_events WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM life_events")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM life_events")
  suspend fun deleteAll()
}
