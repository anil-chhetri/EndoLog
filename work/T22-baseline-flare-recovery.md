# T22 — Baseline + Flare Detection + Recovery — Work Log

## Metadata
- **Task:** T22 — Baseline + Flare Detection + Recovery
- **Milestone:** M5 — Clinical Signal & Insight Engine → Build: M5-internal
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `1.0.0-m5` (versionCode 6)
- **Links:** Milestone: `milestones/M5-signal-engine.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-002-flare-thresholds-validation.md` | Dependency logs: `work/T21-m4-hardening-build4.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T21-m4-hardening-build4.md` | [x] `milestones/M5-signal-engine.md` | [x] `tasks/TASK_BREAKDOWN.md` | [x] `docs/DATABASE-ER-DIAGRAM.md` | [x] `issues/ISSUE-002-flare-thresholds-validation.md`
- **What I learned from previous logs:**
  - `SignalEngineConfig` already exists in `:core:domain` and is injected via `AppModule`, so thresholds (`>=2` above baseline, `>=7` + impaired function, `within 1 point for 24h`, `14-day cap`, `30-day` rolling baseline, `>=5` Good Days) require zero Room migration.
  - All domain analyzers must be pure Kotlin functions taking injected `Clock` / `asOfDate` and `SignalEngineConfig` with zero `android.*` imports or hidden `now`.
  - Missing/partial data must never fabricate baselines: `<5` Good Days returns `"Not enough good days yet"`.
- **Dependency check:** Yes (`T21`).

## 2. Assumptions
### Before
- A1: `check_ins` stores one row per `LocalDate` with `overallPain`, `functionImpact`, `goodDay`, `createdAt`, `updatedAt`.
- A2: Backdated or fixture check-ins may carry `createdAt` equal to insertion time rather than `date`; timestamp resolution should fall back to `LocalDateTime.of(date, LocalTime.NOON)` when `createdAt.toLocalDate() != date`.

### After
- **Confirmed:** `BaselineAndFlareAnalyzer` evaluates rolling 30-day Good-Day baselines (`>=5` Good Days), flare start/end with 24h recovery stability, and 14-day ongoing flare cap (`"Flare ongoing"`).
- **Changed:** None.
- **New:** Capped >14-day flares finalize cleanly as `"Flare ongoing"` (`isOver14DayCap = true`) once 24h calm readings follow, so subsequent flares in later months remain independently detectable.

## 3. Plan
### Planned
1. Define immutable signal models in `SignalModels.kt`.
2. Implement `BaselineAndFlareAnalyzer` in `:core:domain`.
3. Add unit tests for empty/partial data, `<5` Good Days, `>=5` Good Days, flare start/end, brief-dip continuity, 24h timestamp stability, custom config, and 14-day cap.

### Actual
1. Implemented `SignalModels.kt` and `BaselineAndFlareAnalyzer.kt` in `:core:domain`.
2. Verified via `M5SignalEngineTest` and `M5SignalEngineRobolectricTest`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | `<5` Good Days & Empty/Partial Data | Run `SignalEngine.evaluate` with 0, 1 partial, and 4 Good Days | `"Not enough good days yet"`, no crash, no fabricated baseline | Passed | Pass | `M5SignalEngineTest` |
| 2 | Flare Start, 24h End & Brief Dip | Run `detectFlares` on baseline=2.0 + pain 5..6 + brief 1-day dip + 24h calm | Single flare episode with accurate 48h/72h recovery | Passed | Pass | `M5SignalEngineTest` |
| 3 | 14-Day Cap | Run `detectFlares` on 17-day flare | `isOngoing = true`, `isOver14DayCap = true`, `"Flare ongoing"` | Passed | Pass | `M5SignalEngineTest` |

### Automated tests
- Unit: `M5SignalEngineTest` (`:core:domain:test`)

### Security section
- Data touched & classification: Class A `check_ins` read in-memory only; zero logging of clinical fields.
- Storage & encryption: Read-only computation from encrypted Room DB; no new storage.
- Leak vectors checked: CI security static scan + no `Log.*` or `println(`.
- Verification: `CI_SECURITY_SCAN_DONE`.

## 5. Result
- **What shipped:** Rolling 30-day Good-Day baseline calculator, flare episode detector, 24h recovery stability evaluator, and 14-day ongoing flare cap in `:core:domain`.
- **What did NOT ship / deferred:** Treatment comparison & recurrence watch (`T23`), triggers/side-effects & Insights UI (`T24`).

## 6. Handoff to Next Task
- **Next task (T23) must know:** Consume `BaselineAndFlareAnalyzer.detectFlares` recovery durations (`recoveryHours`) for treatment pre/post window comparison and recurrence recovery-lengthening checks.
- **APIs / files changed:** `SignalModels.kt`, `BaselineAndFlareAnalyzer.kt`, `M5SignalEngineTest.kt`.

## 7. Definition of Done
- [x] Pure domain baseline/flare/recovery logic & unit tests implemented
- [x] Full Build 5 suite verification (tracked in `T25`)
