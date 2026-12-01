# T26 — Export Prep + 5 Redaction Toggles + Snapshot — Work Log

## Metadata
- **Task:** T26 — Export Prep + 5 Redaction Toggles + Snapshot
- **Milestone:** M6 — Clinician Review Export & Redaction → Build: Build 6 / RC (`1.0.0-m6-rc1`)
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `versionCode = 7`, `versionName = "1.0.0-m6-rc1"`
- **Links:** Milestone: `milestones/M6-clinician-export.md` | Security Guide: `docs/SECURITY-GUIDE.md` | Open issues: `issues/ISSUE-001-emergency-copy-signoff.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T00-decisions-before-coding.md` | [x] `work/T25-m5-hardening-build5.md` | [x] `milestones/M6-clinician-export.md` | [x] `docs/SECURITY-GUIDE.md`
- **What I learned from previous logs:**
  - T00 mandates offline Android `PdfDocument`, `FileProvider` `content://` sharing (never `file://` or external public dirs), and zero network permissions.
  - All sensitive categories (`sexualPain`, `fertilityStatus`, `mood`/`anxiety` including mood-change side effects, `freeTextNote` + voice transcripts, and `life_events`) must be fail-closed (`false` by default).
  - Pre-coding review covered clinical entities and redaction-sensitive columns across `CheckIn`, `VoiceNote`, `Profile`, `CareTeamMember`, `SideEffectEvent`, `Surgery`, and `LifeEvent`.
- **Dependency check:** Yes.

## 2. Assumptions
### Before
- A1: `RedactionEngine` in `:core:domain` must be the single source of truth for both the live preview UI and generated PDF plans.
- A2: Excluded categories must never leak into PDF text, PDF metadata (`title`, `author`, `subject`, `keywords`), or neutral filenames.

### After
- **Confirmed:** Fail-closed defaults (`RedactionConfig()` with all 5 toggles `false`) strip sensitive fields before formatting/rendering.
- **Changed:** Null `Profile` handling in `RedactionEngine` safely defaults `showBleedingTracking` via `profile?.let { stateResolver.resolve(it).showBleedingTracking } ?: true`.
- **New:** Generated PDFs live under app-private `files/exports/<snapshotId>/<neutralFilename>` and `KeyManager.deleteAllKeyMaterialAndAudio()` purges `files/exports` on Delete All.

## 3. Plan
### Planned & Actual
1. Added `ExportModels.kt`, `RedactionEngine.kt`, `ClinicianExportFormatter.kt`, `ExportUseCases.kt` in `:core:domain` plus `VoiceNoteDao` / `RoomTier2Repository` export voice-note stream.
2. Added `ExportViewModel.kt` (default `LAST_90_DAYS`, 5 `false` toggles, snapshot freezing with fresh `UUID` + `generatedAt`) and `ExportPrepScreen.kt` (screenshot warning banner, Top Question editor link, range chips, 5 switches, live redacted preview).
3. Configured `res/xml/file_paths.xml` (`clinician_exports` -> `exports/`) and `FileProvider` (`${applicationId}.fileprovider`, `exported="false"`, `grantUriPermissions="true"`).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Default fail-closed redaction | Seed all 5 sensitive categories; build snapshot with default `RedactionConfig()` | Zero sexual pain, fertility, mood/anxiety, notes/transcripts, or life events in output | Confirmed in domain + UI preview | Pass | `M6ExportRedactionTest`, `M6ClinicianExportRobolectricTest` |
| 2 | Neutral metadata & filename | Inspect `ExportSnapshot.metadata` & `summaryFilename`/`timelineFilename` | No user name, DOB, author, keywords, or sensitive category labels | Confirmed (`EndoLog_<date>_Summary.pdf`) | Pass | `M6ExportRedactionTest` |
| 3 | Live toggle updates preview | Toggle Fertility + Life Events ON in `ExportPrepScreen` | Preview updates to show `Fertility Clinic Alpha` & `Long flight` while keeping notes/mood/sexual pain excluded | Confirmed in Compose UI | Pass | `M6ClinicianExportRobolectricTest` |
| 4 | Delete-all cleanup | Call `KeyManager.deleteAllKeyMaterialAndAudio()` | `files/exports` directory deleted | Confirmed | Pass | `M6ExportCleanupTest` |

### Automated tests
- Domain unit: `M6ExportRedactionTest`, `M3DomainTier2Test` (`gradle :core:domain:test`) — passed.
- Data Robolectric: `M6ExportCleanupTest` (`gradle :core:data:testDebugUnitTest`) — passed.
- App unit/Compose: `ExportViewModelTest`, `M0NavigationRobolectricTest`, `M6ClinicianExportRobolectricTest` (`gradle :app:testDebugUnitTest`) — passed.

### Security section
- Data touched: Read-only projection of profile, check-ins, transcripts, treatments, meds, surgeries, scans, care team, life events.
- Storage & encryption: App-private `files/exports/<snapshotId>/`; wiped on Delete All.
- Leak vectors checked: Zero PII in filenames/metadata; zero clinical text in `Log.*`/`println(`.

## 5. Result
- **What shipped:** Full Export Prep screen wired to `ExportRoute`, Top Question editor, date range selector (`30d` / `90d` / `180d` / `All logged`), 5 fail-closed redaction toggles, and live redacted preview.
- **What did NOT ship:** None in T26 scope.

## 6. Handoff to Next Task
- **Next task (T27/T28) must know:** Freeze `snapshotId = UUID.randomUUID().toString()` and `generatedAt` on generate click so subsequent DB edits cannot mutate already-written PDFs.
- **APIs / files changed:** `ExportModels.kt`, `RedactionEngine.kt`, `ExportUseCases.kt`, `ExportViewModel.kt`, `ExportPrepScreen.kt`, `EndoLogApp.kt`, `file_paths.xml`, `AndroidManifest.xml`, `KeyManager.kt`.

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass
- [ ] Manual test script in task passes on real device (queued via M6 User Test Pack on `1.0.0-m6-rc1`)
- [x] This log filled
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file (`ISSUE-001` & `ISSUE-002` remain Open P1)
- [ ] Milestone Exit Gate checked in T29
