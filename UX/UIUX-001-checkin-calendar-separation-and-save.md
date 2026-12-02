# UIUX-001 — Separate Check-In Calendar from Log Details & Add Explicit Save Action

- **Priority:** P1 (Core Daily Flow Clarity & Save Confidence)
- **Status:** Resolved & Verified (Option 3 Implemented)
- **Target Screen / Route:** `CheckInScreen.kt` (`CheckInRoute`)
- **Primary ViewModel(s):** `CheckInViewModel.kt`
- **Impacted Files (Scoped):**
  - `app/src/main/java/com/example/ui/CheckInViewModel.kt`
  - `app/src/main/java/com/example/ui/screens/CheckInScreen.kt`
  - `app/src/main/java/com/example/ui/components/CheckInCalendarCard.kt`
  - `app/src/main/java/com/example/ui/EndoLogApp.kt` *(if `CheckInCalendarRoute` is added, or mode handling)*
  - `app/src/main/java/com/example/navigation/EndoLogRoutes.kt` *(if separate route is chosen)*
  - `app/src/main/res/values/strings.xml`
  - `app/src/test/java/com/example/M2CheckInAndFlareRobolectricTest.kt`
  - `app/src/test/java/com/example/M4LongitudinalModulesRobolectricTest.kt`
  - `app/src/test/java/com/example/CheckInViewModelTest.kt`
- **Owner:** Android Eng / UX

---

## 1. Pre-Flight Checklist (Mandatory Before Planning or Editing)
- [x] Read `UX/CONTEXT_MAP.md` (`CheckInRoute`, `CheckInScreen.kt`, `CheckInViewModel.kt`, `CheckInCalendarCard.kt`, `M2`/`M3`/`M4` test suites).
- [x] Read `UX/UI_UX_CRITERIA.md` (one focus per viewport, `48.dp` targets, `1.3f` font scale, Warm Paper + Flare Mode dark theme, zero-guilt copy, `BackHandler` requirement when switching views).
- [x] Confirmed zero impact on offline SQLCipher storage, red-flag safety evaluation, or zero-guilt clinical copy.

---

## 2. Problem Statement & Current UX Friction
1. **Calendar & Check-In Details Crowded on One Screen:**
   - Today, `CheckInScreen.kt` renders the monthly `CheckInCalendarCard` **and** the entire symptom logging form (Quick Actions, Tier 1A Quick Log, Urgent Safety Check, 6 Tier 1B accordions, Tier 2 Voice/Notes/Prompts/Custom Questions) in the same `LazyColumn`.
   - Even with focus filter pills, users see both date-picking chrome and symptom forms together, making the screen feel long and visually busy on high-pain days.
2. **No Explicit Save Button / "All Activity Saved" Confirmation:**
   - Currently, `CheckInViewModel` silently auto-saves taps and debounces free-text (`250ms`) and custom answers (`150ms`), with only a passive caption (`Auto-saves as you tap`) at the top.
   - Users have no clear bottom/primary **"Save"** button to click when they finish logging, and no explicit confirmation banner/status telling them that **all** entered activity (including notes, tags, and custom answers) is safely saved.

---

## 3. Scope Guardrails (What Must NOT Change)
- **Safety & Data Preservation:** Keep background auto-save as a protective safety net so high-pain users never lose partial input if they exit early, and red-flag urgent symptom checks continue to save first without blocking.
- **Historical & Back-Date Support:** Selecting any past date (`<= todayDate`) from the calendar or jumping from Timeline `"Update log"` (`onEditCheckInDate`) must continue to load, backfill, and edit that exact date (`ISSUE-003`), flushing pending drafts cleanly.
- **Preserved Core `testTag`s:** Keep existing symptom/question `testTag`s (`checkin_pain_*`, `checkin_location_*`, `checkin_function_*`, `checkin_good_day_*`, `checkin_status_pill`, `tier1b_*`, `tier2_*`, `checkin_calendar_card`, `checkin_calendar_day_<date>`, `checkin_window_badge`, `checkin_back_home_button`) intact.
- **Out of Scope:** Home, Timeline, Insights, Export Prep, Settings, and Help screen layouts remain unchanged.

