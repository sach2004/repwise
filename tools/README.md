# Tools (not shipped in the app)

- `build_pure.sh` — compiles the Android-free packages (`domain`, `content`, `animation/model`) with the Kotlin compiler bundled in Gradle (`/opt/gradle/lib`). Adjust the `L=` path to your Gradle install's `lib` folder.
- `test_pure.sh` — compiles those packages plus `app/src/test` and runs the JUnit 4 suites. Useful for fast engine iteration without the Android toolchain.
- `PoseDebug.kt` + `render.sh` — renders the start / middle / end frame of every exercise animation to PNG (Java2D) and reports joint-limit or floor-contact problems. Use it when authoring or editing keyframes in `content/exercise/*Exercises.kt`. `docs/exercise-demos.png` was produced with it.

## FigurePreview.kt
Java2D port of the app's figure renderer. Renders every exercise mid-movement (with glow, trail and
shadow) in both themes:

    bash tools/build_pure.sh tools/FigurePreview.kt
    java -Djava.awt.headless=true -cp /tmp/repwise-pure:/opt/gradle/lib/kotlin-stdlib-2.0.21.jar:/opt/gradle/lib/kotlinx-serialization-core-jvm-1.6.2.jar FigurePreviewKt /tmp/figure-preview

Keep it in step with `animation/ExerciseFigure.kt` when the renderer changes.
