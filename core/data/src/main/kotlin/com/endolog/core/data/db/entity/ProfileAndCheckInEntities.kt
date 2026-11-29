package com.endolog.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.MenstruationState
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.PainPattern
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(tableName = "profiles")
data class ProfileEntity(
  @PrimaryKey val id: String,
  val onboardingStateKey: OnboardingStatePreset,
  val menstruationState: MenstruationState,
  val fertilityStatus: FertilityStatus,
  val onHrt: Boolean,
  val suppressionTherapy: Boolean,
  val topGoalsJson: List<String>,
  @ColumnInfo(defaultValue = "GB")
  val preferredEmergencyRegionCode: String = "GB",
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

@Entity(
  tableName = "check_ins",
  indices = [
    Index(value = ["date"], unique = true),
  ],
)
data class CheckInEntity(
  @PrimaryKey val id: String,
  val date: LocalDate,
  val overallPain: Int?,
  val painLocationsJson: List<String>,
  val functionImpact: FunctionImpact?,
  val goodDay: Boolean?,
  val source: CheckInSource,
  val isPartial: Boolean,
  val painQualityJson: List<String>,
  val painPattern: PainPattern?,
  val fatigue: Int?,
  val brainFog: Boolean?,
  val bleeding: BleedingLevel?,
  val giSymptomsJson: List<String>,
  val bladderSymptomsJson: List<String>,
  val sleepQuality: Int?,
  val mood: Int?,
  val anxiety: Int?,
  val sexualPain: Int?,
  val freeTextNote: String?,
  val rotatingPromptId: String?,
  val rotatingPromptText: String?,
  val confirmedTagsJson: List<String>,
  val redFlagTriggered: Boolean,
  val redFlagDismissedAt: LocalDateTime?,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)
