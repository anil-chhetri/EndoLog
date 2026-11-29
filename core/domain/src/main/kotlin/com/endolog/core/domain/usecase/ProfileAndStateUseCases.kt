package com.endolog.core.domain.usecase

import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.state.VisibilityState
import java.time.Clock
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObserveProfileUseCase(
  private val profileRepository: ProfileRepository,
) {
  operator fun invoke(): Flow<Profile?> = profileRepository.observeProfile()
}

class ObserveVisibilityStateUseCase(
  private val profileRepository: ProfileRepository,
  private val stateResolver: StateResolver,
) {
  operator fun invoke(): Flow<VisibilityState?> =
    profileRepository.observeProfile().map { profile ->
      profile?.let { stateResolver.resolve(it) }
    }
}

class CompleteOnboardingUseCase(
  private val profileRepository: ProfileRepository,
  private val preferencesRepository: AppPreferencesRepository,
  private val stateResolver: StateResolver,
  private val clock: Clock,
) {
  suspend operator fun invoke(
    preset: OnboardingStatePreset,
    fertilityOverride: FertilityStatus? = null,
    onHrtOverride: Boolean? = null,
    suppressionOverride: Boolean? = null,
    topGoals: List<String> = emptyList(),
  ): Profile {
    val existing = profileRepository.getProfile()
    val resolved =
      stateResolver.presetToProfile(
        preset = preset,
        fertilityOverride = fertilityOverride,
        onHrtOverride = onHrtOverride,
        suppressionOverride = suppressionOverride,
        topGoals = topGoals,
        clock = clock,
      )
    val finalProfile =
      if (existing != null) {
        resolved.copy(createdAt = existing.createdAt)
      } else {
        resolved
      }
    profileRepository.upsertProfile(finalProfile)
    preferencesRepository.setOnboardingCompleted(true)
    return finalProfile
  }
}

class UpdateFertilityStatusUseCase(
  private val profileRepository: ProfileRepository,
  private val clock: Clock,
) {
  suspend operator fun invoke(fertilityStatus: FertilityStatus) {
    profileRepository.updateFertilityStatus(
      fertilityStatus = fertilityStatus,
      updatedAt = LocalDateTime.now(clock),
    )
  }
}
