# T09 — Tier 1B Expandable Detail Cards (State-Aware) — Work Log

## Metadata
- **Task:** T09 — Tier 1B Expandable Detail Cards (State-Aware)
- **Milestone:** M2 — Daily Check-In & Flare Mode → Build: Build 2 (M2)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m2` (versionCode 3) / `app-debug.apk`
- **Links:** Milestone: `milestones/M2-checkin-flare-mode.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T08-tier1a-quicklog.md` | [x] `milestones/M2-checkin-flare-mode.md` | [x] `tasks/TASK_BREAKDOWN.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs (3–5 bullets):**
  - `check_ins` in DB v2 already defines all Tier 1B columns (`painQualityJson`, `painPattern`, `fatigue`, `brainFog`, `bleeding`, `giSymptomsJson`, `bladderSymptomsJson`, `sleepQuality`, `mood`, `anxiety`, `sexualPain`).
  - `StateResolver` (`ObserveVisibilityStateUseCase`) is the sole source of truth for `showBleedingTracking`, `availableBleedingOptions`, and `notApplicableReason`; UI screens must never switch on `menstruationState` directly.
  - Exact `UX-UI-GUIDE.md §3` labels must be used (`Pain Quality`, `Pain Pattern`, `Fatigue`, `Bleeding`, `GI and Bladder`, `Sleep`, `Mood (Strictly optional)`).
  - Mood/Anxiety must remain strictly optional and never show streaks, badges, or completion penalties.
- **Dependency check:** I have read all Depends On logs. Yes (`T08`).

## 2. Assumptions
### Before (write before coding)
- A1: Persisting the expanded/collapsed `Set<Tier1BSection>` inside `CheckInViewModel` (backed by `SavedStateHandle`) survives save/recomposition and tab switches cleanly.
- A2: Rendering `Bleeding` via `visibilityState.showBleedingTracking` and `visibilityState.availableBleedingOptions` cleanly handles all 5 states (`Post-hysterectomy` hidden with reason, `Continuous hormones` / `Perimenopause` / `Menopause` with `Not applicable`, `Cyclic` with standard 7 options).
- A3: Tier 1B edits save immediately via the exact same `upsertCheckIn` repository method as Tier 1A without triggering partial=false if Tier 1A is still incomplete.

### After (fill after testing)
- **Confirmed:** Zero `when (menstruationState)` branches in UI; `Bleeding` card reads `VisibilityState` exclusively; `SavedStateHandle` preserves open/closed cards; Mood/Anxiety/Sexual pain are completely optional with explicit reassurance copy and zero badges/streaks.
- **Changed:** Included `"Unable to pass stool"` in `GI symptoms` and `"Unable to pass urine"` in `Bladder symptoms` inside `GI and Bladder` so urinary/bowel retention naturally feeds into Red-Flag Case 4 (`RedFlagEvaluator`).
- **New:** Tier 2 (M3) can append below Tier 1B cards cleanly using the same `EndoLogExpandableCard` pattern.

## 3. Plan
### Planned (before coding)
1. Build 1-tap expandable Tier 1B detail cards (`Pain Quality` / `Pain Pattern`, `Fatigue` & Brain fog, `Bleeding` state-aware, `GI and Bladder`, `Sleep`, `Mood (Strictly optional)` + optional `Sexual Pain`), respecting `LocalReducedMotion`.
2. Wire immediate upsert through `CheckInViewModel` and keep expand/collapse state across edits/tab navigation.
3. Verify across all 5 states, partial/full, Flare on/off, 1.3x font, and zero shame/streak copy.

### Actual (after — what differed and why)
1. Implemented and tested across unit, ViewModel, persistence, and Compose UI tests with exact `UX-UI-GUIDE.md §3` terminology.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | State-aware Bleeding card | Onboard as Post-hysterectomy vs Standard cyclic; open Bleeding card | Hidden notice for Post-hysterectomy; 7 options for Cyclic; includes Not applicable for hormone/perimenopause/menopause | Verified in `CheckInViewModelTest`, `StateResolverAndLockTest`, `M2CheckInAndFlareRobolectricTest` | Pass | `CheckInViewModelTest`, `M2CheckInAndFlareRobolectricTest` |
| 2 | Expand/collapse persistence & immediate save | Expand Bleeding & GI cards, tap Fatigue/GI chips, navigate away/back | Expanded state retained in `SavedStateHandle`; saved fields reload on reopen | Verified `toggleSection` + `upsertCheckIn` | Pass | `CheckInViewModelTest`, `M2CheckInPersistenceTest` |
| 3 | Mood optional + zero shame copy | Check strings and UI copy across Home/Check-In | Zero streaks, zero `"You missed..."`, `"Mood (Strictly optional)"` helper visible | Verified across `strings.xml`, `HomeScreen.kt`, `CheckInScreen.kt` | Pass | Security/string inspection + UI tests |

### Automated tests
- Unit: `StateResolverAndLockTest` (3/3), `CheckInViewModelTest` (2/2)
- Compose UI (CI Robolectric): `M2CheckInAndFlareRobolectricTest` (`tier1b_bleeding_hidden_notice`, `tier1b_bladder_unable_to_pass_urine`)

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class A (`sexualPain`, `mood`, `anxiety`) and Class B Tier 1B symptoms in SQLCipher DB.
- Storage & encryption: AES-256 SQLCipher encrypted storage; zero unencrypted logs or DataStore leakage.
- Leak vectors checked: Zero logging of mood, sexual pain, or bleeding state.
- Verification: `CI_SECURITY_SCAN_PASS`, `:app:lintDebug`.

## 5. Result
- **What shipped:** 1-tap expandable Tier 1B detail cards (`Pain Quality` & `Pain Pattern`, `Fatigue` & `Brain fog`, state-aware `Bleeding` via `StateResolver`, `GI and Bladder`, `Sleep`, `Mood (Strictly optional)` & `Anxiety` & optional `Sexual Pain`), reduced-motion aware animations, persisted expansion state, and zero-shame copy.
- **What did NOT ship / deferred:** Voice notes, prompts, auto-tags, Custom Questions (M3).
- **Known limitations to tell testers:** Switching profile state in Settings updates Tier 1B `Bleeding` options immediately without deleting prior saved check-ins.

## 6. Handoff to Next Task
- **Next task (T10) must know:** `GI and Bladder` chips (`Unable to pass stool`, `Unable to pass urine`) and `Bleeding` (`HEAVY`, `CLOTS`) automatically feed into `RedFlagEvaluator`.
- **APIs / files changed:** `CheckInScreen.kt`, `CheckInViewModel.kt`, `EndoLogComponents.kt`, `strings.xml`.
- **Tech debt left:** None.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md`.

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass (CI Robolectric compiled)
- [ ] Physical device manual 5-state QA pending User Test Build 2 testers
- [x] This log filled
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file
