package com.example.di

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.export.ClinicianExportRepository
import com.endolog.core.domain.export.RedactionEngine
import com.endolog.core.domain.lock.AppLockTimeoutEvaluator
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.BackupAndDataControlRepository
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.repository.TrackerRepository
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.time.AppDispatchers
import com.endolog.core.domain.usecase.AddCustomQuestionUseCase
import com.endolog.core.domain.usecase.ApplySameAsYesterdayUseCase
import com.endolog.core.domain.usecase.ClearTopQuestionUseCase
import com.endolog.core.domain.usecase.CompleteOnboardingUseCase
import com.endolog.core.domain.usecase.ComputePreSurgeryBaselineSuggestionUseCase
import com.endolog.core.domain.usecase.CreateEncryptedBackupUseCase
import com.endolog.core.domain.usecase.DeactivateCustomQuestionUseCase
import com.endolog.core.domain.usecase.DeleteCareTeamMemberUseCase
import com.endolog.core.domain.usecase.DeleteLifeEventUseCase
import com.endolog.core.domain.usecase.DeleteMedicationDoseUseCase
import com.endolog.core.domain.usecase.DeletePhysioLogUseCase
import com.endolog.core.domain.usecase.DeleteScanReviewUseCase
import com.endolog.core.domain.usecase.DeleteSideEffectUseCase
import com.endolog.core.domain.usecase.DeleteSurgeryUseCase
import com.endolog.core.domain.usecase.DeleteTrackerUseCase
import com.endolog.core.domain.usecase.DeleteVoiceNoteUseCase
import com.endolog.core.domain.usecase.DismissRedFlagPromptUseCase
import com.endolog.core.domain.usecase.EvaluateAppLockUseCase
import com.endolog.core.domain.usecase.ExportFullGdprDataUseCase
import com.endolog.core.domain.usecase.GenerateClinicianPdfUseCase
import com.endolog.core.domain.usecase.GetCheckInByDateUseCase
import com.endolog.core.domain.usecase.LogMedicationDoseUseCase
import com.endolog.core.domain.usecase.LogMedicationReliefUseCase
import com.endolog.core.domain.usecase.LogSideEffectUseCase
import com.endolog.core.domain.usecase.LogTreatmentDoseUseCase
import com.endolog.core.domain.usecase.ObserveActiveCustomQuestionsUseCase
import com.endolog.core.domain.usecase.ObserveActiveTopQuestionUseCase
import com.endolog.core.domain.usecase.ObserveAllCheckInsUseCase
import com.endolog.core.domain.usecase.ObserveAllTrackersUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCareTeamUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveComorbiditiesByDateUseCase
import com.endolog.core.domain.usecase.ObserveCustomAnswersUseCase
import com.endolog.core.domain.usecase.ObserveDatabaseDiagnosticsUseCase
import com.endolog.core.domain.usecase.ObserveExportSnapshotUseCase
import com.endolog.core.domain.usecase.ObserveInsightsUseCase
import com.endolog.core.domain.usecase.ObserveLifeEventsUseCase
import com.endolog.core.domain.usecase.ObserveMedicationDosesUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
import com.endolog.core.domain.usecase.ObservePhysioLogsUseCase
import com.endolog.core.domain.usecase.ObserveProfileUseCase
import com.endolog.core.domain.usecase.ObserveScanReviewsUseCase
import com.endolog.core.domain.usecase.ObserveSurgeriesUseCase
import com.endolog.core.domain.usecase.ObserveTimelineUseCase
import com.endolog.core.domain.usecase.ObserveTrackersForDateUseCase
import com.endolog.core.domain.usecase.ObserveTreatmentsUseCase
import com.endolog.core.domain.usecase.ObserveTreatmentsWithAdherenceUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.ObserveVoiceNotesUseCase
import com.endolog.core.domain.usecase.PermanentDeleteAllDataUseCase
import com.endolog.core.domain.usecase.RecordBackgroundTimestampUseCase
import com.endolog.core.domain.usecase.RestoreEncryptedBackupUseCase
import com.endolog.core.domain.usecase.SaveCareTeamMemberUseCase
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.SaveCustomAnswerUseCase
import com.endolog.core.domain.usecase.SaveLifeEventUseCase
import com.endolog.core.domain.usecase.SavePhysioLogUseCase
import com.endolog.core.domain.usecase.SaveScanReviewUseCase
import com.endolog.core.domain.usecase.SaveSurgeryUseCase
import com.endolog.core.domain.usecase.SaveTrackerUseCase
import com.endolog.core.domain.usecase.SaveTreatmentUseCase
import com.endolog.core.domain.usecase.SaveVoiceNoteUseCase
import com.endolog.core.domain.usecase.SeedM1VerificationFixtureUseCase
import com.endolog.core.domain.usecase.SetBiometricLockUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.SetMedicationReminderScheduledUseCase
import com.endolog.core.domain.usecase.SetShowTrackerNotificationDetailsUseCase
import com.endolog.core.domain.usecase.SetTopQuestionUseCase
import com.endolog.core.domain.usecase.SetTrackerStatusForDateUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.endolog.core.domain.usecase.ToggleComorbidityFlareUseCase
import com.endolog.core.domain.usecase.ToggleTrackerActiveUseCase
import com.endolog.core.domain.usecase.UpdateFertilityStatusUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

  @Provides
  @Singleton
  fun provideStateResolver(): StateResolver = StateResolver()

  @Provides
  @Singleton
  fun provideAppLockTimeoutEvaluator(): AppLockTimeoutEvaluator = AppLockTimeoutEvaluator()

  @Provides
  fun provideObserveAppPreferencesUseCase(
    repository: AppPreferencesRepository,
  ): ObserveAppPreferencesUseCase = ObserveAppPreferencesUseCase(repository)

  @Provides
  fun provideSetFlareModeUseCase(
    repository: AppPreferencesRepository,
  ): SetFlareModeUseCase = SetFlareModeUseCase(repository)

  @Provides
  fun provideSetBiometricLockUseCase(
    repository: AppPreferencesRepository,
  ): SetBiometricLockUseCase = SetBiometricLockUseCase(repository)

  @Provides
  fun provideRecordBackgroundTimestampUseCase(
    repository: AppPreferencesRepository,
    clock: Clock,
  ): RecordBackgroundTimestampUseCase = RecordBackgroundTimestampUseCase(repository, clock)

  @Provides
  fun provideEvaluateAppLockUseCase(
    evaluator: AppLockTimeoutEvaluator,
    clock: Clock,
  ): EvaluateAppLockUseCase = EvaluateAppLockUseCase(evaluator, clock)

  @Provides
  fun provideObserveProfileUseCase(
    repository: ProfileRepository,
  ): ObserveProfileUseCase = ObserveProfileUseCase(repository)

  @Provides
  fun provideObserveVisibilityStateUseCase(
    repository: ProfileRepository,
    stateResolver: StateResolver,
  ): ObserveVisibilityStateUseCase = ObserveVisibilityStateUseCase(repository, stateResolver)

  @Provides
  fun provideCompleteOnboardingUseCase(
    profileRepository: ProfileRepository,
    preferencesRepository: AppPreferencesRepository,
    stateResolver: StateResolver,
    clock: Clock,
  ): CompleteOnboardingUseCase =
    CompleteOnboardingUseCase(profileRepository, preferencesRepository, stateResolver, clock)

  @Provides
  fun provideUpdateFertilityStatusUseCase(
    profileRepository: ProfileRepository,
    clock: Clock,
  ): UpdateFertilityStatusUseCase = UpdateFertilityStatusUseCase(profileRepository, clock)

  @Provides
  fun provideObserveDatabaseDiagnosticsUseCase(
    repository: ClinicalDataRepository,
  ): ObserveDatabaseDiagnosticsUseCase = ObserveDatabaseDiagnosticsUseCase(repository)

  @Provides
  fun provideObserveTreatmentsUseCase(
    repository: ClinicalDataRepository,
  ): ObserveTreatmentsUseCase = ObserveTreatmentsUseCase(repository)

  @Provides
  fun provideSeedM1VerificationFixtureUseCase(
    repository: ClinicalDataRepository,
  ): SeedM1VerificationFixtureUseCase = SeedM1VerificationFixtureUseCase(repository)

  @Provides
  fun provideCreateEncryptedBackupUseCase(
    repository: BackupAndDataControlRepository,
  ): CreateEncryptedBackupUseCase = CreateEncryptedBackupUseCase(repository)

  @Provides
  fun provideRestoreEncryptedBackupUseCase(
    repository: BackupAndDataControlRepository,
  ): RestoreEncryptedBackupUseCase = RestoreEncryptedBackupUseCase(repository)

  @Provides
  fun provideExportFullGdprDataUseCase(
    repository: BackupAndDataControlRepository,
  ): ExportFullGdprDataUseCase = ExportFullGdprDataUseCase(repository)

  @Provides
  fun providePermanentDeleteAllDataUseCase(
    repository: BackupAndDataControlRepository,
  ): PermanentDeleteAllDataUseCase = PermanentDeleteAllDataUseCase(repository)

  @Provides
  @Singleton
  fun provideRedFlagEvaluator(): RedFlagEvaluator = RedFlagEvaluator()

  @Provides
  fun provideObserveCheckInByDateUseCase(
    repository: ClinicalDataRepository,
  ): ObserveCheckInByDateUseCase = ObserveCheckInByDateUseCase(repository)

  @Provides
  fun provideGetCheckInByDateUseCase(
    repository: ClinicalDataRepository,
  ): GetCheckInByDateUseCase = GetCheckInByDateUseCase(repository)

  @Provides
  fun provideObserveAllCheckInsUseCase(
    repository: ClinicalDataRepository,
  ): ObserveAllCheckInsUseCase = ObserveAllCheckInsUseCase(repository)

  @Provides
  fun provideObserveMostRecentCheckInUseCase(
    repository: ClinicalDataRepository,
  ): ObserveMostRecentCheckInUseCase = ObserveMostRecentCheckInUseCase(repository)

  @Provides
  fun provideSaveCheckInAndEvaluateRedFlagsUseCase(
    repository: ClinicalDataRepository,
    redFlagEvaluator: RedFlagEvaluator,
    clock: Clock,
  ): SaveCheckInAndEvaluateRedFlagsUseCase =
    SaveCheckInAndEvaluateRedFlagsUseCase(repository, redFlagEvaluator, clock)

  @Provides
  fun provideApplySameAsYesterdayUseCase(
    repository: ClinicalDataRepository,
    saveUseCase: SaveCheckInAndEvaluateRedFlagsUseCase,
    clock: Clock,
  ): ApplySameAsYesterdayUseCase = ApplySameAsYesterdayUseCase(repository, saveUseCase, clock)

  @Provides
  fun provideStartFlareBadDayCheckInUseCase(
    repository: ClinicalDataRepository,
    saveUseCase: SaveCheckInAndEvaluateRedFlagsUseCase,
    clock: Clock,
  ): StartFlareBadDayCheckInUseCase = StartFlareBadDayCheckInUseCase(repository, saveUseCase, clock)

  @Provides
  fun provideDismissRedFlagPromptUseCase(
    repository: ClinicalDataRepository,
    clock: Clock,
  ): DismissRedFlagPromptUseCase = DismissRedFlagPromptUseCase(repository, clock)

  @Provides
  fun provideObserveVoiceNotesUseCase(
    repository: Tier2Repository,
  ): ObserveVoiceNotesUseCase = ObserveVoiceNotesUseCase(repository)

  @Provides
  fun provideSaveVoiceNoteUseCase(
    repository: Tier2Repository,
    clock: Clock,
  ): SaveVoiceNoteUseCase = SaveVoiceNoteUseCase(repository, clock)

  @Provides
  fun provideDeleteVoiceNoteUseCase(
    repository: Tier2Repository,
  ): DeleteVoiceNoteUseCase = DeleteVoiceNoteUseCase(repository)

  @Provides
  fun provideObserveActiveCustomQuestionsUseCase(
    repository: Tier2Repository,
  ): ObserveActiveCustomQuestionsUseCase = ObserveActiveCustomQuestionsUseCase(repository)

  @Provides
  fun provideAddCustomQuestionUseCase(
    repository: Tier2Repository,
  ): AddCustomQuestionUseCase = AddCustomQuestionUseCase(repository)

  @Provides
  fun provideDeactivateCustomQuestionUseCase(
    repository: Tier2Repository,
  ): DeactivateCustomQuestionUseCase = DeactivateCustomQuestionUseCase(repository)

  @Provides
  fun provideObserveCustomAnswersUseCase(
    repository: Tier2Repository,
  ): ObserveCustomAnswersUseCase = ObserveCustomAnswersUseCase(repository)

  @Provides
  fun provideSaveCustomAnswerUseCase(
    repository: Tier2Repository,
  ): SaveCustomAnswerUseCase = SaveCustomAnswerUseCase(repository)

  @Provides
  fun provideObserveActiveTopQuestionUseCase(
    repository: Tier2Repository,
  ): ObserveActiveTopQuestionUseCase = ObserveActiveTopQuestionUseCase(repository)

  @Provides
  fun provideSetTopQuestionUseCase(
    repository: Tier2Repository,
  ): SetTopQuestionUseCase = SetTopQuestionUseCase(repository)

  @Provides
  fun provideClearTopQuestionUseCase(
    repository: Tier2Repository,
  ): ClearTopQuestionUseCase = ClearTopQuestionUseCase(repository)

  // ---- M4 Longitudinal Modules (T16–T20) ----

  @Provides
  fun provideObserveTreatmentsWithAdherenceUseCase(
    repository: LongitudinalRepository,
    clock: Clock,
  ): ObserveTreatmentsWithAdherenceUseCase = ObserveTreatmentsWithAdherenceUseCase(repository, clock)

  @Provides
  fun provideSaveTreatmentUseCase(
    repository: LongitudinalRepository,
  ): SaveTreatmentUseCase = SaveTreatmentUseCase(repository)

  @Provides
  fun provideLogTreatmentDoseUseCase(
    repository: LongitudinalRepository,
  ): LogTreatmentDoseUseCase = LogTreatmentDoseUseCase(repository)

  @Provides
  fun provideLogSideEffectUseCase(
    repository: LongitudinalRepository,
  ): LogSideEffectUseCase = LogSideEffectUseCase(repository)

  @Provides
  fun provideDeleteSideEffectUseCase(
    repository: LongitudinalRepository,
  ): DeleteSideEffectUseCase = DeleteSideEffectUseCase(repository)

  @Provides
  fun provideObserveMedicationDosesUseCase(
    repository: LongitudinalRepository,
  ): ObserveMedicationDosesUseCase = ObserveMedicationDosesUseCase(repository)

  @Provides
  fun provideLogMedicationDoseUseCase(
    repository: LongitudinalRepository,
  ): LogMedicationDoseUseCase = LogMedicationDoseUseCase(repository)

  @Provides
  fun provideLogMedicationReliefUseCase(
    repository: LongitudinalRepository,
  ): LogMedicationReliefUseCase = LogMedicationReliefUseCase(repository)

  @Provides
  fun provideSetMedicationReminderScheduledUseCase(
    repository: LongitudinalRepository,
  ): SetMedicationReminderScheduledUseCase = SetMedicationReminderScheduledUseCase(repository)

  @Provides
  fun provideDeleteMedicationDoseUseCase(
    repository: LongitudinalRepository,
  ): DeleteMedicationDoseUseCase = DeleteMedicationDoseUseCase(repository)

  @Provides
  fun provideObserveSurgeriesUseCase(
    repository: LongitudinalRepository,
  ): ObserveSurgeriesUseCase = ObserveSurgeriesUseCase(repository)

  @Provides
  fun provideComputePreSurgeryBaselineSuggestionUseCase(
    repository: LongitudinalRepository,
  ): ComputePreSurgeryBaselineSuggestionUseCase = ComputePreSurgeryBaselineSuggestionUseCase(repository)

  @Provides
  fun provideSaveSurgeryUseCase(
    repository: LongitudinalRepository,
  ): SaveSurgeryUseCase = SaveSurgeryUseCase(repository)

  @Provides
  fun provideDeleteSurgeryUseCase(
    repository: LongitudinalRepository,
  ): DeleteSurgeryUseCase = DeleteSurgeryUseCase(repository)

  @Provides
  fun provideObserveScanReviewsUseCase(
    repository: LongitudinalRepository,
  ): ObserveScanReviewsUseCase = ObserveScanReviewsUseCase(repository)

  @Provides
  fun provideSaveScanReviewUseCase(
    repository: LongitudinalRepository,
  ): SaveScanReviewUseCase = SaveScanReviewUseCase(repository)

  @Provides
  fun provideDeleteScanReviewUseCase(
    repository: LongitudinalRepository,
  ): DeleteScanReviewUseCase = DeleteScanReviewUseCase(repository)

  @Provides
  fun provideObserveCareTeamUseCase(
    repository: LongitudinalRepository,
  ): ObserveCareTeamUseCase = ObserveCareTeamUseCase(repository)

  @Provides
  fun provideSaveCareTeamMemberUseCase(
    repository: LongitudinalRepository,
  ): SaveCareTeamMemberUseCase = SaveCareTeamMemberUseCase(repository)

  @Provides
  fun provideDeleteCareTeamMemberUseCase(
    repository: LongitudinalRepository,
  ): DeleteCareTeamMemberUseCase = DeleteCareTeamMemberUseCase(repository)

  @Provides
  fun provideObservePhysioLogsUseCase(
    repository: LongitudinalRepository,
  ): ObservePhysioLogsUseCase = ObservePhysioLogsUseCase(repository)

  @Provides
  fun provideSavePhysioLogUseCase(
    repository: LongitudinalRepository,
  ): SavePhysioLogUseCase = SavePhysioLogUseCase(repository)

  @Provides
  fun provideDeletePhysioLogUseCase(
    repository: LongitudinalRepository,
  ): DeletePhysioLogUseCase = DeletePhysioLogUseCase(repository)

  @Provides
  fun provideObserveComorbiditiesByDateUseCase(
    repository: LongitudinalRepository,
  ): ObserveComorbiditiesByDateUseCase = ObserveComorbiditiesByDateUseCase(repository)

  @Provides
  fun provideToggleComorbidityFlareUseCase(
    repository: LongitudinalRepository,
  ): ToggleComorbidityFlareUseCase = ToggleComorbidityFlareUseCase(repository)

  @Provides
  fun provideObserveLifeEventsUseCase(
    repository: LongitudinalRepository,
  ): ObserveLifeEventsUseCase = ObserveLifeEventsUseCase(repository)

  @Provides
  fun provideSaveLifeEventUseCase(
    repository: LongitudinalRepository,
  ): SaveLifeEventUseCase = SaveLifeEventUseCase(repository)

  @Provides
  fun provideDeleteLifeEventUseCase(
    repository: LongitudinalRepository,
  ): DeleteLifeEventUseCase = DeleteLifeEventUseCase(repository)

  @Provides
  fun provideObserveTimelineUseCase(
    repository: LongitudinalRepository,
  ): ObserveTimelineUseCase = ObserveTimelineUseCase(repository)

  // ---- M5 Signal & Insight Engine (T22-T24) ----

  @Provides
  @Singleton
  fun provideSignalEngine(): SignalEngine = SignalEngine()

  @Provides
  fun provideObserveInsightsUseCase(
    repository: LongitudinalRepository,
    signalEngine: SignalEngine,
    signalEngineConfig: SignalEngineConfig,
    clock: Clock,
    dispatchers: AppDispatchers,
  ): ObserveInsightsUseCase =
    ObserveInsightsUseCase(
      repository = repository,
      signalEngine = signalEngine,
      signalEngineConfig = signalEngineConfig,
      clock = clock,
      dispatchers = dispatchers,
    )

  // ---- M6 Clinician Export & Redaction (T26-T28) ----

  @Provides
  @Singleton
  fun provideRedactionEngine(
    stateResolver: StateResolver,
    signalEngine: SignalEngine,
    signalEngineConfig: SignalEngineConfig,
  ): RedactionEngine =
    RedactionEngine(
      stateResolver = stateResolver,
      signalEngine = signalEngine,
      signalEngineConfig = signalEngineConfig,
    )

  @Provides
  fun provideObserveExportSnapshotUseCase(
    profileRepository: ProfileRepository,
    tier2Repository: Tier2Repository,
    longitudinalRepository: LongitudinalRepository,
    redactionEngine: RedactionEngine,
    clock: Clock,
    dispatchers: AppDispatchers,
  ): ObserveExportSnapshotUseCase =
    ObserveExportSnapshotUseCase(
      profileRepository = profileRepository,
      tier2Repository = tier2Repository,
      longitudinalRepository = longitudinalRepository,
      redactionEngine = redactionEngine,
      clock = clock,
      dispatchers = dispatchers,
    )

  @Provides
  fun provideGenerateClinicianPdfUseCase(
    exportRepository: ClinicianExportRepository,
  ): GenerateClinicianPdfUseCase = GenerateClinicianPdfUseCase(exportRepository)

  // ---- ISSUE-004 Trackers & Scheduled Reminders ----

  @Provides
  fun provideObserveTrackersForDateUseCase(
    repository: TrackerRepository,
    clock: Clock,
  ): ObserveTrackersForDateUseCase = ObserveTrackersForDateUseCase(repository, clock)

  @Provides
  fun provideObserveAllTrackersUseCase(
    repository: TrackerRepository,
  ): ObserveAllTrackersUseCase = ObserveAllTrackersUseCase(repository)

  @Provides
  fun provideSaveTrackerUseCase(
    repository: TrackerRepository,
    clock: Clock,
  ): SaveTrackerUseCase = SaveTrackerUseCase(repository, clock)

  @Provides
  fun provideSetTrackerStatusForDateUseCase(
    repository: TrackerRepository,
    clock: Clock,
  ): SetTrackerStatusForDateUseCase = SetTrackerStatusForDateUseCase(repository, clock)

  @Provides
  fun provideToggleTrackerActiveUseCase(
    repository: TrackerRepository,
    clock: Clock,
  ): ToggleTrackerActiveUseCase = ToggleTrackerActiveUseCase(repository, clock)

  @Provides
  fun provideDeleteTrackerUseCase(
    repository: TrackerRepository,
  ): DeleteTrackerUseCase = DeleteTrackerUseCase(repository)

  @Provides
  fun provideSetShowTrackerNotificationDetailsUseCase(
    repository: AppPreferencesRepository,
  ): SetShowTrackerNotificationDetailsUseCase = SetShowTrackerNotificationDetailsUseCase(repository)
}
