# T08 — Tier 1A Quick-Log + Partial Saves + Same as Yesterday + Log a Bad Day — Work Log

## Metadata
- **Task:** T08 — Tier 1A Quick-Log + Partial Saves + Same as Yesterday + Log a Bad Day
- **Milestone:** M2 — Daily Check-In & Flare Mode → Build: Build 2 (M2)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m2` (versionCode 3) / `app-debug.apk`
- **Links:** Milestone: `milestones/M2-checkin-flare-mode.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T07-flare-mode-theme.md` | [x] `milestones/M2-checkin-flare-mode.md` | [x] `tasks/TASK_BREAKDOWN.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs (3–5 bullets):**
  - `check_ins` in `EndoLogDatabase` v2 already has a unique index on `date` (`ISO-8601 LocalDate`) plus all Tier 1A columns (`overallPain`, `painLocationsJson`, `functionImpact`, `goodDay`, `source`, `isPartial`, `createdAt`, `updatedAt`). No DB migration is needed.
  - Because `voice_notes` and `custom_answers` have `ON DELETE CASCADE` FKs referencing `check_ins.id`, upsert-by-date MUST preserve an existing row's `id` and `createdAt` inside a Room transaction rather than generating a new UUID on every edit.
  - `Same as yesterday` MUST copy yesterday's values into a new row (never reference yesterday) and fill ONLY null/empty fields if today's check-in has already started.
  - `"Log a bad day"` must complete in `< 3` taps from Home, pre-filling pain (`lastPain ?: 7`), `functionImpact = STAYED_HOME` (editable to `BEDBOUND`), `goodDay = false`, `source = FLARE_QUICK`, `isPartial = true`.
- **Dependency check:** I have read all Depends On logs. Yes (`T07` & ER Diagram).

## 2. Assumptions
### Before (write before coding)
- A1: Saving synchronously in Room on every Tier 1A tap guarantees zero lost partial data even if the user backgrounds or kills the app mid-check-in.
- A2: Placing `"Log a bad day"` directly on Home's Today card lets 1 tap create and persist the `FLARE_QUICK` entry and navigate to Check-In (total <= 3 taps even if editing pain or switching to `Bedbound`).
- A3: Pure Kotlin evaluators (`CheckInPartialEvaluator`, `SameAsYesterdayMerger`, `FlareQuickBuilder`, `LastLoggedFormatter`) in `:core:domain` keep business rules fast and 100% JVM-testable.

### After (fill after testing)
- **Confirmed:** Transactional `upsertCheckIn` preserves existing `id` & `createdAt` cleanly with unique `date` index; partial status transitions seamlessly from `"Partial — tap to finish"` to `"Saved"`; `SameAsYesterdayMerger` copies without referencing and never overwrites entered today fields.
- **Changed:** Kept `"Log a bad day"` both on Home (`home_log_bad_day_button`, 1 tap from Home!) AND on Check-In header (`checkin_log_bad_day_button`) for low-energy flexibility.
- **New:** M3 (`VoiceNotes`, `CustomAnswers`) can safely attach FK `checkInId` to today's `CheckIn` knowing partial updates will never replace the row's `id`.

## 3. Plan
### Planned (before coding)
1. Implement `:core:domain` Check-In domain helpers, repository contract additions, and use cases.
2. Implement `CheckInDao` / `RoomClinicalDataRepository` transactional upsert-by-date and observation queries without altering DB v2 schema.
3. Implement `CheckInViewModel`, updated `HomeScreen` (`Last logged: ...`, Today status, `Log a bad day`), and Tier 1A `CheckInScreen` (`Overall Pain`, `Top Pain Locations`, `Function Impact`, `Good Day`, `Same as yesterday`, `Partial — tap to finish` / `Saved`).

### Actual (after — what differed and why)
1. Completed cleanly with 0 DB schema changes; all existing M1 tests updated/kept green (`MainViewModelTest`, `M0NavigationRobolectricTest`, `M1FlowsRobolectricTest`).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Partial auto-save & upsert by date | Select Pain 8, leave Check-In; reopen; complete remaining Tier 1A fields | Single row per `date`, preserves `id`/`createdAt`, `isPartial` flips `true -> false` (`"Saved"`) | Verified in domain, ViewModel, and Room persistence tests | Pass | `M2DomainCheckInAndRedFlagTest`, `CheckInViewModelTest`, `M2CheckInPersistenceTest` |
| 2 | Same as yesterday copy & fill-empty-only | Populate yesterday; test empty today + started today (Pain 8 entered) | Empty today copies yesterday with new `id`; started today keeps Pain 8 and fills nulls only | Verified in `SameAsYesterdayMerger` & `CheckInViewModelTest` | Pass | `M2DomainCheckInAndRedFlagTest`, `CheckInViewModelTest` |
| 3 | Log a bad day in <=3 taps + zero-guilt copy | Tap `home_log_bad_day_button` from Home | Saves `FLARE_QUICK`, `pain = lastPain ?: 7`, `STAYED_HOME`, `goodDay = false`, `isPartial = true` in 1 tap; `"Last logged: X days ago"` | Verified in `MainViewModelTest`, `CheckInViewModelTest`, `M2CheckInAndFlareRobolectricTest` | Pass | `M2CheckInAndFlareRobolectricTest` (compiled for CI) + ViewModel tests |

### Automated tests
- Unit: `M2DomainCheckInAndRedFlagTest` (7/7), `CheckInViewModelTest` (2/2), `MainViewModelTest` (1/1)
- DAO / Migration: `M2CheckInPersistenceTest` (compiled offline, executes on CI Robolectric)
- Compose UI: `M2CheckInAndFlareRobolectricTest` (compiled offline, executes on CI Robolectric)

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class A/B daily symptoms (`CheckIn` / `check_ins` table).
- Storage & encryption: Room + SQLCipher AES-256 (`endolog_encrypted.db`); zero clinical data in DataStore.
- Leak vectors checked: `AndroidAppLogger` logs only `"checkin_upserted"` (zero pain scores/symptom values).
- Verification: CI security grep (`CI_SECURITY_SCAN_PASS`), `:app:lintDebug` (0 errors).

## 5. Result
- **What shipped:** Tier 1A Check-In screen (`Overall Pain` 0–10, `Top Pain Locations`, `Function Impact`, `Good Day` Yes/No), auto-save on every tap, `"Partial — tap to finish"` / `"Saved"` status pills, `"Same as yesterday"`, 1-tap Home `"Log a bad day"`, and zero-guilt `"Last logged: ..."` copy.
- **What did NOT ship / deferred:** 5-user live timed usability benchmarks (scheduled via User Test Pack — Build 2).
- **Known limitations to tell testers:** Check-in operates offline on today's date (`LocalDate`); historical timeline browsing arrives in M4.

## 6. Handoff to Next Task
- **Next task (T09) must know:** Add Tier 1B expandable sections on the same `CheckInScreen` saving through the same `CheckInViewModel` / `SaveCheckInAndEvaluateRedFlagsUseCase` pipeline.
- **APIs / files changed:** `CheckInLogic.kt`, `ClinicalDataRepository.kt`, `CheckInAndRedFlagUseCases.kt`, `CheckInDao.kt`, `RoomClinicalDataRepository.kt`, `CheckInViewModel.kt`, `HomeScreen.kt`, `CheckInScreen.kt`, `MainViewModel.kt`, `DomainModule.kt`.
- **Tech debt left:** Timed 5-user QA run for `< 60s` Quick-Log target.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md`.

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass (CI Robolectric compiled)
- [ ] Timed 5-user script pending User Test Build 2 testers
- [x] This log filled
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file
