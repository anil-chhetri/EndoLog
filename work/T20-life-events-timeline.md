# T20 — Life Events + Timeline View — Work Log

## Metadata
- **Task:** T20 — Life Events + Timeline View
- **Milestone:** M4 — Longitudinal Management Modules → Build: Build 4 (M4)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m4` (versionCode 5)
- **Links:** Milestone: `milestones/M4-longitudinal-modules.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T19-careteam-physio-comorbidities.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T19-careteam-physio-comorbidities.md` | [x] `milestones/M4-longitudinal-modules.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `M0NavigationRobolectricTest` asserts the Timeline screen keeps `timeline_lazy_column` and `"No timeline entries yet"` when empty.
  - Life Events must have ONLY 2 entry points: `+ Life event` on Timeline and `+ Life event` in Check-In overflow menu (never a separate standalone module tab), and must enforce `title <= 120` chars.
  - Empty Timeline must never fabricate placeholder life events.
- **Dependency check:** Yes (`T19`, `docs/DATABASE-ER-DIAGRAM.md`).

## 2. Assumptions
### Before
- A1: `TimelineBuilder.build(...)` combines `CheckIn`, `Treatment`, `MedicationDose`, `Surgery`, `ScanReview`, `PhysioLog`, flaring `Comorbidity`, and `LifeEvent` items into descending chronological order (`TimelineEntry`).
- A2: Presenting section chips (`Timeline`, `Treatments`, `Rescue Meds`, `Surgery & Scans`, `Care & Health`) + type filter chips on `Timeline` preserves clean navigation without adding a separate Life Events module tab.

### After
- **Confirmed:** Life events are addable strictly from Timeline (`timeline_add_life_event_button`) and Check-In TopAppBar overflow (`checkin_overflow_button` -> `checkin_overflow_add_life_event`), reject 121-character titles, show no placeholders when empty, and merge chronologically with all medical entries on Timeline.

## 3. Plan
1. Add `TimelineBuilder.kt`, `TimelineEntry`, `TimelineItemType`, and `ObserveTimelineUseCase` + `SaveLifeEventUseCase` (`<= 120` chars validation).
2. Add `+ Life event` overflow menu + `LifeEventDialog` integration to `CheckInScreen` and `CheckInViewModel`.
3. Replace `TimelinePlaceholderScreen` with full `TimelineScreen` + `TimelineEntryCard` wired in `EndoLogApp` and remove unused placeholder code.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Chronological ordering & no empty placeholders | Run `TimelineBuilder` with empty inputs; run with check-ins, surgeries, scans, and life events across dates | Empty list returns empty (0 placeholders); populated list sorts descending by date/timestamp | Verified | Pass | `M4DomainLongitudinalTest`, `M4LongitudinalModulesRobolectricTest` |
| 2 | 121-char validation & 2 entry points | Enter 121-char title -> save -> enter valid title from Timeline -> add second Life Event from Check-In overflow -> inspect Timeline | 121 chars shows validation error; both valid life events render on Timeline alongside surgery & scan | Verified end-to-end | Pass | `M4LongitudinalPersistenceTest`, `CheckInViewModelTest`, `M4LongitudinalModulesRobolectricTest.t18_t19_t20_surgeryBaseline_scans_careTeam_physio_comorbidities_fertility_andLifeEvents` |
| 3 | Font scale 1.3x & regression suite | Render Timeline tabs at `fontScale = 1.3f`; run all M0–M4 tests + lint + security scan + `compile_applet` | All 21 app tests, domain/data tests, `:app:lintDebug`, security scan, and APK build pass | All passed | Pass | `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest` (21 tests), `:app:lintDebug`, `compile_applet` |

### Security section
- Data touched & classification: Class A `life_events` (`RedactionCategory` ready for M6) in SQLCipher `endolog_encrypted.db`.
- Leak vectors checked: Zero life-event titles or clinical data in logs; `SECURITY_SCAN_PASSED`.

## 5. Result
- **What shipped:** Chronological mixed medical + life event Timeline with type filters, `LifeEvent` (`<= 120` chars, 5 types, optional note) reachable solely from Timeline and Check-In overflow, and complete removal of `TimelinePlaceholderScreen`.

## 6. Handoff to Next Task
- **Next task (`T21` — M4 Hardening + User Test Build 4) must know:** All T16–T20 functionality, unit/Room/Robolectric coverage, lint, and offline security scans are in place; T21 focuses on exploratory QA across all 8 modules + Top Question + Life Events, User Test Pack Build 4 distribution, and checking off the M4 Exit Gate (`work/T21` + `milestones/M4-longitudinal-modules.md`).
- **APIs / files changed:** `TimelineModels.kt`, `TimelineScreen.kt`, `TimelineModuleCards.kt`, `TimelineRecordDialogs.kt`, `CheckInViewModel.kt`, `CheckInScreen.kt`, `EndoLogApp.kt`, `PlaceholderScreens.kt`, `strings.xml`, `M4DomainLongitudinalTest.kt`, `M4LongitudinalPersistenceTest.kt`, `M4LongitudinalModulesRobolectricTest.kt`.

## 7. Definition of Done
- [x] Code builds, all domain/data/Robolectric tests pass, `:app:lintDebug` passes, `SECURITY_SCAN_PASSED`
- [x] Log completed and `work/INDEX.md` updated
