# Normal iOS 27 Keyboard Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add normal iOS 27-inspired keyboard material, typography and feedback to Glassboard without changing typing behavior.

**Architecture:** Preserve HeliBoard Canvas renderer and input engine. Add selectable/default Glass Colors implementation with native stateful rounded drawables; reuse bordered Material theme geometry and existing popup/suggestion hooks. Use public Android window blur only where its backdrop can be bounded safely to keyboard panel, otherwise retain opaque fallback.

**Tech Stack:** Existing Kotlin/Java, Android Canvas/drawables/window APIs, Robolectric/JUnit, GitHub Actions. No new dependencies.

**Spec:** `docs/superpowers/specs/2026-12-13-glassboard-design.md` (normal-style refinement approved).

## Global Constraints
- Compile, lint, and run automated Android tests only in GitHub Actions. No local Gradle or native builds.
- Preserve existing application identity, GPL-3.0/upstream attribution, typing engine, languages, gestures, accessibility and user customization.
- Do not copy Apple proprietary assets or fonts. Available Android sans-serif only.
- No internet permission, screenshot capture, accessibility scraping, private Android API, RenderEffect on keyboard contents or continuous animation.
- Keep existing `main` workflow; preserve pre-existing untracked GlassColorsTest.kt and GlassBlurControllerTest.kt, extending them rather than replacing their checks.
- Existing fork identity/CI task is complete; do not redo branding or signing.
- Exact shape/palette values below are builder approximations, not Apple specifications; extra-transparent bug styling excluded.

## Review Focus
- SDK 21–30 and disabled compositor blur must remain opaque and readable (Task 3).
- Switching legacy styles/custom images/floating/fullscreen must not leave glass backgrounds or listeners behind (Tasks 1, 3).
- Zero/narrow key bounds, popups, emoji and long labels must retain layout/touch behavior (Tasks 1, 2).
- Dark/light normal/pressed/action states must remain readable (Tasks 1, 2).
- Keyboard hide/recreate/rotation and runtime blur disable must restore original window state without listener leaks (Task 3).

---

### Task 1: Normal-style Glass material and selection

**Files:** Create `app/src/main/java/helium314/keyboard/latin/common/GlassColors.kt`; modify `app/src/main/java/helium314/keyboard/keyboard/KeyboardTheme.kt`, `app/src/main/java/helium314/keyboard/latin/settings/Defaults.kt`, `app/src/main/res/values/donottranslate.xml`; extend existing untracked `app/src/test/java/helium314/keyboard/GlassColorsTest.kt`.

**Interfaces:** Produce `KeyboardTheme.STYLE_GLASS = "Glass"`, selectable in STYLES and resolved to existing bordered Material theme ID. Produce `GlassColors(context: Context, isNight: Boolean) : Colors`, delegating unrelated roles to existing DefaultColors; override key/background/suggestion/preview material hooks. Default icon family for Glass resolves to existing Rounded. Custom background images retain existing image path and disable live blur.

- [ ] Extend GlassColorsTest with exact day/night palette assertions, style registration/default, legacy/custom-image selection, normal/functional/space/action/popup roles, label contrast >=4.5, state round trip, and bounds 0x0/1x1/80x100. Preserve existing assertions.
- [ ] Commit only test checkpoint, push and run Glassboard Actions; expected RED is missing GlassColors symbol or intended assertion, not infrastructure failure. Save exact SHA/run URL. No local Android tests.
- [ ] Implement cached native rounded stateful key drawables: radius 6dp, visual insets 3dp horizontal/4dp vertical clamped to bounds; do not change touch rectangles. Subtle bottom shadow/highlight, no shiny gradient or idle animation. Cache paints/geometry; avoid per-key steady-state allocations.
- [ ] Use day deck #D1D3D9, normal/space #FFFFFF, functional #ADB3BE, text #111111, action #007AFF; night deck #1F1F1F, normal/space #434343, functional #343436, text #FFFFFF, action #0A84FF. Select readable action text instead of assuming white passes. Pressed fill differs and restores. Main deck opaque until blur actually eligible; child backgrounds transparent only where parent provides deck.
- [ ] Integrate Glass style/default bordered keys, valid Rounded icon fallback and `style_name_Glass`; preserve legacy styles, border choices and custom image behavior. Do not silently discard saved theme/layout preferences.
- [ ] Run Actions targeted tests, then full tests/lint/build on implementation SHA; require nonzero discovered tests and preserve reports. Commit scoped material changes.

### Task 2: Typography, suggestions and preview consistency

**Files:** Modify `app/src/main/java/helium314/keyboard/keyboard/KeyboardView.java` only if Glass-specific regular typeface cannot be selected through existing attributes; use `app/src/main/java/helium314/keyboard/latin/common/GlassColors.kt` for existing suggestion and preview color hooks. Extend `GlassColorsTest.kt` and add focused assertions to existing renderer test fixture if needed.

