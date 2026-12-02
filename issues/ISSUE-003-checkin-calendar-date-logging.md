# ISSUE-003 — Calendar-Based Multi-Day Check-In Logging & Testing Data Entry

- **Severity:** P2 (QA / Testing Data Entry & Historical Check-In Logging)
- **Status:** Resolved — Calendar-first Check-In tab implemented and verified
- **Blocks Task / Milestone:** T30 / M7 (90-Day Validation & Tester Multi-Day Seed Entry)
- **Owner:** Android Eng

## Context
Testers and users preparing multi-day symptom histories (for Baseline/Flare Signal Engine validation, Timeline inspection, and 90-day Clinician Exports) currently have no in-app UI to select a past date on the Check-In tab—`CheckInViewModel` is locked exclusively to `LocalDate.now(clock)` (`todayDate`).

## Options Considered
1. **Calendar-first Check-In tab with selectable-date Check-In window (default: Today)** — Convert the Check-In tab into an interactive monthly calendar backed by `observeAllCheckIns()` where today is selected and its Check-In window is visible by default; tapping any valid date up to today opens/updates the Check-In window for that exact date (`Tier 1A`, `Tier 1B`, `Tier 2`, `Same as yesterday`, `Log a bad day`, and `+ Life event`).
2. Hidden debug-only fixture button — Rejected because manual testers and real users also need to backfill or edit missed days cleanly without fake data generators. it should also allow user to fill in details about missed days and also review the data entered on old days based on calendar click.

## Decision & Rationale
Adopt Option 1 cleanly across `:core:domain`, `:core:data`, and `:app` (`CheckInViewModel`, `CheckInCalendarCard`, `CheckInScreen`):
- Keep `selectedDate` defaulting to `todayDate` and the Check-In window visible by default so existing quick-log, flare-mode, and red-flag flows remain 1-tap from Home.
- Disable future dates (`> todayDate`) so Insights, Baseline/Flare math, and Export ranges stay clinically coherent.
- Flush any pending debounced free-text or custom answers against the previous `selectedDate` before switching dates so rapid calendar tapping never leaks drafts across days.

## Plan
1. **Domain & Data Streams (`:core:domain`, `:core:data`, DI):**
   - Add `CalendarDayStatus` & `CheckInCalendarSummarizer` in `CheckInLogic.kt`.
   - Expose `observeAllCheckIns()` on `ClinicalDataRepository`, `RoomClinicalDataRepository`, and `ObserveAllCheckInsUseCase` (wired in `DomainModule`).
2. **ViewModel State & Multi-Date Persistence (`CheckInViewModel`):**
   - Track `selectedDate` (default `todayDate`), `visibleMonth`, `isCheckInWindowVisible` (default `true`), `loggedDaysByDate`, and `selectedCheckIn`.
   - Switch `selectedCheckIn`, previous-day check-in, voice notes, and custom answers reactively via `flatMapLatest` on `selectedDate`.
   - Implement `selectDate`, `selectToday`, `previousMonth`, `nextMonth`, `setCheckInWindowVisible`, future-date guard, per-date cache map, and pending draft flushing before switching dates.
3. **Calendar & Selected-Day Window UI (`CheckInCalendarCard`, `CheckInScreen`, `EndoLogApp`):**
   - Render `CheckInCalendarCard` with month navigation, `Today` shortcut, Mon–Sun day grid with saved/partial/flare indicators, `48.dp` targets, and `1.3f` font-scale safety.
   - Show selected-date window header (expand/hide toggle, `Today` jump button) plus an inline review/backfill summary banner when viewing or filling a past date, keeping all Tier 1A, Tier 1B, and Tier 2 controls synced to `selectedDate` for both missed-day entry and old-day review.
4. **Tests & Full Verification:**
   - Update unit and Robolectric tests (`M2DomainCheckInAndRedFlagTest`, `CheckInViewModelTest`, `M2CheckInAndFlareRobolectricTest`) covering default Today selection, missed-day backfill, reviewing previously saved old-day entries on calendar click, draft flushing, and future-date guards.
   - Run `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest` (offline Robolectric), `checkNoUnauthorizedNetworkDependencies`, `:app:lintDebug`, and `:app:assembleDebug`, then mark issue `Resolved`.

## Resolution & Verification
- **Implemented:**
  - `CheckInLogic.kt`, `ClinicalDataRepository.kt`, `CheckInAndRedFlagUseCases.kt`, `RoomClinicalDataRepository.kt`, `DomainModule.kt`: added `CalendarDayStatus`, `CheckInCalendarSummarizer`, and `ObserveAllCheckInsUseCase`.
  - `CheckInViewModel.kt`: added calendar selection/month navigation (`selectDate`, `selectToday`, `previousMonth`, `nextMonth`, `setCheckInWindowVisible`), `flatMapLatest` per-date reactive streams (`selectedCheckIn`, `previousDayCheckIn`, voice notes, custom answers), per-date cache map, future-date blocking, and automatic pending draft flushing across date switches.
  - `CheckInCalendarCard.kt`, `CheckInScreen.kt`, `EndoLogApp.kt`, `strings.xml`: built M3 month calendar card with saved/partial/flare day markers and `Today` shortcut, defaulting to Today with Check-In window open; clicking any past date opens/populates the Check-In window with an inline selected-day review summary (or empty-day helper) so users and testers can fill missed days or review/edit historical days directly.
- **Verified:**
  - `M2DomainCheckInAndRedFlagTest` (`:core:domain:test`), `:core:data:testDebugUnitTest`, `CheckInViewModelTest` & all 32 `:app:testDebugUnitTest` tests (including `M2CheckInAndFlareRobolectricTest.calendarDateSelection_defaultsToToday_opensClickedDateWindow_andSavesPerDate`), `checkNoUnauthorizedNetworkDependencies`, `:app:lintDebug`, and `:app:assembleDebug` all passed cleanly.
