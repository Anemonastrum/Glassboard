# Glassboard Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver HeliBoard fork Glassboard with iOS-inspired glass styling and verified debug/release APK builds in GitHub Actions.

**Architecture:** Preserve upstream input engine, source namespace, JNI, layouts, and accessibility. Add Glass style through existing Colors/drawable selection; public Android window blur with opaque fallback. Fork upstream history, keep implementation changes scoped.

**Tech Stack:** Existing Kotlin/Java/C++, Android Canvas/drawables, Gradle wrapper, Robolectric/JUnit, GitHub REST and Actions. No new application dependencies.

**Spec:** `docs/superpowers/specs/2026-12-13-glassboard-design.md` (approved).

## Global Constraints
- No local Gradle/native compilation or Android tests: all execute in GitHub Actions.
- User explicitly canceled Rust rewrite.
- Application ID `io.github.anemonastrum.glassboard`, versionName `0.1.0`, label Glassboard, APK prefix Glassboard; keep source namespace `helium314.keyboard.latin`.
- Preserve GPL-3.0 and upstream copyright/attribution. No Apple proprietary assets/fonts.
- No internet permission, screen capture, private APIs, continuous animations, or speculative input-engine changes.
- PAT from `/home/hermes/vault/pat.txt` remains control-plane only; never in source, logs, or Actions secrets.
- Release unsigned unless all four documented signing secrets exist. Partial signing configuration fails.
- Use native `main` for this new fork; do not force-push or overwrite unrelated repositories.

## Review Focus
- Installing beside HeliBoard and debug beside release must not collide on content-provider authorities (Task 1).
- Blur disabled at runtime or unsupported must restore opaque panel and leave letters sharp (Task 3).
- Switching Glass to legacy style/custom background must remove glass effects/listeners (Tasks 2–3).
- Key press, popup, action, emoji and narrow layouts must retain state/spacing/contrast (Task 2).
- Partial signing configuration and pull requests without secrets must not silently produce mislabeled signed APKs (Task 1).

---

### Task 1: Fork identity and executable CI baseline

**Files:** Modify `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, visible branding resources under `app/src/main/res/values*/`, relevant debug resource overlays, `.github/workflows/build-debug-apk.yml`, `.github/workflows/build-test-auto.yml`, `README.md`. Create `.github/workflows/glassboard.yml`, original `app/src/main/res/drawable/ic_glassboard.xml`, `app/src/test/java/helium314/keyboard/GlassboardIdentityTest.kt`.

**Interfaces:** Produces fork `Anemonastrum/Glassboard`, unique variant-aware provider authorities derived from applicationId, two CI artifacts labeled debug and unsigned-release (or signed-release with secrets). Existing namespace/JNI retained.

- [ ] Check fork-name collision and existing fork in network via authenticated REST; create genuine fork with requested name only when no conflicting repo exists. Verify fork parent and push permission. Point origin at fork and upstream at HeliBorg/HeliBoard.
- [ ] Add identity tests: BuildConfig.APPLICATION_ID uses Glassboard prefix; resolved clipboard and gesture-data provider authority strings equal `${BuildConfig.APPLICATION_ID}.clipprovider` and `${BuildConfig.APPLICATION_ID}.provider`; label contains Glassboard. Preserve tests in repository.
- [ ] Add Actions workflow for push/main, PR, manual dispatch; Java/toolchain from upstream requirements, SDK 37 and NDK `28.0.13004108`, existing Gradle wrapper. Read-only contents permissions, concurrency, timeouts, artifact upload with `if-no-files-found: error`, failure reports. Disable redundant old build workflows after replacement.
- [ ] Run CI identity-test checkpoint against pre-branding source; require expected identity assertion failure, not infrastructure failure. Fix toolchain setup independently if needed. Do not run Gradle locally.
- [ ] Change applicationId, versionName/versionCode (initial Glassboard code 1), variant labels, original icon and APK names; preserve source namespace. Audit manifest-relative component resolution under AGP and ensure services still resolve to existing classes. Replace user-visible HeliBoard text in resources, not provenance URLs/license text. Use generated `resValue` provider authorities and remove conflicting base/debug string definitions.
- [ ] Configure optional environment-backed release signing using four spec secret names, with explicit incomplete-configuration failure. Workflow builds `assembleDebug assembleRelease`; test job runs `testRunTestsUnitTest lintRunTests`. PR runs have no release secrets; build unsigned release. Debug/release uploads separated, explicitly labeled, checksums attached. Document signing setup and unsigned APK installability in README.
- [ ] CI asserts packaged app IDs, resolved component class names, distinct authorities, and debug APK signature; release signature verified when configured. Inspect actual artifact paths rather than assume upstream filename behavior.
- [ ] Scan staged source for exact PAT and added credential patterns without printing values; commit scoped identity/CI/docs. Verify remote ref and Actions results. Retain run links and expected RED assertion output.

### Task 2: Default Glass style and iOS-inspired keys

**Files:** Modify `app/src/main/java/helium314/keyboard/keyboard/KeyboardTheme.kt`, `app/src/main/java/helium314/keyboard/latin/settings/Defaults.kt`, `app/src/main/java/helium314/keyboard/latin/common/Colors.kt`, `app/src/main/res/values/donottranslate.xml`. Create `app/src/main/java/helium314/keyboard/latin/common/GlassColors.kt`, `app/src/test/java/helium314/keyboard/GlassColorsTest.kt`. Reuse existing bordered Material geometry; no layout/hit-target rewrite.

**Interfaces:** Add `KeyboardTheme.STYLE_GLASS = "Glass"`; include in STYLES. `GlassColors(context: Context, isNight: Boolean) : Colors` delegates ordinary color roles to existing DefaultColors and overrides key drawable/material/background paths. Glass style uses existing bordered Material theme ID; legacy styles unchanged. Defaults select Glass and key borders.

- [ ] Add Robolectric tests for default Glass style, day/night backgrounds, high label contrast, action-key role, normal/functional/space/popup drawables, pressed state round trip, zero/compact bounds drawing, and legacy style selection. Test intended fallback behavior before implementation.
- [ ] Push tests and run targeted `testRunTestsUnitTest --tests '*GlassColorsTest*'` through Actions; confirm missing-symbol/default assertion failures expected from new behavior.
- [ ] Implement Glass palette: day deck `#D1D5DB`, keys `#FAFBFC`, functional `#ADB5C0`, labels `#111318`, action `#007AFF`; night deck `#202126`, keys `#62636A`, functional `#3E4047`, labels `#FFFFFF`, action `#0A84FF`. Choose secondary-label values with readable contrast. Keep opaque fallback deck.
- [ ] Create reusable native drawable instances per key role when view initializes; rounded rectangles with restrained gradient, thin highlight, bottom shadow and pressed material. Convert dp once and cache Paint/Rect geometry; no new allocation or shader rebuild in steady-state per-key drawing. Preserve drawable padding/state/bounds contract used by KeyboardView, including narrow/zero bounds and popup selections. No new animation dependency.
- [ ] Integrate style resolution and localized-style fallback string `style_name_Glass`; ensure icon style defaults use valid existing icon family instead of looking up nonexistent Glass icon assets. Preserve legacy themes and custom-background behavior: custom images use existing background path and disable live blur.
- [ ] Run targeted tests then full CI tests/lint/build for exact commit. Review key/background code for idle invalidation and input changes; commit scoped style implementation after passing checks.

