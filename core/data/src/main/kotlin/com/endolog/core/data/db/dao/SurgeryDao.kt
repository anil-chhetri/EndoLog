package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.SurgeryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SurgeryDao {
  @Query("SELECT * FROM surgeries ORDER BY date DESC")
  fun observeAll(): Flow<List<SurgeryEntity>>

  @Query("SELECT * FROM surgeries ORDER BY date DESC")
  suspend fun getAll(): List<SurgeryEntity>

  @Query("SELECT * FROM surgeries WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): SurgeryEntity?

  @Upsert
  suspend fun upsert(surgery: SurgeryEntity)

  @Upsert
  suspend fun upsertAll(surgeries: List<SurgeryEntity>)

  @Query("DELETE FROM surgeries WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM surgeries")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM surgeries")
  suspend fun deleteAll()
}
