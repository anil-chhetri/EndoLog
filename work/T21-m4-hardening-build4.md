# T21 — M4 Hardening + User Test Build 4 — Work Log

## Metadata
- **Task:** T21 — M4 Hardening + User Test Build 4
- **Milestone:** M4 — Longitudinal Management Modules → Build: Build 4 (M4)
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done *(Build 4 APK + all 53 local unit/persistence/Robolectric tests & lint clean; Build 4 User Test Pack ready for physical device testers)*
- **Build / Branch:** `1.0.0-m4` (versionCode 5) / `app-debug.apk`
- **Links:** Milestone: `milestones/M4-longitudinal-modules.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md` | Dependency logs: `work/T16-treatment-adherence.md`, `work/T17-rescue-meds-reminder.md`, `work/T18-surgery-scan-review.md`, `work/T19-careteam-physio-comorbidities.md`, `work/T20-life-events-timeline.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T16-treatment-adherence.md` | [x] `work/T17-rescue-meds-reminder.md` | [x] `work/T18-surgery-scan-review.md` | [x] `work/T19-careteam-physio-comorbidities.md` | [x] `work/T20-life-events-timeline.md` | [x] `milestones/M4-longitudinal-modules.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - All 8 M4 longitudinal modules (`Treatment` + `TreatmentDoseEvent` + `SideEffectEvent`, `MedicationDose` + reminder, `Surgery`, `ScanReview`, `FertilityStatus` driving `StateResolver`, `CareTeamMember`, `PhysioLog`, `Comorbidity`) plus `LifeEvent` and `TopQuestion` are persisted across all 16 encrypted tables (`EndoLogBackupArchive` / `SafBackupAndExportRepository`).
  - Adherence denominators must always render exact `"$missedCount missed of $expectedCount expected ($takenCount/$expectedCount taken)"` without bare percentages, exclude `CYCLIC_GAP` / scheduled cyclic gap days, and render PRN as count-only.
  - Lock-screen relief reminders must use neutral copy (`ReliefReminderConstants.NOTIFICATION_BODY`) with zero drug or pain text, and `POST_NOTIFICATIONS` must be requested only when enabling a reminder.
  - CI skips Robolectric (`android-ci.yml`), so all `M0`–`M4` Robolectric suites must be verified locally.
- **Dependency check:** Yes (`T16–T20`).

## 2. Assumptions
### Before
- A1: QA across T16–T20 will uncover minor version-gate, UI parity (edit/delete, filter chips, pre-permission validation), or truncation gaps that should be hardened before tagging Build 4.
- A2: No M5 signals/insights or M6 clinician PDF export functionality should appear in Build 4.

### After
- **Confirmed:** Zero signals/insights or clinician PDF export features are present in Build 4; `EndoLogBackupArchive` and `SafBackupAndExportRepository` already cover all 16 Room tables.
- **Changed (Hardening fixes applied during T21 QA):**
  1. Bumped `app/build.gradle.kts` from `versionCode = 4` / `versionName = "1.0.0-m3"` to `versionCode = 5` / `versionName = "1.0.0-m4"` and updated `db_diag_badge` in `strings.xml` to `Build 4 Debug · Remove before RC`.
  2. Hardened `RescueMedicationDialog` (`TimelineClinicalDialogs.kt`) so blank `drugName` / `doseText` shows validation error immediately instead of prompting for `POST_NOTIFICATIONS` permission on an invalid empty form.
  3. Wired missing UI actions where domain/ViewModel already supported full CRUD: `PhysioLogDialog` / `PhysioLogCard` edit flow (`existing: PhysioLog?`), `TimelineEntryCard` delete action for `LifeEvent` (`timeline_life_event_delete_*`), and removed `.take(4)` truncation on `TreatmentCard` side effects so all logged side effects remain visible and removable.
  4. Added missing `TimelineItemType.PHYSIO` and `TimelineItemType.COMORBIDITY` filter chips on `TimelineScreen` and added explicit feedback messages on all M4 delete/update operations in `TimelineViewModel`.

## 3. Plan
### Planned
1. Audit all 8 M4 modules + `LifeEvent` + `TopQuestion` across UI, ViewModel, domain, persistence, backup/restore, and version config.
2. Fix any CRUD, empty-state, validation, truncation, filter-chip, or release-gate defects discovered.
3. Expand `M4LongitudinalModulesRobolectricTest` with T21 hardening coverage (`t21_build4VersionGate_emptyStates_crudEditDelete_medValidation_andTimelineFilters`) and run security scans, domain/data/app tests, Android Lint, and `assembleDebug`.
4. Update `work/T21-m4-hardening-build4.md`, `work/INDEX.md`, and `milestones/M4-longitudinal-modules.md` Exit Gate.

### Actual
1. Completed full QA audit and applied all 6 hardening fixes across `app/build.gradle.kts`, `strings.xml`, `TimelineClinicalDialogs.kt`, `TimelineRecordDialogs.kt`, `TimelineModuleCards.kt`, `TimelineViewModel.kt`, `TimelineScreen.kt`, and `EndoLogApp.kt`.
2. Added `t21_build4VersionGate_emptyStates_crudEditDelete_medValidation_andTimelineFilters` and verified all 53 tests, CI security scan, network dependency check, `:app:lintDebug`, and `:app:assembleDebug` (`1.0.0-m4`, versionCode 5).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Domain & Network Guardrail | `gradle checkNoUnauthorizedNetworkDependencies :core:domain:test --no-daemon --console=plain` | 0 unauthorized network libs; 22/22 domain tests pass | 22/22 passed (`M0DomainGuardrailsTest`: 3, `StateResolverAndLockTest`: 3, `M2DomainCheckInAndRedFlagTest`: 7, `M3DomainTier2Test`: 3, `M4DomainLongitudinalTest`: 6) | Pass | `core/domain/build/test-results/test/` |
| 2 | Encrypted DB & Longitudinal Persistence | `gradle :core:data:testDebugUnitTest --no-daemon --console=plain` | 9/9 data tests pass (incl. 16-table backup/restore & migration 1→2) | 9/9 passed (`BackupCryptoEngineTest`: 3, `DataStoreAppPreferencesRepositoryTest`: 1, `M1DatabaseMigrationAndBackupTest`: 2, `M2CheckInPersistenceTest`: 1, `M3Tier2PersistenceTest`: 1, `M4LongitudinalPersistenceTest`: 1) | Pass | `core/data/build/test-results/testDebugUnitTest/` |
| 3 | App ViewModel & Robolectric M0–M4 E2E | `gradle :app:testDebugUnitTest --no-daemon --console=plain` | 22/22 app tests pass locally (incl. Build 4 version gate, all empty states, CRUD edit/delete across modules, med validation, timeline filters, Top Question sync, 1.3x font scale) | 22/22 passed (`CheckInViewModelTest`: 4, `MainViewModelTest`: 1, `M0NavigationRobolectricTest`: 3, `M1FlowsRobolectricTest`: 1, `M2CheckInAndFlareRobolectricTest`: 2, `M3Tier2RobolectricTest`: 4, `M4LongitudinalModulesRobolectricTest`: 5, `ExampleUnitTest`: 1, `ExampleRobolectricTest`: 1) | Pass | `app/build/test-results/testDebugUnitTest/` |
| 4 | CI Security Scan, Lint & Build 4 APK | Run CI grep scan + `gradle :app:lintDebug :app:assembleDebug --no-daemon --console=plain` + `compile_applet` | 0 clinical `Log.*`, 0 `println(`, 0 disallowed manifest permissions, 0 lint errors, Build 4 APK built | Clean (`CI_SECURITY_SCAN_DONE`, `lintDebug` passed, `assembleDebug` & `compile_applet` succeeded for `1.0.0-m4` versionCode 5) | Pass | `app/build/reports/lint-results-debug.html`, `app/build/outputs/apk/debug/app-debug.apk` |

### Automated tests
- Unit: `:core:domain:test` (22/22), `CheckInViewModelTest` (4/4), `MainViewModelTest` (1/1), `ExampleUnitTest` (1/1)
- DAO / Migration / Backup: `:core:data:testDebugUnitTest` (9/9, covering all 16 entities + `MIGRATION_1_2` + Argon2id/AES-256-GCM encrypted backup & restore)
- Compose UI (Robolectric): `M0NavigationRobolectricTest` (3/3), `M1FlowsRobolectricTest` (1/1), `M2CheckInAndFlareRobolectricTest` (2/2), `M3Tier2RobolectricTest` (4/4), `M4LongitudinalModulesRobolectricTest` (5/5), `ExampleRobolectricTest` (1/1)
- Manual QA matrix: Covered automated matrix across empty states, PRN vs Continuous vs Cyclic adherence denominators, granted & denied `POST_NOTIFICATIONS`, Edit/Delete across all longitudinal cards, Physio/Comorbidity/Life Event filters, Top Question across Home & Export Prep, and 1.3x font scale. Physical device 5-user Build 4 field script queued for human testers.

### Security section
- Data touched & classification: All 16 Class A tables (`treatments`, `treatment_dose_events`, `side_effect_events`, `medication_doses`, `surgeries`, `scan_reviews`, `care_team_members`, `physio_logs`, `comorbidities`, `life_events`, `top_questions`, `custom_questions`, `custom_answers`, `voice_notes`, `check_ins`, `profiles`).
- Storage & encryption: SQLCipher AES-256 + Android Keystore key wrapping + `FLAG_SECURE`; Argon2id + AES-256-GCM backups; zero network dependencies.
- Leak vectors checked: CI security static scan (`Log.(d|i|w|e|v)` clinical terms, `println(`, disallowed manifest permissions) and `ReliefReminderReceiver` lock-screen notification body check (`NOTIFICATION_BODY` free of drug/pain strings).
- Verification: Passed (`CI_SECURITY_SCAN_DONE`, `checkNoUnauthorizedNetworkDependencies`, `M4LongitudinalModulesRobolectricTest`).

## 5. Result — Build 4 Release Notes & Known Limitations
- **What shipped in Build 4 (`1.0.0-m4`, versionCode 5):**
  - **T16:** Treatments (`Continuous` / `Cyclic` / `PRN`), taken/missed/cyclic-gap events, exact taken/expected denominator without bare percentages, PRN count-only mode, 8 side effects with full list & removal, edit/stop requiring change reason.
  - **T17:** Rescue pain medication doses (multi-dose/day, before/after pain peak), pre-permission validation, optional 1–2h delayed relief check-in reminder with neutral lock-screen text, graceful fallback when notifications are denied, 0–10 delayed relief scoring.
  - **T18:** Surgery records with frozen pre-surgery baseline (average pain, function impact, good-day rate) + Scan / Clinical Review records with cyst size, next review date, and escalation plan — all editable/deletable with helpful empty states.
  - **T19:** Fertility status management driving `StateResolver` (preserving treatments when switching to Actively Trying), daily 7-condition comorbidity flare toggles, Care Team directory CRUD, and Pelvic Physio session CRUD.
  - **T20:** Life Events (<=120 chars, 2 entry points: Timeline & Check-In overflow, delete on Timeline) integrated chronologically alongside medical events with type filters (`All`, `Check-In`, `Treatment`, `Rescue Med`, `Surgery`, `Scan / Review`, `Pelvic Physio`, `Comorbidity`, `Life Event`).
  - **T21 Hardening:** Complete Build 4 QA & version gate, full CRUD parity, unclipped side-effect lists, Timeline filters for all module types, and 53/53 passing tests.
- **What did NOT ship / deferred:** Signals/insights (M5 T22–T25) and clinician PDF generation/redaction exports (M6 T26–T29), intentionally excluded from Build 4 per milestone scope.
- **Known limitations to tell testers:** Physical-device 3–5 user full-month Build 4 test pack execution (`milestones/M4-longitudinal-modules.md`) is handed over for human QA; `ISSUE-001` (formal NHS 111/999 emergency copy sign-off) remains open from M2; `ISSUE-002` (flare/recovery thresholds) targets M5.

## 6. Handoff to Next Task
- **Next task (M5 T22 — Baseline, Flare Detection & Recovery) must know:**
  - Read `issues/ISSUE-002-flare-thresholds-validation.md` before coding M5 signal calculations.
  - Maintain Build 4 invariants: pre-surgery baselines stay frozen against later check-ins, `PRN` treatments never emit adherence `%`, and non-flaring `Comorbidity` records stay off the Timeline.
  - Run Robolectric tests locally (`gradle :app:testDebugUnitTest --no-daemon`) alongside CI checks, as `android-ci.yml` keeps Robolectric commented out for runner budget reasons.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md` (P1, clinical/legal copy sign-off before RC), `issues/ISSUE-002-flare-thresholds-validation.md` (M5 signal validation).

## 7. Definition of Done
- [x] Code builds, domain/data/ViewModel/Robolectric tests pass (53/53), lint 0 errors, Build 4 APK built (`1.0.0-m4`, versionCode 5)
- [ ] Physical device Build 4 User Test Pack queued for testers (`milestones/M4-longitudinal-modules.md`)
- [x] `work/T21-m4-hardening-build4.md` and `work/INDEX.md` updated
- [x] `milestones/M4-longitudinal-modules.md` Exit Gate updated
