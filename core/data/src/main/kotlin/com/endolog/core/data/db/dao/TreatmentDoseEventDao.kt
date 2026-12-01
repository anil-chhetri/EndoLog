package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.TreatmentDoseEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TreatmentDoseEventDao {
  @Query("SELECT * FROM treatment_dose_events ORDER BY date DESC, recordedAt DESC")
  fun observeAll(): Flow<List<TreatmentDoseEventEntity>>

  @Query("SELECT * FROM treatment_dose_events WHERE treatmentId = :treatmentId ORDER BY date DESC")
  fun observeByTreatment(treatmentId: String): Flow<List<TreatmentDoseEventEntity>>

  @Query("SELECT * FROM treatment_dose_events ORDER BY date DESC")
  suspend fun getAll(): List<TreatmentDoseEventEntity>

  @Upsert
  suspend fun upsert(event: TreatmentDoseEventEntity)

  @Upsert
  suspend fun upsertAll(events: List<TreatmentDoseEventEntity>)

  @Query("DELETE FROM treatment_dose_events WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM treatment_dose_events")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM treatment_dose_events")
  suspend fun deleteAll()
}
