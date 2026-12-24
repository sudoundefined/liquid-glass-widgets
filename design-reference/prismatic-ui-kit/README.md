# Liquid Glass — Prismatic UI Kit

A visual design system for the existing LiquidGlassWidgets Kotlin/Compose project and its native RemoteViews widgets. The UI kit preserves the documented graphite/mint identity. It does not replace the approved screen prototype or the codebase.

## Files

- **liquid-glass-ui-kit.html** — interactive browser reference (light/dark, material preview, wallpaper, glass opacity/blur, typography, semantic palette, component examples, widget sizes and screen patterns). All displayed weather, device and time readings are sample values.
- **liquid-glass-tokens.json** — canonical proposed tokens: light/dark semantic colors, typography, spacing, corner relationships, touch sizes, motion, glass materials, finishes and wallpaper palettes.
- **LiquidGlassTheme.kt** — illustrative Compose theme mapping. Adapt package/imports and existing theme entry point; not a drop-in replacement or tested Android module.

## Design direction: Prismatic

Use matte graphite surfaces in the companion app, reserving layered translucent optics for home-screen widget previews and the Glass Studio. Use warm mint as the primary action/selection color, with semantic colors for statuses. Keep light/dark mode selectable and optional wallpaper-derived dynamic color.

### Fonts

- Manrope: display, headings, section titles; weight 650–700. Open Font License (OFL). Official font source: https://github.com/google/fonts/tree/main/ofl/manrope
- Roboto Flex: body, settings labels, primary data, clock numerals; body 400, labels 600, values 550. Open Font License (OFL). Official font source: https://github.com/google/fonts/tree/main/ofl/robotoflex
- The HTML references Google Fonts for optional browser display and uses sensible fallbacks if offline. Download the needed font files and accompanying license texts from verified sources, include attribution/licenses and bundle them locally for the Android app; the kit does not contain font binaries.
- Validate native variable font rendering and optical sizing in Compose. Use Android system sans-serif in RemoteViews if custom typography is unsupported or unverified; reuse the same type hierarchy, values, line heights and tabular numeral behavior where supported. Never render all widget text as bitmaps solely to force a custom font.

### Color and contrast

The semantic light/dark palettes preserve the source application’s graphite, light gray and mint. The solid-background text, supporting text, primary action text, tonal action text and semantic success/warning/error pairs were programmatically checked at a minimum 4.5:1 contrast ratio. This does not guarantee contrast over arbitrary wallpaper or translucent glass. Resolve actual composited backdrop colors; use protective scrims and a solid high-contrast fallback where needed. Do not encode statuses using color alone.

### Materials and widget rules

- Eight materials: Adaptive, Clear, Frosted, Smoked, Crystal, Satin, Obsidian, Pearl. Four finishes: Crystal, Frosted, Satin, Obsidian. Treat preset values as visual defaults subject to your existing renderer calibration and battery budget.
- Preview glass uses CSS gradients, borders and optional browser backdrop blur. It is not a direct representation of native blur capabilities. Grain and surface finishes include target token values; native renderer behavior needs verification.
- Preserve the working RemoteViews provider registry, native clock/chronometer, CanvasGaugeRenderer, LiquidGlassRenderer, and XML fallbacks.
- Rectangular native widgets should use the launcher/system corner-radius resource. The 24 dp radius in preview is illustrative. Inner components can use controlled radii to maintain clearance within the system outline.
- 2×2: single metric and short label. 4×1: single horizontal row. 4×2 and 4×4: add appropriate context and actions, based on actual SizeF host measurements, not a fixed universal grid pixel size.
- Keep 48 dp actionable touch targets and meaningful content descriptions. Verify font scaling, display density, all launcher sizes, dark/light/dynamic color and actual wallpaper contrast.
- Do not treat sample readings or sample clock timestamps as live data. Make loading, stale, error, offline and permission-required states visible.
- The gallery represents several design patterns for the existing widget registry; it does not invent or replace the full 34 widget implementations.

### Android integration

1. Copy this directory into the Antigravity project, for example `design-reference/prismatic-ui-kit/`.
2. Audit existing files in `LiquidGlassWidgets` and the Java reference app to find canonical theme, typography, shapes, palette resolver and shared renderer. Compare token names and values before making changes.
3. Import roles into the current Material3 theme, using the starter only as a mapping example. Set Manrope/Roboto Flex via a verified bundled-font FontFamily; if unavailable, retain FontFamily.Default. Preserve dynamic color behavior, widget providers, settings and business logic.
4. Use the same color roles and spacing semantics in Glass Studio preview, widget configuration screens, settings, and native widget renderers. Implement component variants once.
5. Add the proposed Widget Detail pattern from the UI kit only according to the product roadmap; maintain the existing feature parity priorities.
6. Compile and test in the actual Android project. Check the smallest supported widget, launcher resize, native rendering, minimum touch areas, scale/font settings and low-memory fallback.
7. Never introduce a WebView, duplicate design tokens across codebases without an explicit migration plan, or change signing identity.

References:
- Android widget style: https://developer.android.com/design/ui/mobile/guides/widgets/style
- Android widget quality: https://developer.android.com/docs/quality-guidelines/widget-quality
- Android theme guidance: https://developer.android.com/design/ui/mobile/guides/styles/themes

## Accessibility and test status

Token contrast pairs checked by script. HTML scripting syntax and key interaction state checked with a mocked DOM. A live graphical browser and physical Android device tests were not available in this environment. The Compose starter has not been compiled against the existing application. Production code must be tested in Antigravity.
