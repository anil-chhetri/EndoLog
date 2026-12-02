# UIUX-XXX — <Specific Screen / Flow Title>

- **Priority:** P0 / P1 / P2
- **Status:** Draft / Planned — Awaiting Approval / Approved / In Progress / Resolved & Verified
- **Target Screen / Route:** `<ScreenName.kt>` (`<RouteName>`)
- **Primary ViewModel(s):** `<ViewModelName.kt>`
- **Impacted Files (Scoped):**
  - `<Exact path from UX/CONTEXT_MAP.md>`
- **Owner:** `<name>`

---

## 1. Pre-Flight Checklist (Mandatory Before Planning or Editing)
- [ ] Read `UX/CONTEXT_MAP.md` to locate the exact screen, ViewModel, shared components, and Robolectric tests.
- [ ] Read `UX/UI_UX_CRITERIA.md` to verify progressive disclosure, Warm Paper + Flare Mode dark theme, `48.dp` touch targets, `1.3f` font scale, reduced-motion, and `testTag` rules.
- [ ] Confirmed zero impact on offline-only / SQLCipher / zero-guilt / red-flag safety invariants.

---

## 2. Problem Statement & Current UX Friction
Describe **specifically** what feels overloaded, confusing, or incomplete on this exact screen:
- **Screen / Layout Friction:** (e.g., two distinct tasks stacked in one scroll; visual clutter; unclear hierarchy)
- **Action / Feedback Gap:** (e.g., missing explicit Save action; unclear confirmation that changes were persisted)
- **Current Behavior in Code:** Cite current components, state flags, or persistence behavior (auto-save vs explicit save).

---

## 3. Scope Guardrails (What Must NOT Change)
- **Preserved Features & Clinical Rules:**
- **Preserved `testTag`s & Strings:**
- **Out of Scope (Other Screens Left Untouched):**

---

## 4. Options Considered
1. **Option 1 — `<Recommended Approach>`**
   - Pros:
   - Cons / Test Impact:
2. **Option 2 — `<Alternative Approach>`**
   - Pros:
   - Cons / Test Impact:

---

## 5. Target UX Architecture & Design Specification
### A. Screen Structure / Separation
- Describe the exact layout or view-mode split (`Mode A` vs `Mode B`, or `Route A` -> `Route B`), default initial state, and back navigation (`BackHandler` or Navigation Compose backstack).
### B. Explicit Controls, Feedback & Save State
- Describe primary/secondary buttons, confirmation banners/pills, loading/saved states, and exact copy (using `strings.xml`, zero-guilt tone).
### C. New or Updated `testTag`s & Accessibility
- List new `snake_case` `testTag`s, semantics (`Role`, `stateDescription`, `contentDescription`), `48.dp` targets, Flare Mode color tokens, and `LocalReducedMotion` compliance.

---

## 6. Implementation Plan (Write Before Editing Application Code)
1. **Routes / State & ViewModel (`...ViewModel.kt`, `EndoLogRoutes.kt`):**
   - ...
2. **UI Components & Screen Layout (`...Screen.kt`, `...Components.kt`, `strings.xml`):**
   - ...
3. **Criteria Compliance Check (`UX/UI_UX_CRITERIA.md`):**
   - Check Warm Paper + Flare Mode, `48.dp` targets, `1.3f` font scale, zero hardcoded hex, `BackHandler` / Navigation backstack.
4. **Tests & Verification (`app/src/test/...`):**
   - Update/add unit and Robolectric UI tests covering the new layout, mode transitions, explicit save confirmation, and accessibility.
   - Run `compile_applet` and `gradle :app:testDebugUnitTest :core:domain:test`.

---

## 7. Approval Gate
- [ ] **User approved Option & Implementation Plan before application files are modified.**

---

## 8. Resolution & Verification *(Fill After Implementation)*
- **Implemented Changes:**
- **Verification Results:**
