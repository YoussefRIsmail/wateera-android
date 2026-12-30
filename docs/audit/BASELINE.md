# Wateera Android — Verified Baseline Inventory (`Phase 0`)

- **Repository:** `https://github.com/YoussefRIsmail/wateera-android`
- **Branch & Commit Reviewed:** `main` @ `d2e1269` (tag `v4.1.0`)
- **Audit Date:** 2026-12-30
- **Ownership:** Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda (`LICENSE`, `NOTICE`, `OWNERSHIP.md`)

---

## 1. Build, SDK & Toolchain Baseline

| Property | Verified Value | Source |
|---|---|---|
| `applicationId` | `com.wateera.app` (`.debug` suffix on `debug` buildType) | `app/build.gradle.kts:17,84` |
| `versionCode` / `versionName` | `23` / `"4.1.0"` (baseline before Phase 1–6 upgrade) | `app/build.gradle.kts:20-21` |
| `minSdk` / `targetSdk` / `compileSdk` | `26` / `35` / `36` | `app/build.gradle.kts:14,18-19` |
| JDK / Kotlin / AGP | JDK `17` / Kotlin `2.2.20` / AGP `8.13.2` / KSP `2.2.20-2.0.2` | `gradle/libs.versions.toml:2-4` |
| Jetpack Compose | BOM `2025.12.00`, Material 3 `1.4.0`, Stability config `app/compose_stability.conf` | `gradle/libs.versions.toml:7-8`, `app/build.gradle.kts:126` |
| Persistence | Room `2.8.5` (schema `v3`), Preferences DataStore `1.3.0` | `gradle/libs.versions.toml:15-16` |
| Security & Auth | Google Tink `1.20.0`, Biometric `1.4.0`, Credential Manager `1.5.0`, AppAuth `0.11.1` | `gradle/libs.versions.toml:19-25` |
| Background & Widgets | WorkManager `2.11.2`, Jetpack Glance `1.2.0` | `gradle/libs.versions.toml:17-18` |
| R8 Shrinking | `android.enableR8.fullMode=true`, `android.r8.optimizedResourceShrinking=true` | `gradle.properties:8-9` |
| Supported Locales (7) | `values` (`en`), `values-ar`, `values-ar-rEG`, `values-fr`, `values-id`, `values-tr`, `values-ur` (364 keys each) | `scripts/check_i18n.py` |

---

## 2. Entry Points, Screens & Navigation Baseline

### Android Manifest Components (`app/src/main/AndroidManifest.xml`)
- **Activities:**
  - `.MainActivity` (`singleTop`, `MAIN`/`LAUNCHER`, `ACTION_SEND` `text/plain` Share Clipper, app shortcuts).
  - `.system.QuickAddActivity` (`AppCompatActivity`, translucent quick-task entry from Quick Settings tile & shortcuts).
  - `net.openid.appauth.RedirectUriReceiverActivity` (OAuth 2.0 PKCE redirect receiver).
- **Services:**
  - `.system.QuickTaskTileService` (`BIND_QUICK_SETTINGS_TILE`).
  - `.core.push.WateeraMessagingService` (optional FCM listener when configured).
  - `androidx.appcompat.app.AppLocalesMetadataHolderService` (`autoStoreLocales=true` for Android 8–12).
- **Receivers:**
  - `.core.alarms.ReminderReceiver` (exact prayer, pre-adhan, and task alarms).
  - `.core.alarms.BootReceiver` (`BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED` → `RescheduleAlarmsWorker`).
- **App Widgets (4 Glance Receivers):**
  - `TodayTasksWidgetReceiver`, `PrayerCountdownWidgetReceiver`, `HabitMiniWidgetReceiver`, `CountdownFocusWidgetReceiver`.

### Primary Navigation Model (4-Tab Floating Pill)
1. **Today (`النهاردة` — `ui/today/TodayScreen.kt`):** Greeting & Hijri/Gregorian header, Canvas progress Hero Card, next prayer countdown, overbooked replan banner, Morning/Evening ritual sheets, Top-3 card, quick templates, energy filter, prayer-interval grouping toggle, swipeable `WateeraTaskCard` list with inline Focus button.
2. **Rhythm (`الإيقاع` — `ui/hubs/RhythmScreen.kt`):**
   - `HabitsScreen.kt`: XP card, boolean & quantitative habits (`40dp` `−`/`+` buttons, `LinearProgressIndicator`, 21-day heatmap, streak freeze), event countdowns.
   - `WorshipScreen.kt`: Prayer times & Qibla compass, Salah & Qada tracker (with excused pause), Athkar cards & Khatmah calculator.
   - `DigitalTasbeehPane`: Dedicated haptic digital Tasbeeh with 33/99/100 goals and 5 localized dhikr chips.
