package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.CheckInEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {
  @Query("SELECT * FROM check_ins ORDER BY date DESC")
  fun observeAll(): Flow<List<CheckInEntity>>

  @Query("SELECT * FROM check_ins ORDER BY date DESC")
  suspend fun getAll(): List<CheckInEntity>

  @Query("SELECT * FROM check_ins WHERE date = :date LIMIT 1")
  fun observeByDate(date: LocalDate): Flow<CheckInEntity?>

  @Query("SELECT * FROM check_ins ORDER BY date DESC LIMIT 1")
  fun observeMostRecent(): Flow<CheckInEntity?>

  @Query("SELECT * FROM check_ins WHERE date = :date LIMIT 1")
  suspend fun getByDate(date: LocalDate): CheckInEntity?

  @Query(
    "SELECT overallPain FROM check_ins WHERE date < :beforeDate AND overallPain IS NOT NULL ORDER BY date DESC LIMIT 1",
  )
  suspend fun getMostRecentPainBefore(beforeDate: LocalDate): Int?

  @Upsert
  suspend fun upsert(checkIn: CheckInEntity)

  @Upsert
  suspend fun upsertAll(checkIns: List<CheckInEntity>)

  @Query("DELETE FROM check_ins WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM check_ins")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM check_ins")
  suspend fun deleteAll()
}
