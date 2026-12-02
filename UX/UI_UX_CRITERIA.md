# EndoLog Modern UI & UX Criteria

All UI and UX changes across **EndoLog** must satisfy these standards so screens stay calm, modern, scannable, accessible on high-pain days, and regression-free.

---

## 1. Visual Hierarchy & Anti-Clutter (Progressive Disclosure)
1. **One Focus Per Viewport**: Never dump every section in equal visual weight onto one long scroll without structure.
   - Use **`EndoLogFilterBar`** (`All` + focused category pills) on dense multi-section screens (`CheckInScreen`, `InsightsScreen`, `ExportPrepScreen`, `HelpScreen`) so users can focus on one logical group at a time.
   - **Test-Safe Default**: Always default focus filters to `All` on initial screen composition so existing and automated scroll-based tests can immediately find every section without extra taps.
2. **Hero Anchors & Scannable Strips**:
   - Lead top-level dashboards (`Home`, `Onboarding`, `Lock`, `Help`) with a single `EndoLogCard(isHero = true)` tinted with `heroContainer` / `heroBorder`.
   - Use compact metric strips (e.g., `InsightsSnapshotStrip` 3-column summary, Check-In `Quick Log X/4 · Optional details Y/6` progress label + `EndoLogPainBar`) so users grasp state in under 2 seconds.
3. **Group Related Secondary Actions**:
   - Pair equal-priority secondary buttons in a balanced 2-column `Row` (`Modifier.weight(1f)`) instead of stacking 3+ full-width buttons vertically.
   - Demote low-frequency passive notices (like privacy/build footers) to quiet bodySmall caption text outside bordered cards.
4. **Accordion Disclosure**:
   - Keep optional Tier 1B symptom cards and long Help Q&A groups inside `EndoLogExpandableCard` with an `EndoLogIconBadge` and a live 1-line summary of selected values when collapsed.

---

## 2. Typography, Color & Surface Craft
1. **Typeface Pairing (`Type.kt`)**:
   - **Headlines & Titles**: `OutfitFontFamily` (`R.font.outfit`) — clean, humanist geometric voice.
   - **Body & Controls**: `PlusJakartaSansFontFamily` (`R.font.plus_jakarta_sans`) — crisp legibility at small and scaled sizes.
   - **Numeric Data**: Always use `TabularNumberStyle` (`fontFeatureSettings = "tnum"`) for pain scores, dates, counts, and metrics to prevent horizontal jitter.
2. **Strict Theme Token Usage (Zero Hardcoded Hex in Composables)**:
   - Use `MaterialTheme.colorScheme` and `LocalEndoLogColors.current`.
   - **Warm Paper Light**: `#F7F5F0` canvas, `#FFFFFF` elevated cards (`tonalElevation = 1.dp` / `2.dp` for hero), `#0F5C58` sage/teal primary, `#A65E1E` amber caution/secondary.
   - **Low-Glare Flare Mode Dark**: Strictly **zero `#FFFFFF`** surfaces or text (`#121212` canvas, `#1C1C1B` card surface, `#EEEBE5` primary ink, `0.dp` card tonal elevation to prevent harsh gray wash).
3. **Visual Feedback**:
   - Pair `EndoLogIconBadge` (`38.dp` rounded container) with section headings (`EndoLogSectionHeader`) for fast visual scanning.
   - Pair numeric `0–10` pain readouts with `EndoLogPainBar` color-coded via theme tokens (`primary` 0–3, `caution` 4–6, `error` 7–10).

---

## 3. Clinical Safety, Zero-Guilt Tone & Motion
1. **Zero-Guilt Copy**:
   - Never display missed-day counts, broken streaks, or guilt framing ("You missed X days").
   - Use neutral phrasing (`"Last logged: 2 days ago"`, `"Partial — tap to finish"`, `"Strictly optional"`).
2. **Non-Diagnostic Guardrails**:
   - Insights describe patterns only — never diagnose or claim causation (`"co-occurrence only, never causation"`, `"Trends to discuss"`).
   - Red-flag urgent symptom checks save the user's check-in **first**, never block saving, and only use `ACTION_DIAL` (never auto-call `ACTION_CALL`).
3. **Reduced-Motion Awareness**:
   - Every expand/collapse or transition animation must check `LocalReducedMotion.current` and skip spring/tween animations when reduced motion is enabled.
4. **Opt-In Flare Mode**:
   - Pain >= 7 may surface `EndoLogFlareSuggestionBanner`, but never auto-switches theme behind the user's back.

---

## 4. Touch Targets, Accessibility & Adaptive Layouts
1. **48dp Minimum Touch Targets**:
   - All interactive chips, filter pills, toggles, buttons, accordion headers, and calendar cells MUST include `.defaultMinSize(minHeight = 48.dp)` and `.minimumInteractiveComponentSize()`.
2. **Font Scaling Resilience (`1.3f`+)**:
   - No fixed-height containers around wrapping text; prefer `defaultMinSize(minHeight = ...)` and `FlowRow` for chip groups.
   - Use `sp` for all text sizes and `dp` for spacing.
3. **Screen Reader Semantics**:
   - Provide non-null `contentDescription` on all standalone `Icon` / `IconButton` controls (`null` only on decorative icons paired inside a labeled container).
   - Merge multi-line status pills/tiles with `.semantics(mergeDescendants = true) {}` and expose `Role.Tab`, `Role.Checkbox`, `Role.RadioButton`, and `stateDescription` where appropriate.
4. **Adaptive Width (`WindowWidthSizeClass`)**:
   - Wrap screen bodies in `AdaptiveScreenContainer` (`widthIn(max = 640.dp)`, centered).
   - Switch `NavigationBar` (`Compact`) to `NavigationRail` (`Medium`/`Expanded`) in `EndoLogApp`.

---

## 5. Compose `testTag` & Verification Standards
1. **Stable `testTag` Contract**:
   - Every primary button, filter option, switch, input, expandable header, and screen `LazyColumn` MUST declare a `snake_case` `Modifier.testTag("<screen>_<element>")`.
   - Never rename or remove existing `testTag`s or test-asserted strings (`"Today"`, `"Overall Pain"`, `"Flare Mode: On"`, `"Privacy & Safety Architecture"`, `"5 Redaction Categories"`, `"App version: ..."`).
2. **Required Verification Gate Before Finishing UI Work**:
   - Compile with `compile_applet`.
   - Run `gradle :app:testDebugUnitTest` and confirm all `M0`–`M6` Robolectric suites (including `1.3f` font-scale and landscape `w840dp` tests) pass without regression.
