# EndoLog — Task Breakdown (31 tasks, progressive & testable)

**Rule:** Do not start a task until you have read the work/ logs for its Depends On tasks. Do not mark Done until your work/ log is filled.

See full breakdown in PROJECT_PLAN + milestones. This file is the master index — detailed per-task specs are in milestones/ and work/ logs.

## Task index
| ID | Task | Milestone | Depends On | Build |
|---|---|---|---|---|
| T00 | Decisions + Spikes | M0 | — | Decision log |
| T01 | Skeleton | M0 | T00 | Build 0 |
| T02 | Encrypted DB | M1 | T01 | M1-internal |
| T03 | StateResolver + Onboarding | M1 | T02 | M1-internal |
| T04 | Biometric Lock | M1 | T03 | M1-internal |
| T05 | Backup/Restore/Delete | M1 | T04 | M1-internal |
| T06 | M1 Hardening | M1 | T02-T05 | ✅ Build 1 |
| T07 | Flare Mode Theme | M2 | T06 | M2-internal |
| T08 | Tier 1A + Partial + Same-as-Yesterday | M2 | T07 | M2-internal |
| T09 | Tier 1B Detail Cards | M2 | T08 | M2-internal |
| T10 | Red-Flag Engine | M2 | T08-T09 | M2-internal |
| T11 | M2 Hardening | M2 | T07-T10 | ✅ Build 2 |
| T12 | Voice + Transcription | M3 | T00, T11 | M3-internal |
| T13 | Prompts + Auto-Tags | M3 | T12 | M3-internal |
| T14 | Custom Qs + Top Question | M3 | T13 | M3-internal |
| T15 | M3 Hardening | M3 | T12-T14 | ✅ Build 3 |
| T16 | Treatment + Adherence | M4 | T15 | M4-internal |
| T17 | Rescue Meds + Reminder | M4 | T16 | M4-internal |
| T18 | Surgery + Scan/Review | M4 | T17 | M4-internal |
| T19 | Care Team + Physio + Comorbidities + Fertility | M4 | T18 | M4-internal |
| T20 | Life Events + Timeline | M4 | T19 | M4-internal |
| T21 | M4 Hardening | M4 | T16-T20 | ✅ Build 4 |
| T22 | Baseline + Flare + Recovery | M5 | T21 | M5-internal |
| T23 | Treatment Response + Recurrence | M5 | T22 | M5-internal |
| T24 | Triggers + Side-Effect + Insights Home | M5 | T23 | M5-internal |
| T25 | M5 Hardening | M5 | T22-T24 | ✅ Build 5 |
| T26 | Export Prep + Redaction + Snapshot | M6 | T25, T00 | M6-internal |
| T27 | One-Page Summary PDF | M6 | T26 | M6-internal |
| T28 | 90-Day Timeline PDF + Share | M6 | T27 | M6-internal |
| T29 | Release Gates + RC | M6 | T26-T28 | ✅ Build 6 / RC |
| T30 | 90-Day Validation + ISSUE-003 Back-Date Logging & Updates | M7 | T29 | In progress (Beta / V1.0) |

## Detailed specs per task
Full Goal / User-visible outcome / Scope / Plan / Test Cases / Acceptance for every task are in:
- `milestones/M0-project-setup.md` → T00-T01
- `milestones/M1-foundation-privacy-state.md` → T02-T06
- `milestones/M2-checkin-flare-mode.md` → T07-T11
- `milestones/M3-tier2-capture.md` → T12-T15
- `milestones/M4-longitudinal-modules.md` → T16-T21
- `milestones/M5-signal-engine.md` → T22-T25
- `milestones/M6-clinician-export.md` → T26-T29
- `milestones/M7-90day-validation.md` → T30 (`issues/ISSUE-003-checkin-calendar-date-logging.md`: calendar multi-day back-date creation/update across Check-In, Timeline jump-to-edit, and M4 longitudinal back-date entry)

Each task also gets its own `work/Txx-*.md` log (see `work/TEMPLATE.md`).
