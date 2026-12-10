package com.repwise.app.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.repwise.app.animation.FigureCanvas
import com.repwise.app.animation.rememberPalette
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.learn.Articles
import com.repwise.app.core.designsystem.R
import com.repwise.app.core.designsystem.RepwiseTheme
import com.repwise.app.data.db.BodyWeightEntity
import com.repwise.app.data.db.FoodLogEntity
import com.repwise.app.data.db.SessionEntity
import com.repwise.app.data.db.SessionExerciseEntity
import com.repwise.app.data.db.SessionStatus
import com.repwise.app.data.db.SetLogEntity
import com.repwise.app.data.repo.ActiveProgram
import com.repwise.app.data.repo.WorkoutSummary
import com.repwise.app.domain.engine.DurationEstimator
import com.repwise.app.domain.engine.ProgramGenerator
import com.repwise.app.domain.engine.SetResult
import com.repwise.app.domain.model.Experience
import com.repwise.app.domain.model.Goal
import com.repwise.app.domain.model.Muscle
import com.repwise.app.domain.model.Sex
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.nutrition.NutritionCalculator
import com.repwise.app.domain.progress.Milestones
import com.repwise.app.domain.progress.Records
import com.repwise.app.domain.progress.StreakCalculator
import com.repwise.app.ui.common.today
import com.repwise.app.ui.home.HomeContent
import com.repwise.app.ui.home.HomeState
import com.repwise.app.ui.nutrition.NutritionContent
import com.repwise.app.ui.nutrition.NutritionState
import com.repwise.app.ui.onboarding.PlanRevealContent
import com.repwise.app.ui.onboarding.Welcome
import com.repwise.app.ui.progress.ExerciseProgress
import com.repwise.app.ui.progress.ProgressContent
import com.repwise.app.ui.progress.ProgressState
import com.repwise.app.ui.workout.ActiveState
import com.repwise.app.ui.workout.ActiveWorkoutContent
import com.repwise.app.ui.workout.ExerciseDetailContent
import com.repwise.app.ui.workout.ExerciseLibraryContent
import com.repwise.app.ui.workout.ExerciseStats
import com.repwise.app.ui.workout.ExerciseUi
import com.repwise.app.ui.workout.SetEditor
import com.repwise.app.ui.workout.TrainContent
import com.repwise.app.ui.workout.TrainState
import com.repwise.app.ui.workout.WorkoutActions
import com.repwise.app.ui.workout.WorkoutSummaryContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Renders every main screen with realistic data so the design can be reviewed from CI artefacts.
 * Not a regression gate: images are recorded, never compared. Run with `gradle testDebugUnitTest -Pscreenshots`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h880dp-xxhdpi", application = android.app.Application::class)
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun shot(name: String, dark: Boolean = true, advanceMs: Long = 1400, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            RepwiseTheme(dark = dark) { Box(Modifier.fillMaxSize().background(R.colors.bg)) { content() } }
        }
        compose.mainClock.advanceTimeBy(advanceMs)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    // ---- Sample data ------------------------------------------------------------------------

    private val profile = UserProfile(
        age = 27, sex = Sex.MALE, heightCm = 178.0, weightKg = 76.0, experience = Experience.INTERMEDIATE,
        primaryGoal = Goal.HYPERTROPHY, daysPerWeek = 4, trainingDays = setOf(1, 2, 4, 5), sessionMinutes = 60, onboardingComplete = true,
    )
    private val program = ProgramGenerator().generate(profile, 7L)
    private val active = ActiveProgram(1, 0, program)
    private val targets = NutritionCalculator.targets(profile)
    private val today = LocalDate.of(2026, 12, 10)

    private fun homeState() = HomeState(
        loading = false, profile = profile, nextDay = program.days[0], nextDayIndex = 0,
        minutes = DurationEstimator.minutes(program.days[0].exercises), trainingToday = true,
        targets = targets, kcal = 1240.0, protein = 82.0, water = 1250, weekDone = setOf(1, 2),
        streak = StreakCalculator.Streaks(3, 5, 2, 4), tip = Articles.all.first(),
    )

    private fun workoutState(rest: Boolean): ActiveState {
        val now = System.currentTimeMillis()
        val day = program.days[0]
        val rows = day.exercises.mapIndexed { i, p ->
            SessionExerciseEntity(
                id = i + 1L, sessionId = 1, position = i, exerciseId = p.exerciseId, targetSets = p.sets, repMin = p.repMin, repMax = p.repMax,
                rirMin = p.rirMin, rirMax = p.rirMax, restSec = p.restSec, priority = p.priority, warmupSets = p.warmupSets, timed = p.timed,
                cardioMinutes = p.cardioMinutes, suggestedKg = if (i == 0) 80.0 else 30.0, suggestedReps = p.repMin,
                suggestion = if (i == 0) "You hit 8, 8, 7 at 80 kg last time. Stay at 80 kg and aim for 8 on every set." else null,
            )
        }
        val sets = listOf(
            SetLogEntity(id = 1, sessionExerciseId = 1, setIndex = 0, weightKg = 80.0, reps = 8, rir = 2, completedAt = now - 300_000),
            SetLogEntity(id = 2, sessionExerciseId = 1, setIndex = 1, weightKg = 80.0, reps = 8, rir = 1, completedAt = now - 120_000),
        )
        val exercises = rows.map { r -> ExerciseUi(r, ExerciseCatalog.get(r.exerciseId), emptyList(), sets.filter { it.sessionExerciseId == r.id }) }
        val session = SessionEntity(
            id = 1, programId = 1, dayIndex = 0, dayName = day.name, startedAt = now - 23 * 60_000, plannedMinutes = 60,
            restEndsAt = if (rest) now + 84_000 else null,
        )
        return ActiveState(
            loading = false, session = session, exercises = exercises, currentIndex = 0, editor = SetEditor(80.0, 8, 2), now = now,
            lastTime = listOf(SetResult(80.0, 8), SetResult(80.0, 8), SetResult(80.0, 7)), profile = profile,
        )
    }

    private fun foodLogs(): List<FoodLogEntity> {
        val d = today()
        fun f(meal: String, name: String, g: Double, kcal: Double, p: Double, c: Double, fat: Double, est: Boolean = false) =
            FoodLogEntity(epochDay = d, meal = meal, foodRef = name, name = name, grams = g, kcal = kcal, protein = p, carbs = c, fat = fat, fibre = 3.0, estimated = est, loggedAt = 0)
        return listOf(
            f("BREAKFAST", "Masala oats", 220.0, 310.0, 11.0, 48.0, 8.0, true),
            f("BREAKFAST", "Boiled eggs", 100.0, 155.0, 13.0, 1.1, 11.0),
            f("LUNCH", "Dal tadka", 200.0, 230.0, 12.0, 30.0, 7.0, true),
            f("LUNCH", "Jeera rice", 180.0, 290.0, 5.0, 58.0, 4.0, true),
            f("LUNCH", "Chicken curry", 180.0, 255.0, 26.0, 7.0, 14.0, true),
        )
    }

    private fun progressState(): ProgressState {
        val zone = java.time.ZoneId.systemDefault()
        val dates = listOf(1, 2, 4, 5, 8, 9, 10).map { today.withDayOfMonth(it) }
        val sessions = dates.reversed().mapIndexed { i, d ->
            SessionEntity(id = i + 1L, programId = 1, dayIndex = i % 4, dayName = program.days[i % 4].name, startedAt = d.atTime(18, 0).atZone(zone).toInstant().toEpochMilli(), endedAt = d.atTime(19, 0).atZone(zone).toInstant().toEpochMilli(), status = SessionStatus.COMPLETED, plannedMinutes = 60)
        }
        val weights = (0 until 30).map { BodyWeightEntity(id = it.toLong(), epochDay = today.minusDays(29L - it).toEpochDay(), kg = 77.4 - it * 0.04 + kotlin.math.sin(it * 1.7) * 0.35) }
        return ProgressState(
            profile = profile, sessions = sessions, workoutDays = dates.toSet(),
            weekCounts = listOf(3, 4, 4, 2, 4, 3, 4, 3), weekVolumes = listOf(9200.0, 10400.0, 11100.0, 6400.0, 11800.0, 10900.0, 12600.0, 8700.0),
            weekLabels = (7 downTo 0).map { today.minusWeeks(it.toLong()).let { d -> "${d.dayOfMonth}/${d.monthValue}" } },
            monthCount = 7, streak = StreakCalculator.Streaks(3, 5, 3, 4),
            muscleSetsThisWeek = mapOf(Muscle.CHEST to 10.0, Muscle.LATS to 8.5, Muscle.QUADS to 12.0, Muscle.HAMSTRINGS to 6.0, Muscle.GLUTES to 7.5, Muscle.SIDE_DELTS to 9.0, Muscle.BICEPS to 6.0, Muscle.TRICEPS to 7.0),
            weeklyTarget = 10 to 16,
            lifts = listOf(
                ExerciseProgress("barbell_bench_press", "Barbell Bench Press", 101.3, 92.0, 9),
                ExerciseProgress("barbell_back_squat", "Barbell Back Squat", 128.0, 115.0, 8),
                ExerciseProgress("barbell_row", "Barbell Row", 92.5, 86.0, 8),
            ),
            weights = weights, milestones = Milestones.earned(12, 5, 4, 20).take(3),
        )
    }

    // ---- Screens ----------------------------------------------------------------------------

    @Test fun home_dark() = shot("01_home_dark") { HomeContent(homeState(), today, 18, {}, {}, {}, {}, {}) }
    @Test fun home_light() = shot("02_home_light", dark = false) { HomeContent(homeState(), today, 9, {}, {}, {}, {}, {}) }
    @Test fun workout_dark() = shot("03_workout_dark") { ActiveWorkoutContent(workoutState(false), WorkoutActions(), {}, {}, {}) }
    @Test fun workout_rest_dark() = shot("04_workout_rest_dark", advanceMs = 1800) { ActiveWorkoutContent(workoutState(true), WorkoutActions(), {}, {}, {}) }
    @Test fun workout_light() = shot("05_workout_light", dark = false, advanceMs = 900) { ActiveWorkoutContent(workoutState(false), WorkoutActions(), {}, {}, {}) }
    @Test fun detail_dark() = shot("06_detail_dark", advanceMs = 2100) {
        ExerciseDetailContent("barbell_bench_press", ExerciseStats(6, 101.3, 85.0, listOf(SetResult(85.0, 6), SetResult(85.0, 6))), profile, {}, {}, {}, {})
    }
    @Test fun detail_light() = shot("07_detail_light", dark = false, advanceMs = 700) {
        ExerciseDetailContent("barbell_back_squat", null, profile, {}, {}, {}, {})
    }
    @Test fun library_dark() = shot("08_library_dark") { ExerciseLibraryContent(profile, {}, {}) }
    @Test fun train_dark() = shot("09_train_dark") { TrainContent(TrainState(profile, active, 1, 5, null), {}, {}, {}, {}, {}, { _, _ -> }, {}) }
    @Test fun nutrition_dark() = shot("10_food_dark", advanceMs = 2500) {
        NutritionContent(NutritionState(day = today(), profile = profile, targets = targets, logs = foodLogs(), water = 1250), { _, _ -> }, {}, {}, {}, {}, {}, {})
    }
    @Test fun nutrition_light() = shot("11_food_light", dark = false, advanceMs = 2500) {
        NutritionContent(NutritionState(day = today(), profile = profile, targets = targets, logs = foodLogs(), water = 1250), { _, _ -> }, {}, {}, {}, {}, {}, {})
    }
    @Test fun progress_dark() = shot("12_progress_dark", advanceMs = 2500) { ProgressContent(progressState(), today, {}, {}, {}, {}) }
    @Test fun welcome_dark() = shot("13_welcome_dark", advanceMs = 1100) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) { Welcome() }
    }
    @Test fun plan_reveal_dark() = shot("14_plan_reveal_dark", advanceMs = 3500) { PlanRevealContent(program, targets) {} }
    @Test fun summary_burst_dark() = shot("15_summary_burst_dark", advanceMs = 800) { summary() }
    @Test fun summary_dark() = shot("16_summary_dark", advanceMs = 3200) { summary() }

    @Composable private fun summary() {
        val now = System.currentTimeMillis()
        WorkoutSummaryContent(
            WorkoutSummary(
                1, program.days[0].name, 58, 18, 8420.0, 6,
                listOf("Barbell Bench Press" to Records.Pr("barbell_bench_press", Records.Kind.E1RM, 101.3, 85.0, 6)),
                listOf("Barbell Bench Press" to "Hit 8 reps on every set at 80 kg: next time try 82.5 kg."),
            ),
            SessionEntity(id = 1, programId = 1, dayIndex = 0, dayName = program.days[0].name, startedAt = now - 60 * 60_000, endedAt = now - 60_000, status = SessionStatus.COMPLETED, plannedMinutes = 60),
            canReopen = true, onDone = {}, onReopen = {}, now = now,
        )
    }

    /** Every exercise at its working position, to review the figure renderer in one image. */
    @Config(qualifiers = "w420dp-h1900dp-xxhdpi")
    @Test fun figure_gallery_dark() = shot("17_figures_dark", advanceMs = 300) { gallery() }

    @Config(qualifiers = "w420dp-h1900dp-xxhdpi")
    @Test fun figure_gallery_light() = shot("18_figures_light", dark = false, advanceMs = 300) { gallery() }

    @Composable private fun gallery() {
        val pal = rememberPalette()
        Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ExerciseCatalog.all.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { e ->
                        Column(Modifier.weight(1f)) {
                            val t = if (e.motion.cyclic) 0.3f else 0.7f
                            FigureCanvas(
                                e.motion, e.motion.poseAt(t), e.primary.toSet(), pal,
                                Modifier.fillMaxWidth().aspectRatio(1.1f).background(R.colors.stage),
                                trailFrom = t, forward = true, effort = t, stage = true, glow = true,
                            )
                            Text(e.name, style = R.type.caption, color = R.colors.textSecondary, maxLines = 1)
                        }
                    }
                    repeat(4 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}
