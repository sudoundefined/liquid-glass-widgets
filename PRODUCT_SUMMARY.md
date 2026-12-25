# Glasora — Product Summary (`v1.1.0`)

> **Tagline:** *Your screen, in a new light.*  
> **Positioning:** A premium, privacy-first Android home-screen personalization studio.  
> **Play Store Title (planned):** `Glasora: Glass Widgets`  
> **Package ID:** `com.liquidglass.widgets` · **Version:** `1.1.0` (`versionCode = 2`) · **SDK:** `minSdk 34` (Android 14) / `targetSdk 36` (Android 16)

---

## Download

| Build | Version | Package ID | Size | SHA-256 | Direct Download |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Glasora (`main`)** | `1.1.0` (`v1.1.0-qa1`) | `com.liquidglass.widgets` | `66,211,035` B | `c98d2f670e8bf4925842399eae701727d214c4c11490af72a5726968e15ff4de` | [**Download Glasora-v1.1.0-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.1.0-qa1/Glasora-v1.1.0-qa1.apk) · [Release Page](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.1.0-qa1) |
| **Glasora Nightly** *(optional side-by-side)* | `1.1.0-nightly.1` (`v1.1.0-nightly-qa3`) | `com.liquidglass.widgets.nightly` | `66,211,051` B | `9c27139a442a9566658b631dac4fd34f3cf7c1dfd2ea5d632c9ef23636650a06` | [**Download Glasora-v1.1.0-nightly-qa3.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.1.0-nightly-qa3/Glasora-v1.1.0-nightly-qa3.apk) · [Release Page](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.1.0-nightly-qa3) |

> **Install note:** These QA APKs are **debug-signed (v2)** for sideload testing on Android 14+ (API 34+). A release keystore is required before Google Play submission.  
> **Source verification:** CI run `51778458698` (`main` commit `d19c623`) — **35/35 unit tests passing**, **0 lint errors**, `zipalign -c 4: OK`, `apksigner` v2 verified.

---

## 1. Core App Navigation & Screens

Glasora uses **4 primary bottom-navigation tabs** (`Home`, `Widgets`, `Studio`, `Wallpapers`) plus dedicated sub-screens and overlays:

