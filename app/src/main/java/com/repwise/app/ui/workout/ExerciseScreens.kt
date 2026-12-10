package com.repwise.app.ui.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.animation.BodyMap
import com.repwise.app.animation.ExerciseDemo
import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.SessionEntity
import com.repwise.app.data.db.SessionStatus
import com.repwise.app.data.repo.WorkoutSummary
import com.repwise.app.domain.engine.ExerciseSelector
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.SearchField
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// -------------------------------------------------------------------------------------------------
// Summary
// -------------------------------------------------------------------------------------------------

@Composable
fun WorkoutSummaryScreen(sessionId: Long, onDone: () -> Unit, onReopened: () -> Unit, vm: SummaryViewModel = hiltViewModel()) {
    LaunchedEffect(sessionId) { vm.load(sessionId) }
    val summary by vm.summary.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val inProgress by vm.inProgress.collectAsStateWithLifecycle()
    WorkoutSummaryContent(summary, session, canReopen = inProgress == null, onDone = onDone, onReopen = { vm.reopen(sessionId, onReopened) })
}

@Composable
fun WorkoutSummaryContent(s: WorkoutSummary?, session: SessionEntity?, canReopen: Boolean, onDone: () -> Unit, onReopen: () -> Unit, now: Long = System.currentTimeMillis()) {
    val c = R.colors
    val fresh = session?.endedAt != null && now - (session?.endedAt ?: 0) < 3_600_000
    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (fresh) EmberBurst(Modifier.fillMaxWidth().height(360.dp))
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenHeader("", onBack = onDone)
            if (s == null) { EmptyState("Loading…", ""); return@Column }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
                Spacer(Modifier.height(Spacing.l))
                Text(if (fresh) "Workout done" else s.dayName, style = R.type.display, color = c.textPrimary)
                Text(
                    (if (fresh) s.dayName + ", " else "") + (session?.let { Fmt.dayOfMillis(it.startedAt) } ?: ""),
                    style = R.type.body, color = c.textSecondary,
                )
                Spacer(Modifier.height(Spacing.xl))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    CountTile(s.minutes, "minutes", Modifier.weight(1f))
                    CountTile(s.workingSets, "working sets", Modifier.weight(1f))
                    CountTile(s.volumeKg.toInt(), "kg lifted", Modifier.weight(1f))
                }
                if (s.prs.isNotEmpty()) {
                    SectionLabel("New personal records")
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        s.prs.forEach { (name, pr) ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(Spacing.cardRadius)).background(c.accentSoft).padding(Spacing.l),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(40.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.EmojiEvents, null, tint = c.onAccent, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(Spacing.m))
                                Column {
                                    Text(name, style = R.type.bodyStrong, color = c.textPrimary)
                                    Text(
                                        "${pr.kind.label}: " + if (pr.weightKg > 0) "${Fmt.kg(pr.weightKg)} kg × ${pr.reps}" + (if (pr.kind.name == "E1RM") " (about ${Fmt.kg(Math.round(pr.value * 2) / 2.0)} kg max)" else "") else "${pr.reps} reps",
                                        style = R.type.caption, color = c.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (s.nextSuggestions.isNotEmpty()) {
                    SectionLabel("Next time")
                    RowGroup {
                        s.nextSuggestions.forEachIndexed { i, (name, tip) ->
                            if (i > 0) Divider()
                            Column(Modifier.padding(vertical = Spacing.m)) {
                                Text(name, style = R.type.bodyStrong, color = c.textPrimary)
                                Text(tip, style = R.type.body, color = c.textSecondary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.xl))
            }
            Column(Modifier.padding(Spacing.gutter)) {
                PrimaryButton("Done", onDone)
                if (session?.status == SessionStatus.COMPLETED && canReopen && now - (session?.endedAt ?: 0) < 6 * 3_600_000) {
                    Spacer(Modifier.height(Spacing.s))
                    GhostButton("Finished by accident? Reopen workout", onReopen, Modifier.fillMaxWidth(), color = c.textSecondary)
                }
            }
        }
    }
}

/** A number that counts up from zero the first time it appears. */
@Composable
private fun CountTile(value: Int, label: String, modifier: Modifier = Modifier) {
    val c = R.colors
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) { anim.animateTo(value.toFloat(), tween(1100, delayMillis = 250, easing = RMotion.emphasized)) }
    Column(modifier.clip(RoundedCornerShape(Spacing.cardRadius)).background(c.surface).padding(Spacing.l)) {
        Text("%,d".format(anim.value.toInt()), style = R.type.numberLarge, color = c.textPrimary, maxLines = 1)
        Text(label, style = R.type.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One-off celebration: embers rise from the bottom of the header area and fade, like sparks off a grinder. */
@Composable
private fun EmberBurst(modifier: Modifier = Modifier) {
    val accent = R.colors.accent
    val caution = R.colors.caution
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val sparks = remember {
        val r = Random(7)
        List(70) {
            val angle = Math.toRadians(-90.0 + (r.nextDouble() - 0.5) * 120.0)
            Spark(r.nextFloat(), (0.55f + r.nextFloat() * 0.75f), angle, 0.6f + r.nextFloat() * 1.6f, r.nextFloat() * 0.25f, r.nextBoolean())
        }
    }
    Canvas(modifier.graphicsLayer { alpha = 1f - (t.value - 0.75f).coerceAtLeast(0f) * 4f }) {
        val p = t.value
        sparks.forEach { s ->
            val local = ((p - s.delay) / (1f - s.delay)).coerceIn(0f, 1f)
            if (local <= 0f) return@forEach
            val dist = s.speed * size.height * 0.55f * local
            val x = size.width * (0.2f + 0.6f * s.x) + (cos(s.angle) * dist).toFloat()
            val y = size.height * 1.0f + (sin(s.angle) * dist).toFloat() + local * local * size.height * 0.35f
            val a = (1f - local) * (if (local < 0.1f) local * 10f else 1f)
            drawCircle((if (s.warm) accent else caution).copy(alpha = a * 0.9f), (2.5f + 3.5f * s.size) * (1f - local * 0.5f), Offset(x, y))
        }
    }
}

private data class Spark(val x: Float, val speed: Float, val angle: Double, val size: Float, val delay: Float, val warm: Boolean)

// -------------------------------------------------------------------------------------------------
// Exercise detail
// -------------------------------------------------------------------------------------------------

@Composable
fun ExerciseDetailScreen(id: String, onBack: () -> Unit, onExercise: (String) -> Unit, vm: ExerciseDetailViewModel = hiltViewModel()) {
    LaunchedEffect(id) { vm.load(id) }
    val stats by vm.stats.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    ExerciseDetailContent(id, stats, profile, onBack, onExercise, onPrefer = { vm.togglePrefer(id) }, onDislike = { vm.toggleDislike(id) })
}

@Composable
fun ExerciseDetailContent(
    id: String, stats: ExerciseStats?, profile: UserProfile?, onBack: () -> Unit, onExercise: (String) -> Unit,
    onPrefer: () -> Unit, onDislike: () -> Unit,
) {
    val e = remember(id) { ExerciseCatalog.get(id) }
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader(e?.name ?: "Exercise", onBack = onBack)
        if (e == null) { EmptyState("Exercise not found", "It may have been removed in an update."); return@Column }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            ExerciseDemo(e)
            Spacer(Modifier.height(Spacing.l))
            Text(e.name, style = R.type.display, color = c.textPrimary)
            Spacer(Modifier.height(Spacing.s))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Pill(e.pattern.label)
                Pill(if (e.isCompound) "Compound" else "Isolation")
                Pill(listOf("Beginner", "Intermediate", "Advanced")[e.difficulty - 1])
                e.equipment.forEach { Pill(it.label) }
            }

            SectionLabel("Muscles worked")
            RCard {
                BodyMap(e.primary, e.secondary)
                Spacer(Modifier.height(Spacing.m))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(c.accent)); Spacer(Modifier.width(6.dp))
                    Text(e.primary.joinToString { it.label }, style = R.type.bodyStrong, color = c.textPrimary)
                }
                if (e.secondary.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.35f))); Spacer(Modifier.width(6.dp))
                    Text(e.secondary.joinToString { it.label }, style = R.type.body, color = c.textSecondary)
                }
            }

            Steps("Set up", e.setup)
            Steps("The movement", e.steps)
            SectionLabel("Breathing")
            Text(e.breathing, style = R.type.body, color = c.textPrimary)
            Bullets("Common mistakes", e.mistakes)
            Bullets("Stay safe", e.safety)

            val easier = e.easierIds.mapNotNull { ExerciseCatalog.get(it) }
            val harder = e.harderIds.mapNotNull { ExerciseCatalog.get(it) }
            if (easier.isNotEmpty() || harder.isNotEmpty()) {
                SectionLabel("Alternatives")
                RCard(padding = PaddingValues(horizontal = Spacing.m, vertical = Spacing.s)) {
                    easier.forEach { AltRow(it, "Easier", onExercise) }
                    harder.forEach { AltRow(it, "Harder", onExercise) }
                }
            }

            stats?.takeIf { it.sessions > 0 }?.let { st ->
                SectionLabel("Your history")
                RCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBlock("${st.sessions}", "sessions")
                        if (e.loadType.tracksLoad) {
                            StatBlock("${Fmt.kg(st.bestWeight)} kg", "heaviest")
                            StatBlock("${Fmt.kg(Math.round(st.bestE1rm * 2) / 2.0)} kg", "est. 1-rep max")
                        }
                    }
                    if (st.last.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.m))
                        Text("Last: " + st.last.joinToString("  ") { if (e.loadType.tracksLoad) "${Fmt.kg(it.weightKg)}×${it.reps}" else "${it.reps}" }, style = R.type.caption, color = c.textSecondary)
                    }
                }
            }

            profile?.let { p ->
                SectionLabel("In your plan")
                val disliked = e.id in p.dislikedExerciseIds
                val preferred = e.id in p.preferredExerciseIds
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    ChoiceChip(if (preferred) "Favourite" else "Mark favourite", preferred, onPrefer)
                    ChoiceChip(if (disliked) "Avoiding" else "Avoid this", disliked, onDislike)
                }
                Text("Applied the next time your plan is built or reshuffled.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = Spacing.s))
            }
            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