---

## 4. Options Considered
1. **Option 1 (Recommended) — Dedicated Two-View Mode inside Check-In (`Log Entry` View vs `Calendar & History` View) + Sticky/Footer Explicit `Save Check-In` Bar**
   - **How it works:**
     - `CheckInScreen` displays **one focused view at a time** controlled by a clean top switcher (`Log Entry` | `Calendar`, defaulting to `Log Entry` for Today — or `Calendar` when opened from a calendar action — with `BackHandler` returning from `Calendar` -> `Log Entry` or preserving navigation).
     - **`Log Entry` View:** Shows **only** the selected date header + compact `"Calendar / Change Date"` pill button (and `"Jump to Today"` when viewing a past date), the focus filter (`All`, `Quick Log`, `More Details`, `Notes & Voice`), the symptom & note cards, and a **prominent `Save Check-In` primary button** (`checkin_save_button`) with an unmistakable confirmation card/pill (`"All activity saved for <Date> at <HH:mm>"`). The monthly calendar grid is completely hidden from this view!
     - **`Calendar` View:** Shows **only** the full monthly `CheckInCalendarCard`, legend (Saved / Partial / Flare), and a clean selected-day preview card (`"View / Edit Check-In for <Date>"` button). Tapping any valid date selects it and smoothly transitions straight into that day's **`Log Entry` View** (and shows the past-date banner if `< todayDate`).
   - **Pros:**
     - Completely separates Calendar browsing from Symptom Details (never stacked on the same viewport).
     - Preserves direct 1-tap flows from Home (`Today's Check-In` / `Log a bad day`) and Timeline (`Update log`) straight into `Log Entry` without forcing an extra tap through a calendar first.
     - Gives users a confident, explicit **"Save Check-In"** button that immediately flushes debounced text/custom answers and confirms `"All activity saved"`.
     - Easy to test cleanly via `CheckInViewModel` + Robolectric tests (`M2`/`M4` only need one tap on `Calendar` when picking a past date).
   - **Cons:** Requires updating `M2` and `M4` calendar tests to tap the `"Calendar"` mode button before clicking `checkin_calendar_day_<date>` (straightforward and reflects the true separated UX).

2. **Option 2 — Separate Navigation Routes (`CheckInCalendarRoute` as Tab Root -> `CheckInRoute(date)`)**
   - **How it works:** Clicking the bottom nav `Check-In` tab opens a standalone `CheckInCalendarScreen`; clicking any date pushes `CheckInRoute(date)` onto the Navigation Compose backstack, with `Save Check-In` saving and optionally navigating back or showing saved state.
   - **Pros:** True separate `NavHost` routes in `EndoLogRoutes.kt`.
   - **Cons:** Clicking the `Check-In` bottom tab always lands on a calendar instead of Today's quick-log form (adds an extra tap on high-pain days when logging Today), and impacts every `nav_checkin_tab` test across `M0`, `M2`, `M3`, and `M4`.

3. **Option 3 — Separate `CheckInCalendarRoute` Opened From `CheckInScreen` Top Button (Log Entry First, Calendar as Sub-Route)**
   - **How it works:** Same UX benefit as Option 1 (`CheckInRoute` shows Log Entry + `"Calendar"` button; tapping `"Calendar"` navigates to `CheckInCalendarRoute`; tapping a date selects it and pops back to `CheckInRoute`).
   - **Pros:** Uses Navigation Compose backstack natively (no manual `BackHandler` needed for sub-view switching) and keeps `CheckInScreen.kt` smaller and cleaner!
   - **Cons:** Slightly more `EndoLogRoutes.kt` / `EndoLogApp.kt` wiring than Option 1, though very clean modularly.

---

