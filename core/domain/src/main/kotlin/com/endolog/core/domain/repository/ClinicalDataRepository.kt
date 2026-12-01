package com.endolog.core.domain.repository

import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.Treatment
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

interface ClinicalDataRepository {
  fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics>

  fun observeTreatments(): Flow<List<Treatment>>

  fun observeAllCheckIns(): Flow<List<CheckIn>>

  fun observeCheckInByDate(date: LocalDate): Flow<CheckIn?>

  fun observeMostRecentCheckIn(): Flow<CheckIn?>

  suspend fun getCheckInByDate(date: LocalDate): CheckIn?

  suspend fun getMostRecentPainBefore(date: LocalDate): Int?

  suspend fun upsertCheckIn(checkIn: CheckIn): CheckIn

  suspend fun recordRedFlagDismissal(
    date: LocalDate,
    dismissedAt: LocalDateTime,
  )

  suspend fun insertSampleVerificationFixture(): Int
}
