# T24 — Trigger Co-Occurrence + Side-Effect Burden + Insights Home — Work Log

## Metadata
- **Task:** T24 — Trigger Co-Occurrence + Side-Effect Burden + Insights Home
- **Milestone:** M5 — Clinical Signal & Insight Engine → Build: M5-internal
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `1.0.0-m5` (versionCode 6)
- **Links:** Milestone: `milestones/M5-signal-engine.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-002-flare-thresholds-validation.md` | Dependency logs: `work/T23-treatment-response-recurrence.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T23-treatment-response-recurrence.md` | [x] `milestones/M5-signal-engine.md` | [x] `docs/UX-UI-GUIDE.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - Trigger co-occurrence must ONLY count confirmed tags in the 72h strictly before flare onset (`1..72h`), never tags on or after the flare, and must label them `"Often seen before flares"` without causal words (`"causes"`).
  - Side-effect burden ranks `side_effect_events` since `treatment.startDate` by frequency + persistence + severity.
  - `M0NavigationRobolectricTest` asserts `insights_lazy_column` and `"Not enough good days yet"` on initial empty Insights navigation.
- **Dependency check:** Yes (`T23`).

## 2. Assumptions
### Before
- A1: `LongitudinalRepository` already emits `checkIns`, `treatments`, `sideEffectEvents`, and `surgeries` Flows; no new DAO/migration is needed.

### After
- **Confirmed:** `TriggerAndSideEffectAnalyzer`, `SignalEngine`, `ObserveInsightsUseCase`, `InsightsViewModel`, and `InsightsScreen` replace `InsightsPlaceholderScreen` completely while preserving `insights_lazy_column` and M3 + Flare Mode tokens.
- **Changed:** None.

## 3. Plan
### Planned
1. Implement `TriggerAndSideEffectAnalyzer`, `SignalEngine`, and `ObserveInsightsUseCase` in `:core:domain`.
2. Bind `SignalEngine` and `ObserveInsightsUseCase` in `DomainModule.kt`.
3. Create `InsightsViewModel` and `InsightsScreen` (with Light, Flare Mode, and 1.3x Font previews) and wire `InsightsRoute` in `EndoLogApp.kt`.
4. Add unit, ViewModel, and Robolectric tests.

### Actual
1. Completed all domain, DI, ViewModel, and Compose UI components for Insights Home.
2. Verified via `M5SignalEngineTest`, `InsightsViewModelTest`, and `M5SignalEngineRobolectricTest`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | 72h Trigger Lookback Boundary | Tag at -96h, -72h, -24h, 0h (flare day), +24h | Only -72h and -24h counted; post-flare excluded | Passed | Pass | `M5SignalEngineTest` |
| 2 | Side-Effect Ranking | Log events with differing frequency & persistence since `startDate` | Ranked by frequency + persistence + severity; pre-treatment excluded | Passed | Pass | `M5SignalEngineTest` |
| 3 | Insights Home E2E (Empty & Populated) | Launch app, seed encrypted DB, open Insights tab | All 6 sections render with exact copy & zero causal language | Passed | Pass | `M5SignalEngineRobolectricTest` |

### Automated tests
- Unit: `M5SignalEngineTest` (25 tests), `InsightsViewModelTest` (1 test)
- Compose UI (Robolectric): `M5SignalEngineRobolectricTest` (3 tests)

### Security section
- Data touched & classification: Class A `check_ins`, `treatments`, `side_effect_events`, `surgeries`.
- Leak vectors checked: Zero clinical data logged; descriptive non-diagnostic copy only.

## 5. Result
- **What shipped:** 72h trigger co-occurrence analyzer, side-effect burden ranker, `SignalEngine`, `ObserveInsightsUseCase`, `InsightsViewModel`, and full `InsightsScreen`.
- **What did NOT ship / deferred:** Export PDF generation (`M6`).

## 6. Handoff to Next Task
- **Next task (T25) must know:** Complete full Build 5 QA across all modules, lint, and `assembleDebug` for `1.0.0-m5` (versionCode 6).
- **APIs / files changed:** `TriggerAndSideEffectAnalyzer.kt`, `SignalEngine.kt`, `ObserveInsightsUseCase.kt`, `DomainModule.kt`, `InsightsViewModel.kt`, `InsightsScreen.kt`, `PlaceholderScreens.kt`, `EndoLogApp.kt`.

## 7. Definition of Done
- [x] Signal engine + Insights Home implemented
- [x] Full Build 5 test & APK verification (tracked in `T25`)
