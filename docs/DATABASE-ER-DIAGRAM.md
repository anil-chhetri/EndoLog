# EndoLog — Encrypted Database ER Diagram & Schema Reference (V1.1)

> **Mandatory Review Rule:** Every developer/agent MUST review this ER diagram BEFORE writing any database, repository, domain model, signal, or export code in **M2, M3, M4, M5, M6, and M7**. Any schema change requires updating this file, incrementing the Room DB version, adding a tested Room `Migration`, and recording the change in the corresponding `work/Txx-*.md` log.

---

## 1. Storage & Security Boundaries

| Store | Technology | Encryption / Protection | Data Classification | What Lives Here |
|---|---|---|---|---|
| **Primary Clinical DB** (`endolog_encrypted.db`) | Room + SQLCipher (`SupportOpenHelperFactory`) | AES-256 via SQLCipher; 256-bit random passphrase wrapped by **Android Keystore** (`KeyManager`) | **Class A** (Highly sensitive) & **Class B** (Sensitive) | All 16 clinical & profile entities listed below |
| **Encrypted Audio Directory** (`files/encrypted_audio/`) | AES-256-GCM File Encryption (Keystore-backed) | Encrypted bytes at rest; neutral UUID filename only | **Class A** | Voice note audio binaries referenced by `voice_notes.encryptedAudioFileName` |
| **Non-Clinical Preferences** (`endolog_non_clinical_prefs`) | Jetpack DataStore (`Preferences`) | Private app storage (`allowBackup="false"`, excluded from cloud backup) | **Class C** (Non-clinical only) | `isFlareModeEnabled`, `hasCompletedOnboarding`, `isBiometricLockEnabled`, `lastBackgroundedAtMillis`, `lastBackupDateIso`, `biometricLockTimeoutSeconds` |

**Hard Prohibitions:**
- Never store clinical data (`CheckIn`, `Treatment`, `VoiceNote`, `TopQuestion`, symptoms, transcripts) in `DataStore` or plaintext `SharedPreferences`.
- Never store PII (`name`, `email`, `DOB`, `address`, `NHS number`) in V1.1.
- Never allow Google Drive auto-backup (`android:allowBackup="false"` + `backup_rules.xml` + `data_extraction_rules.xml`).

---

## 2. Entity-Relationship Diagram (Mermaid)

