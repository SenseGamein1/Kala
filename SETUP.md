# Kalā Setup Guide

Kalā works **100% offline out of the box** using its built-in deterministic cycle predictor, Jean Meeus lunar *Tithi* engine, local natural-language parser, and local `.md` backup export/import.

Use the guides below only if you want optional cloud AI enhancements or automatic Google Drive sync.

---

## Option 1: Direct APK Install (Zero Setup, 20 Seconds)

1. Download `kala-v2.0.0-release.apk` from the [GitHub Releases](../../releases) page.
2. Open the APK on your Android 8.0+ phone and confirm installation.
3. On first launch, follow the guided 3-step setup: link a free AI key (or choose the offline local engine), enter mandatory age/weight/cycle/bleed/Day 1 details, and describe your daily context so Kalā calibrates accurately from Day 1.

---

## Option 2: Add a Gemini or ChatGPT (OpenAI) API Key (2 Minutes)

Kalā supports **Bring Your Own Key (BYOK)** for **Google Gemini**, **OpenAI (ChatGPT)**, and **OpenRouter** so there is zero middleman server reading your personal notes.

1. Get an API key from your preferred provider:
   - **Google Gemini (Free Tier):** [Google AI Studio](https://aistudio.google.com/apikey) → **Create API key**
   - **OpenAI (ChatGPT):** [OpenAI Platform](https://platform.openai.com/api-keys) → **Create new secret key**
   - **OpenRouter:** [OpenRouter Keys](https://openrouter.ai/keys)
2. Open **Kalā** → tap **Vault** (bottom-right) → **AI Engine (Gemini / OpenAI / OpenRouter)** (or configure during Step 1 of first-launch setup).
3. Choose your provider from the dropdown, paste your API key, and keep the recommended model (`gemini-3.5-flash-lite` via stateless Interactions API, or `gpt-6-luna` on OpenAI)—or tap the **refresh icon** beside the model selector to **Fetch Live Models** directly from your account.
4. Tap **Test Connection** to verify the `✓ Connected` badge (retired models auto-upgrade cleanly on 404), then tap **Save AI Configuration**.

> If you are ever offline or hit a rate limit, Kalā automatically falls back to its local offline intelligence engine without any error popups.

*(Optional: You can also switch the provider toggle to **OpenRouter** and paste an OpenRouter API key.)*

---

## Option 3: Self-Build & Enable Google Drive Auto-Backup (`drive.file`)

Kalā uses Google's minimal `https://www.googleapis.com/auth/drive.file` scope—meaning it can **only** read and update the single `Kala_Backups/Kala_Cycle_Journal.md` file it creates, never anything else in your Drive.

### 1. Create an Android OAuth 2.0 Client in Google Cloud Console
1. Open **[Google Cloud Console](https://console.cloud.google.com/)** and create/select a project.
2. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.
3. Go to **APIs & Services → OAuth consent screen**:
   - Choose **External** (or Internal), fill in App Name (`Kalā`), support email, and save.
   - Under **Scopes**, add `https://www.googleapis.com/auth/drive.file`.
   - Under **Test users**, add the Google account(s) you plan to sync with.
4. Go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**:
   - Application type: **Android**
   - Package name: `com.kala.lunar`
   - SHA-1 certificate fingerprint: run `keytool -list -v -keystore <your-keystore>` to copy your debug or release SHA-1.
5. (Optional) If also configuring Credential Manager / Web Client ID, copy the Web Client ID into `local.properties`.

### 2. Configure `local.properties`
Copy `local.properties.example` to `local.properties`:
```properties
sdk.dir=/path/to/Android/Sdk
GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com

# Optional release signing
KALA_RELEASE_STORE_FILE=kala-release.jks
KALA_RELEASE_STORE_PASSWORD=your_store_password
KALA_RELEASE_KEY_ALIAS=kala_key
KALA_RELEASE_KEY_PASSWORD=your_key_password
```

### 3. Build & Test Locally
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

> **No Google Cloud setup needed for backups:** Even without OAuth configured, tap **Vault → Export .md / Import .md** at any time to save or restore the exact same human-readable + machine-restorable `Kala_Cycle_Journal.md` file via Android's Storage Access Framework.
