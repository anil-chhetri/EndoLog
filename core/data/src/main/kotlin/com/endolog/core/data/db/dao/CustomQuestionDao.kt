package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.CustomQuestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomQuestionDao {
  @Query("SELECT * FROM custom_questions WHERE isActive = 1 ORDER BY displayOrder ASC")
  fun observeActive(): Flow<List<CustomQuestionEntity>>

  @Query("SELECT * FROM custom_questions WHERE isActive = 1 ORDER BY displayOrder ASC")
  suspend fun getActive(): List<CustomQuestionEntity>

  @Query("SELECT * FROM custom_questions ORDER BY displayOrder ASC")
  suspend fun getAll(): List<CustomQuestionEntity>

  @Upsert
  suspend fun upsert(question: CustomQuestionEntity)

  @Upsert
  suspend fun upsertAll(questions: List<CustomQuestionEntity>)

  @Query("UPDATE custom_questions SET isActive = 0 WHERE id = :id")
  suspend fun deactivateById(id: String)

  @Query("DELETE FROM custom_questions WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM custom_questions")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM custom_questions")
  suspend fun deleteAll()
}
