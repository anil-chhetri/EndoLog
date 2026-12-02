# T30 — 90-Day Validation & ISSUE-003 Back-Date Multi-Day Logging — Work Log

> Copy this template for every task. Fill Dependency Read + Assumptions BEFORE coding. Fill the rest AFTER. A task without this log is NOT Done.

## Metadata
- **Task:** T30 — 90-Day Validation + ISSUE-003 Calendar-Based Multi-Day Back-Date Logging & Updates
- **Milestone:** M7 — 90-Day Validation → Build: Build 7 / Beta (`1.0.0-m6-rc1`)
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: —
- **Status:** In progress
- **Build / Branch:** `versionCode = 7`, `versionName = "1.0.0-m6-rc1"`
- **Links:** Milestone: `milestones/M7-90day-validation.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-003-checkin-calendar-date-logging.md`, `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T29-release-gates-rc.md` | [x] `milestones/M7-90day-validation.md` | [x] `tasks/TASK_BREAKDOWN.md` | [x] `docs/DATABASE-ER-DIAGRAM.md` (mandatory after M1) | [x] `issues/ISSUE-003-checkin-calendar-date-logging.md`
- **What I learned from previous logs:**
  - `T29` established Build 6 RC (`versionCode = 7`, `versionName = "1.0.0-m6-rc1"`) with `DbDiagnosticsRoute` gated behind `BuildConfig.DEBUG`, `checkNoUnauthorizedNetworkDependencies` enforced, and offline Robolectric SDK 36 tests requiring `JAVA_TOOL_OPTIONS="-Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7"`.
  - `docs/DATABASE-ER-DIAGRAM.md` confirms all 16 Room v2 entities already support `LocalDate` keying and upserts (`check_ins` unique index on `date`; `comorbidities` unique index on `(date, conditionType)`; longitudinal tables indexed on `date`), so ISSUE-003 requires zero schema migrations (`EndoLogDatabase.CURRENT_VERSION == 2` stays backward-compatible).
  - Existing `CheckInViewModel` calendar scaffolding still has a cold-cache overwrite risk when updating an existing back-dated Check-In before flows populate `lastPersistedCheckIns`, stale-date restoration when opening Check-In from Home `"Log a bad day"` / `"Update Today's Check-In"`, non-date-aware Tier 2 / copy labels, and missing back-date fields/controls in several M4 Timeline modules (`Treatment` endDate/dose date, `SideEffect` date, `RescueMedication` date, `Comorbidity` date, and Timeline Check-In jump-to-edit).
  - External P1 blockers `ISSUE-001` and `ISSUE-002` remain open for Clinical/Legal sign-off prior to store release.
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: `GetCheckInByDateUseCase` inside `checkInMutationMutex.withLock` guarantees updating an existing back-dated `CheckIn` never falls back to `newEmptyDraft(targetDate)` and overwrites saved fields.
- A2: Explicitly passing a pending target-date signal from Home (`todayDate`) and Timeline `CHECK_IN` cards (`entry.date`) synchronizes Check-In selection cleanly while preserving the currently browsed calendar date when switching top-level tabs via `nav_checkin_tab`.
- A3: Adding back-date entry and update controls in Timeline modules (`TreatmentEditorDialog`, Treatments dose log date, `SideEffectDialog`, `RescueMedicationDialog`, `CareComorbiditiesCard`, and `TimelineEntryCard`) with `todayDate` defaults preserves 100% of existing M4 tests and touch-target / `1.3x` font rules.

### After (fill after testing)
- **Confirmed:**
- **Changed:**
- **New:**

