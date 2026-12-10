package com.repwise.app.ui.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    val c = R.colors
    var expanded by remember { mutableStateOf<Int?>(null) }
    var swapFor by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var confirmShuffle by remember { mutableStateOf(false) }
    val program = s.program?.program

    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Train") {
            IconButton(onClick = onEditSetup) { Icon(Icons.Outlined.Tune, "Training setup", tint = c.textPrimary) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            if (program == null) {
                EmptyState("No plan yet", "Finish setting up your profile to generate a programme.")
                return@Column
            }
            val week = AdaptationEngine.currentWeek(AdaptationEngine.Context(null, s.completed, program.days.size, program.deloadEveryWeeks))
            Text(program.split.label, style = R.type.headline, color = c.textPrimary)
            Text(
                "Week ${week % program.deloadEveryWeeks + 1} of ${program.deloadEveryWeeks} · lighter deload week ${program.deloadEveryWeeks}",
                style = R.type.caption, color = c.textSecondary,
            )
            Spacer(Modifier.height(Spacing.l))
            if (s.inProgress != null) {
                PrimaryButton("Resume ${s.inProgress?.dayName}", onResume, icon = Icons.Outlined.PlayArrow)
            } else {
                PrimaryButton("Start ${program.days.getOrNull(s.nextIndex)?.name ?: "workout"}", { onPreview(s.nextIndex) }, icon = Icons.Outlined.PlayArrow)
            }
            SectionLabel("Programme")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                program.days.forEach { d ->
                    val open = expanded == d.index
                    RCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Row(
                            Modifier.fillMaxWidth().clickable { expanded = if (open) null else d.index }.padding(Spacing.l),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(d.name, style = R.type.headline, color = c.textPrimary)
                                    if (d.index == s.nextIndex) { Spacer(Modifier.size(Spacing.s)); Pill("Next", color = c.accent, background = c.accentSoft) }
                                }
                                Text("${d.focus} · ~${DurationEstimator.minutes(d.exercises)} min", style = R.type.caption, color = c.textSecondary)
                            }
                            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (open) "Collapse" else "Expand", tint = c.textTertiary)
                        }
                        AnimatedVisibility(open) {
                            Column(Modifier.padding(start = Spacing.l, end = Spacing.s, bottom = Spacing.m)) {
                                d.exercises.forEach { pr ->
                                    PrescriptionRow(pr, onClick = { onExercise(pr.exerciseId) }, onSwap = if (pr.isCardio) null else ({ swapFor = d.index to pr.exerciseId }))
                                }
                                Spacer(Modifier.height(Spacing.s))
                                SecondaryButton("Preview & start", { onPreview(d.index) }, Modifier.padding(end = Spacing.s))
                            }
                        }
                    }
                }
            }
            SectionLabel("Tools")
            ListRow("Exercise library", subtitle = "${ExerciseCatalog.all.size} exercises with demonstrations", onClick = onLibrary)
            ListRow("Change training setup", subtitle = "Days, session length, goal, equipment", onClick = onEditSetup)
            ListRow("Reshuffle exercise choices", subtitle = "Same structure, different exercise picks", onClick = { confirmShuffle = true }, trailing = {
                Icon(Icons.Outlined.Refresh, null, tint = c.textTertiary)
            })
            Spacer(Modifier.height(Spacing.xl))
        }
    }

    if (confirmShuffle) AlertDialog(
        onDismissRequest = { confirmShuffle = false },
        title = { Text("Reshuffle exercises?") },
        text = { Text("Your split, sets and reps stay the same. Some exercises will be swapped for equivalent ones. Your history is kept.") },
        confirmButton = { TextButton(onClick = { vm.reshuffle(); confirmShuffle = false }) { Text("Reshuffle") } },
        dismissButton = { TextButton(onClick = { confirmShuffle = false }) { Text("Cancel") } },
    )

    swapFor?.let { (day, id) ->
        SubstituteSheet(
            title = "Replace in programme",
            options = remember(day, id) { vm.substitutes(id) },
            onPick = { vm.swap(day, id, it.id); swapFor = null },
            onDismiss = { swapFor = null },
        )
    }
}

