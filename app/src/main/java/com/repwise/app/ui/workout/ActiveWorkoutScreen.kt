package com.repwise.app.ui.workout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.animation.ExerciseDemo
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.exercise.LoadType
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.SetLogEntity
import com.repwise.app.domain.model.Validation
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.NumberField

/** Everything the live workout screen can ask the view model to do. */
data class WorkoutActions(
    val select: (Int) -> Unit = {},
    val editWeight: (Double) -> Unit = {},
    val editReps: (Int) -> Unit = {},
    val setRir: (Int?) -> Unit = {},
    val toggleWarmup: () -> Unit = {},
    val completeSet: () -> Unit = {},
    val completeCardio: () -> Unit = {},
    val skip: (ExerciseUi) -> Unit = {},
    val toggleForm: (ExerciseUi) -> Unit = {},
    val pauseOrResume: () -> Unit = {},
    val adjustRest: (Int) -> Unit = {},
    val skipRest: () -> Unit = {},
    val requestFinish: () -> Unit = {},
    val requestDiscard: () -> Unit = {},
    val editSet: (SetLogEntity) -> Unit = {},
    val substitute: (ExerciseUi) -> Unit = {},
)

@Composable
fun ActiveWorkoutScreen(
    onExit: () -> Unit, onFinished: (Long) -> Unit, onExercise: (String) -> Unit, onArticle: (String) -> Unit,
    vm: ActiveWorkoutViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SetLogEntity?>(null) }
    var substituting by remember { mutableStateOf<ExerciseUi?>(null) }

    val view = LocalView.current
    DisposableEffect(s.settings.keepScreenOn) {
        view.keepScreenOn = s.settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { onExit() }

    val actions = remember(vm) {
        WorkoutActions(
            select = vm::select, editWeight = vm::editWeight, editReps = vm::editReps, setRir = vm::setRir,
            toggleWarmup = vm::toggleWarmup, completeSet = vm::completeSet, completeCardio = vm::completeCardio,
            skip = { vm.skip(it) }, toggleForm = { vm.toggleForm(it) }, pauseOrResume = { vm.pauseOrResume() },
            adjustRest = { vm.adjustRest(it) }, skipRest = { vm.skipRest() },
            requestFinish = { confirmFinish = true }, requestDiscard = { confirmDiscard = true },
            editSet = { editing = it }, substitute = { substituting = it },
        )
    }
    ActiveWorkoutContent(s, actions, onExit = onExit, onExercise = onExercise, onArticle = onArticle)

    if (confirmFinish) {
        val remaining = s.totalSets - s.doneSets
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish workout?") },
            text = { Text(if (remaining > 0) "$remaining planned sets are left. Unfinished exercises won't count against your progression." else "Everything is logged.") },
            confirmButton = { TextButton(onClick = { confirmFinish = false; vm.finish(onFinished) }) { Text("Finish") } },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Keep going") } },
        )
    }
    if (confirmDiscard) AlertDialog(
        onDismissRequest = { confirmDiscard = false },
        title = { Text("Discard this workout?") },
        text = { Text("All sets logged in this session will be deleted. This can't be undone.") },
        confirmButton = { TextButton(onClick = { confirmDiscard = false; vm.discard(onExit) }) { Text("Discard", color = R.colors.critical) } },
        dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Cancel") } },
    )
    editing?.let { set ->
        val tracks = s.exercises.firstOrNull { it.row.id == set.sessionExerciseId }?.exercise?.loadType?.tracksLoad == true
        EditSetDialog(set, x = tracks, onSave = { w, r, rir -> vm.updateSet(set, w, r, rir); editing = null }, onDelete = { vm.deleteSet(set); editing = null }, onDismiss = { editing = null })
    }
    substituting?.let { ex ->
        SubstituteSheet("Swap for today", remember(ex.row.exerciseId) { vm.substitutes(ex) }, onPick = { vm.substitute(ex, it.id); substituting = null }, onDismiss = { substituting = null })
    }
}

