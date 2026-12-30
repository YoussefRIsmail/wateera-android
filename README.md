<div align="center">
  <img src="docs/assets/wateera_icon.png" alt="Wateera App Icon" width="112" height="112" />
  <h1>Wateera (وَتيرة) — Native Android</h1>
  <p><strong>Calm, Offline-First Personal Productivity, Habits, Worship &amp; Knowledge Companion</strong></p>
  <p>
    <img alt="Version" src="https://img.shields.io/badge/version-v4.2.0-0B7A70?style=for-the-badge" />
    <img alt="Platform" src="https://img.shields.io/badge/Android-API%2026–36-1B262A?style=for-the-badge" />
    <img alt="Stack" src="https://img.shields.io/badge/Kotlin%20%2B%20Compose-Material%203%20Expressive-6366F1?style=for-the-badge" />
    <img alt="Locales" src="https://img.shields.io/badge/Locales-7%20Languages%20(364%20keys)-F59E0B?style=for-the-badge" />
    <img alt="License" src="https://img.shields.io/badge/License-Proprietary-DC2626?style=for-the-badge" />
  </p>
  <p>
    <a href="https://github.com/YoussefRIsmail/wateera-android/releases/latest"><strong>⬇️ Download Latest Release APK (v4.2.0)</strong></a>
    &nbsp;•&nbsp;
    <a href="CHANGELOG_AR.md"><strong>📋 سجل التحديثات (Arabic)</strong></a>
    &nbsp;•&nbsp;
    <a href="OWNERSHIP.md"><strong>🔒 Ownership &amp; License</strong></a>
  </p>
</div>

---

## ✨ Visual Identity & Themes (`Material 3 Expressive Pro`)

| Theme | Arabic Name | Primary | Secondary | Tertiary | Role |
|---|---|---|---|---|---|
| **Nile Pulse** | نيل وزمرد | `#0B7A70` | `#F59E0B` | `#6366F1` | Default • WCAG AA+ (5.21:1 white text) |
| **Solar Flow** | فجر وشمس | `#EA580C` | `#7C3AED` | `#10B981` | Warm & energizing |
| **Neon Oasis** | واحة نيون | `#5B4CF5` | `#06B6D4` | `#EAB308` | Bold modern contrast |

- **Surface Modes:** **Light**, **Soft Dark**, **Soft Obsidian** (elevated charcoal surfaces — **never harsh `#000000` pitch black**), and **Auto (System)**, plus **Material You** dynamic color on Android 12+.
- **Expressive Pro Tokens:** Soft tonal surfaces (`surfaceContainerLow` / `surfaceContainer`), `26.dp` Hero Card with custom `Canvas` completion ring, `3.dp` task priority strip, `FloatingPillShape (32.dp)`, `WateeraSwitch` with check-icon thumb, and tabular numerals (`tnum`) on every clock, countdown, timer, and XP counter.

---

## 📱 App Screens & Navigation Architecture

Wateera uses a **4-Tab Floating Navigation Pill** (`Today` / `Rhythm` / `Growth` / `Studio`) with an elevated circular `+` Quick-Add FAB (auto-hidden inside the Note Editor), LIFO `BackHandler` stack (double-back to exit), smooth Material 3 fade-through transitions, and generous bottom clearance (`124.dp`).