| Screen / Route | Source | Functionality |
| :--- | :--- | :--- |
| **Cold-Start Splash** | `MainActivity.kt` | Renders branded `GlasoraSplash` until DataStore preferences load so onboarding never flashes erroneously on returning users. |
| **Onboarding** | `OnboardingScreen.kt` | 3-step **Quick setup** (`Glass materials`, `Pick first widget`, `Ready`) + optional **7-step full tour** (`Welcome`, `Widget collection`, `Materials`, `Themes & palettes`, `Appearance` with sliding-pill switcher + Dynamic color, `Privacy`, `Ready`). Persists completion atomically (`markOnboardingDone()`). |
| **Home Dashboard** | `HomePreviewScreen.kt` | Swipeable **4-widget Featured Carousel** (`Current Weather`, `Digital Pill Clock`, `Battery Rings`, `Glasora Stack`), **Active theme card** with inline `System` / `Dark` / `Light` sliding-pill switcher, **Quick tools** 2×4 grid (`Glasora Studio`, `Widget Library`, `Wallpapers`, `Refresh widgets`, `Glasora Stack`, `Glasora Compose`, `Custom Builder`, `Glasora Pro`), and **Recommended** widgets with live mini-previews. |
| **Widget Library** | `WidgetLibraryScreen.kt` | Visual 2-column catalog of all **35 registered native widgets** with live search, favorites toggle, category `FilterChip` bar, dynamic widget count, animated category transitions, empty-state reset, quick **Add / Pin**, and **More categories** jump list. |
| **Widget Detail** | `WidgetDetailScreen.kt` | Dedicated preview screen featuring a **swipeable multi-size carousel** (`2×2` / `4×1` / `4×2` / `4×4`) inside a fixed `262dp` stage, quick material & backdrop selectors, favorite toggle, placed-instance count, keyboard `Left`/`Right` stepping, and pinned **Add to home screen** CTA. |
| **Glasora Studio** | `GlassStudioScreen.kt` | Signature optical editor with a **swipeable 8-material Hero Carousel** bidirectionally synced to material chips, backdrop preview switcher (`Active`, `Midnight`, `Arctic`, `Aurora`), **Undo / Redo / Reset**, **Before / After Compare**, **Apply to all widgets**, **Save preset**, and 5 tabs: **Material**, **Optics**, **Layout**, **Blur**, and **Presets**. |
| **Wallpapers** | `WallpaperGalleryScreen.kt` | Procedural mesh/aurora wallpaper gallery with palette previews, light/dark mode metadata, recommended glass materials, favorites filter, **Set home** wallpaper action, and **Apply** matching theme. |
| **Glasora Themes** | `ThemeManagerScreen.kt` | Curated coordinated themes & saved custom presets with one-tap apply, save, rename, duplicate, delete, and QR/code sharing. |
| **Glasora Compose** | `ComposerScreen.kt` | Simulated home-screen layout planner clearly labeled as a planning canvas (launchers control actual placement). Add widgets, **Resize**, **Remove**, and **Pin** each card directly to the real launcher. |
| **Glasora Stack** | `SmartStackScreen.kt` | Configures the rotating `SmartStackWidget` — preview slides (`‹ Prev` / `Next ›`), reorder slide sequence, save config, and pin directly to the home screen. |
| **Custom Builder** | `CustomBuilderScreen.kt` | No-code glass widget card builder for **Custom Card** (`custom_builder`): configure header kicker toggle, labels/values, preview live, **Save & Refresh**, **Pin Widget**, or **Reset template**. |
| **Glasora Pro** | `GlasoraProScreen.kt` · `ProEntitlement.kt` | Play-policy-compliant tier overview (`FREE` vs planned `PRO` SKUs: `glasora_pro_annual`, `glasora_pro_lifetime`). Zero ads, zero fake payment bypasses, and zero paywalls on the 34 core widgets, Studio, QR sharing, backup, or diagnostics. |
| **Installed Widgets Sheet** | `InstalledWidgetsSheet.kt` | Lists currently placed home-screen instances across all 35 providers, with quick refresh/empty-state guidance. |
| **Per-Widget Configurator** | `WidgetConfigActivity.kt` | Launched per placed widget instance: **Glass Preset Override**, **Text Scale** (`90%` / `100%` / `110%`), **Flip Clock / Minimal Date mode**, **Converter default mode**, **Photo Frame album** (via Photo Picker + caption pill), **Custom Quote** creator, and **Countdown Event** creator. |
| **Permission Center** | `PermissionCenterScreen.kt` | Optional, just-in-time permission dashboard covering **Location**, **Bluetooth Connect**, **Activity Recognition**, **Usage Access**, **Do Not Disturb Policy**, and **Modify System Settings**. |
| **Bedside Mode** | `StandByActivity.kt` · `StandByTileService.kt` | Full-screen ambient nightstand display with **Extra Dim / Standard Dim** toggle, **Exit Bedside**, and Quick Settings tile (`Glasora Bedside`). |
| **Settings** | `SettingsScreen.kt` | Accordion-grouped preferences (see Section 5 below). |

---

## 2. Complete Native Widget Catalog (35 Providers)

All **35 widgets** are native Android `AppWidgetProvider` (`RemoteViews`) implementations registered in [`WidgetRegistry.kt`](app/src/main/java/com/liquidglass/widgets/core/data/WidgetRegistry.kt) with zero WebViews.

### Time & Date (4)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Analog Clock** | `2×2` | Glass dial & luminous second hand | Local · Zero perms |
| **Digital Pill Clock** | `4×1 / 4×2` | Capsule clock, date & next alarm | Local · Zero perms |
| **World Clock** | `4×2` | Four time zones with local times | Local · Zero perms |
| **Flip Clock & Date** | `2×2 / 4×2` | Split flip tiles or minimal date | Local · Zero perms |

### Weather (7)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Current Weather** | `2×2 / 4×1 / 4×2` | Local conditions at a glance | Open-Meteo · Optional Location |
| **Hourly Forecast** | `4×2` | 6-hour strip & rain chance | Open-Meteo · Optional Location |
| **5-Day Forecast** | `4×2 / 4×4` | Gradient temperature range bars | Open-Meteo · Optional Location |
| **UV & Air Quality** | `2×2 / 4×2` | UV index, AQI, humidity & wind | Open-Meteo · Optional Location |
| **Sun & Moon Arc** | `2×2 / 4×2` | Solar path, sunrise & moon phase | Open-Meteo · Optional Location |
| **Rain Radar** | `4×2` | Hourly rain chance ring & 4h strip | Open-Meteo · Optional Location |
| **City Compare** | `4×2` | Dual-city live weather side-by-side | Open-Meteo · Optional Location |