@Composable
fun ActiveWorkoutContent(
    s: ActiveState, a: WorkoutActions,
    onExit: () -> Unit, onExercise: (String) -> Unit, onArticle: (String) -> Unit,
) {
    val c = R.colors
    if (!s.loading && s.session == null) {
        Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().padding(Spacing.gutter)) {
            EmptyState("No workout in progress", "Start one from Today or Train.") { SecondaryButton("Go back", onExit) }
        }
        return
    }
    val session = s.session ?: return
    var menu by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // ---- Header ----
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.Outlined.Close, "Minimise workout", onExit, size = 42.dp)
                Column(Modifier.weight(1f).padding(horizontal = Spacing.m)) {
                    Text(session.dayName, style = R.type.headline, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RollingText(Fmt.clock(s.elapsedSec), R.type.label, if (session.pausedAt != null) c.caution else c.textSecondary)
                        if (session.pausedAt != null) Text("  paused", style = R.type.label, color = c.caution)
                    }
                }
                IconCircle(
                    if (session.pausedAt == null) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    if (session.pausedAt == null) "Pause workout" else "Resume workout", a.pauseOrResume, size = 42.dp,
                )
                Spacer(Modifier.width(Spacing.s))
                Box {
                    IconCircle(Icons.Outlined.MoreHoriz, "More options", { menu = true }, size = 42.dp)
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("What is RIR?") }, onClick = { menu = false; onArticle("rir") })
                        DropdownMenuItem(text = { Text("Discard workout", color = c.critical) }, onClick = { menu = false; a.requestDiscard() })
                    }
                }
                Spacer(Modifier.width(Spacing.s))
                Box(
                    Modifier.height(42.dp).pressable(haptic = true, onClick = a.requestFinish).clip(CircleShape).background(c.selected).padding(horizontal = Spacing.l),
                    contentAlignment = Alignment.Center,
                ) { Text("Finish", style = R.type.label, color = c.onSelected) }
            }
            SegmentProgress(s, Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s))

            // ---- Exercise pager ----
            if (s.exercises.isEmpty()) return@Column
            val pager = rememberPagerState(initialPage = s.currentIndex.coerceIn(0, s.exercises.lastIndex)) { s.exercises.size }
            LaunchedEffect(pager) {
                snapshotFlow { pager.settledPage }.collect { page -> if (page != s.currentIndex) a.select(page) }
            }
            LaunchedEffect(s.currentIndex) {
                if (pager.currentPage != s.currentIndex && s.currentIndex in s.exercises.indices) pager.animateScrollToPage(s.currentIndex)
            }
            HorizontalPager(
                state = pager, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 0.dp),
                pageSpacing = Spacing.m, key = { s.exercises.getOrNull(it)?.row?.id ?: it },
            ) { page ->
                val ex = s.exercises.getOrNull(page) ?: return@HorizontalPager
                val isCurrent = page == s.currentIndex
                ExercisePage(s, ex, page, isCurrent, a, onExercise)
            }
        }

        // ---- Rest timer ----
        AnimatedVisibility(
            visible = s.restRemaining != null,
            enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = 380f)) { it } + fadeIn(),
            exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            RestCard(session.restEndsAt, s.restRemaining ?: 0, s, a)
        }
    }
}

/** One segment per exercise; each fills with the share of its sets that are done. */
@Composable
private fun SegmentProgress(s: ActiveState, modifier: Modifier = Modifier) {
    val c = R.colors
    Row(modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        s.exercises.forEachIndexed { i, e ->
            val target = if (e.row.cardioMinutes > 0) 1 else e.row.targetSets.coerceAtLeast(1)
            val frac = if (e.row.skipped) 1f else (e.sets.size.coerceAtMost(target) / target.toFloat())
            val anim by animateFloatAsState(frac, spring(dampingRatio = 0.8f, stiffness = 200f), label = "seg")
            Box(
                Modifier.weight(target.toFloat()).fillMaxHeight().clip(CircleShape)
                    .background(if (i == s.currentIndex) c.surfaceHigh else c.surfaceAlt),
            ) {
                Box(Modifier.fillMaxWidth(anim).fillMaxHeight().clip(CircleShape).background(if (e.row.skipped) c.textTertiary else c.accent))
            }
        }
    }
}

