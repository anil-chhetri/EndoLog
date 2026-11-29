# M7 — 90-Day Validation (T30) → Beta / V1.0

## Goal
Prove V1 answers the 3 success questions in real use, including missed days and flare days.

## Pre-Coding Review Gate (Mandatory)
- [ ] Review `docs/DATABASE-ER-DIAGRAM.md` before coding any M7 fixes or validation instrumentation, ensuring backward-compatible Room migrations with zero data loss for beta users.

## Task

### T30 — 90-Day Validation + Beta Feedback Loop
- **User-visible:** After 90 days, tester can answer in <2 min before a review: Is treatment helping? Is pain pattern changing? What should I raise?
- **In:** Beta cohort, feedback collection (issues/ + structured questions), bug triage, post-V1 backlog (community/AI/diet/wearables/predictive — explicitly NOT in V1, log as future).
- **Out:** Building post-V1 features.
- **Depends On:** T29. **Read:** work/T29 + all milestone Exit Gates.
- **Plan:** Recruit beta → 90-day use → Pre-review test (3 questions, timed) → Triage → V1.1 backlog.
- **Testcases:** 90-day: 3 questions timed <2 min each. Missed days + flare days included, no shame copy. Export used in real review (tester self-report).
- **Acceptance:** §9 success criteria met, or P0 issues filed for what failed.

## Exit Gate
- [ ] 90-day real use: 3 questions answerable in <2 min
- [ ] No shame copy, no streak pressure observed
- [ ] work/T30 Done
- [ ] Post-V1 backlog filed separately, not built in V1

## User Test Pack — Beta
**Who:** Beta cohort (aim 10+ users, varied states). **Script (90 days):** Use app as normal. Before your next review: 1) Open Insights → answer Q1 + Q2, time it. 2) Open Export → answer Q3, time it. 3) Take export to review, report what clinician actually used. **Ask:** What did you actually discuss? What did you wish the export had? What did you stop logging, and why? **Report:** issues/ + beta feedback log in work/T30.
