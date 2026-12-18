<div align="center">

<img src="docs/images/kala_banner.svg" alt="Kalā Banner" width="100%" />

<h3>A serene, privacy-first lunar rhythm, cycle & care companion for Android</h3>

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Min SDK 26" />
  <img src="https://img.shields.io/badge/Offline--First-60%20FPS-E9B2A8?style=for-the-badge" alt="Offline First 60fps" />
  <img src="https://img.shields.io/badge/License-MIT-A99EC4?style=for-the-badge" alt="MIT License" />
</p>

<p>
  <a href="#visual-showcase">Showcase</a> •
  <a href="#key-features">Features</a> •
  <a href="#installation--quick-setup">Install & Setup</a> •
  <a href="#architecture">Architecture</a> •
  <a href="SETUP.md">Full Setup Guide</a>
</p>

</div>

---

**Kalā** is an open-source, zero-bloat Android application crafted for individuals tracking their own cycle (**Self Mode**) or thoughtfully supporting a loved one (**Companion Mode**). Built from the ground up with hardware-accelerated Jetpack Compose `Canvas` visuals and zero heavy shaders or WebViews, Kalā runs smoothly at 60 FPS even on budget Android 8.0+ devices.

---

## Visual Showcase

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01_home_dashboard.png" alt="Home Dashboard" width="230" /><br/>
      <sub><b>Companion Dashboard</b><br/>Glowing Lunar Orb, AI Dock & Care Forecast</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02_lunar_calendar.png" alt="Cosmic Lunar Calendar" width="230" /><br/>
      <sub><b>Cosmic Lunar Calendar</b><br/>Continuous 60fps Moon Phases & Halos</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03_hormone_insights.png" alt="Interactive Hormone Graph" width="230" /><br/>
      <sub><b>Hormone & Variability Curves</b><br/>Scrubbable Spline & Stress Correlation</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/04_chandra_kala_lunar.png" alt="Chandra Kala & Tithi" width="230" /><br/>
      <sub><b>Chandra Kalā & Tithi</b><br/>Pure Astronomical Math & Ritu-Charya</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_share_studio.png" alt="Share Summary Studio" width="230" /><br/>
      <sub><b>Shareable Summary Studio</b><br/>9:16 PNG & A4 PDF with Custom Toggles</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_vault_settings.png" alt="Backup and Discretion Vault" width="230" /><br/>
      <sub><b>Vault, Drive & Appearance</b><br/>Custom Icons, Poetic Alerts & .md Sync</sub>
    </td>
  </tr>
</table>

---

## Key Features

### Adaptive Cycle & Wellness Intelligence
- **Smart EMA + IQR Predictor:** Uses weighted exponential moving averages and Interquartile Range variance to show *Earlier*, *Most Likely*, and *Stress-Extended* windows, while filtering out unlogged >50-day gaps unless marked as an intentional skipped cycle.
- **Pre-Bleed Cramps vs. Day 1 Separation:** 1-tap classification ensures pre-bleed cramping or spotting never shifts Day 1 predictions prematurely.
- **Rich One-Tap Logger:** Flow intensity, coin-scaled clot tracker (`< ₹5`, `₹5–₹10`, `> ₹10`), cramp intensity & location, mood tags, energy, stress, sleep, hydration, and notes.
- **Quiet Medical Red-Flag Sentinel & Doctor Brief:** Calmly highlights clinical thresholds and compiles an objective 6-cycle **Doctor Visit Brief** in one tap.

### Companion Mode, Full-App AI Dock & Daily Wisdom
- **Natural-Language AI Dock & Multi-Turn Chat:** Type *"Cramps yesterday, bleeding started tonight"*, *"Push prediction +3 days due to exam stress"*, or *"She's 20 preparing for NEET, loves ginger tea"* to log symptoms, calibrate predictions, update the Context Profile, or open screens in 1 tap.
- **Daily AI Tips & Life-Cycle Facts:** Dedicated section generating phase-tuned wellness tips, science-backed cycle physiology facts, and life-rhythm insights, plus a 1-tap **Gentle Check-In Messages** composer.
- **In-Person & Long-Distance Playbooks:** Daily *"How She's Likely Feeling"* and *"Thoughtful Things to Do Today"* cards tailored to exact age, proximity, lifestyle stressors, and personal comfort preferences.
- **100% Offline Engine + Optional BYOK Cloud AI:** Works completely offline via deterministic local parsing; optionally connect a free **Google AI Studio (Gemini)** or **OpenRouter** key with automatic silent fallback.

