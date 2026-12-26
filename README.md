# Wateera (وَتيرة) — Native Android

> **100% Native Android • Offline-First • Kotlin + Jetpack Compose + Material 3**

**Wateera (وَتيرة)** (`com.wateera.app`) is a calm, production-grade personal productivity, habit, worship, roadmap, and knowledge companion designed with first-class **Egyptian Arabic (`ar-EG`)**, **Modern Standard Arabic (`ar`)**, and **English (`en`)** support.

## Overview & Architecture

- **Feature Studio (`مركز الميزات`)**: Every feature group (A–H) toggles ON/OFF at runtime via DataStore without deleting data, with 3 presets (*الوضع الرايق*, *الوضع المتكامل*, *وضع الطالب والمتعلم*).
- **16 WCAG-Verified Themes**: Light (crisp elevated white cards), Dark, True AMOLED Black (`#000000`), Material You dynamic color, and bundled static weights for `Cairo`, `Tajawal`, and `IBM Plex Sans Arabic`.
- **100% Offline-First Core**: Astronomical Prayer Times & Qibla compass (`PrayerEngine`), Hijri date (±2 day offset), Egyptian/MSA/English NLP Quick-Add + Voice Ramble, Room + `@Fts4` instant search, procedural offline ambient audio (`AudioTrack`), and hardware-backed **Google Tink AES-256-GCM** `.wateera` backups.
- **Dual-Path Google Sign-In & Drive Sync**:
  - **Primary (Native):** Android Credential Manager + `AuthorizationClient` (device Gmail picker).
  - **Fallback (Browser PKCE):** AppAuth + Chrome Custom Tabs (`com.wateera.app:/oauth2redirect`) when no Gmail account exists on device or Play Services is unavailable.
  - **Encrypted `AuthState`:** Persisted via hardware-backed Google Tink AES-256-GCM.
- **In-App GitHub Auto-Updater**: Checks `releases/latest` automatically on launch and manually in **Settings → الأمان**, downloads the `.apk` with live progress, and launches Android's installer directly via `FileProvider` (with browser fallback).

## Google Sign-In & Drive OAuth Setup

1. Open [Google Cloud Console](https://console.cloud.google.com/) and create/select a free project.
2. Enable the **Google Drive API**.
3. Configure the **OAuth consent screen** (External → add scope `https://www.googleapis.com/auth/drive.file`).
4. Create two OAuth 2.0 Client IDs:
   - **Web Application** client ID → add as GitHub Secret `WATEERA_GOOGLE_WEB_CLIENT_ID`.
   - **Android** client ID (package `com.wateera.app`, your keystore SHA-1) → add as GitHub Secret `WATEERA_GOOGLE_ANDROID_CLIENT_ID`.
5. Browser OAuth callback scheme is already registered in `AndroidManifest.xml` as `com.wateera.app:/oauth2redirect`.

## Release Signing Setup (GitHub Secrets)

To produce properly signed release APKs in CI:

```bash
base64 -w 0 release.keystore
```

Add these 4 repository secrets under **Settings → Secrets and variables → Actions**:
- `SIGNING_KEYSTORE_BASE64`
- `SIGNING_KEYSTORE_PASSWORD`
- `SIGNING_KEY_ALIAS`
- `SIGNING_KEY_PASSWORD`

*(If omitted, CI safely falls back to debug signing so test builds always succeed.)*

## How to Test, Build & Ship a New Update

All builds run exclusively in **GitHub Actions** via [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml):

1. Push to `main` → runs **Android Lint**, **Unit Tests** (`ThemeContrastTest`, `GitHubUpdateCheckerTest`, `GoogleDriveSyncErrorTest`, `WateeraCoreTest`), and builds **Debug & Release APKs**.
2. Ship a new public update automatically:
   ```bash
   git tag v2.2.0
   git push origin v2.2.0
   ```
   GitHub Actions automatically publishes a **GitHub Release** with the APK assets, and existing Wateera installs detect the update on launch.

## Ownership & License

**Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.**

Unauthorized copying, modification, redistribution, or use of the source code or application without prior written permission from the developer is strictly prohibited.

See [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), and [`OWNERSHIP.md`](OWNERSHIP.md).

- **Developer:** Eng. Youssef Reda
- **Phone / WhatsApp:** +20 101 958 4594 (`01019584594`)
- **Email:** yousefzaky25@outlook.com
