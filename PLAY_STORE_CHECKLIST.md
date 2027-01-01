# Glascend — Google Play Store launch checklist

> **QA baseline · 1 January 2027** — [v1.4.4-hotfix.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.2-qa1) (code 18, `df95613`) passed fresh, permission and 17 → 18 upgrade tests on Android 14–16 with 4 KB pages. **Source candidate** `1.4.4-hotfix.3` (code 19) needs new Android evidence. See [QA instructions](QUICK_SETUP_QA.md).

**Working Brand:** Glascend (`Glascend: Glass Widgets`) — **pending owner approval & trademark clearance**
**Package ID** `com.liquidglass.widgets` · **Target SDK** 36 · **Code 18** ZIP and ELF alignment passed. The emulator runs used 4096-byte pages. A 16 KB runtime check is still pending.

---

## A. Brand, Legal & Licensing Blockers

- [ ] **Owner approval of final brand name** (`Glascend` / `Glascend: Glass Widgets`).
- [ ] **Trademark & Play Store availability search** on IP India, USPTO, EUIPO, WIPO Global Brand Database (Classes 9 & 42) and live Google Play title search.
- [ ] **Open-Meteo commercial licensing decision:** Free tier is **non-commercial only** (`<10,000` req/day). Choose one before commercial launch or monetization:
  - [ ] Purchase Open-Meteo commercial API subscription (`customer-api.open-meteo.com`), **or**
  - [ ] Keep app strictly free/non-commercial until commercial weather provider is wired.
- [x] **Third-party attributions verified in app & listing:**
  - [x] Open-Meteo (CC BY 4.0) + CAMS ENSEMBLE in `DataState.kt` (`ExternalApiInfo`), `PRIVACY_POLICY.md`, `PLAY_STORE_LISTING.md`.
  - [x] *"Rates By Exchange Rate API"* (`open.er-api.com`) + Frankfurter v2 (`api.frankfurter.dev`, MIT / ECB reference rates).
  - [x] SIL OFL 1.1 license texts bundled (`assets/licenses/MANROPE_OFL.txt`, `ROBOTOFLEX_OFL.txt`).
- [ ] **Monetization gate:** Keep `Glascend Pro` paid features disabled (`LocalPreviewBillingBridge`, `isPlayBillingConnected = false`) until Open-Meteo licensing and Google Play Billing SDK integration are completed.

## B. Privacy & Play Console Declarations

- [ ] **Replace placeholder support email** in [play_store/PRIVACY_POLICY.md](play_store/PRIVACY_POLICY.md).
- [ ] **Host `PRIVACY_POLICY.md` at a public HTTPS URL** (e.g., GitHub Pages) and link it in Play Console.
- [ ] **Data Safety Form** (using verified table in [play_store/PLAY_STORE_LISTING.md](play_store/PLAY_STORE_LISTING.md)):
  - [ ] Approximate Location (optional, HTTPS to Open-Meteo); determine provider retention and correct Data Safety declarations; do not assume ephemeral processing.
  - [x] Precise Location: Not collected / Not shared (`ACCESS_FINE_LOCATION` removed).
  - [x] Ads / Analytics / Accounts: None.
  - [x] Encryption in transit: Yes (`usesCleartextTraffic="false"`).
- [ ] **Health Apps Declaration:** Select **Activity & Fitness** (on-device `TYPE_STEP_COUNTER` & manual Water/Habit tracker; `4-7-8 Breathing` is a non-medical visual cue; **Health Connect NOT used**).
- [ ] **Content Rating & Target Audience:** Complete IARC questionnaire (13+ / General Audience, no ads, no live IAP in source candidate).
- [ ] **App Access Instructions:** Explain no login required; all optional permissions can be skipped (verified manual city search works without location).

## C. Store Assets

- [x] **App Icon (`512 × 512` PNG):** `play_store/glascend-play-store-512.png` (`189,874` B).
- [x] **Adaptive & Monochrome Launcher Icons:** `res/mipmap-anydpi/`.
- [x] **Store Copy (Title, Short, Full Description):** Drafted in [play_store/PLAY_STORE_LISTING.md](play_store/PLAY_STORE_LISTING.md).
- [ ] **Feature Graphic (`1024 × 500` PNG/JPEG):** Create hero banner showing 3–4 Glascend widgets + tagline *"Elevate your everyday."*
- [ ] **Phone Screenshots (2–8 × `1080 × 2400`):** Capture real-device screenshots (Home screen, Studio draft, Widget Library, Widget Detail, Collections, Wallpaper Studio, Per-widget config, Bedside Mode, Permission Center).

## D. Production Signing, Build & Testing

- [ ] **Generate production upload keystore** offline (do NOT commit keystore to git; never reuse debug keys).
- [ ] **Configure protected production-signing environment:** `RELEASE_KEYSTORE_B64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`, `RELEASE_CERT_SHA256`, `QA_CERT_SHA256`; set public `PRIVACY_POLICY_URL`, `SUPPORT_EMAIL`, `BUNDLETOOL_SHA256`, and `PRODUCTION_BASELINE_SHA256` variables. Local builds use `RELEASE_STORE_FILE`.
- [ ] Verify in-app About & Privacy links on the release build and keep provider legal decisions in the launch record.
- [ ] **Run all three stable-signed matrices on the final commit, including the pinned historical upgrade, and review 16 KB runtime evidence.** Manually dispatch production-candidate on main, then inspect signed AAB, signer pin, manifest parity, bundletool validation, ELF and 16 KB configuration. Artifact only; do not publish until approval.
- [ ] **Enroll in Google Play App Signing** and upload signed `.aab` to **Internal / Closed Testing**.
- [ ] **Complete Physical Device QA Matrix** ([PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md)) across Pixel, One UI, and Nova launchers (Android 14–16).
- [ ] **Closed Testing Requirement:** If publishing from a personal Google Play developer account, run **12 testers opted in for 14 consecutive days**.
- [ ] **Review final merged `.aab` manifest & R8 shrinking** (confirm no stripped Serialization/RemoteViews classes).
