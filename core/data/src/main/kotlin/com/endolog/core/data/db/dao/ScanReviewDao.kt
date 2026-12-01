package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.ScanReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanReviewDao {
  @Query("SELECT * FROM scan_reviews ORDER BY date DESC")
  fun observeAll(): Flow<List<ScanReviewEntity>>

  @Query("SELECT * FROM scan_reviews ORDER BY date DESC")
  suspend fun getAll(): List<ScanReviewEntity>

  @Query("SELECT * FROM scan_reviews WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ScanReviewEntity?

  @Upsert
  suspend fun upsert(scanReview: ScanReviewEntity)

  @Upsert
  suspend fun upsertAll(scanReviews: List<ScanReviewEntity>)

  @Query("DELETE FROM scan_reviews WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM scan_reviews")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM scan_reviews")
  suspend fun deleteAll()
}