/** Numbered steps — this content really is a sequence. */
@Composable
private fun Steps(title: String, items: List<String>) {
    SectionLabel(title)
    items.forEachIndexed { i, t ->
        Row(Modifier.padding(vertical = 5.dp)) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(R.colors.surfaceAlt), contentAlignment = Alignment.Center) {
                Text("${i + 1}", style = R.type.label, color = R.colors.textPrimary)
            }
            Spacer(Modifier.width(Spacing.m))
            Text(t, style = R.type.body, color = R.colors.textPrimary, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun Bullets(title: String, items: List<String>) {
    SectionLabel(title)
    items.forEach {
        Row(Modifier.padding(vertical = 4.dp)) {
            Box(Modifier.padding(top = 9.dp).size(5.dp).clip(CircleShape).background(R.colors.textTertiary))
            Spacer(Modifier.width(Spacing.m))
            Text(it, style = R.type.body, color = R.colors.textPrimary)
        }
    }
}

@Composable
private fun AltRow(e: Exercise, tag: String, onExercise: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().pressable(scale = 0.985f) { onExercise(e.id) }.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        ExerciseThumb(e, Modifier.size(52.dp))
        Spacer(Modifier.width(Spacing.m))
        Text(e.name, style = R.type.bodyStrong, color = R.colors.textPrimary, modifier = Modifier.weight(1f))
        Pill(tag)
    }
}

// -------------------------------------------------------------------------------------------------
// Library
// -------------------------------------------------------------------------------------------------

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
    val profile by vm.profile.collectAsStateWithLifecycle()
    ExerciseLibraryContent(profile, onBack, onExercise)
}

