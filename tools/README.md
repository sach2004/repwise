# Tools (not shipped in the app)

- `build_pure.sh` — compiles the Android-free packages (`domain`, `content`, `animation/model`) with the Kotlin compiler bundled in Gradle (`/opt/gradle/lib`). Adjust the `L=` path to your Gradle install's `lib` folder.
- `test_pure.sh` — compiles those packages plus `app/src/test` and runs the JUnit 4 suites. Useful for fast engine iteration without the Android toolchain.
- `PoseDebug.kt` + `render.sh` — renders the start / middle / end frame of every exercise animation to PNG (Java2D) and reports joint-limit or floor-contact problems. Use it when authoring or editing keyframes in `content/exercise/*Exercises.kt`. `docs/exercise-demos.png` was produced with it.
