package com.repwise.app.ui.progress

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.BodyWeightEntity
import com.repwise.app.data.db.MeasurementEntity
import com.repwise.app.data.db.MeasurementType
import com.repwise.app.data.db.PhotoEntity
import com.repwise.app.data.db.SessionEntity
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.BodyRepository
import com.repwise.app.data.repo.NutritionRepository
import com.repwise.app.data.repo.ProgramRepository
import com.repwise.app.data.repo.WorkoutRepository
import com.repwise.app.domain.engine.OneRepMax
import com.repwise.app.domain.engine.Prescriber
import com.repwise.app.domain.model.Muscle
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.model.Validation
import com.repwise.app.domain.nutrition.WeightTrend
import com.repwise.app.domain.progress.Milestones
import com.repwise.app.domain.progress.StreakCalculator
import com.repwise.app.ui.common.ChipGroup
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.NumberField
import com.repwise.app.ui.common.today
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

data class ExerciseProgress(val id: String, val name: String, val bestE1rm: Double, val first: Double, val sessions: Int)

data class ProgressState(
    val profile: UserProfile? = null,
    val sessions: List<SessionEntity> = emptyList(),
    val workoutDays: Set<LocalDate> = emptySet(),
    val weekCounts: List<Int> = emptyList(),
    val weekVolumes: List<Double> = emptyList(),
    val weekLabels: List<String> = emptyList(),
    val monthCount: Int = 0,
    val streak: StreakCalculator.Streaks? = null,
    val thisWeekPaused: Boolean = false,
    val muscleSetsThisWeek: Map<Muscle, Double> = emptyMap(),
    val weeklyTarget: Pair<Int, Int>? = null,
    val lifts: List<ExerciseProgress> = emptyList(),
    val weights: List<BodyWeightEntity> = emptyList(),
    val milestones: List<Milestones.Milestone> = emptyList(),
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    store: SettingsStore, workouts: WorkoutRepository, private val body: BodyRepository, nutrition: NutritionRepository, programs: ProgramRepository,
) : ViewModel() {
    private val zone = ZoneId.systemDefault()
    private fun date(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    val state: StateFlow<ProgressState> = combine(
        store.profile, workouts.completedSessions, workouts.allCompletedSets,
        combine(body.weights, body.pauses, nutrition.loggedDays) { w, p, n -> Triple(w, p, n) },
        programs.active,
    ) { profile, sessions, sets, (weights, pauses, loggedDays), program ->
        val now = LocalDate.now()
        val weekStart = StreakCalculator.weekStart(now)
        val dates = sessions.map { date(it.startedAt) }
        val weeks = (7 downTo 0).map { weekStart.minusWeeks(it.toLong()) }
        val setWeek = { ms: Long -> StreakCalculator.weekStart(date(ms)) }
        val pausedWeeks = pauses.map { LocalDate.ofEpochDay(it.weekStartEpochDay) }.toSet()
        val streak = profile?.let { StreakCalculator.compute(dates, it.daysPerWeek, pausedWeeks, now) }
        val working = sets.filter { !it.isWarmup }
        val muscle = mutableMapOf<Muscle, Double>()
        working.filter { setWeek(it.startedAt) == weekStart }.forEach { s ->
            ExerciseCatalog.get(s.exerciseId)?.let { e ->
                e.primary.forEach { muscle[it] = (muscle[it] ?: 0.0) + 1.0 }
                e.secondary.forEach { muscle[it] = (muscle[it] ?: 0.0) + 0.5 }
            }
        }
        val lifts = working.filter { it.weightKg > 0 }.groupBy { it.exerciseId }.mapNotNull { (id, rows) ->
            val e = ExerciseCatalog.get(id) ?: return@mapNotNull null
            val bySession = rows.groupBy { it.sessionId }.values.sortedBy { it.first().startedAt }
            val first = bySession.first().maxOf { OneRepMax.epley(it.weightKg, it.reps) }
            ExerciseProgress(id, e.name, rows.maxOf { OneRepMax.epley(it.weightKg, it.reps) }, first, bySession.size)
        }.sortedByDescending { it.sessions }.take(8)
        var prCount = 0
        working.groupBy { it.exerciseId }.values.forEach { rows ->
            var best = 0.0
            rows.groupBy { it.sessionId }.values.sortedBy { it.first().startedAt }.forEachIndexed { i, sess ->
                val b = sess.maxOf { OneRepMax.epley(it.weightKg, it.reps) }
                if (i > 0 && b > best + 0.01) prCount++
                best = maxOf(best, b)
            }
        }
        ProgressState(
            profile = profile, sessions = sessions, workoutDays = dates.toSet(),
            weekCounts = weeks.map { w -> dates.count { StreakCalculator.weekStart(it) == w } },
            weekVolumes = weeks.map { w -> working.filter { setWeek(it.startedAt) == w }.sumOf { it.weightKg * it.reps } },
            weekLabels = weeks.map { "${it.dayOfMonth}/${it.monthValue}" },
            monthCount = dates.count { YearMonth.from(it) == YearMonth.from(now) },
            streak = streak, thisWeekPaused = weekStart in pausedWeeks,
            muscleSetsThisWeek = muscle, weeklyTarget = profile?.let { Prescriber.weeklyTarget(it) }, lifts = lifts, weights = weights,
            milestones = Milestones.earned(sessions.size, streak?.longest ?: 0, prCount, loggedDays.size),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProgressState())

    fun togglePause() = viewModelScope.launch {
        body.setPaused(StreakCalculator.weekStart(LocalDate.now()).toEpochDay(), !state.value.thisWeekPaused)
    }
}

@Composable
fun ProgressScreen(onBody: () -> Unit, onHistory: () -> Unit, onSession: (Long) -> Unit, vm: ProgressViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    ProgressContent(s, LocalDate.now(), onBody, onHistory, onSession, onTogglePause = { vm.togglePause() })
}

@Composable
fun ProgressContent(s: ProgressState, today: LocalDate, onBody: () -> Unit, onHistory: () -> Unit, onSession: (Long) -> Unit, onTogglePause: () -> Unit) {
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Progress")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            if (s.sessions.isEmpty()) {
                RCard { EmptyState("Your first session starts the story", "Consistency, records and trends show up here after you train.") }
                Spacer(Modifier.height(Spacing.m))
            }
            s.streak?.let { st ->
                RCard {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${st.current}", style = R.type.hero, color = if (st.current > 0) c.accentInk else c.textPrimary)
                        Spacer(Modifier.width(Spacing.s))
                        Column(Modifier.padding(bottom = 10.dp)) {
                            Text(if (st.current == 1) "week" else "weeks", style = R.type.title, color = c.textPrimary)
                            Text("in a row on plan", style = R.type.caption, color = c.textSecondary)
                        }
                    }
                    Spacer(Modifier.height(Spacing.l))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBlock("${st.longest}", "best streak")
                        StatBlock("${st.thisWeekDone}/${st.thisWeekTarget}", "this week")
                        StatBlock("${s.monthCount}", "this month")
                        StatBlock("${s.sessions.size}", "all time")
                    }
                    Spacer(Modifier.height(Spacing.m))
                    Text("A week counts when you finish its planned sessions. Rest days never break it.", style = R.type.caption, color = c.textTertiary)
                    Row(Modifier.fillMaxWidth().padding(top = Spacing.s).pressable(scale = 0.98f, onClick = onTogglePause).padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (s.thisWeekPaused) "This week is paused." else "Ill or travelling? Pause this week.", style = R.type.caption, color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text(if (s.thisWeekPaused) "Resume" else "Pause", style = R.type.label, color = c.textPrimary)
                    }
                }
            }
            SectionLabel("This month")
            RCard { MonthCalendar(s.workoutDays, s.profile?.trainingDays ?: emptySet(), today) }

            if (s.weekCounts.isNotEmpty()) {
                SectionLabel("Sessions per week")
                RCard {
                    WeekBars(s.weekCounts.map { it.toFloat() }, s.weekLabels.mapIndexed { i, l -> if (i % 2 == 1) l else "" }, c.accent,
                        target = s.profile?.daysPerWeek?.toFloat(), description = "Sessions per week for the last 8 weeks: ${s.weekCounts.joinToString()}")
                }
                SectionLabel("Volume lifted")
                RCard {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("%,d".format((s.weekVolumes.lastOrNull() ?: 0.0).toInt()), style = R.type.numberLarge, color = c.textPrimary)
                        Text(" kg this week", style = R.type.label, color = c.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Spacer(Modifier.height(Spacing.m))
                    WeekBars(s.weekVolumes.map { it.toFloat() }, s.weekLabels.mapIndexed { i, l -> if (i % 2 == 1) l else "" }, c.textPrimary,
                        description = "Weekly volume for the last 8 weeks")
                }
            }

            s.weeklyTarget?.let { (min, max) ->
                SectionLabel("Sets per muscle this week")
                RCard {
                    Muscle.TRACKED.filter { it != Muscle.ABS }.forEach { m ->
                        val v = s.muscleSetsThisWeek[m] ?: 0.0
                        Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(m.label, style = R.type.caption, color = c.textSecondary, modifier = Modifier.width(92.dp))
                            LinearMeter((v / max).toFloat(), if (v >= min) c.positive else c.accent, Modifier.weight(1f))
                            Text(Fmt.kg(v), style = R.type.label, color = c.textPrimary, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(36.dp))
                        }
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Text("Target $min–$max sets. Secondary muscles count as half.", style = R.type.caption, color = c.textTertiary)
                }
            }

            if (s.lifts.isNotEmpty()) {
                SectionLabel("Strength, estimated 1-rep max")
                RowGroup {
                    s.lifts.forEachIndexed { i, l ->
                        if (i > 0) Divider()
                        val change = l.bestE1rm - l.first
                        Row(Modifier.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                            ExerciseCatalog.get(l.id)?.let { com.repwise.app.ui.workout.ExerciseThumb(it, Modifier.size(40.dp), round = true); Spacer(Modifier.width(Spacing.m)) }
                            Column(Modifier.weight(1f)) {
                                Text(l.name, style = R.type.bodyStrong, color = c.textPrimary)
                                Text("${l.sessions} sessions", style = R.type.caption, color = c.textTertiary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${Fmt.kg(Math.round(l.bestE1rm * 2) / 2.0)} kg", style = R.type.number, color = c.textPrimary)
                                if (change > 0.4) Text("+${Fmt.kg(Math.round(change * 2) / 2.0)} kg", style = R.type.label, color = c.positive)
                            }
                        }
                    }
                }
            }

            SectionLabel("Body")
            RCard(onClick = onBody) {
                val pts = s.weights.map { WeightTrend.Point(LocalDate.ofEpochDay(it.epochDay), it.kg) }
                val trend = WeightTrend.smooth(pts)
                if (pts.size >= 2) {
                    val rate = WeightTrend.weeklyRate(pts)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(Fmt.kg(Math.round(trend.last().kg * 10) / 10.0), style = R.type.numberLarge, color = c.textPrimary)
                        Text(" kg trend" + (rate?.let { ", ${if (it >= 0) "+" else ""}${"%.2f".format(it)} kg a week" } ?: ""), style = R.type.label, color = c.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Spacer(Modifier.height(Spacing.m))
                    TrendChart(pts.map { it.date.toEpochDay() to it.kg }, trend.map { it.date.toEpochDay() to it.kg }, c.accent, description = "Body weight trend")
                    Text("The line smooths out daily water and food swings.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = Spacing.s))
                } else {
                    Text("Log your weight a few times a week to see your trend.", style = R.type.body, color = c.textSecondary)
                }
                Spacer(Modifier.height(Spacing.m))
                Text("Weight, measurements and photos", style = R.type.label, color = c.textPrimary)
            }

            if (s.milestones.isNotEmpty()) {
                SectionLabel("Milestones")
                RowGroup {
                    s.milestones.forEachIndexed { i, m ->
                        if (i > 0) Divider()
                        Row(Modifier.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(c.accentSoft), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.EmojiEvents, null, tint = c.accentInk, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(Spacing.m))
                            Column { Text(m.title, style = R.type.bodyStrong, color = c.textPrimary); Text(m.detail, style = R.type.caption, color = c.textSecondary) }
                        }
                    }
                }
            }
            SectionLabel("History")
            RowGroup {
                ListRow("All workouts", subtitle = "${s.sessions.size} completed", onClick = onHistory)
                s.sessions.take(3).forEach { ses -> Divider(); ListRow(ses.dayName, subtitle = Fmt.dayOfMillis(ses.startedAt), onClick = { onSession(ses.id) }) }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun MonthCalendar(days: Set<LocalDate>, planned: Set<Int>, today: LocalDate) {
    val c = R.colors
    val month = YearMonth.from(today)
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value - 1
    Column {
        Text("${month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${month.year}", style = R.type.headline, color = c.textPrimary)
        Spacer(Modifier.height(Spacing.m))
        Row { (1..7).forEach { Text(Fmt.weekdayShort(it).take(1), style = R.type.caption, color = c.textTertiary, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        val cells = offset + month.lengthOfMonth()
        (0 until (cells + 6) / 7).forEach { row ->
            Row(Modifier.padding(vertical = 2.dp)) {
                (0 until 7).forEach { col ->
                    val dayNum = row * 7 + col - offset + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..month.lengthOfMonth()) {
                            val d = month.atDay(dayNum)
                            val done = d in days
                            val isToday = d == today
                            Box(
                                Modifier.fillMaxSize().clip(CircleShape)
                                    .background(if (done) c.accent else androidx.compose.ui.graphics.Color.Transparent)
                                    .then(if (isToday && !done) Modifier.border(1.5.dp, c.textPrimary, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$dayNum", style = R.type.label,
                                    color = when { done -> c.onAccent; isToday -> c.textPrimary; d.dayOfWeek.value in planned && d.isAfter(today) -> c.textPrimary; else -> c.textTertiary },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@HiltViewModel
class HistoryViewModel @Inject constructor(workouts: WorkoutRepository) : ViewModel() {
    val sessions = workouts.completedSessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun HistoryScreen(onBack: () -> Unit, onSession: (Long) -> Unit, vm: HistoryViewModel = hiltViewModel()) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(R.colors.bg)) {
        ScreenHeader("Workout history", onBack = onBack)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
            if (sessions.isEmpty()) item { EmptyState("No workouts yet", "Completed sessions appear here.") }
            items(sessions, key = { it.id }) { s ->
                ListRow(s.dayName, subtitle = Fmt.dayOfMillis(s.startedAt) + (s.endedAt?.let { " · ${((it - s.startedAt - s.pausedTotalMs) / 60000)} min" } ?: ""), onClick = { onSession(s.id) })
                Divider()
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Body: weight, measurements, photos
// ---------------------------------------------------------------------------------------------

@HiltViewModel
class BodyViewModel @Inject constructor(private val body: BodyRepository, private val store: SettingsStore) : ViewModel() {
    val weights = body.weights.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val measurements = body.measurements.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val photos = body.photos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val photoDir: File get() = body.photoDir

    fun logWeight(kg: Double) = viewModelScope.launch {
        if (!Validation.isValidWeight(kg)) return@launch
        body.logWeight(today(), kg)
        // Keep the profile's weight current so nutrition targets follow body-weight changes.
        store.currentProfile()?.let { store.saveProfile(it.copy(weightKg = kg)) }
    }
    fun deleteWeight(id: Long) = viewModelScope.launch { body.deleteWeight(id) }
    fun addMeasurement(type: MeasurementType, cm: Double) = viewModelScope.launch { if (Validation.isValidMeasurement(cm)) body.addMeasurement(today(), type.name, cm) }
    fun deleteMeasurement(id: Long) = viewModelScope.launch { body.deleteMeasurement(id) }
    fun addPhoto(uri: android.net.Uri) = viewModelScope.launch { body.addPhoto(uri, today()) }
    fun deletePhoto(p: PhotoEntity) = viewModelScope.launch { body.deletePhoto(p) }
}

@Composable
fun BodyScreen(onBack: () -> Unit, vm: BodyViewModel = hiltViewModel()) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val photos by vm.photos.collectAsStateWithLifecycle()
    val c = R.colors
    var weightText by remember { mutableStateOf("") }
    var mType by remember { mutableStateOf(MeasurementType.WAIST) }
    var mText by remember { mutableStateOf("") }
    var viewing by remember { mutableStateOf<PhotoEntity?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::addPhoto) }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Body", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            SectionLabel("Weight")
            RCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberField("Today's weight", weightText, { weightText = it }, Modifier.weight(1f), suffix = "kg")
                    Spacer(Modifier.size(Spacing.s))
                    SecondaryButton("Save", {
                        Validation.parseDecimal(weightText)?.let { vm.logWeight(it); weightText = "" }
                    }, enabled = Validation.isValidWeight(Validation.parseDecimal(weightText)))
                }
                Text("Weigh in the morning after the bathroom, before eating. One entry per day; saving again replaces today's.", style = R.type.caption, color = c.textTertiary)
                val pts = weights.map { WeightTrend.Point(LocalDate.ofEpochDay(it.epochDay), it.kg) }
                if (pts.size >= 2) {
                    Spacer(Modifier.height(Spacing.m))
                    TrendChart(pts.map { it.date.toEpochDay() to it.kg }, WeightTrend.smooth(pts).map { it.date.toEpochDay() to it.kg }, c.accent, description = "Weight trend chart")
                }
                weights.takeLast(6).reversed().forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Fmt.day(w.epochDay), style = R.type.body, color = c.textSecondary, modifier = Modifier.weight(1f))
                        Text("${Fmt.kg(w.kg)} kg", style = R.type.bodyStrong, color = c.textPrimary)
                        GhostButton("Delete", { vm.deleteWeight(w.id) }, color = c.textTertiary)
                    }
                }
            }
            SectionLabel("Measurements")
            RCard {
                ChipGroup(MeasurementType.entries, { it == mType }, { it.label }, { mType = it })
                Spacer(Modifier.height(Spacing.s))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberField(mType.label, mText, { mText = it }, Modifier.weight(1f), suffix = "cm")
                    Spacer(Modifier.size(Spacing.s))
                    SecondaryButton("Add", { Validation.parseDecimal(mText)?.let { vm.addMeasurement(mType, it); mText = "" } }, enabled = Validation.isValidMeasurement(Validation.parseDecimal(mText)))
                }
                MeasurementType.entries.forEach { t ->
                    val list = measurements.filter { it.type == t.name }
                    if (list.isNotEmpty()) {
                        val latest = list.first()
                        val oldest = list.last()
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(t.label, style = R.type.body, color = c.textSecondary, modifier = Modifier.weight(1f))
                            Text("${Fmt.kg(latest.cm)} cm", style = R.type.bodyStrong, color = c.textPrimary)
                            if (list.size > 1) Text("  (${if (latest.cm - oldest.cm >= 0) "+" else ""}${Fmt.kg(Math.round((latest.cm - oldest.cm) * 10) / 10.0)})", style = R.type.caption, color = c.textTertiary)
                        }
                    }
                }
            }
            SectionLabel("Progress photos (optional)")
            RCard {
                Text("Photos stay in Repwise's private storage on this phone and are never shared or backed up automatically.", style = R.type.caption, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
                SecondaryButton("Add photo", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, icon = Icons.Outlined.PhotoCamera)
                Spacer(Modifier.height(Spacing.m))
                photos.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.padding(bottom = Spacing.s)) {
                        row.forEach { p -> PhotoThumb(File(vm.photoDir, p.fileName), Modifier.weight(1f).clickable { viewing = p }) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
    viewing?.let { p ->
        AlertDialog(
            onDismissRequest = { viewing = null },
            title = { Text(Fmt.day(p.epochDay)) },
            text = { PhotoThumb(File(vm.photoDir, p.fileName), Modifier.fillMaxWidth(), large = true) },
            confirmButton = { TextButton(onClick = { viewing = null }) { Text("Close") } },
            dismissButton = { TextButton(onClick = { vm.deletePhoto(p); viewing = null }) { Text("Delete", color = R.colors.critical) } },
        )
    }
}

@Composable
private fun PhotoThumb(file: File, modifier: Modifier = Modifier, large: Boolean = false) {
    val bmp by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, bounds)
                val target = if (large) 1200 else 360
                var sample = 1
                while (bounds.outWidth / sample > target * 2) sample *= 2
                BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.aspectRatio(0.75f).clip(RoundedCornerShape(8.dp)).background(R.colors.surfaceAlt)) {
        bmp?.let { Image(it, contentDescription = "Progress photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}
