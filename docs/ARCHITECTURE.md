# Repwise — Architecture & Decisions

## Stack
Kotlin 2.2 · Jetpack Compose (Material 3, custom design system) · MVVM with unidirectional state
(`StateFlow` per screen) · Coroutines/Flow · Room · DataStore (Preferences) · Hilt · WorkManager ·
Navigation Compose · kotlinx.serialization (backup format).

## Module / package layout (single Gradle module — deliberate)
```
com.repwise.app
├── domain/            Pure Kotlin. No Android imports. Unit-tested on the JVM.
│   ├── model/         Enums, UserProfile, Programme/Session/Prescription models
│   ├── engine/        ProgramGenerator, ExerciseSelector, VolumePlanner, DurationEstimator,
│   │                  TimeAdapter, ProgressionEngine, AdaptationEngine, Warmups, OneRepMax
│   ├── nutrition/     NutritionCalculator, WeightTrend
│   └── progress/      StreakCalculator, PR detection
├── content/           Pure Kotlin content: ExerciseCatalog (+ animation keyframes),
│                      FoodDatabase, Articles
├── animation/         Pose maths (pure) + Compose Canvas renderer, BodyMap
├── data/              Room (entities, DAOs, DB), DataStore stores, repositories, backup
├── notifications/     Channels, ReminderScheduler, workers, rest-timer alert
├── core/designsystem/ Theme, colour, type, spacing, components
└── ui/                Feature screens + ViewModels (onboarding, home, workout, nutrition,
                       progress, profile, learn) and navigation
```
A single module keeps build times and complexity low for a one-person codebase; the `domain` and
`content` packages are kept Android-free so they can be split into a pure Kotlin module later
(e.g. for the Wear OS companion) without changes.

## Key decisions

| # | Decision | Why | Alternatives rejected |
|---|---|---|---|
| D1 | **Offline-first, no backend in v1** | All core features are local computations; health data stays on device; zero infra cost; works in gyms with poor signal. | Firebase/Supabase auth + sync: adds accounts, privacy surface and cost before there is a need. |
| D2 | **Backup = user-initiated JSON export/import via Storage Access Framework** | User controls where data goes (Drive, local, etc.). Versioned schema, validated on import, replace-all in one transaction. | Android Auto Backup (disabled: `allowBackup=false`) — opaque to users for health data. |
| D3 | **minSdk 26 (Android 8.0), target/compile 36** | Covers the vast majority of active devices; java.time available without desugaring; adaptive icons; notification channels. Health Connect features gated at runtime. | minSdk 24: little reach gain, more compatibility code. |
| D4 | **No SQLCipher** | Data lives in app-private storage, protected by the sandbox and by file-based encryption (mandatory on devices shipping Android 10+). No secrets or credentials are stored. SQLCipher adds ~3 MB, key-management complexity and slower queries for marginal benefit. | Revisit if cloud sync or shared-device mode is added. |
| D5 | **Exercise animations = Compose Canvas skeletal figure driven by keyframed joint angles** | Original, tiny (no asset files), offline, themable (light/dark), anatomically controllable (angles are authored per exercise and checked by unit tests for joint limits), and muscle highlighting is trivial. | Lottie: needs an animator and per-exercise JSON assets; AI images: anatomically unreliable (explicitly disallowed); stock photos: disallowed. |
| D6 | **Programme as a rotation, not a weekday calendar** | Missing a day never breaks the programme or forces doubling up; reminders still use the user's chosen weekdays. | Fixed weekday plans: brittle with real life. |
| D7 | **Deterministic generator (seeded)** | Same inputs → same programme, so tests are stable and "regenerate" is explicit (new seed). | Random generation each launch: incoherent training. |
| D8 | **System font with a tuned type scale and tabular numerals** | Zero download, respects OEM fonts and accessibility scaling, offline. | Bundled/downloadable fonts: extra weight or network dependency. |
| D9 | **WorkManager for reminders and rest-timer alerts** | Battery-friendly, survives reboots, respects Doze. Exact timing is not critical for these. | AlarmManager exact alarms: needs SCHEDULE_EXACT_ALARM, battery cost. Foreground service for workouts: planned for v1.1 together with ongoing-notification controls. |
| D10 | **No analytics/crash SDKs** | No third-party data flow. Crashes found via testing; a privacy-preserving opt-in crash reporter can be evaluated later. | Firebase Analytics/Crashlytics. |

## Data model (Room, schema v1)
- `programs` (id, seed, split, createdAt, active, configJson)
- `program_days` (programId, index, dayType, name, plannedJson = list of slot prescriptions)
- `workout_sessions` (id, programId, dayIndex, dayName, startedAt, endedAt, status
  IN_PROGRESS/COMPLETED/DISCARDED, plannedMinutes, readiness, notes, deload, reentry)
- `session_exercises` (id, sessionId, order, exerciseId, targetSets, repMin, repMax, rirTarget,
  restSec, suggestedKg, skipped, substitutedFrom, formFlag)
- `set_logs` (id, sessionExerciseId, setIndex, weightKg, reps, rir, isWarmup, completedAt)
- `foods` (custom foods only; built-in foods live in `FoodDatabase`)
- `food_logs` (id, date, meal, foodId, grams, kcal, protein, carbs, fat, fibre — denormalised
  snapshot so later food edits never rewrite history)
- `saved_meals` + `saved_meal_items`
- `water_logs` (id, date, ml, at)
- `body_weights` (id, date, kg) · `measurements` (id, date, type, cm) · `photos` (id, date, path)
- `streak_pauses` (weekStart)
- DataStore: `UserProfile` (serialized), nutrition overrides, reminder settings, units.

## Security & privacy architecture
- No network permission requested at all (`INTERNET` is not declared). The app cannot transmit data.
- `allowBackup=false`, data-extraction rules exclude everything.
- Progress photos are picked with the system Photo Picker (no storage permission) and copied into
  `filesDir/photos`; deleted with "Delete all data".
- Input validation in `domain/model/Validation.kt` (ranges for age, height, weight, reps, load,
  grams) used by both UI and import.
- Logging: no health data is logged; release builds strip `Log.d/v/i` via R8 rules.
- Permissions: `POST_NOTIFICATIONS` (requested in context when enabling reminders), `VIBRATE`,
  `RECEIVE_BOOT_COMPLETED` (WorkManager).
- Export file is plain JSON chosen by the user; the UI warns that it contains health data.

## Wearable seam
`domain/model/HealthDataSource` describes what a future source can provide (exercise sessions,
heart-rate samples, steps, sleep). v1 ships `NoopHealthDataSource`. A Health Connect
implementation needs only `androidx.health.connect:connect-client`, manifest permission
declarations and a rationale activity — no domain changes.
