package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.endolog.core.data.db.entity.TopQuestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TopQuestionDao {
  @Query("SELECT * FROM top_questions WHERE isActive = 1 LIMIT 1")
  fun observeActive(): Flow<TopQuestionEntity?>

  @Query("SELECT * FROM top_questions ORDER BY updatedAt DESC")
  suspend fun getAll(): List<TopQuestionEntity>

  @Upsert
  suspend fun upsert(topQuestion: TopQuestionEntity)

  @Upsert
  suspend fun upsertAll(topQuestions: List<TopQuestionEntity>)

  @Query("UPDATE top_questions SET isActive = 0 WHERE isActive = 1")
  suspend fun deactivateAll()

  @Transaction
  suspend fun setActiveTopQuestion(topQuestion: TopQuestionEntity) {
    deactivateAll()
    upsert(topQuestion.copy(isActive = true))
  }

  @Query("DELETE FROM top_questions WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM top_questions")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM top_questions")
  suspend fun deleteAll()
}