@Composable
private fun ExercisePage(s: ActiveState, ex: ExerciseUi, page: Int, isCurrent: Boolean, a: WorkoutActions, onExercise: (String) -> Unit) {
    val c = R.colors
    val x = ex.exercise
    val tracks = x?.loadType?.tracksLoad == true
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
        Spacer(Modifier.height(Spacing.s))
        // Hero: the movement itself, playing inline.
        Box {
            if (x != null) ExerciseDemo(x, compact = true, aspect = 1.5f)
            Pill(
                "${page + 1} of ${s.exercises.size}", Modifier.align(Alignment.TopEnd).padding(Spacing.m),
                color = c.textPrimary, background = c.surface.copy(alpha = if (c.isDark) 0.7f else 0.9f),
            )
        }
        Spacer(Modifier.height(Spacing.l))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                ex.name, style = R.type.displaySmall, color = if (ex.row.skipped) c.textTertiary else c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (x != null) IconCircle(Icons.Outlined.Info, "How to do ${ex.name}", { onExercise(x.id) }, size = 40.dp)
        }
        Spacer(Modifier.height(Spacing.s))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                ex.row.cardioMinutes > 0 -> { Pill("${ex.row.cardioMinutes} min"); Pill("Easy pace") }
                ex.row.timed -> { Pill("${ex.row.targetSets} × ${ex.row.repMin}–${ex.row.repMax} s"); Pill("Rest ${Fmt.clock(ex.row.restSec.toLong())}") }
                else -> {
                    Pill("${ex.row.targetSets} × ${ex.row.repMin}–${ex.row.repMax}")
                    Pill("${ex.row.rirMin}–${ex.row.rirMax} in reserve")
                    Pill("Rest ${Fmt.clock(ex.row.restSec.toLong())}")
                }
            }
        }
        ex.row.substitutedFrom?.let {
            Text("Swapped in for ${ExerciseCatalog.get(it)?.name ?: it}", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = 6.dp))
        }

        ex.row.suggestion?.let { tip ->
            Spacer(Modifier.height(Spacing.m))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.accentSoft).padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(c.accent))
                Spacer(Modifier.width(Spacing.m))
                Column {
                    Text(tip, style = R.type.body, color = c.textPrimary)
                    if (s.session?.deload == true) Text("Deload week: keep it comfortable.", style = R.type.caption, color = c.textSecondary)
                }
            }
        }
        if (isCurrent && s.lastTime.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.m))
            Text("Last time", style = R.type.caption, color = c.textTertiary)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                s.lastTime.take(5).forEach { Pill(if (tracks) "${Fmt.kg(it.weightKg)} × ${it.reps}" else "${it.reps}", color = c.textPrimary) }
            }
        }

        // Logged sets: new rows expand in; rows that were already there on open stay put.
        val initial = remember(ex.row.id) { (ex.warmups + ex.sets).map { it.id }.toSet() }
        if (ex.warmups.isNotEmpty() || ex.sets.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.m))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Spacing.cardRadius)).background(c.surface).padding(horizontal = Spacing.m, vertical = 4.dp)) {
                (ex.warmups.map { "W" to it } + ex.sets.mapIndexed { i, set -> "${i + 1}" to set }).forEach { (label, set) ->
                    key(set.id) {
                        val state = remember { MutableTransitionState(set.id in initial).apply { targetState = true } }
                        AnimatedVisibility(state, enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = 400f)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            LoggedSetRow(label, set, tracks, ex.row.timed) { a.editSet(set) }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.m))
        when {
            ex.row.skipped -> RCard {
                Text("Skipped for today.", style = R.type.body, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
                SecondaryButton("Bring it back", { a.skip(ex) })
            }
            ex.row.cardioMinutes > 0 -> RCard {
                val minutes = if (isCurrent) s.editor.reps else ex.row.cardioMinutes
                NumberStepper("$minutes", { a.editReps(-1) }, { a.editReps(1) }, unit = "min", label = "Minutes")
                Spacer(Modifier.height(Spacing.l))
                PrimaryButton(if (ex.sets.isEmpty()) "Mark done" else "Log again", a.completeCardio, icon = Icons.Outlined.Check, enabled = isCurrent)
            }
            else -> SetEditorCard(s, ex, isCurrent, tracks, a)
        }

        Spacer(Modifier.height(Spacing.m))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            SecondaryButton("Swap", { a.substitute(ex) }, icon = Icons.Outlined.SwapHoriz)
            if (!ex.row.skipped) SecondaryButton("Skip", { a.skip(ex) }, icon = Icons.Outlined.SkipNext)
        }
        if (tracks && !ex.row.skipped) {
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.s).pressable(scale = 0.98f) { a.toggleForm(ex) }.padding(vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val on = ex.row.formFlag
                Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(if (on) c.caution else c.surfaceAlt), contentAlignment = Alignment.Center) {
                    if (on) Icon(Icons.Outlined.Check, null, tint = c.onSelected, modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.width(Spacing.m))
                Text("Form slipped. Hold the weight next time.", style = R.type.caption, color = c.textSecondary)
            }
        }
        s.session?.notes?.takeIf { page == 0 }?.let { notes ->
            Spacer(Modifier.height(Spacing.s))
            Text("Adjusted for today", style = R.type.caption, color = c.textTertiary)
            Text(notes, style = R.type.caption, color = c.textSecondary)
        }
        // Room for the rest card so it never covers the last control.
        Spacer(Modifier.height(if (s.restRemaining != null) 190.dp else Spacing.xl))
    }
}

