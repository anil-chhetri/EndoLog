package com.endolog.core.domain.usecase

import com.endolog.core.domain.checkin.CheckInPartialEvaluator
import com.endolog.core.domain.checkin.FlareQuickBuilder
import com.endolog.core.domain.checkin.SameAsYesterdayMerger
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.redflag.RedFlagAssessment
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.redflag.RedFlagSymptoms
import com.endolog.core.domain.repository.ClinicalDataRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

data class SaveCheckInOutcome(
  val savedCheckIn: CheckIn,
  val redFlagAssessment: RedFlagAssessment,
)

sealed interface SameAsYesterdayOutcome {
  data object NoYesterdayEntry : SameAsYesterdayOutcome

  data class Applied(val outcome: SaveCheckInOutcome) : SameAsYesterdayOutcome
}

class ObserveCheckInByDateUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  operator fun invoke(date: LocalDate): Flow<CheckIn?> =
    clinicalDataRepository.observeCheckInByDate(date)
}

class GetCheckInByDateUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  suspend operator fun invoke(date: LocalDate): CheckIn? =
    clinicalDataRepository.getCheckInByDate(date)
}

class ObserveAllCheckInsUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  operator fun invoke(): Flow<List<CheckIn>> =
    clinicalDataRepository.observeAllCheckIns()
}

class ObserveMostRecentCheckInUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
) {
  operator fun invoke(): Flow<CheckIn?> =
    clinicalDataRepository.observeMostRecentCheckIn()
}

class SaveCheckInAndEvaluateRedFlagsUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
  private val redFlagEvaluator: RedFlagEvaluator,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    checkIn: CheckIn,
    redFlagSymptoms: RedFlagSymptoms,
  ): SaveCheckInOutcome {
    val now = LocalDateTime.now(clock)
    val assessment = redFlagEvaluator.evaluate(checkIn, redFlagSymptoms)
    val prepared =
      checkIn.copy(
        isPartial = CheckInPartialEvaluator.isPartial(checkIn),
        redFlagTriggered = checkIn.redFlagTriggered || assessment.isTriggered,
        updatedAt = now,
      )
    // Persist FIRST: red flags must NEVER block saving.
    val saved = clinicalDataRepository.upsertCheckIn(prepared)
    return SaveCheckInOutcome(
      savedCheckIn = saved,
      redFlagAssessment = assessment,
    )
  }
}

class ApplySameAsYesterdayUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
  private val saveCheckInAndEvaluateRedFlags: SaveCheckInAndEvaluateRedFlagsUseCase,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    targetDate: LocalDate = LocalDate.now(clock),
    redFlagSymptoms: RedFlagSymptoms = RedFlagSymptoms(),
  ): SameAsYesterdayOutcome {
    val yesterday = clinicalDataRepository.getCheckInByDate(targetDate.minusDays(1))
      ?: return SameAsYesterdayOutcome.NoYesterdayEntry
    val today = clinicalDataRepository.getCheckInByDate(targetDate)
    val now = LocalDateTime.now(clock)
    val merged =
      SameAsYesterdayMerger.merge(
        today = today,
        yesterday = yesterday,
        targetDate = targetDate,
        now = now,
      )
    val outcome = saveCheckInAndEvaluateRedFlags(merged, redFlagSymptoms)
    return SameAsYesterdayOutcome.Applied(outcome)
  }
}

class StartFlareBadDayCheckInUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
  private val saveCheckInAndEvaluateRedFlags: SaveCheckInAndEvaluateRedFlagsUseCase,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    targetDate: LocalDate = LocalDate.now(clock),
    redFlagSymptoms: RedFlagSymptoms = RedFlagSymptoms(),
  ): SaveCheckInOutcome {
    val existingToday = clinicalDataRepository.getCheckInByDate(targetDate)
    val lastPain = clinicalDataRepository.getMostRecentPainBefore(targetDate)
    val now = LocalDateTime.now(clock)
    val draft =
      FlareQuickBuilder.buildBadDayDraft(
        existingToday = existingToday,
        lastLoggedPain = lastPain,
        targetDate = targetDate,
        now = now,
      )
    return saveCheckInAndEvaluateRedFlags(draft, redFlagSymptoms)
  }
}

class DismissRedFlagPromptUseCase(
  private val clinicalDataRepository: ClinicalDataRepository,
  private val clock: Clock,
) {
  suspend operator fun invoke(date: LocalDate = LocalDate.now(clock)) {
    clinicalDataRepository.recordRedFlagDismissal(
      date = date,
      dismissedAt = LocalDateTime.now(clock),
    )
  }
}
