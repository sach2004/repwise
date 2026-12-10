package com.repwise.app.ui.workout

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.repwise.app.animation.BodyMap
import com.repwise.app.animation.ExerciseDemo
import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.SessionStatus
import com.repwise.app.domain.engine.ExerciseSelector
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.ui.common.ChipGroup
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.TextInput

@Composable
fun WorkoutSummaryScreen(sessionId: Long, onDone: () -> Unit, onReopened: () -> Unit, vm: SummaryViewModel = hiltViewModel()) {
    LaunchedEffect(sessionId) { vm.load(sessionId) }
    val summary by vm.summary.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val inProgress by vm.inProgress.collectAsStateWithLifecycle()
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        ScreenHeader(if (session?.endedAt != null && System.currentTimeMillis() - (session?.endedAt ?: 0) < 3_600_000) "Workout complete" else "Workout", onBack = onDone)
        val s = summary
        if (s == null) { EmptyState("Loading…", ""); return@Column }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            Text(s.dayName, style = R.type.title, color = c.textPrimary)
            session?.let { Text(Fmt.dayOfMillis(it.startedAt), style = R.type.caption, color = c.textSecondary) }
            Spacer(Modifier.height(Spacing.l))
            RCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatBlock("${s.minutes} min", "duration")
                    StatBlock("${s.workingSets}", "working sets")
                    StatBlock("${Fmt.int(s.volumeKg)} kg", "volume")
                }
            }
            if (s.prs.isNotEmpty()) {
                SectionLabel("Personal records")
                RCard {
                    s.prs.forEach { (name, pr) ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.EmojiEvents, null, tint = c.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(Spacing.m))
                            Column {
                                Text(name, style = R.type.bodyStrong, color = c.textPrimary)
                                Text("${pr.kind.label}: " + if (pr.weightKg > 0) "${Fmt.kg(pr.weightKg)} kg × ${pr.reps}" + (if (pr.kind.name == "E1RM") " (≈${Fmt.kg(Math.round(pr.value * 2) / 2.0)} kg)" else "") else "${pr.reps} reps", style = R.type.caption, color = c.textSecondary)
                            }
                        }
                    }
                }
            }
            if (s.nextSuggestions.isNotEmpty()) {
                SectionLabel("Next time")
                s.nextSuggestions.forEach { (name, tip) ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text(name, style = R.type.bodyStrong, color = c.textPrimary)
                        Text(tip, style = R.type.body, color = c.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
        Column(Modifier.padding(Spacing.gutter)) {
            PrimaryButton("Done", onDone)
            if (session?.status == SessionStatus.COMPLETED && inProgress == null &&
                System.currentTimeMillis() - (session?.endedAt ?: 0) < 6 * 3_600_000
            ) {
                Spacer(Modifier.height(Spacing.s))
                GhostButton("Finished by accident? Reopen workout", { vm.reopen(sessionId, onReopened) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun ExerciseDetailScreen(id: String, onBack: () -> Unit, onExercise: (String) -> Unit, vm: ExerciseDetailViewModel = hiltViewModel()) {
    val e = remember(id) { ExerciseCatalog.get(id) }
    LaunchedEffect(id) { vm.load(id) }
    val stats by vm.stats.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader(e?.name ?: "Exercise", onBack = onBack)
        if (e == null) { EmptyState("Exercise not found", "It may have been removed in an update."); return@Column }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            ExerciseDemo(e)
            Row(Modifier.padding(vertical = Spacing.s), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(e.pattern.label)
                Pill(if (e.isCompound) "Compound" else "Isolation")
                Pill(listOf("Beginner", "Intermediate", "Advanced")[e.difficulty - 1])
            }
            Text(e.equipment.joinToString { it.label }, style = R.type.caption, color = c.textSecondary)

            SectionLabel("Muscles worked")
            BodyMap(e.primary, e.secondary)
            Spacer(Modifier.height(Spacing.s))
            Text("Primary: " + e.primary.joinToString { it.label }, style = R.type.body, color = c.textPrimary)
            if (e.secondary.isNotEmpty()) Text("Secondary: " + e.secondary.joinToString { it.label }, style = R.type.body, color = c.textSecondary)

            Numbered("Setup", e.setup)
            Numbered("How to do it", e.steps)
            SectionLabel("Breathing")
            Text(e.breathing, style = R.type.body, color = c.textPrimary)
            Bullets("Common mistakes", e.mistakes)
            Bullets("Safety", e.safety)

            val easier = e.easierIds.mapNotNull { ExerciseCatalog.get(it) }
            val harder = e.harderIds.mapNotNull { ExerciseCatalog.get(it) }
            if (easier.isNotEmpty() || harder.isNotEmpty()) {
                SectionLabel("Alternatives")
                easier.forEach { AltRow(it, "Easier", onExercise) }
                harder.forEach { AltRow(it, "Harder", onExercise) }
            }

            stats?.takeIf { it.sessions > 0 }?.let { st ->
                SectionLabel("Your history")
                RCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBlock("${st.sessions}", "sessions")
                        if (e.loadType.tracksLoad) {
                            StatBlock("${Fmt.kg(st.bestWeight)} kg", "heaviest")
                            StatBlock("${Fmt.kg(Math.round(st.bestE1rm * 2) / 2.0)} kg", "est. 1RM")
                        }
                    }
                    if (st.last.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.m))
                        Text("Last: " + st.last.joinToString("  ") { if (e.loadType.tracksLoad) "${Fmt.kg(it.weightKg)}×${it.reps}" else "${it.reps}" }, style = R.type.caption, color = c.textSecondary)
                    }
                }
            }

            profile?.let { p ->
                SectionLabel("Preferences")
                val disliked = e.id in p.dislikedExerciseIds
                val preferred = e.id in p.preferredExerciseIds
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    ChoiceChip(if (preferred) "Favourite ✓" else "Favourite", preferred, { vm.togglePrefer(e.id) })
                    ChoiceChip(if (disliked) "Avoiding" else "Avoid this", disliked, { vm.toggleDislike(e.id) })
                }
                Text("Applied the next time your programme is generated or reshuffled.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun Numbered(title: String, items: List<String>) {
    SectionLabel(title)
    items.forEachIndexed { i, t ->
        Row(Modifier.padding(vertical = 4.dp)) {
            Text("${i + 1}", style = R.type.bodyStrong, color = R.colors.accent, modifier = Modifier.size(width = 22.dp, height = 22.dp))
            Text(t, style = R.type.body, color = R.colors.textPrimary)
        }
    }
}

@Composable
private fun Bullets(title: String, items: List<String>) {
    SectionLabel(title)
    items.forEach { Text("• $it", style = R.type.body, color = R.colors.textPrimary, modifier = Modifier.padding(vertical = 3.dp)) }
}

@Composable
private fun AltRow(e: Exercise, tag: String, onExercise: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onExercise(e.id) }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        ExerciseThumb(e, Modifier.size(44.dp))
        Spacer(Modifier.size(Spacing.m))
        Text(e.name, style = R.type.bodyStrong, color = R.colors.textPrimary, modifier = Modifier.weight(1f))
        Pill(tag)
    }
}

private enum class LibraryGroup(val label: String, val patterns: Set<MovementPattern>) {
    ALL("All", MovementPattern.entries.toSet()),
    LEGS("Legs", setOf(MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.LUNGE, MovementPattern.KNEE_EXTENSION, MovementPattern.KNEE_FLEXION, MovementPattern.HIP_THRUST, MovementPattern.CALF)),
    CHEST("Chest", setOf(MovementPattern.HORIZONTAL_PUSH, MovementPattern.INCLINE_PUSH, MovementPattern.CHEST_FLY)),
    BACK("Back", setOf(MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL)),
    SHOULDERS("Shoulders", setOf(MovementPattern.VERTICAL_PUSH, MovementPattern.LATERAL_RAISE, MovementPattern.REAR_DELT)),
    ARMS("Arms", setOf(MovementPattern.ELBOW_FLEXION, MovementPattern.ELBOW_EXTENSION)),
    CORE("Core", setOf(MovementPattern.CORE_FLEXION, MovementPattern.CORE_STABILITY)),
    CARDIO("Cardio", setOf(MovementPattern.CARDIO)),
}

@Composable
fun ExerciseLibraryScreen(onBack: () -> Unit, onExercise: (String) -> Unit, vm: ExerciseDetailViewModel = hiltViewModel()) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(LibraryGroup.ALL) }
    var onlyAvailable by remember { mutableStateOf(true) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val selector = remember(profile) { profile?.let { ExerciseSelector(it, 1) } }
    val list = ExerciseCatalog.all.filter { e ->
        e.pattern in group.patterns &&
            (query.isBlank() || e.name.contains(query, true) || e.primary.any { it.label.contains(query, true) }) &&
            (!onlyAvailable || selector?.isAvailable(e) != false)
    }
    Column(Modifier.fillMaxSize().background(R.colors.bg)) {
        ScreenHeader("Exercise library", onBack = onBack)
        Column(Modifier.padding(horizontal = Spacing.gutter)) {
            TextInput("Search exercises or muscles", query, { query = it })
            Spacer(Modifier.height(Spacing.s))
            ChipGroup(LibraryGroup.entries, { it == group }, { it.label }, { group = it })
            Row(Modifier.fillMaxWidth().clickable { onlyAvailable = !onlyAvailable }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                Text(if (onlyAvailable) "Showing exercises for your equipment" else "Showing all exercises", style = R.type.caption, color = R.colors.textSecondary, modifier = Modifier.weight(1f))
                Text(if (onlyAvailable) "Show all" else "My equipment", style = R.type.caption, color = R.colors.accent)
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
            items(list, key = { it.id }) { e ->
                Row(Modifier.fillMaxWidth().clickable { onExercise(e.id) }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    ExerciseThumb(e, Modifier.size(56.dp))
                    Spacer(Modifier.size(Spacing.m))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = R.type.bodyStrong, color = R.colors.textPrimary)
                        Text(e.primary.joinToString { it.label }, style = R.type.caption, color = R.colors.textSecondary)
                    }
                }
                Divider()
            }
            if (list.isEmpty()) item { EmptyState("No matches", "Try another search or show all exercises.") }
        }
    }
}