@Composable
private fun SetEditorCard(s: ActiveState, ex: ExerciseUi, isCurrent: Boolean, tracks: Boolean, a: WorkoutActions) {
    val c = R.colors
    val x = ex.exercise
    // Pages that aren't current preview what they'll start with.
    val editor = if (isCurrent) s.editor else ex.sets.lastOrNull()?.let { SetEditor(it.weightKg, it.reps, null) }
        ?: SetEditor(ex.row.suggestedKg ?: 0.0, ex.row.suggestedReps ?: ex.row.repMin, null)
    val warm = isCurrent && s.warmupMode
    val nextLabel = if (warm) "Warm-up" else "Set ${ex.sets.size + 1}" + if (ex.sets.size >= ex.row.targetSets) " · extra" else " of ${ex.row.targetSets}"
    RCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(nextLabel, style = R.type.headline, color = c.textPrimary, modifier = Modifier.weight(1f))
            if (ex.row.warmupSets > 0 && tracks) {
                val bg = if (warm) c.selected else c.surfaceAlt
                Box(Modifier.pressable(haptic = true, onClick = a.toggleWarmup).clip(CircleShape).background(bg).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(if (warm) "Warm-up on" else "Warm-up ${ex.warmups.size}/${ex.row.warmupSets}", style = R.type.label, color = if (warm) c.onSelected else c.textSecondary)
                }
            }
        }
        if (warm) Text("Ramp up: roughly 40%, 60%, then 80% of your working weight, a few reps each.", style = R.type.caption, color = c.textSecondary, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(Spacing.m))
        if (tracks) {
            val step = (x?.loadIncrementKg ?: 2.5).coerceAtMost(2.5).let { if (x?.loadType == LoadType.DUMBBELL) 1.0 else it }
            NumberStepper(Fmt.kg(editor.weight), { a.editWeight(-step) }, { a.editWeight(step) }, unit = "kg", label = x?.loadType?.unitHint ?: "Weight")
            Spacer(Modifier.height(Spacing.m))
        }
        NumberStepper("${editor.reps}", { a.editReps(-1) }, { a.editReps(1) }, unit = if (ex.row.timed) "s" else "reps", label = if (ex.row.timed) "Seconds" else "Reps")
        if (!warm && !ex.row.timed) {
            Spacer(Modifier.height(Spacing.m))
            Text("Reps left in the tank", style = R.type.caption, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
            RirPicker(editor.rir, a.setRir)
        }
        Spacer(Modifier.height(Spacing.l))
        PrimaryButton(if (warm) "Log warm-up" else "Complete set", a.completeSet, enabled = isCurrent && editor.reps > 0, icon = Icons.Outlined.Check)
    }
}

/** 0–4+ reps in reserve; the selection pill slides between values. Tapping the selected value clears it. */
@Composable
private fun RirPicker(value: Int?, onChange: (Int?) -> Unit) {
    val c = R.colors
    val haptics = rememberHaptics()
    Row(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c.surfaceAlt).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0..4).forEach { r ->
            val sel = value == r
            val bg by androidx.compose.animation.animateColorAsState(if (sel) c.selected else androidx.compose.ui.graphics.Color.Transparent, label = "rir")
            val fg by androidx.compose.animation.animateColorAsState(if (sel) c.onSelected else c.textPrimary, label = "rirFg")
            Box(
                Modifier.weight(1f).fillMaxHeight().pressable(scale = 0.92f) { haptics.tick(); onChange(if (sel) null else r) }
                    .clip(CircleShape).background(bg).semantics { contentDescription = "$r reps in reserve" },
                contentAlignment = Alignment.Center,
            ) { Text(if (r == 4) "4+" else "$r", style = R.type.bodyStrong, color = fg) }
        }
    }
}

/**
 * Rest countdown. The ring drains continuously (frame-driven, not per second) and the digits roll.
 * The total is remembered when a new rest starts so −15/+15 rescale the ring smoothly.
 */
