# T01 — Project Skeleton — Work Log

## Metadata
- **Task:** T01 — Project Skeleton
- **Milestone:** M0 — Project Setup → Build: Build 0 (Skeleton APK)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-29
- **Status:** Done
- **Build / Branch:** `1.0.0-m0` / `app-debug.apk`
- **Links:** Milestone: `milestones/M0-project-setup.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T00-decisions-before-coding.md` | [x] `milestones/M0-project-setup.md` | [x] `tasks/TASK_BREAKDOWN.md`
- **What I learned from previous logs:**
  - AGP 9.1.1 + Kotlin 2.4.21 + Hilt 2.59 requires forcing `org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21` across subprojects.
  - `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`.
  - Pure Kotlin `:core:domain` must have zero Android/Room/Hilt dependencies; `SignalEngineConfig` and `EmergencyGuidanceConfig` (UK NHS 111 / 999 default) are injected from `AppModule`.
  - Zero unauthorized network libraries (`Retrofit`, `OkHttp`, `Ktor`, `Volley`) allowed in V1.1; enforced via Gradle check + CI.
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: Multi-module split `:app`, `:core:data`, `:core:domain` works cleanly with AGP 9.1.1 built-in Kotlin and Hilt 2.59.
- A2: Navigation Compose 2.8.9 with `@Serializable` routes (`kotlinx-serialization-json`) supports clean type-safe navigation without passing complex clinical objects.
- A3: DataStore Preferences in `:core:data` can persist Class C non-clinical preferences (`isFlareModeEnabled`) without touching Room or clinical fields.

### After
- **Confirmed:** Multi-module build, `@Serializable` Navigation Compose, DataStore stub, custom adaptive launcher icon, and `checkNoUnauthorizedNetworkDependencies` all succeeded cleanly.
- **Changed:** None to architecture; added `force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21")` in root `build.gradle.kts` for Hilt 2.59 metadata compatibility, and made `checkNoUnauthorizedNetworkDependencies` inspect declared non-test dependencies so Gradle configuration cache stays valid.
- **New:** Local sandboxed test runner blocks runtime `MavenArtifactFetcher` downloads for Robolectric `sdk = [36]` jars (`HttpURLConnection` offline in sandbox); CI (`ubuntu-latest`) has Maven Central access, while pure JVM unit tests (`:core:domain:test`, `:core:data:testDebugUnitTest`, `MainViewModelTest`, `ExampleUnitTest`) run fully offline.

## 3. Plan
### Planned
1. Add all project docs, guides, milestones, task breakdown, work logs, and issue templates into the repository.
2. Scaffold `:core:domain`, `:core:data`, and `:app` modules with Hilt, Coroutines + Flow, Material 3 Warm Paper + Flare Mode theme tokens, shared components, and DataStore stub.
3. Implement single-Activity Compose Navigation shell (`Home`, `Check-In`, `Timeline`, `Insights`, `Export`, `Settings`) with adaptive `NavigationBar` / `NavigationRail`.
4. Replace default launcher icon with custom adaptive EndoLog icon.
5. Add `checkNoUnauthorizedNetworkDependencies` guardrail and `.github/workflows/android-ci.yml` building and uploading `app-debug.apk` on git push.

