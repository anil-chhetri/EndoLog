# T18 — Surgery Timeline + Scan / Review Timeline — Work Log

## Metadata
- **Task:** T18 — Surgery Timeline + Scan / Review Timeline
- **Milestone:** M4 — Longitudinal Management Modules → Build: Build 4 (M4)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m4` (versionCode 5)
- **Links:** Milestone: `milestones/M4-longitudinal-modules.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T17-rescue-meds-reminder.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T17-rescue-meds-reminder.md` | [x] `milestones/M4-longitudinal-modules.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `surgeries` stores frozen `baselinePain`, `baselineFunctionImpact`, and `baselineGoodDayRate` columns directly on the Surgery row so later `CheckIn` rows cannot mutate the pre-surgery snapshot.
  - `scan_reviews` stores `ULTRASOUND`/`MRI`/`CLINICAL_REVIEW`, optional `cystSizeMm`, `nextReviewDate`, and `escalationPlan`.
- **Dependency check:** Yes (`T17`, `docs/DATABASE-ER-DIAGRAM.md`).

## 2. Assumptions
### Before
- A1: `ComputePreSurgeryBaselineSuggestionUseCase` suggests prefill values from the 30 days strictly before `surgeryDate`, while manual user-entered values remain frozen on `Surgery` even as new check-ins arrive.
- A2: Empty surgery and scan states must render helpful guidance rather than errors or placeholder rows.

### After
- **Confirmed:** Pre-surgery baseline persists immutably across later `CheckIn` writes; both surgeries and scans sort chronologically into the unified Timeline and show clear empty cards when empty.

## 3. Plan
1. Implement `ComputePreSurgeryBaselineSuggestionUseCase`, Surgery CRUD, and Scan/Review CRUD in `LongitudinalUseCases` & `RoomLongitudinalRepository`.
2. Add/update `SurgeryDao` and `ScanReviewDao` queries (`getById`, `deleteById`, chronological ordering).
3. Build `SurgeryEditorDialog`, `ScanReviewEditorDialog`, `SurgeryCard`, `ScanReviewCard`, and the `Surgery & Scans` section in `TimelineScreen`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Frozen pre-surgery baseline invariance | Compute suggestion from prior 30 days; save surgery with baseline 8/BEDBOUND/20%; log new check-in pain 2 | Pre-surgery baseline values stay 8/BEDBOUND/0.2f unchanged | Confirmed in domain + Room DB | Pass | `M4DomainLongitudinalTest`, `M4LongitudinalPersistenceTest` |
| 2 | Surgery & Scan empty states + CRUD UI | Open `Surgery & Scans` tab empty -> add Surgery with baseline -> add MRI Scan with cyst size & escalation plan | Empty card `"No surgeries logged yet"` displays first; saved cards render with baseline & escalation plan | Verified end-to-end in UI | Pass | `M4LongitudinalModulesRobolectricTest.t18_t19_t20_surgeryBaseline_scans_careTeam_physio_comorbidities_fertility_andLifeEvents` |

### Security section
- Data touched & classification: Class A `surgeries`, `scan_reviews` stored in SQLCipher `endolog_encrypted.db`.
- Leak vectors checked: Zero clinical data logged; clean `SECURITY_SCAN_PASSED`.

## 5. Result
- **What shipped:** Surgery CRUD with frozen pre-surgery baseline snapshot + optional 30-day prefill button, Scan/Review CRUD (`Ultrasound`, `MRI`, `Clinical Review`) with cyst size, next review date, and escalation plan, and helpful empty states.

## 6. Handoff to Next Task
- **Next task (T19 / M5) must know:** M5 recovery comparisons can read `Surgery.baselinePain`, `Surgery.baselineFunctionImpact`, and `Surgery.baselineGoodDayRate` directly without recomputing from check-ins.
- **APIs / files changed:** `SurgeryDao.kt`, `ScanReviewDao.kt`, `LongitudinalUseCases.kt`, `RoomLongitudinalRepository.kt`, `TimelineRecordDialogs.kt`, `TimelineModuleCards.kt`, `TimelineScreen.kt`.

## 7. Definition of Done
- [x] Code builds, domain/data/Robolectric tests pass
- [x] Log completed and `work/INDEX.md` updated
