package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.SideEffectEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SideEffectEventDao {
  @Query("SELECT * FROM side_effect_events ORDER BY date DESC, createdAt DESC")
  fun observeAll(): Flow<List<SideEffectEventEntity>>

  @Query("SELECT * FROM side_effect_events WHERE treatmentId = :treatmentId ORDER BY date DESC")
  fun observeByTreatment(treatmentId: String): Flow<List<SideEffectEventEntity>>

  @Query("SELECT * FROM side_effect_events ORDER BY date DESC")
  suspend fun getAll(): List<SideEffectEventEntity>

  @Upsert
  suspend fun upsert(event: SideEffectEventEntity)

  @Upsert
  suspend fun upsertAll(events: List<SideEffectEventEntity>)

  @Query("DELETE FROM side_effect_events WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM side_effect_events")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM side_effect_events")
  suspend fun deleteAll()
}
