# EndoLog Project Context Map

Use this map as the fast navigation index for the **EndoLog** Android codebase so you do not need to scan unrelated files before making changes.

## 1. Product & Architecture Invariants
- **App Identity**: `EndoLog` — offline-first endometriosis symptom, cycle, treatment, signal-analysis, and clinician PDF export app (`Kotlin`, `Jetpack Compose`, `Material 3`, `Hilt`, `Room + SQLCipher`).
- **Strict Offline & Privacy Rules**:
  - Zero network dependencies (`app/build.gradle.kts` enforces `checkNoUnauthorizedNetworkDependencies`). Never add Retrofit/Ktor/Firebase/cloud sync.
  - Clinical database is encrypted locally with SQLCipher AES-256 + Android Keystore (`KeyManager.kt`).
  - Voice audio files are encrypted offline (`EncryptedAudioStorage.kt`).
  - `MainActivity.kt` enforces `FLAG_SECURE` to block screenshots and recents previews.
  - Lock screen (`LockScreen.kt`) must never reveal any clinical status, check-in summary, or profile data.
  - Export redaction (`RedactionEngine.kt`) is fail-closed: all 5 sensitive categories start `Off`.
- **Two Themes (Always Support Both)**:
  - **Warm Paper Light** (default): calm warm paper canvas (`#F7F5F0`), elevated card surfaces (`#FFFFFF`, subtle warm borders), deep sage/teal primary (`#0F5C58`), warm amber-ochre secondary (`#A65E1E`).
  - **Low-Glare Flare Mode Dark**: opt-in only, `#121212` / `#1C1C1B` / `#222220` dark surfaces with `#EEEBE5` warm off-white ink, strictly **no `#FFFFFF`** backgrounds/text, `0.dp` card tonal elevation, and wider padding (`cardPadding = 20.dp`, `itemGap = 16.dp`).

---

## 2. Gradle Module Map
- `:app` (`app/src/main/java/com/example/...`) — Compose UI, Navigation, ViewModels, Hilt bindings, audio/notifications/biometrics, resources, Robolectric tests.
- `:core:domain` (`core/domain/src/main/kotlin/com/endolog/core/domain/...`) — Pure Kotlin clinical models, business logic, visibility state resolver, deterministic signal engine, export/redaction engine, repository interfaces, use cases.
- `:core:data` (`core/data/src/main/kotlin/com/endolog/core/data/...`) — Encrypted Room/SQLCipher database, 16 DAOs, entities, Room repository implementations, DataStore preferences, Argon2id/AES-GCM `.endolog` backup archive, PDF generator (`AndroidClinicianExportRepository.kt`).

---

## 3. Navigation & Screen-to-ViewModel Routing (`:app`)

**Entry & Shell**:
- `MainActivity.kt` — Sets edge-to-edge, `FLAG_SECURE`, `WindowWidthSizeClass`, hosts `EndoLogApp`.
- `navigation/EndoLogRoutes.kt` — `@Serializable` type-safe routes (pass primitive IDs/tokens only, never clinical payloads).
- `ui/EndoLogApp.kt` — Top-level `Scaffold`, `TopAppBar`, responsive `NavigationBar` (`Compact`) / `NavigationRail` (`Medium`/`Expanded`), biometric lock gate, and `NavHost`.

