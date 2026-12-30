# Security Review (v4.2.0)

## What leaves the device — and when
| Data | Destination | Trigger | Protection |
|---|---|---|---|
| Encrypted backup blob | User's own Google Drive (appDataFolder) | Only when signed in and user taps Sync | AES-256-GCM; passphrase → PBKDF2 V3 |
| Device id + email | Drive device registry | Sync | User's own Drive |
| Release metadata request | GitHub Releases API | Update check (toggle) | HTTPS, APK signature verified |
| `announcements.json` fetch | GitHub raw | Periodic, dismissible | HTTPS, never blocks startup |
| FCM token + email | Cloudflare Worker (optional) | Only if push enabled | Google ID token verified, 90-day TTL |
No analytics, ads, or mandatory account.

## Fixes in this release
1. **Backup KDF:** new `WATEERA_KDF_V3` format — 16-byte random salt, PBKDF2-HMAC-SHA256 × 210,000, AES-256-GCM, versioned AAD, 64 MB decompression cap. `WATEERA_TINK_V2` still imports.
2. **Plaintext token:** DataStore `googleDriveToken` no longer read; key actively removed. Tokens only in Tink-encrypted auth store.
3. **Database:** destructive migration fallback removed; schemas exported.
4. **Release signing:** fail-closed — release tasks abort without a keystore.
5. **CI:** `contents: read` by default; `contents: write` only in `publish-release`.
6. **Backups/transfer:** `data_extraction_rules.xml` excludes Keystore-bound keysets.
7. **Worker:** 16 KB body cap, `iss`+`exp` checks, KV TTL, FCM tokens redacted from admin listing.
8. **Intents:** `SafeIntentHelper` HTTPS allow-only; shortcuts mapped via typed `WateeraRouter`.

## Remaining risks
- PBKDF2 (not Argon2id) chosen for zero-dependency portability; weak passphrases still guessable offline.
- Third-party GitHub Actions pinned by tag, not SHA.
- Worker rate limiting relies on Cloudflare defaults.
- Biometric lock state not persisted across process death by design (re-locks).