@Composable
fun PrescriptionRow(pr: Prescription, onClick: () -> Unit, onSwap: (() -> Unit)? = null) {
    val c = R.colors
    val ex = ExerciseCatalog.get(pr.exerciseId)
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        ex?.let { ExerciseThumb(it, Modifier.size(44.dp)) }
        Spacer(Modifier.size(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(ex?.name ?: pr.exerciseId, style = R.type.bodyStrong, color = c.textPrimary)
            Text(
                if (pr.isCardio) "${pr.cardioMinutes} min easy" else "${pr.sets} × ${pr.repLabel} · ${pr.rirLabel} · rest ${pr.restSec / 60}:${"%02d".format(pr.restSec % 60)}",
                style = R.type.caption, color = c.textSecondary,
            )
        }
        if (onSwap != null) IconButton(onClick = onSwap) { Icon(Icons.Outlined.SwapHoriz, "Replace exercise", tint = c.textTertiary) }
    }
}

@Composable
fun ExerciseThumb(e: Exercise, modifier: Modifier = Modifier) {
    val pal = rememberPalette()
    val pose = remember(e.id) { e.motion.poseAt(if (e.motion.cyclic) 0f else 1f) }
    FigureCanvas(e.motion, pose, e.primary.toSet(), pal, modifier.background(R.colors.surfaceAlt, androidx.compose.foundation.shape.RoundedCornerShape(8.dp)))
}

@Composable
fun SubstituteSheet(title: String, options: List<Exercise>, onPick: (Exercise) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = R.colors.surface) {
        Column(Modifier.padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            Text(title, style = R.type.headline, color = R.colors.textPrimary)
            Text("Alternatives that train the same muscles with equipment you have.", style = R.type.caption, color = R.colors.textSecondary)
            Spacer(Modifier.height(Spacing.m))
            if (options.isEmpty()) Text("No alternatives available with your equipment.", style = R.type.body, color = R.colors.textSecondary)
            LazyColumn {
                items(options, key = { it.id }) { e ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(e) }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                        ExerciseThumb(e, Modifier.size(48.dp))
                        Spacer(Modifier.size(Spacing.m))
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = R.type.bodyStrong, color = R.colors.textPrimary)
                            Text(e.primary.joinToString { it.label } + " · " + e.equipment.joinToString { it.label.lowercase() }, style = R.type.caption, color = R.colors.textSecondary)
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
            Text("How long do you have?", style = R.type.headline, color = c.textPrimary)
            Spacer(Modifier.height(Spacing.s))
            SegmentedControl(Validation.SESSION_MINUTES, s.minutes, { "$it" }, vm::setMinutes)
            Text("minutes", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = 4.dp))

            SectionLabel("Quick check-in (optional)")
            Text("Helps Repwise decide whether to push or hold today.", style = R.type.caption, color = c.textSecondary)
            Spacer(Modifier.height(Spacing.s))
            ReadinessRow("Sleep", SleepQuality.entries, s.sleep, { it.label }, vm::setSleep)
            ReadinessRow("Energy", EnergyLevel.entries, s.energy, { it.label }, vm::setEnergy)
            ReadinessRow("Soreness", Soreness.entries, s.soreness, { it.label }, vm::setSoreness)

            s.plan?.let { plan ->
                if (plan.adaptationNotes.isNotEmpty() || plan.changes.isNotEmpty()) {
                    SectionLabel("Adjusted for today")
                    RCard {
                        (plan.adaptationNotes + plan.changes).forEach { Text("• $it", style = R.type.body, color = c.textPrimary, modifier = Modifier.padding(vertical = 2.dp)) }
                    }
                }
                SectionLabel("Plan · ~${DurationEstimator.minutes(plan.exercises)} min")
                plan.exercises.forEach { pr -> PrescriptionRow(pr, onClick = { onExercise(pr.exerciseId) }) }
            }
            Spacer(Modifier.height(Spacing.l))
        }
        PrimaryButton(if (s.starting) "Starting…" else "Start workout", { vm.start(onStarted) }, Modifier.padding(Spacing.gutter), enabled = s.plan != null && !s.starting, icon = Icons.Outlined.PlayArrow)
    }
}

@Composable
private fun <T> ReadinessRow(label: String, options: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = R.type.label, color = R.colors.textSecondary, modifier = Modifier.size(width = 80.dp, height = 20.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o -> ChoiceChip(text(o), o == selected, { onSelect(o) }, Modifier.weight(1f)) }
        }
    }
}
