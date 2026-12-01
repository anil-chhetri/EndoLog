package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.MedicationDoseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDoseDao {
  @Query("SELECT * FROM medication_doses ORDER BY takenAt DESC")
  fun observeAll(): Flow<List<MedicationDoseEntity>>

  @Query("SELECT * FROM medication_doses ORDER BY takenAt DESC")
  suspend fun getAll(): List<MedicationDoseEntity>

  @Query("SELECT * FROM medication_doses WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): MedicationDoseEntity?

  @Upsert
  suspend fun upsert(dose: MedicationDoseEntity)

  @Upsert
  suspend fun upsertAll(doses: List<MedicationDoseEntity>)

  @Query("DELETE FROM medication_doses WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM medication_doses")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM medication_doses")
  suspend fun deleteAll()
}