| Tab | Arabic | Sub-Screens & Features |
|---|---|---|
| **1. Today** | **النهاردة** | Expressive Pro Hero Card (`Canvas` circular completion ring, localized next prayer countdown with icon, `Lv / XP` pill), 100% localized greeting & Hijri/Gregorian dates, overbooked replan banner, morning/evening rituals, swipeable task cards with `3.dp` priority strip & inline **Focus** timer button, energy filter, and global search trigger. |
| **2. Rhythm** | **الإيقاع** | **Habits** (atomic Room transactions, `LinearProgressIndicator`, `40.dp` `−`/`+` buttons for quantitative habits, animated check circle, `🔥` streak badge, 21-day mini heatmap, Rest-Day / Streak Freeze), **Worship** (offline Astronomical Prayer Times, Qibla compass, Salah/Qada tracker, clean Morning/Evening Athkar cards, Khatmah planner, Ramadan mode), and **Digital Tasbeeh** (single dedicated haptic counter with localized phrases & 33/99/100 goals). |
| **3. Growth** | **النمو** | **Plans & Focus** (Visual timeline, weekly grid, Eisenhower matrix, `elapsedRealtime()` Pomodoro timer linked to tasks with offline `AudioFocusRequest` ambient audio), **Smart Notebook** (localized block-based notes with checklists, callouts, `[[backlinks]]`, per-block RTL/LTR toggle, `JetBrains Mono` code blocks, PDF/Markdown export), and **Goals & Roadmaps** (Kanban/List goals, 1-tap milestone → Today task, learning resources). |
| **4. Studio** | **الاستوديو** | 3 switchable M3 Expressive layouts (**Hub / Accordions / Bento**) via compact icon switcher next to the live search bar: **Feature Studio** (all 8 modular groups A–H + 1-tap starter templates + re-run onboarding), **Appearance & Languages** (single unified switcher for 7 languages + System with instant `RTL ↔ LTR`, surface modes, 3 themes, live bilingual fonts, `85%–125%` scale slider), **Prayer & Alerts** (calculation methods, Asr madhhab, localized OEM battery guide, `RescheduleAlarmsWorker`), **Security & Backup** (Dual-Path Google Sign-In, Biometric/PIN lock, APK Integrity badge, Tink-encrypted `.wateera` backup), and **Updates & Developer** (GitHub auto-updater, announcements, ownership card, and strictly gated Developer Broadcast Console). |

**Additional Surfaces:**
- **4-Step Localized Onboarding Wizard** (`OnboardingWizard.kt`)
- **Quick-Add Bilingual NLP Sheet & Voice Ramble** (`ArabicTaskNlpParser.kt`)
- **Global Instant Search (`@Fts4`) & Trash Recovery** (`GlobalSearchSheet.kt`) with direct deep-link navigation
- **4 Live Jetpack Glance Home Screen Widgets** (Today Tasks, Prayer Countdown, Habit Check-in, Countdown & Focus via `WateeraWidgetUpdater.kt`)
- **Quick Settings Tile** (`QuickTaskTileService.kt` — `AppCompatActivity`, localized, await-before-finish)

---

## 🔤 Offline Bilingual Font Library (13 Bundled Fonts)

All fonts are bundled locally in `app/src/main/res/font/` (100% offline, with explicit `FontVariation.weight` mappings for variable fonts and `letterSpacing = 0.sp` for Arabic scripts):

| Category | Bundled Fonts |
|---|---|
| **Arabic (6)** | `IBM Plex Sans Arabic` (default), `Cairo`, `Tajawal`, `Alexandria`, `Rubik`, `Amiri` |
| **Latin / English (6)** | `Plus Jakarta Sans` (default), `Inter`, `Outfit`, `DM Sans`, `Space Grotesk`, `Merriweather` (lightweight static Regular/Bold) |
| **Code Blocks (1)** | `JetBrains Mono` (auto-applied to Smart Notebook code blocks) |

---

## 🌍 7 Supported Locales (100% Key Parity — 364 Keys Each)

Instant per-app switching via `AppCompatDelegate.setApplicationLocales` + `AppLocalesMetadataHolderService` (Android 8–16):

| Locale | Language | Direction |
|---|---|---|
| `ar-rEG` | العربية (مصر) | RTL |
| `ar` | العربية (الفصحى) | RTL |
| `ur` | اردو (Urdu) | RTL |
| `en` | English | LTR |
| `fr` | Français | LTR |
| `tr` | Türkçe | LTR |
| `id` | Bahasa Indonesia | LTR |

---

## 🔒 Security & Privacy Architecture

