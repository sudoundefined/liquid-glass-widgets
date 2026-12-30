# Glasora `v1.4.0` — Physical Device QA Guide (All 35 Widgets + Core Flows)

> **Current status (2026-12-30):** [v1.4.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1) (code 10) is published and verified on API 34–36 at main `27b62a3`. v1.4.3 (code 11) is the next source candidate: English widget resource extraction, targeted spoken labels, and exact-binary QA evidence. No v1.4.3 Android build or device results are claimed. See [quality handoff](QUALITY_HANDOFF_V143.md). Older sections are historical.

> **Important:** Automated API 34/35/36 emulator smoke tests do **NOT** certify physical-device behavior. Run this checklist on real hardware (recommended: **Pixel Launcher**, **Samsung One UI Home**, and **Nova Launcher** on Android 14–16) before publishing to Google Play.

**Test Build:** `Glasora-v1.4.0-qa1.apk` *(pending `QA_KEYSTORE_B64` & `QA_CERT_SHA256` secrets for tagged release; latest CI artifact `17919245834` from `#51965230472`, emulator matrix `#51962158621`)* · **Package:** `com.liquidglass.widgets` · **Version:** `1.4.0` (`versionCode = 8`)

---

## Part 1 — Core Companion & System Flows

| ID | Flow | Steps | Expected Outcome | Status |
| :--- | :--- | :--- | :--- | :---: |
| `QA-APP-01` | Fresh install & onboarding | Clear storage or fresh install → complete 3-step setup → force-stop & reopen. | Welcome/onboarding completes cleanly and **never** flashes again on reopen. | Pending |
| `QA-APP-02` | Studio non-destructive draft + Undo/Redo | Place a widget → Studio → tweak opacity/blur/material → go Home without applying → return, tap `↶` / `↷` / `Discard` → tweak again & tap `Apply draft to all`. | Banner reads `Unsaved draft · live widgets unchanged`; live widget unchanged until applied; Undo/Redo holds up to 20 steps; `Discard` resets draft; `Apply draft to all` updates live widgets. | Pending |
| `QA-APP-03` | `Dynamic` accent & theme switching | Set wallpaper with warm/distinct hue → Studio accent **`Dynamic`** → switch `System`/`Dark`/`Light` pill. | Preview adopts wallpaper Material You color (not stuck on Mint); sliding pill animates smoothly. | Pending |
| `QA-APP-04` | Reactive reduced motion & large font | While app is open, set Developer Options **Animator duration scale = 0** and Display **Font size = Largest (~1.3×)**. | Carousels & pills snap instantly **without restarting app**; no clipped buttons or overlapping labels. | Pending |
| `QA-APP-05` | TalkBack & keyboard navigation | Enable TalkBack (or attach Bluetooth keyboard) → traverse Home, Library, Detail, Studio, Settings. | Logical focus order, `48dp` minimum targets, readable labels, `Left`/`Right` steps carousels. | Pending |
| `QA-APP-06` | Permission denial & coarse-only location | Open **App Info → Permissions → Location** → deny all optional permissions → browse app & refresh widgets. | **Only** Approximate location offered (no precise toggle). App runs cleanly with honest permission-required prompts. | Pending |
| `QA-APP-07` | Atomic `v3` backup & corrupt import | Export JSON backup → modify theme/collection/template/mesh → import (Merge & Replace) → try importing `{bad` JSON. | Valid `v3` (and legacy `v1`/`v2`) backup restores atomically; invalid JSON fails cleanly without wiping existing prefs. | Pending |
| `QA-APP-08` | Widget pin callback & duplicate-pin | Pin a widget via Widget Detail → **My Widgets 2.0 → Duplicate & pin** → cancel once, confirm once → remove widget from launcher → reopen Diagnostics. | Canceled pin copies nothing; confirmed duplicate copies config & content to the new owned ID; orphan overrides prune cleanly. | Pending |
| `QA-APP-09` | Reboot & timezone change | Walk a few steps, start a Pomodoro, note World Clock → reboot phone → walk more steps same day → change system timezone temporarily. | Step count preserves pre-reboot steps AND continues incrementing accurately (`carryOverSteps`); WorkManager reschedules; clocks/dates update immediately. | Pending |

---

## Part 2 — All 35 Native Widgets (Test Instructions & Expected Outcomes)

For every widget: verify **placement**, **supported resize sizes**, **readability in Dark & Light modes**, **no clipped text at 1.3× font**, and **tap action**.

