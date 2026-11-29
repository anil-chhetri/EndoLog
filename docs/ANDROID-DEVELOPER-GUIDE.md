# EndoLog — Android + Kotlin Developer Guide (V1.1)

> Read this before your first task. Then read it again before every task, with your milestone file and the work/ logs for your Depends On tasks.
> This guide is the single source of truth for how we write code. If this guide and a task disagree, stop and open an issue in issues/. Do not invent your own pattern.

## 0. How this guide connects to tasks

Every task in tasks/TASK_BREAKDOWN.md and milestones/ follows this guide. The task tells you WHAT to build. This guide tells you HOW to build it so all developers stay in sync.

Task workflow, always:
1. Read work/ logs for Depends On tasks + your milestone file + this guide section for your area + `docs/DATABASE-ER-DIAGRAM.md` (mandatory for all tasks after M1).
2. Copy work/TEMPLATE.md to work/Txx-*.md. Fill Dependency Read + Assumptions before coding.
3. Build using the patterns in this guide. Reuse, do not duplicate.
4. Test using Section 9. Log testcases with evidence in your work/ log.
5. Open issues/ for bugs or decisions. Open PR with checklist in Section 11.
6. Update work/INDEX.md. Task is Done only when log + tests + PR checklist pass.

If you are about to copy paste a block from another screen, stop. That block belongs in a shared module. See Section 3.

## 1. Environment setup (do once, verify before T01)

- Android Studio: latest stable. Kotlin 2.x. AGP: latest stable.
- SDK: minSdk 26, targetSdk = latest Play-required at build time, compileSdk = targetSdk. Do not lower minSdk without PM + issue.
- JDK: version required by AGP (check AGP release notes). Use the same JDK for CI and local builds.
- Emulators: 1 phone API 26 (min), 1 phone API latest (target), 1 tablet if available. Test TalkBack on a physical device at least once per milestone.
- Required checks: Build passes, unit tests pass, lint passes, Accessibility Scanner installed.
- Do NOT add network libraries (Retrofit / OkHttp) without review. Lint must fail builds that add them without approval. V1 has no network except optional encrypted backup (M1).

## 2. Architecture: MVVM + Clean Architecture

One direction only. Never skip a layer.

```
UI (Compose screen + ViewModel)
  -> UseCase (in :core:domain, pure logic + orchestration)
    -> Repository (interface in :core:domain, impl in :core:data)
      -> Room DAO / DataStore (in :core:data only)
```

Rules:
- UI never calls DAO, Room, SQLCipher, or File I/O directly. UI calls ViewModel only.
- ViewModel never calls DAO directly. ViewModel calls UseCase only.
- UseCase never imports android.* (except for pure Kotlin types that are unavoidable and approved). Signal engine, StateResolver, RedFlagEvaluator, adherence live in :core:domain with zero Android dependencies.
- Repository interface lives in :core:domain. Implementation lives in :core:data.
- No business logic in Composables. Composables render state and emit events. Logic lives in ViewModel / UseCase / Domain.
- No hidden now. Every date/time decision takes a clock as a parameter. Example: fun evaluate(checkIns, clock: Clock). Tests pass a fake clock. Production passes Clock.systemDefaultZone(). This is mandatory for baseline, flare, treatment response, and recurrence.
- Single Activity + Jetpack Navigation / Compose Navigation. No second Activity without PM approval + issue.

Module split (keep simple for V1):
- :app — UI + DI + Navigation
- :core:data — Room + repositories impl + SQLCipher + SAF file helpers
- :core:domain — UseCases + pure logic + repository interfaces + models
- :feature:checkin / :feature:export — only if team > 3. Otherwise keep features in :app with clear package separation. Do not create a new module per screen.

Dependency rules:
- :app may depend on :core:domain and :core:data.
- :core:data may depend on :core:domain.
- :core:domain depends on nothing Android, nothing Room, nothing Hilt.
- :feature:* may depend on :core:domain, never on another :feature:* directly. Share via :core:domain.
- If you need something from another feature, move it to :core:domain or :core:data and reuse it. Do not import across features.

## 3. Reuse first: what you must reuse, never duplicate

Before writing new code, search for an existing one. Checklist, in order:
1. Is there a StateResolver rule for this visibility? Use it. Never write per-screen if/else for cycle / hormone / fertility visibility.
2. Is there a CheckIn upsert / partial / Same as Yesterday helper? Use it. Never write a second save path.
3. Is there a RedFlagEvaluator call? Use it on every CheckIn save, including Flare Quick. Never write a second red-flag check.
4. Is there a redaction helper? Use it for every export. Never write export without redaction.
5. Is there a theme token / component for this UI? Use it. Never hardcode colors, sizes, or paddings that already exist.
6. Is there a date / clock helper? Use it. Never call LocalDate.now() or System.currentTimeMillis() directly in domain logic.

