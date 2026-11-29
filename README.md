# EndoLog — Project Plan (Android V1.1)
**Role:** Project Manager breakdown of `EndoLog-V1-1-Updated-Product-Design.md`
**North Star:** *If a feature does not help answer “Is my treatment working, what is getting worse, and what should I discuss at my next review,” it does not belong in V1.*
**Out of V1:** Community, AI diagnosis, diet plans, wearable auto-detection, predictive flare forecasting.

## How this project works — READ THIS FIRST

### 1. One rule that never changes
> **Before starting ANY task, read `work/` first. After finishing ANY task, write a log in `work/`.**

No task starts cold. Every task inherits assumptions, decisions, and tech debt from the task before it.

**Before starting a task (15 min):**
1. Open `work/INDEX.md` — find your task's row, check Status + Depends On.
2. Read the log(s) for every task in **Depends On** — at minimum the last 2 completed logs.
3. Read `milestones/Mx-*.md` for your milestone — check Goal, User Test Pack, and Exit Gate.
4. **Before coding any milestone after M1 (M2–M7):** Review `docs/DATABASE-ER-DIAGRAM.md` to verify table relationships, column names, cascade rules, and redaction boundaries; update the ER diagram and add a Room `Migration` if schema changes are required.
5. Copy `work/TEMPLATE.md` → `work/Txx-*.md` if not already created. Fill **Dependency Read** + **Assumptions** *before* you write code.
6. If a previous assumption is now proven wrong, do NOT silently fix it — log it in your log under `Assumption Change` and, if it affects users, open an issue in `issues/`.

**After finishing a task (20 min):**
1. Fill your `work/Txx-*.md` fully: Assumptions (confirmed / changed / new), Plan (what you actually did vs planned), Test Cases (pass/fail + evidence).
2. Update `work/INDEX.md` status → `Done` + link.
3. Update `tasks/TASK_BREAKDOWN.md` if scope moved.
4. If you found a bug / blocker / decision needed, open a file in `issues/` — do not leave it only in your log.
5. Only then mark the task Done. A task without a log is **not Done**, even if the code builds.

### 2. Every task ships a testable app
Each task in `tasks/TASK_BREAKDOWN.md` is defined so that after it, you have a **complete, installable app** — not a half-screen.
Each task has:
- **User-visible outcome** — what a tester can actually do in the app after this task
- **Testable build** — APK / build variant + manual test script
- **Automated tests** — unit / DAO / Compose tests that must pass
- **Acceptance** — the exact check that lets you move on

If a tester cannot open the app and verify the task without reading code, the task is not Done.

### 3. Milestones = User Testing Gates
Each milestone in `milestones/` ends with a **User Test Build**. That build is handed to real users for testing. It is not “demo code”.
Each milestone file contains: Goal, Features in detail, What is NOT in this build, Acceptance / Exit Gate, User Test Pack (script + feedback questions), and Known Limitations to tell testers upfront.

| Milestone | User Test Build | What the tester can do |
|---|---|---|
| M0 — Project Setup | Build 0 | Install, navigate empty shell, no crash |
| M1 — Foundation, Privacy & State | Build 1 | Onboard with any of 5 states, lock app, backup/restore, delete data |
| M2 — Daily Check-In & Flare Mode | Build 2 | Log a full or partial day in <60s, Log a bad day in <3 taps, see red-flag prompt |
| M3 — Tier 2 Capture | Build 3 | Voice note, rotating prompt, auto-tags, 1–3 custom questions, Top Question |
| M4 — Longitudinal Modules | Build 4 | Treatments + adherence, rescue meds + relief reminder, surgery/scan/care team/physio/comorbidities, life events |
| M5 — Signal & Insight Engine | Build 5 | See baseline, flares + recovery, treatment comparison, recurrence watch, triggers, side-effect burden |
| M6 — Clinician Export | Build 6 / RC | Generate both PDFs with 5 redaction toggles, share safely, snapshot frozen |
| M7 — 90-Day Validation | Beta | Use for 90 days, answer the 3 success questions in <2 min before a review |

### 4. Issues = Single source of truth for bugs
- All bugs, blockers, and decisions-needed go in `issues/` — never only in chat / Slack.
- Template: `issues/TEMPLATE-bug.md` + `issues/TEMPLATE-decision.md`
- Index: `issues/INDEX.md` — triage weekly, severity P0–P3.
- Link every issue to the task + milestone it blocks.

### 5. Folder map
```
EndoLog/
├── README.md                 ← this file — workflow
├── docs/                     ← Developer, UX/UI, Security guides & DATABASE-ER-DIAGRAM.md
├── tasks/TASK_BREAKDOWN.md   ← master: 31 tasks, dependencies, acceptance
├── milestones/M0..M7-*.md   ← per-milestone detail + User Test Pack
├── work/
│   ├── README.md             ← work-log protocol (the rule)
│   ├── TEMPLATE.md           ← copy this for every task
│   ├── INDEX.md              ← status of every log
│   └── T00-... / T01-...     ← one log per task (assumptions + plan + testcases)
└── issues/
    ├── README.md
    ├── TEMPLATE-bug.md / TEMPLATE-decision.md
    ├── SECURITY_ISSUE_TEMPLATE.md
    ├── INDEX.md
    └── ISSUE-*.md            ← one file per bug / blocker
```

### 6. Definition of Done (every task)
- [ ] Code builds, existing tests pass, new tests in task pass
- [ ] Manual test script in task passes on a real device (font 1.3× + TalkBack spot-check where relevant)
- [ ] `work/Txx-*.md` filled: Dependency Read, Assumptions, Plan, Test Cases, Result
- [ ] `work/INDEX.md` updated
- [ ] No new P0/P1 issues open without a file in `issues/`
- [ ] Milestone Exit Gate checked if this is the last task in a milestone

### 7. Tech guardrails (from spec §10)
- MVVM + Clean: UI → ViewModel → UseCase/Repository → Room. `:core:domain` = pure Kotlin, zero Android deps.
- minSdk 26, Compose + Material 3, Hilt, Coroutines + Flow, Room + SQLCipher, DataStore for profile only.
- No network in V1 except optional encrypted backup. Fail builds that add Retrofit/OkHttp without review.
- Dates as `LocalDate`/`LocalDateTime` ISO strings via TypeConverters. No server IDs.
- Never assume menstruation. `StateResolver` is the single source of truth for UI visibility.
- Never block saving behind a red-flag alert. Never show shame copy. Never tie mood to streaks.
