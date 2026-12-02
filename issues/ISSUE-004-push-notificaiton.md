# ISSUE-004 — Home Screen Tracker Section, Scheduled Reminders & Check-In Tracker Logging

* **Severity:** P1 (Core Feature / Daily Adherence & Check-In Tracking)
* **Status:** Implemented & Verified
* **Owner:** Android Eng

## Context

Users currently have no way to configure recurring medications or habits (such as taking Vitamin B every night at 8:00 PM) with exact reminder notifications, nor can they view and log tracker completion across current or historical dates in the Check-In view. Adding a **Tracker** section to the Home screen and surfacing scheduled trackers in the Check-In screen—with explicit three-state logging (`Taken`, `Not Taken`, `Blank`) and unlogged/blank defaults on older dates—enables reliable daily adherence tracking and accurate historical logging.

## Requirements & Functional Specification

### 1. Home Screen — Tracker Section & Tracker Configuration

* **Tracker Section:** Add a dedicated **Tracker** section on the Home screen displaying active trackers scheduled for the current day, plus an action to create or manage trackers.
* **Custom Schedules & Recurrence:** Allow users to create multiple independent tracker items, each with:
* **Name / Label** (e.g., *Vitamin B*)
* **Scheduled Time** (`LocalTime`, e.g., *8:00 PM*)
* **Recurrence:** Daily by default, with user-selectable days of the week (`Mon`–`Sun` multi-select).


* **Quick Home Logging:** Allow users to log or update today's status (`Blank`, `Taken`, `Not Taken`) directly from the Home screen.

### 2. Scheduled Notifications (Exact Precision + Fallback)

* **Exact Alarm Scheduling:** Schedule notifications at each tracker's exact configured `LocalTime` on its active days of the week (e.g., 8:00 PM for Vitamin B).
* **Android 12+ (`SCHEDULE_EXACT_ALARM`) & Fallback Handling:**
* Check `AlarmManager.canScheduleExactAlarms()` on Android 12+ (API 31+) and prompt/direct users to grant exact alarm access if needed, while requesting `POST_NOTIFICATIONS` on Android 13+ (API 33+).
* If exact alarm permission is denied or revoked, fall back gracefully to inexact/windowed scheduling (`setAndAllowWhileIdle` / `WorkManager`) rather than failing silently.


* **Lifecycle & Multi-Item Reliability:**
* Use unique `PendingIntent` request codes per `(trackerId, dayOfWeek)` so multiple trackers at different times coexist without overwriting one another.
* Reschedule active alarms automatically on app update, timezone/time change, and device reboot (`BOOT_COMPLETED`).


* **Notification Interaction:** Tapping a reminder notification opens the app directly into the Home screen or Check-In view so the user can immediately log the tracker item.

### 3. Check-In View — Three-State Tracker Logging & Historical Date Behavior

* **Display Scheduled Trackers:** Surface tracker items inside the Check-In view so users can log adherence alongside their check-in entry. (If a tracker is restricted to specific days of the week, display trackers applicable to the selected `LocalDate`, plus any item that already has a saved log on that date.)
* **Three-State Logging (`Taken` / `Not Taken` / `Blank`):**
* Every tracker row on a given `LocalDate` must support three distinct, visually clear states:
1. **Blank (Unlogged):** Default initial state when no entry exists for that date (neutral/unselected indicator).
2. **Taken:** Explicitly logged as completed/taken (positive/checked state).
3. **Not Taken:** Explicitly logged as missed/skipped (distinct negative/skipped state—visually separate from `Blank`).


* Users must be able to cycle or select between `Blank`, `Taken`, and `Not Taken` freely.


* **Historical Date Blank Default & Backdated Editing:**
* Store tracker entries keyed by `(trackerId, date: LocalDate)` rather than mutating a global flag on the tracker definition.
* When navigating to an older date in the Check-In view that has no recorded entry for a tracker, render that tracker in the **Blank** state—never pre-filled from today or adjacent dates.
* Allow users to log or edit `Blank`, `Taken`, and `Not Taken` states on both current and past dates, persisting changes strictly to the selected `LocalDate`.



## Technical & Data Layer Notes

* **Entities / Models:**
* `TrackerItem`: `id`, `title`, `time: LocalTime`, `daysOfWeek: Set<DayOfWeek>` (defaults to all 7 days), `isActive: Boolean`, `createdAt: Instant`.
* `TrackerLog`: `trackerId`, `date: LocalDate`, `status: TrackerStatus` (`BLANK`, `TAKEN`, `NOT_TAKEN`), `updatedAt: Instant` (unique composite key on `(trackerId, date)`).