### Time & Date (4)
| # | Widget (`id`) | Sizes | Test Steps | Expected Outcome |
| :-: | :--- | :--- | :--- | :--- |
| 1 | **Analog Clock** (`analog_clock`) | `2×2` | Place, wait across minute boundary, change material. | Glass dial renders cleanly; hands match system time; tap opens Clock/app. |
| 2 | **Digital Pill Clock** (`digital_pill`) | `4×1 / 4×2` | Place, resize `4×1 ↔ 4×2`, set an alarm, toggle 12h/24h. | Pill adapts cleanly; next alarm updates; 12h/24h reflects Settings. |
| 3 | **World Clock** (`world_clock`) | `4×2` | Place, wait 1 minute, check IST (`UTC+05:30`) slot. | Native `<TextClock>` ticks live; half-hour offsets accurate (`UTC+05:30`, not `+05:00`); unused slots hidden. |
| 4 | **Flip Clock & Date** (`flip_date`) | `2×2 / 4×2` | Place, open config → toggle `AUTO` / `FLIP` / `DATE`. | Mode override applies to **this instance only**; crisp flip tiles or minimal date. |

### Weather (7)
*Pre-check: Test once with manual city (zero location perm), once with Airplane Mode (offline/stale), and once with GPS enabled (coarse perm).*
| # | Widget (`id`) | Sizes | Test Steps | Expected Outcome |
| :-: | :--- | :--- | :--- | :--- |
| 5 | **Current Weather** (`current_weather`) | `2×2 / 4×1 / 4×2` | Resize all 3 sizes; switch City A → City B & refresh; go offline. | Cache invalidates on city switch (never mixes City A/B); shows honest `Live` / `Stale` / `No data` / `Permission` (never fake temps). |
| 6 | **Hourly Forecast** (`hourly_forecast`) | `4×2` | Place & refresh online, then offline. | 6-hour strip & rain % render with tabular digits; drops invalid hours rather than inventing `24°`. |
| 7 | **5-Day Forecast** (`five_day`) | `4×2 / 4×4` | Place, resize `4×2 ↔ 4×4`. | Gradient temp bars align cleanly with zero clipped day labels. |
| 8 | **UV & Air Quality** (`uv_aqi`) | `2×2 / 4×2` | Place, refresh online; verify AQI unavailable state if endpoint blocked. | Shows UV, humidity, wind, and real AQI (or `—` if unavailable, never fake `42`). |
| 9 | **Sun & Moon Arc** (`sun_moon_arc`) | `2×2 / 4×2` | Place with valid city data. | Solar arc, sunrise/sunset, and moon phase render proportionally. |
| 10 | **Rain Radar** (`rain_radar`) | `4×2` | Place, refresh in dry & rainy cities. | Hourly rain chance ring & 4h strip reflect Open-Meteo data honestly. |
| 11 | **City Compare** (`city_compare`) | `4×2` | Set 2nd city in Settings → refresh. | Dual-city temperatures & conditions side-by-side; clear prompt if 2nd city unset. |

### System & Battery (5)
| # | Widget (`id`) | Sizes | Test Steps | Expected Outcome |
| :-: | :--- | :--- | :--- | :--- |
| 12 | **Battery Rings** (`battery_rings`) | `2×2 / 4×2` | Plug/unplug charger; connect & disconnect BT earbuds. | Phone ring updates on power events; accessory shows honest unavailable (never fake `82%`) when disconnected or perm denied. |
| 13 | **Storage Gauge** (`storage_gauge`) | `2×2` | Compare used/free GB against **Android Settings → Storage**. | Matches real `StatFs` values (no fake `108/256 GB`). |
| 14 | **RAM Monitor** (`ram_monitor`) | `2×2` | Tap refresh & compare with Developer Options memory. | Reflects real `ActivityManager` values (no fake `5/12 GB`). |
| 15 | **Quick Toggles** (`quick_toggles`) | `4×1 / 4×2` | Tap Torch, Ringer, DND (before & after granting DND access), Rotate (before & after `WRITE_SETTINGS`). | Zero crashes without permissions; DND genuinely toggles on API 35/36 when granted; Torch toggles flash cleanly. |
| 16 | **Network Status** (`network_speed`) | `2×2` | Switch Wi-Fi ↔ Mobile Data ↔ Airplane Mode. | Active transport label & session bytes update accurately. |