Shared building blocks you must reuse:

| Need | Reuse this | Never do this |
|---|---|---|
| Show / hide bleeding, hormone, fertility UI | StateResolver | Per-screen if menstruationState == ... |
| Save a check-in | CheckInRepository.upsert + partial flag + updatedAt | Direct DAO insert from UI |
| Same as Yesterday | SameAsYesterdayUseCase (copy, not reference, fill empty only) | Reference yesterday object |
| Flare Quick | FlareQuickUseCase (pain = last or 7, function Bedbound/Stayed home, GoodDay No, partial true, source FLARE_QUICK) | New quick-log logic |
| Red flags | RedFlagEvaluator on every save | Check flags only on full check-in |
| Adherence | AdherenceCalculator (taken / expected, PRN = no adherence) | Bare percent without denominator |
| Export redaction | RedactionEngine (content + metadata + filename) | Manual string removal in PDF code |
| Snapshot | ExportSnapshot (date range + generatedAt) | Regenerate from live data after export |
| Theme | Material 3 tokens + FlareMode tokens (EndoLogTheme) | Hardcoded #FFFFFF in Flare Mode, hardcoded dp/sp |
| Non-clinical preferences | AppPreferencesRepository (DataStore stub) | Clinical data in DataStore / SharedPreferences |
| Safe logging | AppLogger | Log.d / println with clinical fields |
| Navigation | EndoLogNavHost + @Serializable typed routes | Intent extras with magic strings |
| Errors | Sealed Result / UiState (Loading, Loaded, Error) | Null + toast only, no state |

If you need a new shared helper, put it in :core:domain if pure, or :core:data if it touches storage. Add it to this guide table in your PR. Do not leave it hidden in one screen.

## 4. Kotlin style (all developers, same manner)

### 4.1 Naming
- Files: PascalCase for classes, camelCase for functions and properties. No abbreviations except well known ones (id, url).
- Packages: lower case, e.g. com.endolog.checkin, com.endolog.domain.signal.
- ViewModels: XxxViewModel. UseCases: XxxUseCase (verb first, e.g. SaveCheckInUseCase). Repositories: XxxRepository. DAOs: XxxDao. Entities: singular noun.
- Booleans: is / has / should prefix, e.g. isPartial, hasGoodDays, shouldShowBleeding.
- Enums: UPPER_SNAKE for values, e.g. FLARE_QUICK, BEFORE_PEAK, CONTINUOUS. No magic strings for domain values.

### 4.2 Immutability and nullability
- Prefer val over var. Prefer immutable lists. Use data class for state and entities.
- Make nullability explicit. If a field can be missing, it is nullable and you handle it. Never use !! in production code. Use require, check, or early return.
- Partial check-ins are first class: many CheckIn fields are nullable. partial = true if any Tier 1A field is null. Do not default missing pain to 0.
- Use sealed interfaces for UI state and for results:
```kotlin
sealed interface CheckInUiState {
  data object Loading : CheckInUiState
  data class Loaded(val draft: CheckInDraft, val isPartial: Boolean) : CheckInUiState
  data class Error(val message: String) : CheckInUiState
}
```

### 4.3 Coroutines and Flow
- Use Coroutines + Flow for all async work. No callbacks, no AsyncTask, no Thread.sleep in production.
- ViewModel uses viewModelScope. Repository exposes Flow for lists, suspend for single writes.
- Collect Flow in UI with collectAsStateWithLifecycle(). Never collect in a Composable without lifecycle awareness.
- Dispatcher: IO for DB / file, Default for pure computation, Main for UI. Inject dispatchers for testability. Do not hardcode Dispatchers.IO inside UseCase without injection.
- Cancel correctly. Long voice transcription must be cancellable. Do not leak a job after screen leaves.

### 4.4 Functions and files
- One public class per file. Keep functions small: if it does 2 things, split it.
- Pure functions for domain: no Android, no DB, no random, no hidden clock. Inputs in, outputs out.
- Avoid comments that restate code. Comment why, not what. Comment every non-obvious rule with spec reference, e.g. // Spec 6: flare end = within 1 point for 24h.
- No TODO without an issue link. Format: // TODO(ISSUE-014): handle X. No bare TODO.
- No commented out code in PR. Delete it. Git keeps history.

### 4.5 Errors and logging
- Never log clinical data, passphrase, backup key, transcript, or red-flag content. Logs must never contain pain, bleeding, mood, medication, or free text.
- Use a single logger wrapper. No println, no Log.d with user data.
- Show user-facing errors in plain language, no stack traces, no technical codes in UI. Keep error copy neutral, never shaming.