3. **Growth (`النمو` — `ui/hubs/GrowthScreen.kt`):**
   - `PlansScreen.kt`: 24h visual timeline, weekly recurring grid, Eisenhower matrix, `elapsedRealtime()` Pomodoro focus timer + procedural offline `AmbientAudioPlayer`.
   - `NotebookScreen.kt`: Block-based editor (`PARAGRAPH`, `HEADING_2`, `CHECKLIST`, `BULLET`, `CALLOUT`, `CODE`), per-block `AUTO/RTL/LTR`, `[[backlinks]]`, Markdown & PDF export.
   - `RoadmapsScreen.kt`: Goal roadmaps (List/Kanban), milestones with 1-tap "Add to Today", Learning Resources library.
4. **Studio (`الاستوديو` — `ui/settings/SettingsScreen.kt` & `feature/studio/*`):**
   - Live search bar + compact 3-layout switcher (`HUB` / `ACCORDION` / `BENTO`).
   - Sections: Feature Studio (8 groups, 27 flags, 3 presets, starter template packs), Appearance & Languages (4 surface modes, 3 palettes, 7 locales + Auto, 13 bundled offline fonts, `85%–125%` font scale), Prayer & OEM Battery, Security & Backup (Biometric lock, APK SHA-256 integrity badge, Tink `.wateera` backup, Dual-Path Google Drive Sign-In, GitHub Release updater, GitHub `announcements.json` feed, Ownership notice, and `yousefzaky25@gmail.com`-gated Developer Broadcast Console).

---

## 3. Baseline CI & Automated Test Evidence

- **Latest Verified CI Build (`v4.1.0` @ `d2e1269`):** GitHub Actions run `#52713544437` — **PASSED** (`check_i18n.py` + `lintDebug` + `testDebugUnitTest` + `assembleDebug` + signed `assembleRelease`).
- **Latest Cloud Emulator Visual QA (API 34 Pixel 6):** GitHub Actions run `#52704555325` — **PASSED** (15 PNG screenshots across Onboarding AR/EN, Today, Quick Add, Habits, Worship, Tasbeeh, Plans, Notebook, Roadmaps, Studio Hub/Bento/Accordion, Back Navigation).
- **Existing Unit Test Suites (9 files in `app/src/test/`):**
  `ApkIntegrityAndCipherTest`, `ArabicTaskNlpParserTest`, `DeveloperAuthGuardTest`, `GitHubAnnouncementManagerTest`, `GitHubUpdateCheckerTest`, `GoogleDriveSyncErrorTest`, `SafeIntentHelperTest`, `ThemeContrastTest`, `WateeraCoreTest`.

---

## 4. Verified Baseline Gaps Addressed in Phases 1–6

1. **Dual ViewModel Ownership:** `MainActivity.kt` still binds exclusively to `WateeraViewModel` while `feature/*` ViewModels exist in parallel without `MainActivity` delegation, and `WateeraViewModel` maintains a separate `_todayEpochDay` instead of delegating to `TodayDateProvider`.
2. **Database Destructive Fallback & Unexported Schema:** `WateeraDatabase` has `exportSchema = false` and `AppModule` configures `.fallbackToDestructiveMigration(dropAllTables = false)`.
3. **Passphrase Backup KDF:** `CryptoBackupManager` (`WATEERA_TINK_V2:`) derives passphrase keys via single-pass `SHA-256("wateera::$passphrase")` without salt or key-stretching iterations.
4. **Legacy DataStore Token Key:** `UserPreferences` still exposes `googleDriveToken` (`google_drive_token` key in plaintext Preferences DataStore).
5. **Release Signing Fallback & CI Permissions:** `app/build.gradle.kts` falls back to debug signing when `SIGNING_KEYSTORE_PATH` is missing instead of failing closed on release packaging tasks; `.github/workflows/android-build.yml` grants `contents: write` at top level and sets `abortOnError = false` on Lint.
6. **README Key Count Mismatch & Placeholder Parity:** `README.md` badge states `364 keys` while section heading line 64 still states `351 Keys Each`; `scripts/check_i18n.py` checks key parity and XML syntax but not `%1$s`/`%1$d` placeholder parity.
7. **Cloudflare Worker Guardrails:** `backend/cloudflare-worker/src/index.ts` lacks request size caps, KV TTL retention, and FCM token redaction on `/api/admin/devices`.
