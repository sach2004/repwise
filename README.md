# Repwise

A research-backed, offline-first Android training companion: a personalised programme, animated
exercise demonstrations, smart progression, nutrition tracking with Indian foods, and honest
progress tracking. No account, no ads, no internet permission.

| | |
|---|---|
| Platform | Android 8.0+ (minSdk 26), target/compile SDK 36 |
| Stack | Kotlin 2.2 · Jetpack Compose (Material 3, custom design system) · Room · DataStore · Hilt · WorkManager · Navigation Compose · kotlinx.serialization |
| Package | `com.repwise.app` (debug builds: `com.repwise.app.debug`) |

## What it does

- **Onboarding (6 short steps)** → a generated programme with a plain-English explanation of why
  that split, volume, rep range and effort level were chosen, plus nutrition targets.
- **Programme engine** — split by available days (full body / upper-lower / UL+PPL / PPL),
  equipment- and limitation-aware exercise selection, weekly volume balancing per muscle,
  evidence-based reps/RIR/rest, planned deloads, re-entry after breaks, readiness check-ins.
- **Time-adaptive sessions** — pick 20–90 minutes for today; low-priority work is trimmed first,
  non-competing exercises are supersetted, main lifts and warm-ups are protected, and the app shows
  exactly what changed.
- **Live workout** — previous performance, suggested weight/reps, weight & rep steppers, optional
  RIR, warm-up sets, rest timer (sound/vibration, ±15 s, background notification), skip,
  substitute, technique flag, pause, finish, discard, and *reopen* after an accidental finish.
  Sessions survive the app being closed.
- **Exercise library (56 exercises)** — every exercise has an original Canvas-drawn animated
  demonstration (play/pause/scrub/0.5×, motion path, target muscles highlighted), a body map,
  setup, steps, breathing, mistakes, safety notes and easier/harder alternatives. Works offline.
- **Nutrition** — Mifflin–St Jeor maintenance, goal-based targets with safety floor, explained
  line-by-line and manually adjustable; weight-trend-based adjustment suggestions; food log with
  ~100 foods (Indian staples and dishes, estimates clearly labelled), Indian plate combos, custom
  foods, saved meals, grams/ml/servings, water.
- **Progress** — calendar, weekly frequency vs plan, weekly consistency streak (rest days never
  break it; pause for illness/travel), volume, sets per muscle vs target, estimated-1RM trends,
  PRs, milestones, smoothed body-weight trend, measurements, private progress photos.
- **Learn** — 12 short articles with references.
- **Reminders** — workout, meals, hydration, weigh-in, weekly summary; all off by default.
- **Privacy** — data export/import (validated, all-or-nothing) and delete-everything.

Design decisions and evidence: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md),
[`docs/RESEARCH.md`](docs/RESEARCH.md), [`docs/PRODUCT_SPEC.md`](docs/PRODUCT_SPEC.md),
[`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md), [`docs/PRIVACY.md`](docs/PRIVACY.md),
[`docs/TESTING.md`](docs/TESTING.md).

## Build & run (macOS, Apple Silicon)

1. Install **Android Studio** (2025.2 "Otter" or newer — it must support AGP 8.13) and let it
   install the Android SDK 36 platform. JDK 17+ is bundled.
2. Generate the Gradle wrapper once (the repo doesn't ship wrapper binaries):
   ```bash
   brew install gradle            # if you don't have Gradle
   cd repwise && gradle wrapper --gradle-version 8.14.3
   ```
   (Or just open the folder in Android Studio and accept its offer to set up the wrapper.)
3. Open the `repwise` folder in Android Studio → let Gradle sync.
4. Run on a device (USB debugging on) or an emulator (Device Manager → any recent Pixel image,
   arm64).

Command line:
```bash
./gradlew assembleDebug                 # build
./gradlew installDebug                  # install on a connected device/emulator
./gradlew testDebugUnitTest             # JVM unit tests (engine, nutrition, catalogue)
./gradlew connectedDebugAndroidTest     # Room, repository and Compose UI tests (needs a device)
```
The UI test walks through onboarding, so run it on a fresh install
(`adb shell pm clear com.repwise.app.debug` first).

### Release build
Signing values are read from environment variables, so no secrets live in the repo:
```bash
export REPWISE_KEYSTORE=/path/to/release.jks
export REPWISE_KEYSTORE_PASSWORD=…  REPWISE_KEY_ALIAS=…  REPWISE_KEY_PASSWORD=…
./gradlew bundleRelease     # app/build/outputs/bundle/release/app-release.aab
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk
```
Create a keystore with `keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias repwise`.
Release builds use R8 shrinking and strip verbose logging.

## Project layout
```
app/src/main/java/com/repwise/app
├── domain/       pure Kotlin: models, programme engine, progression, nutrition, streaks
├── content/      exercise catalogue + animation keyframes, food database, articles
├── animation/    pose maths (pure) + Compose Canvas renderer, body map
├── data/         Room, DataStore, repositories, backup
├── notifications/ channels, reminders, rest-timer alerts (WorkManager)
├── core/designsystem/ theme + components
└── ui/           screens and view models
app/src/test          JVM unit tests (54)
app/src/androidTest   instrumented tests (Room, repositories, Compose UI)
tools/                JVM authoring tools: pose renderer, pure-Kotlin build/test scripts
docs/                 research, spec, architecture, design system, privacy, testing
```

## Verification status — read this

This project was built in a sandbox **without access to Google's Maven repository or the
Android SDK**, so the Android app module has **not yet been compiled or run**. What *was*
verified:

- All Android-free code (`domain`, `content`, `animation/model` — the programme engine,
  progression, time adaptation, nutrition maths, streaks, PRs, food data, exercise catalogue and
  every animation keyframe) was compiled with the Kotlin 2.0 compiler and **all 54 JVM unit tests
  pass** (`tools/test_pure.sh`).
- Every exercise animation was rendered to images and inspected; tests enforce joint limits,
  floor contact and continuous motion for all 56 exercises.
- All Android/Compose sources pass a Kotlin parse check (no syntax errors).

Expect a small number of compile fixes on first sync (e.g. a renamed API or a library version
that needs bumping). Dependency versions are pinned in `gradle/libs.versions.toml`.

## Known limitations / next steps

- **Food data verification**: values were transcribed by hand from USDA FoodData Central and
  typical labels; composite Indian dishes are recipe estimates (labelled "est." in the app).
  Before a public release, verify each entry against IFCT 2017 / FDC.
- **Units**: kilograms and centimetres only (lb/in planned).
- **Rest timer in background** uses WorkManager, which can be delayed a little under Doze; a
  foreground service with an ongoing notification is planned.
- **Wearables**: `HealthDataSource` is the seam for Health Connect (phone) and a Wear OS companion
  (Galaxy Watch, Health Services / Samsung Health Sensor SDK — the latter needs a Samsung
  partnership). See `docs/RESEARCH.md` §4.
- **Barcode scanning / online food search**: deliberately out of scope for an offline,
  no-internet v1.
