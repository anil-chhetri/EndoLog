# T11 — M2 Hardening + User Test Build 2 — Work Log

## Metadata
- **Task:** T11 — M2 Hardening + User Test Build 2
- **Milestone:** M2 — Daily Check-In & Flare Mode → Build: Build 2 (M2)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done *(Engineering Build 2 APK & CI suite ready; external `ISSUE-001` sign-off & 5-user hardware test pack handed over)*
- **Build / Branch:** `1.0.0-m2` (versionCode 3) / `app-debug.apk` (29 MB)
- **Links:** Milestone: `milestones/M2-checkin-flare-mode.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T07-flare-mode-theme.md` | [x] `work/T08-tier1a-quicklog.md` | [x] `work/T09-tier1b-detail-cards.md` | [x] `work/T10-redflag-engine.md` | [x] `milestones/M2-checkin-flare-mode.md`
- **What I learned from previous logs (3–5 bullets):**
  - T07–T10 cover Flare Mode accessibility, Tier 1A partial-save & Same-as-Yesterday & Log-a-bad-day, Tier 1B state-aware cards, and Red-Flag 6-case safety prompt without blocking saves.
  - Existing M0/M1 tests (`M0NavigationRobolectricTest`, `M1FlowsRobolectricTest`, `M1DatabaseMigrationAndBackupTest`) must remain green alongside new M2 domain, data, ViewModel, and Robolectric tests.
  - Sandbox environment executes pure JVM tests, test compilation, lint, security grep, and `assembleDebug` offline; Robolectric runtime executes on GitHub Actions CI.
- **Dependency check:** I have read all Depends On logs. Yes (`T07–T10`).

## 2. Assumptions
### Before (write before coding)
- A1: Updating `M0NavigationRobolectricTest` Check-In tab assertion from placeholder copy to the live Tier 1A `Overall Pain` heading keeps M0 navigation verification intact.
- A2: Recording `ISSUE-001` accurately as awaiting external Clinical/Legal advisor sign-off preserves release-gate integrity rather than prematurely marking P1 closed.

### After (fill after testing)
- **Confirmed:** Multi-module build, `:core:domain:test`, `:core:data` JVM tests, `:app` ViewModel tests, `checkNoUnauthorizedNetworkDependencies`, CI security scan, `:app:lintDebug`, and `:app:assembleDebug` all passed with 0 errors and 0 warnings in M2 Kotlin code.
- **Changed:** Fixed unnecessary `!!` warning in `CheckInScreen.kt` during hardening and re-ran full build/lint/test suite cleanly.
- **New:** Hand off Build 2 (`1.0.0-m2`) to PM/testers with the 5-user User Test Pack script and request Clinical/Legal sign-off on `ISSUE-001`.

## 3. Plan
### Planned (before coding)
1. Bump version metadata to Build 2 (`versionCode = 3`, `versionName = "1.0.0-m2"`).
2. Add comprehensive `:core:domain`, `:core:data`, `CheckInViewModel`, and Robolectric M2 QA matrix tests covering all 5 states x partial/full x Flare on/off x 1.3x font x red-flag 6 cases + near-misses.
3. Run full local verification, security scans, lint, and APK build; write Build 2 release notes & update M2 Exit Gate honestly (calling out `ISSUE-001` external clinical/legal sign-off and physical tester script).

### Actual (after — what differed and why)
1. Completed steps 1–3; `compile_applet` verified after final updates.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Domain M0–M2 suite & network guardrail | `gradle checkNoUnauthorizedNetworkDependencies :core:domain:test :core:data:compileDebugUnitTestKotlin --console=plain` | Exit 0; 13/13 domain tests pass; 0 unauthorized network libs | 13/13 passed (`M0DomainGuardrailsTest`: 3, `StateResolverAndLockTest`: 3, `M2DomainCheckInAndRedFlagTest`: 7); data test sources compiled | Pass | `core/domain/build/test-results/test/` |
| 2 | Core Data & App ViewModel JVM tests | `gradle :core:data:testDebugUnitTest --tests ...BackupCryptoEngineTest --tests ...DataStoreAppPreferencesRepositoryTest` + `:app:testDebugUnitTest` (`ExampleUnitTest`, `MainViewModelTest`, `CheckInViewModelTest`) | All pure JVM suites pass | `BackupCryptoEngineTest`: 3/3, `DataStoreAppPreferencesRepositoryTest`: 1/1, `ExampleUnitTest`: 1/1, `MainViewModelTest`: 1/1, `CheckInViewModelTest`: 2/2 | Pass | `core/data/build/test-results/`, `app/build/test-results/` |
| 3 | CI Security Scan | Check `Log.*`, `println(`, and `AndroidManifest.xml` permissions | Zero unauthorized logging, zero `println`, zero banned permissions | Exited 0 (`CI_SECURITY_SCAN_PASS`) | Pass | Command output |
| 4 | Android Lint & Build 2 APK | `gradle :app:lintDebug :app:assembleDebug --console=plain` | 0 lint errors; `app-debug.apk` built (`1.0.0-m2`) | 0 lint errors (56 warnings); `app-debug.apk` (29M) built cleanly | Pass | `app/build/reports/lint-results-debug.txt`, `app/build/outputs/apk/debug/app-debug.apk` |
| 5 | Robolectric DB persistence & Compose UI matrix | Compiled `:core:data` & `:app` Robolectric test APKs (`M2CheckInPersistenceTest`, `M2CheckInAndFlareRobolectricTest`, `M0NavigationRobolectricTest`, `M1FlowsRobolectricTest`) | Compiles cleanly offline; executes full matrix on GitHub Actions CI | Compiled with 0 errors (`compileDebugUnitTestKotlin` passed) | Compiled / CI | `.github/workflows/android-ci.yml` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: All M2 `CheckIn` Class A/B data in SQLCipher v2 DB; Flare Mode preference Class C in DataStore.
- Storage & encryption: AES-256 SQLCipher + Android Keystore; `FLAG_SECURE`; zero cloud sync; zero red-flag analytics.
- Leak vectors checked: Zero clinical `Log.*`, zero `println()`, zero `INTERNET` / `CALL_PHONE` / storage permissions, `ACTION_DIAL` only.
- Verification: `CI_SECURITY_SCAN_PASS`, `checkNoUnauthorizedNetworkDependencies`, `:app:lintDebug`.