## 5. Target UX Architecture & Design Specification *(Recommended: Option 3 or Option 1 — confirm preferred option on approval)*
*(Note: Both Option 1 and Option 3 deliver the exact same clean user experience: Calendar and Log Details are never shown on the same screen, and Log Entry has an explicit Save button. Option 3 uses a real Navigation route for the Calendar screen so `CheckInScreen.kt` stays slim.)*

### A. Screen 1 — Check-In Log Details (`CheckInScreen.kt`)
1. **Top Header Card / Strip (No Calendar Grid Here):**
   - Status pill (`Not started` / `Partial` / `Saved` / `All activity saved`) + Overflow menu (`+ Life event`).
   - Selected date (`Mon 2 Dec 2026`) + progress (`Quick Log X/4 · Optional details Y/6`) + `EndoLogPainBar`.
   - Prominent **"Calendar / Change Date"** button (`checkin_open_calendar_button`, `48.dp` min height) to switch to the separate Calendar screen; if viewing a past date, show the highlighted past-date banner + `"Today"` quick jump button.
2. **Focused Symptom Content:**
   - Focus Filter Bar (`All`, `Quick Log`, `More Details`, `Notes & Voice`) + Quick Actions (`Same as yesterday`, `Bad day`) + Tier 1A + Tier 1B + Tier 2.
3. **Explicit Save Section & Sticky/Footer Confirmation (`checkin_save_bar`):**
   - Primary CTA button: **`Save Check-In`** (`checkin_save_button`, `EndoLogPrimaryButton`, `48.dp+` height).
   - Pressing `Save Check-In`:
     - Immediately cancels any debounce timers and flushes `freeTextNote`, `customAnswers`, `rotatingPrompt`, and current `CheckIn` fields via `saveCheckInExplicitly()`.
     - Updates a visible confirmation card/banner (`checkin_save_confirmation_banner`):
       - Icon badge (`Icons.Outlined.CheckCircle`) + `"All activity saved for <Date> at <HH:mm>"` (or `"Saved as partial entry — you can add more anytime"` if some Quick Log fields are still blank, while confirming every entered item is stored).
     - Offers optional quick follow-up action (`"Back to Home"` secondary button).
   - Dirty indicator (subtle): If the user edits any field *after* clicking Save, status updates cleanly to `"Unsaved edits — tap Save Check-In"` / `"Auto-saving..."` -> `"All activity saved"` once flushed/saved.

### B. Screen 2 — Check-In Calendar (`CheckInCalendarScreen.kt` / Calendar Mode)
1. **Focused Calendar Header:**
   - Title (`"Check-In Calendar"`), back button (`"Back to <Selected Date>"`), and `"Today"` shortcut button.
2. **Interactive Monthly Calendar (`CheckInCalendarCard`):**
   - Month switcher (`<` / `>`), Mon–Sun grid with clear markers (`Saved`, `Partial`, `Flare / Bad Day`), disabled future dates.
3. **Selected Date Preview Card:**
   - Shows summary of the tapped date (pain, good day, bleeding, notes preview, or `"No check-in logged for this date yet"`).
   - Primary action button: **`Log / Edit <Date>`** (`checkin_calendar_open_log_button`) — or tapping a date selects it and transitions to Log Details for that date.

---

## 6. Implementation Plan *(Pending User Approval — Do Not Edit App Files Yet)*
1. **ViewModel Explicit Save & Flushed State (`CheckInViewModel.kt`):**
   - Add `lastSavedTimestampLabel: String?`, `hasPendingUnsavedEdits: Boolean`, and `explicitSaveBannerMessage: String?` to `CheckInUiState`.
   - Implement `saveCheckInExplicitly()`: cancel free-text/custom-answer debounce jobs, flush all pending drafts under `checkInMutationMutex`, run `saveCheckInAndEvaluateRedFlagsUseCase`, record save timestamp (`HH:mm`), and emit confirmation banner `"All activity saved for <date> at <time>."`.
   - If using in-screen mode (Option 1), add `CheckInViewMode` (`LOG_ENTRY` / `CALENDAR`) or use `CheckInCalendarRoute` (Option 3) in `EndoLogRoutes.kt` + `EndoLogApp.kt`.
