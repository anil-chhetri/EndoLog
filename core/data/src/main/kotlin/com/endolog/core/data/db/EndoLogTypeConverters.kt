package com.endolog.core.data.db

import androidx.room.TypeConverter
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.MenstruationState
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.PhysioResponse
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.TranscriptStatus
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class EndoLogTypeConverters {

  @TypeConverter
  fun fromLocalDate(value: LocalDate?): String? = value?.toString()

  @TypeConverter
  fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

  @TypeConverter
  fun fromLocalDateTime(value: LocalDateTime?): String? = value?.toString()

  @TypeConverter
  fun toLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)

  @TypeConverter
  fun fromStringList(value: List<String>?): String =
    Json.encodeToString(value ?: emptyList())

  @TypeConverter
  fun toStringList(value: String?): List<String> =
    if (value.isNullOrBlank()) emptyList() else Json.decodeFromString(value)

  @TypeConverter
  fun fromOnboardingStatePreset(value: OnboardingStatePreset?): String? = value?.name

  @TypeConverter
  fun toOnboardingStatePreset(value: String?): OnboardingStatePreset? =
    value?.let(OnboardingStatePreset::valueOf)

  @TypeConverter
  fun fromMenstruationState(value: MenstruationState?): String? = value?.name

  @TypeConverter
  fun toMenstruationState(value: String?): MenstruationState? =
    value?.let(MenstruationState::valueOf)

  @TypeConverter
  fun fromFertilityStatus(value: FertilityStatus?): String? = value?.name

  @TypeConverter
  fun toFertilityStatus(value: String?): FertilityStatus? =
    value?.let(FertilityStatus::valueOf)

  @TypeConverter
  fun fromFunctionImpact(value: FunctionImpact?): String? = value?.name

  @TypeConverter
  fun toFunctionImpact(value: String?): FunctionImpact? =
    value?.let(FunctionImpact::valueOf)

  @TypeConverter
  fun fromCheckInSource(value: CheckInSource?): String? = value?.name

  @TypeConverter
  fun toCheckInSource(value: String?): CheckInSource? =
    value?.let(CheckInSource::valueOf)

  @TypeConverter
  fun fromPainPattern(value: PainPattern?): String? = value?.name

  @TypeConverter
  fun toPainPattern(value: String?): PainPattern? =
    value?.let(PainPattern::valueOf)

  @TypeConverter
  fun fromBleedingLevel(value: BleedingLevel?): String? = value?.name

  @TypeConverter
  fun toBleedingLevel(value: String?): BleedingLevel? =
    value?.let(BleedingLevel::valueOf)

  @TypeConverter
  fun fromRegimenType(value: RegimenType?): String? = value?.name

  @TypeConverter
  fun toRegimenType(value: String?): RegimenType? =
    value?.let(RegimenType::valueOf)

  @TypeConverter
  fun fromDoseEventStatus(value: DoseEventStatus?): String? = value?.name

  @TypeConverter
  fun toDoseEventStatus(value: String?): DoseEventStatus? =
    value?.let(DoseEventStatus::valueOf)

  @TypeConverter
  fun fromSideEffectType(value: SideEffectType?): String? = value?.name

  @TypeConverter
  fun toSideEffectType(value: String?): SideEffectType? =
    value?.let(SideEffectType::valueOf)

  @TypeConverter
  fun fromMedicationTiming(value: MedicationTiming?): String? = value?.name

  @TypeConverter
  fun toMedicationTiming(value: String?): MedicationTiming? =
    value?.let(MedicationTiming::valueOf)

  @TypeConverter
  fun fromScanReviewType(value: ScanReviewType?): String? = value?.name

  @TypeConverter
  fun toScanReviewType(value: String?): ScanReviewType? =
    value?.let(ScanReviewType::valueOf)

  @TypeConverter
  fun fromCareTeamRole(value: CareTeamRole?): String? = value?.name

  @TypeConverter
  fun toCareTeamRole(value: String?): CareTeamRole? =
    value?.let(CareTeamRole::valueOf)

  @TypeConverter
  fun fromPhysioResponse(value: PhysioResponse?): String? = value?.name

  @TypeConverter
  fun toPhysioResponse(value: String?): PhysioResponse? =
    value?.let(PhysioResponse::valueOf)

  @TypeConverter
  fun fromComorbidityType(value: ComorbidityType?): String? = value?.name

  @TypeConverter
  fun toComorbidityType(value: String?): ComorbidityType? =
    value?.let(ComorbidityType::valueOf)

  @TypeConverter
  fun fromTranscriptStatus(value: TranscriptStatus?): String? = value?.name

  @TypeConverter
  fun toTranscriptStatus(value: String?): TranscriptStatus? =
    value?.let(TranscriptStatus::valueOf)

  @TypeConverter
  fun fromCustomAnswerType(value: CustomAnswerType?): String? = value?.name

  @TypeConverter
  fun toCustomAnswerType(value: String?): CustomAnswerType? =
    value?.let(CustomAnswerType::valueOf)

  @TypeConverter
  fun fromLifeEventType(value: LifeEventType?): String? = value?.name

  @TypeConverter
  fun toLifeEventType(value: String?): LifeEventType? =
    value?.let(LifeEventType::valueOf)

  @TypeConverter
  fun fromLocalTime(value: java.time.LocalTime?): String? = value?.toString()

  @TypeConverter
  fun toLocalTime(value: String?): java.time.LocalTime? = value?.let(java.time.LocalTime::parse)

  @TypeConverter
  fun fromDayOfWeekSet(value: Set<java.time.DayOfWeek>?): String =
    Json.encodeToString(value?.map { it.name }?.sorted() ?: emptyList())

  @TypeConverter
  fun toDayOfWeekSet(value: String?): Set<java.time.DayOfWeek> =
    if (value.isNullOrBlank()) {
      emptySet()
    } else {
      Json.decodeFromString<List<String>>(value).map(java.time.DayOfWeek::valueOf).toSet()
    }

  @TypeConverter
  fun fromTrackerStatus(value: com.endolog.core.domain.model.TrackerStatus?): String? = value?.name

  @TypeConverter
  fun toTrackerStatus(value: String?): com.endolog.core.domain.model.TrackerStatus? =
    value?.let(com.endolog.core.domain.model.TrackerStatus::valueOf)
}
