package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.ProfileEntity
import com.endolog.core.domain.model.FertilityStatus
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
  @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
  fun observeById(id: String): Flow<ProfileEntity?>

  @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ProfileEntity?

  @Query("SELECT * FROM profiles")
  suspend fun getAll(): List<ProfileEntity>

  @Upsert
  suspend fun upsert(profile: ProfileEntity)

  @Upsert
  suspend fun upsertAll(profiles: List<ProfileEntity>)

  @Query("UPDATE profiles SET fertilityStatus = :fertilityStatus, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateFertilityStatus(
    id: String,
    fertilityStatus: FertilityStatus,
    updatedAt: LocalDateTime,
  )

  @Query("SELECT COUNT(*) FROM profiles")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM profiles")
  suspend fun deleteAll()
}
