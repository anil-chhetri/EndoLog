package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.CustomAnswerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomAnswerDao {
  @Query("SELECT * FROM custom_answers WHERE checkInId = :checkInId")
  fun observeByCheckIn(checkInId: String): Flow<List<CustomAnswerEntity>>

  @Query("SELECT * FROM custom_answers ORDER BY date DESC")
  suspend fun getAll(): List<CustomAnswerEntity>

  @Upsert
  suspend fun upsert(answer: CustomAnswerEntity)

  @Upsert
  suspend fun upsertAll(answers: List<CustomAnswerEntity>)

  @Query("DELETE FROM custom_answers WHERE questionId = :questionId AND checkInId = :checkInId")
  suspend fun deleteByQuestionAndCheckIn(questionId: String, checkInId: String)

  @Query("DELETE FROM custom_answers WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM custom_answers")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM custom_answers")
  suspend fun deleteAll()
}