* **ViewModel Integration:**
* Update `CheckInViewModel` (extending ISSUE-003's selected `LocalDate` state) to observe `TrackerItem`s + `TrackerLog`s for the active `selectedDate`, defaulting missing rows to `TrackerStatus.BLANK`.



## Acceptance Criteria

* [x] **Home Screen Tracker Section:** Users can view today's trackers on the Home screen and add multiple trackers with custom names, times (e.g., 8:00 PM), and daily or specific days-of-week recurrence.
* [x] **Exact Notifications & Fallback:** Notifications fire at each tracker's scheduled time on selected days using exact alarms when permitted, with automatic fallback scheduling if exact alarm permission is unavailable, and survive device reboot.
* [x] **Check-In Three-State UI:** Each tracker item in the Check-In view clearly distinguishes **Blank**, **Taken**, and **Not Taken** states and lets the user set or edit any of the three.
* [x] **Historical Date Isolation:** Opening an older date in the Check-In view without saved logs renders tracker items as **Blank** (not carried over from today), and logging/editing updates only the selected date.

---

## Implementation Plan (Approved & Implemented)

### Clarified Product Decisions
1. **Notification Privacy (User Choice, Full Details by Default):** Reminder notifications show tracker details (tracker name and scheduled time) by default. Users can opt into neutral/private copy (`"EndoLog: Scheduled reminder"`) per tracker or via notification settings.
2. **Notification Tap Destination:** Tapping any tracker reminder notification routes directly to the **Check-In** screen for **today's date** (respecting Biometric Lock first if enabled, then completing navigation after unlock).
3. **Three-State Dropdown + Tap-to-Take & Default Behavior:**
   * Each tracker row provides a **status dropdown** (`Taken`, `Not Taken`, `Blank`) for explicit selection, while **tapping the tracker row** immediately selects **`Taken`**.
   * **Today (`selectedDate == today`)**: Trackers with no recorded entry yet default to **`Not Taken`**.
   * **Historical / Past Dates (`selectedDate < today`)**: Trackers with no recorded entry render in the **`Blank`** state so unlogged past days are never pre-filled or falsely marked missed, while still supporting backdated edits across all three states.

### UI & UX Architecture (`UI_UX_CRITERIA.md`)
* **Home Screen Tracker Section:** Place a dedicated `EndoLogCard` (`Trackers`) below the Today hero card with `EndoLogSectionHeader`, `EndoLogIconBadge`, tabular completion counter (`X / Y taken`), `+ Add tracker` action, quick tap-to-take rows with trailing 3-state dropdown, and an edit/manage flow.
* **Tracker Editor Dialog / Sheet:** Supports tracker title, `LocalTime` picker with `TabularNumberStyle`, `FlowRow` multi-select day chips (`Mon`–`Sun`, defaulting to Daily), reminder toggle, notification privacy toggle (full details ON by default), and non-blocking inline prompts for `POST_NOTIFICATIONS` / `SCHEDULE_EXACT_ALARM`.
* **Check-In Screen Integration:** Surface a `Trackers` `EndoLogCard` under both `All` (default) and `Quick Log` filters showing trackers scheduled for `selectedDate` plus any deactivated tracker that already has a saved log on `selectedDate`.
* **Visual & Accessibility Standards:** Use `MaterialTheme.colorScheme` and `LocalEndoLogColors.current` (Warm Paper Light + Low-Glare Flare Mode with `0.dp` tonal elevation and zero `#FFFFFF`), `Outfit` headings + `Plus Jakarta Sans` body + `tnum` numerals, `48.dp` minimum touch targets, `LocalReducedMotion.current` checks, zero-guilt copy, `AdaptiveScreenContainer`, and stable `snake_case` `testTag`s.

### Data, Domain & Scheduling Architecture
* **Encrypted Room Persistence (`v2 -> v3`):** Add `TrackerItemEntity` (`tracker_items`) and `TrackerLogEntity` (`tracker_logs` with unique index on `(trackerId, date)`) via `MIGRATION_2_3`, backed by `TrackerRepository` and integrated into encrypted backup/restore, GDPR export, diagnostics, and permanent delete.
* **Domain & ViewModel State:** Add `TrackerItem`, `TrackerLog`, `TrackerStatus` (`BLANK`, `TAKEN`, `NOT_TAKEN`), and use cases for creating/updating/toggling trackers and setting per-date logs; integrate into `MainViewModel` (Home) and `CheckInViewModel` (Check-In `selectedDate` isolation).
* **Exact Alarm Scheduler & Receivers:** Implement `TrackerReminderScheduler` using unique `PendingIntent` request codes per `(trackerId, dayOfWeek)`, scheduling via `AlarmManager.setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` is true and falling back to `setAndAllowWhileIdle` otherwise. Self-reschedule the next weekly occurrence when fired and reschedule all active trackers on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, and `TIMEZONE_CHANGED`.
* **Verification Plan:** Compile with `compile_applet` and run `gradle :app:testDebugUnitTest` (plus Room migration tests in `:core:data`) covering `MIGRATION_2_3`, today vs. historical date isolation, dropdown + tap-to-take interactions, multi-tracker alarm slot uniqueness, exact/fallback scheduling, reboot rescheduling, notification deep-linking, and `1.3f` font-scale / `w840dp` adaptive layout checks.