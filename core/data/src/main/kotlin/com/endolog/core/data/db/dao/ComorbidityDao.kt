package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.ComorbidityEntity
import com.endolog.core.domain.model.ComorbidityType
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface ComorbidityDao {
  @Query("SELECT * FROM comorbidities ORDER BY date DESC, conditionType ASC")
  fun observeAll(): Flow<List<ComorbidityEntity>>

  @Query("SELECT * FROM comorbidities WHERE date = :date ORDER BY conditionType ASC")
  fun observeByDate(date: LocalDate): Flow<List<ComorbidityEntity>>

  @Query("SELECT * FROM comorbidities WHERE date = :date AND conditionType = :conditionType LIMIT 1")
  suspend fun getByDateAndCondition(
    date: LocalDate,
    conditionType: ComorbidityType,
  ): ComorbidityEntity?

  @Query("SELECT * FROM comorbidities ORDER BY date DESC")
  suspend fun getAll(): List<ComorbidityEntity>

  @Upsert
  suspend fun upsert(comorbidity: ComorbidityEntity)

  @Upsert
  suspend fun upsertAll(comorbidities: List<ComorbidityEntity>)

  @Query("DELETE FROM comorbidities WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM comorbidities")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM comorbidities")
  suspend fun deleteAll()
}