```mermaid
erDiagram
    PROFILES {
        string id PK "Singleton 'primary'"
        string onboardingStateKey "5 M1 presets"
        string menstruationState "StateResolver input"
        string fertilityStatus "6 fertility values"
        boolean onHrt "StateResolver input"
        boolean suppressionTherapy "StateResolver input"
        string topGoalsJson "JSON List<String>"
        string preferredEmergencyRegionCode "v2: default 'GB'"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    CHECK_INS {
        string id PK "UUID"
        string date UK "ISO-8601 LocalDate (Unique)"
        int overallPain "Nullable 0..10 (Tier 1A)"
        string painLocationsJson "JSON List<String> (Tier 1A)"
        string functionImpact "Nullable enum (Tier 1A)"
        boolean goodDay "Nullable (Tier 1A)"
        string source "NORMAL | FLARE_QUICK | SAME_AS_YESTERDAY"
        boolean isPartial "True if any Tier 1A null"
        string painQualityJson "JSON List<String> (Tier 1B)"
        string painPattern "Nullable enum (Tier 1B)"
        int fatigue "Nullable 0..10 (Tier 1B)"
        boolean brainFog "Nullable (Tier 1B)"
        string bleeding "Nullable state-aware enum (Tier 1B)"
        string giSymptomsJson "JSON List<String> (Tier 1B)"
        string bladderSymptomsJson "JSON List<String> (Tier 1B)"
        int sleepQuality "Nullable 0..10 (Tier 1B)"
        int mood "Nullable 0..10 optional (Tier 1B)"
        int anxiety "Nullable 0..10 optional (Tier 1B)"
        int sexualPain "Nullable 0..10 redactable (Tier 1B)"
        string freeTextNote "Nullable (Tier 2)"
        string rotatingPromptId "Nullable (Tier 2)"
        string rotatingPromptText "Nullable (Tier 2)"
        string confirmedTagsJson "JSON List<String> (Tier 2)"
        boolean redFlagTriggered "T10 audit"
        string redFlagDismissedAt "Nullable LocalDateTime"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    VOICE_NOTES {
        string id PK "UUID"
        string checkInId FK "-> check_ins.id (CASCADE)"
        string date "ISO-8601 LocalDate"
        string encryptedAudioFileName "UUID filename only"
        int durationSeconds ">= 0"
        string transcript "Nullable Class A"
        string transcriptStatus "PENDING | DONE | FAILED | DECLINED"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    CUSTOM_QUESTIONS {
        string id PK "UUID"
        string promptText "Question label"
        string answerType "YES_NO | SCALE_0_10 | SHORT_TEXT"
        int displayOrder "1..3"
        boolean isActive "Max 3 active"
        string createdAt "ISO-8601 LocalDateTime"
    }

    CUSTOM_ANSWERS {
        string id PK "UUID"
        string questionId FK "-> custom_questions.id (CASCADE)"
        string checkInId FK "-> check_ins.id (CASCADE)"
        string date "ISO-8601 LocalDate"
        string answerValue "Serialized answer"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    TREATMENTS {
        string id PK "UUID"
        string name "Drug or therapy"
        string dose "Dose text"
        string regimen "CONTINUOUS | CYCLIC | PRN"
        int cycleActiveDays "Nullable"
        int cycleGapDays "Nullable"
        string startDate "ISO-8601 LocalDate"
        string endDate "Nullable LocalDate"
        string changeReason "Nullable reason on stop/change"
        boolean isActive "Current status"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    TREATMENT_DOSE_EVENTS {
        string id PK "UUID"
        string treatmentId FK "-> treatments.id (CASCADE)"
        string date "ISO-8601 LocalDate"
        string status "TAKEN | MISSED | CYCLIC_GAP"
        string recordedAt "ISO-8601 LocalDateTime"
    }

    SIDE_EFFECT_EVENTS {
        string id PK "UUID"
        string treatmentId FK "-> treatments.id (CASCADE)"
        string sideEffectType "8 M4 §5.1 enum values"
        int severity "1..5"
        string date "ISO-8601 LocalDate"
        string note "Nullable"
        string createdAt "ISO-8601 LocalDateTime"
    }

    MEDICATION_DOSES {
        string id PK "UUID"
        string date "ISO-8601 LocalDate"
        string drugName "Rescue analgesic"
        string doseText "Dose taken"
        string takenAt "ISO-8601 LocalDateTime"
        string timing "BEFORE_PEAK | AFTER_PEAK"
        int reliefScore "Nullable 0..10"
        string reliefLoggedAt "Nullable LocalDateTime"
        boolean reminderScheduled "Delayed 1-2h reminder"
        string createdAt "ISO-8601 LocalDateTime"
    }

    SURGERIES {
        string id PK "UUID"
        string date "ISO-8601 LocalDate"
        string procedureName "Procedure description"
        string findings "Nullable"
        string lesionLocationsJson "JSON List<String>"
        boolean cystRemoval "Cyst flag"
        boolean adhesions "Adhesions flag"
        string recoveryNotes "Nullable"
        int baselinePain "Nullable 0..10 pre-op"
        string baselineFunctionImpact "Nullable pre-op enum"
        float baselineGoodDayRate "Nullable 0.0..1.0 pre-op"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    SCAN_REVIEWS {
        string id PK "UUID"
        string date "ISO-8601 LocalDate"
        string reviewType "ULTRASOUND | MRI | CLINICAL_REVIEW"
        int cystSizeMm "Nullable"
        string findingsNotes "Nullable"
        string nextReviewDate "Nullable LocalDate"
        string escalationPlan "Nullable"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    CARE_TEAM_MEMBERS {
        string id PK "UUID"
        string role "GP | GYNAECOLOGIST | SPECIALIST_CENTRE | PAIN_CLINIC | PHYSIO | FERTILITY_TEAM | OTHER"
        string clinicianOrClinicName "Name or clinic"
        string lastContactDate "Nullable LocalDate"
        string notes "Nullable"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    PHYSIO_LOGS {
        string id PK "UUID"
        string date "ISO-8601 LocalDate"
        int tightnessLevel "Nullable 0..10"
        int painWithExam "Nullable 0..10"
        boolean exercisesDone "Completed flag"
        string response "HELPED | NEUTRAL | INCREASED_PAIN"
        string notes "Nullable"
        string createdAt "ISO-8601 LocalDateTime"
    }

    COMORBIDITIES {
        string id PK "UUID"
        string date "ISO-8601 LocalDate (UK with conditionType)"
        string conditionType "MIGRAINE | IBS | PAINFUL_BLADDER_IC | FIBROMYALGIA | ANXIETY | DEPRESSION | AUTOIMMUNE (UK)"
        boolean isFlaring "Flaring today"
        int severity "Nullable 0..10"
        string note "Nullable"
        string createdAt "ISO-8601 LocalDateTime"
    }

    LIFE_EVENTS {
        string id PK "UUID"
        string date "ISO-8601 LocalDate"
        string title "Max 120 chars"
        string eventType "LIFE | WORK | TRAVEL | ILLNESS | OTHER"
        string note "Nullable"
        string createdAt "ISO-8601 LocalDateTime"
    }

    TOP_QUESTIONS {
        string id PK "UUID"
        string questionText "Max 280 chars"
        boolean isActive "Max 1 active row"
        string createdAt "ISO-8601 LocalDateTime"
        string updatedAt "ISO-8601 LocalDateTime"
    }

    CHECK_INS ||--o{ VOICE_NOTES : "has audio/transcripts"
    CHECK_INS ||--o{ CUSTOM_ANSWERS : "answers on date"
    CUSTOM_QUESTIONS ||--o{ CUSTOM_ANSWERS : "answered by"
    TREATMENTS ||--o{ TREATMENT_DOSE_EVENTS : "tracks adherence"
    TREATMENTS ||--o{ SIDE_EFFECT_EVENTS : "records side effects"
```

