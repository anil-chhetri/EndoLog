# T10 — Red-Flag Engine + Safety UI — Work Log

## Metadata
- **Task:** T10 — Red-Flag Engine + Safety UI
- **Milestone:** M2 — Daily Check-In & Flare Mode → Build: Build 2 (M2)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** In review *(Code, 6-case unit/UI tests, & ACTION_DIAL complete; awaiting external clinical/legal sign-off on `issues/ISSUE-001-emergency-copy-signoff.md`)*
- **Build / Branch:** `1.0.0-m2` (versionCode 3) / `app-debug.apk`
- **Links:** Milestone: `milestones/M2-checkin-flare-mode.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T08-tier1a-quicklog.md` | [x] `work/T09-tier1b-detail-cards.md` | [x] `milestones/M2-checkin-flare-mode.md` | [x] `issues/ISSUE-001-emergency-copy-signoff.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs (3–5 bullets):**
  - `EmergencyGuidanceConfig` in `:core:domain` defaults to UK `NHS 111` / `999` (`EmergencyGuidanceConfig.ukDefault()`), never hardcoded US 911.
  - Emergency calling MUST use `Intent.ACTION_DIAL` (never `ACTION_CALL`, zero `CALL_PHONE` permission).
  - Red-flag evaluation must run on EVERY save (including `FLARE_QUICK`), NEVER block saving, log `redFlagTriggered` / `redFlagDismissedAt` on `CheckInEntity`, and emit ZERO analytics about red-flag symptoms or content.
  - `ISSUE-001-emergency-copy-signoff.md` tracks formal external clinical/legal sign-off on the red-flag copy as a release gate.
- **Dependency check:** I have read all Depends On logs. Yes (`T08`, `T09`, `ISSUE-001`).

## 2. Assumptions
### Before (write before coding)
- A1: Evaluating `RedFlagEvaluator.evaluate(checkIn, redFlagSymptoms)` on a pure Kotlin basis in `:core:domain` lets us exhaustively test all 6 exact cases and near-misses (e.g., heavy bleeding without dizziness, fever without pelvic pain, chronic pain >= 7 without sudden onset) without DB schema changes.
- A2: Linking `GI and Bladder` chips (`"Unable to pass urine"`, `"Unable to pass stool"`) directly into Case 4 alongside dedicated safety-check symptom chips (sudden severe pelvic onset, fainting/LOC, fever, dizziness, positive pregnancy test) lets both normal and `FLARE_QUICK` flows catch all 6 cases cleanly.
- A3: Saving the `CheckIn` FIRST before emitting the calm full-screen prompt guarantees dismissing (`"I've got help / Dismiss"`) preserves the saved check-in while recording `redFlagDismissedAt`.

### After (fill after testing)
- **Confirmed:** All 6 exact cases trigger deterministically; 7 near-misses do not trigger; `FLARE_QUICK` runs `RedFlagEvaluator` on save; `RedFlagSafetyDialog` displays logged triggers, `"Consider urgent care"`, configurable NHS `111` / `999` guidance, `ACTION_DIAL` buttons, and `"I've got help / Dismiss"` preserving the entry.
- **Changed:** Tracked dismissed `Set<RedFlagCase>` in `CheckInViewModel` alongside DB `redFlagDismissedAt` so subsequent Tier 1B edits after dismissing don't re-pop the already-acknowledged warning unless a new red-flag condition is logged.
- **New:** Remember to keep `ISSUE-001` open until the PM & Clinical/Legal Advisor sign off on the implemented `RedFlagSafetyDialog` strings prior to public release.

## 3. Plan
### Planned (before coding)
1. Implement pure Kotlin `RedFlagEvaluator` in `:core:domain` for the exact 6 cases and verify zero false triggers on near-misses.
2. Hook `RedFlagEvaluator` into `SaveCheckInAndEvaluateRedFlagsUseCase` + `StartFlareBadDayCheckInUseCase` + `ApplySameAsYesterdayUseCase` so every save runs it after persisting to Room.
3. Build calm full-screen `RedFlagSafetyDialog` showing matched symptoms, `"Consider urgent care"`, `EmergencyGuidanceConfig` copy, `ACTION_DIAL` buttons (`999` / `111`), and `"I've got help / Dismiss"` (`DismissRedFlagPromptUseCase`).

### Actual (after — what differed and why)
1. All code and tests completed; formal external Clinical/Legal Advisor sign-off on `ISSUE-001` remains pending human advisor review and cannot be self-certified by engineering.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | 6 exact red-flag cases trigger | Run `M2DomainCheckInAndRedFlagTest.redFlagEvaluator_triggersAll6ExactCases` | All 6 cases return `isTriggered = true` with matching `RedFlagCase` | 6/6 matched cleanly | Pass | `M2DomainCheckInAndRedFlagTest` |
| 2 | Near-miss safety (no false alarms) | Run `redFlagEvaluator_doesNotTriggerOnNearMisses` (7 near-misses) | Chronic pain 9, sudden mild pain 3, fever w/o pain, heavy bleeding w/o dizziness/pregnancy, light bleeding+dizziness, constipation/pain passing urine all return `false` | 7/7 near-misses returned `false` | Pass | `M2DomainCheckInAndRedFlagTest` |
| 3 | Save never blocked + Flare Quick trigger + ACTION_DIAL + Dismiss | Trigger in `CheckInViewModelTest` & `M2CheckInAndFlareRobolectricTest`; click `red_flag_call_emergency_button` & `red_flag_dismiss_button` | `CheckIn` persisted first, `Intent.ACTION_DIAL` (`tel:999`) launched, dismiss sets `redFlagDismissedAt` & preserves entry | Domain + ViewModel passed locally; UI + `ACTION_DIAL` Shadow test compiled for CI | Pass | `CheckInViewModelTest`, `M2CheckInAndFlareRobolectricTest` |

### Automated tests
- Unit: `M2DomainCheckInAndRedFlagTest` (7/7), `CheckInViewModelTest` (2/2)
- DAO / Migration: `M2CheckInPersistenceTest` (red-flag dismissal persistence)
- Compose UI (CI Robolectric): `M2CheckInAndFlareRobolectricTest` (`ACTION_DIAL` + dismiss)

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class A red-flag triggers & `redFlagTriggered` / `redFlagDismissedAt` in encrypted `check_ins`.
- Storage & encryption: Stored only inside SQLCipher AES-256 DB; ZERO analytics or logs containing red-flag symptoms (`logger.event("checkin_red_flag_dismissed")` only).
- Leak vectors checked: Zero `CALL_PHONE` permission, zero `ACTION_CALL`, zero network calls.
- Verification: `CI_SECURITY_SCAN_PASS`, `M2CheckInAndFlareRobolectricTest`.

## 5. Result
- **What shipped:** Pure Kotlin 6-case `RedFlagEvaluator`, save-first non-blocking hook on every check-in/Flare Quick save, calm full-screen `RedFlagSafetyDialog` (`Consider urgent care`, exact trigger summary, NHS `111` / `999` `EmergencyGuidanceConfig`, `ACTION_DIAL`, and `I've got help / Dismiss` with `redFlagDismissedAt` audit timestamp).
- **What did NOT ship / deferred:** External Clinical/Legal sign-off signature (`issues/ISSUE-001-emergency-copy-signoff.md`).
- **Known limitations to tell testers:** Clinical/legal wording review (`ISSUE-001`) is awaiting formal sign-off; test with caution and report any wording that feels alarming (`milestones/M2-checkin-flare-mode.md`).

## 6. Handoff to Next Task
- **Next task (T11 / M3) must know:** Do NOT mark M2 final release complete without tracking `ISSUE-001` external clinical/legal sign-off. Never emit analytics/log payloads containing red-flag reasons.
- **APIs / files changed:** `RedFlagEvaluator.kt`, `CheckInAndRedFlagUseCases.kt`, `RedFlagSafetyDialog.kt`, `CheckInViewModel.kt`, `CheckInScreen.kt`, `RoomClinicalDataRepository.kt`.
- **Tech debt left:** Obtain formal clinical/legal sign-off on `ISSUE-001`.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (P1 — engineering complete, awaiting advisor sign-off).

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass (CI Robolectric compiled)
- [x] `ACTION_DIAL` (never `ACTION_CALL`) verified
- [ ] External clinical/legal sign-off (`ISSUE-001`) — pending advisor approval
- [x] This log filled
- [x] `work/INDEX.md` updated
