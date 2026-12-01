package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.PhysioLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhysioLogDao {
  @Query("SELECT * FROM physio_logs ORDER BY date DESC")
  fun observeAll(): Flow<List<PhysioLogEntity>>

  @Query("SELECT * FROM physio_logs ORDER BY date DESC")
  suspend fun getAll(): List<PhysioLogEntity>

  @Query("SELECT * FROM physio_logs WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): PhysioLogEntity?

  @Upsert
  suspend fun upsert(log: PhysioLogEntity)

  @Upsert
  suspend fun upsertAll(logs: List<PhysioLogEntity>)

  @Query("DELETE FROM physio_logs WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM physio_logs")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM physio_logs")
  suspend fun deleteAll()
}
