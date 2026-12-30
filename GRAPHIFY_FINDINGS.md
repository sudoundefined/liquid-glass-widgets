# Graphify Knowledge Graph Findings

**Generated:** 2026-12-30  
**Repository:** `liquid-glass-widgets`  
**Build Type:** Full initial build (no prior `graphify-out/` directory existed)

## Outputs

- [graph.html](graphify-out/graph.html) — Interactive graph visualization (open in any browser, no server needed)
- [GRAPH_REPORT.md](graphify-out/GRAPH_REPORT.md) — Full generated audit report (community listings, hubs, and metrics)
- [graph.json](graphify-out/graph.json) — Raw GraphRAG-ready graph data
- [manifest.json](graphify-out/manifest.json) — Baseline manifest for future incremental `/graphify update` runs

## Summary Metrics

| Metric | Value |
| --- | --- |
| Corpus files extracted | 238 (~142,545 words) |
| Code files (AST) | 147 (`.kt`: 120, `.py`: 12, `.sh`: 7, `.kts`: 3, `.yml`: 2, `.java`: 2, `.json`: 1) |
| Document files (semantic) | 34 (`.md`, `.txt`, `.html`) |
| Image files (semantic/vision) | 57 (`.png`, `.svg`) |
| Sensitive files skipped | 1 |
| Unclassified files | 108 of 346 seen (31% — `.xml`: 102, `.ttf`: 2, `.properties`: 2) |
| Graph nodes | 2,264 |
| Graph edges | 6,838 |
| Communities | 126 (71 major, 55 thin with <3 nodes) |
| Hyperedges | 12 |
| Import cycles | None detected |
| Extraction confidence | 96% `EXTRACTED` · 4% `INFERRED` (258 edges, avg confidence 0.87) · 0% `AMBIGUOUS` |
| External API token cost | 0 input · 0 output (`GEMINI_API_KEY` / `GOOGLE_API_KEY` unset; semantic extraction ran via host subagents) |

## God Nodes (Core Abstractions)

Most connected nodes across the codebase:

1. `GlassPreferencesRepository` — 240 edges *(betweenness centrality: 0.182)*
2. `GlassStyleConfig` — 174 edges *(betweenness centrality: 0.139)*
3. `BaseGlassWidgetProvider` — 95 edges
4. `GlassPalette` — 93 edges
5. `WeatherRepository` — 54 edges
6. `GlassMaterial` — 50 edges *(betweenness centrality: 0.048)*
7. `LiquidGlassAppRoot()` — 49 edges
8. `WidgetConfigOverride` — 42 edges
9. `SystemStatsProvider` — 41 edges
10. `MyWidgetsScreen()` — 38 edges

## Surprising Connections

Cross-document and cross-layer inferred relationships surfaced by the graph:

- **`Separated Refresh / Fetch / Render Timestamps`** —`semantically_similar_to`→ **`Zero Fabricated Data & Five-State DataState Contract`** `[INFERRED]`  
  `V1_3_1_COMPLETION_REPORT.md` → `docs/archive/V1_2_REGRESSION_REPORT.md`
- **`PortableWidgetProfile (Strict Versioned JSON)`** —`semantically_similar_to`→ **`Atomic v2 Backup & Restore Baseline`** `[INFERRED]`  
  `V140_ARCHITECTURE_HANDOFF.md` → `docs/archive/V1_2_REGRESSION_REPORT.md`
- **`Glasora Smart Contrast (WCAG 2.1 Scrim Solver)`** —`semantically_similar_to`→ **`Native RemoteViews & System Corner-Radius Rules`** `[INFERRED]`  
  `docs/archive/V1_3_IMPLEMENTATION_REPORT.md` → `design-reference/prismatic-ui-kit/README.md`
- **`Google Play Store Listing & Asset Specs (Glascend v1.4.2)`** —`references`→ **`Frozen 35 Native Widget Provider Catalog`** `[INFERRED]`  
  `play_store/PLAY_STORE_LISTING.md` → `UPDATED_WIDGET_PARITY_REPORT.md`
- **`Frozen 35 Native Widget Provider Catalog`** —`conceptually_related_to`→ **`v1.3 Per-Instance Support Matrix (35 Widgets)`** `[INFERRED]`  
  `UPDATED_WIDGET_PARITY_REPORT.md` → `docs/archive/WIDGET_PARITY_REPORT.md`

## Hyperedges (Group Relationships)