### System & Battery (5)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Battery Rings** | `2×2 / 4×2` | Phone & connected device power | BatteryManager · Optional Bluetooth |
| **Storage Gauge** | `2×2` | Used & free internal storage ring | StatFs · Zero perms |
| **RAM Monitor** | `2×2` | Live memory usage & refresh tap | ActivityManager · Zero perms |
| **Quick Toggles** | `4×1 / 4×2` | Torch, DND, ringer & rotate pills | Local · Optional DND / Write |
| **Network Status** | `2×2` | Active transport & session bytes | TrafficStats · Zero perms |

### Health & Lifestyle (6)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Step Counter** | `2×2 / 4×2` | Daily steps & activity goal ring | Step Sensor · Optional Activity |
| **Water & Habit** | `2×2 / 4×2` | `+250ml` hydration & habit check | Local · Zero perms |
| **Photo Frame** | `2×2 / 4×4` | Frosted squircle frame & rotation | Local · Photo Picker (zero storage perm) |
| **Daily Quotes** | `2×2 / 4×2` | Curated quotes with tap shuffle | Local · Zero perms |
| **Event Countdown** | `2×2 / 4×2` | Days remaining & progress pill | Local · Zero perms |
| **4-7-8 Breathing** | `2×2` | Tap-guided calm breathing cue ring | Local · Zero perms |

### Smart Utility (5)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Calculator** | `4×4` | Quick calculations on home screen | Local · Zero perms |
| **Screen Time** | `2×2 / 4×2` | Today's usage ring & top 3 apps | UsageStats · Optional Usage Access |
| **Data Usage** | `2×2 / 4×1 / 4×2` | Daily & monthly Wi-Fi vs mobile | NetworkStats · Optional Usage Access |
| **Currency & Units** | `2×2 / 4×2` | Live rates & unit converter | Frankfurter / er-api · Zero perms |
| **Shortcuts Dock** | `4×1` | Phone, Camera, Web & Studio pills | Local · Zero perms |

### Productivity, Smart & Custom (8)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Glasora Stack** | `4×2` | Rotating weather, clock, battery & more | Multi-source · Zero perms |
| **Tasks Checklist** | `2×2 / 4×2` | Interactive 3-item local checklist | Local · Zero perms |
| **Glass Notes** | `2×2 / 4×2` | 3-note frosted deck with tap-cycle | Local · Zero perms |
| **Pomodoro Focus** | `4×2` | Native focus/break countdown timer | Local · Zero perms |
| **Agenda Shortcut** | `2×2 / 4×2` | Date card opening Calendar app | Local · Zero perms |
| **Expense Ring** | `4×2` | Daily budget ring with currency symbol | Local · Zero perms |
| **Media Controls** | `4×2` | Universal play, pause & skip keys | AudioManager · Zero perms |
| **Custom Card** | `2×2 / 4×2` | User-configured glass widget template | Builder template · Zero perms |

---

## 3. Optical Glass Rendering Engine

Powered natively by `GlassStyleConfig.kt`, `LiquidGlassRenderer.kt`, `FastStackBlur.kt`, `CanvasGaugeRenderer.kt`, and `BitmapBudget.kt` (no WebViews, with memory-budgeted rendering):

- **8 Glass Materials:** `Adaptive`, `Clear`, `Frosted`, `Smoked`, `Crystal`, `Satin`, `Obsidian`, `Pearl` (each with tuned default opacity, blur radius, and specular rim alpha, backward-compatible with legacy 4-preset configs).
- **4 Surface Finishes:** `Crystal`, `Frosted`, `Satin`, `Obsidian` (controlling specular and micro-grain defaults).
- **6 Accent Modes:** `Dynamic` (Material You wallpaper extraction), `Wallpaper auto`, `Mint`, `Blue`, `Cyan`, `Indigo`.
- **Optics & Layout Controls:** Opacity (`10–85%`), Blur radius (`0–40dp`), Specular rim, Tint strength, Micro-grain texture toggle, Corner radius, **Auto day / night** mode, **Wallpaper blur** using Android's zero-permission **Photo Picker**, and vertical/horizontal crop-slot calibration.
- **6 Procedural Wallpapers** (`ProceduralWallpaperGenerator.kt`, 16 MB LRU bitmap cache): `Midnight`, `Aurora`, `Arctic` (light), `Emerald`, `Sunset`, `Obsidian`.

---

## 4. Design System & `21ar/open-ui` Motion Upgrades