## 5. Jetpack Compose + Material 3

### 5.1 Structure
- Screen = Composable that takes UiState + onEvent callbacks. State hoisting is mandatory.
- ViewModel exposes StateFlow<UiState>. UI does not hold business state in remember.
- Preview every reusable component with @Preview for light, Flare Mode, and font 1.3x. Previews must compile.

### 5.2 Theming, Flare Mode, and tokens
- Use Material 3 colorScheme + typography + shapes. Never hardcode colors in screens.
- Flare Mode is a theme, not a boolean in each screen. Define tokens once:
  - Surfaces: #121212 / #1E1E1E in Flare Mode. No pure white #FFFFFF in Flare Mode.
  - Body text >= 16sp. Minimum touch target 48dp on every interactive element.
  - Contrast: >= 4.5:1 for body, >= 7:1 for critical text in Flare Mode.
  - Respect system font scaling to 1.3x without clipping. Respect system reduced-motion / animator settings.
- Use existing components: EndoLogChip, EndoLogCard, EndoLogPrimaryButton, EndoLogSecondaryButton. Do not create a one-off chip with new paddings.
- Colour must never be the only signal. Use labels + icons + text for pain, flare, and red-flag states.

### 5.3 Lists, navigation, and performance
- Use LazyColumn / LazyRow for lists. Never Column with many items.
- Keys for Lazy items: use stable id (UUID / date), never index.
- Keep Composables skippable: stable parameters, no unstable lambdas that change every recomposition without reason.
- Navigation: typed routes, single NavHost in :app. Pass ids, not whole objects. Pass date as ISO string, not LocalDate object in route.

## 6. Data layer: Room, SQLCipher, DataStore, Files

### 6.1 Entities and DAOs
- Entities from spec 10.2 and `docs/DATABASE-ER-DIAGRAM.md` only. Review `docs/DATABASE-ER-DIAGRAM.md` before coding each milestone after M1. Do not add a field without a task + ER diagram update + migration + work log entry.
- Dates: LocalDate / LocalDateTime, stored as ISO strings via TypeConverters. No server IDs in V1. No epoch millis as primary date.
- DAO rules: One DAO per entity. Suspend for writes, Flow for reads. No raw SQL with string concatenation. Use @Query with named params.
- Upsert by date for CheckIn: one CheckIn per date. Every save updates updatedAt. Never create duplicate rows for the same date.

### 6.2 Migrations
- Room autoMigration + manual Migration tests for every schema change. V1 must ship with instrumentation test: create DB v1, insert fixtures, migrate, export, verify no data loss.
- Flare thresholds, windows, and other rules must be config, not migration. Never require a migration to change a threshold.
- Do not delete a column with user data without a migration that preserves it. If you must change a field, write the migration test first.

