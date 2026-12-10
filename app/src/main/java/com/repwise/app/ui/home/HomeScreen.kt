package com.repwise.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Icon
import com.repwise.app.animation.ExerciseDemo
import com.repwise.app.ui.workout.ExerciseThumb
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
import androidx.compose.material.icons.rounded.PlayArrow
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
    HomeContent(s, LocalDate.now(), LocalTime.now().hour, onStartDay, onResume, onNutrition, onProgress, onArticle)
}

@Composable
fun HomeContent(
    s: HomeState, today: LocalDate, hour: Int,
    onStartDay: (Int) -> Unit, onResume: () -> Unit, onNutrition: () -> Unit, onProgress: () -> Unit, onArticle: (String) -> Unit,
) {
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = Spacing.gutter)) {
        Spacer(Modifier.height(Spacing.xl))
        Text(Fmt.day(today.toEpochDay()), style = R.type.label, color = c.textSecondary)
        Text(when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }, style = R.type.display, color = c.textPrimary)
        Spacer(Modifier.height(Spacing.l))

        val active = s.inProgress
        val next = s.nextDay
        when {
            active != null -> RCard(onClick = onResume) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent))
                    Spacer(Modifier.width(Spacing.s))
                    Text("In progress", style = R.type.label, color = c.accentInk)
                }
                Spacer(Modifier.height(Spacing.s))
                Text(active.dayName, style = R.type.displaySmall, color = c.textPrimary)
                Text("Pick up where you left off.", style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.l))
                PrimaryButton("Resume workout", onResume, icon = Icons.Rounded.PlayArrow)
            }
            next != null -> TodayCard(s, next, onStartDay)
            !s.loading -> RCard { Text("Your plan is being prepared…", style = R.type.body, color = c.textSecondary) }
        }

        Spacer(Modifier.height(Spacing.m))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            s.targets?.let { t ->
                RCard(Modifier.weight(1f).fillMaxHeight(), onClick = onNutrition) {
                    Text("Food", style = R.type.label, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                    MetricRing((s.kcal / t.calories).toFloat(), 96.dp, 9.dp, c.accent, Modifier.align(Alignment.CenterHorizontally)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(t.calories - s.kcal).toInt().coerceAtLeast(0)}", style = R.type.number, color = c.textPrimary)
                            Text("kcal left", style = R.type.caption, color = c.textSecondary)
                        }
                    }
                    Spacer(Modifier.height(Spacing.m))
                    MacroRow("Protein", s.protein, t.proteinG, c.protein)
                }
            }
            s.profile?.let { p ->
                RCard(Modifier.weight(1f).fillMaxHeight(), onClick = onProgress) {
                    Text("This week", style = R.type.label, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                    val st = s.streak
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${st?.thisWeekDone ?: s.weekDone.size}", style = R.type.numberLarge, color = c.textPrimary)
                        Text(" / ${st?.thisWeekTarget ?: p.daysPerWeek}", style = R.type.number, color = c.textTertiary)
                    }
                    Text("sessions", style = R.type.caption, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        (1..7).forEach { d ->
                            val done = d in s.weekDone
                            val planned = d in p.trainingDays
                            val isToday = today.dayOfWeek.value == d
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(14.dp).clip(CircleShape)
                                        .background(if (done) c.accent else if (planned) c.surfaceHigh else c.surfaceAlt)
                                        .then(if (isToday && !done) Modifier.border(1.5.dp, c.textPrimary, CircleShape) else Modifier),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(Fmt.weekdayShort(d).take(1), style = R.type.caption, color = if (isToday) c.textPrimary else c.textTertiary)
                            }
                        }
                    }
                    if ((st?.current ?: 0) > 0) {
                        Spacer(Modifier.height(Spacing.m))
                        Text("${st?.current} week streak", style = R.type.label, color = c.accentInk)
                    }
                }
            }
        }

        s.tip?.let { a ->
            SectionLabel("Worth knowing")
            RCard(onClick = { onArticle(a.id) }) {
                Text(a.title, style = R.type.headline, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(a.summary, style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${a.minutes} min read", style = R.type.label, color = c.textPrimary)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = c.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(Spacing.xl))
    }
}

/** The day's workout, with its first lift playing live so you see what you're about to do. */
@Composable
private fun TodayCard(s: HomeState, next: PlannedDay, onStartDay: (Int) -> Unit) {
    val c = R.colors
    val due = s.trainingToday && !s.trainedToday
    val lifts = next.exercises.filter { !it.isCardio }
    val hero = lifts.firstOrNull()?.let { ExerciseCatalog.get(it.exerciseId) }
    RCard(padding = PaddingValues(0.dp)) {
        Column(Modifier.padding(start = Spacing.l + 2.dp, end = Spacing.l + 2.dp, top = Spacing.l + 2.dp)) {
            Text(
                when { s.trainedToday -> "Done today. Next up"; due -> "Today"; else -> "Rest day. Next session" },
                style = R.type.label, color = if (due) c.accentInk else c.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(next.name, style = R.type.displaySmall, color = c.textPrimary)
            Text("${next.focus}, about ${s.minutes} min", style = R.type.body, color = c.textSecondary)
        }
        if (hero != null) {
            Spacer(Modifier.height(Spacing.m))
            ExerciseDemo(hero, compact = true, aspect = 1.75f, modifier = Modifier.padding(horizontal = Spacing.s))
        }
        Column(Modifier.padding(horizontal = Spacing.l + 2.dp, vertical = Spacing.m)) {
            lifts.take(3).forEach { pr ->
                val e = ExerciseCatalog.get(pr.exerciseId)
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    e?.let { ExerciseThumb(it, Modifier.size(36.dp), round = true) }
                    Spacer(Modifier.width(Spacing.m))
                    Text(e?.name ?: pr.exerciseId, style = R.type.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                    Text("${pr.sets} × ${pr.repLabel}", style = R.type.label, color = c.textSecondary)
                }
            }
            val more = next.exercises.size - 3
            if (more > 0) Text("and $more more", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(start = 48.dp, top = 2.dp))
            Spacer(Modifier.height(Spacing.l))
            if (due) PrimaryButton("Start workout", { onStartDay(s.nextDayIndex) }, icon = Icons.Rounded.PlayArrow)
            else SecondaryButton("Train anyway", { onStartDay(s.nextDayIndex) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow)
            if (!due) Text("Resting is part of the plan. Nothing is lost.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = Spacing.s).align(Alignment.CenterHorizontally))
        }
    }
}
