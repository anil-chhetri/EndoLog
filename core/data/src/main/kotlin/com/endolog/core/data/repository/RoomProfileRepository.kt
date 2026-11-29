package com.endolog.core.data.repository

import com.endolog.core.data.db.EndoLogDatabaseProvider
import com.endolog.core.data.db.entity.ProfileEntity
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.repository.ProfileRepository
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomProfileRepository @Inject constructor(
  private val databaseProvider: EndoLogDatabaseProvider,
  private val logger: AppLogger,
) : ProfileRepository {

  private fun profileDao() = databaseProvider.getDatabase().profileDao()

  override fun observeProfile(): Flow<Profile?> =
    databaseProvider.observeWhenAvailable(emptyValue = null) { db ->
      db.profileDao().observeById(Profile.PRIMARY_PROFILE_ID).map { entity -> entity?.toDomain() }
    }

  override suspend fun getProfile(): Profile? =
    profileDao().getById(Profile.PRIMARY_PROFILE_ID)?.toDomain()

  override suspend fun upsertProfile(profile: Profile) {
    profileDao().upsert(profile.toEntity())
    logger.event("profile_saved", "preset=${profile.onboardingStatePreset.name}")
  }

  override suspend fun updateFertilityStatus(
    fertilityStatus: FertilityStatus,
    updatedAt: LocalDateTime,
  ) {
    profileDao().updateFertilityStatus(
      id = Profile.PRIMARY_PROFILE_ID,
      fertilityStatus = fertilityStatus,
      updatedAt = updatedAt,
    )
    logger.event("profile_fertility_updated")
  }

  private fun ProfileEntity.toDomain(): Profile =
    Profile(
      id = id,
      onboardingStatePreset = onboardingStateKey,
      menstruationState = menstruationState,
      fertilityStatus = fertilityStatus,
      onHrt = onHrt,
      suppressionTherapy = suppressionTherapy,
      topGoals = topGoalsJson,
      preferredEmergencyRegionCode = preferredEmergencyRegionCode,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )

  private fun Profile.toEntity(): ProfileEntity =
    ProfileEntity(
      id = id,
      onboardingStateKey = onboardingStatePreset,
      menstruationState = menstruationState,
      fertilityStatus = fertilityStatus,
      onHrt = onHrt,
      suppressionTherapy = suppressionTherapy,
      topGoalsJson = topGoals,
      preferredEmergencyRegionCode = preferredEmergencyRegionCode,
      createdAt = createdAt,
      updatedAt = updatedAt,
    )
}
