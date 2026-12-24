# Glasora — Brand Guidelines

> **Pre-Release Legal Flag — Trademark & Play Store Availability Required**  
> Before public Google Play launch, verify **“Glasora”** and **“Glasora: Glass Widgets”** for trademark conflicts (IP India, USPTO, EUIPO, WIPO Global Brand Database — Classes 9 & 42) and check live Google Play Store title/handle availability and domain availability.

## 1. Brand Identity

| Attribute | Value |
| :--- | :--- |
| **App Name (Launcher Label)** | **Glasora** |
| **Google Play Store Title** | **Glasora: Glass Widgets** |
| **Tagline** | *Your screen, in a new light.* |
| **Product Positioning** | A premium, privacy-first Android home-screen personalization studio. |
| **Primary Platform** | Android 14+ (`minSdk = 34`, `targetSdk = 36`, `compileSdk = 36`) |
| **Package ID (Preserved)** | `com.liquidglass.widgets` |

### Product Feature Naming System

| Legacy Name | Official Glasora Name | Notes |
| :--- | :--- | :--- |
| Liquid Glass | **Glasora** | Umbrella brand & launcher label |
| Glass Studio | **Glasora Studio** | Optical glass customizer (material, opacity, blur, rim, finish) |
| Home Composer | **Glasora Compose** | Simulated 4-column home-screen layout planner |
| Smart Stack | **Glasora Stack** | Rotating multi-slide smart widget |
| Theme Manager | **Glasora Themes** | Presets, saved themes & wallpaper-matched palettes |
| Premium Features | **Glasora Pro** | Reserved future tier naming (ad-free core preserved) |

> Keep clear functional descriptors alongside brand names (e.g., *Glasora Bedside — Night clock*, *Glasora Compose — Simulated layout*) so first-time users understand each surface immediately.

## 2. Color System (Prismatic UI Kit)

| Role | Token | Hex | Usage |
| :--- | :--- | :--- | :--- |
| **Background (Dark)** | `bg` / Graphite | `#11141E` | App canvas, splash background, adaptive icon backing |
| **Primary Accent** | `primary` / Mint | `#B8F3DF` | Primary CTAs, active nav states, specular focus highlights |
| **Supporting Accent 1** | Glacier Blue | `#A6CDFF` | Secondary glass highlights, weather & info optics |
| **Supporting Accent 2** | Lavender | `#D5B8F4` | Tertiary highlights, aurora & evening accents |

- Preserve Material 3 Expressive dynamic color support (Android 14+ wallpaper-derived schemes) alongside selectable Dark / Light / System themes.
- Ensure at least **4.5:1** contrast for all text over solid surfaces and add protective scrims behind translucent widget text.

## 3. Typography

- **Display & Headings:** **Manrope** (SIL Open Font License 1.1, bundled at `app/src/main/res/font/manrope_variable.ttf`) — weights `600–700`.
- **Body, Controls & Numerals:** **Roboto Flex** (SIL Open Font License 1.1, bundled at `app/src/main/res/font/roboto_flex_variable.ttf`) — body `400`, labels `600`, values `550`, tabular numerals (`tnum`).
- **Native Widget Fallback:** System `sans-serif` inside `RemoteViews` where custom variable fonts are unsupported by host launchers.
- License texts are bundled at `app/src/main/assets/licenses/{MANROPE_OFL,ROBOTOFLEX_OFL}.txt`.

## 4. App Icon & Splash Screen Specifications

> **Artwork Provenance Note:** No custom icon artwork file was found in `/home/antigravity/upload/` during the rebrand build. The integrated Glasora launcher icon assets were generated programmatically as layered translucent glass squircles in mint (`#B8F3DF`), glacier blue (`#A6CDFF`), and lavender (`#D5B8F4`) over deep graphite (`#11141E`). To swap in final designer artwork later, replace the source 1024×1024 asset and regenerate the density outputs listed below.

| Asset | Path (Both Repos) | Spec |
| :--- | :--- | :--- |
| **Play Store Icon** | `play_store/glasora_icon_512.png` (also `/home/antigravity/output/glasora_icon_512.png`) | `512 × 512` PNG, sRGB, full-bleed graphite backing |
| **Adaptive Foreground Art** | `res/drawable-nodpi/ic_launcher_foreground_art.png` | `432 × 432` alpha-masked PNG (safe zone centered) |
| **Adaptive Background** | `res/drawable/ic_launcher_background.xml` | Solid `#11141E` |
| **Adaptive Foreground XML** | `res/drawable/ic_launcher_foreground.xml` | Centered inset over foreground art |
| **Monochrome Themed Icon** | `res/drawable/ic_launcher_monochrome.xml` | Vector silhouette for Android 13+ themed launchers |
| **Adaptive Icon Config** | `res/mipmap-anydpi-v26/{ic_launcher,ic_launcher_round}.xml` | Foreground + Background + Monochrome layers |
| **Legacy Density Icons** | `res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/{ic_launcher,ic_launcher_round}.png` | `48, 72, 96, 144, 192 px` |
| **Native Splash Screen** | `res/values/themes.xml` | `#11141E` background, `@drawable/ic_launcher_foreground` animated icon |

## 5. Technical Preservation & Compatibility Rules

The rebrand strictly preserves all internal identifiers so existing users never lose preferences, saved presets, or pinned home-screen widgets:

- **Package ID:** `com.liquidglass.widgets` (unchanged)
- **Signing Keystore:** Existing `liquidglass-debug.keystore` for Java sideload APKs; env-var `RELEASE_STORE_*` for future Play upload signing (never changed without approval)
- **Widget Provider Component Class Names:** Unchanged
- **DataStore & SharedPreferences Names/Keys:** `liquid_glass_prefs` and all existing preference keys unchanged
- **Backup JSON Schema:** Preserved & backward compatible
- **Centralized Brand Constants:**
  - Kotlin: `app/src/main/java/com/liquidglass/widgets/core/GlasoraBrand.kt` & `res/values/strings.xml`
  - Java: `res/values/strings.xml` (`app_name`, `app_play_title`, `app_tagline`, `qs_standby_tile`, `widget_smart_stack`)

## 6. Copy & Tone

- **Voice:** Calm, crafted, minimal, privacy-respecting.
- **Avoid:** Exaggerated marketing claims, competitor references, or fabricated live-data examples.
- **Always explain real system constraints honestly:** e.g., simulated layout planner vs actual launcher pinning, permission fallbacks, and stale/offline weather indicators.