- **Strict HTTPS-Only Networking (`network_security_config.xml`):** Cleartext HTTP blocked globally (`cleartextTrafficPermitted="false"`); user CAs restricted strictly to `<debug-overrides>`.
- **Safe External Intents (`SafeIntentHelper.kt`):** Rejects non-`https://` schemes (`http://`, `file://`, `javascript:`, `intent://`) on notification and announcement actions.
- **Offline APK Integrity Verification (`ApkIntegrityVerifier.kt`):** Verifies the live APK signing certificate SHA-256 against the official permanent release key in constant time (shown as a status badge in **Studio → Security**).
- **Hardware-Backed Encryption (`SensitiveFieldCipher.kt` & `CryptoBackupManager.kt`):** Google Tink **AES-256-GCM** backed by Android Keystore for encrypted `.wateera` backups, `AuthState`, and sensitive local fields.
- **Dual-Path Google Sign-In (`drive.file`):** Credential Manager + `AuthorizationClient` (primary) with AppAuth PKCE via Chrome Custom Tabs (`com.wateera.app:/oauth2redirect`) fallback.
- **Zero-Server Developer Announcements (`announcements.json`):** Polled every 15 minutes via `WorkManager` and on foreground (`ON_RESUME`, debounced 60s). Hidden Developer Broadcast Console strictly gated to verified `yousefzaky25@gmail.com`.

---

## ⚙️ Build, QA, Signing & Release (GitHub Actions Only)

All lint, unit tests, R8 Full Mode shrinking, APK signing, and emulator visual QA run strictly in **GitHub Actions** (zero local Gradle builds):

- **CI/CD & Release Workflow:** [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml) (JDK 17, R8 Full Mode, Compose stability config).
- **Cloud Emulator Visual QA:** [`.github/workflows/emulator-qa.yml`](.github/workflows/emulator-qa.yml) (`workflow_dispatch`, API 34 Pixel 6, captures PNG screenshots across Onboarding, Today, Rhythm, Growth, and Studio layouts + logcat report).
- **Required Release Secrets:** `SIGNING_KEYSTORE_BASE64`, `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` (enforced on `v*` tags; debug builds are isolated via `applicationIdSuffix = ".debug"`).
- **OAuth Secrets:** `WATEERA_GOOGLE_WEB_CLIENT_ID`, `WATEERA_GOOGLE_ANDROID_CLIENT_ID`.
- **Unit Test Suite:** `ThemeContrastTest`, `GitHubUpdateCheckerTest`, `GitHubAnnouncementManagerTest`, `ArabicTaskNlpParserTest`, `GoogleDriveSyncErrorTest`, `DeveloperAuthGuardTest`, `SafeIntentHelperTest`, `ApkIntegrityAndCipherTest`, `WateeraCoreTest`.
- **Ship a New Release:**
  ```bash
  git tag v4.0.0
  git push origin v4.0.0
  ```
  GitHub Actions publishes **only** the signed `app-release.apk` with Arabic release notes extracted from [`CHANGELOG_AR.md`](CHANGELOG_AR.md).

---

## Ownership & License

**Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.**

Unauthorized copying, modification, redistribution, or use of the source code or application without prior written permission from the developer is strictly prohibited.

See [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), and [`OWNERSHIP.md`](OWNERSHIP.md).

- **Developer:** Eng. Youssef Reda
- **Phone / WhatsApp:** +20 101 958 4594 (`01019584594`)
- **Email:** yousefzaky25@outlook.com

## 📚 Engineering Docs (v4.2.0)
- [Architecture](docs/architecture/ARCHITECTURE.md) · [Feature Map](docs/architecture/FEATURE_MAP.md)
- [Security Review](docs/security/SECURITY_REVIEW.md) · [Database Migrations](docs/migrations/DATABASE_MIGRATIONS.md)
- [QA Matrix](docs/quality/QA_MATRIX.md) · [Baseline Audit](docs/audit/BASELINE.md) · [Pros & Cons](docs/audit/PROS_CONS.md)
