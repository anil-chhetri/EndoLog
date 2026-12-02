package com.endolog.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.endolog.core.domain.model.TrackerStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Entity(
  tableName = "tracker_items",
  indices = [Index(value = ["isActive"])],
)
data class TrackerItemEntity(
  @PrimaryKey val id: String,
  val title: String,
  val scheduledTime: LocalTime,
  val daysOfWeek: Set<DayOfWeek>,
  val reminderEnabled: Boolean,
  val showDetailsInNotification: Boolean,
  val isActive: Boolean,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "tracker_logs",
  foreignKeys = [
    ForeignKey(
      entity = TrackerItemEntity::class,
      parentColumns = ["id"],
      childColumns = ["trackerId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["trackerId", "date"], unique = true),
    Index(value = ["date"]),
  ],
)
data class TrackerLogEntity(
  @PrimaryKey val id: String,
  val trackerId: String,
  val date: LocalDate,
  val status: TrackerStatus,
  val updatedAt: LocalDateTime,
)
