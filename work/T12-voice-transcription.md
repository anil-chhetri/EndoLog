# T12 — Voice Notes + Transcription — Work Log

## Metadata
- **Task:** T12 — Voice Notes + Transcription
- **Milestone:** M3 — Tier 2 Capture & Custom Tracking → Build: Build 3 (M3)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m3` (versionCode 4)
- **Links:** Milestone: `milestones/M3-tier2-capture.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md` | Dependency logs: `work/T00-decisions-before-coding.md`, `work/T11-m2-hardening-build2.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T00-decisions-before-coding.md` | [x] `work/T11-m2-hardening-build2.md` | [x] `milestones/M3-tier2-capture.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `T00` locked **Option A (on-device offline transcription + encrypted local audio saved first)** with `"Transcript unavailable — audio saved"` graceful fallback.
  - `DATABASE-ER-DIAGRAM.md` requires audio files in `KeyManager.encryptedAudioDirectory()` (`files/encrypted_audio/`) using neutral UUID `.enc` filenames only, AES-256-GCM encryption via `MasterKeyCipher`, and deleting both DB row and encrypted disk file when a `VoiceNote` is deleted.
  - `check_ins` FK requires a persisted parent `CheckIn` row before inserting `voice_notes`, and voice capture must never block check-in saves.
- **Dependency check:** Yes (`T00`, `T11`, `docs/DATABASE-ER-DIAGRAM.md`).

## 2. Assumptions
### Before
- A1: Recording point-of-need `RECORD_AUDIO` permission shows an in-app rationale first (`MicPermissionRationaleDialog`) and supports seamless text fallback when declined or permanently denied (`OPEN_APPLICATION_DETAILS_SETTINGS`).
- A2: Audio PCM is captured in memory, encrypted at rest with a per-file AES-256-GCM key wrapped by `MasterKeyCipher`, and piped via in-memory `ParcelFileDescriptor` to `SpeechRecognizer.createOnDeviceSpeechRecognizer` on API 33+ without touching plaintext disk storage.

### After
- **Confirmed:** Encrypted audio round-trips cleanly in `:core:data`, supports 60s+ recordings (`65s` tested), falls back to `"Transcript unavailable — audio saved"` (`TranscriptStatus.FAILED`), and deletes `.enc` files when deleted.
- **Changed:** Extracted an `audioDirectoryProvider` constructor overload on `EncryptedAudioStorage` so pure-JVM and Robolectric tests run deterministically alongside Hilt DI.
- **New:** Added `Mutex`-guarded `ensureTodayCheckInPersisted()` in `CheckInViewModel` so voice capture creates the parent `CheckIn` row safely before FK-bound `VoiceNote` writes.

## 3. Plan
1. Add `VoiceTranscriptResult` & `VoiceCaptureCopy` (`:core:domain`), `Tier2Repository`, and voice use cases (`ObserveVoiceNotesUseCase`, `SaveVoiceNoteUseCase`, `DeleteVoiceNoteUseCase`).
2. Add `EncryptedAudioStorage`, `VoiceNoteDao` queries, and `RoomTier2Repository` (`:core:data`).
3. Implement `AndroidVoiceAudioRecorder`, `AndroidVoiceAudioPlayer`, `AndroidOnDeviceSpeechTranscriber`, runtime `RECORD_AUDIO` rationale/denial UI, and `Tier2VoiceCaptureCard` (`:app`).

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Encrypted audio round-trip & file cleanup | Save PCM via `EncryptedAudioStorage`, inspect disk bytes, read back, delete `VoiceNote` | `.enc` UUID file on disk lacks plaintext, decrypts identically, deleted on `deleteVoiceNote` | Verified plaintext marker absent, round-trip matches, file removed on delete | Pass | `M3Tier2PersistenceTest.encryptedAudio_roundTripsAndDeletesFileWithVoiceNote_andCustomLimitsAndTopQuestionEnforced` |
| 2 | Mic permission rationale, decline fallback & permanent denial | Tap record without permission -> choose text fallback -> re-tap & deny permanently | Rationale shown first; text fallback & Settings button shown; free-text input remains usable | Verified end-to-end with `ShadowApplication` & `onRequestPermissionsResult` | Pass | `M3Tier2RobolectricTest.micPermissionRationale_textFallback_andPermanentDenialAppSettings_workWithoutBlockingCheckIn` |
| 3 | 65s recording, offline transcript & unavailable fallback | Record 65s note with fake transcriber `Done` then `Unavailable` | `01:05` duration, `DONE` transcript, then `Transcript unavailable — audio saved` without blocking check-in | Both states persisted and rendered cleanly; delete removes note | Pass | `M3Tier2RobolectricTest.voice65sRecording_offlineTranscript_userConfirmedAutoTags_andUnavailableFallback_workEndToEnd` |

### Security section
- Data touched & classification: Class A voice recordings & transcripts in `encrypted_audio/` and SQLCipher `voice_notes`.
- Storage & encryption: Per-file AES-256-GCM key wrapped by Keystore `MasterKeyCipher`; neutral UUID `.enc` filenames; in-memory recognizer pipe.
- Leak vectors checked: Zero clinical data or transcript text in `Log.*`; zero `INTERNET`/broad storage permissions; playback stops & frees audio buffers on dispose/delete.

## 5. Result
- **What shipped:** Point-of-need mic permission flow with rationale + permanent-denial App Settings guidance + text fallback, AES-256-GCM encrypted voice notes, 60s+ capture timer, offline on-device transcription with `PENDING`/`DONE`/`FAILED`/`DECLINED` handling, retry, playback, and delete cleanup.
- **What did NOT ship / deferred:** On-device acoustic speech pack verification on physical devices lacking pre-installed language packs (tracked in Build 3 User Test Pack).

## 6. Handoff to Next Task
- **Next task (T13) must know:** Completed transcripts (`TranscriptStatus.DONE`) flow reactively into `CheckInUiState` via `observeVoiceNotesUseCase` so `AutoTagExtractor` suggests tags from both free text and completed voice transcripts.
- **APIs / files changed:** `VoiceCaptureContracts.kt`, `Tier2Repository.kt`, `Tier2UseCases.kt`, `EncryptedAudioStorage.kt`, `RoomTier2Repository.kt`, `VoiceAudioBridge.kt`, `AudioModule.kt`, `CheckInViewModel.kt`, `Tier2VoiceCaptureCard`, `MicPermissionRationaleDialog`, `AndroidManifest.xml`.

## 7. Definition of Done
- [x] Code builds, domain/data/ViewModel/Robolectric tests pass
- [ ] Physical device airplane-mode test queued in Build 3 User Test Pack
- [x] Log completed and `work/INDEX.md` updated
