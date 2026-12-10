package com.repwise.app.ui.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.animation.FigureCanvas
import com.repwise.app.animation.rememberPalette
import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.core.designsystem.*
import com.repwise.app.domain.engine.AdaptationEngine
import com.repwise.app.domain.engine.DurationEstimator
import com.repwise.app.domain.model.EnergyLevel
import com.repwise.app.domain.model.PlannedDay
import com.repwise.app.domain.model.Prescription
import com.repwise.app.domain.model.SleepQuality
import com.repwise.app.domain.model.Soreness
import com.repwise.app.domain.model.Validation

@Composable
fun TrainScreen(
    onPreview: (Int) -> Unit, onResume: () -> Unit, onExercise: (String) -> Unit, onLibrary: () -> Unit, onEditSetup: () -> Unit,
    vm: TrainViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var swapFor by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var confirmShuffle by remember { mutableStateOf(false) }
    TrainContent(
        s, onPreview = onPreview, onResume = onResume, onExercise = onExercise, onLibrary = onLibrary, onEditSetup = onEditSetup,
        onSwap = { day, id -> swapFor = day to id }, onReshuffle = { confirmShuffle = true },
    )
    if (confirmShuffle) AlertDialog(
        onDismissRequest = { confirmShuffle = false },
        title = { Text("Reshuffle exercises?") },
        text = { Text("Your split, sets and reps stay the same. Some exercises will be swapped for equivalent ones. Your history is kept.") },
        confirmButton = { TextButton(onClick = { vm.reshuffle(); confirmShuffle = false }) { Text("Reshuffle") } },
        dismissButton = { TextButton(onClick = { confirmShuffle = false }) { Text("Cancel") } },
    )
    swapFor?.let { (day, id) ->
        SubstituteSheet(
            title = "Replace in your plan",
            options = remember(day, id) { vm.substitutes(id) },
            onPick = { vm.swap(day, id, it.id); swapFor = null },
            onDismiss = { swapFor = null },
        )
    }
}

