# T28 — 90-Day Visual Timeline (Version B) PDF + Share — Work Log

## Metadata
- **Task:** T28 — 90-Day Visual Timeline (Version B) PDF + Share
- **Milestone:** M6 — Clinician Review Export & Redaction → Build: Build 6 / RC (`1.0.0-m6-rc1`)
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `versionCode = 7`, `versionName = "1.0.0-m6-rc1"`
- **Links:** Milestone: `milestones/M6-clinician-export.md` | Tasks: `work/T26-export-prep-redaction.md`, `work/T27-onepage-summary-pdf.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T26-export-prep-redaction.md` | [x] `work/T27-onepage-summary-pdf.md` | [x] `milestones/M6-clinician-export.md`
- **What I learned from previous logs:**
  - Version B uses A4 landscape (`842x595`), aligns daily pain (`0–10`), conditional bleeding (`StateResolver`), flares, treatments, surgeries, scans, rescue meds, and optional life events on a shared horizontal date axis.
  - Zero placeholder life events; if Life Events toggle is OFF, track and markers are completely absent.
  - Share sheet uses `Intent.ACTION_CHOOSER` -> `Intent.ACTION_SEND` (`application/pdf`, `ClipData`, `FLAG_GRANT_READ_URI_PERMISSION`) with `FileProvider` `content://` URI only.
- **Dependency check:** Yes.

## 2. Assumptions
### Before
- A1: Multi-page chronological event overflow on Version B prevents truncation when a 90-day range contains many timeline markers.

### After
- **Confirmed:** Page 1 renders synchronised tracks + initial chronological rows, with overflow pages generated when rows exceed page 1 bounds; SAF `CreateDocument` also lets users save to a chosen folder offline.

## 3. Plan
### Planned & Actual
1. Implemented `ClinicianExportFormatter.formatVersionBPlan` and `AndroidClinicianExportRepository.generateTimelinePdf` + `copyPdfToSafUri`.
2. Implemented `launchPdfShareSheet` and `ActivityResultContracts.CreateDocument("application/pdf")` in `ExportPrepScreen.kt` with ActivityNotFound fallback message.
3. Verified via `M6ExportRedactionTest` and `M6ClinicianExportRobolectricTest`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Bleeding track conditional via `StateResolver` | Build snapshots for `STANDARD_CYCLIC` vs `SUPPRESSED` | `showBleedingTrack` true vs false | Confirmed | Pass | `M6ExportRedactionTest` |
| 2 | Life events toggle OFF vs ON | Inspect `VersionBDocumentPlan` & markers | Zero life events when OFF; real events only (no placeholders) when ON | Confirmed | Pass | `M6ExportRedactionTest` |
| 3 | Safe `FileProvider` share sheet | Generate Version B + tap Share PDF Safely | `ACTION_CHOOSER` -> `ACTION_SEND`, `content://*.fileprovider`, `FLAG_GRANT_READ_URI_PERMISSION`, zero world-readable paths | Confirmed | Pass | `M6ClinicianExportRobolectricTest` |

### Automated tests
- `M6ExportRedactionTest`, `ExportViewModelTest`, `M6ClinicianExportRobolectricTest` — all passed.

### Security section
- `FileProvider` (`exported="false"`, `grantUriPermissions="true"`) scoped strictly to `files/exports/`. Zero `file://` URIs or external storage writes.

## 5. Result
- **What shipped:** Offline Version B 90-Day Visual Timeline PDF, system `ACTION_SEND` chooser via `FileProvider`, and SAF folder save flow.
- **What did NOT ship:** None in T28 scope.

## 6. Handoff to Next Task
- **Next task (T29) must know:** Gate `DbDiagnosticsRoute` and `settings_open_db_diag_button` behind `BuildConfig.DEBUG`, bump version to Build 6 RC (`versionCode = 7`, `versionName = "1.0.0-m6-rc1"`), and execute full M6 verification + Play Data Safety audit.
- **APIs / files changed:** `ClinicianExportFormatter.kt`, `AndroidClinicianExportRepository.kt`, `ExportPrepScreen.kt`, `M6ClinicianExportRobolectricTest.kt`, `ShadowAndroidPdfDocument.kt`.

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass
- [ ] Manual device test script (queued in M6 User Test Pack on `1.0.0-m6-rc1`)
- [x] This log filled
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file
- [ ] Milestone Exit Gate checked in T29
