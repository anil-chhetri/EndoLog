package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.TreatmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TreatmentDao {
  @Query("SELECT * FROM treatments ORDER BY startDate DESC")
  fun observeAll(): Flow<List<TreatmentEntity>>

  @Query("SELECT * FROM treatments ORDER BY startDate DESC")
  suspend fun getAll(): List<TreatmentEntity>

  @Query("SELECT * FROM treatments WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): TreatmentEntity?

  @Upsert
  suspend fun upsert(treatment: TreatmentEntity)

  @Upsert
  suspend fun upsertAll(treatments: List<TreatmentEntity>)

  @Query("DELETE FROM treatments WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM treatments")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM treatments")
  suspend fun deleteAll()
}
