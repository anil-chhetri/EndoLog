# T19 — Care Team + Physio + Comorbidities + Fertility Status — Work Log

## Metadata
- **Task:** T19 — Care Team + Physio + Comorbidities + Fertility Status
- **Milestone:** M4 — Longitudinal Management Modules → Build: Build 4 (M4)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m4` (versionCode 5)
- **Links:** Milestone: `milestones/M4-longitudinal-modules.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T18-surgery-scan-review.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T18-surgery-scan-review.md` | [x] `milestones/M4-longitudinal-modules.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - Updating `FertilityStatus` on `Profile` via `UpdateFertilityStatusUseCase` must NEVER delete or alter existing `Treatment` rows, and must re-evaluate `StateResolver` (e.g., `ACTIVELY_TRYING` sets `shouldPauseSuppressionPrompts = true`).
  - `ComorbidityDao` must support deterministic single-row upsert per `(date, conditionType)` across all 7 `ComorbidityType` values.
- **Dependency check:** Yes (`T18`, `docs/DATABASE-ER-DIAGRAM.md`).

## 2. Assumptions
### Before
- A1: Putting Fertility Status, Daily Comorbidities (7 toggles), Care Team (7 roles + last contact), and Pelvic Physio together in the `Care & Health` section of `TimelineScreen` completes all 8 clinical modules of spec §5 cleanly in one place.

### After
- **Confirmed:** Toggling fertility to `ACTIVELY_TRYING` updates `VisibilityState` to pause suppression prompts while keeping saved treatments untouched; comorbidity upserts avoid duplicate rows per `(date, conditionType)`.

## 3. Plan
1. Update `CareTeamMemberDao`, `PhysioLogDao`, `ComorbidityDao`, and `RoomLongitudinalRepository` with upsert/delete/observe APIs.
2. Wire `UpdateFertilityStatusUseCase` alongside Care Team, Physio, and Comorbidity use cases in `TimelineViewModel`.
3. Implement `CareFertilityStatusCard`, `CareComorbiditiesCard`, `CareTeamMemberCard`, `PhysioLogCard`, `CareTeamEditorDialog`, and `PhysioLogDialog`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Fertility -> Actively trying preserves treatments & pauses suppression prompts | Create treatment -> switch `FertilityStatus` to `ACTIVELY_TRYING` -> resolve state | `shouldPauseSuppressionPrompts == true` and treatment count remains unchanged | Confirmed in Room DB & UI | Pass | `M4LongitudinalPersistenceTest`, `M4LongitudinalModulesRobolectricTest` |
| 2 | Daily Comorbidities upsert + Care Team + Physio CRUD | Toggle `MIGRAINE` on -> off -> add `SPECIALIST_CENTRE` -> save Physio session | Single row updated for `(date, MIGRAINE)`; Care Team & Physio cards render and appear on Timeline | Confirmed across DAO, domain & UI | Pass | `M4LongitudinalPersistenceTest`, `M4LongitudinalModulesRobolectricTest.t18_t19_t20_surgeryBaseline_scans_careTeam_physio_comorbidities_fertility_andLifeEvents` |

### Security section
- Data touched & classification: Class A `care_team_members`, `physio_logs`, `comorbidities`, and `profiles` encrypted in SQLCipher `endolog_encrypted.db`.
- Leak vectors checked: Zero clinical values logged; static CI security scan passed.

## 5. Result
- **What shipped:** Full Care Team CRUD (`GP`, `Gynaecologist`, `Specialist Centre`, `Pain Clinic`, `Physio`, `Fertility Team`, `Other` + last contact date), Pelvic Physio log (tightness, exam pain, exercises, response), daily flare toggles for all 7 comorbidities, and live 6-value Fertility Status editor synced with `StateResolver`.

## 6. Handoff to Next Task
- **Next task (T20 / T21) must know:** Physio logs and flaring comorbidities surface automatically in `TimelineBuilder`, and M5 insights can query `observeAllComorbidities()` & `observePhysioLogs()`.
- **APIs / files changed:** `CareTeamMemberDao.kt`, `PhysioLogDao.kt`, `ComorbidityDao.kt`, `RoomLongitudinalRepository.kt`, `TimelineRecordDialogs.kt`, `TimelineModuleCards.kt`, `TimelineViewModel.kt`.

## 7. Definition of Done
- [x] Code builds, domain/data/Robolectric tests pass
- [x] Log completed and `work/INDEX.md` updated