@Composable
fun TrainContent(
    s: TrainState,
    onPreview: (Int) -> Unit, onResume: () -> Unit, onExercise: (String) -> Unit, onLibrary: () -> Unit, onEditSetup: () -> Unit,
    onSwap: (Int, String) -> Unit, onReshuffle: () -> Unit,
) {
    val c = R.colors
    var expanded by remember { mutableStateOf<Int?>(null) }
    val program = s.program?.program
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Train") { IconCircle(Icons.Outlined.Tune, "Training setup", onEditSetup) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            if (program == null) {
                EmptyState("No plan yet", "Finish setting up your profile to generate a programme.")
                return@Column
            }
            val cycle = program.deloadEveryWeeks
            val week = AdaptationEngine.currentWeek(AdaptationEngine.Context(null, s.completed, program.days.size, cycle)) % cycle
            RCard {
                Text(program.split.label, style = R.type.displaySmall, color = c.textPrimary)
                Spacer(Modifier.height(Spacing.s))
                Text(
                    if (week == cycle - 1) "Week ${week + 1} of $cycle. Lighter deload week." else "Week ${week + 1} of $cycle. Deload in week $cycle.",
                    style = R.type.body, color = c.textSecondary,
                )
                Spacer(Modifier.height(Spacing.m))
                Row(Modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0 until cycle).forEach { w ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(
                                when { w < week -> c.textPrimary; w == week -> c.accent; else -> c.surfaceAlt },
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.l))
                if (s.inProgress != null) PrimaryButton("Resume ${s.inProgress.dayName}", onResume, icon = Icons.Rounded.PlayArrow)
                else PrimaryButton("Start ${program.days.getOrNull(s.nextIndex)?.name ?: "workout"}", { onPreview(s.nextIndex) }, icon = Icons.Rounded.PlayArrow)
            }
            SectionLabel("Your week")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                program.days.forEach { d ->
                    DayCard(d, isNext = d.index == s.nextIndex, open = expanded == d.index,
                        onToggle = { expanded = if (expanded == d.index) null else d.index },
                        onExercise = onExercise, onSwap = { onSwap(d.index, it) }, onPreview = { onPreview(d.index) })
                }
            }
            SectionLabel("More")
            RowGroup {
                ListRow("Exercise library", subtitle = "${ExerciseCatalog.all.size} exercises with demonstrations", icon = Icons.Outlined.FitnessCenter, onClick = onLibrary)
                Divider()
                ListRow("Training setup", subtitle = "Days, session length, goal, equipment", icon = Icons.Outlined.Tune, onClick = onEditSetup)
                Divider()
                ListRow("Reshuffle exercises", subtitle = "Same structure, different picks", icon = Icons.Outlined.Refresh, onClick = onReshuffle)
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun DayCard(d: PlannedDay, isNext: Boolean, open: Boolean, onToggle: () -> Unit, onExercise: (String) -> Unit, onSwap: (String) -> Unit, onPreview: () -> Unit) {
    val c = R.colors
    val rot by animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "chev")
    RCard(Modifier.animateContentSize(spring(dampingRatio = 0.9f, stiffness = 500f)), padding = PaddingValues(0.dp)) {
        Row(
            Modifier.fillMaxWidth().pressable(scale = 0.985f, onClick = onToggle).padding(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(d.name, style = R.type.headline, color = c.textPrimary)
                    if (isNext) {
                        Spacer(Modifier.width(Spacing.s))
                        Box(Modifier.clip(CircleShape).background(c.accent).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("Next", style = R.type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.onAccent)
                        }
                    }
                }
                Text("${d.focus}, about ${DurationEstimator.minutes(d.exercises)} min", style = R.type.caption, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
                ThumbStack(d.exercises.filter { !it.isCardio }.mapNotNull { ExerciseCatalog.get(it.exerciseId) })
            }
            Icon(Icons.Outlined.ExpandMore, if (open) "Collapse" else "Expand", tint = c.textTertiary, modifier = Modifier.graphicsLayer { rotationZ = rot })
        }
        AnimatedVisibility(open, enter = expandVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(start = Spacing.l, end = Spacing.s, bottom = Spacing.l)) {
                d.exercises.forEach { pr ->
                    PrescriptionRow(pr, onClick = { onExercise(pr.exerciseId) }, onSwap = if (pr.isCardio) null else ({ onSwap(pr.exerciseId) }))
                }
                Spacer(Modifier.height(Spacing.s))
                SecondaryButton("Preview and start", onPreview)
            }
        }
    }
}

/** Overlapping thumbnails of the first few exercises in a day. */
@Composable
private fun ThumbStack(list: List<Exercise>, size: Dp = 40.dp) {
    val c = R.colors
    Row {
        list.take(5).forEachIndexed { i, e ->
            Box(Modifier.offset(x = -(size * 0.22f) * i).size(size).clip(CircleShape).background(c.surface).padding(2.dp)) {
                ExerciseThumb(e, Modifier.fillMaxSize(), round = true)
            }
        }
        if (list.size > 5) {
            Box(
                Modifier.offset(x = -(size * 0.22f) * 5).size(size).clip(CircleShape).background(c.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) { Text("+${list.size - 5}", style = R.type.label, color = c.textSecondary) }
        }
    }
}

@Composable
fun PrescriptionRow(pr: Prescription, onClick: () -> Unit, onSwap: (() -> Unit)? = null) {
    val c = R.colors
    val ex = ExerciseCatalog.get(pr.exerciseId)
    Row(Modifier.fillMaxWidth().pressable(scale = 0.985f, onClick = onClick).padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        ex?.let { ExerciseThumb(it, Modifier.size(52.dp)) }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(ex?.name ?: pr.exerciseId, style = R.type.bodyStrong, color = c.textPrimary)
            Text(
                if (pr.isCardio) "${pr.cardioMinutes} min easy" else "${pr.sets} × ${pr.repLabel}, ${pr.rirLabel}, rest ${pr.restSec / 60}:${"%02d".format(pr.restSec % 60)}",
                style = R.type.caption, color = c.textSecondary,
            )
        }
        if (onSwap != null) IconCircle(Icons.Outlined.SwapHoriz, "Replace exercise", onSwap, size = 38.dp, background = androidx.compose.ui.graphics.Color.Transparent, tint = c.textTertiary)
    }
}

