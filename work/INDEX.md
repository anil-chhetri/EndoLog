# work/ — Index (status of every task log)

> Update this file when you start AND when you finish a task. Status: Not started / In progress / In review / Done. A task is Done only when its log is filled + DoD checked.

| Task | Log file | Milestone | Depends On | Status | Developer | Finished |
|---|---|---|---|---|---|---|
| T00 | `work/T00-decisions-before-coding.md` | M0 | — | Done | PM + Eng | 2026-11-29 |
| T01 | `work/T01-project-skeleton.md` | M0 | T00 | Done | Android Eng | 2026-11-29 |
| T02 | `work/T02-encrypted-db.md` | M1 | T01 | Done | Android Eng | 2026-11-30 |
| T03 | `work/T03-state-resolver-onboarding.md` | M1 | T02 | Done | Android Eng | 2026-11-30 |
| T04 | `work/T04-biometric-lock.md` | M1 | T03 | Done | Android Eng | 2026-11-30 |
| T05 | `work/T05-backup-restore-delete.md` | M1 | T04 | Done | Android Eng | 2026-11-30 |
| T06 | `work/T06-m1-hardening-build1.md` | M1 | T02–T05 | Done | Android Eng | 2026-11-30 |
| T07 | `work/T07-flare-mode-theme.md` | M2 | T06 | Done | Android Eng | 2026-11-30 |
| T08 | `work/T08-tier1a-quicklog.md` | M2 | T07 | Done | Android Eng | 2026-11-30 |
| T09 | `work/T09-tier1b-detail-cards.md` | M2 | T08 | Done | Android Eng | 2026-11-30 |
| T10 | `work/T10-redflag-engine.md` | M2 | T08–T09 | In review | Android Eng | — |
| T11 | `work/T11-m2-hardening-build2.md` | M2 | T07–T10 | Done | Android Eng | 2026-11-30 |
| T12 | `work/T12-voice-transcription.md` | M3 | T00, T11 | Done | Android Eng | 2026-11-30 |
| T13 | `work/T13-prompts-autotags.md` | M3 | T12 | Done | Android Eng | 2026-11-30 |
| T14 | `work/T14-custom-questions-topquestion.md` | M3 | T13 | Done | Android Eng | 2026-11-30 |
| T15 | `work/T15-m3-hardening-build3.md` | M3 | T12–T14 | Done | Android Eng | 2026-11-30 |
| T16 | `work/T16-treatment-adherence.md` | M4 | T15 | Done | Android Eng | 2026-11-30 |
| T17 | `work/T17-rescue-meds-reminder.md` | M4 | T16 | Done | Android Eng | 2026-11-30 |
| T18 | `work/T18-surgery-scan-review.md` | M4 | T17 | Done | Android Eng | 2026-11-30 |
| T19 | `work/T19-careteam-physio-comorbidities.md` | M4 | T18 | Done | Android Eng | 2026-11-30 |
| T20 | `work/T20-life-events-timeline.md` | M4 | T19 | Done | Android Eng | 2026-11-30 |
| T21 | `work/T21-m4-hardening-build4.md` | M4 | T16–T20 | Done | Android Eng | 2026-12-01 |
| T22 | `work/T22-baseline-flare-recovery.md` | M5 | T21 | Done | Android Eng | 2026-12-01 |
| T23 | `work/T23-treatment-response-recurrence.md` | M5 | T22 | Done | Android Eng | 2026-12-01 |
| T24 | `work/T24-triggers-sideeffect-insights.md` | M5 | T23 | Done | Android Eng | 2026-12-01 |
| T25 | `work/T25-m5-hardening-build5.md` | M5 | T22–T24 | Done | Android Eng | 2026-12-01 |
| T26 | `work/T26-export-prep-redaction.md` | M6 | T25, T00 | Done | Android Eng | 2026-12-01 |
| T27 | `work/T27-onepage-summary-pdf.md` | M6 | T26 | Done | Android Eng | 2026-12-01 |
| T28 | `work/T28-timeline-pdf-share.md` | M6 | T27 | Done | Android Eng | 2026-12-01 |
| T29 | `work/T29-release-gates-rc.md` | M6 | T26–T28 | Done | Android Eng | 2026-12-01 |
| T30 | `work/T30-90day-validation.md` | M7 | T29 | In progress | Android Eng | — |

## How to use this index
1. Before starting: find your row, check Depends On, read those logs.
2. When you start: change Status → In progress, add your name + date.
3. When you finish: change Status → Done, fill Finished date, ensure log file exists.
4. If a task is blocked: keep Status = In progress, add issue link in your log, do not mark Done.
5. M5 invariant: Signal Engine logic lives in `:core:domain` with injected `Clock` + `SignalEngineConfig` (no DB migration for threshold changes; descriptive copy only).
6. M6 invariant: `RedactionEngine` defaults all 5 categories false, freezes `ExportSnapshot` on PDF build, and shares only `FileProvider` `content://` URIs (`exports/`).
