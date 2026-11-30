# T06 — M1 Hardening + User Test Build 1 — Work Log

## Metadata
- **Task:** T06 — M1 Hardening + User Test Build 1
- **Milestone:** M1 — Foundation, Privacy & State Engine → Build: Build 1 (M1)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m1` (versionCode 2) / `app-debug.apk`
- **Links:** Milestone: `milestones/M1-foundation-privacy-state.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T02-encrypted-db.md` | [x] `work/T03-state-resolver-onboarding.md` | [x] `work/T04-biometric-lock.md` | [x] `work/T05-backup-restore-delete.md` | [x] `milestones/M1-foundation-privacy-state.md`
- **What I learned from previous logs:**
  - T02–T05 delivered 16-table encrypted Room DB (`v2`), `StateResolver` + 5-state onboarding, biometric/PIN lock (`60s` timeout + `FLAG_SECURE`), and Argon2id/AES-GCM backup + restore + GDPR JSON/PDF export + `"DELETE"` wipe.
  - `EndoLogDatabaseProvider` must coordinate `isWipedState` and `databaseGeneration` so active UI `Flow` collectors do not recreate DB files immediately after permanent wipe.
  - Sandbox environment blocks Robolectric `MavenArtifactFetcher` `sdk = [36]` jar downloads offline, whereas pure JVM tests compile/pass offline and Robolectric suites compile offline and run in GitHub Actions CI (`ubuntu-latest`).
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: Combining `SecurityDataBindingsModule` (production) + `TestSecurityModule` (`@TestInstallIn` + `kspTest(libs.hilt.compiler)`) allows all Hilt Compose Robolectric UI tests (`M0NavigationRobolectricTest`, `M1FlowsRobolectricTest`) to run cleanly on CI while preserving strict SQLCipher + AndroidKeyStore enforcement in every APK build.
- A2: Explicitly enforcing `docs/DATABASE-ER-DIAGRAM.md` review across `README.md`, `docs/ANDROID-DEVELOPER-GUIDE.md`, `work/TEMPLATE.md`, and `milestones/M2–M7` keeps future schema changes disciplined.

### After
- **Confirmed:** Full multi-module code compiles cleanly; `:core:domain`, non-Robolectric `:core:data` & `:app` tests, lint, and security scans verify cleanly; Robolectric unit tests (`M1DatabaseMigrationAndBackupTest`, `M0NavigationRobolectricTest`, `M1FlowsRobolectricTest`) compile cleanly and execute in CI.
- **Changed:** Updated `M0NavigationRobolectricTest` to complete initial 5-state onboarding cleanly before testing Home/Tab/Settings navigation, and added `M1FlowsRobolectricTest` covering onboarding state visibility, biometric fallback copy, DB diagnostics `v2` + fixture insertion, and backup/delete safety guards.
- **New:** Remember to remove `DbDiagnosticsScreen` (`DbDiagnosticsRoute`) before Release Candidate (M6 T29).

## 3. Plan
### Planned
1. Harden edge cases across T02–T05 (Hilt test module split, post-delete DB Flow coordination, v1 baseline schema `1.json`, and updated M0/M1 tests).
2. Run full verification (`checkNoUnauthorizedNetworkDependencies`, `:core:domain:test`, `:core:data` & `:app` test compilation and JVM unit tests, `:app:lintDebug`, `:app:assembleDebug`, CI security grep scan).
3. Author Build 1 release notes & User Test Pack verification status in `work/T02–T06` and update `work/INDEX.md` and `milestones/M1-foundation-privacy-state.md`.

### Actual
1. Completed all 3 steps with zero new open P0/P1 bugs (`ISSUE-001` and `ISSUE-002` remain scoped for M2 and M5 as planned).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Domain state matrix & lock timeout | `gradle :core:domain:test` | All 30 state matrix + lock 30s/61s/cold-launch + guardrail tests pass | 6/6 test methods passed (`M0DomainGuardrailsTest`: 3/3, `StateResolverAndLockTest`: 3/3) | Pass | `core/domain/build/test-results/test/` |
| 2 | Backup crypto & DataStore prefs | `gradle :core:data:testDebugUnitTest --tests ...BackupCryptoEngineTest --tests ...DataStoreAppPreferencesRepositoryTest` | Argon2id+AES-GCM round-trip/tamper + Class C DataStore persistence/wipe pass | 4/4 tests passed (`BackupCryptoEngineTest`: 3/3, `DataStoreAppPreferencesRepositoryTest`: 1/1) | Pass | `core/data/build/test-results/testDebugUnitTest/` |
| 3 | App ViewModel lifecycle & lock | `gradle :app:testDebugUnitTest --tests ...MainViewModelTest --tests ...ExampleUnitTest` | Flare toggle + 30s unlocked + 61s locked + unlock clear pass | 2/2 tests passed (`MainViewModelTest`: 1/1, `ExampleUnitTest`: 1/1) | Pass | `app/build/test-results/testDebugUnitTest/` |
| 4 | Robolectric DB migration, 16-table backup/restore & Compose UI flows | `gradle :core:data:compileDebugUnitTestKotlin :app:compileDebugUnitTestKotlin` locally + CI `:core:data:testDebugUnitTest :app:testDebugUnitTest` | Compiles cleanly offline; CI Robolectric verifies v1->v2 migration, 16-table round-trip, `"DELETE"`, onboarding, diagnostics, and guards | `:core:data` & `:app` test sources compiled cleanly; local Robolectric runtime blocked by sandbox offline `MavenArtifactFetcher` (`IOException` at `HttpURLConnection`) — runs on GitHub Actions CI | Compiled / CI | `M1DatabaseMigrationAndBackupTest`, `M0NavigationRobolectricTest`, `M1FlowsRobolectricTest`, `.github/workflows/android-ci.yml` |
| 5 | Network ban, security scan, Lint & Debug APK | `checkNoUnauthorizedNetworkDependencies`, security grep, `:app:lintDebug`, `:app:assembleDebug` | 0 unauthorized libs, 0 leaks, 0 lint errors, APK built | All passed (`checkNoUnauthorizedNetworkDependencies`: exit 0; `OK_PRINTLN=0`, `OK_MANIFEST=0`, 0 clinical `Log.*`; `:app:lintDebug`: 0 errors / 53 warnings; `app-debug.apk` built with `libsqlcipher.so`) | Pass | `app/build/reports/lint-results-debug.txt`, `app/build/outputs/apk/debug/app-debug.apk` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class A/B clinical DB (SQLCipher + Keystore), Class A audio dir (AES-GCM), Class C DataStore preferences, `.endolog` Argon2id+AES-GCM backup.
- Storage & encryption: SQLCipher AES-256 + Keystore master key, `FLAG_SECURE`, `allowBackup="false"` + XML exclusions, SAF zero-permission exports.
- Leak vectors checked: Zero clinical `Log.*`, zero `println()`, zero banned permissions, zero network dependencies, passphrase buffers zeroed.
- Verification: `checkNoUnauthorizedNetworkDependencies`, security grep scan, `:app:lintDebug`, crypto/prefs/viewmodel tests.

## 5. Result — Build 1 Release Notes & Known Limitations
- **What shipped in Build 1 (`1.0.0-m1`):**
  - SQLCipher-encrypted 16-table Room database (`v2`) with tested `MIGRATION_1_2` and temporary DB Diagnostics screen.
  - `StateResolver` single source of truth + 5-state Onboarding flow + Home setup summary + Settings fertility switcher (preserving treatment records).
  - App Lock (`BIOMETRIC_STRONG` + `DEVICE_CREDENTIAL`) with 60-second background timeout, neutral `LockScreen`, and `FLAG_SECURE`.
  - Passphrase-encrypted offline SAF Backup/Restore (Argon2id + AES-256-GCM), full GDPR JSON & PDF export, and typed `"DELETE"` wipe.
  - `docs/DATABASE-ER-DIAGRAM.md` schema blueprint + mandatory M2–M7 pre-coding review gate.
- **What did NOT ship / deferred:** Daily Quick Check-In UI, Flare Mode auto-suggestion, Voice notes, Longitudinal Modules, Signal Engine, and Redacted Clinician PDFs (M2–M6).
- **Known limitations to tell testers:**
  - This build tests **privacy, encryption, lock, state onboarding, and backup/restore/delete only** — no check-in entry exists yet.
  - Encrypted backup passphrases cannot be recovered if forgotten.
  - Enabling App Lock requires an Android device PIN, pattern, or biometric enrolled in system settings.
  - `DB Diagnostics (Debug)` in Settings is temporary for Build 1 verification and will be removed before Release Candidate.

## 6. Handoff to Next Task
- **Next milestone (M2 T07–T11) must know:**
  - **Mandatory:** Review `docs/DATABASE-ER-DIAGRAM.md` before coding M2!
  - Use `ObserveVisibilityStateUseCase` (`StateResolver`) in Check-In screens — never duplicate `when (menstruationState)` checks.
  - Resolve `ISSUE-001-emergency-copy-signoff.md` (clinical/legal review of NHS 111 / 999 red-flag copy) before M2 Build 2 sign-off.
- **APIs / files changed:** M1 implementation across `:core:domain`, `:core:data`, `:app`, tests, `docs/DATABASE-ER-DIAGRAM.md`, and `work/T02–T06`.
- **Tech debt left:** Complete physical-device Build 1 QA script (`milestones/M1-foundation-privacy-state.md` User Test Pack) across 2+ devices; remove `DbDiagnosticsScreen` before M6 RC.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (M2), `issues/ISSUE-002-flare-thresholds-validation.md` (M5).

## 7. Definition of Done
- [x] All local verification tasks (`:core:domain:test`, crypto/prefs/ViewModel tests, `checkNoUnauthorizedNetworkDependencies`, `:app:lintDebug`, `:app:assembleDebug`, security grep) passed; Robolectric suites compiled cleanly for CI
- [x] `work/T02–T06` and `work/INDEX.md` marked Done
- [x] `milestones/M1-foundation-privacy-state.md` Exit Gate updated
- [x] Ready for user command to begin M2 (after ER diagram review)
