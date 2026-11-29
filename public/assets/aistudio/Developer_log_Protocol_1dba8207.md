# work/ — Developer Log Protocol (MANDATORY)

## The rule
> **Before starting ANY task, read work/. After finishing ANY task, write a log in work/.**
> A task without a log is NOT Done, even if the code builds.

## Before starting a task (15 min)
1. Open `work/INDEX.md` — find your task, check Status + Depends On.
2. Read the log(s) for EVERY task in Depends On — at minimum the last 2 completed logs.
3. Read your milestone file in `milestones/` — Goal, Exit Gate, User Test Pack.
4. Copy `work/TEMPLATE.md` → `work/Txx-<slug>.md` if not already created.
5. Fill **Dependency Read** + **Assumptions (before)** BEFORE you write code.
6. If a previous assumption is now proven wrong, log it under **Assumption Change** and, if it affects users, open an issue in `issues/` — do not silently fix it.

## After finishing a task (20 min)
1. Fill your log fully: Assumptions (confirmed / changed / new), Plan (planned vs actual), Test Cases (pass/fail + evidence), Result, Handoff.
2. Update `work/INDEX.md` → Done + link.
3. Update `tasks/TASK_BREAKDOWN.md` if scope moved.
4. If you found a bug / blocker / decision needed, open a file in `issues/` — do not leave it only in your log.
5. Only then mark Done.

## File naming
`work/Txx-<short-slug>.md` — e.g. `work/T08-tier1a-quicklog.md`, `work/T10-redflag-engine.md`.
One file per task. Never one giant log. Never log in chat only.

## What a good log contains
- What you read (dependency logs + milestone) and what you learned from them
- Assumptions you started with, which held, which changed, which are new
- Plan you followed, what you actually did differently, why
- Test cases: exact steps, expected, actual, evidence (device, build, screenshot / test name)
- Handoff: what the next task must know (APIs, quirks, tech debt, open issues)

## Anti-patterns
- ❌ Starting T08 without reading T07 log (Flare tokens, TalkBack wording)
- ❌ 'Assumptions: none' — there are always assumptions; write them
- ❌ Test cases: 'tested, works' — write steps + evidence
- ❌ Leaving a bug only in your log — open an issue
- ❌ Editing a previous log to hide a mistake — add an Assumption Change entry in YOUR log