| Route | Screen (`ui/screens/`) | Primary ViewModel(s) (`ui/`) | Key Components (`ui/components/`) | Focus / Responsibility |
|---|---|---|---|---|
| `OnboardingRoute` | `OnboardingScreen.kt` | `OnboardingViewModel.kt` | `EndoLogComponents` | Cycle/profile preset selection, fertility, HRT/suppression, goals, visibility preview |
| `HomeRoute` | `HomeScreen.kt` | `MainViewModel.kt` | `EndoLogComponents`, `Tier2Components` | Today hero summary + pain bar, 1-tap `Log a bad day`, Export shortcut, Top Question spotlight, Tracking Setup, Flare toggle |
| `CheckInRoute` | `CheckInScreen.kt` | `CheckInViewModel.kt` | `EndoLogComponents`, `Tier2Components`, `Tier2Dialogs`, `TimelineRecordDialogs` | Focus filter (`All`, `Quick Log`, `More Details`, `Notes & Voice`), Calendar button, Tier 1A (<60s), Tier 1B state-aware cards, Red-Flag Safety (`RedFlagSafetyDialog`), Tier 2 voice/prompts/tags/custom questions, explicit `Save Check-In` confirmation |
| `CheckInCalendarRoute` | `CheckInCalendarScreen.kt` | Shared `CheckInViewModel.kt` | `CheckInCalendarCard`, `EndoLogComponents` | Dedicated monthly calendar date picker, saved/partial/flare legend, selected-day summary preview, and direct jump back to Check-In Log Details |
| `TimelineRoute` | `TimelineScreen.kt` | `TimelineViewModel.kt` | `TimelineModuleCards`, `TimelineClinicalDialogs`, `TimelineRecordDialogs` | Chronological stream + Care Modules (`Treatments`, `Rescue Meds`, `Surgery & Scans`, `Care Team`, `Physio`, `Comorbidities`, `Life Events`) |
| `InsightsRoute` | `InsightsScreen.kt` | `InsightsViewModel.kt` | `EndoLogComponents` | Snapshot strip, focus filter (`All`, `Baseline & Flares`, `Treatments`, `Watch & Triggers`), Good-Day baseline, flares, 30d vs 30–90d comparisons, recurrence watch, 72h pre-flare tags, side-effect burden |
| `ExportRoute` | `ExportPrepScreen.kt` | `ExportViewModel.kt`, `MainViewModel.kt` | `EndoLogComponents`, `Tier2Components` | Step filter (`All`, `1. Configure`, `2. Preview`, `3. PDFs`), range presets, 5 fail-closed redaction toggles, live redacted preview, Version A/B PDF generation, share & SAF save |
| `SettingsRoute` | `SettingsScreen.kt` | `MainViewModel.kt` | `EndoLogComponents` | Help & App Guide entry, Flare Mode, Biometric App Lock, quick Fertility status, Data Controls link, Privacy & Regional Emergency config |
| `HelpRoute` | `HelpScreen.kt` | Stateless UI | `EndoLogComponents` | Filterable guide (`All`, `About App`, `Questions`, `Insights & Export`) explaining app behavior & every check-in question |
| `DataBackupRoute` | `DataBackupScreen.kt` | `DataAndBackupViewModel.kt` | `EndoLogComponents` | Passphrase `.endolog` encrypted backup/restore, GDPR JSON/PDF export, permanent delete with `DELETE` guard |
| `DbDiagnosticsRoute` | `DbDiagnosticsScreen.kt` | `DataAndBackupViewModel.kt` | `EndoLogComponents` | Debug-only SQLCipher diagnostics & sample fixture insertion |
| *(Overlay)* | `LockScreen.kt` | `MainViewModel.kt` | `EndoLogComponents` | Neutral biometric/PIN lock overlay (`isLocked == true`) |

---

## 4. Shared UI System (`:app`)
- **Theme (`ui/theme/`)**:
  - `Color.kt`: Warm Paper & Low-Glare Flare Mode color tokens.
  - `Type.kt`: `Outfit` (`res/font/outfit.ttf`) for headlines/titles/tabular numbers + `Plus Jakarta Sans` (`res/font/plus_jakarta_sans.ttf`) for body/labels (`TabularNumberStyle` uses `tnum`).
  - `Shape.kt`: `EndoLogShapes` (`small=12.dp`, `medium=18.dp`, `large=22.dp`), `EndoLogButtonShape` (`14.dp`), `EndoLogChipShape` (`999.dp`).
  - `Theme.kt`: `EndoLogTheme(flareMode = ...)`, `LocalEndoLogColors`, `LocalEndoLogSpacing`, `LocalReducedMotion`.
- **Reusable Primitives (`ui/components/EndoLogComponents.kt`)**:
  - `EndoLogCard(highlighted, isHero)`
  - `EndoLogIconBadge` & `EndoLogSectionHeader`
  - `EndoLogPainBar` (0–10 visual severity bar)
  - `EndoLogFilterBar` + `EndoLogFilterOption` (horizontal focus pill selector)
  - `EndoLogPrimaryButton`, `EndoLogSecondaryButton`, `EndoLogChip`, `EndoLogStatusPill`
  - `EndoLogScaleSelector` (0–10 tactile numeric grid + value pill + pain bar)
  - `EndoLogExpandableCard` (accordion respecting `LocalReducedMotion`)
  - `EndoLogFlareSuggestionBanner`, `EndoLogFlareToggleRow`
- **Adaptive Container (`ui/screens/PlaceholderScreens.kt`)**:
  - `AdaptiveScreenContainer` caps content width at `640.dp` centered for tablets/foldables.
- **Resources**:
  - `app/src/main/res/values/strings.xml` — All user-facing copy.
  - `app/src/main/res/font/` — Local `outfit.ttf` & `plus_jakarta_sans.ttf`.

---

## 5. Domain & Data Quick Index