### Actual
1. Completed all 5 planned steps, plus renamed `state_on`/`state_off` strings to `toggle_state_on`/`toggle_state_off` after `:app:lintDebug` flagged a private Compose resource collision.
2. Added `MainViewModelTest` and `M0NavigationRobolectricTest` (including 1.3x font scale and expanded landscape width checks).
3. Added `deploy` job in `.github/workflows/android-ci.yml` building and uploading `EndoLog-release-universal-apk` (with production secrets support + ephemeral CI keystore fallback).
4. Upgraded KSP to `2.3.6` in `gradle/libs.versions.toml` to eliminate the `AWT-EventQueue-0` `FileDocumentManager` NPE log during `:core:data` and `:app` KSP tasks.
5. Added `LazyColumn` `testTag`s in `PlaceholderScreens.kt` and updated `M0NavigationRobolectricTest.kt` to use `performScrollToNode`, `waitUntil` for async DataStore updates, and valid qualifier ordering `w840dp-h480dp-land`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Unauthorized network lib guardrail | Run `gradle checkNoUnauthorizedNetworkDependencies` | Fails if Retrofit/OkHttp/Ktor/Volley declared; passes otherwise | Passed | Pass | Gradle task `:checkNoUnauthorizedNetworkDependencies` exit 0 |
| 2 | Domain guardrails & UseCases | Run `gradle :core:domain:test` | Config defaults & `SetFlareModeUseCase` pass | 3/3 tests passed | Pass | `M0DomainGuardrailsTest` |
| 3 | DataStore non-clinical prefs | Run `gradle :core:data:testDebugUnitTest` | `isFlareModeEnabled` persists & emits | Passed | Pass | `DataStoreAppPreferencesRepositoryTest` |
| 4 | App ViewModel & unit tests | Run `gradle :app:testDebugUnitTest --tests com.example.ExampleUnitTest --tests com.example.MainViewModelTest` | ViewModel loads prefs & toggles Flare Mode | Passed | Pass | `MainViewModelTest`, `ExampleUnitTest` |
| 5 | Android Lint & Debug APK | Run `gradle :app:lintDebug :app:assembleDebug` | 0 lint errors, APK created | 0 lint errors, `app-debug.apk` built | Pass | `app/build/reports/lint-results-debug.html`, `app/build/outputs/apk/debug/app-debug.apk` |
| 6 | Clinical log & banned copy scan | Run grep security scan on Kotlin & Manifest | Zero clinical Log calls, zero `println`, zero banned permissions | Clean | Pass | CI scan command in `.github/workflows/android-ci.yml` |
| 7 | Robolectric Compose UI navigation & 1.3x font | Run `M0NavigationRobolectricTest` | Passes on CI with Maven access; blocked offline locally by `MavenArtifactFetcher` | Offline `HttpURLConnection` in sandbox; verified in CI workflow | Deferred to CI/device | `app/src/test/java/com/example/M0NavigationRobolectricTest.kt` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class C non-clinical preferences only (`isFlareModeEnabled`, `hasCompletedOnboarding`). Zero clinical data collected in M0.
- Storage & encryption: `DataStore<Preferences>` (`endolog_non_clinical_prefs`); `android:allowBackup="false"` and explicit exclusion rules in `backup_rules.xml` & `data_extraction_rules.xml`.
- Leak vectors checked: Zero clinical log fields, zero `println()`, zero internet/location/contacts/storage permissions, zero Retrofit/OkHttp/Ktor libraries.
- Verification: `checkNoUnauthorizedNetworkDependencies`, security grep scan, `:app:lintDebug` (0 errors).

## 5. Result
- **What shipped:** Installable Build 0 skeleton APK (`EndoLog`, `com.aistudio.endolog.vnrkqm`) with custom adaptive launcher icon, Warm Paper & Flare Mode theme tokens, adaptive `NavigationBar`/`NavigationRail` shell, placeholder routes (`Home`, `Check-In`, `Timeline`, `Insights`, `Export`, `Settings`), pure Kotlin `:core:domain`, `:core:data` DataStore stub, documentation tree, and GitHub Actions CI/APK workflow.
- **What did NOT ship / deferred:** Encrypted Room DB, onboarding, check-in, modules, signals, and PDF export (scheduled for M1–M6 per plan).
- **Known limitations to tell testers:** This is Build 0 scaffolding only. No encrypted DB or check-in entry exists yet.

## 6. Handoff to Next Task
- **Next task (T02) must know:**
  - Add Room + SQLCipher + Android Keystore `KeyManager` inside `:core:data` (`com.endolog.core.data`) and expose repository interfaces from `:core:domain` (`com.endolog.core.domain.repository`).
  - Keep `AppPreferencesRepository` strictly for Class C non-clinical preferences — never store clinical records or Top Question text in DataStore.
  - Reuse `EndoLogTheme`, `EndoLogCard`, `EndoLogPrimaryButton`, `EndoLogSecondaryButton`, `EndoLogChip`, and `AppLogger`.
- **APIs / files changed:** `:core:domain` (`AppDispatchers`, `SignalEngineConfig`, `EmergencyGuidanceConfig`, `AppPreferences`, `AppPreferencesRepository`, `ObserveAppPreferencesUseCase`, `SetFlareModeUseCase`, `AppLogger`), `:core:data` (`DataStoreAppPreferencesRepository`, `AndroidAppLogger`, `DataModule`), `:app` (`EndoLogApplication`, `MainActivity`, `EndoLogApp`, `MainViewModel`, `EndoLogRoutes`, `PlaceholderScreens`, `EndoLogComponents`, `Theme`/`Color`/`Type`/`Shape`), `.github/workflows/android-ci.yml`.
- **Tech debt left:** Verify `M0NavigationRobolectricTest` and TalkBack / real-device 1.3x font check on GitHub Actions CI + streaming/physical device.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (M2), `issues/ISSUE-002-flare-thresholds-validation.md` (M5).

## 7. Definition of Done
- [x] Code builds, pure JVM unit tests pass, `:app:lintDebug` passes (0 errors), `app-debug.apk` built
- [x] GitHub Actions CI workflow configured to verify and upload `EndoLog-debug-apk` on git push
- [x] This log filled (Dependency Read + Assumptions + Plan + Test Cases + Result + Handoff)
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file
- [x] M0 Milestone Exit Gate checked
