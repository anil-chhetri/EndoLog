package com.endolog.core.domain.repository

import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
  fun observeProfile(): Flow<Profile?>

  suspend fun getProfile(): Profile?

  suspend fun upsertProfile(profile: Profile)

  /**
   * Updates only fertility status on the saved profile.
   * Must NEVER delete or deactivate existing Treatment rows (M1 T03 invariant).
   */
  suspend fun updateFertilityStatus(
    fertilityStatus: FertilityStatus,
    updatedAt: LocalDateTime,
  )
}
