# ISSUE-003 — Calendar-Based Multi-Day Check-In Logging & Testing Data Entry

- **Severity:** P2 (QA / Testing Data Entry & Historical Check-In Logging)
- **Status:** In progress — Implementing calendar-first Check-In tab with selectable dates (defaulting to today)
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
