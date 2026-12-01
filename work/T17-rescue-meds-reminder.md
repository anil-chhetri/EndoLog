# T17 — Pain Medication Log + Delayed Relief Reminder — Work Log

## Metadata
- **Task:** T17 — Pain Medication Log + Delayed Relief Reminder
- **Milestone:** M4 — Longitudinal Management Modules → Build: Build 4 (M4)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m4` (versionCode 5)
- **Links:** Milestone: `milestones/M4-longitudinal-modules.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T16-treatment-adherence.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T16-treatment-adherence.md` | [x] `milestones/M4-longitudinal-modules.md` | [x] `docs/SECURITY-GUIDE.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `medication_doses` stores multiple doses per day cleanly without modifying `check_ins`.
  - WorkManager is not present in the offline local Gradle cache, whereas `AlarmManager` + `BroadcastReceiver` + `NotificationCompat` require zero extra dependencies and provide exact 1–2h delayed reminders with `SecurityException` fallbacks.
- **Dependency check:** Yes (`T16`, `docs/SECURITY-GUIDE.md`, `docs/DATABASE-ER-DIAGRAM.md`).

## 2. Assumptions
### Before
- A1: Delayed relief notification copy must be strictly neutral (`"EndoLog: how are you feeling after your dose?"`), use `VISIBILITY_PRIVATE`, and attach zero drug name, dose, or pain score to notification `PendingIntent` extras or text.
- A2: `POST_NOTIFICATIONS` must be requested ONLY when the user toggles on a rescue-dose reminder (never at onboarding or launch); declining saves the dose normally without crashing.

### After
- **Confirmed:** `AndroidReliefReminderScheduler` + `ReliefReminderReceiver` enforce `VISIBILITY_PRIVATE`, neutral text, and explicit `checkSelfPermission` + `SecurityException` guards (passing Android Lint `[MissingPermission]`), while `RescueMedicationDialog` shows a clear rationale dialog before requesting `POST_NOTIFICATIONS`.

## 3. Plan
1. Add `MedicationDose` use cases (`LogMedicationDoseUseCase`, `LogMedicationReliefUseCase`, `SetMedicationReminderScheduledUseCase`, `DeleteMedicationDoseUseCase`) and update `MedicationDoseDao` / `RoomLongitudinalRepository`.
2. Implement `ReliefReminderScheduler`, `AndroidReliefReminderScheduler`, `ReliefReminderReceiver`, `NotificationModule`, and `AndroidManifest.xml` receiver + `POST_NOTIFICATIONS` permission.
3. Implement `RescueMedicationDialog`, `LogReliefLaterDialog`, `RescueMedicationCard`, and `Rescue Meds` tab in `TimelineScreen`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Multi-dose/day & delayed relief attachment | Save 2 rescue doses on same day; log delayed 8/10 relief on Dose 1 | Both doses persist; Dose 1 gets `reliefScore = 8`, Dose 2 stays `null`; daily CheckIn unchanged | Verified in Room DB & UI | Pass | `M4LongitudinalPersistenceTest`, `M4LongitudinalModulesRobolectricTest.t17_rescueMedsMultipleDoses_neutralNotificationCopy_deniedPermissionFallback_andDelayedRelief` |
| 2 | Neutral lock-screen notification & denied permission fallback | Trigger `ReliefReminderReceiver`; deny `POST_NOTIFICATIONS` and save Dose 2 via rationale skip | Notification body equals `"EndoLog: how are you feeling after your dose?"` with zero drug/pain terms; denied flow saves Dose 2 cleanly without crash | Verified in Robolectric shadow NotificationManager | Pass | `M4LongitudinalModulesRobolectricTest.t17_rescueMedsMultipleDoses_neutralNotificationCopy_deniedPermissionFallback_andDelayedRelief` |

### Security section
- Data touched & classification: Class A `medication_doses` encrypted in SQLCipher; lock-screen notification contains Class D neutral copy only.
- Leak vectors checked: Zero drug name/dose/pain info in notification title, body, channel description, or `PendingIntent` extras; `:app:lintDebug` passed with 0 errors.

## 5. Result
- **What shipped:** Multi-dose daily rescue medication log (`Before peak` / `After peak`), optional immediate or delayed `0–10` relief scoring attached to exact doses, optional 60/90/120-minute reminder via `AlarmManager`, neutral `VISIBILITY_PRIVATE` notification copy, and just-in-time `POST_NOTIFICATIONS` rationale with graceful denial fallback.

## 6. Handoff to Next Task
- **Next task (T18 / T21) must know:** Using `AlarmManager` + `ReliefReminderReceiver` avoided adding WorkManager dependency outside the cached build artifacts; canceling/deleting a dose automatically cancels its reminder slot.
- **APIs / files changed:** `ReliefReminderScheduler.kt`, `NotificationModule.kt`, `AndroidManifest.xml`, `MedicationDoseDao.kt`, `RoomLongitudinalRepository.kt`, `TimelineClinicalDialogs.kt`, `TimelineModuleCards.kt`, `TimelineViewModel.kt`.

## 7. Definition of Done
- [x] Code builds, lint passes (`:app:lintDebug`), domain/data/Robolectric tests pass
- [x] Log completed and `work/INDEX.md` updated
