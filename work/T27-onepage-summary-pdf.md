# T27 — One-Page Clinician Summary (Version A) PDF — Work Log

## Metadata
- **Task:** T27 — One-Page Clinician Summary (Version A) PDF
- **Milestone:** M6 — Clinician Review Export & Redaction → Build: Build 6 / RC (`1.0.0-m6-rc1`)
- **Developer:** Android Eng
- **Dates:** Started: 2026-12-01 | Finished: 2026-12-01
- **Status:** Done
- **Build / Branch:** `versionCode = 7`, `versionName = "1.0.0-m6-rc1"`
- **Links:** Milestone: `milestones/M6-clinician-export.md` | Task: `work/T26-export-prep-redaction.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T26-export-prep-redaction.md` | [x] `milestones/M6-clinician-export.md`
- **What I learned from previous logs:**
  - Version A must be strictly 1 page (A4 portrait `595x842`), generated offline via `android.graphics.pdf.PdfDocument`, with `"No top question set"` when empty (never fabricated).
  - Treatment adherence must report exact denominators from `AdherenceCalculator`, and later DB edits must never alter an already-generated PDF.
- **Dependency check:** Yes.

## 2. Assumptions
### Before
- A1: `ClinicianExportFormatter.formatVersionASections` keeps layout formatting testable on JVM while `AndroidClinicianExportRepository` handles `PdfDocument` canvas rendering.

### After
- **Confirmed:** Version A writes to `files/exports/<snapshotId>/EndoLog_<endDate>_Summary.pdf` and remains immutable across subsequent DB edits or later exports.
- **New:** Robolectric SDK 36 (`android-all-instrumented` without native PDF `.so`) leaves `PdfDocument.nativeCreateDocument() == 0`, so `ShadowAndroidPdfDocument` in `app/src/test` bridges `PdfDocument` canvas capture to `%PDF-1.4` bytes for JVM Compose/Hilt integration tests without altering production `PdfDocument` code.

## 3. Plan
### Planned & Actual
1. Implemented `ClinicianExportFormatter.formatVersionASections` (header, Top Question callout, Symptom & Impact Snapshot, Treatment/Adherence/Side Effects/Rescue Meds, optional redacted notes/life events).
2. Implemented `AndroidClinicianExportRepository.generateOnePageSummaryPdf` using `PdfDocument` (single A4 portrait page + neutral footer `"Descriptive summary only, not a diagnosis · Page 1 of 1"`).
3. Added ViewModel snapshot-freeze on `generateOnePageSummary()` and unit/Robolectric tests.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Version A structure & empty Top Question | Format snapshot without Top Question | Exact `"No top question set"` fallback + adherence denominators | Confirmed | Pass | `M6ExportRedactionTest` |
| 2 | Offline PDF generation & immutability | Generate Version A -> read `%PDF-` bytes -> mutate DB + generate 2nd PDF -> re-read 1st URI | Byte arrays identical (`assertArrayEquals`), non-redacted only | Confirmed | Pass | `M6ClinicianExportRobolectricTest` |
| 3 | ViewModel snapshot freezing | Generate summary then verify frozen snapshot UUID/timestamp & state | `generatedSummary.frozenSnapshot` preserved cleanly | Confirmed | Pass | `ExportViewModelTest` |

### Automated tests
- `M6ExportRedactionTest`, `ExportViewModelTest`, `M6ClinicianExportRobolectricTest` — all passed.

### Security section
- Zero network calls (`checkNoUnauthorizedNetworkDependencies` passed); neutral metadata and filename; redaction enforced before layout.

## 5. Result
- **What shipped:** Offline Version A One-Page Clinician Summary PDF generation, preview card, SAF export copy, and immutable per-snapshot storage.
- **What did NOT ship:** None in T27 scope.

## 6. Handoff to Next Task
- **Next task (T28) must know:** Reuse `exportFileForSnapshot` + `fileProviderUri` and enforce conditional bleeding/life-event tracks in Version B.
- **APIs / files changed:** `ClinicianExportFormatter.kt`, `AndroidClinicianExportRepository.kt`, `ExportViewModel.kt`, `ExportPrepScreen.kt`.

## 7. Definition of Done
- [x] Code builds, existing tests pass, new tests pass
- [ ] Manual device test script (queued in M6 User Test Pack on `1.0.0-m6-rc1`)
- [x] This log filled
- [x] `work/INDEX.md` updated
- [x] No new P0/P1 without an `issues/` file
- [ ] Milestone Exit Gate checked in T29
