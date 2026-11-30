# T14 — Custom Pinned Questions (1–3) + Top Question — Work Log

## Metadata
- **Task:** T14 — Custom Pinned Questions (1–3) + Top Question
- **Milestone:** M3 — Tier 2 Capture & Custom Tracking → Build: Build 3 (M3)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m3` (versionCode 4)
- **Links:** Milestone: `milestones/M3-tier2-capture.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T13-prompts-autotags.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T13-prompts-autotags.md` | [x] `milestones/M3-tier2-capture.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `custom_questions` enforces max 3 active pinned questions (`CustomQuestionSaveResult.MaxActiveLimitReached`), supporting `YES_NO`, `SCALE_0_10`, and `SHORT_TEXT`, with `custom_answers` referencing both `questionId` and `checkInId` (`CASCADE`).
  - `top_questions` enforces max 280 chars (`TopQuestion.MAX_QUESTION_LENGTH`) and atomically deactivates prior active rows via `TopQuestionDao.setActiveTopQuestion`.
  - Empty state must render `"No top question set"`.
- **Dependency check:** Yes (`T13`, `docs/DATABASE-ER-DIAGRAM.md`).

## 2. Assumptions
### Before
- A1: Custom questions and Top Question live strictly in encrypted SQLCipher tables (Class A/B), never in DataStore prefs.
- A2: Keeping `"Save Top Question"` and `"Pin Question"` interactive even when `> 280` chars or at 3/3 active items lets users (and tests) see immediate clear validation errors rather than silent disabled states.

### After
- **Confirmed:** 4th custom question and 281-char Top Question are rejected with explicit error text while existing entries remain intact; deactivating 1 of 3 custom questions unlocks a slot immediately; setting Top Question from `"What do you want to remember?"` reflects reactively on Home and Export Prep.

## 3. Plan
1. Add `CustomQuestion`, `CustomAnswer`, `TopQuestion` use cases & repository methods (`MAX_ACTIVE_CUSTOM_QUESTIONS = 3`, `MAX_QUESTION_LENGTH = 280`).
2. Add transactional/limit-checked queries in `CustomQuestionDao`, `CustomAnswerDao`, and `RoomTier2Repository`.
3. Wire `TopQuestionSummaryCard` + `TopQuestionEditorDialog` on `HomeScreen` and `ExportPlaceholderScreen` (`MainViewModel`), and `Tier2CustomQuestionsCard` + `ManageCustomQuestionsDialog` + `"Set as Top Question"` in `CheckInScreen` (`CheckInViewModel`).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Custom Question max 3 limit & unpin | Pin 3 questions -> try pinning 4th -> unpin 1 -> pin new question | 4th returns `MaxActiveLimitReached`; after unpinning, new pin succeeds | Enforced at repository, ViewModel, and Compose dialog | Pass | `M3Tier2PersistenceTest`, `CheckInViewModelTest`, `M3Tier2RobolectricTest` |
| 2 | Top Question 280-char guard & one-active invariant | Submit 281 chars -> submit valid Q1 -> submit valid Q2 -> clear | 281 chars returns `ValidationError`; only 1 `isActive` row in DB; clear restores `"No top question set"` | Verified across DAO, `MainViewModelTest`, and UI | Pass | `M3Tier2PersistenceTest`, `MainViewModelTest`, `M3Tier2RobolectricTest` |
| 3 | Set Top Question from Check-In prompt -> Home & Export | Cycle to `"What do you want to remember?"` -> tap `"Set as Top Question"` -> save -> inspect Home & Export Prep | Top Question matches identically on both Home and Export Prep | Verified end-to-end via Robolectric UI test | Pass | `M3Tier2RobolectricTest.rotatingPrompts_setTopQuestionFromPrompt_customQuestionsLimit3_andVisibilityAcrossHomeAndExport` |

### Security section
- Data touched & classification: Class A `custom_questions`, `custom_answers`, `top_questions` stored in SQLCipher `endolog_encrypted.db`.
- Leak vectors checked: Zero plaintext storage in DataStore; zero question text logged.

## 5. Result
- **What shipped:** Pinned 1–3 custom questions (`Yes/No`, `0–10 Scale`, `Short text`), Check-In answer autosave, max-3 enforcement with error feedback, Top Question editor/clear flow across Home, Export Prep, and Check-In prompt #5, `"No top question set"` empty state, and 280-char validation.

## 6. Handoff to Next Task
- **Next task (T15 / M4 T16) must know:** M6 export rendering will read `observeActiveTopQuestion()` directly so the saved Top Question renders prominently on exported clinician PDFs. Custom Answers also link to `checkInId` via FK cascade.
- **APIs / files changed:** `Tier2Repository.kt`, `Tier2UseCases.kt`, `CustomQuestionDao.kt`, `CustomAnswerDao.kt`, `RoomTier2Repository.kt`, `MainViewModel.kt`, `CheckInViewModel.kt`, `Tier2Components.kt`, `Tier2Dialogs.kt`, `HomeScreen.kt`, `PlaceholderScreens.kt`, `CheckInScreen.kt`, `EndoLogApp.kt`.

## 7. Definition of Done
- [x] Code builds, domain/data/ViewModel/Robolectric tests pass
- [x] Log completed and `work/INDEX.md` updated