/** Static thumbnail of an exercise at its end position, with the working muscles lit. */
@Composable
fun ExerciseThumb(e: Exercise, modifier: Modifier = Modifier, round: Boolean = false) {
    val pal = rememberPalette()
    val pose = remember(e.id) { e.motion.poseAt(if (e.motion.cyclic) 0f else 1f) }
    FigureCanvas(
        e.motion, pose, e.primary.toSet(), pal,
        modifier.clip(if (round) CircleShape else RoundedCornerShape(14.dp)).background(R.colors.stage),
        effort = 1f,
    )
}

@Composable
fun SubstituteSheet(title: String, options: List<Exercise>, onPick: (Exercise) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = R.colors.surface) {
        Column(Modifier.padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            Text(title, style = R.type.title, color = R.colors.textPrimary)
            Text("Same muscles, equipment you have.", style = R.type.caption, color = R.colors.textSecondary)
            Spacer(Modifier.height(Spacing.m))
            if (options.isEmpty()) Text("No alternatives available with your equipment.", style = R.type.body, color = R.colors.textSecondary)
            LazyColumn {
                items(options, key = { it.id }) { e ->
                    Row(Modifier.fillMaxWidth().pressable(scale = 0.985f) { onPick(e) }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                        ExerciseThumb(e, Modifier.size(56.dp))
                        Spacer(Modifier.width(Spacing.m))
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = R.type.bodyStrong, color = R.colors.textPrimary)
                            Text(e.primary.joinToString { it.label } + ", " + e.equipment.joinToString { it.label.lowercase() }, style = R.type.caption, color = R.colors.textSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

@Composable
fun SessionPreviewScreen(dayIndex: Int, onBack: () -> Unit, onStarted: () -> Unit, onExercise: (String) -> Unit, vm: SessionPreviewViewModel = hiltViewModel()) {
    LaunchedEffect(dayIndex) { vm.init(dayIndex) }
    val s by vm.state.collectAsStateWithLifecycle()
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        ScreenHeader(vm.dayName().ifBlank { "Workout" }, onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            Text("How long do you have?", style = R.type.title, color = c.textPrimary)
            Spacer(Modifier.height(Spacing.m))
            SegmentedControl(Validation.SESSION_MINUTES, s.minutes, { "$it" }, vm::setMinutes)
            Text("minutes", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = 6.dp, start = 4.dp))

            SectionLabel("How do you feel? (optional)")
            RCard {
                ReadinessRow("Sleep", SleepQuality.entries, s.sleep, { it.label }, vm::setSleep)
                ReadinessRow("Energy", EnergyLevel.entries, s.energy, { it.label }, vm::setEnergy)
                ReadinessRow("Soreness", Soreness.entries, s.soreness, { it.label }, vm::setSoreness)
            }

            s.plan?.let { plan ->
                AnimatedVisibility(plan.adaptationNotes.isNotEmpty() || plan.changes.isNotEmpty(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column {
                        SectionLabel("Adjusted for today")
                        RCard(color = c.accentSoft) {
                            (plan.adaptationNotes + plan.changes).forEach { Text(it, style = R.type.body, color = c.textPrimary, modifier = Modifier.padding(vertical = 3.dp)) }
                        }
                    }
                }
                SectionLabel("${plan.exercises.size} exercises, about ${DurationEstimator.minutes(plan.exercises)} min")
                RCard(padding = PaddingValues(horizontal = Spacing.m, vertical = Spacing.s)) {
                    plan.exercises.forEach { pr -> PrescriptionRow(pr, onClick = { onExercise(pr.exerciseId) }) }
                }
            }
            Spacer(Modifier.height(Spacing.l))
        }
        PrimaryButton(if (s.starting) "Starting…" else "Start workout", { vm.start(onStarted) }, Modifier.padding(Spacing.gutter), enabled = s.plan != null && !s.starting, icon = Icons.Rounded.PlayArrow)
    }
}

@Composable
private fun <T> ReadinessRow(label: String, options: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = R.type.label, color = R.colors.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o -> ChoiceChip(text(o), o == selected, { onSelect(o) }, Modifier.weight(1f)) }
        }
    }
}
