# Wateera Android — Evidence-Based Strengths, Weaknesses & Risk Register (`PROS_CONS.md`)

## 1. Verified Strengths (Retain & Protect)

| Area | Evidence | Assessment |
|---|---|---|
| **Offline-First Core** | `PrayerEngine.kt`, `ArabicTaskNlpParser.kt`, `AmbientAudioPlayer.kt`, `WateeraFonts.kt` (13 bundled TTFs), Room `@Fts4` (`Entities.kt:238`) | 100% functional without network or account login. |
| **Transactional Compound Writes** | `WateeraRepository.kt` wraps `saveTask`, `toggleTaskComplete` (with recurrence spawning), `saveNote` (with `[[backlinks]]`), `toggleHabitLog`, `rebuildSearchIndex`, and `restoreFromBackupPayload` inside `database.withTransaction` | Strong protection against partial local writes and duplicate recurring tasks. |
| **WCAG AA+ Color Contrast & Soft Dark** | `ThemePresets.kt` (`#0B7A70` primary with `5.21:1` white contrast; zero `#000000` surfaces) + `ThemeContrastTest.kt` | Verified by automated contrast tests and API 34 emulator screenshots. |
| **Hardware-Backed Local Crypto** | `WateeraAuthManager.kt` & `SensitiveFieldCipher.kt` use Google Tink `AES256_GCM` backed by `android-keystore://` without deprecated `androidx.security.crypto` | Modern cryptographic primitives for device-bound secrets. |
| **HTTPS-Only & Safe Intents** | `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`) + `SafeIntentHelper.kt` + `SafeIntentHelperTest.kt` | Blocks cleartext HTTP and `javascript:`/`file:`/`intent:` URI injection. |
| **Strict Master Admin Gating** | `DeveloperPushManager.kt` + `DeveloperAuthGuardTest.kt` + `backend/cloudflare-worker/src/index.ts:45` | Admin UI and Worker endpoints strictly require verified `yousefzaky25@gmail.com`. |

---

## 2. Verified Weaknesses & Risks (Prioritized Remediation)

| ID | Severity | Finding & Exact File Reference | Remediation |
|---|---|---|---|
| **R-01** | **CRITICAL** | **Destructive Room migration fallback & unexported schema:** `AppModule.kt:76` calls `.fallbackToDestructiveMigration(dropAllTables = false)` and `WateeraDatabase.kt:23` sets `exportSchema = false`. Any future unmapped version bump could wipe user tables. | Enable `exportSchema = true`, commit `app/schemas/com.wateera.app.core.database.WateeraDatabase/3.json`, extract `WateeraMigrations.kt`, and remove destructive fallback. |
| **R-02** | **HIGH** | **Weak passphrase KDF on portable backups:** `CryptoBackupManager.kt:49-53` derives the 256-bit AES key via single-round `SHA-256("wateera::$passphrase")` with no random salt or iteration cost. | Add versioned `WATEERA_KDF_V3:` format with 16-byte `SecureRandom` salt, `PBKDF2WithHmacSHA256` (`210,000` iterations), versioned AAD, and AES-256-GCM while keeping `WATEERA_TINK_V2:` import backward-compatible. |
| **R-03** | **HIGH** | **Obsolete plaintext token key in DataStore:** `UserPreferences.kt:111,173,268` retains `googleDriveToken` (`google_drive_token` key) in unencrypted Preferences DataStore alongside `WateeraAuthManager`'s Tink-encrypted store. | Deprecate and actively scrub `google_drive_token` from DataStore whenever preferences are updated or account state changes; store tokens exclusively in `WateeraAuthManager`. |
| **R-04** | **HIGH** | **Release build fallback to debug signing:** `app/build.gradle.kts:79-81` falls back to `signingConfigs.getByName("debug")` when `SIGNING_KEYSTORE_PATH` is absent. | Fail closed in Gradle task graph whenever any `*Release*` packaging/assembly task executes without a valid release keystore, and isolate release APK assembly in CI. |
| **R-05** | **MEDIUM** | **Coexisting ViewModel generations & duplicated date state:** `MainActivity.kt` still routes through `WateeraViewModel` (which holds its own `_todayEpochDay`) rather than sharing `TodayDateProvider` and delegating cleanly to feature ViewModels/use cases. | Unify date rollover on `TodayDateProvider`, extract testable domain use cases (`domain/usecase/`), and wire feature ViewModels cleanly into the app shell without breaking existing flows. |
| **R-06** | **MEDIUM** | **CI permissions & non-blocking Lint:** `.github/workflows/android-build.yml:20` sets workflow-wide `contents: write`, and `app/build.gradle.kts:101` sets `abortOnError = false`. | Set top-level `permissions: contents: read`, split release publishing into a dedicated least-privilege job with `contents: write`, and enable `abortOnError = true` (with `checkReleaseBuilds = false` / targeted baseline rules if needed). |
| **R-07** | **LOW** | **i18n placeholder validation & README count mismatch:** `README.md:64` says `351 Keys Each` while badge says `364 keys`; `scripts/check_i18n.py` does not validate `%1$s`/`%1$d` placeholder parity. | Upgrade `scripts/check_i18n.py` to enforce format-specifier parity across all 7 locales and synchronize `README.md` counts. |
| **R-08** | **LOW** | **Cloudflare Worker push relay hardening:** `backend/cloudflare-worker/src/index.ts` returns raw `fcmToken` values in `/api/admin/devices`, lacks payload size limits, and stores KV entries without TTL. | Redact `fcmToken` in admin device listings, validate payload length/fields, check token `exp`, and set 90-day KV `expirationTtl`. |
