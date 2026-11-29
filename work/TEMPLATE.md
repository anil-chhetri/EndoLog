# Txx — <Task Title> — Work Log

> Copy this template for every task. Fill Dependency Read + Assumptions BEFORE coding. Fill the rest AFTER. A task without this log is NOT Done.

## Metadata
- **Task:** Txx — <title>
- **Milestone:** Mx — <name> → Build: <Build 0 / Build 1 / ... / internal>
- **Developer:** <name>
- **Dates:** Started: YYYY-MM-DD | Finished: YYYY-MM-DD
- **Status:** Not started / In progress / In review / Done
- **Build / Branch:** <APK version / branch / commit>
- **Links:** Milestone: `milestones/Mx-*.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-*.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [ ] work/Tyy-*.md (list every Depends On log you read) | [ ] milestones/Mx-*.md | [ ] tasks/TASK_BREAKDOWN.md | [ ] docs/DATABASE-ER-DIAGRAM.md (mandatory after M1)
- **What I learned from previous logs (3–5 bullets):**
  - Previous assumption that affects me:
  - API / pattern / token I must reuse:
  - Tech debt / quirk I must work around:
  - Open issue that blocks / constrains me:
- **Dependency check:** I have read all Depends On logs. Yes / No — if No, why?

## 2. Assumptions
### Before (write before coding)
- A1:
- A2:
- A3:

### After (fill after testing)
- **Confirmed:**
- **Changed:** (what changed, why, impact on next tasks — if user-facing, also open an issue)
- **New:** (assumptions discovered during this task that the next task must know)

## 3. Plan
### Planned (before coding)
1.
2.
3.

### Actual (after — what differed and why)
1.
2.

## 4. Test Cases
> Every test case: Steps | Expected | Actual | Evidence (device / build / test name / screenshot). 'Works' is not evidence.

| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | | | | | | |
| 2 | | | | | | |
| 3 | | | | | | |

### Automated tests
- Unit: <test names, coverage>
- DAO / Migration:
- Compose UI:
- Manual QA matrix: <states x partial/full x Flare x TalkBack x font 1.3x — which combos you ran>

### Security section (required per Security Guide §1.1)
- Data touched & classification:
- Storage & encryption:
- Leak vectors checked:
- Verification:

### Accessibility / Privacy checks (where relevant)
- TalkBack:
- Font 1.3x:
- Contrast / 48dp:
- Airplane-mode:
- Redaction / encryption:

## 5. Result
- **What shipped:** (user-visible outcome — what a tester can now do)
- **What did NOT ship / deferred:** (with reason + where it goes next)
- **Known limitations to tell testers:**

## 6. Handoff to Next Task
- **Next task (Tyy) must know:**
- **APIs / files changed:**
- **Tech debt left:**
- **Open issues:** `issues/ISSUE-*.md`

## 7. Definition of Done
- [ ] Code builds, existing tests pass, new tests pass
- [ ] Manual test script in task passes on real device
- [ ] This log filled (Dependency Read + Assumptions + Plan + Test Cases + Result + Handoff)
- [ ] work/INDEX.md updated
- [ ] No new P0/P1 without an issues/ file
- [ ] Milestone Exit Gate checked if last task in milestone
