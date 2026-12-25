# Glasora Nightly (`1.1.0-nightly.1`) — `21ar/open-ui` Motion & Interaction Notes

> **Isolated from `main`:** Built on branch **`nightly/open-ui-motion`** with `applicationId = "com.liquidglass.widgets.nightly"`, `versionCode = 2`, `versionName = "1.1.0-nightly.1"`, and launcher label **`Glasora Nightly`** so it installs side-by-side next to your main `Glasora` build without overwriting preferences or widgets.
>
> **Feature parity:** Includes **100% of `main`'s 35 native Kotlin widgets**, P0/P1/P2/P3 features, Custom Card builder, Glasora Pro readiness, Play Store listing kit, and full Glasora rebranding — plus app-wide `21ar/open-ui` motion & interaction upgrades.

## 1. Two `21ar/open-ui` References Studied

| Reference | App / Tag | Guide | Media Studied |
| :--- | :--- | :--- | :--- |
| **`1649654424`** | **Pool** · *Widgets Size Swipe Interaction* (`Widget`, `Carousel`, `Spring Physics`) | [`guides/references/1649654424/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/references/1649654424/DESIGN.md) · [`guides/apps/pool-77862741/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/apps/pool-77862741/DESIGN.md) | Poster (`image-0.png`) + `video.mp4` (`2.87 s`, `2160×2160`) |
| **`1463945321`** | **Cosmos** · *Theme Switcher Interaction* (`Segmented Control`, `Theme`, `Fade`) | [`guides/references/1463945321/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/references/1463945321/DESIGN.md) · [`guides/apps/cosmos-b1cdcb55/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/apps/cosmos-b1cdcb55/DESIGN.md) | Poster (`image-0.png`) + `video.mp4` (`5.53 s`, `2160×2160`) |

## 2. Nightly-Wide Changes (QA3)

| Area | File | What Changed |
| :--- | :--- | :--- |
| **Header Badge** | [`GlassComponents.kt`](app/src/main/java/com/liquidglass/widgets/studio/components/GlassComponents.kt) | Mint-outlined **`NIGHTLY`** pill badge in `StudioHeader` on `.nightly` builds so Nightly is unmistakably distinguishable from `main` on every top-level screen. |
| **Shared Carousel Controls** | [`GlassComponents.kt`](app/src/main/java/com/liquidglass/widgets/studio/components/GlassComponents.kt) | Reusable `MotionCarouselControls` (`48dp` Prev/Next buttons + animated mint pill dots honoring reduced motion). |
| **Chips** | [`GlassComponents.kt`](app/src/main/java/com/liquidglass/widgets/studio/components/GlassComponents.kt) | `StudioChip` upgraded to `48dp` minimum touch height, `2dp` mint focus ring, `.focusable()`, and `MotionPolicy.colorCrossfadeSpec(reducedMotion)`. |
| **Sliding-Pill Segmented Control** | [`GlassComponents.kt`](app/src/main/java/com/liquidglass/widgets/studio/components/GlassComponents.kt) | Cosmos `1463945321` sliding mint pill indicator, `48dp` height, `2dp` focus ring, `Left`/`Right` arrow keys, and reduced-motion snap. |
| **Home Dashboard** | [`HomePreviewScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/HomePreviewScreen.kt) | Pool `1649654424` **swipeable 4-widget Featured Carousel** (`Current Weather`, `Digital Pill Clock`, `Battery Rings`, `Glasora Stack`) with fixed `176dp` stage height + `Explore →` opening the active featured widget + **Cosmos inline `System` / `Dark` / `Light` appearance switcher** inside the Active theme card. |
| **Glasora Studio** | [`GlassStudioScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/GlassStudioScreen.kt) | Pool `1649654424` **swipeable 8-material Hero Carousel** (`HorizontalPager`) synced bidirectionally with Material chips (`Adaptive`, `Clear`, `Frosted`, `Smoked`, `Crystal`, `Satin`, `Obsidian`, `Pearl`), `‹`/`›` controls, keyboard `Left`/`Right`, and preserved `Compare / Showing Before` toggle. |
| **Widget Detail** | [`WidgetDetailScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/WidgetDetailScreen.kt) | Pool `1649654424` swipeable multi-size carousel (`2×2` / `4×1` / `4×2` / `4×4`) with fixed `262dp` stage height and pinned bottom CTA. |
| **Widget Library** | [`WidgetLibraryScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/WidgetLibraryScreen.kt) | Dynamic `${WidgetRegistry.count}` subtitle (`35` widgets) + reduced-motion-aware `AnimatedContent` transition across category/favorites/search changes. |
| **Onboarding** | [`OnboardingScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/OnboardingScreen.kt) | Reduced-motion-aware step `AnimatedContent` + Cosmos sliding-pill `StudioSegmentedControl` in `AppearanceStep`. |
| **App Navigation** | [`MainActivity.kt`](app/src/main/java/com/liquidglass/widgets/studio/MainActivity.kt) | Route `AnimatedContent` honors `rememberReducedMotion()` + `uiPrefs.batterySaver` with instant `snap()`. |
| **Diagnostics** | [`SettingsScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/SettingsScreen.kt) | Redacted diagnostics report now displays `Build: <type> (channel=nightly|stable)`. |
| **CI Policy** | [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) | **`emulator-smoke` disabled by default** — runs ONLY on explicit manual `workflow_dispatch` with `run_emulator == true`. |

## 3. Interaction Anatomy (Trigger → Anchor → Settle)

- **Carousels (Pool `1649654424`):** Horizontal swipe, `48dp` `‹`/`›` buttons, pagination dot tap, or keyboard `Left`/`Right` arrow keys. Outer stage height stays fixed (zero layout jumping). Settles with `HorizontalPager` snap and critically-damped `Spring.DampingRatioNoBouncy` pill dots (`22dp × 8dp`); instant `scrollToPage()` / `snap()` under reduced motion.
- **Segmented Control (Cosmos `1463945321`):** Tap or `Left`/`Right` arrow keys while focused. Outer track and text alignment stay anchored; mint pill glides beneath labels via `MotionPolicy.dpSettleSpec()` (`DampingRatioNoBouncy`, stiffness `420f`) with `220ms` ink crossfade; instant `snap()` under reduced motion.

## 4. Touch, Keyboard & Reduced-Motion Verification

| Check | Implementation | Automated CI Status | Device QA |
| :--- | :--- | :--- | :--- |
| **Touch** | `>= 48dp` height on `StudioSegmentedControl`, `StudioChip`, and `Prev`/`Next` carousel buttons; `HorizontalPager` swipe gesture; clickable pagination dots | Compile + Lint verified via CI | Pending physical phone |
| **Keyboard / D-Pad** | `.focusable()` + visible `2dp` mint focus ring on `StudioSegmentedControl` and `StudioChip`; `DirectionLeft`/`DirectionRight` arrow stepping on Home, Studio, Detail carousels and Segmented Control | Unit-tested (`OpenUiMotionPolicyTest`) | Pending physical keyboard/TalkBack |
| **Reduced Motion** | `rememberReducedMotion()` checks `Settings.Global.ANIMATOR_DURATION_SCALE <= 0f`; switches springs/tweens to `snap()` and pager to `scrollToPage()` across navigation, Home, Studio, Library, Detail, Onboarding | Unit-tested (`OpenUiMotionPolicyTest`) | Pending toggle test in Dev Options |

> *Emulator note:* Automatic emulator/simulator runs are disabled in CI (`workflow_dispatch` with `run_emulator: true` only).
