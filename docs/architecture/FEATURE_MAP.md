# Feature Map — screen → action → ViewModel → use case → repository → DAO/service → test

| Screen | Action | ViewModel | Use case | Repository | DAO / service | Test |
|---|---|---|---|---|---|---|
| Today | Quick add (NLP) | `TodayViewModel.addTaskFromNlp` | `ArabicTaskNlpParser` | `saveTask` | `TaskDao`, `SearchDao`, `AlarmScheduler` | `ArabicTaskNlpParserTest` |
| Today | Complete / reopen | `toggleTaskComplete` | `ComputeNextRecurrenceUseCase` | `toggleTaskComplete` (txn, dedup spawn) | `TaskDao` | `WateeraDomainUseCasesTest` |
| Today | Snooze / delete / rollover / replan | `snoozeTask` / `deleteTask` / `rollIncompleteToTomorrow` / `replanRemaining` | — | same-named | `TaskDao` | CI build |
| Today | Prayer-anchored templates | `applyQuickTemplate` | `GetPrayerTimesUseCase` (cached) | `resolvePrayerAnchoredTasks` | `PrayerEngine` | `WateeraDomainUseCasesTest` |
| Rhythm › Habits | Log / increment / freeze | `RhythmViewModel.toggleHabit` / `freezeHabit` | streak recompute | `toggleHabitLog` (txn, idempotent XP) | `HabitDao` | CI build |
| Rhythm › Worship | Salah / athkar / Khatmah / Qada / Ramadan | `updateWorship`, setters | — | `saveWorshipLog` | `WorshipDao`, DataStore | CI build |
| Rhythm › Countdowns | Save / delete | `saveCountdown` / `deleteCountdown` | — | same | `CountdownDao`, widgets | CI build |
| Growth › Focus | Start / pause / +5 / reset / ambient | `GrowthViewModel.togglePomodoro` … | monotonic clock | `recordPomodoro` | `PomodoroDao`, `AmbientAudioPlayer` | CI build |
| Growth › Notebook | Save / delete / daily note / export | `saveNote` / `deleteNote` / `getOrCreateDailyNote` / `exportNoteAndShare` | backlink extraction | `saveNote` (txn) | `NoteDao`, `NoteExporter`, FileProvider | CI build |
| Growth › Roadmaps | Milestone → Today | `scheduleMilestoneToday` | `PromoteMilestoneToTaskUseCase` | `promoteMilestoneToToday` (txn) | `TaskDao` | `WateeraDomainUseCasesTest` |
| Growth › Resources | Save / delete / share-to-clip | `saveResource` / `WateeraViewModel.clipSharedText` | — | `saveResource` | `LearningResourceDao` | CI build |
| Search sheet | Query / open / restore | `WateeraViewModel.search` / `restoreTask` / `restoreNote` | `SanitizeSearchQueryUseCase`, `WateeraRouter` | `searchGlobal` | FTS4 `SearchDao` | `WateeraDomainUseCasesTest` |
| Studio › Appearance/Language | Theme, fonts, scale, locale | `WateeraViewModel` setters | — | — | DataStore, `LocaleHelper` | `ThemeContrastTest`, `check_i18n.py` |
| Studio › Security | App lock, privacy blur | `setLockScope` / `setPrivacyBlur` | — | — | BiometricPrompt, FLAG_SECURE | CI build |
| Studio › Backup | Export / import / Drive sync / restore | `exportEncryptedBackup` / `importEncryptedBackup` / `syncWithGoogleDrive` | — | `buildBackupPayload` / `restoreFromBackupPayload` (txn) | `CryptoBackupManager` (V3 PBKDF2), `GoogleDriveSyncManager` | `CryptoBackupKdfTest`, crypto tests |
| Studio › Updates | Check / download / install | `checkForUpdates` / `downloadAndInstallUpdate` | — | — | `GitHubUpdateChecker` (HTTPS, signature) | updater tests |
| System | QS tile / shortcuts / widgets | `QuickAddActivity`→`TodayViewModel`; `WateeraRouter.routeForAppShortcut` | — | — | TileService, Glance | `WateeraDomainUseCasesTest` |
