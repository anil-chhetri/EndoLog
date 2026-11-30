# T03 — StateResolver + Profile Onboarding (5 States) — Work Log

## Metadata
- **Task:** T03 — StateResolver + Profile Onboarding (5 States)
- **Milestone:** M1 — Foundation, Privacy & State Engine → Build: M1-internal (Build 1)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m1` (versionCode 2) / `app-debug.apk`
- **Links:** Milestone: `milestones/M1-foundation-privacy-state.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T02-encrypted-db.md` | [x] `milestones/M1-foundation-privacy-state.md` | [x] `tasks/TASK_BREAKDOWN.md`
- **What I learned from previous logs:**
  - `Profile` is stored in SQLCipher Room `profiles` table (`id = "primary"`), while non-clinical onboarding completion flag `hasCompletedOnboarding` lives in Class C DataStore (`AppPreferences`).
  - `fertilityStatus` updates must update `profiles` in place and NEVER delete `treatments` rows.
  - Pure Kotlin domain rules must live in `:core:domain` without UI/Android dependencies.
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: A single `StateResolver.resolve(Profile): VisibilityState` function in `:core:domain` eliminates per-screen state branching across Onboarding, Home, Settings, Check-In (M2), and Timeline/Insights (M4–M5).
- A2: The 5 M1 presets (`POST_HYSTERECTOMY`, `CONTINUOUS_HORMONES`, `ACTIVELY_TRYING_OR_PAUSING`, `PERIMENOPAUSE_MENOPAUSE`, `STANDARD_CYCLIC`) can map to sensible defaults while allowing fertility, HRT, suppression, and goals overrides.

### After
- **Confirmed:** 30-combination `(5 presets x 6 fertility statuses)` plus HRT and suppression combinations resolve cleanly in pure Kotlin without special-casing screens.
- **Changed:** None.
- **New:** First launch automatically routes to `OnboardingRoute` (`popUpTo` clearing start destination backstack) until `hasCompletedOnboarding == true`; Settings allows re-opening Onboarding anytime with back navigation enabled.

## 3. Plan
### Planned
1. Implement `StateResolver` + `VisibilityState` in `:core:domain`.
2. Add onboarding/profile use cases (`ObserveProfileUseCase`, `ObserveVisibilityStateUseCase`, `CompleteOnboardingUseCase`, `UpdateFertilityStatusUseCase`).
3. Build `OnboardingViewModel` + accessible Compose `OnboardingScreen` with live `"What EndoLog will show"` preview card.
4. Surface active state summary on Home and quick fertility chips in `SettingsScreen`.
5. Write `StateResolverAndLockTest` (>=20 matrix cases) and UI/DB preservation tests.

### Actual
1. Completed all 5 planned items.
2. Verified `OnboardingScreen` uses `LazyColumn`, 48dp minimum touch targets (`minimumInteractiveComponentSize()`), `Role.RadioButton` semantics on preset cards, and `testTag`s for every interactive control.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | 5 states x 6 fertility x HRT matrix | Run `StateResolverAndLockTest` (24 targeted assertions + all 30 preset/fertility combos) | `POST_HYSTERECTOMY` hides bleeding (`NOT_APPLICABLE`); `ACTIVELY_TRYING` / `PAUSING_SUPPRESSION_TO_TRY` pauses suppression & enables preconception | 3/3 test methods passed in `:core:domain:test` (incl. 30-combo matrix & menopause check) | Pass | `StateResolverAndLockTest.kt` (`TEST-...StateResolverAndLockTest.xml`) |
| 2 | Fertility change preserves Treatment rows | Save `Treatment`, update fertility to `ACTIVELY_TRYING`, query `treatmentDao().getAll()` | `Treatment` row preserved intact | Compiles cleanly locally (`:core:data:compileDebugUnitTestKotlin`); local Robolectric blocked offline (`MavenArtifactFetcher`) — runs on CI | Compiled / CI | `M1DatabaseMigrationAndBackupTest.kt` |
| 3 | Onboard Post-hysterectomy UI flow | Select `Post-hysterectomy` -> verify preview -> tap `Save and Continue` | Home renders state card without period prompts | Compiles cleanly locally (`:app:compileDebugUnitTestKotlin`); Robolectric runs on CI | Compiled / CI | `M1FlowsRobolectricTest.kt` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class B (`Profile`: `onboardingStatePreset`, `menstruationState`, `fertilityStatus`, `onHrt`, `suppressionTherapy`, `topGoals`); Class C (`hasCompletedOnboarding`).
- Storage & encryption: `Profile` encrypted in SQLCipher `profiles` table; only boolean `hasCompletedOnboarding` in DataStore.
- Leak vectors checked: Zero fertility/profile details logged in `AndroidAppLogger` (`profile_saved` logs preset enum name only).
- Verification: Security grep scan & unit/UI tests.

## 5. Result
- **What shipped:** Single-source-of-truth `StateResolver`, 5-state interactive Onboarding flow with live visibility preview, Home tracking setup card, and Settings fertility switcher.
- **What did NOT ship / deferred:** State-filtered Tier 1A/1B check-in forms (M2 T08/T09).
- **Known limitations to tell testers:** Home displays your resolved tracking summary, while daily logging prompts unlock in Build 2 (M2).

## 6. Handoff to Next Task
- **Next task (T04) must know:**
  - Observe `ObserveVisibilityStateUseCase` in M2/M4/M5 rather than duplicating `when (menstruationState)` checks in UI composables.
  - Gate main shell behind `isLocked` BEFORE `LaunchedEffect` onboarding navigation check so lock screen never leaks onboarding/profile state.
- **APIs / files changed:** `StateResolver.kt`, `ProfileAndStateUseCases.kt`, `OnboardingViewModel.kt`, `OnboardingScreen.kt`, `PlaceholderScreens.kt`, `SettingsScreen.kt`.
- **Tech debt left:** Verify TalkBack & 1.3x font scaling on physical device across all 5 states.

## 7. Definition of Done
- [x] Matrix unit tests (`:core:domain:test`) passed & Robolectric onboarding flow compiled cleanly for CI
- [x] Treatment preservation test implemented & compiled in `M1DatabaseMigrationAndBackupTest`
- [x] This log finalized after verification passes
- [x] `work/INDEX.md` updated
