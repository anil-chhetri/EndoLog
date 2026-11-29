package com.endolog.core.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.ScanReviewType
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
  tableName = "surgeries",
  indices = [Index(value = ["date"])],
)
data class SurgeryEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val procedureName: String,
  val findings: String?,
  val lesionLocationsJson: List<String>,
  val cystRemoval: Boolean,
  val adhesions: Boolean,
  val recoveryNotes: String?,
  val baselinePain: Int?,
  val baselineFunctionImpact: FunctionImpact?,
  val baselineGoodDayRate: Float?,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "scan_reviews",
  indices = [Index(value = ["date"])],
)
data class ScanReviewEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val reviewType: ScanReviewType,
  val cystSizeMm: Int?,
  val findingsNotes: String?,
  val nextReviewDate: LocalDate?,
  val escalationPlan: String?,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "care_team_members",
  indices = [Index(value = ["role"])],
)
data class CareTeamMemberEntity(
  @PrimaryKey val id: String,
  val role: CareTeamRole,
  val clinicianOrClinicName: String,
  val lastContactDate: LocalDate?,
  val notes: String?,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "physio_logs",
  indices = [Index(value = ["date"])],
)
data class PhysioLogEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val tightnessLevel: Int?,
  val painWithExam: Int?,
  val exercisesDone: Boolean,
  val response: PhysioResponse?,
  val notes: String?,
  val createdAt: LocalDateTime,
)

@Entity(
  tableName = "comorbidities",
  indices = [
    Index(value = ["date", "conditionType"], unique = true),
  ],
)
data class ComorbidityEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val conditionType: ComorbidityType,
  val isFlaring: Boolean,
  val severity: Int?,
  val note: String?,
  val createdAt: LocalDateTime,
)