### 6.3 Encryption, DataStore, Files
- Local-first: Room DB encrypted with SQLCipher. Key in EncryptedSharedPreferences / Android Keystore with userPresenceRequired.
- DataStore (Proto/Preferences) for profile / non-clinical settings only. Never for clinical data. Never store CheckIn, Treatment, VoiceNote, or transcripts in DataStore.
- Backup (M1): Encrypted file export (AES-GCM, key derived from user passphrase via Argon2, never store passphrase) to user-chosen SAF location (ACTION_CREATE_DOCUMENT). Restore via ACTION_OPEN_DOCUMENT + passphrase.
- Do NOT use Google Drive auto-backup for DB. Disable allowBackup for DB file or exclude it via backup rules.
- Full data export (GDPR): JSON + PDFs via SAF. Permanent delete: DB + audio + backup key material + confirm with typed DELETE, not just a tap.
- Share via FileProvider (content://, FLAG_GRANT_READ_URI_PERMISSION, no world-readable files). Never share via file:// or world-readable path.
- Voice audio: stored encrypted, in DB dir, deleted on permanent delete and on VoiceNote delete. Never store audio in cache without encryption.

### 6.4 DI with Hilt
- One Hilt module per layer: AppModule (dispatchers, clock), DataModule (DB, DAOs, repositories), DomainModule (UseCases, evaluators).
- Scopes: Singleton for DB, Repository, StateResolver, Clock. ViewModelScoped for ViewModels via @HiltViewModel. Never Singleton for a ViewModel.
- Inject Clock, Dispatchers, Repositories, UseCases. Never new() a Repository or UseCase inside a ViewModel.

## 7. Domain layer: pure Kotlin, testable, single source of truth

### 7.1 StateResolver
- Single source of truth for UI visibility. Every form observes it. Never duplicate if/else per screen.
- Input: Profile (menstruationState, fertilityStatus, onHRT, suppressionTherapy). Output: Visibility (showBleeding, showHormone, showFertility, etc.).
- Changing fertility to Actively trying / Pausing treatment to try pauses suppression prompts and shows preconception tracking, but must NOT delete treatment data. Test this.

### 7.2 Check-In rules (spec 2.3, 4, 10.4)
- Every check-in is saved immediately on any field change. partial = true if any Tier 1A field is null. UI shows Partial, tap to finish, never blocks navigation.
- Same as Yesterday: COPY values from yesterday into today draft (do not reference).
- Flare Quick: one tap creates check-in with pain pre-filled from last pain (or 7 if none), function pre-selected as Bedbound or Stayed home (editable), Good day = No, partial = true, source = FLARE_QUICK. Must work in under 3 taps from Home, including with TalkBack. Red-flag check still runs on save.
- Zero-guilt copy: Last logged: 2 days ago. Never You missed 2 days or any shame language. Mood never tied to badges or streaks. No streak counters in V1.

### 7.3 RedFlagEvaluator (spec 6, 10.6)
- Pure Kotlin, unit tested, runs on every Check-In save, including Flare Quick.
- 6 exact cases: severe sudden pelvic pain, fainting, fever paired with pelvic pain, inability to pass urine or stool, heavy bleeding with dizziness, heavy bleeding after positive pregnancy test.
- UI: calm, non-alarmist full-screen prompt with what was logged, Consider urgent care + local emergency guidance (default UK NHS 111 / 999, approved by clinical / legal, do NOT hard-code US 911), Call emergency services action (ACTION_DIAL, never ACTION_CALL), I have got help / Dismiss (logs dismissal, does not delete entry).

### 7.4 Signal engine (spec 6, 10.8)
- Implement in :core:domain as pure functions with passed-in clock. No hidden now.
- Validation note: flare thresholds (>= 2, >= 7, 24h) and 30 vs 30 to 90 windows must be validated with clinician and changeable without migration.

### 7.5 Export and redaction (spec 7, 10.5)
- Exports embed snapshot (date range + generatedAt) so later edits do not change a shared PDF.
- Redaction must strip fields from PDF content AND PDF metadata (title / author / keywords) + filename (never include name / DOB in filename).
- PDF library: Android PdfDocument (per T00 decision). Do not use WebView print for clinical export.

## 8. Privacy, Safety, Accessibility, and Copy (non-negotiable)

- Local-first encrypted storage by default, optional E2E encrypted backup, zero data selling, OS biometric / passcode lock, granular export redaction, one-tap full export or permanent deletion.
- Zero-guilt copy, no streaks, no badges, no diagnosis/causation language.
- TalkBack content descriptions on every chip, slider, and button. Minimum 48dp targets, >=16sp body, 1.3x font scaling without clipping.

## 9. Testing: same manner for every developer

- Unit (signal engine, StateResolver, RedFlagEvaluator, adherence): 80%+ coverage on :core:domain.
- Naming: Given_When_Then or Should_When.
- Fake clock: always pass a fake Clock in domain tests. Never rely on real now.

## 10. Task workflow: following the guidelines of the task

1. Read `work/INDEX.md` + `work/` logs for Depends On + milestone file + guide section + `docs/DATABASE-ER-DIAGRAM.md` (for all tasks/milestones after M1).
2. Copy `work/TEMPLATE.md` to `work/Txx-*.md`. Fill Dependency Read + Assumptions before coding.
3. Build, test, fill work/ log, update `work/INDEX.md`, open issues/ for any bugs or decisions.

## 11. Git, Branches, PRs, Reviews

- Branch: `Txx-short-slug`. Commits: `Txx: verb + what`.
- Never commit secrets, keys, real user data, screenshots with real names, audio files, or PDFs with real data.

## 12. Common pitfalls (from spec, do not repeat)

1. Assuming menstruation.
2. Duplicating StateResolver logic per screen.
3. Blocking save behind red-flag alert.
4. Auto-switching Flare Mode without consent.
5. Overwriting user input with Same as Yesterday.
6. Referencing yesterday instead of copying.
7. Bare adherence percent without denominator.
8. Inventing Top Question from notes.
9. Placeholder life events.
10. Redaction in content only (must strip metadata + filename).
11. Hard-coding US 911.
12. Drug / pain in notification.
13. Mood tied to streaks / badges.
14. Pure white in Flare Mode (#121212 / #1E1E1E, no #FFFFFF).
15. Hidden now in domain (always pass Clock).
16. Clinical data in DataStore, logs, analytics, or Drive auto-backup.
17. WebView print for export.
18. Building post-V1 in V1.

---
*Guide owner: PM + Tech Lead.*