### Health & Lifestyle (6)
| # | Widget (`id`) | Sizes | Test Steps | Expected Outcome |
| :-: | :--- | :--- | :--- | :--- |
| 17 | **Step Counter** (`step_counter`) | `2×2 / 4×2` | Deny then grant `ACTIVITY_RECOGNITION`; walk ~20 steps; reboot once. | Prompts gracefully when denied; increments live when granted; retains pre-reboot steps on same day. |
| 18 | **Water & Habit** (`water_habit`) | `2×2 / 4×2` | Check fresh state; tap `+250ml` twice & toggle habit. | Starts at `0 ml` (not fake prefill); persists across app restarts. |
| 19 | **Photo Frame** (`photo_frame`) | `2×2 / 4×4` | Open config → pick 2–3 photos via Photo Picker → add caption pill. | Zero storage permission prompt; images persist after restart & rotate cleanly. |
| 20 | **Daily Quotes** (`daily_quotes`) | `2×2 / 4×2` | Tap widget to shuffle; add custom quote via config. | Cycles smoothly; custom quote appears in deck. |
| 21 | **Event Countdown** (`countdown`) | `2×2 / 4×2` | Add event in config (`10` days ahead) → verify pill & day math. | Shows exact days remaining & progress pill; updates after date change. |
| 22 | **4-7-8 Breathing** (`breathing`) | `2×2` | Tap through inhale/hold/exhale cue cycle. | Visual ring cycles cleanly; no medical claims displayed. |

### Smart Utility (5)
| # | Widget (`id`) | Sizes | Test Steps | Expected Outcome |
| :-: | :--- | :--- | :--- | :--- |
| 23 | **Calculator** (`calculator`) | `4×4` | Compute `12.5 × 4 =`, clear, divide by `0`. | Accurate arithmetic; division by zero handled cleanly without crash. |
| 24 | **Screen Time** (`screen_time`) | `2×2 / 4×2` | Check before & after granting Usage Access. | Clean permission prompt when denied; real ring + top 3 apps when granted. |
| 25 | **Data Usage** (`data_usage`) | `2×2 / 4×1 / 4×2` | Resize all 3 sizes; check with & without Usage Access. | Honest empty/perm state; accurate Wi-Fi vs mobile totals when granted. |
| 26 | **Currency & Units** (`currency_unit`) | `2×2 / 4×2` | Fetch pair online; switch to unfetched pair in Airplane Mode; toggle unit converter mode. | Real cached rate or `Rate unavailable` (never fake `0.0119`/`84.0`); converter mode override persists. |
| 27 | **Shortcuts Dock** (`shortcuts_dock`) | `4×1` | Tap Phone, Camera, Web, Studio pills. | Each pill opens its expected system app or Glasora Studio. |

### Productivity, Smart & Custom (8)
| # | Widget (`id`) | Sizes | Test Steps | Expected Outcome |
| :-: | :--- | :--- | :--- | :--- |
| 28 | **Glasora Stack** (`smart_stack`) | `4×2` | Place **2 instances**; tap next/prev independently; view Quote slide. | Each instance tracks its own slide; Quote slide shows quote glyph (not clock dial); honest weather/battery `DataState`. |
| 29 | **Tasks Checklist** (`tasks`) | `2×2 / 4×2` | Place **2 instances**; edit Task 1–3 on Widget 1 via config; check off Task 1. | Separate tasks & check states per instance; persists across reboot. |
| 30 | **Glass Notes** (`notes`) | `2×2 / 4×2` | Place **2 instances**; edit Note 1–3 on Widget 1; tap to cycle. | Separate notes & index per instance; persists across reboot. |
| 31 | **Pomodoro Focus** (`pomodoro`) | `4×2` | Place **2 instances**; start Widget 1 (leave Widget 2 idle); let timer expire. | Widget 1 counts independently via `elapsedRealtime`; completion worker refreshes state; Widget 2 stays idle. |
| 32 | **Agenda Shortcut** (`agenda`) | `2×2 / 4×2` | Place & tap card. | Accurate date card; opens Calendar app with zero calendar permissions. |
| 33 | **Expense Ring** (`expense_ring`) | `4×2` | Change currency in Settings → log expense on widget. | Ring & currency symbol update dynamically; persists locally. |
| 34 | **Media Controls** (`media_player`) | `4×2` | Start Spotify/YouTube Music → tap Play/Pause, Next, Prev. | Dispatches media key events reliably via `AudioManager` with zero notification-listener perm. |
| 35 | **Custom Card** (`custom_builder`) | `2×2 / 4×2` | Configure title/metric/kicker/tap action in Custom Builder; test Text Scale `90%/100%/110%`. | Renders template live; tap action fires; text scale applies cleanly without clipping. |

## v1.3.3 candidate addendum (pending)

See [RELEASE_READINESS_V133.md](RELEASE_READINESS_V133.md). A successful bound
AppWidgetHost instrumentation run is **not** Pixel/One UI/Nova device approval.
Record device/launcher version, actual APK hash and signer, Android API and
`adb shell getconf PAGE_SIZE` (16384 required for 16 KB runtime evidence).
Verify real multi-instance placement/resize/pin, reboot/timezone, TalkBack and
actual rendered contrast. A different QA certificate prevents in-place upgrade;
never uninstall a user's existing app as an automated test workaround.
