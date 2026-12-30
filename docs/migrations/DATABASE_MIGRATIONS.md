# Wateera Database Schema & Migration Policy (`DATABASE_MIGRATIONS.md`)

## 1. Database Identity
- **Database File Name:** `wateera.db` (must **never** change across updates)
- **Room Database Class:** `com.wateera.app.core.database.WateeraDatabase`
- **Current Schema Version:** `3`
- **Schema Export Directory:** `app/schemas/com.wateera.app.core.database.WateeraDatabase/` (`exportSchema = true`)
- **Destructive Fallback Policy:** **FORBIDDEN** in production (`fallbackToDestructiveMigration` removed so user data is never silently dropped).

---

## 2. Historical Schema & Migration Chain

### Version `1` (Initial Production Schema)
Core offline-first tables:
- `tasks` (`id` PK)
- `habits` (`id` PK)
- `habit_logs` (`(habitId, epochDay)` composite PK, ` ON DELETE CASCADE` FK → `habits.id`)
- `roadmaps` (`id` PK)
- `milestones` (`id` PK, `ON DELETE CASCADE` FK → `roadmaps.id`)
- `learning_resources` (`id` PK)
- `notes` (`id` PK)
- `note_links` (`(sourceNoteId, targetTitle)` composite PK)
- `global_search_fts` (`@Fts4` virtual table indexing `entityId`, `entityType`, `title`, `body`)
- `worship_logs` (`epochDay` PK)
- `pomodoro_sessions` (`id` PK)
- `countdowns` (`id` PK)

### `MIGRATION_1_2` (`v1 → v2`)
Additive migration introducing local caching for developer announcements:
- `CREATE TABLE IF NOT EXISTS announcements (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, body TEXT NOT NULL, actionLabel TEXT NOT NULL, actionUrl TEXT NOT NULL, createdAt TEXT NOT NULL, receivedAt INTEGER NOT NULL)`

### `MIGRATION_2_3` (`v2 → v3`)
Additive performance-index migration accelerating daily queries, soft-delete filtering, and sorting:
- `index_tasks_deletedAt`, `index_tasks_scheduledEpochDay`
- `index_notes_deletedAt`, `index_notes_dailyEpochDay`, `index_notes_updatedAt`
- `index_habits_deletedAt`, `index_roadmaps_deletedAt`, `index_learning_resources_deletedAt`, `index_countdowns_deletedAt`

---

## 3. Rules for Future Schema Changes (`v3 → v4+`)
1. Every schema change **must** increment `version` by `+1` and provide an explicit `Migration(n, n + 1)` registered in `WateeraMigrations.ALL`.
2. Prefer additive SQL (`ALTER TABLE ... ADD COLUMN ... DEFAULT ...`, `CREATE TABLE IF NOT EXISTS`, `CREATE INDEX IF NOT EXISTS`).
3. Commit the generated Room `schemas/.../<version>.json` file alongside the migration.
4. Any change to `WateeraBackupPayload` fields **must** assign default values on `@Serializable` properties (`ignoreUnknownKeys = true; encodeDefaults = true`) so older `.wateera` backups always deserialize cleanly.

---

## 4. Portable Backup Compatibility Matrix (`.wateera`)

| Header Magic | Mode Byte | KDF & Cipher | Portability & Compatibility |
|---|---|---|---|
| `WATEERA_TINK_V2:` | `0` | Android Keystore Tink `AES256_GCM` (AAD `"device"`) | Same-device hardware-bound backup; supported by importer. |
| `WATEERA_TINK_V2:` | `1` | Legacy `SHA-256("wateera::$passphrase")` + `AesGcmJce` (AAD `"passphrase"`) | Legacy cross-device backup; **read-supported forever** for backward compatibility, no longer emitted on new exports. |
| `WATEERA_KDF_V3:` | `0` | Android Keystore Tink `AES256_GCM` (AAD `"wateera-v3-device"`) | Default same-device hardware-bound export when no passphrase is supplied. |
| `WATEERA_KDF_V3:` | `1` | 16-byte `SecureRandom` salt + `PBKDF2WithHmacSHA256` (`210,000` iterations) + `AesGcmJce` 256-bit (AAD `"wateera-v3-passphrase"`) | **Default portable cross-device export** when user sets a passphrase. Restorable on any Android device running Wateera `v4.2.0+`. |
