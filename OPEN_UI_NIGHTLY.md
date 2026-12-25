# Glasora Nightly (`1.1.0-nightly.1`) — `21ar/open-ui` Motion & Interaction Notes

> **Isolated from `main`:** Built on branch **`nightly/open-ui-motion`** with `applicationId = "com.liquidglass.widgets.nightly"`, `versionCode = 2`, `versionName = "1.1.0-nightly.1"`, and launcher label **`Glasora Nightly`** so it installs side-by-side next to your main `Glasora` build without overwriting preferences or widgets.

## 1. Two `21ar/open-ui` References Studied

| Reference | App / Tag | Guide | Media Studied |
| :--- | :--- | :--- | :--- |
| **`1649654424`** | **Pool** · *Widgets Size Swipe Interaction* (`Widget`, `Carousel`, `Spring Physics`) | [`guides/references/1649654424/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/references/1649654424/DESIGN.md) · [`guides/apps/pool-77862741/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/apps/pool-77862741/DESIGN.md) | Poster (`image-0.png`) + `video.mp4` (`2.87 s`, `2160×2160`) |
| **`1463945321`** | **Cosmos** · *Theme Switcher Interaction* (`Segmented Control`, `Theme`, `Fade`) | [`guides/references/1463945321/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/references/1463945321/DESIGN.md) · [`guides/apps/cosmos-b1cdcb55/DESIGN.md`](https://github.com/21ar/open-ui/blob/main/guides/apps/cosmos-b1cdcb55/DESIGN.md) | Poster (`image-0.png`) + `video.mp4` (`5.53 s`, `2160×2160`) |

## 2. Interaction Anatomy (Trigger → Anchor → Settle)

### A. Pool `1649654424` → [`WidgetDetailScreen.kt`](app/src/main/java/com/liquidglass/widgets/studio/WidgetDetailScreen.kt)
- **Trigger:** Horizontal swipe across the centered widget preview carousel, Previous/Next `48dp` buttons, pagination dot tap, segmented control tap, or hardware keyboard `Left`/`Right` arrow keys.
- **What stays anchored:** Fixed `262dp` preview stage (`MeshWallpaperSurface`), header title row, pagination dot track row, and bottom **Add to home screen** primary CTA bar pinned outside the scrollable `LazyColumn` (zero vertical layout jumping when switching `2×2` ↔ `4×1` ↔ `4×2` ↔ `4×4`).
- **How it settles:** `HorizontalPager` snaps each widget size card to dead center; the active pagination indicator animates into a mint pill (`22dp × 8dp`) via critically-damped `Spring.DampingRatioNoBouncy` (zero overshoot), and the size title crossfades (`220ms`). Under **reduced motion**, swaps instantly with `scrollToPage()` and `snap()`.

### B. Cosmos `1463945321` → [`StudioSegmentedControl`](app/src/main/java/com/liquidglass/widgets/studio/components/GlassComponents.kt)
- **Trigger:** Tapping any segmented option (`System` / `Dark` / `Light`, size tabs, refresh intervals, units) or pressing `Left`/`Right` arrows while focused.
- **What stays anchored:** Fixed outer track container and option text alignment never shift; only the single mint sliding pill indicator glides beneath the labels.
- **How it settles:** `animateDpAsState` glides the pill using `MotionPolicy.dpSettleSpec()` (`DampingRatioNoBouncy`, stiffness `420f`), while label ink crossfades (`220ms`, `onMint` ↔ `sub`). Under **reduced motion**, both offset and color snap immediately (`snap()`).

## 3. Touch, Keyboard & Reduced-Motion Verification

| Check | Implementation | Automated CI Status | Device QA |
| :--- | :--- | :--- | :--- |
| **Touch** | `>= 48dp` height on `StudioSegmentedControl` and `Prev`/`Next` carousel buttons; `HorizontalPager` swipe gesture; clickable pagination dots | Compile + Lint verified | Pending physical phone |
| **Keyboard / D-Pad** | `.focusable()` + visible `2dp` mint focus ring on `StudioSegmentedControl`; `DirectionLeft`/`DirectionRight` arrow stepping in both `StudioSegmentedControl` and `WidgetDetailScreen`; `Role.RadioButton` & `stateDescription` semantics | Unit-tested (`OpenUiMotionPolicyTest`) | Pending physical keyboard/TalkBack |
| **Reduced Motion** | `MotionPolicy.rememberReducedMotion()` checks `Settings.Global.ANIMATOR_DURATION_SCALE <= 0f`; switches springs/tweens to `snap()` and pager to `scrollToPage()` | Unit-tested (`OpenUiMotionPolicyTest`) | Pending toggle test in Dev Options |

> *Note:* We used `21ar/open-ui` recordings and `DESIGN.md` guides strictly as motion/interaction references. All visual styles, Prismatic color tokens (`#11141E` graphite, `#B8F3DF` mint), Manrope/Roboto Flex typography, and native widget components remain Glasora's own.
