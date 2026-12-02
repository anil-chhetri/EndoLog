# Issue Context Map

Use this map when scoping AI context for an issue. Attach **only** the active issue file and the matching row below.

---

## 1. Global Hard Exclusions (Never Load Unless Explicitly Requested)
- `work/` — Historical task logs (`T00`–`T29`)
- `milestones/` — Milestone specs (`M0`–`M7`)
- `tasks/` — Master task breakdown
- `docs/` — Architecture, ER diagram, and security audit docs
- `.github/` & `gradle/` — CI workflows and dependency catalogs
- `issues/TEMPLATE-*.md`, `issues/SECURITY_ISSUE_TEMPLATE.md`, and any inactive `ISSUE-*.md`

---

## 2. Feature Area Routing Table

| Issue Area / Keywords | `app` (UI, ViewModel, Platform) | `core/domain` (Logic, Models, UseCases) | `core/data` (DB, DAOs, Repos) | Primary Tests |
| :--- | :--- | :--- | :--- | :--- |
| **Onboarding, App State & Navigation** | `MainActivity.kt`<br>`EndoLogApplication.kt`<br>`navigation/EndoLogRoutes.kt`<br>`ui/EndoLogApp.kt`<br>`ui/MainViewModel.kt`<br>`ui/OnboardingViewModel.kt`<br>`ui/screens/OnboardingScreen.kt`<br>`ui/screens/HomeScreen.kt` | `state/StateResolver.kt`<br>`model/AppPreferences.kt`<br>`usecase/ProfileAndStateUseCases.kt`<br>`usecase/ObserveAppPreferencesUseCase.kt` | `repository/RoomProfileRepository.kt`<br>`preferences/DataStoreAppPreferencesRepository.kt`<br>`db/dao/ProfileDao.kt` | `MainViewModelTest.kt`<br>`M0NavigationRobolectricTest.kt`<br>`M1FlowsRobolectricTest.kt`<br>`StateResolverAndLockTest.kt` |
| **Daily Check-In & Calendar Logging** | `ui/CheckInViewModel.kt`<br>`ui/screens/CheckInScreen.kt`<br>`ui/components/CheckInCalendarCard.kt`<br>`ui/components/EndoLogComponents.kt` | `checkin/CheckInLogic.kt`<br>`usecase/CheckInAndRedFlagUseCases.kt`<br>`model/ClinicalModels.kt`<br>`model/ClinicalEnums.kt` | `repository/RoomClinicalDataRepository.kt`<br>`db/dao/CheckInDao.kt`<br>`db/entity/ProfileAndCheckInEntities.kt` | `CheckInViewModelTest.kt`<br>`M2CheckInAndFlareRobolectricTest.kt`<br>`M2DomainCheckInAndRedFlagTest.kt`<br>`M2CheckInPersistenceTest.kt` |
| **Flare Mode & Red-Flag Safety** | `ui/screens/RedFlagSafetyDialog.kt`<br>`ui/MainViewModel.kt`<br>`ui/CheckInViewModel.kt`<br>`ui/theme/Theme.kt`<br>`ui/theme/Color.kt` | `redflag/RedFlagEvaluator.kt`<br>`config/EmergencyGuidanceConfig.kt`<br>`usecase/SetFlareModeUseCase.kt`<br>`usecase/CheckInAndRedFlagUseCases.kt` | `db/entity/ProfileAndCheckInEntities.kt`<br>`repository/RoomClinicalDataRepository.kt` | `M2CheckInAndFlareRobolectricTest.kt`<br>`M2DomainCheckInAndRedFlagTest.kt` |
| **Tier 2 Capture, Voice & Custom Prompts** | `audio/VoiceAudioBridge.kt`<br>`di/AudioModule.kt`<br>`ui/components/Tier2Components.kt`<br>`ui/components/Tier2Dialogs.kt` | `tier2/AutoTagExtractor.kt`<br>`tier2/RotatingPromptProvider.kt`<br>`tier2/VoiceCaptureContracts.kt`<br>`usecase/Tier2UseCases.kt` | `repository/RoomTier2Repository.kt`<br>`security/EncryptedAudioStorage.kt`<br>`db/dao/VoiceNoteDao.kt`<br>`db/dao/CustomQuestionDao.kt`<br>`db/dao/CustomAnswerDao.kt`<br>`db/dao/TopQuestionDao.kt`<br>`db/entity/Tier2AndPlanningEntities.kt` | `M3Tier2RobolectricTest.kt`<br>`M3DomainTier2Test.kt`<br>`M3Tier2PersistenceTest.kt` |
| **Timeline, Meds, Surgery & Care Team** | `ui/TimelineViewModel.kt`<br>`ui/screens/TimelineScreen.kt`<br>`ui/components/TimelineClinicalDialogs.kt`<br>`ui/components/TimelineModuleCards.kt`<br>`ui/components/TimelineRecordDialogs.kt`<br>`notifications/ReliefReminderScheduler.kt`<br>`di/NotificationModule.kt` | `m4/AdherenceCalculator.kt`<br>`m4/TimelineModels.kt`<br>`usecase/LongitudinalUseCases.kt` | `repository/RoomLongitudinalRepository.kt`<br>`db/dao/TreatmentDao.kt`<br>`db/dao/TreatmentDoseEventDao.kt`<br>`db/dao/MedicationDoseDao.kt`<br>`db/dao/SurgeryDao.kt`<br>`db/dao/ScanReviewDao.kt`<br>`db/dao/CareTeamMemberDao.kt`<br>`db/dao/PhysioLogDao.kt`<br>`db/dao/ComorbidityDao.kt`<br>`db/dao/LifeEventDao.kt`<br>`db/entity/ClinicalHistoryEntities.kt`<br>`db/entity/TreatmentAndMedicationEntities.kt` | `M4LongitudinalModulesRobolectricTest.kt`<br>`M4DomainLongitudinalTest.kt`<br>`M4LongitudinalPersistenceTest.kt` |
| **Insights & Signal Engine** | `ui/InsightsViewModel.kt`<br>`ui/screens/InsightsScreen.kt` | `signal/SignalEngine.kt`<br>`signal/SignalModels.kt`<br>`signal/BaselineAndFlareAnalyzer.kt`<br>`signal/TreatmentAndRecurrenceAnalyzer.kt`<br>`signal/TriggerAndSideEffectAnalyzer.kt`<br>`config/SignalEngineConfig.kt`<br>`usecase/ObserveInsightsUseCase.kt` | `repository/RoomClinicalDataRepository.kt`<br>`repository/RoomLongitudinalRepository.kt` | `InsightsViewModelTest.kt`<br>`M5SignalEngineRobolectricTest.kt`<br>`M5SignalEngineTest.kt` |
| **Clinician Export & Redaction** | `ui/ExportViewModel.kt`<br>`ui/screens/ExportPrepScreen.kt` | `export/ClinicianExportFormatter.kt`<br>`export/ExportModels.kt`<br>`export/RedactionEngine.kt`<br>`usecase/ExportUseCases.kt` | `export/AndroidClinicianExportRepository.kt` | `ExportViewModelTest.kt`<br>`M6ClinicianExportRobolectricTest.kt`<br>`M6ExportRedactionTest.kt`<br>`M6ExportCleanupTest.kt`<br>`ShadowAndroidPdfDocument.kt` |
| **Encrypted Backup, Biometric Lock & DB** | `security/BiometricLockHelper.kt`<br>`ui/DataAndBackupViewModel.kt`<br>`ui/screens/DataBackupScreen.kt`<br>`ui/screens/DbDiagnosticsScreen.kt`<br>`ui/screens/LockScreen.kt`<br>`ui/screens/SettingsScreen.kt` | `lock/AppLockTimeoutEvaluator.kt`<br>`model/DatabaseAndBackupModels.kt`<br>`usecase/AppLockUseCases.kt`<br>`usecase/DatabaseAndBackupUseCases.kt` | `backup/BackupCryptoEngine.kt`<br>`backup/EndoLogBackupArchive.kt`<br>`backup/SafBackupAndExportRepository.kt`<br>`security/KeyManager.kt`<br>`db/EndoLogDatabase.kt`<br>`db/EndoLogDatabaseProvider.kt`<br>`db/EndoLogMigrations.kt` | `BackupCryptoEngineTest.kt`<br>`M1DatabaseMigrationAndBackupTest.kt`<br>`StateResolverAndLockTest.kt` |

---

## 3. Base Path Prefixes
- **`app`**: `app/src/main/java/com/example/`
- **`core/domain`**: `core/domain/src/main/kotlin/com/endolog/core/domain/`
- **`core/data`**: `core/data/src/main/kotlin/com/endolog/core/data/`
- **`app` tests**: `app/src/test/java/com/example/`
- **`core/domain` tests**: `core/domain/src/test/kotlin/com/endolog/core/domain/`
- **`core/data` tests**: `core/data/src/test/kotlin/com/endolog/core/data/`


---

## 4. Ways of Working: 

Read the releavant issue file, think about the changes you are doing to do, add the plan in the same issue file and change the status to working. Start working as planned.


---

## 4. How to Reference in a Prompt
```markdown
Read `issues/CONTEXT_MAP.md` and `issues/ISSUE-003-checkin-calendar-date-logging.md`.
Only open the files listed under **Daily Check-In & Calendar Logging** in `issues/CONTEXT_MAP.md`.
Do not read `work/`, `milestones/`, `tasks/`, `docs/`, or any other file in `issues/`.
Ask before opening any file outside that row.
```