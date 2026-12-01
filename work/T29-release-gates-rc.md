# T29 — M6 Release Gates + Release Candidate — Work Log

## Metadata
- **Task:** T29 — M6 Release Gates + Release Candidate
- **Milestone:** M6 — Clinician Review Export & Redaction → Build: Build 6 / RC (`1.0.0-m6-rc1`)
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `versionCode = 7`, `versionName = "1.0.0-m6-rc1"`
- **Links:** Milestone: `milestones/M6-clinician-export.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T26-export-prep-redaction.md` | [x] `work/T27-onepage-summary-pdf.md` | [x] `work/T28-timeline-pdf-share.md` | [x] `milestones/M6-clinician-export.md` | [x] `docs/SECURITY-GUIDE.md`
- **What I learned from previous logs:**
  - Release Candidate requires `versionCode = 7`, `versionName = "1.0.0-m6-rc1"`, Debug DB Diagnostics hidden in release builds (`if (BuildConfig.DEBUG)`), Play Data Safety behavioral verification (offline-first, zero analytics/ads/selling, `checkNoUnauthorizedNetworkDependencies`), accessibility checks (`>=48dp` targets, semantic descriptions, `1.3x` font scale), and full unit + Robolectric suite verification locally (CI skips Robolectric).
  - External P1 blockers `ISSUE-001` and `ISSUE-002` remain open for Clinical/Legal sign-off.
- **Dependency check:** Yes.

## 2. Assumptions
### Before
- A1: Release builds must exclude `DbDiagnosticsRoute` and its Settings entry via `BuildConfig.DEBUG` while preserving Debug diagnostics for QA.

### After
- **Confirmed:** `:app:compileReleaseKotlin` verified clean compilation with `BuildConfig.DEBUG == false`.
- **New (Test Runner):** Offline Robolectric SDK 36 tests require `JAVA_TOOL_OPTIONS="-Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7"` so forked Gradle worker JVMs resolve the pre-cached Robolectric jar.

## 3. Plan
### Planned & Actual
1. Gated `DbDiagnosticsRoute` (`EndoLogApp.kt`) and `settings_open_db_diag_button` (`SettingsScreen.kt`) behind `if (BuildConfig.DEBUG)`.
2. Bumped `/app/build.gradle.kts` to `versionCode = 7`, `versionName = "1.0.0-m6-rc1"` and updated Settings version string (`1.0.0-m6-rc1 (Build 6 · RC)`).
3. Updated M0/M5 tests for Build 6 RC and fixed async Flow timing in `M4LongitudinalModulesRobolectricTest` + added `ShadowAndroidPdfDocument` for SDK 36 JVM Robolectric PDF verification.
4. Executed full unit + Robolectric + lint + network guard + security grep + release Kotlin compile gates.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Build 6 RC version & Settings gate | Assert `BuildConfig.VERSION_CODE == 7`, `VERSION_NAME == "1.0.0-m6-rc1"`, open Settings | Settings displays `1.0.0-m6-rc1 (Build 6 · RC)` | Confirmed | Pass | `M6ClinicianExportRobolectricTest` |
| 2 | Accessibility & 1.3x font scale | Render Export Prep with `fontScale = 1.3f`, Flare Mode previews, `minimumInteractiveComponentSize` + semantic labels | No clipped/overlapping primary actions | Confirmed | Pass | `M6ClinicianExportRobolectricTest`, `ExportPrepScreen.kt` |
| 3 | Play Data Safety & network isolation | Run `checkNoUnauthorizedNetworkDependencies`, manifest permission grep, `Log.*` PHI scan | Zero network deps/permissions, zero clinical log leaks | Confirmed | Pass | `gradle checkNoUnauthorizedNetworkDependencies`, static grep |
| 4 | Release build compilation | Run `gradle :app:compileReleaseKotlin --no-daemon` | Release variant compiles cleanly with Debug diagnostics stripped | Confirmed | Pass | `:app:compileReleaseKotlin` |
| 5 | Full regression suite | Run `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest` (30 tests), `:app:lintDebug`, `:app:assembleDebug` | All tests pass, 0 lint errors, APK builds | Confirmed | Pass | Gradle verification output |

### Automated tests
- `:core:domain:test` (including `M6ExportRedactionTest`): Passed.
- `:core:data:testDebugUnitTest` (including `M6ExportCleanupTest`): Passed.
- `:app:testDebugUnitTest` (30/30 tests across M0–M6 including `ExportViewModelTest` and `M6ClinicianExportRobolectricTest`): Passed.
- `:app:lintDebug`: 0 errors. `:app:assembleDebug` & `:app:compileReleaseKotlin`: Passed.

### Security & Play Data Safety verification
- Offline-first verified (`checkNoUnauthorizedNetworkDependencies` passed; `AndroidManifest.xml` declares only `USE_BIOMETRIC`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`; `android:allowBackup="false"`).
- Static scans for clinical data in `Log.*`, `println(`, and banned diagnostic claims returned 0 issues.

## 5. Result
- **What shipped:** Build 6 / Release Candidate (`versionCode = 7`, `versionName = "1.0.0-m6-rc1"`) with complete offline clinician export, fail-closed redaction, FileProvider sharing, Release Debug-menu gating, and passing automated M0–M6 regression suite.
- **What did NOT ship / external gates remaining:**
  - External Clinical/Legal sign-off on `ISSUE-001` (emergency copy) and `ISSUE-002` (Signal Engine thresholds) — required before public store launch.
  - On-device Accessibility Scanner pass & 5-user / 1–2 clinician Build 6 RC User Test Pack (container has no physical device/emulator).

## 6. Handoff to Next Task
- **Next task (`T30` — 90-day validation):** Distribute Build 6 RC (`1.0.0-m6-rc1`) with the M6 User Test Pack, complete Accessibility Scanner run on real device, and obtain formal Clinical/Legal sign-off on `ISSUE-001` and `ISSUE-002`.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (P1), `issues/ISSUE-002-flare-thresholds-validation.md` (P1).

## 7. Definition of Done
- [x] Code builds (Debug APK + Release Kotlin), existing tests pass, new tests pass
- [ ] Manual test script + Accessibility Scanner on real device (queued in M6 User Test Pack)
- [x] This log filled
- [x] `work/INDEX.md` updated
- [x] Open P1 blockers tracked in `issues/ISSUE-001-*` and `issues/ISSUE-002-*`
- [x] Milestone Exit Gates updated in `milestones/M6-clinician-export.md`
