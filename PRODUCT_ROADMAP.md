# Liquid Glass — Product Management Roadmap (Updated 2026-12-23)

**Canonical Production App:** `LiquidGlassWidgets/` (Kotlin/Compose, `com.liquidglass.widgets`, API 36)  
**Transitional Sideload Reference:** `LiquidGlassApk/` (pure Java, `34` widgets, preserved intact)  
**Baseline:** [LIQUID_GLASS_PRODUCT_ROADMAP.md](file:///home/antigravity/upload/dcff5121-faf8-49e7-b5e3-b713e472977e/LIQUID_GLASS_PRODUCT_ROADMAP.md)

| ID | Priority | Work Item | Current Status | Notes / Next Action |
| :--- | :---: | :--- | :--- | :--- |
| `LG-001` | P0 | Reproducible Kotlin build | **Code Ready · CI Run Pending** | `.github/workflows/android-ci.yml` added. Run `gradle wrapper --gradle-version 8.8` + CI build online to verify compile/tests/lint. |
| `LG-002` | P0 | Update Play target (`>= 36`) | **Code Complete (Kotlin)** | `compileSdk = 36`, `targetSdk = 36` set in `LiquidGlassWidgets/app/build.gradle.kts`. Java sideload remains API 35 (`build-tools/35.0.0`). |
| `LG-003` | P0 | Inventory & migration contract | **Complete (Static)** | `registry/widget-parity-manifest.json` maps all 34 Java widgets + legacy aliases. Dynamic `WidgetRegistry.count` everywhere. |
| `LG-004` | P0 | Guard unfinished destinations | **Complete (Static)** | Dead-end shortcuts fixed, `Apply to all widgets` clarified, `proPreview` gated to `BuildConfig.SHOW_DEV_TOOLS`, Bedside labeled `v1.1`. |
| `LG-005` | P0 | Widget reliability & fallback | **Code Complete · Device QA Pending** | System widget radii, XML optical fallbacks, `TIME_SET`/`NEXT_ALARM_CLOCK_CHANGED`, and `PendingIntent` fixes applied. Multi-launcher QA pending. |
| `LG-006` | P0 | Refresh, data & error handling | **Complete (Static · Both Repos)** | Removed fabricated defaults/charts/mock events across Kotlin & Java; added TTL/retry/backoff/debounce. |
| `LG-007` | P0 | Release security & privacy | **Complete (Static)** | Health Connect `READ_STEPS` removed for v1.0; `backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml` added; env-var release signing wired. |
| `LG-008` | P0 | Store-readiness | **Pending** | Needs online CI `.aab`, production upload keystore, privacy policy URL, Data Safety form, screenshots, and 12-tester × 14-day closed testing. |
| `LG-009` | P1 | First-widget 3-step onboarding | **Complete (Static)** | Primary 3-step flow + optional 7-step tour wired in `OnboardingScreen.kt`. |
| `LG-010` | P1 | Widget detail screen | **Missing in Kotlin** | Existing in Java (`WidgetDetailScreen.java`). Next P1 port target. |
| `LG-011` | P1 | Port Smart Stack | **Missing in Kotlin** | Existing in Java (`SmartStackWidget.java`, `SmartStackScreen.java`). |
| `LG-012` | P1 | Port Home Composer | **Missing in Kotlin** | Existing in Java (`ComposerScreen.java`). |
| `LG-013` | P1 | Port Bedside Mode | **Missing in Kotlin** | Existing in Java (`StandByActivity.java`, `StandByTileService.java`). |
| `LG-014` | P1 | Port high-value missing widgets | **Missing in Kotlin** | `Tasks`, `Notes`, `Pomodoro`, `ShortcutsDock`, `MediaPlayer`, and real-`CalendarContract` `Agenda`. |
| `LG-015` | P1 | Complete backup/restore | **Complete (Static · Both Repos)** | Versioned JSON export + SAF file import + schema validation + Merge/Replace preview dialog. |
| `LG-016` | P1 | Widget-instance lifecycle | **Partial** | `WidgetConfigActivity.kt` theme, material sync & targeted refresh fixed; installed widgets manager dialog still pending. |
| `LG-017` | P2 | Remaining Java-only widgets | **Deferred (v1.2)** | `ExpenseRing` (parameterize `₹`), `NetworkSpeed`, `Breathing`, `RainRadar`, `CityCompare` (needs real dual-city fetch). |
| `LG-018` | P2 | Port QR preset sharing | **Deferred (v1.2)** | Existing in Java (`QrCodeGenerator.java`). |
| `LG-019` | P2 | Theme bundles & presets | **Existing (Both Repos)** | Verify on device. |
| `LG-020` | P2 | Glass compare, redo/history, type scale | **Partial** | Single-step undo exists; compare slider & per-widget type scale pending. |
| `LG-021` | P2 | Local diagnostics & redacted report | **Missing** | Planned for v1.1/1.2. |
| `LG-022` | P3 | Custom Widget Builder | **Missing** | Deferred. |
| `LG-023` | P3 | Monetization | **Missing** | Deferred. |

## Design System Milestone
- **Prismatic UI Kit v1.0.0 Integrated (Both Repos):** Canonical tokens (`PrismaticTokens.kt`, `M3Theme.java`, `colors.xml`, `themes.xml`, `bg_glass_*.xml` system radii). Online step remaining: run `scripts/download_prismatic_fonts.sh` to bundle OFL Manrope & Roboto Flex variable fonts.