1. **Release Verification & Signing Pipeline** `[INFERRED 0.95]` — signing separation, production workflow, exact artifact gate, bound widget host, historical upgrade, strict 16 KB runtime check.
2. **Privacy-First Input & Data Hardening Stack** `[INFERRED 0.85]` — permissions audit, HTTP hardening, `SafeImageDecoder`, Backup v3, builder/collection validators, mesh sanitization.
3. **Optical Glass Rendering, Caching & Contrast System** `[INFERRED 0.95]` — optical glass engine, `GlassBitmapCache`, wallpaper cache, smart contrast cache, Mesh Wallpaper Studio.
4. **Bounded Glass Rendering & Memory Safety Pipeline** `[INFERRED 0.95]` — `GlassBitmapCache`, `FastStackBlur`, `BitmapCacheTrimPolicy`, `SafeImageDecoder`.
5. **Bundled Open Font License Typography Stack** `[INFERRED 0.85]` — Prismatic font pairing, Manrope OFL, Roboto Flex OFL, Jost OFL.
6. **Google Play Release, Legal & Signing Gates** `[INFERRED 0.85]` — release blockers, Play Data Safety, Privacy Policy third-party APIs, QA signing gate.
7. **Glascend Logo & Prism Mark Variant Family** `[EXTRACTED 1.00]` — prism, monochrome prism, light/dark/black/white logo lockups.
8. **Glascend Android Adaptive & Legacy Launcher Icon Set** `[EXTRACTED 1.00]` — adaptive background/foreground/monochrome SVGs and legacy round/square icons.
9. **Glascend Brand System Showcase & Store Presence** `[INFERRED 0.95]` — preview brand sheet, identity, color palette, prism gradient system, Play Store 512px icon.
10. **Glascend Adaptive Icon Foreground & Background Layers** `[EXTRACTED 1.00]` — `xxxhdpi` background/foreground layers and adaptive icon system.
11. **Glascend Composite Launcher Icons (Squircle & Round)** `[EXTRACTED 1.00]` — `ic_glascend` and `ic_glascend_round` launcher icon family.
12. **Liquid Glass Default Launcher Icons & Foreground Artwork** `[EXTRACTED 1.00]` — `ic_launcher_foreground_art`, `ic_launcher`, and `ic_launcher_round` legacy icon family.

## Key Asset & Brand Findings

- **Dual launcher icon families:** `ic_glascend_*` features a faceted ascending cyan/blue/violet crystal prism mark over a radial navy gradient (`#182D55` → `#101D3D` → `#080F24`), while `ic_launcher*` and `play_store/glasora_icon_512.png` depict the legacy overlapping frosted glass tiles (cyan over violet/lavender).
- **Brand identity:** Glascend uses tagline `"Elevate your everyday."`, Jost typography (plus Manrope & Roboto Flex in the Prismatic UI Kit), and palette Midnight (`#101827`), Glacier (`#95E5FF`), Sapphire (`#3478E5`), and Iris (`#A18AF8`).

## Knowledge Gaps & Structural Notes

- **Weakly connected / isolated nodes:** 203 isolated symbol nodes (572 total nodes with ≤1 connection including file, concept, and rationale nodes) — e.g., `FREE`, `PRO`, `ANNUAL`, `LIFETIME`, `INSTANCE_OVERRIDE`.
- **Omitted thin communities:** 55 communities have fewer than 3 nodes (mostly standalone scripts, Gradle files, or small enums).
- **Low-cohesion communities worth reviewing:**
  - `Widget Catalog & Compose UI` (cohesion: `0.125`)
  - `Wallpaper Generator & Composer Slots` (cohesion: `0.090`)

## Suggested Questions to Explore

1. **Why does `GlassPreferencesRepository` bridge 46+ communities** across widgets, repositories, WorkManager workers, receivers, and Compose screens? *(betweenness centrality: `0.182`)*
2. **Are the 6 inferred relationships involving `GlassPreferencesRepository`** (such as with `.onReceive()` and `.doWork()`) accurate in the source code?
3. **Why does `GlassStyleConfig` connect `Glass Preferences Core Repository` to 41 other communities?** *(betweenness centrality: `0.139`)*
4. **Why does `GlassMaterial` connect `Glass Material Presets & Config` to 20 other communities?** *(betweenness centrality: `0.048`)*
5. **What connects `FREE`, `PRO`, and `ANNUAL`** to the rest of the system (currently isolated / weakly connected)?
6. **Should `Widget Catalog & Compose UI` (`0.125` cohesion) and `Wallpaper Generator & Composer Slots` (`0.090` cohesion)** be split into smaller, more focused modules?

## Build Warnings & Diagnostics

- **AST partial parse:** `app/src/main/java/com/liquidglass/widgets/studio/WidgetConfigActivity.kt` had a syntax error region at line 129 (4 symbols extracted).
- **Empty AST files:** `build.gradle.kts` and `settings.gradle.kts` yielded no symbols.
- **Graph health diagnostic:** `1,562 dangling-endpoint edges`, `26 self-loop edges`, `727 collapsed (directed) edges`, and `744 collapsed (undirected) edges`. Most are expected Kotlin/framework type references (e.g., `Color`, `Flow`) and repeated YAML CI keys (`steps.name`).
- **Missing extractor coverage:** 102 `.xml` files (layouts, manifests, widget provider XMLs, resources) are not parsed by Graphify's extractors.
- **Tooling note:** `graphify export html` auto-refreshed the installed `graphify` skill from `0.9.18` to `0.9.131` (backups saved as `SKILL.md.bak`).

## Next Steps

- Run `/graphify query "<question>"` to trace any dependency path (e.g. `GlassPreferencesRepository` or `GlassStyleConfig`).
- Run `/graphify update` after future code or doc changes to incrementally re-extract only modified files using `graphify-out/manifest.json`.