### Pure Astronomical *Tithi*, *Chandra Kalā* & Visualizations
- **Jean Meeus Solar-Lunar Math:** Computes illumination %, *Paksha* (*Shukla* / *Krishna*), and *Tithi* (1–15) locally for your selected city with zero GPS permissions required.
- **Chandra Kalā Focus Map & Ayurvedic *Ritu-Charya*:** Minimalist starlight silhouette highlighting daily ascending/descending lunar rhythm zones alongside warm nourishment & gentle mobility guidance (toggleable visibility).
- **Scrubbable Hormone Spline:** Drag across smooth Catmull-Rom Bezier curves for Estrogen, Progesterone, and LH surge with haptic day-by-day feedback.

### Discretion, Privacy & Lossless Dual-Format Backup
- **Human-Readable + Machine-Restorable Markdown (`Kala_Cycle_Journal.md`):** Single-file backup combining a readable Markdown table journal with a SHA-256 checksummed JSON restore block—syncs via minimal `drive.file` Google Drive scope or offline via Storage Access Framework.
- **App Appearance & Privacy Suite:** Customizable home-screen launcher icons (*Kalā*, *Tithi*, *Almanac*, *SkyNotes*), poetic notifications, Biometric/4-digit PIN lock, `FLAG_SECURE` screenshot blocking, and a zero-sensitive-text Jetpack Glance home-screen widget.
- **Shareable Summary Studio:** Export customizable **9:16 mobile PNG** cards or **A4 PDF** briefs in *Cosmic Night* or *Warm Pastel* themes.

---

## Installation & Quick Setup

1. **Direct APK (Zero Setup — Recommended):**
   Download the latest signed APK from [**GitHub Releases**](../../releases/latest) and install it on Android 8.0+. Everything works 100% offline immediately.
2. **Optional Free Gemini AI Key (2 Minutes):**
   Get a free key at [Google AI Studio](https://aistudio.google.com/apikey) and paste it inside **Vault → Hybrid Cloud AI**. See [SETUP.md](SETUP.md#option-2-add-a-free-google-gemini-api-key-2-minutes).
3. **Self-Building & Google Drive Auto-Sync:**
   Follow the step-by-step OAuth `drive.file` and `local.properties` guide in [SETUP.md](SETUP.md#option-3-self-build--enable-google-drive-auto-backup-drivefile).

---

## Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>(60fps Canvas + Material 3)"] --> VM["KalaViewModel<br/>(StateFlow)"]
    VM --> REPO["KalaRepository"]
    REPO --> ROOM["Room DB (Exported Schemas)<br/>& DataStore"]
    REPO --> ENGINES["Pure Kotlin Domain Engines<br/>Meeus Lunar • EMA/IQR Predictor<br/>Local NLP • Red-Flag Sentinel"]
    REPO --> SYNC["WorkManager<br/>Drive (drive.file) • Stealth Alerts"]
    REPO --> EXPORT["Native Bitmap / PdfDocument<br/>& Markdown+JSON Codec"]
```

**Tech Stack:** Kotlin 2.0 • Jetpack Compose + Material 3 • Hilt DI • Room (exported schemas + migrations) • DataStore • WorkManager • Jetpack Glance • Biometric • OkHttp • Kotlinx Serialization • R8 Minification.

---

## Privacy Commitment

- **No telemetry, no analytics, no ads, no third-party tracking SDKs.**
- **Local-first storage:** All cycle history, logs, and profile notes stay on-device unless you explicitly link Google Drive (`drive.file` app-created file scope) or an optional BYOK AI key.

## License

Released under the [MIT License](LICENSE).