## 5. Result — Build 2 Release Notes & Known Limitations
- **What shipped in Build 2 (`1.0.0-m2`, versionCode 3):**
  - **T07:** Flare Mode `#121212`/`#1E1E1E` theme across Home, Check-In, and Urgent Care views; `LocalReducedMotion`; >=48dp touch targets; 1.3x font stability; `"Turn on Flare Mode?"` once-per-session suggestion at pain `>= 7` (never auto-switching).
  - **T08:** Tier 1A Quick-Log (`Overall Pain` 0–10, `Top Pain Locations`, `Function Impact`, `Good Day` Yes/No) with auto-save on every tap, `"Partial — tap to finish"` / `"Saved"`, `"Same as yesterday"` (copy & fill-empty-only), 1-tap Home `"Log a bad day"`, and zero-guilt `"Last logged: ..."` status.
  - **T09:** 1-tap expandable Tier 1B detail cards (`Pain Quality` & `Pain Pattern`, `Fatigue` & `Brain fog`, `State-Aware Bleeding`, `GI and Bladder`, `Sleep`, `Mood (Strictly optional)` & `Anxiety` & optional `Sexual Pain`) with persisted open/collapse state.
  - **T10:** Pure Kotlin 6-case `RedFlagEvaluator`, non-blocking save-first hook (including `FLARE_QUICK`), calm full-screen `RedFlagSafetyDialog` (`Consider urgent care`, NHS `111`/`999` `EmergencyGuidanceConfig`, `ACTION_DIAL`, and `"I've got help / Dismiss"` preserving entry + recording `redFlagDismissedAt`).
- **What did NOT ship / deferred:** Voice notes, prompts, auto-tags, Custom Questions, Top Question editor (M3); Treatments/Medications/Surgeries/Scans/Physio/Life Events (M4); Signal Engine (M5); Redacted Clinician PDFs (M6).
- **Known limitations to tell testers:**
  - `ISSUE-001`: Formal external clinical/legal advisor sign-off on red-flag wording is still pending final approval.
  - Airplane-mode and 5-user timed field script (`< 60s` Quick-Log, `< 3 taps` Bad-day) should be run on physical devices using Build 2.

## 6. Handoff to Next Task
- **Next task (M3 T12–T15) must know:**
  - **Mandatory pre-coding gate:** Review `docs/DATABASE-ER-DIAGRAM.md` (`voice_notes`, `custom_questions`, `custom_answers`, `top_questions`, `check_ins`) before coding M3!
  - Encrypted audio binaries go in `KeyManager.encryptedAudioDirectory()` with UUID filenames only and AES-256-GCM encryption; save encrypted audio BEFORE attempting offline transcription with `"Transcript unavailable — audio saved"` fallback (`work/T00`).
  - Obtain Clinical/Legal sign-off on `issues/ISSUE-001-emergency-copy-signoff.md` before final RC.
- **APIs / files changed:** M2 domain logic/use cases (`:core:domain`), Room DAO & repository (`:core:data`), Check-In & Safety UI (`:app`), M2 unit/persistence/Robolectric tests, and `work/T07–T11`.
- **Tech debt left:** Complete physical-device Build 2 User Test Pack (5 users incl. >=2 flare days); close `ISSUE-001` upon Clinical/Legal sign-off; remove temporary `DbDiagnosticsScreen` before M6 RC.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (P1 — awaiting external advisor sign-off), `issues/ISSUE-002-flare-thresholds-validation.md` (M5).

## 7. Definition of Done
- [x] Code builds, pure JVM unit & ViewModel tests pass, Robolectric suites compiled for CI, lint 0 errors, Build 2 APK assembled
- [ ] Physical device User Test Pack (5 users) & external `ISSUE-001` advisor sign-off pending human review
- [x] `work/T07–T11` and `work/INDEX.md` updated
- [x] Milestone M2 Exit Gate updated accurately
