package com.repwise.app.ui.workout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.animation.ExerciseDemo
import com.repwise.app.content.exercise.LoadType
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.SetLogEntity
import com.repwise.app.domain.model.Validation
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.NumberField

@Composable
fun ActiveWorkoutScreen(
    onExit: () -> Unit, onFinished: (Long) -> Unit, onExercise: (String) -> Unit, onArticle: (String) -> Unit,
    vm: ActiveWorkoutViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = R.colors
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var showDemo by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SetLogEntity?>(null) }
    var substituting by remember { mutableStateOf(false) }

    val view = LocalView.current
    DisposableEffect(s.settings.keepScreenOn) {
        view.keepScreenOn = s.settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { onExit() }

    if (!s.loading && s.session == null) {
        Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().padding(Spacing.gutter)) {
            EmptyState("No workout in progress", "Start one from the Today or Train tab.") { SecondaryButton("Go back", onExit) }
        }
        return
    }
    val session = s.session ?: return
    val ex = s.current

    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding()) {
        // ---- Header ----
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Outlined.Close, "Minimise workout", tint = c.textPrimary) }
            Column(Modifier.weight(1f)) {
                Text(session.dayName, style = R.type.headline, color = c.textPrimary)
                Text(
                    "${Fmt.clock(s.elapsedSec)} · ${s.doneSets}/${s.totalSets} sets" + if (session.pausedAt != null) " · paused" else "",
                    style = R.type.caption, color = if (session.pausedAt != null) c.caution else c.textSecondary,
                )
            }
            IconButton(onClick = vm::pauseOrResume) {
                Icon(if (session.pausedAt == null) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (session.pausedAt == null) "Pause workout" else "Resume workout", tint = c.textPrimary)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More options", tint = c.textPrimary) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("What is RIR?") }, onClick = { menu = false; onArticle("rir") })
                    DropdownMenuItem(text = { Text("Discard workout", color = c.critical) }, onClick = { menu = false; confirmDiscard = true })
                }
            }
            TextButton(onClick = { confirmFinish = true }) { Text("Finish", style = R.type.bodyStrong, color = c.accent) }
        }
        LinearMeter(if (s.totalSets > 0) s.doneSets / s.totalSets.toFloat() else 0f, c.accent, Modifier.padding(horizontal = Spacing.gutter), height = 3.dp)

        // ---- Exercise strip ----
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            s.exercises.forEachIndexed { i, e ->
                val selected = i == s.currentIndex
                Row(
                    Modifier.clip(RoundedCornerShape(Spacing.controlRadius))
                        .background(if (selected) c.accentSoft else c.surface)
                        .border(1.dp, if (selected) c.accent else c.line, RoundedCornerShape(Spacing.controlRadius))
                        .clickable { vm.select(i) }.heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (e.done) { Icon(Icons.Outlined.Check, null, tint = if (e.row.skipped) c.textTertiary else c.positive, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                    Text(
                        (if (e.row.supersetGroup != null) "⟷ " else "") + e.name, style = R.type.label,
                        color = when { e.row.skipped -> c.textTertiary; selected -> c.accent; else -> c.textPrimary }, maxLines = 1,
                    )
                }
            }
        }

        if (ex == null) return@Column
        val x = ex.exercise
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ex.name, style = R.type.title, color = if (ex.row.skipped) c.textTertiary else c.textPrimary)
                    Text(
                        when {
                            ex.row.cardioMinutes > 0 -> "${ex.row.cardioMinutes} min at an easy, conversational pace"
                            ex.row.timed -> "${ex.row.targetSets} × ${ex.row.repMin}–${ex.row.repMax} s hold · rest ${ex.row.restSec}s"
                            else -> "${ex.row.targetSets} × ${ex.row.repMin}–${ex.row.repMax} reps · ${ex.row.rirMin}–${ex.row.rirMax} RIR · rest ${Fmt.clock(ex.row.restSec.toLong())}"
                        },
                        style = R.type.body, color = c.textSecondary,
                    )
                    ex.row.substitutedFrom?.let { Text("Replacing ${com.repwise.app.content.exercise.ExerciseCatalog.get(it)?.name ?: it}", style = R.type.caption, color = c.textTertiary) }
                }
                IconButton(onClick = { x?.let { onExercise(it.id) } }) { Icon(Icons.Outlined.Info, "Exercise details", tint = c.textSecondary) }
            }
            Spacer(Modifier.height(Spacing.s))
            if (x != null) {
                GhostButton(if (showDemo) "Hide demonstration" else "Show demonstration", { showDemo = !showDemo }, Modifier.padding(start = 0.dp))
                AnimatedVisibility(showDemo) { ExerciseDemo(x, compact = true, modifier = Modifier.padding(bottom = Spacing.m)) }
            }

            // Guidance
            ex.row.suggestion?.let { tip ->
                RCard(padding = androidx.compose.foundation.layout.PaddingValues(Spacing.m)) {
                    Text(tip, style = R.type.body, color = c.textPrimary)
                    if (session.deload) Text("Deload week — keep it comfortable.", style = R.type.caption, color = c.caution)
                }
                Spacer(Modifier.height(Spacing.s))
            }
            if (s.lastTime.isNotEmpty()) {
                Text("Last time", style = R.type.overline, color = c.textTertiary)
                Text(s.lastTime.joinToString("   ") { if (x?.loadType?.tracksLoad == true) "${Fmt.kg(it.weightKg)} kg × ${it.reps}" else "${it.reps}" }, style = R.type.bodyStrong, color = c.textSecondary)
                Spacer(Modifier.height(Spacing.m))
            }

            // Logged sets
            if (ex.warmups.isNotEmpty() || ex.sets.isNotEmpty()) {
                (ex.warmups.map { "W" to it } + ex.sets.mapIndexed { i, set -> "${i + 1}" to set }).forEach { (label, set) ->
                    LoggedSetRow(label, set, x?.loadType?.tracksLoad == true, ex.row.timed) { editing = set }
                }
                Spacer(Modifier.height(Spacing.s))
            }

            if (ex.row.skipped) {
                RCard { Text("Skipped for today.", style = R.type.body, color = c.textSecondary); Spacer(Modifier.height(Spacing.s)); SecondaryButton("Un-skip", { vm.skip(ex) }) }
            } else if (ex.row.cardioMinutes > 0) {
                RCard {
                    NumberStepper("${s.editor.reps}", { vm.editReps(-1) }, { vm.editReps(1) }, unit = "min", label = "Minutes")
                    Spacer(Modifier.height(Spacing.m))
                    PrimaryButton(if (ex.sets.isEmpty()) "Mark done" else "Log again", vm::completeCardio, icon = Icons.Outlined.Check)
                }
            } else {
                // ---- Set editor ----
                val tracks = x?.loadType?.tracksLoad == true
                val nextLabel = if (s.warmupMode) "Warm-up set" else "Set ${ex.sets.size + 1} of ${ex.row.targetSets}" + if (ex.sets.size >= ex.row.targetSets) " (extra)" else ""
                RCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(nextLabel, style = R.type.headline, color = c.textPrimary, modifier = Modifier.weight(1f))
                        if (ex.row.warmupSets > 0 && tracks) {
                            Pill(
                                if (s.warmupMode) "Warm-up on" else "Warm-up ${ex.warmups.size}/${ex.row.warmupSets}",
                                Modifier.clickable { vm.toggleWarmup() },
                                color = if (s.warmupMode) c.accent else c.textSecondary,
                                background = if (s.warmupMode) c.accentSoft else c.surfaceAlt,
                            )
                        }
                    }
                    if (s.warmupMode) Text("Ramp up: about 40%, 60% then 80% of your working weight, a few reps each.", style = R.type.caption, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                    if (tracks) {
                        val step = (x?.loadIncrementKg ?: 2.5).coerceAtMost(2.5).let { if (x?.loadType == LoadType.DUMBBELL) 1.0 else it }
                        NumberStepper(Fmt.kg(s.editor.weight), { vm.editWeight(-step) }, { vm.editWeight(step) }, unit = "kg", label = x?.loadType?.unitHint ?: "Weight")
                        Spacer(Modifier.height(Spacing.m))
                    }
                    NumberStepper("${s.editor.reps}", { vm.editReps(-1) }, { vm.editReps(1) }, unit = if (ex.row.timed) "s" else "reps", label = if (ex.row.timed) "Seconds" else "Reps")
                    if (!s.warmupMode && !ex.row.timed) {
                        Spacer(Modifier.height(Spacing.m))
                        Text("Reps left in the tank (optional)", style = R.type.caption, color = c.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 1, 2, 3, 4).forEach { r ->
                                val sel = s.editor.rir == r
                                Box(
                                    Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) c.accentSoft else c.surfaceAlt)
                                        .border(1.dp, if (sel) c.accent else c.surfaceAlt, RoundedCornerShape(8.dp))
                                        .clickable { vm.setRir(if (sel) null else r) }
                                        .semantics { contentDescription = "$r reps in reserve" },
                                    contentAlignment = Alignment.Center,
                                ) { Text(if (r == 4) "4+" else "$r", style = R.type.label, color = if (sel) c.accent else c.textPrimary) }
                            }
                        }
                    }
                    Spacer(Modifier.height(Spacing.l))
                    PrimaryButton(if (s.warmupMode) "Log warm-up" else "Complete set", vm::completeSet, enabled = s.editor.reps > 0, icon = Icons.Outlined.Check)
                }
            }

            // ---- Exercise actions ----
            Spacer(Modifier.height(Spacing.m))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                SecondaryButton("Substitute", { substituting = true }, icon = Icons.Outlined.SwapHoriz)
                if (!ex.row.skipped) SecondaryButton("Skip", { vm.skip(ex) }, icon = Icons.Outlined.SkipNext)
            }
            if (x?.loadType?.tracksLoad == true && !ex.row.skipped) {
                Row(Modifier.fillMaxWidth().clickable { vm.toggleForm(ex) }.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(if (ex.row.formFlag) c.caution else c.surfaceAlt), contentAlignment = Alignment.Center) {
                        if (ex.row.formFlag) Icon(Icons.Outlined.Check, null, tint = c.onAccent, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(Spacing.m))
                    Text("Technique broke down — don't increase the weight next time", style = R.type.caption, color = c.textSecondary)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.m), horizontalArrangement = Arrangement.SpaceBetween) {
                GhostButton("‹ Previous", { vm.select((s.currentIndex - 1).coerceAtLeast(0)) }, color = if (s.currentIndex > 0) c.accent else c.textTertiary)
                GhostButton("Next ›", { vm.select((s.currentIndex + 1).coerceAtMost(s.exercises.lastIndex)) }, color = if (s.currentIndex < s.exercises.lastIndex) c.accent else c.textTertiary)
            }
            session.notes?.let { notes ->
                Text("Today's adjustments", style = R.type.overline, color = c.textTertiary)
                Text(notes, style = R.type.caption, color = c.textSecondary)
            }
            Spacer(Modifier.height(Spacing.xl))
        }

        // ---- Rest timer ----
        s.restRemaining?.let { rem ->
            Row(
                Modifier.fillMaxWidth().background(c.surface).border(1.dp, c.line).padding(horizontal = Spacing.gutter, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("REST", style = R.type.overline, color = c.textTertiary)
                    Text(Fmt.clock(rem), style = R.type.display, color = c.textPrimary, modifier = Modifier.semantics { contentDescription = "Rest remaining ${rem} seconds" })
                }
                SecondaryButton("−15", { vm.adjustRest(-15) })
                Spacer(Modifier.width(6.dp))
                SecondaryButton("+15", { vm.adjustRest(15) })
                Spacer(Modifier.width(6.dp))
                SecondaryButton("Skip", vm::skipRest)
            }
        }
    }

    // ---- Dialogs ----
    if (confirmFinish) {
        val remaining = s.totalSets - s.doneSets
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish workout?") },
            text = { Text(if (remaining > 0) "You have $remaining planned sets left. Unfinished exercises won't count against your progression." else "Nice work — everything is logged.") },
            confirmButton = { TextButton(onClick = { confirmFinish = false; vm.finish(onFinished) }) { Text("Finish") } },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Keep going") } },
        )
    }
    if (confirmDiscard) AlertDialog(
        onDismissRequest = { confirmDiscard = false },
        title = { Text("Discard this workout?") },
        text = { Text("All sets logged in this session will be deleted. This can't be undone.") },
        confirmButton = { TextButton(onClick = { confirmDiscard = false; vm.discard(onExit) }) { Text("Discard", color = c.critical) } },
        dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Cancel") } },
    )
    editing?.let { set -> EditSetDialog(set, x = ex?.exercise?.loadType?.tracksLoad == true, onSave = { w, r, rir -> vm.updateSet(set, w, r, rir); editing = null }, onDelete = { vm.deleteSet(set); editing = null }, onDismiss = { editing = null }) }
    if (substituting && ex != null) {
        SubstituteSheet("Substitute for today", remember(ex.row.exerciseId) { vm.substitutes(ex) }, onPick = { vm.substitute(ex, it.id); substituting = false }, onDismiss = { substituting = false })
    }
}

@Composable
private fun LoggedSetRow(label: String, set: SetLogEntity, tracksLoad: Boolean, timed: Boolean, onClick: () -> Unit) {
    val c = R.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (set.isWarmup) c.surfaceAlt else c.positive.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Text(label, style = R.type.label, color = if (set.isWarmup) c.textSecondary else c.positive)
        }
        Spacer(Modifier.width(Spacing.m))
        Text(
            (if (tracksLoad) "${Fmt.kg(set.weightKg)} kg × " else "") + "${set.reps}" + if (timed) " s" else " reps",
            style = R.type.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f),
        )
        set.rir?.let { Text("$it RIR", style = R.type.caption, color = c.textTertiary) }
        Spacer(Modifier.width(Spacing.s))
        Text("Edit", style = R.type.caption, color = c.accent)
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
                if (!set.isWarmup) { Spacer(Modifier.height(Spacing.s)); NumberField("RIR (optional)", rir, { rir = it.take(1) }, decimal = false) }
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
