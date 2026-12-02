# ISSUE-004 — Home Screen Tracker Section, Scheduled Reminders & Check-In Tracker Logging

* **Severity:** P1 (Core Feature / Daily Adherence & Check-In Tracking)
* **Status:** Open — Ready for Implementation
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

* [ ] **Home Screen Tracker Section:** Users can view today's trackers on the Home screen and add multiple trackers with custom names, times (e.g., 8:00 PM), and daily or specific days-of-week recurrence.
* [ ] **Exact Notifications & Fallback:** Notifications fire at each tracker's scheduled time on selected days using exact alarms when permitted, with automatic fallback scheduling if exact alarm permission is unavailable, and survive device reboot.
* [ ] **Check-In Three-State UI:** Each tracker item in the Check-In view clearly distinguishes **Blank**, **Taken**, and **Not Taken** states and lets the user set or edit any of the three.
* [ ] **Historical Date Isolation:** Opening an older date in the Check-In view without saved logs renders tracker items as **Blank** (not carried over from today), and logging/editing updates only the selected date.