# T25 — M5 Hardening + User Test Build 5 — Work Log

## Metadata
- **Task:** T25 — M5 Hardening + User Test Build 5
- **Milestone:** M5 — Clinical Signal & Insight Engine → Build: Build 5
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `1.0.0-m5` (`versionCode = 6`)
- **Links:** Milestone: `milestones/M5-signal-engine.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-001-clinical-redflag-threshold-review.md`, `issues/ISSUE-002-flare-thresholds-validation.md` | Dependency logs: `work/T22-baseline-flare-recovery.md`, `work/T23-treatment-response-recurrence.md`, `work/T24-triggers-sideeffect-insights.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T22-baseline-flare-recovery.md` | [x] `work/T23-treatment-response-recurrence.md` | [x] `work/T24-triggers-sideeffect-insights.md` | [x] `milestones/M5-signal-engine.md` | [x] `work/T21-m4-hardening-build4.md`
- **What I learned from previous logs:**
  - All M5 signal computations run strictly offline in pure Kotlin (`:core:domain`) against an injected `Clock` and `SignalEngineConfig` with no schema migrations or network libraries.
  - Clinical insights copy must remain strictly descriptive (never diagnostic or causal, never `"causes"`).
  - `M4LongitudinalModulesRobolectricTest` previously asserted exact Build 4 version constants and needed forward-compatible checks (`>= 5` / `startsWith("1.0.0-m")`).
- **Dependency check:** Yes (`T22`–`T24`).

## 2. Assumptions
### Before
- A1: Bumping `app/build.gradle.kts` to `versionCode = 6` and `versionName = "1.0.0-m5"` plus updating `strings.xml` Build 5 badge keeps M0–M4 regression tests green.
- A2: Local Gradle unit + Robolectric suites (`:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`) and `:app:lintDebug` + `:app:assembleDebug` validate Build 5 readiness offline.

### After
- **Confirmed:** Full 82-test suite, `checkNoUnauthorizedNetworkDependencies`, Android Lint (`lintDebug`), debug APK build (`assembleDebug`), and static security/copy scans all passed.
- **Changed:** Fixed `BaselineAndFlareAnalyzer.formatRecoveryDuration` and `formatOneDecimal` visibility (`public`), removed 3 Kotlin 2 smart-cast Elvis warnings in `TreatmentAndRecurrenceAnalyzer`, replaced deprecated `Icons.Outlined.Label` with `Icons.AutoMirrored.Outlined.Label`, and aligned `M5SignalEngineRobolectricTest` fixture dates with the rolling 30-day baseline window.
- **New:** Multi-node semantics inside `InsightsScreen` cards (`Flare ongoing` status pill + merged item, and overlapping treatment banners) should be queried via child `testTag`s and `performScrollTo()` in UI tests.

## 3. Plan
### Planned
1. Bump Build 5 version (`versionCode = 6`, `versionName = "1.0.0-m5"`) and Build 5 copy/badge strings.
2. Add/verify >=20 `:core:domain` signal engine tests, ViewModel unit tests, and M5 Robolectric E2E tests (including 1.3x font scale and encrypted Room seeding).
3. Run full Gradle test suite, `checkNoUnauthorizedNetworkDependencies`, `:app:lintDebug`, `:app:assembleDebug`, and security/copy scans; finalize M5 logs and Exit Gate.

### Actual
1. Implemented and fixed all compiler warnings, icon deprecation, and Robolectric E2E assertions; ran full verification across all 3 modules (82 tests green).
2. Verified Lint (`:app:lintDebug`), APK build (`:app:assembleDebug`), and CI security grep checks.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Domain Signal Engine Coverage (>=20 tests) | Run `gradle :core:domain:test` | >=20 signal tests + all domain regression tests pass | 47 domain tests passed (`M5SignalEngineTest = 25`), 0 failed | Pass | `core/domain/build/test-results/test/TEST-com.endolog.core.domain.M5SignalEngineTest.xml` |
| 2 | Encrypted Data & App UI Regression + M5 E2E | Run `gradle :core:data:testDebugUnitTest :app:testDebugUnitTest` | All data (9) + app/Robolectric (26) tests pass, including 1.3x font & encrypted Room-to-Insights E2E | 9 data + 26 app tests passed (`M5SignalEngineRobolectricTest = 3`, `InsightsViewModelTest = 1`) | Pass | `app/build/test-results/testDebugUnitTest/TEST-com.example.M5SignalEngineRobolectricTest.xml` |
| 3 | Build 5 Network Guard, Lint & Debug APK | Run `gradle checkNoUnauthorizedNetworkDependencies :app:lintDebug :app:assembleDebug` | 0 unauthorized network deps, 0 lint errors, APK builds cleanly (`1.0.0-m5`, vc 6) | `BUILD SUCCESSFUL`; `lint-results-debug.html` & `app-debug.apk` generated | Pass | `app/build/reports/lint-results-debug.html` |

