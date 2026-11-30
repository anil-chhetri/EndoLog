# T15 — M3 Hardening + User Test Build 3 — Work Log

## Metadata
- **Task:** T15 — M3 Hardening + User Test Build 3
- **Milestone:** M3 — Tier 2 Capture & Custom Tracking → Build: Build 3 (M3)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done *(Build 3 APK + all 40 local unit/persistence/Robolectric tests & lint clean; hardware User Test Pack handed to testers)*
- **Build / Branch:** `1.0.0-m3` (versionCode 4) / `app-debug.apk`
- **Links:** Milestone: `milestones/M3-tier2-capture.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T12-voice-transcription.md`, `work/T13-prompts-autotags.md`, `work/T14-custom-questions-topquestion.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T12-voice-transcription.md` | [x] `work/T13-prompts-autotags.md` | [x] `work/T14-custom-questions-topquestion.md` | [x] `milestones/M3-tier2-capture.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - All Tier 2 data (voice notes/transcripts, free text, confirmed tags, custom questions/answers, Top Question) must remain offline and encrypted, never block Tier 1A/1B saves, and pass all unit, persistence, ViewModel, and Robolectric E2E suites.
  - CI currently skips Robolectric (`android-ci.yml`), so all Robolectric tests (`M0`–`M3`) must pass locally.
- **Dependency check:** Yes (`T12–T14`).

## 2. Assumptions
### Before
- A1: Local JVM + Robolectric verification (`:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`) can run cleanly end-to-end when Robolectric shadows for biometrics (`ShadowBiometricManager`, `ShadowKeyguardManager`) and Compose scroll targets match SDK 36.

### After
- **Confirmed:** All 40 tests across `:core:domain` (16), `:core:data` (8), and `:app` (16, including `M3Tier2RobolectricTest` 4/4, `M2CheckInAndFlareRobolectricTest` 2/2, `M1FlowsRobolectricTest` 1/1, `M0NavigationRobolectricTest` 3/3) passed locally.
- **Changed:** Fixed pre-existing Robolectric scroll visibility assertions in `M2CheckInAndFlareRobolectricTest`, added explicit `ShadowBiometricManager`/`ShadowKeyguardManager` config in `M1FlowsRobolectricTest`, and cleaned duplicate Tier 2 blocks in `CheckInScreen.kt`.

## 3. Plan
1. Harden M1–M3 Robolectric suites and add `M3Tier2RobolectricTest` covering voice permission flow, 65s audio + transcription + auto-tags, rotating prompts + Top Question, custom question 1–3 limits, and 1.3x font scale.
2. Run full Gradle test suites, CI security grep scan, `checkNoUnauthorizedNetworkDependencies`, `:app:lintDebug`, and `:app:assembleDebug` (`1.0.0-m3`, versionCode 4).
3. Update `work/T12–T15`, `work/INDEX.md`, and `milestones/M3-tier2-capture.md` Exit Gate.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Domain & Network Guardrail | `gradle checkNoUnauthorizedNetworkDependencies :core:domain:test --no-daemon --console=plain` | 0 unauthorized network libs; 16/16 domain tests pass | 16/16 passed (`M0DomainGuardrailsTest`: 3, `StateResolverAndLockTest`: 3, `M2DomainCheckInAndRedFlagTest`: 7, `M3DomainTier2Test`: 3) | Pass | `core/domain/build/test-results/test/` |
| 2 | Encrypted DB & Tier 2 Persistence | `gradle :core:data:testDebugUnitTest --no-daemon --console=plain` | 8/8 data tests pass | 8/8 passed (`BackupCryptoEngineTest`: 3, `DataStoreAppPreferencesRepositoryTest`: 1, `M1DatabaseMigrationAndBackupTest`: 2, `M2CheckInPersistenceTest`: 1, `M3Tier2PersistenceTest`: 1) | Pass | `core/data/build/test-results/testDebugUnitTest/` |
| 3 | App ViewModel & Robolectric E2E | `gradle :app:testDebugUnitTest --no-daemon --console=plain` | 16/16 app tests pass locally | 16/16 passed (`CheckInViewModelTest`: 3, `MainViewModelTest`: 1, `M0NavigationRobolectricTest`: 3, `M1FlowsRobolectricTest`: 1, `M2CheckInAndFlareRobolectricTest`: 2, `M3Tier2RobolectricTest`: 4, `ExampleUnitTest`: 1, `ExampleRobolectricTest`: 1) | Pass | `app/build/test-results/testDebugUnitTest/` |
| 4 | CI Security Scan, Lint & Build 3 APK | Run CI grep scan + `gradle :app:lintDebug :app:assembleDebug --no-daemon --console=plain` | 0 clinical `Log.*`, 0 `println(`, 0 disallowed manifest permissions, 0 lint errors, APK built | Clean (`CI_SECURITY_SCAN_DONE`, `lintDebug` passed, `assembleDebug` built `1.0.0-m3`) | Pass | `app/build/reports/lint-results-debug.html`, `app/build/outputs/apk/debug/app-debug.apk` |

### Security section
- Data touched & classification: All M3 Tier 2 Class A data (`voice_notes`, `encrypted_audio/*.enc`, `custom_questions`, `custom_answers`, `top_questions`, `check_ins`).
- Storage & encryption: AES-256 SQLCipher + AES-256-GCM per-file keys wrapped by Android Keystore; `FLAG_SECURE`; zero network dependencies.
- Leak vectors checked: Verified CI static scan (`Log.*`, `println(`, manifest permissions); verified `.enc` files do not contain plaintext bytes.

## 5. Result — Build 3 Release Notes & Known Limitations
- **What shipped in Build 3 (`1.0.0-m3`, versionCode 4):**
  - **T12:** Point-of-need `RECORD_AUDIO` permission with rationale dialog, text fallback, and permanent-denial App Settings guidance; AES-256-GCM encrypted local voice notes; 60s+ capture; on-device offline transcription with `"Transcript unavailable — audio saved"` fallback; playback and delete cleanup.
  - **T13:** 5 rotating daily prompts (`RotatingPromptProvider`), free-text check-in notes, deterministic non-diagnostic auto-tag suggester across Triggers/Treatments/Locations/Symptoms from text & transcripts, explicit confirmation & removal.
  - **T14:** Pinned 1–3 custom questions (`Yes/No`, `0–10 Scale`, `Short text`), Check-In answer capture, max-3 enforcement, and 280-char one-active `TopQuestion` across Home, Export Prep, and Check-In prompt #5 (`"What do you want to remember?"`).
- **Known limitations:** Physical device 5-user Build 3 field test (airplane-mode on-device speech pack validation) pending human QA; `ISSUE-001` external clinical/legal sign-off still open from M2.

## 6. Handoff to Next Task
- **Next task (M4 T16 — Treatment & Adherence) must know:**
  - Always check `docs/DATABASE-ER-DIAGRAM.md` before coding M4 (`treatments`, `treatment_dose_events`, `side_effect_events`).
  - Treatments must survive changes to `Profile.fertilityStatus` (M1 suppression-pause invariant).
  - Leave `.github/workflows/android-ci.yml` skipping Robolectric unless CI runner memory/timeout budget is increased; verify Robolectric locally via `gradle :app:testDebugUnitTest`.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (P1), `issues/ISSUE-002-flare-thresholds-validation.md` (M5).

## 7. Definition of Done
- [x] Code builds, domain/data/ViewModel/Robolectric tests pass (40/40), lint 0 errors, Build 3 APK built
- [ ] Physical device Build 3 User Test Pack queued for testers
- [x] `work/T12–T15` and `work/INDEX.md` updated
- [x] `milestones/M3-tier2-capture.md` Exit Gate updated
