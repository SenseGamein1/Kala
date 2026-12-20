<div align="center">

<img src="docs/images/kala_banner.svg" alt="Kalā Banner" width="100%" />

<h3>A serene, encrypted, offline-first lunar rhythm, cycle & care companion for Android</h3>

<p>
  <img src="https://img.shields.io/badge/Version-4.0.1-F5BFA9?style=for-the-badge" alt="v4.0.1" />
  <img src="https://img.shields.io/badge/SQLCipher-AES--256-6ED6A5?style=for-the-badge" alt="SQLCipher AES-256" />
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Min SDK 26" />
  <img src="https://img.shields.io/badge/License-MIT-A99EC4?style=for-the-badge" alt="MIT License" />
</p>

<br/>

<p>
  <a href="https://github.com/SenseGamein1/Kala/releases/latest/download/app-release.apk">
    <img src="https://img.shields.io/badge/%E2%AC%87%EF%B8%8F%20Download%20Latest%20APK-v4.0.1-E85D75?style=for-the-badge" alt="Download Latest APK" />
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/SenseGamein1/Kala/releases/latest">
    <img src="https://img.shields.io/badge/All%20Releases%20%26%20Notes-GitHub-1B1536?style=for-the-badge&logo=github" alt="All Releases" />
  </a>
</p>

<p>
  <a href="#quick-download--install"><b>Install</b></a> •
  <a href="#visual-showcase">Showcase</a> •
  <a href="#whats-inside-kala-v40">Features</a> •
  <a href="#complete-in-app-setup-guide">Setup Guide</a> •
  <a href="#architecture">Architecture</a> •
  <a href="#credits--help">Credits & Contact</a>
</p>

</div>

---

**Kalā** is an open-source, zero-bloat Android application crafted for individuals tracking their own cycle (**Self Mode**) or thoughtfully supporting a loved one (**Companion Mode**). Every local record is **encrypted at rest with SQLCipher AES-256** (key wrapped in `AndroidKeyStore`), OS cloud backups are disabled (`android:allowBackup="false"`), and lightweight hardware-accelerated Jetpack Compose `Canvas` artwork keeps animations smooth at 60 FPS even on budget Android 8.0+ devices.

---

## Quick Download & Install

