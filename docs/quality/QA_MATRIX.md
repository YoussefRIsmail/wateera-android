# QA Matrix (v4.2.0)

Legend: ✅ automated in CI · 🟡 emulator QA workflow (screenshots/logcat) · ⬜ manual / not yet verified

| Area | Coverage | Status |
|---|---|---|
| Lint (blocking, `abortOnError = true`) | `lintDebug` | ✅ |
| Unit tests | `testDebugUnitTest` (NLP, crypto, KDF V3, auth guards, updater, announcements, intents, theme contrast, domain use cases, router) | ✅ |
| i18n parity + placeholders + literal `%` | `scripts/check_i18n.py` — 7 locales × 364 keys | ✅ |
| Debug + signed release build | `assembleDebug`, fail-closed `assembleRelease` | ✅ |
| Room schema export | `exportSchema = true` → `app/schemas` | ✅ |
| Emulator launch / screens / crash scan | `emulator-qa.yml` (API 34) | 🟡 |
| API levels 26–36 | only API 34 emulator automated | ⬜ |
| Locales ar-EG, ar, ur (RTL) / en, fr, tr, id (LTR) | string parity ✅; visual RTL via emulator AR run | 🟡 |
| Themes: 4 surface modes, dynamic color | contrast unit test ✅; visual ⬜ | 🟡 |
| Font scale 0.85–2.0, 360dp width, tablets/landscape | ⬜ |
| TalkBack, 48dp targets, reduced motion | 48dp touch targets & Checkbox/Button semantics on Today/Habits/Notebook ✅; reduced motion honoured in splash/transitions ✅; full TalkBack pass ⬜ |
| Migration 1→2→3 on real old DB | migrations explicit; instrumentation `MigrationTestHelper` test ⬜ (next) |
| Backup restore cross-device (V2 Tink device-bound vs V3 portable) | V3 JVM round trip ✅; device ⬜ |
| Alarms after reboot / TZ change, widgets, QS tile | ⬜ |
