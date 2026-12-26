# Glasora `v1.3.1` — Updated Widget Parity & Native Capabilities Report

- **Frozen Native Provider Count:** **`35` (`34/34` Java parity + `custom_builder`)**
- **Package ID:** `com.liquidglass.widgets` (preserved) · **Zero new providers added in `v1.3.1`**
- **Verified Commit:** `419204a` (`v1.3.1-qa1`, `versionCode = 5`)

| # | Widget ID | Category | Sizes | Data / Perms | `v1.3.1` Native Multi-Instance & Verification Notes |
| :-: | :--- | :--- | :--- | :--- | :--- |
| 1 | `analog_clock` | Time | `2×2` | Local · Zero | Type-default & mesh inheritance (`BaseGlassWidgetProvider`), render ts |
| 2 | `digital_pill` | Time | `4×1 / 4×2` | Local · Zero | Type-default inheritance verified by unit test (`V131RegressionTest`) |
| 3 | `world_clock` | Time | `4×2` | Local (`TextClock`) · Zero | Live `<TextClock>`, accurate UTC offsets, type-default & mesh inheritance |
| 4 | `flip_date` | Time | `2×2 / 4×2` | Local · Zero | `AUTO`/`FLIP`/`DATE` override, type-default & mesh inheritance |
| 5 | `current_weather` | Weather | `2×2 / 4×1 / 4×2` | Open-Meteo · Optional Coarse | **Verified multi-city geocoding + isolated per-instance cache + deduplicated worker sync + honest `DataState` badge** |
| 6 | `hourly_forecast` | Weather | `4×2` | Open-Meteo · Optional Coarse | Shared `locationKey` cache, honest `DataState`, type-default inheritance |
| 7 | `five_day` | Weather | `4×2 / 4×4` | Open-Meteo · Optional Coarse | Shared `locationKey` cache, honest `DataState`, type-default inheritance |
| 8 | `uv_aqi` | Weather | `2×2 / 4×2` | Open-Meteo/CAMS · Optional Coarse | Shared `locationKey` cache, honest `DataState`, type-default inheritance |
| 9 | `sun_moon_arc` | Weather | `2×2 / 4×2` | Open-Meteo · Optional Coarse | Shared `locationKey` cache, honest `DataState`, type-default inheritance |
| 10 | `rain_radar` | Weather | `4×2` | Open-Meteo · Optional Coarse | Shared `locationKey` cache, honest `DataState`, type-default inheritance |
| 11 | `city_compare` | Weather | `4×2` | Open-Meteo · Optional Coarse | Dual-city global + secondary location sync |
| 12 | `battery_rings` | System | `2×2 / 4×2` | BatteryManager · Optional BT | Honest `On-device` / `Phone only` badge (no premature `Live`), type-default inheritance |
| 13 | `storage_gauge` | System | `2×2` | StatFs · Zero | Honest `On-device` badge, type-default inheritance |
| 14 | `ram_monitor` | System | `2×2` | ActivityManager · Zero | Honest `On-device` badge, type-default inheritance |
| 15 | `quick_toggles` | System | `4×1 / 4×2` | System · Optional DND/Write | API 35+ safe `ToggleResult`, type-default inheritance |
| 16 | `network_speed` | System | `2×2` | TrafficStats · Zero | Honest delta baseline, type-default inheritance |
| 17 | `step_counter` | Health | `2×2 / 4×2` | `TYPE_STEP_COUNTER` · Optional Activity | Reboot-safe baseline (`-1L`), permission badge |
| 18 | `water_habit` | Health | `2×2 / 4×2` | Local (`0 ml` default) · Zero | Zero fabricated defaults, type-default inheritance |
| 19 | `photo_frame` | Health | `2×2 / 4×4` | Photo Picker · Zero | **Hardened `SafeImageDecoder` (`content://`-only, dynamic `inSampleSize`, bounded decode, recycle)** |
| 20 | `daily_quotes` | Health | `2×2 / 4×2` | Local · Zero | Custom quotes deck, type-default inheritance |
| 21 | `countdown` | Health | `2×2 / 4×2` | Local · Zero | Per-instance `countdownId`, type-default inheritance |
| 22 | `breathing` | Health | `2×2` | Local · Zero | Interactive 4-7-8 phase, type-default inheritance |
| 23 | `calculator` | Utility | `4×4` | Local · Zero | Stateful calc engine, type-default inheritance |
| 24 | `screen_time` | Utility | `2×2 / 4×2` | UsageStats · Optional Usage Access | Honest permission state, type-default inheritance |
| 25 | `data_usage` | Utility | `2×2 / 4×1 / 4×2` | NetworkStats · Optional Usage Access | Honest permission state, type-default inheritance |
| 26 | `currency_unit` | Utility | `2×2 / 4×2` | Frankfurter v2 / er-api · Zero | Per-instance `converterMode`, type-default inheritance |
| 27 | `shortcuts_dock` | Utility | `4×1` | Local (`<queries>`) · Zero | Minimal `<queries>` intents, type-default inheritance |
| 28 | `smart_stack` | Custom | `4×2` | Multi-source · Zero | Per-instance slide order/index, cloned safely on confirmed Duplicate & pin |
| 29 | `tasks` | Productivity | `2×2 / 4×2` | Local · Zero | **Intentional Clear All + honest `TASKS · EMPTY` state**, per-instance list |
| 30 | `notes` | Productivity | `2×2 / 4×2` | Local · Zero | **Intentional Clear All + honest `GLASS NOTE · EMPTY` state**, empty-safe cycling |
| 31 | `pomodoro` | Productivity | `4×2` | Local (`elapsedRealtime`) · Zero | Per-instance timer + completion worker; cloned instances start paused |
| 32 | `agenda` | Productivity | `2×2 / 4×2` | Local (`<queries>`) · Zero | Minimal `<queries>` intent, type-default inheritance |
| 33 | `expense_ring` | Productivity | `4×2` | Local (ISO currency) · Zero | Daily budget ring, type-default inheritance |
| 34 | `media_player` | Custom | `4×2` | AudioManager (`<queries>`) · Zero | Media key dispatch, type-default inheritance |
| 35 | `custom_builder` | Custom | `2×2 / 4×2` | Builder 2.0 Schema · Zero | **Native `RemoteViews` V2 block renderer** (all 9 block types, H/V layouts, alignment, padding, spacing, typography, progress bar, live `TextClock`, safe `content://` photos, material/accent overrides — no `toLegacyV1()` primary path) |

## Verification Scope Note
- **Verified (Unit / CI / Emulator):** All 35 providers registered in merged manifest (`aapt2`) and on API 34/35/36 emulators (`pm query-receivers`), `0` fatal crashes, `0` ANRs, `71/71` unit tests pass.
- **Pending (Physical Device / Launcher QA):** Real drag-resize, launcher-sent `WidgetPinReceiver` callbacks, visual contrast on third-party wallpapers, TalkBack traversal, and hardware sensors (Bluetooth battery / step counter).
