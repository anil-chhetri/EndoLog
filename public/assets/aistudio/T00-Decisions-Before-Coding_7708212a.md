# T00 — Decisions Before Coding + Spikes — Work Log

## Metadata
- **Task:** T00 — Decisions Before Coding + Spikes
- **Milestone:** M0 — Project Setup
- **Developer:** PM + Eng (fill names)
- **Dates:** Started: YYYY-MM-DD | Finished: YYYY-MM-DD
- **Status:** In progress — decisions to be confirmed in spike, do not code M3/M6 until Done
- **Links:** Milestone: `milestones/M0-project-setup.md` | Spec Appendix B

## 1. Dependency Read
- **Logs read:** None — first task. Read full spec `EndoLog-V1-1-Updated-Product-Design.md` §§ 10.3, 10.5, 10.6, Appendix B.
- **What I learned:** Privacy + State cannot be retrofitted. Transcription + PDF choices affect privacy claims. Flare thresholds must be changeable without migration. Emergency copy needs clinical/legal sign-off before M2 ships.

## 2. Assumptions
### Before
- A1: Transcription Option A (on-device) is recommended for privacy claim — to be validated by spike (APK size, accuracy in pain/noise, battery).
- A2: PDF via Android PdfDocument may be enough — to be validated by spike (pagination + metadata control vs iText/PdfBox).
- A3: Default emergency locale is UK NHS 111 / 999 — other locales need a decision, do not hard-code US 911.
- A4: Flare thresholds (>=2 / >=7 / 24h) + 30 vs 30–90d windows are deterministic rules from spec — must be validated with clinician, must be config not migration.
- A5: Backup passphrase UX: passphrase-derived key (Argon2) vs device-key backup — affects restore if device lost.

### After (fill after spikes)
- **Confirmed:** (fill)
- **Changed:** (fill — if any decision flips, note impact on T12 / T27)
- **New:** (fill)

## 3. Plan
### Planned
1. Spike transcription on-device (2 devices, quiet + noisy, 60s+ recordings, airplane mode).
2. Spike PDF with 90-day fixture (pagination, metadata stripping, filename).
3. Draft red-flag / emergency copy for clinical/legal.
4. Log all 5 decisions with Owner + Date.

### Actual (fill)
1.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Transcription spike — airplane mode | Record 60s in airplane mode, transcribe | Transcript or 'Transcript unavailable — audio saved', no crash | | | |
| 2 | Transcription spike — noisy / pain | Record in noisy env, transcribe | Accuracy noted, battery noted | | | |
| 3 | PDF spike — metadata | Generate PDF with fixture, inspect metadata + filename | No name/DOB, no redacted strings in metadata | | | |
| 4 | PDF spike — pagination | Generate 90-day fixture PDF | Pagination clean, no clipped content | | | |
| 5 | Emergency copy draft | Draft NHS 111/999 copy | Ready for clinical/legal review | | | |

## 5. Result
- **What shipped:** Decision log (this file) — unblocks T12 + T27.
- **Decisions (fill with Owner + Date):**
  - Transcription: Option ___ — Owner ___ Date ___
  - PDF library: ___ — Owner ___ Date ___
  - Emergency locale: ___ — Owner ___ Date ___
  - Flare thresholds: validated? ___ — Owner ___ Date ___
  - Backup passphrase UX: ___ — Owner ___ Date ___
- **Known limitations:**

## 6. Handoff to Next Task
- **T01 must know:** AGP/Kotlin versions, module split, CI runner (fill).
- **T12 must know:** Transcription decision + model size + offline behaviour (fill).
- **T27 must know:** PDF decision + pagination + metadata approach (fill).
- **Open issues:** (link issues/ if any decision is blocked)

## 7. Definition of Done
- [ ] All 5 decisions logged with Owner + Date
- [ ] Spikes evidence filed
- [ ] work/INDEX.md updated
- [ ] T12 / T27 unblocked or explicitly blocked with issue
