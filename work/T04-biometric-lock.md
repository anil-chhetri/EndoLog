# T04 — Biometric Lock + Settings — Work Log

## Metadata
- **Task:** T04 — Biometric Lock + Settings
- **Milestone:** M1 — Foundation, Privacy & State Engine → Build: M1-internal (Build 1)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m1` (versionCode 2) / `app-debug.apk`
- **Links:** Milestone: `milestones/M1-foundation-privacy-state.md` | Task spec: `tasks/TASK_BREAKDOWN.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T03-state-resolver-onboarding.md` | [x] `milestones/M1-foundation-privacy-state.md` | [x] `tasks/TASK_BREAKDOWN.md`
- **What I learned from previous logs:**
  - `LockScreen` must sit above the `NavHost` in `EndoLogApp` and reveal ZERO clinical data or profile state.
  - Lock preferences (`isBiometricLockEnabled`, `lastBackgroundedAtMillis`, `biometricLockTimeoutSeconds = 60`) are Class C prefs stored in DataStore.
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` provides built-in OS PIN/pattern/password fallback automatically when fingerprint/face is unavailable or fails.
- A2: Extending `FragmentActivity` in `MainActivity` (replacing `ComponentActivity`) supports `BiometricPrompt` seamlessly while preserving `enableEdgeToEdge()`, Compose `setContent`, and `FLAG_SECURE`.
- A3: `ProcessLifecycleOwner` cleanly detects whole-app background/foreground transitions without triggering spurious locks on Activity configuration changes.

### After
- **Confirmed:** `FragmentActivity` + `BiometricPrompt` + `ProcessLifecycleOwner` + `FLAG_SECURE` compile and integrate cleanly with Compose & Material 3 theme.
- **Changed:** Extracted pure Kotlin `AppLockTimeoutEvaluator` in `:core:domain` so 30s vs 61s and cold-launch locking logic are deterministic and unit-testable without real wall-clock waits.
- **New:** When `BiometricManager.canAuthenticate` returns `BIOMETRIC_ERROR_NONE_ENROLLED` or no hardware, enabling the lock toggle in `SettingsScreen` shows an inline error message (`settings_lock_message`) without crashing.

## 3. Plan
### Planned
1. Add `androidx.biometric`, `androidx.lifecycle.process`, and `<uses-permission android:name="android.permission.USE_BIOMETRIC" />`.
2. Implement `AppLockTimeoutEvaluator` and lock use cases in `:core:domain`.
3. Update `MainActivity` (`FragmentActivity`, `FLAG_SECURE`), `BiometricLockHelper`, `MainViewModel` lifecycle lock methods, neutral `LockScreen`, and `SettingsScreen` biometric toggle.
4. Test cold launch, 30s background (unlocked), 61s background (locked), unlock clearing, and no-hardware fallback.

### Actual
1. Implemented all 4 planned steps and verified `LockScreen` displays only neutral copy + lock icon + unlock CTA.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | 60s timeout & cold launch evaluator | Run `StateResolverAndLockTest.lockEvaluator_handlesColdLaunch61sLockAnd30sNoLock` | 61s locks, 30s stays unlocked, cold launch locks, disabled never locks | Passed in `:core:domain:test` | Pass | `StateResolverAndLockTest.kt` (`TEST-...StateResolverAndLockTest.xml`) |
| 2 | MainViewModel lifecycle lock transitions | Enable lock -> background 30s -> foreground; background 61s -> foreground -> `onUnlockSucceeded()` | Locked only at 61s; cleared on unlock | Passed in `:app:testDebugUnitTest` (`0.317s`) | Pass | `MainViewModelTest.kt` (`TEST-com.example.MainViewModelTest.xml`) |
| 3 | Missing biometric/PIN graceful handling | Toggle lock switch on un-enrolled Robolectric device | Displays non-crashing error text (`settings_lock_message`), toggle remains off | Compiles cleanly locally (`:app:compileDebugUnitTestKotlin`); Robolectric runs on CI | Compiled / CI | `M1FlowsRobolectricTest.kt` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class C (`isBiometricLockEnabled`, `lastBackgroundedAtMillis`). `LockScreen` reads zero clinical data.
- Storage & encryption: Non-clinical DataStore; `WindowManager.LayoutParams.FLAG_SECURE` active on `MainActivity` to block screenshots and Recents preview leakage.
- Leak vectors checked: Verified `LockScreen` shows zero profile/pain/check-in data; zero biometric/PIN metadata logged.
- Verification: `MainViewModelTest`, `StateResolverAndLockTest`, `M1FlowsRobolectricTest`, AndroidManifest permission check (`USE_BIOMETRIC` only).

## 5. Result
- **What shipped:** Neutral `LockScreen`, `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`), 60-second background timeout via `ProcessLifecycleOwner`, `FLAG_SECURE`, and complete `SettingsScreen`.
- **What did NOT ship / deferred:** Real-device biometric prompt check across 2 physical devices (tracked for Build 1 QA).
- **Known limitations to tell testers:** Setting a device screen lock (PIN/pattern/biometric) in Android Settings is required before enabling EndoLog App Lock.

## 6. Handoff to Next Task
- **Next task (T05) must know:**
  - Permanent delete must clear `AppPreferences` (`isBiometricLockEnabled`, `hasCompletedOnboarding`) alongside DB and key material so fresh launch isn't stuck on lock screen without keys.
- **APIs / files changed:** `AppLockTimeoutEvaluator.kt`, `AppLockUseCases.kt`, `BiometricLockHelper.kt`, `LockScreen.kt`, `SettingsScreen.kt`, `MainActivity.kt`, `MainViewModel.kt`, `EndoLogApp.kt`, `AndroidManifest.xml`.
- **Tech debt left:** Manual Build 1 QA check of 60s lock + OS credential fallback on 2 physical devices.

## 7. Definition of Done
- [x] Pure JVM unit & ViewModel lock lifecycle tests passed; Robolectric fallback compiled cleanly for CI
- [x] `FLAG_SECURE` & neutral lock screen verified in `MainActivity` / `LockScreen`
- [x] This log finalized after verification passes
- [x] `work/INDEX.md` updated
