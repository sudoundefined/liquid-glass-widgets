# Glascend — Brand guidelines (candidate)

> **Current status:** v1.4.2 (code 10) is a source-only quality candidate based on main after the merged v1.4.1 branding release. v1.4.1-qa1 is the published historical QA baseline; older PR, candidate and CI statements below are historical, not v1.4.2 results. See [production readiness](PRODUCTION_READINESS_V142.md).

**App name:** Glascend · **Play Store:** Glascend: Glass Widgets · **Tagline:** Elevate your everyday.

Privacy-first native Android home-screen personalization studio. Use the user-supplied faceted prism as the visual identity; never stretch, recolor, or add rounded corners to the Play Store square. Keep the wordmark legible.

| Color | Hex | Purpose |
|---|---|---|
| Midnight | #101827 | Brand backplate and splash |
| Glacier | #95E5FF | Highlights |
| Sapphire | #3478E5 | Supporting accent |
| Iris | #A18AF8 | Supporting accent |

The supplied outlined Jost wordmark is for brand lockups, not app UI typography. Retain the Prismatic UI Kit (Manrope + Roboto Flex), Material 3 light/dark and dynamic color. Do not force marketing colors onto widget text.

## Feature naming and typography

| Product surface | Name |
|---|---|
| Optical material editor | Glascend Studio |
| Simulated layout planner | Glascend Compose |
| Rotating smart widget | Glascend Stack |
| Theme and preset manager | Glascend Themes |
| Curated setups | Collections |
| Night clock | Glascend Bedside |
| Planned paid tier (disabled) | Glascend Pro |

Use functional descriptors with branded feature names. Continue the existing UI kit: Manrope display 600–700, Roboto Flex body 400, labels 600, tabular values, system sans-serif for RemoteViews. Keep existing on-device dynamic colors and contrast protection; require actual rendered pixel contrast checks before publication.

## Identity assets
- `brand/glascend/svg/` editable masters; `brand/glascend/png/` marketing lockups.
- `brand/glascend/Jost-OFL.txt`: supplied SIL OFL notice.
- `app/src/main/res/mipmap-anydpi/ic_glascend*.xml`: adaptive and monochrome launcher definitions (minSdk 34). Density-specific raster layers and legacy fallbacks supplied.
- `app/src/main/res/drawable/ic_glascend_tile.xml`: dedicated single-color Quick Settings icon.
- `play_store/glascend-play-store-512.png`: supplied 512-square store asset.
- `brand/glascend/preview/`: design previews, not actual device screenshots.

## Compatibility and release
Preserve `com.liquidglass.widgets`, provider FQCNs, preferences, profile schema `glasora-widget-profile`, existing billing product IDs, pin URI scheme, work names and signing certificates. Older release names and user-authored content are not rewritten. Internal legacy symbol/resource names may remain.

Glascend is a proposed production identity; owner approval, trademark clearance and Play Store search, support contact, public privacy policy, real screenshots and feature graphic remain launch gates. Candidate v1.4.1/versionCode 9 requires fresh build, lint, Android unit tests, signing checks and API 34–36 QA. Do not publish a release from static verification alone.