@Composable
fun ExerciseLibraryContent(profile: UserProfile?, onBack: () -> Unit, onExercise: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(LibraryGroup.ALL) }
    var onlyAvailable by remember { mutableStateOf(true) }
    val selector = remember(profile) { profile?.let { ExerciseSelector(it, 1) } }
    val list = ExerciseCatalog.all.filter { e ->
        e.pattern in group.patterns &&
            (query.isBlank() || e.name.contains(query, true) || e.primary.any { it.label.contains(query, true) }) &&
            (!onlyAvailable || selector?.isAvailable(e) != false)
    }
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Exercise library", onBack = onBack)
        Column(Modifier.padding(horizontal = Spacing.gutter)) {
            SearchField("Search exercises or muscles", query, { query = it })
            Spacer(Modifier.height(Spacing.m))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            LibraryGroup.entries.forEach { g -> ChoiceChip(g.label, g == group, { group = g }) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${list.size} exercises" + if (onlyAvailable) " for your equipment" else "", style = R.type.caption, color = c.textSecondary, modifier = Modifier.weight(1f))
            GhostButton(if (onlyAvailable) "Show all" else "My equipment", { onlyAvailable = !onlyAvailable })
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.xxl),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            items(list, key = { it.id }) { e ->
                Column(Modifier.pressable(scale = 0.97f) { onExercise(e.id) }.clip(RoundedCornerShape(Spacing.cardRadius)).background(c.surface).padding(Spacing.s)) {
                    ExerciseThumb(e, Modifier.fillMaxWidth().aspectRatio(1.1f))
                    Column(Modifier.padding(horizontal = 6.dp, vertical = Spacing.s)) {
                        Text(e.name, style = R.type.bodyStrong, color = c.textPrimary, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(e.primary.joinToString { it.label }, style = R.type.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (list.isEmpty()) item(span = { GridItemSpan(2) }) { EmptyState("No matches", "Try another search or show all exercises.") }
        }
    }
}

