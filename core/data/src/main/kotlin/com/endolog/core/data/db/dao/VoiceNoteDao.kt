package com.endolog.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.endolog.core.data.db.entity.VoiceNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceNoteDao {
  @Query("SELECT * FROM voice_notes WHERE checkInId = :checkInId ORDER BY createdAt DESC")
  fun observeByCheckIn(checkInId: String): Flow<List<VoiceNoteEntity>>

  @Query("SELECT * FROM voice_notes ORDER BY date DESC, createdAt DESC")
  fun observeAll(): Flow<List<VoiceNoteEntity>>

  @Query("SELECT * FROM voice_notes ORDER BY createdAt DESC")
  suspend fun getAll(): List<VoiceNoteEntity>

  @Upsert
  suspend fun upsert(voiceNote: VoiceNoteEntity)

  @Upsert
  suspend fun upsertAll(voiceNotes: List<VoiceNoteEntity>)

  @Query("SELECT * FROM voice_notes WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): VoiceNoteEntity?

  @Query("DELETE FROM voice_notes WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("SELECT COUNT(*) FROM voice_notes")
  fun observeCount(): Flow<Int>

  @Query("DELETE FROM voice_notes")
  suspend fun deleteAll()
}
