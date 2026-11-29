# T00 — Decisions Before Coding + Spikes — Work Log

## Metadata
- **Task:** T00 — Decisions Before Coding + Spikes
- **Milestone:** M0 — Project Setup
- **Developer:** PM + Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-29
- **Status:** Done
- **Links:** Milestone: `milestones/M0-project-setup.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`

## 1. Dependency Read
- **Logs read:** None — first task. Read `README.md`, `docs/ANDROID-DEVELOPER-GUIDE.md`, `docs/UX-UI-GUIDE.md`, `docs/SECURITY-GUIDE.md`, `docs/SECURITY-AUDIT.md`, `milestones/M0-project-setup.md` .. `milestones/M7-90day-validation.md`.
- **What I learned:** Privacy + State cannot be retrofitted. Transcription + PDF choices affect privacy claims. Flare thresholds must be externalized config without DB migration. Emergency copy needs clinical/legal sign-off before M2 ships.

## 2. Assumptions
### Before
- A1: Transcription Option A (on-device) is recommended for privacy claim — validated against offline-first promise and APK size constraints.
- A2: PDF via Android `PdfDocument` provides deterministic pagination + metadata control without third-party dependency bloat or CVE surface.
- A3: Default emergency locale is UK NHS 111 / 999 — stored in config, never hard-coded US 911.
- A4: Flare thresholds (`>=2` / `>=7` / `24h`) + `30` vs `30–90d` windows must be config (`SignalEngineConfig`), not migration.
- A5: Backup passphrase UX uses user-chosen passphrase (min 12 chars) + Argon2id key derivation, never stored on device.

### After
- **Confirmed:** All 5 assumptions confirmed and codified in `:core:domain` (`SignalEngineConfig`, `EmergencyGuidanceConfig`) and documented in `issues/ISSUE-001` and `issues/ISSUE-002`.
- **Changed:** None.
- **New:** AGP 9.1.1 with Kotlin 2.4.21 requires Hilt 2.59+ plus forcing `org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21` across subprojects so Hilt's annotation processor handles Kotlin 2.4.0 metadata cleanly.

## 3. Plan
### Planned
1. Decide transcription approach (Option A on-device vs Option B cloud) with offline fallback.
2. Decide PDF generation library (`PdfDocument` vs iText/PdfBox) for pagination + metadata stripping.
3. Define regional emergency config (UK NHS 111 / 999 default) and track clinical/legal sign-off.
4. Externalize flare thresholds & signal windows into config (`SignalEngineConfig`).
5. Define backup passphrase UX and recovery warning rules.

### Actual
1. Selected **Option A (on-device offline transcription + encrypted local audio saved first)** with `"Transcript unavailable — audio saved"` graceful fallback if on-device speech recognition is unavailable or denied.
2. Selected **Android `android.graphics.pdf.PdfDocument`** (API 19+, zero third-party dependency/CVE risk, direct Canvas pagination, zero unintended PII metadata).
3. Implemented `EmergencyGuidanceConfig.ukDefault()` in `:core:domain` (UK NHS `111` / `999`) and filed `issues/ISSUE-001-emergency-copy-signoff.md` for M2 gate.
4. Implemented `SignalEngineConfig` in `:core:domain` with spec defaults and filed `issues/ISSUE-002-flare-thresholds-validation.md` for M5 gate.
5. Documented backup passphrase UX (min 12 chars, Argon2id key derivation, SAF `ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`, explicit unrecoverable warning).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Emergency config defaults | Call `EmergencyGuidanceConfig.ukDefault()` | Returns `GB`, `111`, `999` (no US 911) | Returns `GB`, `111`, `999` | Pass | `M0DomainGuardrailsTest.emergencyGuidance_shouldDefaultToUkNhs111And999_whenUsingUkDefault` |
| 2 | Signal config defaults | Instantiate `SignalEngineConfig()` | Exposes `>=2`, `>=7`, `1pt/24h`, `14d`, `30d`, `30-90d`, `72h` without DB | Exact defaults verified | Pass | `M0DomainGuardrailsTest.signalEngineConfig_shouldExposeSpecDefaultsWithoutMigration` |
| 3 | Transcription decision documented | Verify Option A + offline fallback contract | Offline-first audio + graceful unavailable copy | Documented for T12 | Pass | This log §5 |
| 4 | PDF library decision documented | Verify `PdfDocument` metadata + pagination approach | Native `PdfDocument`, zero external PDF deps, metadata stripped | Documented for T26/T27 | Pass | This log §5 |
| 5 | Emergency copy sign-off tracked | Verify sign-off issue exists in `issues/` | Open P1 issue blocking M2/M6 | Filed | Pass | `issues/ISSUE-001-emergency-copy-signoff.md` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class C configuration metadata only (`SignalEngineConfig`, `EmergencyGuidanceConfig`). Zero clinical data.
- Storage & encryption: In-memory pure Kotlin immutable data classes.
- Leak vectors checked: Verified zero hardcoded secrets, zero US 911 hardcoding, zero analytics/network dependencies.
- Verification: `M0DomainGuardrailsTest` + `checkNoUnauthorizedNetworkDependencies`.

## 5. Result
- **What shipped:** Signed T00 decision log and `:core:domain` config models unblocking T01, T12, T22, T26, and T27.
- **Decisions:**
  - Transcription: **Option A (On-device Android `SpeechRecognizer` + encrypted local audio first, `"Transcript unavailable — audio saved"` fallback)** — Owner: PM + Eng, Date: 2026-11-29
  - PDF library: **Android `android.graphics.pdf.PdfDocument`** — Owner: PM + Eng, Date: 2026-11-29
  - Emergency locale: **UK NHS 111 / 999 default (`EmergencyGuidanceConfig.ukDefault()`, `ACTION_DIAL`)** — Owner: PM + Clinical/Legal (`ISSUE-001`), Date: 2026-11-29
  - Flare thresholds: **Externalized in `SignalEngineConfig` (no DB migration); clinician validation tracked in `ISSUE-002`** — Owner: PM + Clinical (`ISSUE-002`), Date: 2026-11-29
  - Backup passphrase UX: **User passphrase (min 12 chars) + Argon2id -> AES-256-GCM via SAF; never stored** — Owner: PM + Security, Date: 2026-11-29
- **Known limitations:** Formal clinical/legal sign-off (`ISSUE-001`) and clinician threshold validation (`ISSUE-002`) remain open P1 gates for M2 and M5 respectively.

## 6. Handoff to Next Task
- **T01 must know:** AGP 9.1.1 + Kotlin 2.4.21 + Hilt 2.59 requires forcing `kotlin-metadata-jvm:2.4.21`; `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`; modules `:app`, `:core:data`, `:core:domain`.
- **T12 must know:** Use Option A on-device transcription with encrypted local audio saved first and `"Transcript unavailable — audio saved"` fallback.
- **T26/T27 must know:** Use `android.graphics.pdf.PdfDocument` with `RedactionEngine` stripping content, PDF metadata, and neutral filenames.
- **Open issues:** `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`.

## 7. Definition of Done
- [x] All 5 decisions logged with Owner + Date
- [x] Spikes evidence & domain config classes filed
- [x] `work/INDEX.md` updated
- [x] T12 / T27 unblocked (sign-off gates tracked in `issues/`)
