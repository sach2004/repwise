package com.repwise.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.learn.Article
import com.repwise.app.content.learn.Articles
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.SessionEntity
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.ActiveProgram
import com.repwise.app.data.repo.BodyRepository
import com.repwise.app.data.repo.NutritionRepository
import com.repwise.app.data.repo.ProgramRepository
import com.repwise.app.data.repo.WorkoutRepository
import com.repwise.app.domain.engine.DurationEstimator
import com.repwise.app.domain.model.PlannedDay
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.nutrition.NutritionCalculator
import com.repwise.app.domain.nutrition.NutritionTargets
import com.repwise.app.domain.progress.StreakCalculator
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.today
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

data class HomeState(
    val loading: Boolean = true,
    val profile: UserProfile? = null,
    val nextDay: PlannedDay? = null,
    val nextDayIndex: Int = 0,
    val minutes: Int = 0,
    val inProgress: SessionEntity? = null,
    val trainingToday: Boolean = false,
    val trainedToday: Boolean = false,
    val targets: NutritionTargets? = null,
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val water: Int = 0,
    val weekDone: Set<Int> = emptySet(),
    val streak: StreakCalculator.Streaks? = null,
    val tip: Article? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    store: SettingsStore, programs: ProgramRepository, workouts: WorkoutRepository, nutrition: NutritionRepository, body: BodyRepository,
) : ViewModel() {
    private val day = today()
    private val programWithNext: Flow<Pair<ActiveProgram?, Int>> = programs.active.flatMapLatest { p ->
        if (p == null) flowOf<Pair<ActiveProgram?, Int>>(null to 0)
        else programs.observeCompletedInProgram(p).map { done -> Pair<ActiveProgram?, Int>(p, done % p.program.days.size.coerceAtLeast(1)) }
    }
    private val food = combine(nutrition.day(day), nutrition.water(day)) { logs, water -> Triple(logs.sumOf { it.kcal }, logs.sumOf { it.protein }, water) }

    val state = combine(
        store.profile, programWithNext, workouts.inProgress, workouts.completedSessions,
        combine(food, store.overrides, body.pauses) { f, o, pauses -> Triple(f, o, pauses) },
    ) { profile, (prog, nextIdx), active, sessions, (f, overrides, pauses) ->
        val zone = ZoneId.systemDefault()
        val dates = sessions.map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
        val now = LocalDate.now()
        val weekStart = StreakCalculator.weekStart(now)
        val program = prog?.program
        val next = program?.days?.getOrNull(nextIdx)
        HomeState(
            loading = false, profile = profile, nextDay = next, nextDayIndex = nextIdx,
            minutes = next?.let { DurationEstimator.minutes(it.exercises) } ?: 0,
            inProgress = active,
            trainingToday = profile?.trainingDays?.contains(now.dayOfWeek.value) == true,
            trainedToday = dates.any { it == now },
            targets = profile?.let { NutritionCalculator.targets(it, overrides, trainingDay = it.trainingDays.contains(now.dayOfWeek.value)) },
            kcal = f.first, protein = f.second, water = f.third,
            weekDone = dates.filter { !it.isBefore(weekStart) }.map { it.dayOfWeek.value }.toSet(),
            streak = profile?.let { StreakCalculator.compute(dates, it.daysPerWeek, pauses.map { p -> LocalDate.ofEpochDay(p.weekStartEpochDay) }.toSet(), now) },
            tip = Articles.all[(now.toEpochDay() % Articles.all.size).toInt()],
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeState())
}

@Composable
fun HomeScreen(
    onStartDay: (Int) -> Unit, onResume: () -> Unit, onNutrition: () -> Unit, onProgress: () -> Unit, onArticle: (String) -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = Spacing.gutter)) {
        Spacer(Modifier.height(Spacing.l))
        val hour = LocalTime.now().hour
        Text(LocalDate.now().let { Fmt.day(it.toEpochDay()) }.uppercase(), style = R.type.overline, color = c.textTertiary)
        Text(when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }, style = R.type.title, color = c.textPrimary)

        // ---- Primary action: today's workout ----
        Spacer(Modifier.height(Spacing.l))
        val active = s.inProgress
        val next = s.nextDay
        when {
            active != null -> RCard(onClick = onResume) {
                Text("IN PROGRESS", style = R.type.overline, color = c.accent)
                Spacer(Modifier.height(Spacing.xs))
                Text(active.dayName, style = R.type.title, color = c.textPrimary)
                Text("Pick up where you left off.", style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.l))
                PrimaryButton("Resume workout", onResume, icon = Icons.Outlined.PlayArrow)
            }
            next != null -> RCard {
                Text(
                    when { s.trainedToday -> "DONE FOR TODAY · NEXT UP"; s.trainingToday -> "TODAY'S WORKOUT"; else -> "REST DAY · NEXT SESSION" },
                    style = R.type.overline, color = if (s.trainingToday && !s.trainedToday) c.accent else c.textTertiary,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(next.name, style = R.type.title, color = c.textPrimary)
                Text("${next.focus} · ~${s.minutes} min", style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
                next.exercises.filter { !it.isCardio }.take(4).forEach { pr ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text(ExerciseCatalog.get(pr.exerciseId)?.name ?: pr.exerciseId, style = R.type.body, color = c.textPrimary, modifier = Modifier.weight(1f))
                        Text("${pr.sets} × ${pr.repLabel}", style = R.type.body, color = c.textSecondary)
                    }
                }
                val more = next.exercises.size - 4
                if (more > 0) Text("+ $more more", style = R.type.caption, color = c.textTertiary)
                Spacer(Modifier.height(Spacing.l))
                PrimaryButton(if (s.trainingToday && !s.trainedToday) "Start workout" else "Train anyway", { onStartDay(s.nextDayIndex) }, icon = Icons.Outlined.PlayArrow)
                if (!s.trainingToday || s.trainedToday) {
                    Spacer(Modifier.height(Spacing.s))
                    Text("Rest is when you adapt. Your programme waits — nothing is lost by resting.", style = R.type.caption, color = c.textTertiary)
                }
            }
            !s.loading -> RCard { Text("Your plan is being prepared…", style = R.type.body, color = c.textSecondary) }
        }

        // ---- Nutrition snapshot ----
        s.targets?.let { t ->
            SectionLabel("Today's nutrition")
            RCard(onClick = onNutrition) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MetricRing((s.kcal / t.calories).toFloat(), 92.dp, 9.dp, c.accent) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(t.calories - s.kcal).toInt().coerceAtLeast(0)}", style = R.type.number, color = c.textPrimary)
                            Text("kcal left", style = R.type.caption, color = c.textSecondary)
                        }
                    }
                    Spacer(Modifier.padding(start = Spacing.l))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        MacroRow("Protein", s.protein, t.proteinG, c.protein)
                        MacroRow("Water", s.water.toDouble(), t.waterMl, c.fibre, unit = "ml")
                    }
                }
            }
        }

        // ---- Week & consistency ----
        s.profile?.let { p ->
            SectionLabel("This week")
            RCard(onClick = onProgress) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (1..7).forEach { d ->
                        val done = d in s.weekDone
                        val planned = d in p.trainingDays
                        val isToday = LocalDate.now().dayOfWeek.value == d
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(Fmt.weekdayShort(d).take(1), style = R.type.caption, color = if (isToday) c.textPrimary else c.textTertiary)
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier.size(28.dp).clip(CircleShape)
                                    .background(if (done) c.accent else c.surface)
                                    .border(1.5.dp, when { done -> c.accent; planned -> c.textTertiary; else -> c.line }, CircleShape),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.l))
                s.streak?.let { st ->
                    Row {
                        StatBlock("${st.thisWeekDone}/${st.thisWeekTarget}", "sessions this week", Modifier.weight(1f))
                        StatBlock("${st.current} wk", "consistency streak", Modifier.weight(1f), accent = st.current > 0)
                    }
                }
            }
        }

        s.tip?.let { a ->
            SectionLabel("Learn")
            RCard(onClick = { onArticle(a.id) }) {
                Text(a.title, style = R.type.headline, color = c.textPrimary)
                Text(a.summary, style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.s))
                Text("${a.minutes} min read", style = R.type.caption, color = c.textTertiary, textAlign = TextAlign.Start)
            }
        }
        Spacer(Modifier.height(Spacing.xl))
    }
}