---

## 3. Foreign Keys, Indices & Integrity Rules

| Table | Constraints / Indices | Business & Integrity Invariant |
|---|---|---|
| `profiles` | PK `id` (`"primary"`) | Single active user profile; changing `fertilityStatus` NEVER deletes `treatments` rows. |
| `check_ins` | Unique Index `(date)` | Strictly one `CheckIn` per `LocalDate`; saves must upsert by date and update `updatedAt`. `isPartial = true` if any Tier 1A field (`overallPain`, `painLocations`, `functionImpact`, `goodDay`) is null/empty. |
| `voice_notes` | FK `checkInId -> check_ins(id)` (`ON DELETE CASCADE`); Index `(checkInId)`, `(date)` | Deleting a `VoiceNote` or full permanent delete removes its encrypted audio file too. |
| `custom_questions` | Index `(isActive, displayOrder)` | Max **3** active custom questions enforced at domain/repository layer. |
| `custom_answers` | FK `questionId -> custom_questions(id)` (`CASCADE`), `checkInId -> check_ins(id)` (`CASCADE`); Unique Index `(questionId, checkInId)`; Index `(date)` | One answer per `(questionId, checkInId)`. |
| `treatments` | Index `(isActive, startDate)` | Changing or stopping a treatment records `changeReason`. Preserved across fertility status changes. |
| `treatment_dose_events` | FK `treatmentId -> treatments(id)` (`CASCADE`); Index `(treatmentId, date)` | Used for `taken / expected` adherence denominator; `CYCLIC_GAP` not counted as missed. |
| `side_effect_events` | FK `treatmentId -> treatments(id)` (`CASCADE`); Index `(treatmentId, date)` | Supports M5 side-effect burden ranking since `treatment.startDate`. |
| `medication_doses` | Index `(date, takenAt)` | Multiple rescue doses allowed per day without overwriting daily summaries. |
| `surgeries` | Index `(date)` | Stores frozen pre-surgery baseline (`baselinePain`, `baselineFunctionImpact`, `baselineGoodDayRate`) — never overwritten by later check-ins. |
| `scan_reviews` | Index `(date)` | Stores review type, optional cyst measurement (`mm`), next review date, and escalation plan. |
| `care_team_members` | Index `(role)` | Multi-disciplinary directory; zero PII required (clinic/team role + display label). |
| `physio_logs` | Index `(date)` | Pelvic physio tracking (`tightnessLevel`, `painWithExam`, `exercisesDone`, `response`). |
| `comorbidities` | Unique Index `(date, conditionType)` | Daily flare toggles upserted cleanly per `(date, conditionType)`. |
| `life_events` | Index `(date)` | Title capped at `<= 120` chars; excluded from PDF export when Life Events redaction toggle is off. |
| `top_questions` | Index `(isActive)` | Text capped at `<= 280` chars; activating a new question atomically deactivates previous active rows in a Room transaction. |

---

## 4. Schema Version & Migration History

| Version | Milestone / Task | Change Summary | Migration |
|---|---|---|---|
| **v1** | M1 T02 | Initial creation of all 16 §10.2 entities, unique indices, and `ON DELETE CASCADE` FKs. | Baseline (`schemas/com.endolog.core.data.db.EndoLogDatabase/1.json`) |
| **v2** | M1 T02 | Added `preferredEmergencyRegionCode TEXT NOT NULL DEFAULT 'GB'` to `profiles` to support T00 regional emergency guidance configuration without migration breakage. | `MIGRATION_1_2` (tested with fixture preservation & round-trip verification) |

---

## 5. Pre-Coding Milestone Review Checklist (M2–M7)

Before coding any task in **M2–M7**, confirm:
1. Are the tables and columns your milestone reads/writes already defined above? (Do not add duplicate tables or columns.)
2. Are dates stored and queried as ISO-8601 `LocalDate` / `LocalDateTime` via `EndoLogTypeConverters`?
3. Do your queries respect Redaction (`sexualPain`, `fertilityStatus`, `mood`/`anxiety`, `freeTextNote`/`VoiceNote`, `life_events`) and `StateResolver` rules?
4. If any new column/index is genuinely needed, did you create a new Room `Migration`, update `EndoLogDatabase` version, write a migration test, and update this ER diagram first?
