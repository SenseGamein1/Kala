<div align="center">

<img src="docs/images/kala_banner.svg" alt="Kalā Banner" width="100%" />

<h3>A serene, privacy-first lunar rhythm, cycle & care companion for Android</h3>

<p>
  <img src="https://img.shields.io/badge/Version-3.0.0-F5BFA9?style=for-the-badge" alt="v3.0.0" />
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Min SDK 26" />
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

### Adaptive Cycle & Evidence-Based Wellness Intelligence
- **FIGO / ACOG Age-Stratified Predictor:** Uses weighted EMA + IQR variance with age-aware normal reference intervals (`13–17`: 21–45d, `18–25`: 21–38d, `26+`: 21–35d), weight-calibrated hydration targets (~33 mL/kg), and automatic unlogged-gap estimation (e.g., *Oct unlogged*).
- **Non-Negotiable Guided Onboarding:** Launches directly into AI integration setup first, followed by mandatory baseline details (exact age, weight, cycle/bleed length, last Day 1) and lifestyle context analysis so every insight is calibrated from Day 1.
- **Pre-Bleed Cramps vs. Day 1 Separation:** 1-tap classification ensures pre-bleed cramping or spotting never shifts Day 1 predictions prematurely.
- **Rich One-Tap Logger & Phase Patterns:** Flow intensity, coin-scaled clot tracker (`< ₹5`, `₹5–₹10`, `> ₹10`), cramps, moods, energy, stress, sleep, hydration adherence vs. weight goal, and phase-by-phase symptom summaries.
- **Quiet Medical Red-Flag Sentinel & Doctor Brief:** Calmly highlights clinical thresholds and compiles an objective 6-cycle **Doctor Visit Brief** in one tap.

### Seamless AI Omni-Bar, Quick-Glance Tiles & Time-Travel Hormone Slider
- **Unified AI Omni-Bar & Rich Markdown Chat:** Type any question or update in the top bar to smoothly open the full AI conversation sheet with native **bold/italic/bullet Markdown rendering**, **Copy & Delete per message**, **Auto-Select Best Model**, and **1-tap Undo** for auto-lodged daily logs.
- **Visual Quick-Glance Mood & Care Tiles:** Bright, tap-to-expand symbol tiles (`Energy`, `Mood`, `Focus`, `Body`, `Warmth`, `Call Vibe`, `Protect`, `Avoid`) show the day in 1 second—tap any icon to expand personalized science & AI-enhanced care ideas.
- **Past ↔ Today ↔ Future Hormone Timeline on Home:** Scrub a hairline `±60d` slider synced with smooth Estrogen, Progesterone, and LH curves—updating the Hero Orb, poetic `"Next phase"` countdown, and every quick-glance tile live.

### Signature Design, Multi-Month Lunar Calendar & Visual Lunar Dial
- **Custom Signature Typography & Brighter Dual Themes:** Paired **Fraunces** editorial serif headings with **Plus Jakarta Sans** UI typography across **Velvet Twilight** (luminous plum-indigo dark mode) and **Soft Dawn** (airy peach-blush & lavender light mode).
- **Enhanced Multi-Month Lunar Calendar:** Remembers every logged bleed day across months with solid actual ribbons, projected dashed future period windows (+6 cycles), fertile orbital halos across every cycle, clot/pre-bleed markers, and month summaries.
- **Visual Lunar Dial & *Chandra Kalā* Map:** Interactive 30-day illumination dial, next Purnima/Amavasya countdowns, upcoming mini-moons, toggleable body focus map, and a 2×2 tap-to-expand *Ritu-Charya* ritual grid.
- **Editorial Share Summary Studio:** Live WYSIWYG **9:16 PNG** & **A4 PDF** cards featuring a 1-glance 3-pill stat strip, pill-badged Cycle-by-Cycle unlogged-gap estimates, optional **Today's Cycle Graph**, **Next Phase & Bleed Date**, sage-mist *Why It Is Normal*, illustrated *What Helps at Home*, and **Analyze & Polish with AI**.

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
