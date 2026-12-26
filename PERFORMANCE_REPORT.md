# Glasora `v1.3` — Performance & Footprint Report

**Comparison Baseline:** `v1.2.0` (`main` @ `c535263`, CI `#51906075046`)  
**Measured Build:** `v1.3.0-qa1` (`feat/v1.3-personalization` @ `9675326`, CI `#51908815104`)

---

## 1. Quantitative Delta (`v1.2` → `v1.3`)

| Metric | `v1.2.0` Baseline | `v1.3.0-qa1` | Delta | Gate |
| :--- | ---: | ---: | ---: | :---: |
| **Debug QA APK Size** | `66,342,727` B | `66,817,863` B | `+475,136` B (**`+0.72%`**) | **PASS** |
| **Registered Widget Providers** | `35` | `35` | `0` | **PASS** |
| **Lint Issues (`lintDebug`)** | `198` W / `0` I / `0` E | `198` W / `0` I / `0` E | **`0` new** | **PASS** |
| **Kotlin Compiler Warnings** | `0` | `0` | `0` | **PASS** |
| **New Gradle Dependencies** | — | **`0` added** (no Room / kapt / KSP / image libs) | `0` | **PASS** |
| **New Background Workers** | — | **`0` added** | `0` | **PASS** |
| **New Runtime Permissions** | — | **`0` added** | `0` | **PASS** |
| **Preview Network Activity** | `0` | `0` (all previews local) | `0` | **PASS** |

---

## 2. Memory & Caching Architecture

| Cache | Bound | Eviction / Safety |
| :--- | :--- | :--- |
| `GlassBitmapCache` | **`12 MB` LRU** | Evicts on `ComponentCallbacks2.onTrimMemory` (`>= 20` halves, `>= 40` quarter, `>= 60` clears); skips items `> 3 MB`; key now includes `smartContrastEnabled`, `highContrastGlass`, `customMeshSpecId`. |
| `ProceduralWallpaperGenerator` | **`16 MB` LRU** | Preview-sized bitmaps only (`<= 720×1600`); full-resolution `1080×2400` exports/applies render fresh and recycle immediately on `Dispatchers.IO`. |
| `SmartContrastEngine` | **`128` entries LRU** | Pure integer/double `ContrastDecision` objects (~6 KB max heap). Zero Bitmap retention. |
| **Photo Picker Extraction** | `<= 320 px` decoded software bitmap | `ImageDecoder.setTargetSize()` downsamples before sparse row sampling and immediately calls `bmp.recycle()` off the main thread. |
| **Wallpaper Studio Preview** | `360 × 620 px`, `45 ms` debounce | Off-main-thread `Dispatchers.Default`; prevents jank during node drags and intensity/softness slider scrubs. |
| **Glass Studio Sliders** | Draft-only (`StudioViewModel`) | Zero `refreshAllWidgets()` broadcasts during slider movement; live widgets refresh only when user explicitly taps **Apply**. |

---

## 3. Unmeasured (Requires Physical Hardware)

Cold-start TTID/TTFD milliseconds, Compose frame-jank percentages (Perfetto / Macrobenchmark), peak PSS heap on low-RAM Android 14 devices, and battery drain over 24 hours have **not** been benchmarked on physical hardware and should be captured during physical-device QA (`PHYSICAL_DEVICE_QA.md`).
