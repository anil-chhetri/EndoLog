package com.endolog.core.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

data class Profile(
  val id: String = PRIMARY_PROFILE_ID,
  val onboardingStatePreset: OnboardingStatePreset,
  val menstruationState: MenstruationState,
  val fertilityStatus: FertilityStatus,
  val onHrt: Boolean,
  val suppressionTherapy: Boolean,
  val topGoals: List<String> = emptyList(),
  val preferredEmergencyRegionCode: String = "GB",
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
) {
  companion object {
    const val PRIMARY_PROFILE_ID = "primary"
  }
}

data class CheckIn(
  val id: String,
  val date: LocalDate,
  val overallPain: Int? = null,
  val painLocations: List<String> = emptyList(),
  val functionImpact: FunctionImpact? = null,
  val goodDay: Boolean? = null,
  val source: CheckInSource = CheckInSource.NORMAL,
  val isPartial: Boolean = true,
  val painQuality: List<String> = emptyList(),
  val painPattern: PainPattern? = null,
  val fatigue: Int? = null,
  val brainFog: Boolean? = null,
  val bleeding: BleedingLevel? = null,
  val giSymptoms: List<String> = emptyList(),
  val bladderSymptoms: List<String> = emptyList(),
  val sleepQuality: Int? = null,
  val mood: Int? = null,
  val anxiety: Int? = null,
  val sexualPain: Int? = null,
  val freeTextNote: String? = null,
  val rotatingPromptId: String? = null,
  val rotatingPromptText: String? = null,
  val confirmedTags: List<String> = emptyList(),
  val redFlagTriggered: Boolean = false,
  val redFlagDismissedAt: LocalDateTime? = null,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

data class Treatment(
  val id: String,
  val name: String,
  val dose: String,
  val regimen: RegimenType,
  val cycleActiveDays: Int? = null,
  val cycleGapDays: Int? = null,
  val startDate: LocalDate,
  val endDate: LocalDate? = null,
  val changeReason: String? = null,
  val isActive: Boolean = true,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

data class TreatmentDoseEvent(
  val id: String,
  val treatmentId: String,
  val date: LocalDate,
  val status: DoseEventStatus,
  val recordedAt: LocalDateTime,
)

data class SideEffectEvent(
  val id: String,
  val treatmentId: String,
  val sideEffectType: SideEffectType,
  val severity: Int,
  val date: LocalDate,
  val note: String? = null,
  val createdAt: LocalDateTime,
)

data class MedicationDose(
  val id: String,
  val date: LocalDate,
  val drugName: String,
  val doseText: String,
  val takenAt: LocalDateTime,
  val timing: MedicationTiming,
  val reliefScore: Int? = null,
  val reliefLoggedAt: LocalDateTime? = null,
  val reminderScheduled: Boolean = false,
  val createdAt: LocalDateTime,
)

data class Surgery(
  val id: String,
  val date: LocalDate,
  val procedureName: String,
  val findings: String? = null,
  val lesionLocations: List<String> = emptyList(),
  val cystRemoval: Boolean = false,
  val adhesions: Boolean = false,
  val recoveryNotes: String? = null,
  val baselinePain: Int? = null,
  val baselineFunctionImpact: FunctionImpact? = null,
  val baselineGoodDayRate: Float? = null,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

data class ScanReview(
  val id: String,
  val date: LocalDate,
  val reviewType: ScanReviewType,
  val cystSizeMm: Int? = null,
  val findingsNotes: String? = null,
  val nextReviewDate: LocalDate? = null,
  val escalationPlan: String? = null,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

data class CareTeamMember(
  val id: String,
  val role: CareTeamRole,
  val clinicianOrClinicName: String,
  val lastContactDate: LocalDate? = null,
  val notes: String? = null,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

data class PhysioLog(
  val id: String,
  val date: LocalDate,
  val tightnessLevel: Int? = null,
  val painWithExam: Int? = null,
  val exercisesDone: Boolean = false,
  val response: PhysioResponse? = null,
  val notes: String? = null,
  val createdAt: LocalDateTime,
)

data class Comorbidity(
  val id: String,
  val date: LocalDate,
  val conditionType: ComorbidityType,
  val isFlaring: Boolean,
  val severity: Int? = null,
  val note: String? = null,
  val createdAt: LocalDateTime,
)

data class VoiceNote(
  val id: String,
  val checkInId: String,
  val date: LocalDate,
  val encryptedAudioFileName: String,
  val durationSeconds: Int,
  val transcript: String? = null,
  val transcriptStatus: TranscriptStatus,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
)

data class CustomQuestion(
  val id: String,
  val promptText: String,
  val answerType: CustomAnswerType,
  val displayOrder: Int,
  val isActive: Boolean = true,
  val createdAt: LocalDateTime,
)

data class CustomAnswer(
  val id: String,
  val questionId: String,
  val checkInId: String,
  val date: LocalDate,
  val answerValue: String,
  val updatedAt: LocalDateTime,
)

data class LifeEvent(
  val id: String,
  val date: LocalDate,
  val title: String,
  val eventType: LifeEventType,
  val note: String? = null,
  val createdAt: LocalDateTime,
) {
  init {
    require(title.length <= MAX_TITLE_LENGTH) {
      "LifeEvent title must be <= $MAX_TITLE_LENGTH chars."
    }
  }

  companion object {
    const val MAX_TITLE_LENGTH = 120
  }
}

data class TopQuestion(
  val id: String,
  val questionText: String,
  val isActive: Boolean = true,
  val createdAt: LocalDateTime,
  val updatedAt: LocalDateTime,
) {
  init {
    require(questionText.length <= MAX_QUESTION_LENGTH) {
      "TopQuestion must be <= $MAX_QUESTION_LENGTH chars."
    }
  }

  companion object {
    const val MAX_QUESTION_LENGTH = 280
  }
}
