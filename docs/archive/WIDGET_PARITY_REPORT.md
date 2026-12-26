# Glasora `v1.3` — Widget Parity & Multi-Instance Report

**Frozen Native Provider Count:** **`35` (`34/34` Java parity + `custom_builder`)**  
**Package ID:** `com.liquidglass.widgets` · **Zero new providers added in `v1.3`** (all 35 existing `AppWidgetProvider` component identities preserved).

| # | Widget ID | Category | Sizes | Data / Perms | Multi-Instance Support (`v1.3`) |
| :-: | :--- | :--- | :--- | :--- | :--- |
| 1 | `analog_clock` | Time | `2×2` | Local · Zero | Style/contrast/label/text scale |
| 2 | `digital_pill` | Time | `4×1 / 4×2` | Local · Zero | Style/contrast/label/text scale |
| 3 | `world_clock` | Time | `4×2` | Local (`TextClock`) · Zero | Style/contrast/label/text scale + `worldZones` override field |
| 4 | `flip_date` | Time | `2×2 / 4×2` | Local · Zero | Style/contrast/label + `AUTO`/`FLIP`/`DATE` override |
| 5 | `current_weather` | Weather | `2×2 / 4×1 / 4×2` | Open-Meteo · Optional Coarse | Style/contrast/label + `instanceCityName` + per-instance weather cache API |
| 6 | `hourly_forecast` | Weather | `4×2` | Open-Meteo · Optional Coarse | Style/contrast/label + shared `locationKey` cache |
| 7 | `five_day` | Weather | `4×2 / 4×4` | Open-Meteo · Optional Coarse | Style/contrast/label + shared `locationKey` cache |
| 8 | `uv_aqi` | Weather | `2×2 / 4×2` | Open-Meteo/CAMS · Optional Coarse | Style/contrast/label + shared `locationKey` cache |
| 9 | `sun_moon_arc` | Weather | `2×2 / 4×2` | Open-Meteo · Optional Coarse | Style/contrast/label + shared `locationKey` cache |
| 10 | `rain_radar` | Weather | `4×2` | Open-Meteo · Optional Coarse | Style/contrast/label + shared `locationKey` cache |
| 11 | `city_compare` | Weather | `4×2` | Open-Meteo · Optional Coarse | Style/contrast/label + dual-city config |
| 12 | `battery_rings` | System | `2×2 / 4×2` | BatteryManager · Optional BT | Style/contrast/label |
| 13 | `storage_gauge` | System | `2×2` | StatFs · Zero | Style/contrast/label |
| 14 | `ram_monitor` | System | `2×2` | ActivityManager · Zero | Style/contrast/label |
| 15 | `quick_toggles` | System | `4×1 / 4×2` | System · Optional DND/Write | Style/contrast/label (API 35+ safe `ToggleResult`) |
| 16 | `network_speed` | System | `2×2` | TrafficStats · Zero | Style/contrast/label |
| 17 | `step_counter` | Health | `2×2 / 4×2` | `TYPE_STEP_COUNTER` · Optional Activity | Style/contrast/label |
| 18 | `water_habit` | Health | `2×2 / 4×2` | Local (`0 ml` default) · Zero | Style/contrast/label |
| 19 | `photo_frame` | Health | `2×2 / 4×4` | Photo Picker · Zero | Style/contrast/label + per-instance `photoUris` & caption |
| 20 | `daily_quotes` | Health | `2×2 / 4×2` | Local · Zero | Style/contrast/label + custom quotes |
| 21 | `countdown` | Health | `2×2 / 4×2` | Local · Zero | Style/contrast/label + per-instance `countdownId` |
| 22 | `breathing` | Health | `2×2` | Local · Zero | Style/contrast/label |
| 23 | `calculator` | Utility | `4×4` | Local · Zero | Style/contrast/label |
| 24 | `screen_time` | Utility | `2×2 / 4×2` | UsageStats · Optional Usage Access | Style/contrast/label |
| 25 | `data_usage` | Utility | `2×2 / 4×1 / 4×2` | NetworkStats · Optional Usage Access | Style/contrast/label |
| 26 | `currency_unit` | Utility | `2×2 / 4×2` | Frankfurter v2 / er-api · Zero | Style/contrast/label + per-instance `converterMode` |
| 27 | `shortcuts_dock` | Utility | `4×1` | Local (`<queries>`) · Zero | Style/contrast/label |
| 28 | `smart_stack` | Custom | `4×2` | Multi-source · Zero | **Independent per-instance slide order & index** |
| 29 | `tasks` | Productivity | `2×2 / 4×2` | Local · Zero | **Independent per-instance 3-item editable checklist** |
| 30 | `notes` | Productivity | `2×2 / 4×2` | Local · Zero | **Independent per-instance 3-note editable deck** |
| 31 | `pomodoro` | Productivity | `4×2` | Local (`elapsedRealtime`) · Zero | **Independent per-instance timer + completion worker** |
| 32 | `agenda` | Productivity | `2×2 / 4×2` | Local (`<queries>`) · Zero | Style/contrast/label |
| 33 | `expense_ring` | Productivity | `4×2` | Local (ISO currency) · Zero | Style/contrast/label |
| 34 | `media_player` | Custom | `4×2` | AudioManager (`<queries>`) · Zero | Style/contrast/label |
| 35 | `custom_builder` | Custom | `2×2 / 4×2` | Builder 2.0 Schema · Zero | **Per-instance `customTemplateId` + declarative V2 templates + text scale** |

> **Honest Scope Note:** `instanceCityName` & `widgetWeatherCache(id)` are persisted in `v1.3` for My Widgets 2.0 / WidgetConfigActivity, while automatic per-instance geocoding + background multi-city WorkManager fan-out for separate `CurrentWeatherWidget` instances remains a clean `v1.3.1` follow-up (currently `WeatherRepository` fetches global city + secondary city without adding extra background workers).
