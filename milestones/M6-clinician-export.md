# M6 — Clinician Review Export & Redaction (T26–T29) → Build 6 / Release Candidate

## Goal
A clean, structured, offline export a clinician can use in 10–15 min — with privacy before generation.

## Pre-Coding Review Gate (Mandatory)
- [x] Review `docs/DATABASE-ER-DIAGRAM.md` across all clinical tables and redaction-sensitive columns (`sexualPain`, `fertilityStatus`, `mood`/`anxiety`, `freeTextNote`/`voice_notes`, `life_events`) before coding T26–T29.

## Tasks

### T26 — Export Prep + 5 Redaction Toggles + Snapshot
- **User-visible:** Opens Export Prep, sees date-range + Top Question + goals, toggles 5 categories (sexual pain/intimacy, fertility, mood/anxiety, free-text/voice, life events), understands excluded data will be stripped from content + metadata + filename.
- **In:** Export Prep screen, 5 toggles, snapshot (date range + generatedAt), redaction engine (strips from PDF content + metadata + filename, never includes name/DOB in filename), FileProvider sharing.
- **Out:** PDF content (T27–T28).
- **Depends On:** T25, T00 (PDF decision). **Read:** work/T00 + work/T25.
- **Plan:** Export Prep UI → Redaction engine → Snapshot → Share via FileProvider.
- **Testcases:** All toggles off → zero redacted strings in output (fixture data). Filename contains no name/DOB. Metadata title/author/keywords stripped. Toggle off → preview excludes category.
- **Acceptance:** Redaction automated test passes — this is a release gate.

### T27 — One-Page Clinician Summary (Version A) PDF
- **User-visible:** Generates PDF: header (date range, care team, fertility, Top Goals), Top Question callout (or 'No top question set'), Symptom & Impact Snapshot (Top 3 symptoms, worst days, good days, lost-function days, avg flare recovery), Treatment & Adherence (current treatments, start dates, missed with denominator, top side effects, rescue frequency/relief).
- **In:** Version A PDF per §7, offline generation, snapshot frozen, redaction applied.
- **Out:** Timeline PDF (T28).
- **Depends On:** T26.
- **Plan:** PDF spike → Version A layout → Redaction integration → Offline test.
- **Testcases:** Generate A → PDF opens, one page. Airplane-mode generation works. Later edits do not change already-shared PDF. Top Question missing → 'No top question set', never invented.
- **Acceptance:** Version A matches §7, redaction applies, snapshot frozen.

### T28 — 90-Day Visual Timeline (Version B) PDF + Share
- **User-visible:** Generates 90-day Timeline PDF: synchronised horizontal timeline (daily pain, bleeding if applicable, flares, med/treatment changes, surgeries, scans, life events if toggled), shares via system share sheet safely (content://, no world-readable files).
- **In:** Version B PDF, life events only if toggled, no placeholder events, share via FileProvider.
- **Out:** —
- **Depends On:** T27.
- **Plan:** Timeline PDF layout → Life-event toggle → Share flow.
- **Testcases:** Generate B → timeline shows pain + events aligned. No life events → medical only, no placeholders. Share → file opens, no world-readable path. Life events toggled off → absent from B.
- **Acceptance:** Version B matches §7, share safe.

### T29 — M6 Release Gates + Release Candidate
- **User-visible:** Installs RC, generates both PDFs, shares one, app passes all gates.
- **In:** Release gates (§11): redaction test, Accessibility Scanner clean on Home/Check-In/Export, clinical/legal sign-off on red-flag + emergency copy, Play Data Safety form matches behaviour (no selling, no analytics on clinical data), full QA matrix, Play listing prep.
- **Out:** 90-day validation (T30).
- **Depends On:** T26–T28.
- **Plan:** Gates checklist → Fix → RC build → Hand to users + clinicians for review.
- **Testcases:** All 4 gates pass, evidence filed. Full matrix: 5 states x partial/full x Flare on/off x TalkBack on/off x font 1.3x. Airplane-mode: check-in + voice + export all work.
- **Acceptance:** All M6 gates pass, no open P0/P1.

## NOT in this build (tell testers)
No post-V1 features: community, AI diagnosis, diet, wearables, predictive forecasting.

## Exit Gate / Release Gates (§11)
1. [x] Export redaction automated test passes (`M6ExportRedactionTest`, `M6ClinicianExportRobolectricTest`)
2. [ ] Accessibility Scanner clean on Home / Check-In / Export (Compose 48dp touch targets, semantics, and `1.3x` font-scale Robolectric checks pass; physical-device Accessibility Scanner pass queued with Build 6 RC User Test Pack)
3. [ ] Clinical / legal sign-off on red-flag copy + emergency guidance (Open P1: `issues/ISSUE-001-emergency-copy-signoff.md`, plus `issues/ISSUE-002-flare-thresholds-validation.md`)
4. [x] Play Data Safety form matches actual behaviour (offline-only, `checkNoUnauthorizedNetworkDependencies`, `allowBackup=false`, zero analytics/selling)
5. [x] work/T26–T29 Done

## User Test Pack — Build 6 / RC
**Who:** 5 users + 1–2 clinicians (review PDFs only, no patient data). **Script:** 1) Set Top Question + Top Goals. 2) Toggle all 5 redaction categories off → generate → check nothing redacted appears (search PDF). 3) Toggle on → generate both PDFs. 4) Share via FileProvider. 5) Edit a check-in after generating → old PDF unchanged. **Clinician ask:** Can you use this in 10–15 min? What is missing? What is noise? **Report:** issues/ with PDF + toggles used.