> **Direct APK Download (100% Free & Offline-Ready):**  
> **[Download Kalā `v4.0.1` (`app-release.apk`)](https://github.com/SenseGamein1/Kala/releases/latest/download/app-release.apk)**  
> Browse all versions & release notes: [github.com/SenseGamein1/Kala/releases](https://github.com/SenseGamein1/Kala/releases/latest)

### Step-by-Step Installation (Takes 30 Seconds)
1. **Tap the download link above** on your Android phone (Android 8.0 or newer).
2. Open the downloaded **`app-release.apk`** from your notification bar or **Files → Downloads**.
3. If Android asks *"Allow from this source?"*, toggle **Allow** for your browser/Files app and tap **Install**.
4. Open **Kalā**:
   - **Want instant offline use?** Tap **`No API key right now? Use Local Offline Engine →`** on Step 1, enter age, weight, height, typical cycle/bleed length & last Day 1, and tap **`Save & Enter Kalā`**.
   - **Already upgrading from `v3.x`?** Installing `v4.0.0` over your existing app **automatically converts** your local database into SQLCipher AES-256 encryption with a pre-migration encrypted safety snapshot — zero data loss.
   - **Future updates:** Inside **Vault → Updates & Help**, tap **`Check Updates`** anytime (Kalā also checks GitHub Releases once daily when Strict Offline Mode is off and hands the APK directly to Android's installer).

---

## Visual Showcase

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01_home_dashboard.png" alt="Home Dashboard" width="230" /><br/>
      <sub><b>Companion Dashboard</b><br/>Custom Vector Glyphs, Orb & Timeline</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02_lunar_calendar.png" alt="Cosmic Lunar Calendar" width="230" /><br/>
      <sub><b>Multi-Month Lunar Calendar</b><br/>Solid Ribbons, Halos & Projected Windows</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03_hormone_insights.png" alt="Hormone Insights & Patterns" width="230" /><br/>
      <sub><b>Hormones, Patterns & Compare</b><br/>Legend, Dates, FIGO/ACOG & Side-by-Side</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/04_chandra_kala_lunar.png" alt="Chandra Kala & Tithi" width="230" /><br/>
      <sub><b>Chandra Kalā & Tithi Dial</b><br/>Pure Astronomical Math & Ritu-Charya</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_share_studio.png" alt="Share Summary Studio" width="230" /><br/>
      <sub><b>Editorial Share Studio</b><br/>9:16 PNG & A4 PDF w/ Cycle Graph</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_vault_settings.png" alt="Vault Privacy & Sync" width="230" /><br/>
      <sub><b>Encrypted Vault & Sync</b><br/>SQLCipher, PII Sanitizer, E2EE & Updates</sub>
    </td>
  </tr>
</table>

---

## What's Inside Kalā v4.0

### Privacy, Encryption & Zero-Server Sync
- **Encrypted Database at Rest (SQLCipher AES-256):** Entire Room v4 database is encrypted using a random 256-bit passphrase wrapped inside `AndroidKeyStore`, plus `android:allowBackup="false"` and explicit cloud-backup exclusion rules.
- **On-Device AI PII Sanitizer & Master Air-Gap Switch:** Toggle **Strict Offline / Air-Gap Mode** to block every outbound HTTP call at the OkHttp layer. When using cloud AI, the local sanitizer automatically strips emails, phone numbers, URLs, postal codes, named phrases, and custom redact terms while keeping age/cycle/symptom personalization intact — with a live **Inspect Outbound AI Payload** preview.
- **Rolling Local Safety Snapshots (Last 3):** Automatically writes an AES-256-GCM encrypted snapshot before any migration, restore, CSV/JSON import, or E2EE merge, with 1-tap **Restore** and optional Drive sync.
- **Serverless E2EE Two-Device Sync:** Pair **Self Mode** + **Companion Mode** phones via a scannable **QR code** / pairing key (`KALA-KEY:...`) and sync an AES-256-GCM encrypted `Kala_Sync_E2EE.enc` envelope via Google Drive or direct file transfer — conflict-free timestamp merge, zero servers.
- **Discretion & Appearance:** 4-digit PIN, Biometric unlock, `FLAG_SECURE` screenshot/recents blocker, custom launcher icons & titles (`Kalā`, `Tithi`, `Almanac`, `SkyNotes`), poetic notification wording, and a discreet moon-phase / *Tithi* home-screen widget.

### Clinical Rigor, Daily Relief & Pattern Mining
- **Pad / Cup Soak-Rate Timer:** 1-tap **`Changed Pad / Cup Now`** logger calculates exact soak intervals between changes and triggers an objective **Rapid Soaking Alert** if two consecutive heavy/soaked changes occur under 2 hours (ACOG guidance).
- **"What Actually Helped" Relief Tracker:** Log remedies (Heating pad, ORS/electrolytes, ginger/fennel tea, iron/Vitamin D, light stretching, warm bath, rest, painkiller with an **aspirin caution** during heavy bleeding) and rate relief 1–5. Future Day 1s automatically show a **"What helped most last time"** mini-card.
- **Personal Rhythm Insights ("Your Unique Patterns"):** Automatically mines history for pre-bleed cramp lead time, stress-induced cycle shifts, clot patterns on longer cycles, and top-rated relief — paired with a **This Cycle vs. Last Cycle** side-by-side comparison card.
- **FIGO / ACOG Adaptive Cycle Predictor & Normative Hormone Curves:** Age-stratified normal intervals (`13–17`: 21–45d, `18–25`: 21–38d, `26+`: 21–35d), unlogged-gap outlier handling, and smooth Stricker et al. (2006) / FIGO-anchored Estrogen, Progesterone, and LH curves with visual line legends and dates.
- **1-Tap History Importer (CSV / JSON):** Import multi-year cycle histories from Flo, Clue, spreadsheets, or generic CSV/JSON exports in seconds, or lossless `.md` journals with SHA-256 checksums.

### Signature Design, Bespoke Artwork & AI Companion
- **Custom Vector Glyphs (No Generic Emoji Clutter):** Purpose-drawn Canvas botanical/celestial glyphs on every At-a-Glance tile with matched spring open **and** smooth close animations.
- **Unified AI Omni-Bar & Markdown Chat:** Ask anything or report logs right from Home (Gemini / OpenAI / OpenRouter BYOK with `Auto-Select Best Model` + `store: false` stateless privacy + instant local fallback). Copy or delete individual chat turns anytime.
- **Time-Travel Hormone Slider:** Scrub `±60d` smoothly across Past, Today, and Future to preview how the day feels, updates the Hero Orb, and shows a poetic `"Next phase"` countdown.
- **Editorial Share Summary Studio:** Crisp 9:16 PNG & A4 PDF cards with serif display typography, 3-pill stat strip, Cycle-by-Cycle badges, optional **Today's Cycle Graph** (with mini legend & dates), *Why It Is Normal*, *What Helps at Home*, and optional clinical/lunar sections.
- **Indian Lunar Heritage (*Chandra Kalā* & *Tithi*):** Pure offline Jean Meeus astronomy computing real-time moon phase, *Paksha*, *Tithi*, 30-day illumination dial, focus map (strictly secular), and 2×2 tap-to-expand *Ritu-Charya* guidance.

---

## Complete In-App Setup Guide

Everything you need is right here — no extra docs required.

### 1. Optional Free AI Key (Gemini / OpenAI / OpenRouter)
1. Go to **[Google AI Studio](https://aistudio.google.com/app/apikey)**, sign in, click **Create API key**, and copy it.
2. In Kalā, open **Vault → AI Engine (Gemini / OpenAI / OpenRouter) → Setup**.
3. Pick **Google AI Studio (Gemini)**, paste your key, tap **`Best Model`** → **`Test Connection`** → **`Save AI Configuration`**.
4. *(Privacy tip)* Open **Vault → AI Privacy, Sanitizer & Air-Gap** to verify **On-Device PII Sanitizer** is ON and tap **`Inspect Outbound AI Payload`** to preview what leaves your phone.

### 2. Import Existing History (10 Seconds)
- **From another cycle app / spreadsheet:** Export CSV or JSON from Flo, Clue, or your sheet → open **Vault → `Import History (CSV / JSON — Flo, Clue & Universal)`**. Kalā automatically saves an encrypted safety snapshot first, detects date/flow columns, and merges your history cleanly.
- **From a Kalā `.md` backup:** Open **Vault → `Import .md`**.

### 3. Google Drive Backup (Optional)
- Open **Vault → Google Drive & Local Journal Backup** → toggle **`Auto-sync over Wi-Fi only`** → tap **`Backup to Drive`**. Uses the minimal `drive.file` scope (Kalā only accesses its own `Kala_Backups/` folder).
- *Self-building from source with your own OAuth client?* Create an Android OAuth 2.0 Client ID in Google Cloud Console (package `com.kala.lunar` + your keystore SHA-1), enable Google Drive API, and optionally add `GOOGLE_WEB_CLIENT_ID=...` in `local.properties`.

### 4. Serverless E2EE Two-Device Sync (Self ↔ Companion)
1. On **Device A**, open **Vault → `E2EE Two-Device Sync (QR & Drive)`** to display the QR code / `KALA-KEY:...` string.
2. On **Device B**, paste or link that exact key in **Paste partner key → Link**.
3. Sync anytime via **`Push Drive` / `Pull & Merge`** (or offline using **`Export .enc File` / `Merge .enc File`**).

### 5. Location, Appearance & Security Lock
- **Offline City Coordinates:** **Vault → `Her Rhythm & World Profile` → `Edit`** → pick a city or **`Custom city & coordinates...`** (zero GPS permission required).
- **Theme & Launcher Icon:** **Vault → `App Theme & Home Icon`** → switch between **Velvet Twilight** / **Soft Dawn** and icon aliases (`Kalā`, `Tithi`, `Almanac`, `SkyNotes`).
- **Notifications:** **Vault → `Gentle Notification Wording`** → choose **Poetic Lunar Phrasing**, **Standard Cycle & Tithi**, or **Custom Reminder Text**.
- **App Lock:** **Vault → `App Lock & Screen Privacy`** → enable **Biometric unlock on launch**, **Block OS Screenshots (`FLAG_SECURE`)**, and **Set 4-digit PIN**.

---

## Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Fraunces + Plus Jakarta Sans • Custom Canvas Glyphs)"] --> VM["KalaViewModel (Unidirectional StateFlow)"]
    VM --> Repo["KalaRepository"]
    Repo --> DB["Room v4 + SQLCipher AES-256 (AndroidKeyStore Master Key)"]
    Repo --> Snap["SafetySnapshotManager (Last 3 AES-256-GCM Snapshots)"]
    Repo --> Domain["Adaptive Predictor • Hormone Curves • PersonalRhythmMiner • RedFlagSentinel • Meeus Astronomy"]
    Repo --> Importer["ExternalHistoryImporter (CSV / JSON / Markdown) & E2eeSyncCodec"]
    Repo --> AI["HybridCompanionEngine → PiiSanitizer → Strict Offline Air-Gap → CloudAiClient"]
    Repo --> Drive["GoogleDriveBackupClient (drive.file) & AppUpdateChecker (GitHub Releases)"]
```

### Build From Source
```bash
git clone https://github.com/SenseGamein1/Kala.git
cd Kala
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
*(Optional `local.properties` release signing keys: `KALA_RELEASE_STORE_FILE`, `KALA_RELEASE_STORE_PASSWORD`, `KALA_RELEASE_KEY_ALIAS`, `KALA_RELEASE_KEY_PASSWORD`, `GOOGLE_WEB_CLIENT_ID`.)*

---

## Credits & Help

- **Creator:** **Shreyansh Mishra**
- **Help, Feedback & Bug Reports:** [sensegamein@gmail.com](mailto:sensegamein@gmail.com) *(also available 1-tap inside **Vault → Updates & Help**)*
- **Source & Releases:** [github.com/SenseGamein1/Kala](https://github.com/SenseGamein1/Kala)
- **License:** [MIT License](LICENSE)

> *Kalā provides educational wellness context and cycle-tracking tools grounded in published clinical intervals (FIGO / ACOG). It is not a medical device and does not replace professional medical advice or diagnosis.*
