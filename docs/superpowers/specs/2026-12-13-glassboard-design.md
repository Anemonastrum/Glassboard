# Glassboard design

## Intent and goals
Fork HeliBorg/HeliBoard into Anemonastrum/Glassboard: an offline Android keyboard with iOS-inspired styling and liquid-glass material. Preserve HeliBoard typing, language/layout support, suggestions, accessibility, clipboard, and configuration. User canceled Rust rewrite. Preserve Kotlin/Java/C++ engine.

## Constraints
- Compile, lint, and run automated Android tests only in GitHub Actions. No local Gradle or native builds.
- Preserve GPL-3.0 and upstream copyright/attribution. Do not copy Apple proprietary assets or fonts.
- Authenticate GitHub operations from /home/hermes/vault/pat.txt; never commit or pass PAT to build jobs.
- Separate application ID allows installation beside HeliBoard; keep existing source namespace to avoid broad churn.
- No internet permission, screenshot capture, accessibility scraping, or private Android API for backdrop effects.

## Approaches
1. Native Android styling on existing renderer (selected): iOS-inspired colors and key shapes, native drawable caching, platform backdrop blur when available. Lowest regression risk; real blur depends on OS/device/window compositor support.
2. Rust-first rewrite (explicitly canceled): high migration cost; no evidence it improves rendering.

## Visual design
Approved refinement: target normal iOS 27 keyboard, not the extra-transparent visual-bug appearance. New default Glass style uses softly rounded rectangular keys (not pills), compact gaps, light gray frosted deck and near-white keys in light mode; charcoal deck and soft gray keys in dark mode. Use regular-weight available Android sans-serif, no bundled Apple fonts. Match suggestion-strip treatment, key previews and press feedback while preserving typing engine, languages, gestures, accessibility and existing hit targets. Retain legacy themes and user customization. No unrelated settings-screen redesign.

Reference normal screenshot: https://i.redd.it/apwx8ngzzwqh1.jpeg (community screenshot, not Apple specification). Transparency-bug screenshot explicitly rejected: https://i.redd.it/jx0xt4yshidh1.jpeg. Exact radii, spacing and palette values are builder approximations, not measured Apple tokens. Proposed implementation values: 6dp key corner radius, 3dp horizontal/4dp vertical visual insets clamped to compact bounds, dark deck #1F1F1F and keys #434343, light deck #D1D3D9 and keys #FFFFFF; functional keys #343436 / #ADB3BE, text #FFFFFF / #111111, action #0A84FF / #007AFF. Maintain readable text and existing touch rectangles even when drawable insets differ.

Keep all letters/icons sharp. Blur background only, never keyboard contents. Use public Android 12+ cross-window background blur if IME window supports it and system reports blur enabled; otherwise render opaque frosted fallback with matching palette. Observe runtime enable/disable changes and detach listeners on teardown. Opaque fallback required for battery-saving/unsupported devices and older Android versions. Document compositor limitation: identical iOS backdrop sampling cannot be promised on Android.

## Smoothness
Use existing hardware-accelerated Canvas and invalidation paths. Cache drawables/paint/geometry outside per-key draw loops. No continuous idle animation, per-frame blur bitmap processing, global forced refresh-rate settings, or speculative input-engine changes. Existing press feedback gets glass-specific visual state. Honor platform animation settings if new animations are introduced. Do not claim measurable speed gains without device frame measurements.

## Branding and compatibility
Builder chooses application ID `io.github.anemonastrum.glassboard`, label Glassboard (debug label distinct), original glass-key icon, APK file prefix Glassboard, initial version `0.1.0`. Keep namespace and JNI symbol paths intact. Replace visible app branding throughout localized resources without mass renaming source identifiers; preserve upstream provenance in README and licenses. Fork main unless current upstream toolchain cannot compile on GitHub runners; repair smallest verified build blocker rather than silently downgrade base.

## CI and signing
GitHub Actions builds debug and optimized release on push, pull request, and manual dispatch. Use existing Gradle wrapper, Java/toolchain required by upstream, Android SDK/NDK packages pinned by project, minimal read-only token permissions, timeouts and artifact upload with missing-file errors. Run unit tests and lint in CI. Build both variants and retain reports on failure.

Debug APK uses Android debug signing. Until owner provides production signing secrets, release artifact is explicitly unsigned; no ephemeral key presented as production-ready release. Optional signing secrets (`GLASSBOARD_KEYSTORE_BASE64`, `GLASSBOARD_STORE_PASSWORD`, `GLASSBOARD_KEY_ALIAS`, `GLASSBOARD_KEY_PASSWORD`) enable signed release; partial configuration fails clearly. Never print signing values. README explains artifact installability and signing setup.

## Verification and delivery
Add focused tests for glass drawables/default selection and blur fallback where feasible using installed test dependencies. CI must compile both APK variants and pass relevant tests/lint before completion claims. Verify remote commit SHA, workflow conclusions and artifact listing. Report exact repository/run links, unsigned-release limit, and physical-device validation still needed (typing, theme contrast, TalkBack, frame pacing, live blur on target ROM).

## Non-goals and anti-goals
No Rust, new prediction engine, telemetry, cloud feature, Apple asset reuse, claim of universal live blur, or claim of measured smoothness without evidence. No loss of typing functionality for cosmetic changes. No local app builds.

## Builder discretion
Exact dimensions/colors, implementation integration points, original icon geometry, focused test cases, and workflow factoring. Keep modifications scoped to branding, glass style, supported blur lifecycle, and CI; no unrelated refactors.