### Automated tests
- Domain Unit: `47` passed (`M5SignalEngineTest = 25`, `M0`–`M4` domain tests = `22`).
- Data Unit/Room/Backup: `9` passed.
- App Unit + Robolectric UI: `26` passed (`InsightsViewModelTest = 1`, `M5SignalEngineRobolectricTest = 3`, M0–M4 tests = `22`).
- Static Network Guard: `checkNoUnauthorizedNetworkDependencies` passed.

### Security section
- Data touched & classification: Class A health logs (`check_ins`, `treatments`, `side_effect_events`, `surgeries`), processed strictly locally in memory.
- Storage & encryption: Encrypted Room/SQLCipher + Android Keystore; zero new plaintext files or external network SDKs.
- Leak vectors checked: `grep` scan confirmed zero clinical fields in `Log.*` and zero `println(` across all `src/main` modules; `grep` copy audit confirmed zero diagnostic claims or causal `"causes"` copy.
- Verification: `CI_SECURITY_SCAN` + `:app:lintDebug` + `checkNoUnauthorizedNetworkDependencies` green.

### Accessibility / Privacy checks
- Font 1.3x: Verified via `t25_insightsScreen_largeFont130Percent_rendersCleanlyWithoutCrash` + Compose `@Preview(fontScale = 1.3f)`.
- Contrast / 48dp / Flare Mode: Material 3 & `EndoLogTheme(flareMode = true)` preview + `semantics(mergeDescendants = true)` on flare list rows.
- Airplane-mode / Offline: Strictly offline; verified via `checkNoUnauthorizedNetworkDependencies`.

## 5. Result
- **What shipped:** Build 5 (`1.0.0-m5`, `versionCode = 6`) with deterministic Signal Engine (rolling baseline, flare detection & recovery, 14-day cap, 30d vs 30–90d treatment comparison with sample sizes & overlap flags, 4-indicator recurrence watch, 72h pre-flare trigger co-occurrence, side-effect burden ranking) and Insights Home UI.
- **What did NOT ship / deferred:** PDF clinician export & redaction (`M6`: `T26`–`T29`); live 5-user manual User Test Pack run on physical hardware is queued for testers with this Build 5 APK.
- **Known limitations to tell testers:** Clinical red-flag thresholds (`ISSUE-001`) and flare/signal thresholds (`ISSUE-002`) remain open pending clinician/legal sign-off before public release; thresholds live in `SignalEngineConfig` so tuning requires zero DB migration.

## 6. Handoff to Next Task
- **Next task (`T26`) must know:** `ObserveInsightsUseCase` (`SignalEngine.evaluate`) produces the deterministic `InsightsSnapshot` that M6 one-page summary PDF & redaction export can reuse directly without re-implementing calculations.
- **APIs / files changed:** `core/domain/.../signal/*`, `ObserveInsightsUseCase.kt`, `DomainModule.kt`, `InsightsViewModel.kt`, `InsightsScreen.kt`, `PlaceholderScreens.kt`, `EndoLogApp.kt`, `strings.xml`, `app/build.gradle.kts`, `M5SignalEngineTest.kt`, `InsightsViewModelTest.kt`, `M5SignalEngineRobolectricTest.kt`.
- **Tech debt left:** Complete physical-device Build 5 User Test Pack feedback collection (`milestones/M5-signal-engine.md`).
- **Open issues:** `issues/ISSUE-001-clinical-redflag-threshold-review.md`, `issues/ISSUE-002-flare-thresholds-validation.md`.

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass (82 total green)
- [x] Local Robolectric E2E & lint verification pass (User Test Pack on physical devices queued for testers)
- [x] This log filled (Dependency Read + Assumptions + Plan + Test Cases + Result + Handoff)
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file
- [x] Milestone Exit Gate checked (`milestones/M5-signal-engine.md`)