## 3. Plan
### Planned (before coding)
1. **Domain & DI (`:core:domain`, `DomainModule.kt`):** Add `GetCheckInByDateUseCase(ClinicalDataRepository)` and bind in `DomainModule`.
2. **Back-Date Check-In Persistence & Draft Integrity (`CheckInViewModel.kt`):** Query `getCheckInByDateUseCase(targetDate)` inside `checkInMutationMutex` in `ensureCheckInPersisted` and `persistAndEvaluateSuspend`; verify clearing/updating fields and `freeTextNote` on back dates preserves existing fields and handles rapid date switches cleanly.
3. **Navigation Synchronization & Jump-to-Edit (`EndoLogApp.kt`):** Ensure Home `"Open/Update Check-In"` and `"Log a bad day"` always target `todayDate` on Check-In, Timeline `CHECK_IN` cards include an `"Update log"` action jumping to that back date in Check-In, and bottom-nav / rail `nav_checkin_tab` retains browsing state.
4. **Adaptive Check-In & Tier 2 Back-Date Copy (`CheckInScreen.kt`, `Tier2Components.kt`, `strings.xml`):** Update `Tier2PromptAndTagsCard`, copy-previous-day button label, and past-date banner copy to clearly reflect creating vs updating an existing back-dated log while preserving `testTag`s.
5. **Longitudinal Back-Date Create & Update (`TimelineViewModel.kt`, `TimelineScreen.kt`, `TimelineModuleCards.kt`, `TimelineClinicalDialogs.kt`):** Add editable `endDate` & selectable dose log date for Treatments, `dateText` inputs for Side Effects and Rescue Medications (hiding/skipping delayed reminder on past dates), and selectable `comorbidityDateState` (`flatMapLatest`) for `CareComorbiditiesCard`.
6. **Automated Tests & Full Verification:** Add unit + Robolectric UI tests in `CheckInViewModelTest`, `M2CheckInAndFlareRobolectricTest`, and `M4LongitudinalModulesRobolectricTest`, then run `compile_applet`, `checkNoUnauthorizedNetworkDependencies`, `:core:domain:test`, `:core:data:testDebugUnitTest`, and `:app:testDebugUnitTest`.

### Actual (after — what differed and why)
1.

## 4. Test Cases
> Every test case: Steps | Expected | Actual | Evidence (device / build / test name / screenshot). 'Works' is not evidence.

| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Back-date Check-In create & update | Select past date, log fields, jump away, return & update fields/notes | Existing fields preserved; updated values & calendar status persist | Pending | Pending | Pending |
| 2 | Cold-cache back-date update safety | Seed Check-In directly in repo and update via VM before cache warm | Existing fields merged/preserved, never overwritten with empty draft | Pending | Pending | Pending |
| 3 | Home Today focus vs Timeline Check-In jump-to-edit | Browse past date -> Home `"Log a bad day"` focuses Today; Timeline Check-In `"Update log"` opens back date | Correct target date shown without breaking tab state | Pending | Pending | Pending |
| 4 | Longitudinal back-date create & update | Back-date Treatment endDate & dose, Side Effect, Rescue Med, and Comorbidity toggle/update | Saved to Room & reflected chronologically on Timeline / adherence | Pending | Pending | Pending |

### Automated tests
- Unit: Pending
- DAO / Migration: Pending
- Compose UI: Pending
- Manual QA matrix: Pending

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class A/B clinical records (`CheckIn`, `Treatment`, `TreatmentDoseEvent`, `SideEffectEvent`, `MedicationDose`, `Comorbidity`) stored offline in SQLCipher Room DB v2.
- Storage & encryption: Zero schema changes; SQLCipher AES-256 + Keystore key unchanged; zero cloud/network dependencies (`checkNoUnauthorizedNetworkDependencies`).
- Leak vectors checked: Pending verification.
- Verification: Pending verification.

### Accessibility / Privacy checks (where relevant)
- TalkBack: Pending verification.
- Font 1.3x: Pending verification.
- Contrast / 48dp: Pending verification.
- Airplane-mode: Offline-only guaranteed.
- Redaction / encryption: Pending verification.

## 5. Result
- **What shipped:** Pending implementation & test verification.
- **What did NOT ship / deferred:** 90-day live cohort fieldwork & real-device Accessibility Scanner (requires external beta users & physical device).
- **Known limitations to tell testers:** External clinical/legal sign-off remains tracked in `ISSUE-001` and `ISSUE-002`.

## 6. Handoff to Next Task
- **Next step:** Complete real-device 90-day beta cohort test pack and `ISSUE-001` / `ISSUE-002` clinical sign-off before public store release.
- **APIs / files changed:** Pending implementation.
- **Tech debt left:** None in local offline persistence.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`, `issues/ISSUE-003-checkin-calendar-date-logging.md`.

## 7. Definition of Done
- [ ] Code builds, existing tests pass, new tests pass
- [ ] Manual / automated CUJ test coverage verified (on-device 90-day cohort run queued for beta)
- [ ] This log filled (Dependency Read + Assumptions + Plan + Test Cases + Result + Handoff)
- [ ] `work/INDEX.md` updated
- [ ] No new P0/P1 without an `issues/` file
- [ ] Milestone Exit Gate reviewed in `milestones/M7-90day-validation.md`
