# Testing & QA

## Automated

### JVM unit tests — `app/src/test` (54 tests, all passing in the build sandbox)
| Suite | Covers |
|---|---|
| `ProgramGeneratorTest` | split per day count; every major muscle ≥2×/week from 3 days; weekly volume near target; every plan fits 20–90 min for 1–6 days; determinism; equipment, dislikes and limitations respected; bodyweight-only plan; beginners avoid high-skill lifts; strength goal uses 3–6-rep main lifts; cardio placed last; rationale; no duplicates per day |
| `TimeAdapterTest` | no change when time is ample; 30 min keeps all priority-1 lifts; 20 min never drops below 2 sets or safe rest and keeps a warm-up; low priority removed first; monotonic shrinking |
| `ProgressionEngineTest` | calibration; load increase only when every set hits the top at target effort; add reps otherwise; hold after form flag / incomplete session / low readiness; failure-level effort holds; 10% reset after two stalled sessions; bodyweight progression; Epley; re-entry after 10/21+ days; planned deload; low readiness; reactive deload suggestion |
| `NutritionAndProgressTest` | Mifflin–St Jeor maths; macros sum to calories for every goal; deficit cap and calorie floor; manual override floor; protein by goal and BMI reference weight; modest surplus; weight-trend smoothing and weekly rate; adaptive suggestion needs 14 days; food energy consistency; Indian composites labelled as estimates; combos & search; streak rules (rest days, in-progress week, missed week, paused week); PR detection; input validation |
| `ExerciseCatalogTest` | unique ids; complete instructional content; valid alternatives; joint limits on every keyframe; feet stay on the floor; continuous interpolation; home options for every pattern; article references |

Run in Android Studio / Gradle: `./gradlew testDebugUnitTest`.
Run without the Android SDK: `tools/test_pure.sh` (uses the Kotlin compiler bundled with Gradle).

### Instrumented tests — `app/src/androidTest`
| Suite | Covers |
|---|---|
| `DatabaseTest` | programme JSON round-trip; single active programme; history only from completed sessions; cascade delete; in-progress observation; water undo; one weight per day; backup validation; backup restore replaces data |
| `WorkoutFlowTest` | generate → start → log → finish → next session suggests more weight; 20-minute session keeps main lifts; accidental finish → reopen; starting twice resumes; substitution keeps prescription; programme change keeps history |
| `UiNavigationTest` | full onboarding to Today; bottom navigation across all tabs; age validation message |

Run: `./gradlew connectedDebugAndroidTest` on a fresh install.

## Edge cases → where they're handled
| Scenario | Handling | Test |
|---|---|---|
| Misses several workouts | Rotation, not weekdays; >10 days off → −10% load, −1 set (>21 → −20%) | `missedSeveralWorkoutsTriggersReentry` |
| Changes training days | Profile save regenerates programme; reminders rescheduled | `programChangeKeepsHistory` |
| Changes goal | Same as above; nutrition targets recalculated live | generator tests |
| Only 20 minutes | `TimeAdapter` | `twentyMinutesStillSafe` |
| Machine unavailable | Substitute sheet (same pattern → same muscles) | `substituteKeepsPrescriptionAndRecordsOriginal` |
| No internet | App has no network dependency at all | by design (no INTERNET permission) |
| Body weight changes | Logging weight updates the profile → targets follow | `BodyViewModel.logWeight` |
| Incomplete sets | Session marked incomplete → no load increase | `neverIncreasesAfterFormFlagIncompleteOrLowReadiness` |
| Accidentally ends workout | Confirmation dialog + "Reopen workout" on summary | `accidentalFinishCanBeReopened` |
| Restores data | Validated, versioned, single transaction | `backupRestoreReplacesData`, `backupValidationRejectsInconsistentData` |
| App killed mid-workout | Every set is written immediately; session resumes from Today | in-progress flow |

## Manual device checklist (before release)
- [ ] Small phone (5.4", 360 dp wide), large phone, foldable inner screen, landscape on a tablet.
- [ ] Font size at largest and display size at largest: no clipped buttons in the live workout.
- [ ] Dark and light theme on every screen.
- [ ] TalkBack: onboarding, set logging, rest timer announce sensibly.
- [ ] "Remove animations" on: demos show static start/end frames.
- [ ] Gesture and 3-button navigation: bottom bar and sheets not obscured.
- [ ] Rest timer alert with app backgrounded and screen off (battery saver on/off).
- [ ] Notifications denied → reminders toggles still work, nothing crashes.
- [ ] Process death during workout (Developer options → "Don't keep activities").
- [ ] Mid-range device (e.g. 4 GB RAM): demo animation stays smooth, no jank on Progress.
- [ ] Export → delete all → import restores everything except photos.