**Interfaces:** Consume `GlassColors : Colors` marker; use existing TypefaceUtils/KeyDrawParams and suggestion/preview APIs. No new input handlers or layout format.

- [ ] Read full renderer, KeyVisualAttributes, TypefaceUtils, suggestion strip and preview paths before edits; identify current inherited font and spacing. Extend tests to assert Glass regular typeface while legacy/custom fonts remain unchanged, matching suggestion deck/labels/dividers, preview contrast and reset, and compact popup drawing. Test actual integration, not unused constants.
- [ ] Push tests and verify expected RED in Actions for new styling assertion; keep Task 1 tests passing.
- [ ] Set Glass default to regular available Android sans-serif only where user has not selected custom font. Keep label fit, baselines and accessibility sizes; no forced uppercase. Match existing suggestion strip and key-preview materials through Colors hooks, preserve suggestion count/selection and popup behavior. Adjust visual drawable spacing only, not language layouts or hit targets. Reuse existing press/release invalidation; no new animation framework.
- [ ] Verify Actions tests/lint/debug+release build; inspect rendered key/popup bitmap evidence from Robolectric in both modes if available, explicitly not device screenshots. Commit scoped typography/feedback changes.

### Task 3: Bounded native blur and delivery

**Files:** Create `app/src/main/java/helium314/keyboard/latin/utils/GlassBlurController.kt`; modify `app/src/main/java/helium314/keyboard/latin/InputView.java`, `app/src/main/java/helium314/keyboard/latin/LatinIME.java`, `GlassColors.kt`, `README.md`; extend pre-existing untracked `app/src/test/java/helium314/keyboard/GlassBlurControllerTest.kt`.

**Interfaces:** Produce Java-callable `GlassBlurController.attach(window: Window, panel: View, isNight: Boolean)` and `detach()`. Expose companion `shouldBlur(sdk: Int, enabled: Boolean, glass: Boolean, customBackground: Boolean, floating: Boolean, fullscreen: Boolean): Boolean`; eligibility requires SDK>=31, enabled, Glass, no image/floating/fullscreen. Preserve `isPanelBounded(windowWidth: Int, windowHeight: Int, x: Int, y: Int, width: Int, height: Int): Boolean` required by retained tests, and separately prove blur drawable/window outline actually matches panel; containment alone does not prove bounded blur.

- [ ] Extend retained tests for SDK30/31, disabled runtime flag, legacy style, custom image, floating/fullscreen, partial/out-of-range/zero panel bounds, attach/detach idempotence, restore original background/radius, and listener removal/replacement. Add actual enable-to-disable lifecycle test; detached untouched view alone is insufficient.
- [ ] Push tests and confirm expected RED in Actions.
- [ ] Implement API31-isolated public WindowManager cross-window listener and Window.setBackgroundBlurRadius path. Radius 24dp; expose only keyboard-bounded background outline. If public APIs cannot safely bound backdrop in IME window, retain opaque fallback and document that limit. Do not use BLUR_BEHIND across whole app, screen capture or private compositor APIs.
- [ ] Integrate after InputView main_keyboard_frame layout; re-evaluate on layout/style/input recreation. Restore old window background/radius and panel material before replacement, keyboard hide and service destruction; detach listener before clearing references. Runtime blur disable restores opaque deck immediately on UI thread. API<31 must never execute API31 code.
- [ ] Document normal-style approximation, available font, exact blur eligibility/fallback, unchanged typing behavior, and physical-device checks still pending. No universal blur or smoothness claims.
- [ ] Run full Glassboard Actions tests/lint/debug+release builds on final SHA. Verify report counts, exact remote SHA, successful jobs, nonempty debug/release/checksum artifacts and signing labels. Preserve RED/GREEN run URLs. Obtain fresh independent full-diff review; resolve demonstrated findings and rerun affected/full checks as appropriate.
- [ ] Commit/push scoped implementation and docs; deliver repository/run links and debug APK artifact, clearly label unsigned release and unverified physical typing/TalkBack/rotation/live-blur/frame pacing.

## Self-review
Approved scope covered by material (Task 1), typography/suggestion/preview behavior (Task 2), public bounded blur/fallback (Task 3). All five Review Focus items have explicit owning checks. Existing identity/CI not rebuilt. No new dependency, no proprietary font, no local Android build. Blur containment test explicitly separated from actual outline proof to avoid whole-window effects. Existing untracked tests preserved. Native inline execution recommended: three tightly coupled tasks share renderer/theme integration; one fresh final reviewer avoids repeated context cost.
