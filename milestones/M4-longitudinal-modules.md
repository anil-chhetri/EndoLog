# M4 — Longitudinal Management Modules (T16–T21) → User Test Build 4

## Goal
All long-term data in one place, with honest adherence denominators and a single Timeline.

## Pre-Coding Review Gate (Mandatory)
- [x] Review `docs/DATABASE-ER-DIAGRAM.md` (`treatments`, `treatment_dose_events`, `side_effect_events`, `medication_doses`, `surgeries`, `scan_reviews`, `care_team_members`, `physio_logs`, `comorbidities`, `life_events`, `profiles`) before coding T16–T21.

## Tasks

### T16 — Treatment Log + Adherence + Side Effects
- **User-visible:** Adds treatment (name, dose, start/stop, Continuous/Cyclic), logs taken/missed, sees '3 missed of 28 expected' (never bare %), logs 8 side effects, sees reason for change.
- **In:** Treatment + TreatmentDoseEvent + SideEffectEvent, regimen CONTINUOUS/CYCLIC/PRN, adherence = taken/expected (PRN: no adherence, count + relief only), 8 side-effect values §5.1.
- **Out:** Rescue meds (T17), signals (M5).
- **Depends On:** T15. **Read:** work/T15.
- **Plan:** Treatment CRUD → Dose events → Adherence calc (pure function) → Side-effect log.
- **Testcases:** Adherence: 25/28 = '3 missed of 28'. PRN → no adherence, count only. Cyclic gap days not counted as missed. Add/edit/stop, reason required on change.
- **Acceptance:** Denominator always shown; PRN never shows adherence %.

### T17 — Pain Medication Log + Delayed Relief Reminder
- **User-visible:** Logs rescue dose (drug, dose, time, Before/After peak), multiple doses/day, optional gentle reminder 1–2h later ('EndoLog: how are you feeling after your dose?' — no drug/pain on lock screen), logs 0–10 relief now or later.
- **In:** MedicationDose (timing BEFORE_PEAK/AFTER_PEAK, reliefScore nullable), WorkManager OneTimeWorkRequest 1–2h, neutral notification copy, POST_NOTIFICATIONS only when reminder enabled (never at onboarding), AlarmManager fallback if exact needed.
- **Out:** Treatment adherence (T16).
- **Depends On:** T16.
- **Plan:** Med log CRUD → Relief flow → Reminder scheduling → Notification copy.
- **Testcases:** Multiple doses/day do not break daily summary. Reminder fires 1–2h, lock-screen shows no drug/pain. Deny notifications → no reminder, no crash. Relief logged later attaches to correct dose.
- **Acceptance:** Neutral copy verified on lock screen; multi-dose works.

### T18 — Surgery Timeline + Scan / Review Timeline
- **User-visible:** Adds surgery (date, procedure, findings, lesion locations, cyst removal, adhesions, recovery notes, pre-surgery baseline: pain/function/good-day rate) and scan/review (US/MRI/Review, cyst size, notes, next review, escalation plan).
- **In:** Surgery + ScanReview, baseline fields, Timeline view (chronological).
- **Out:** Care team (T19), signals (M5).
- **Depends On:** T17.
- **Plan:** Surgery CRUD → Scan/Review CRUD → Timeline view.
- **Testcases:** Pre-surgery baseline stored, not overwritten by later check-ins. Add/edit surgery + scan, timeline order correct. Empty state: no surgeries → helpful empty, not error.
- **Acceptance:** Baseline + escalation plan saved and visible.

### T19 — Care Team + Physio + Comorbidities + Fertility Status
- **User-visible:** Adds care team (GP, gynae, specialist centre, pain clinic, physio, fertility team + last contact), logs physio (tightness, pain with exam, exercises done, response), toggles comorbidity flares daily (Migraine, IBS, Painful bladder/IC, Fibro, Anxiety, Depression, Autoimmune), updates fertility status (6 values) which drives StateResolver.
- **In:** CareTeamMember, PhysioLog, Comorbidity, fertility UI (drives §3 matrix).
- **Out:** Life events (T20), signals (M5).
- **Depends On:** T18.
- **Plan:** Care Team CRUD → Physio log → Comorbidity toggles → Fertility edit (StateResolver re-check).
- **Testcases:** Fertility change → StateResolver updates, treatment preserved. Add care team, log physio, toggle comorbidity. Fertility → Actively trying → suppression prompts paused.
- **Acceptance:** All 8 modules §5 present (treatment, meds, surgery, scan, fertility, care team, physio, comorbidities).

### T20 — Life Events + Timeline View
- **User-visible:** Adds Life Event from Timeline or Check-In overflow (+ Life event: date, title <=120, type Life/Work/Travel/Illness/Other, optional note), sees it on Timeline with medical events.
- **In:** LifeEvent, + Life event action (2 entry points only), Timeline (medical + life together).
- **Out:** Export rendering of life events (M6).
- **Depends On:** T19.
- **Plan:** Life Event CRUD → Timeline integration.
- **Testcases:** Title 121 chars rejected. Add from Timeline + from Check-In overflow. No life events → timeline shows medical only, no placeholders.
- **Acceptance:** Life Events on Timeline, never as separate full module.

### T21 — M4 Hardening + User Test Build 4
- **User-visible:** Manages full month: treatments, rescue meds, surgery/scan, care team, physio, comorbidities, life events — all in one Timeline.
- **In:** QA across all 8 modules + Life Event + Top Question, User Test Pack.
- **Depends On:** T16–T20.
- **Plan:** QA → Fix → Build 4 notes → Hand to users.
- **Testcases:** 8 modules x CRUD x empty states. Full-month journey by 3 testers.
- **Acceptance:** Exit Gate passes.

## NOT in this build
No signals/insights, no export. Modules + Timeline only.

## Exit Gate
- [x] All 8 modules + Life Event + Top Question (spec §11 M4)
- [x] Adherence = taken/expected with denominator
- [x] work/T16–T21 Done, no P0/P1

## User Test Pack — Build 4
**Who:** 5 users with at least one treatment + one surgery/scan history. **Script:** 1) Add treatment, log 3 taken + 1 missed → check adherence text. 2) Log 2 rescue doses, enable relief reminder, check lock-screen copy. 3) Add surgery with baseline + scan with escalation plan. 4) Add care team + physio + 2 comorbidity toggles. 5) Add Life Event from Timeline and from Check-In overflow. **Ask:** Which modules did you actually use? What felt like busywork? **Report:** issues/.
