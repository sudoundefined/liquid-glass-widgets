# Glascend `v1.4.1 candidate` — Google Play Store Launch Checklist

> **Branding candidate (not yet built or published):** Glascend: Glass Widgets · *Elevate your everyday.* · proposed v1.4.1 (versionCode 9), based on main @ c6d5a7c (PR #16). [Brand guidelines](BRAND_GUIDELINES.md). All older build records, APK names, versioned claims and links below remain historical.

**Working Brand:** Glascend (`Glascend: Glass Widgets`) — **pending owner approval & trademark clearance**
**Package ID:** `com.liquidglass.widgets` · **Candidate Version:** `1.4.1` (`versionCode = 9`, based on `main` @ `c6d5a7c`) · **Target SDK:** `36` (Android 16) · **16 KB ZIP/ELF:** prior v1.4.0 pass; candidate pending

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
  - [x] Approximate Location (`ACCESS_COARSE_LOCATION` only, optional, ephemeral HTTPS to Open-Meteo).
  - [x] Precise Location: Not collected / Not shared (`ACCESS_FINE_LOCATION` removed).
  - [x] Ads / Analytics / Accounts: None.
  - [x] Encryption in transit: Yes (`usesCleartextTraffic="false"`).
- [ ] **Health Apps Declaration:** Select **Activity & Fitness** (on-device `TYPE_STEP_COUNTER` & manual Water/Habit tracker; `4-7-8 Breathing` is a non-medical visual cue; **Health Connect NOT used**).
- [ ] **Content Rating & Target Audience:** Complete IARC questionnaire (13+ / General Audience, no ads, no IAP in `v1.4.1` candidate).
- [ ] **App Access Instructions:** Explain no login required; all optional permissions can be skipped (verified manual city search works without location).

## C. Store Assets

- [x] **App Icon (`512 × 512` PNG):** `play_store/glascend-play-store-512.png` (`189,874` B).
- [x] **Adaptive & Monochrome Launcher Icons:** `res/mipmap-anydpi/`.
- [x] **Store Copy (Title, Short, Full Description):** Drafted in [play_store/PLAY_STORE_LISTING.md](play_store/PLAY_STORE_LISTING.md).
- [ ] **Feature Graphic (`1024 × 500` PNG/JPEG):** Create hero banner showing 3–4 Glascend widgets + tagline *"Elevate your everyday."*
- [ ] **Phone Screenshots (2–8 × `1080 × 2400`):** Capture real-device screenshots (Home screen, Studio draft, Widget Library, Widget Detail, Collections, Wallpaper Studio, Per-widget config, Bedside Mode, Permission Center).

## D. Production Signing, Build & Testing

- [ ] **Generate production upload keystore** offline (do NOT commit keystore to git; never reuse debug keys).
- [ ] **Configure GitHub Actions secrets:** `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` (and optionally `QA_STORE_*` for stable sideload QA upgrades).
- [ ] **Tag release (e.g., `v1.4.1`, non-`-qa`)** to trigger `bundleRelease`, `keytool` non-debug check, and `jarsigner -verify -strict`.
- [ ] **Enroll in Google Play App Signing** and upload signed `.aab` to **Internal / Closed Testing**.
- [ ] **Complete Physical Device QA Matrix** ([PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md)) across Pixel, One UI, and Nova launchers (Android 14–16).
- [ ] **Closed Testing Requirement:** If publishing from a personal Google Play developer account, run **12 testers opted in for 14 consecutive days**.
- [ ] **Review final merged `.aab` manifest & R8 shrinking** (confirm no stripped Serialization/RemoteViews classes).