### `:core:domain` (`core/domain/src/main/kotlin/com/endolog/core/domain/`)
- **Check-In & State**: `checkin/CheckInLogic.kt` (`CheckInOptions`, `CheckInPartialEvaluator`, `SameAsYesterdayMerger`, `FlareQuickBuilder`, `LastLoggedFormatter`, `CheckInCalendarSummarizer`), `state/StateResolver.kt`, `redflag/RedFlagEvaluator.kt`.
- **Models & Config**: `model/ClinicalEnums.kt`, `model/ClinicalModels.kt`, `model/AppPreferences.kt`, `model/DatabaseAndBackupModels.kt`, `config/EmergencyGuidanceConfig.kt`, `config/SignalEngineConfig.kt`, `lock/AppLockTimeoutEvaluator.kt`.
- **Longitudinal & Tier 2**: `m4/TimelineModels.kt`, `m4/AdherenceCalculator.kt`, `tier2/AutoTagExtractor.kt`, `tier2/RotatingPromptProvider.kt`, `tier2/VoiceCaptureContracts.kt`.
- **Deterministic Signal Engine**: `signal/SignalEngine.kt`, `signal/SignalModels.kt`, `signal/BaselineAndFlareAnalyzer.kt`, `signal/TreatmentAndRecurrenceAnalyzer.kt`, `signal/TriggerAndSideEffectAnalyzer.kt`.
- **Clinician Export**: `export/ExportModels.kt`, `export/RedactionEngine.kt`, `export/ClinicianExportFormatter.kt`.
- **Repositories & UseCases**: 6 repository interfaces in `repository/`, 10 usecase files in `usecase/`.

### `:core:data` (`core/data/src/main/kotlin/com/endolog/core/data/`)
- **Database**: `db/EndoLogDatabase.kt`, `db/EndoLogDatabaseProvider.kt`, `db/EndoLogMigrations.kt`, `db/EndoLogTypeConverters.kt`, 4 entity files in `db/entity/`, 16 DAOs in `db/dao/`.
- **Implementations**: `repository/RoomProfileRepository.kt`, `RoomClinicalDataRepository.kt`, `RoomLongitudinalRepository.kt`, `RoomTier2Repository.kt`, `preferences/DataStoreAppPreferencesRepository.kt`, `export/AndroidClinicianExportRepository.kt`, `backup/{BackupCryptoEngine.kt, EndoLogBackupArchive.kt, SafBackupAndExportRepository.kt}`, `security/{EncryptedAudioStorage.kt, KeyManager.kt}`.

### App Platform Bridges (`:app`)
- `di/`: `AppModule.kt`, `AudioModule.kt`, `DomainModule.kt`, `NotificationModule.kt`.
- `audio/VoiceAudioBridge.kt`, `notifications/ReliefReminderScheduler.kt`, `security/BiometricLockHelper.kt`.

---

## 6. Test Suite Map (`app/src/test/java/com/example/`)
Run with `gradle :app:testDebugUnitTest` (or target a single class with `--tests`). Do **not** use `./gradlew`.
- **UI / Robolectric E2E**:
  - `M0NavigationRobolectricTest.kt` — Onboarding, all tabs, Export Prep, Settings, Flare Mode, landscape rail, `1.3f` font scale.
  - `M1FlowsRobolectricTest.kt` — Visibility presets, biometric error fallback, DB diagnostics, backup passphrase & `DELETE` guards.
  - `M2CheckInAndFlareRobolectricTest.kt` — Bad-day quick start, partial->saved, state-aware bleeding, red-flag dialer (`ACTION_DIAL`), calendar date selection.
  - `M3Tier2RobolectricTest.kt` — Voice capture/permissions, prompt rotation, tag confirmation, custom pinned questions, Top Question, life event overflow.
  - `M4LongitudinalModulesRobolectricTest.kt` — Timeline stream, treatments/adherence, rescue meds, surgeries, scans, care team, physio, comorbidities.
  - `M5SignalEngineRobolectricTest.kt` — Baseline, ongoing/resolved flares, treatment 30d/30–90d comparisons & overlap warnings, recurrence watch, 72h triggers, side-effect burden.
  - `M6ClinicianExportRobolectricTest.kt` — RC version gate, 5 fail-closed redaction toggles, PDF generation/share/frozen immutability.
- **ViewModel Unit Tests**: `MainViewModelTest.kt`, `CheckInViewModelTest.kt`, `InsightsViewModelTest.kt`, `ExportViewModelTest.kt`.
- **Test Doubles**: `ShadowAndroidPdfDocument.kt`, `TestAudioModule.kt`, `TestSecurityModule.kt`, `FakeLongitudinalTestSupport.kt`, `FakeTier2TestSupport.kt`.
