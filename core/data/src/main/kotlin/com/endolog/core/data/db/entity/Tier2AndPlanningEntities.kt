package com.endolog.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.TranscriptStatus
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
  tableName = "voice_notes",
  foreignKeys = [
    ForeignKey(
      entity = CheckInEntity::class,
      parentColumns = ["id"],
      childColumns = ["checkInId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["checkInId"]),
    Index(value = ["date"]),
  ],
)
data class VoiceNoteEntity(
  @PrimaryKey val id: String,
  val checkInId: String,
  val date: LocalDate,
  val encryptedAudioFileName: String,
  val durationSeconds: Int,
  val transcript: String?,
  val transcriptStatus: TranscriptStatus,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "custom_questions",
  indices = [Index(value = ["isActive", "displayOrder"])],
)
data class CustomQuestionEntity(
  @PrimaryKey val id: String,
  val promptText: String,
  val answerType: CustomAnswerType,
  val displayOrder: Int,
  val isActive: Boolean,
  val createdAt: LocalDateTime,
)

@Entity(
  tableName = "custom_answers",
  foreignKeys = [
    ForeignKey(
      entity = CustomQuestionEntity::class,
      parentColumns = ["id"],
      childColumns = ["questionId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = CheckInEntity::class,
      parentColumns = ["id"],
      childColumns = ["checkInId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["questionId", "checkInId"], unique = true),
    Index(value = ["checkInId"]),
    Index(value = ["date"]),
  ],
)
data class CustomAnswerEntity(
  @PrimaryKey val id: String,
  val questionId: String,
  val checkInId: String,
  val date: LocalDate,
  val answerValue: String,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "life_events",
  indices = [Index(value = ["date"])],
)
data class LifeEventEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val title: String,
  val eventType: LifeEventType,
  val note: String?,
  val createdAt: LocalDateTime,
)

@Entity(
  tableName = "top_questions",
  indices = [Index(value = ["isActive"])],
)
data class TopQuestionEntity(
  @PrimaryKey val id: String,
  val questionText: String,
  val isActive: Boolean,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)
