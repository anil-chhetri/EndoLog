# M5 — Clinical Signal & Insight Engine (T22–T25) → User Test Build 5

## Goal
Honest, deterministic signals a user can discuss with a clinician — never a diagnosis, never causation.

## Pre-Coding Review Gate (Mandatory)
- [x] Review `docs/DATABASE-ER-DIAGRAM.md` (`check_ins`, `treatments`, `side_effect_events`, `surgeries`, `comorbidities`) before coding T22–T25, verifying ISO-8601 date fields and pre-surgery baseline columns.

## Tasks

### T22 — Baseline + Flare Detection + Recovery
- **User-visible:** Sees personal baseline (rolling 30-day avg on Good days, or 'Not enough good days yet' if <5), flares detected (pain >=2 above baseline or >=7 + impaired function), flare end (within 1 point for 24h), recovery time (hours/days), 'Flare ongoing' if >14 days.
- **In:** Baseline calculator, flare start/end, recovery, ongoing-flare cap, pure functions in :core:domain with passed-in clock.
- **Out:** Treatment comparison (T23), triggers (T24).
- **Depends On:** T21. **Read:** work/T21.
- **Plan:** Baseline → Flare detector → Recovery → Insights UI (read-only).
- **Testcases:** <5 good days → 'Not enough good days yet', no baseline. Flare start/end edge cases, 14-day cap → 'Flare ongoing'. Empty + partial data do not crash. Baseline + flare list visible.
- **Acceptance:** Flare rules §6 pass on fixtures; thresholds changeable without migration.

### T23 — Treatment Response + Recurrence Watch
- **User-visible:** Sees treatment comparison: 30 days before vs days 30–90 after (avg pain, lost-function days, good days, flare recovery), sample size ('Based on 22 logged days'), overlap flag ('Another treatment changed in this window — effects may overlap'), recurrence watch (pain trending to pre-surgery baseline, good-day ratio falling, recovery lengthening, cycle-linked → constant/all month).
- **In:** Treatment-response window, overlap detection, recurrence indicators, descriptive language only.
- **Out:** Triggers/side-effect ranking (T24).
- **Depends On:** T22.
- **Plan:** Treatment-response calc → Overlap flag → Recurrence watch → UI.
- **Testcases:** Overlapping treatments flagged. Missing data shows sample size, not hidden/skewed. Pre-surgery baseline used for post-op recurrence. Comparison + recurrence visible.
- **Acceptance:** Overlap + sample-size rules §6 pass.

### T24 — Trigger Co-Occurrence + Side-Effect Burden + Insights Home
- **User-visible:** Sees Insights Home: top tags in 72h before high-pain days labelled 'Often seen before flares', side effects ranked by frequency/persistence since treatment start.
- **In:** 72h trigger co-occurrence, side-effect ranking, Insights Home combining T22–T24.
- **Out:** Export (M6).
- **Depends On:** T23.
- **Plan:** Trigger calc → Side-effect ranking → Insights Home.
- **Testcases:** Trigger: tag in 72h before flare counted, tag after flare not counted. Side-effect ranking by frequency + persistence. Insights Home shows all signals, copy never says 'causes'.
- **Acceptance:** Signal engine >=20 unit tests total (T22–T24) pass, 80%+ :core:domain coverage.

### T25 — M5 Hardening + User Test Build 5
- **User-visible:** Can explain Insights Home to a friend/clinician without confusion or alarm.
- **In:** QA on fixtures + real user data (anonymised), copy review (descriptive, not diagnostic), User Test Pack.
- **Depends On:** T22–T24.
- **Plan:** QA → Copy fix → Build 5 notes → Hand to users.
- **Testcases:** Signal engine on 5 fixture datasets. 3 users interpret Insights Home correctly.
- **Acceptance:** Exit Gate passes, >=20 unit tests green.

## NOT in this build
No export. Insights only.

## Exit Gate
- [x] Signal engine + >=20 unit tests (spec §11 M5)
- [x] Baseline/flare/treatment/recurrence/trigger/side-effect correct on fixtures
- [x] Copy: descriptive, never diagnostic / causal
- [x] work/T22–T25 Done, no P0/P1

## User Test Pack — Build 5
**Who:** 5 users with >=30 days of logged data (or fixture data). **Script:** 1) Read your baseline — does it feel right? 2) Find a flare → check recovery time. 3) Find a treatment change → read comparison + sample size + overlap flag. 4) Read recurrence watch. 5) Read triggers — does 'Often seen before flares' feel honest? **Ask:** Did any insight feel like a diagnosis? Did any feel wrong? **Report:** issues/ with fixture / anonymised data.
