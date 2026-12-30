# Wateera (وَتيرة) — Native Android

> **100% Native Android • Offline-First • Kotlin + Jetpack Compose + Material 3**

**Wateera (وَتيرة)** (`com.wateera.app`) is a calm, production-grade personal productivity, habit, worship, roadmap, and knowledge companion designed with first-class **Egyptian Arabic (`ar-EG`)**, **Modern Standard Arabic (`ar`)**, and **English (`en`)** support.

## Overview & Architecture (`v3.1.1`)

- **4-Tab Floating Navigation Pill:** `Today / النهاردة` (Expressive Hero Card + Prayer countdown), `Rhythm / الإيقاع` (Habits + Worship + Digital Tasbeeh), `Growth / النمو` (Plans/Pomodoro + Smart Notebook + Goals/Roadmaps), and `Studio / الاستوديو` (5 organized settings sections + 8 toggleable Feature Studio groups A–H).
- **3 Vibrant Material 3 Expressive Themes:** **Nile Pulse (`نيل وزمرد` — default)**, **Solar Flow (`فجر وشمس`)**, and **Neon Oasis (`واحة نيون`)** with **Light**, **Soft Dark**, and **Soft Obsidian** charcoal surfaces (**never harsh `#000000` pitch black**), plus Material You dynamic color.
- **Offline Bilingual Font Library (13 Fonts):** 6 Arabic (`IBM Plex Sans Arabic`, `Cairo`, `Tajawal`, `Alexandria`, `Rubik`, `Amiri`) + 6 English (`Plus Jakarta Sans`, `Inter`, `Outfit`, `DM Sans`, `Space Grotesk`, `Merriweather` static) + `JetBrains Mono` for notebook code blocks, with live preview and `85%–125%` scale slider.
- **Instant Multi-Language Switching (`ar-EG`, `ar`, `en`, `Auto`):** Uses `AppCompatDelegate.setApplicationLocales` + `AppLocalesMetadataHolderService` for Android 8–16 with automatic `RTL ↔ LTR` and Arabic/English font pairing.
- **100% Offline-First Core:** Astronomical Prayer Times & Qibla compass (`PrayerEngine`), Hijri date (±2 day offset), bilingual Egyptian/MSA/English NLP Quick-Add + Voice Ramble, Room + `@Fts4` instant search, 1-tap trilingual starter templates (`SmartTemplatePack`), procedural offline ambient audio (`AudioTrack`), and hardware-backed **Google Tink AES-256-GCM** `.wateera` backups.
- **Zero-Server Developer Announcements (`announcements.json`):** Polled every 15 minutes via `WorkManager` and immediately on foreground (`ON_RESUME`, debounced 60s), with the hidden Developer Broadcast Console strictly gated to verified `yousefzaky25@gmail.com`.
- **Dual-Path Google Sign-In & Drive Sync (`drive.file`):**
  - **Primary (Native):** Android Credential Manager + `AuthorizationClient` (device Gmail picker).
  - **Fallback (Browser PKCE):** AppAuth + Chrome Custom Tabs (`com.wateera.app:/oauth2redirect`).
  - **Encrypted `AuthState`:** Persisted via hardware-backed Google Tink AES-256-GCM.
- **In-App GitHub Auto-Updater:** Checks `releases/latest` automatically on launch and manually in **Studio → Updates**, downloads the signed `app-release.apk` only (debug builds isolated via `.debug`), and launches Android's installer via `FileProvider`.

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

*(CI strictly requires `SIGNING_KEYSTORE_BASE64` on official `v*` tag releases so debug-signed APKs are never shipped as public updates. Debug builds are isolated via `applicationIdSuffix = ".debug"`.)*

## How to Test, Build & Ship a New Update

All builds run exclusively in **GitHub Actions** via [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml):

1. Push to `main` → runs **Android Lint**, **Unit Tests** (`ThemeContrastTest`, `GitHubUpdateCheckerTest`, `GitHubAnnouncementManagerTest`, `ArabicTaskNlpParserTest`, `GoogleDriveSyncErrorTest`, `DeveloperAuthGuardTest`, `WateeraCoreTest`), and builds **Debug & Release APKs**.
2. Ship a new public update automatically:
   ```bash
   git tag v3.1.1
   git push origin v3.1.1
   ```
   GitHub Actions automatically publishes a **GitHub Release** containing **only** the signed `app-release.apk` with Arabic release notes extracted from [`CHANGELOG_AR.md`](CHANGELOG_AR.md), and existing Wateera installs detect the update on launch.

## Ownership & License

**Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.**

Unauthorized copying, modification, redistribution, or use of the source code or application without prior written permission from the developer is strictly prohibited.

See [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), and [`OWNERSHIP.md`](OWNERSHIP.md).

- **Developer:** Eng. Youssef Reda
- **Phone / WhatsApp:** +20 101 958 4594 (`01019584594`)
- **Email:** yousefzaky25@outlook.com