2. **Separate Calendar UI & Log Entry Footer (`CheckInScreen.kt`, `CheckInCalendarScreen.kt`, `CheckInCalendarCard.kt`):**
   - Remove `CheckInCalendarCard` from the Log Details scroll so Calendar and Details are strictly separated.
   - Add `"Calendar"` action pill/button in Check-In header (`checkin_open_calendar_button`) + `BackHandler` (if Option 1) or Navigation route (if Option 3).
   - Add explicit `Save Check-In` primary button (`checkin_save_button`) + `checkin_save_confirmation_banner` in `CheckInScreen.kt`.
   - Clean up unused `isCheckInWindowVisible` collapse clutter if superseded by separate screens/modes (keeping `checkin_window_badge` & `checkin_window_past_banner` intact for accessibility/tests).
3. **Strings & UX Criteria Compliance (`strings.xml`, `UX/UI_UX_CRITERIA.md`):**
   - Move all new labels/confirmations to `strings.xml` with zero-guilt language.
   - Verify Warm Paper Light + Low-Glare Flare Mode Dark (`#121212`, zero `#FFFFFF`), `48.dp` targets, `1.3f` font scale, and `LocalReducedMotion`.
4. **Unit & Robolectric Verification:**
   - Add `CheckInViewModelTest` coverage for `saveCheckInExplicitly()` flushing pending free-text + custom answers and updating `explicitSaveBannerMessage`.
   - Update `M2CheckInAndFlareRobolectricTest` & `M4LongitudinalModulesRobolectricTest` to open the separated Calendar view when picking a past date, and add new Robolectric assertions for Calendar <-> Details separation and clicking `checkin_save_button` -> `"All activity saved"`.
   - Run `compile_applet` and `gradle :app:testDebugUnitTest :core:domain:test`.

---

## 7. Approval Gate
- [x] **User Approved Option 3 (`start with option 3`) before application files were modified.**

---

## 8. Resolution & Verification
- **Implemented Changes:**
  - `EndoLogRoutes.kt` & `EndoLogApp.kt`: Added `@Serializable data object CheckInCalendarRoute` sharing the `CheckInRoute` `CheckInViewModel` backstack entry so `selectedDate`, `visibleMonth`, and draft flushing stay in sync across screens.
  - `CheckInCalendarScreen.kt`: Created dedicated Calendar screen with intro hero header, `CheckInCalendarCard`, selected-date summary card (`checkin_calendar_selected_summary_card`), `Open Check-In for <Date>` (`checkin_calendar_open_log_button`), and `Back to Check-In`. Tapping any valid date or `Today` selects it and returns straight to `CheckInRoute`.
  - `CheckInScreen.kt` & `strings.xml`: Removed `CheckInCalendarCard` from the Log Details scroll, added a `Calendar` button (`checkin_open_calendar_button`) beside `checkin_window_badge`, and added a dedicated `Confirm & Save` footer card (`checkin_save_card`, `checkin_save_button`) with `checkin_save_confirmation_banner` and header save-status indicator.
  - `CheckInViewModel.kt`: Added `saveCheckInExplicitly()`, `explicitSaveBannerMessage`, `lastExplicitSaveTimeLabel`, and `hasUnsavedChangesSinceExplicitSave` to flush debounced notes/custom answers immediately under `checkInMutationMutex` and display `"All activity saved for <Date> at <HH:mm>"`.
- **Verification Results:**
  - `compile_applet` succeeded.
  - `gradle :app:testDebugUnitTest :core:domain:test` passed (`CheckInViewModelTest.saveCheckInExplicitly_flushesPendingDraftsAndEmitsAllActivitySavedBanner`, `M2CheckInAndFlareRobolectricTest.calendarDateSelection_defaultsToToday_opensClickedDateWindow_andSavesPerDate`, `M4LongitudinalModulesRobolectricTest.issue003_backDateCreateAndUpdate_acrossCheckInTimelineAndModules`, and all remaining unit/Robolectric tests passed).
