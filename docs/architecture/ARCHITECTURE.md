# Wateera Architecture (v4.2.0)

> Proprietary — All Rights Reserved © 2026 Eng. Youssef Reda.

## Layers (single Gradle module, enforced by package boundaries)

| Package | Responsibility | May depend on |
|---|---|---|
| `MainActivity`, `navigation/` | App shell, typed routes (`WateeraHubTab`, `WateeraRouter`), back stack, deep links/shortcuts | feature, ui, core |
| `feature/{today,rhythm,growth,studio,onboarding,shell}` | One authoritative `@HiltViewModel` per destination | domain, core |
| `ui/**` | Stateless/near-stateless Compose screens; render state, emit callbacks | core.theme, core.database models |
| `domain/usecase` | Pure Kotlin rules: `ComputeNextRecurrenceUseCase`, `SanitizeSearchQueryUseCase`, `PromoteMilestoneToTaskUseCase`, cached `GetPrayerTimesUseCase` | core models only |
| `core/repository` | `WateeraRepository` — single source of truth, Room transactions, FTS index upkeep | core.database |
| `core/database` | Room entities, DAOs, `WateeraMigrations`, exported schemas (`app/schemas`) | — |
| `core/{security,auth,sync,alarms,audio,widgets,updater,push}` | Platform services behind small APIs | core |
| `core/common` | `UiFeedbackBus` (one-off snackbar effects), `core/time/TodayDateProvider` (date rollover) | — |

## State ownership

| Destination | Owner | Owns |
|---|---|---|
| Today | `TodayViewModel` | tasks, NLP quick add, templates, replan, rollover, reflection |
| Rhythm | `RhythmViewModel` | habits + logs, worship, countdowns, Ramadan/Khatmah/Qada |
| Growth | `GrowthViewModel` | Pomodoro (monotonic `elapsedRealtime`), ambient audio lifecycle, notes, backlinks, roadmaps, milestones, resources |
| Studio / shell | `WateeraViewModel` (coordinator) | prefs, flags, lock, updates, announcements, auth, Drive backup, search & trash, onboarding |

Rule: a given flow/action has exactly one owner; duplicates were removed in Phase 2.

## Data flow

```mermaid
flowchart LR
  UI["Compose screen"] -- action --> VM["Feature ViewModel"]
  VM -- invoke --> UC["Domain use case"]
  VM --> R["WateeraRepository"]
  UC --> R
  R --> DAO["Room DAO / DataStore"]
  DAO -- Flow --> R -- Flow --> VM -- StateFlow --> UI
  VM -- one-off --> BUS["UiFeedbackBus"] --> SHELL["Snackbar host"]
```

## Dependency rules
1. Composables contain no business rules or IO.
2. Features never import another feature's ViewModel; cross-feature navigation goes through `WateeraRouter`.
3. Domain use cases are pure and JVM-unit-tested (`WateeraDomainUseCasesTest`).
4. Schema changes require an explicit migration in `WateeraMigrations` + exported schema JSON; destructive fallback is forbidden.
5. Network features (Drive, updates, announcements, push relay) are optional; core features work offline without an account.
