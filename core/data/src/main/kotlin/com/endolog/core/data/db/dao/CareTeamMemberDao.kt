package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.CareTeamMemberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CareTeamMemberDao {
  @Query("SELECT * FROM care_team_members ORDER BY role ASC")
  fun observeAll(): Flow<List<CareTeamMemberEntity>>

  @Query("SELECT * FROM care_team_members ORDER BY role ASC")
  suspend fun getAll(): List<CareTeamMemberEntity>

  @Query("SELECT * FROM care_team_members WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): CareTeamMemberEntity?

  @Upsert
  suspend fun upsert(member: CareTeamMemberEntity)

  @Upsert
  suspend fun upsertAll(members: List<CareTeamMemberEntity>)

  @Query("DELETE FROM care_team_members WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM care_team_members")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM care_team_members")
  suspend fun deleteAll()
}
