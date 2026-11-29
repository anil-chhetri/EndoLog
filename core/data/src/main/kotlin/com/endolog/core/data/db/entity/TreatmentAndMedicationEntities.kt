package com.endolog.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.SideEffectType
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
  tableName = "treatments",
  indices = [
    Index(value = ["isActive", "startDate"]),
  ],
)
data class TreatmentEntity(
  @PrimaryKey val id: String,
  val name: String,
  val dose: String,
  val regimen: RegimenType,
  val cycleActiveDays: Int?,
  val cycleGapDays: Int?,
  val startDate: LocalDate,
  val endDate: LocalDate?,
  val changeReason: String?,
  val isActive: Boolean,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "treatment_dose_events",
  foreignKeys = [
    ForeignKey(
      entity = TreatmentEntity::class,
      parentColumns = ["id"],
      childColumns = ["treatmentId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["treatmentId", "date"]),
  ],
)
data class TreatmentDoseEventEntity(
  @PrimaryKey val id: String,
  val treatmentId: String,
  val date: LocalDate,
  val status: DoseEventStatus,
  val recordedAt: LocalDateTime,
)

@Entity(
  tableName = "side_effect_events",
  foreignKeys = [
    ForeignKey(
      entity = TreatmentEntity::class,
      parentColumns = ["id"],
      childColumns = ["treatmentId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["treatmentId", "date"]),
  ],
)
data class SideEffectEventEntity(
  @PrimaryKey val id: String,
  val treatmentId: String,
  val sideEffectType: SideEffectType,
  val severity: Int,
  val date: LocalDate,
  val note: String?,
  val createdAt: LocalDateTime,
)

@Entity(
  tableName = "medication_doses",
  indices = [
    Index(value = ["date", "takenAt"]),
  ],
)
data class MedicationDoseEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val drugName: String,
  val doseText: String,
  val takenAt: LocalDateTime,
  val timing: MedicationTiming,
  val reliefScore: Int?,
  val reliefLoggedAt: LocalDateTime?,
  val reminderScheduled: Boolean,
  val createdAt: LocalDateTime,
)