### Task 3: Supported backdrop blur, fallback lifecycle and delivery

**Files:** Create `app/src/main/java/helium314/keyboard/latin/utils/GlassBlurController.kt`, `app/src/test/java/helium314/keyboard/GlassBlurControllerTest.kt`. Modify `app/src/main/java/helium314/keyboard/latin/LatinIME.java`, `app/src/main/java/helium314/keyboard/latin/InputView.java`, GlassColors background hook as needed, `README.md`.

**Interfaces:** `GlassBlurController` owns public API 31+ window blur listener, with `attach(window: Window, panel: View, isNight: Boolean)` and `detach()`; Java-callable entry points. `shouldBlur(sdk: Int, enabled: Boolean, glass: Boolean, customBackground: Boolean, floating: Boolean, fullscreen: Boolean): Boolean` pins eligibility as sdk >= 31 and enabled and glass and no custom background/floating/fullscreen. Older Android path never links/executes API31 listener code. Caller preserves panel background and window state for restoration.

- [ ] Add tests for eligibility matrix (SDK30/31, enabled/disabled, non-glass, custom image, floating, fullscreen), opaque fallback, repeated attach/detach and enabled-to-disabled transition. Use Robolectric/mock WindowManager only where supported; otherwise factor decision policy test from public API lifecycle check.
- [ ] Push tests and verify targeted RED in Actions. Implement no private API fallbacks.
- [ ] Attach after keyboard input panel layout using LatinIME window and InputView main_keyboard_frame. For eligible windows use public `Window.setBackgroundBlurRadius` with rounded window background and translucent deck; radius 24dp converted once. Query `WindowManager.isCrossWindowBlurEnabled`, register runtime listener, dispatch view updates on UI thread. Restrict transparent blur drawable to keyboard bounds: never blur/decorate full-screen extract or unused IME area. If IME/window cannot expose bounded backdrop, keep opaque fallback and document limitation instead of faking live blur.
- [ ] Runtime disable/style change/detach must clear radius and restore opaque panel/window background; remove listener before replacement and on service destruction. Test detach idempotence. Keep Android<31 fallback safe. Never apply RenderEffect blur to keyboard contents or capture another app.
- [ ] Run CI tests/lint and debug/release builds; fix only demonstrated blockers. Fresh reviewer examines full implementation diff including integration/signing/security and findings resolved before final delivery.
- [ ] Verify remote commit SHA, successful exact-SHA runs, nonempty debug/release artifacts and checksums. README states what is implemented versus device-unverified: exact iOS blur fidelity, TalkBack, typing/rotation/theme changes, and frame pacing need physical device checks.
- [ ] Commit/push final scoped fixes and report repository URL, successful run URLs, artifact signing state, and remaining device validation. No performance claims beyond inspected code or measured evidence.

## Self-review
Spec requirements map to Tasks 1 (identity/license/CI), 2 (glass UI and bounded rendering work), 3 (blur lifecycle/device limits). Five Review Focus conditions have explicit checks. No Rust, no new application dependencies, no local builds. Test RED/GREEN checkpoints execute remotely; compile errors caused by newly specified symbols are valid RED, setup failures are not. Exact implementation choices not constrained above remain builder discretion.