@Composable
private fun RestCard(endsAt: Long?, remaining: Long, s: ActiveState, a: WorkoutActions) {
    val c = R.colors
    var totalMs by remember { mutableLongStateOf(1L) }
    var lastEnds by remember { mutableLongStateOf(0L) }
    if (endsAt != null && endsAt != lastEnds) {
        val left = endsAt - System.currentTimeMillis()
        totalMs = if (lastEnds == 0L || endsAt < lastEnds - 20_000) left.coerceAtLeast(1L) else (totalMs + (endsAt - lastEnds)).coerceAtLeast(left).coerceAtLeast(1L)
        lastEnds = endsAt
    }
    val now by produceState(System.currentTimeMillis(), endsAt) { while (true) { withFrameMillis { }; value = System.currentTimeMillis() } }
    val frac = endsAt?.let { ((it - now).toFloat() / totalMs).coerceIn(0f, 1f) } ?: 0f
    val next = s.current
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(Spacing.m)
            .clip(RoundedCornerShape(30.dp)).background(if (c.isDark) c.surfaceAlt else c.surface)
            .padding(Spacing.l),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(76.dp)) {
                    val sw = 7.dp.toPx()
                    val tl = Offset(sw / 2, sw / 2); val sz = Size(size.width - sw, size.height - sw)
                    drawArc(c.surfaceHigh, -90f, 360f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
                    drawArc(c.accent, -90f, 360f * frac, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Text("Rest", style = R.type.caption, color = c.textSecondary)
            }
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                RollingText(
                    Fmt.clock(remaining), R.type.numberLarge.copy(fontSize = R.type.numberLarge.fontSize * 1.3f), c.textPrimary,
                    increasing = false, modifier = Modifier.semantics { contentDescription = "Rest remaining $remaining seconds" },
                )
                if (next != null) Text("Next: ${next.name}", style = R.type.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(Spacing.m))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            SecondaryButton("−15 s", { a.adjustRest(-15) }, Modifier.weight(1f))
            SecondaryButton("+15 s", { a.adjustRest(15) }, Modifier.weight(1f))
            Box(
                Modifier.weight(1f).heightIn(min = Spacing.touch).pressable(haptic = true, onClick = a.skipRest).clip(CircleShape).background(c.selected),
                contentAlignment = Alignment.Center,
            ) { Text("Skip rest", style = R.type.label, color = c.onSelected) }
        }
    }
}

@Composable
private fun LoggedSetRow(label: String, set: SetLogEntity, tracksLoad: Boolean, timed: Boolean, onClick: () -> Unit) {
    val c = R.colors
    Row(
        Modifier.fillMaxWidth().pressable(scale = 0.98f, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(if (set.isWarmup) c.surfaceAlt else c.accentSoft),
            contentAlignment = Alignment.Center,
        ) { Text(label, style = R.type.label, color = if (set.isWarmup) c.textSecondary else c.accentInk) }
        Spacer(Modifier.width(Spacing.m))
        Text(
            (if (tracksLoad) "${Fmt.kg(set.weightKg)} kg × " else "") + "${set.reps}" + if (timed) " s" else " reps",
            style = R.type.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f),
        )
        set.rir?.let { Text("$it in reserve", style = R.type.caption, color = c.textTertiary) }
        Spacer(Modifier.width(Spacing.s))
        Icon(Icons.Outlined.Check, null, tint = if (set.isWarmup) c.textTertiary else c.positive, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun EditSetDialog(set: SetLogEntity, x: Boolean, onSave: (Double, Int, Int?) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var w by remember { mutableStateOf(Fmt.kg(set.weightKg)) }
    var r by remember { mutableStateOf(set.reps.toString()) }
    var rir by remember { mutableStateOf(set.rir?.toString() ?: "") }
    val wv = Validation.parseDecimal(w) ?: if (!x) 0.0 else null
    val rv = Validation.parseInt(r)
    val valid = wv != null && Validation.isValidLoad(wv) && rv != null && rv in 1..100
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (set.isWarmup) "Edit warm-up set" else "Edit set") },
        text = {
            Column {
                if (x) { NumberField("Weight", w, { w = it }, suffix = "kg"); Spacer(Modifier.height(Spacing.s)) }
                NumberField("Reps", r, { r = it }, decimal = false)
                if (!set.isWarmup) { Spacer(Modifier.height(Spacing.s)); NumberField("Reps in reserve (optional)", rir, { rir = it.take(1) }, decimal = false) }
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(wv ?: 0.0, rv ?: 0, Validation.parseInt(rir)?.coerceIn(0, 5)) }) { Text("Save") } },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = R.colors.critical) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
