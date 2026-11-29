package com.endolog.core.domain.repository

import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.Treatment
import kotlinx.coroutines.flow.Flow

interface ClinicalDataRepository {
  fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics>

  fun observeTreatments(): Flow<List<Treatment>>

  suspend fun insertSampleVerificationFixture(): Int
}
