# T16 — Treatment Log + Adherence + Side Effects — Work Log

## Metadata
- **Task:** T16 — Treatment Log + Adherence + Side Effects
- **Milestone:** M4 — Longitudinal Management Modules → Build: Build 4 (M4)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m4` (versionCode 5)
- **Links:** Milestone: `milestones/M4-longitudinal-modules.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T15-m3-hardening-build3.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T15-m3-hardening-build3.md` | [x] `milestones/M4-longitudinal-modules.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `treatments`, `treatment_dose_events`, and `side_effect_events` already exist in Room DB schema v2 (`TreatmentAndMedicationEntities.kt`); no schema bump is needed.
  - All clinical strings are Class A SQLCipher data and must never appear in `Log.*` or `println()`.
- **Dependency check:** Yes (`T15`, `docs/DATABASE-ER-DIAGRAM.md`, `milestones/M4-longitudinal-modules.md`).

## 2. Assumptions
### Before
- A1: Adherence must be computed by a pure domain function showing exact `taken / expected` counts and missed count (never a bare `%`), with cyclic gap days (`CYCLIC_GAP` or scheduled cyclic gap days) excluded from expected doses, and `PRN` showing count-only with zero adherence denominator/percentage.
- A2: Updating or stopping an existing treatment requires a non-blank `changeReason`.

### After
- **Confirmed:** Pure `AdherenceCalculator.calculate(...)` produces exact strings like `"1 missed of 4 expected"` (`"25/28 taken (3 missed of 28 expected)"`), excludes cyclic gap days (explicit `CYCLIC_GAP` events and scheduled cycle gap days via `cycleActiveDays`/`cycleGapDays`), and emits `PRN — count only` with zero `%`.

## 3. Plan
1. Add `AdherenceCalculator.kt`, `TreatmentAdherenceSummary`, and `LongitudinalRepository` / `LongitudinalUseCases` (`SaveTreatmentUseCase`, `LogTreatmentDoseUseCase`, `LogSideEffectUseCase`, `DeleteSideEffectUseCase`).
2. Add/extend `TreatmentDoseEventDao`, `SideEffectEventDao`, and `RoomLongitudinalRepository`.
3. Build `TimelineScreen` (`Treatments` section), `TreatmentCard`, `TreatmentEditorDialog`, and `SideEffectDialog` wired via `TimelineViewModel`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Adherence denominator & cyclic gaps | Calculate adherence for 25 taken + 3 missed, cyclic schedule with gap days, and PRN treatment | Shows `3 missed of 28 expected`, excludes gap days, PRN shows no adherence % | Exact behavior verified | Pass | `M4DomainLongitudinalTest` |
| 2 | Required change reason & 8 side effects | Edit/stop treatment with blank reason vs valid reason; log `SideEffectType.NAUSEA` | Blank reason returns `ValidationError`; reason + side effect persist | Verified across Room DAO & UI | Pass | `M4LongitudinalPersistenceTest`, `M4LongitudinalModulesRobolectricTest.t16_treatmentAdherenceDenominator_sideEffects_andRequiredEditReason` |

### Security section
- Data touched & classification: Class A `treatments`, `treatment_dose_events`, `side_effect_events` in SQLCipher `endolog_encrypted.db`.
- Leak vectors checked: Zero clinical names/notes in logs; static CI security scan passed (`SECURITY_SCAN_PASSED`).

## 5. Result
- **What shipped:** Full Treatment CRUD (`Continuous`, `Cyclic`, `PRN`), taken/missed/gap-day logging, honest adherence display with explicit denominators, 8-type Side Effect logging with 1–5 severity & notes, and mandatory change-reason enforcement when editing/stopping a treatment.

## 6. Handoff to Next Task
- **Next task (T17 / T21) must know:** `TreatmentDoseEventDao` and `SideEffectEventDao` delete/observe methods cascade on `Treatment` deletion and reuse DB schema v2 without migration changes.
- **APIs / files changed:** `AdherenceCalculator.kt`, `LongitudinalRepository.kt`, `LongitudinalUseCases.kt`, `TreatmentDoseEventDao.kt`, `SideEffectEventDao.kt`, `RoomLongitudinalRepository.kt`, `TimelineViewModel.kt`, `TimelineClinicalDialogs.kt`, `TimelineModuleCards.kt`, `TimelineScreen.kt`.

## 7. Definition of Done
- [x] Code builds, domain/data/Robolectric tests pass
- [x] Log completed and `work/INDEX.md` updated