- **Prismatic UI Kit + Material 3 Expressive:** Graphite dark canvas (`#11141E`), luminous mint accent (`#B8F3DF`), dynamic Material You support, light/dark/system appearances, adaptive/monochrome/legacy/`512×512` launcher icons.
- **Typography:** Bundled OFL variable fonts — **Manrope** (expressive headings) and **Roboto Flex** (body, controls, numerical displays) with license texts in `assets/licenses/`.
- **Motion & Interaction (adapted from `21ar/open-ui`):**
  - **Pool `1649654424`** (*Widgets Size Swipe Interaction*): `HorizontalPager` carousels on **Home**, **Glasora Studio**, and **Widget Detail** with fixed stage heights (zero layout jumps), `48dp` `‹`/`›` controls, critically-damped pill dots (`DampingRatioNoBouncy`), and hardware keyboard `Left`/`Right` stepping.
  - **Cosmos `1463945321`** (*Theme Switcher Interaction*): Anchored sliding mint pill inside `StudioSegmentedControl` (`48dp` height, `2dp` mint focus ring, `Left`/`Right` arrow keys).
  - **Reduced Motion:** `rememberReducedMotion()` checks `Settings.Global.ANIMATOR_DURATION_SCALE <= 0f` (and respects `batterySaver`) to swap springs/tweens to instant `snap()` and `scrollToPage()`.

---

## 5. Settings, Backup, Sharing & Diagnostics

Grouped inside collapsible accordions in `SettingsScreen.kt`:

- **Appearance:** `System` / `Dark` / `Light`, Dynamic color toggle, active material summary.
- **Widgets & Refresh:** Default widget size, refresh interval, **Battery saver** (lighter optics, `≥ 60m` sync cadence), debug-only **Pro themes preview** toggle (`BuildConfig.SHOW_DEV_TOOLS`).
- **Weather & Location:** Manual city search, optional 2nd city (`City Compare`), `°C`/`°F`, **Wind in mph**, **GPS auto-location** toggle.
- **Regional Preferences:** `12h`/`24h` clock format, currency pair (`Currency & Units` & `Expense Ring`).
- **Bedside Mode:** Night appearance, extra-dim controls, launcher/Quick Settings tile shortcut.
- **Backup & Restore:** Full **JSON import/export** (SAF file or share code), **Merge** or **Replace** preset restore dialog, plus **pure-Kotlin ISO/IEC 18004 QR Code preset sharing** (`QrCodeGenerator.kt`, Byte mode, ECC-L, Versions 1–20, zero external dependencies).
- **Permissions:** Direct links to optional system/runtime permissions.
- **Diagnostics & Report:** Local, zero-PII redacted health report (version, build type/channel, package, API/target SDK, widget & pinned counts, refresh interval, appearance/material, weather cache age & error, permission flags) with one-tap copy.

---

## 6. Architecture, Privacy & Release Readiness

- **Stack:** Kotlin, Jetpack Compose, Material 3, Android `AppWidgetProvider` (`RemoteViews`), WorkManager (`SyncWorkers`), DataStore Preferences (`GlassPreferencesRepository`), Kotlinx Serialization, Open-Meteo weather API, Frankfurter / er-api currency rates.
- **Privacy:** Zero ads, zero analytics SDKs, zero account sign-in required, zero storage permissions (Photo Picker only), optional permissions requested contextually, redacted diagnostics with no GPS coordinates or tokens.
- **CI/CD:** GitHub Actions (`.github/workflows/android-ci.yml`) runs font verification, cached Robolectric tests, unit tests (`35/35`), Android Lint (`0` errors), debug APK assembly, `aapt2` badging, `zipalign`, `apksigner`, and prerelease publishing. **Automatic emulator runs are disabled** (manual `workflow_dispatch` with `run_emulator == true` only).
- **Still Pending Before Play Store Production:**
  1. Release upload keystore + signed production `.aab` (`bundleRelease`).
  2. Live Google Play Billing integration behind `BillingBridge` (if shipping `Glasora Pro`).
  3. Physical device QA across multiple Android launchers, screen sizes, TalkBack, hardware keyboard focus, and reduced-motion (`Animator duration scale = 0`).
  4. Trademark & Play Store name check for *Glasora* and hosted Privacy Policy URL (`play_store/PRIVACY_POLICY.md`).
  5. Cleanup of remaining lint warnings (`223` warnings, `0` errors) and `UnsafeCheckOpNoThrow` deprecation in `SystemStatsProvider.kt`.

---

## 7. Related Project Docs

- [`README.md`](README.md) · [`BRAND_GUIDELINES.md`](BRAND_GUIDELINES.md) · [`PRODUCT_ROADMAP.md`](PRODUCT_ROADMAP.md) · [`OPEN_UI_NIGHTLY.md`](OPEN_UI_NIGHTLY.md) · [`play_store/PLAY_STORE_LISTING.md`](play_store/PLAY_STORE_LISTING.md) · [`play_store/PRIVACY_POLICY.md`](play_store/PRIVACY_POLICY.md)
