# T23 — Treatment Response + Recurrence Watch — Work Log

## Metadata
- **Task:** T23 — Treatment Response + Recurrence Watch
- **Milestone:** M5 — Clinical Signal & Insight Engine → Build: M5-internal
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `1.0.0-m5` (versionCode 6)
- **Links:** Milestone: `milestones/M5-signal-engine.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-002-flare-thresholds-validation.md` | Dependency logs: `work/T22-baseline-flare-recovery.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T22-baseline-flare-recovery.md` | [x] `milestones/M5-signal-engine.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `Surgery` rows store frozen pre-op baselines (`baselinePain`, `baselineFunctionImpact`, `baselineGoodDayRate`) that must never be overwritten by later check-ins.
  - Overlap warnings must use exact calm copy: `"Another treatment changed in this window — effects may overlap"`.
  - Sample sizes must always be explicit (`"Based on X logged days"`), never hiding or skewing thin data.
- **Dependency check:** Yes (`T22`).

## 2. Assumptions
### Before
- A1: Treatment pre-window is `[startDate - 30, startDate - 1]` and post-window is `[startDate + 30, min(startDate + 90, asOfDate, endDate)]`.
- A2: Another treatment `other` overlaps if its `startDate` or `endDate` falls inside `[startDate - 30, min(startDate + 90, asOfDate)]`.

### After
- **Confirmed:** `TreatmentAndRecurrenceAnalyzer` computes pre vs post metrics (avg pain, lost-function days, good days, avg flare recovery) with explicit `"Based on X logged days"`, overlap flags, and all 4 descriptive recurrence indicators.
- **Changed:** None.

## 3. Plan
### Planned
1. Implement `analyzeTreatments` and `evaluateRecurrenceWatch` in `TreatmentAndRecurrenceAnalyzer.kt`.
2. Add unit tests for sample size transparency, `<30` days post-start, overlapping vs non-overlapping treatments, and all 4 recurrence indicators anchored on frozen pre-op baselines.

### Actual
1. Implemented `TreatmentAndRecurrenceAnalyzer.kt` with zero compiler warnings and descriptive non-diagnostic copy.
2. Verified via `M5SignalEngineTest`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | 30d Pre vs 30–90d Post + Sample Sizes | Evaluate treatment with 10 pre days & 22 post days | Exact metrics and `"Based on 10 logged days"` / `"Based on 22 logged days"` | Passed | Pass | `M5SignalEngineTest` |
| 2 | Overlap Detection | Add second treatment starting in `[start - 30, start + 90]` | `hasOverlappingTreatmentChange = true` + overlap warning | Passed | Pass | `M5SignalEngineTest` |
| 3 | Recurrence Watch | Test pre-op pain rebound, falling good-day ratio, lengthening recovery, cyclic->constant shift | All 4 descriptive indicators observed cleanly | Passed | Pass | `M5SignalEngineTest` |

### Automated tests
- Unit: `M5SignalEngineTest` (`:core:domain:test`)

### Security section
- Data touched & classification: Class A `check_ins`, `treatments`, `surgeries` read in-memory only.
- Verification: `CI_SECURITY_SCAN_DONE`.

## 5. Result
- **What shipped:** Pure treatment 30d vs 30–90d comparison, overlap detection, and 4-indicator recurrence watch anchored on frozen pre-surgery baselines.
- **What did NOT ship / deferred:** Trigger co-occurrence, side-effect burden, and Insights Home UI (`T24`).

## 6. Handoff to Next Task
- **Next task (T24) must know:** Wire `TreatmentAndRecurrenceAnalyzer` inside `SignalEngine.evaluate` and render overlap banners and sample sizes on `InsightsScreen`.
- **APIs / files changed:** `TreatmentAndRecurrenceAnalyzer.kt`, `SignalModels.kt`, `M5SignalEngineTest.kt`.

## 7. Definition of Done
- [x] Pure domain treatment response & recurrence watch implemented and unit-tested
- [x] Full Build 5 suite verification (tracked in `T25`)
