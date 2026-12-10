package com.repwise.app.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.core.designsystem.*
import com.repwise.app.domain.engine.DurationEstimator
import com.repwise.app.domain.model.Program
import com.repwise.app.domain.nutrition.NutritionTargets
import com.repwise.app.ui.workout.ExerciseThumb

@Composable
fun PlanRevealScreen(onContinue: () -> Unit, vm: PlanRevealViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    PlanRevealContent(s.program?.program, s.targets, onContinue)
}

/**
 * The one orchestrated moment in onboarding: the plan assembles itself top to bottom, a beat apart,
 * so the user reads it in the order it was reasoned.
 */
@Composable
fun PlanRevealContent(program: Program?, targets: NutritionTargets?, onContinue: () -> Unit) {
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.l)) {
            Text("Your plan", style = R.type.label, color = c.accentInk, modifier = Modifier.reveal(0))
            Spacer(Modifier.height(Spacing.s))
            Text(program?.split?.label ?: "Building…", style = R.type.display, color = c.textPrimary, modifier = Modifier.reveal(1))
            if (program != null) {
                Text(
                    "${program.days.size} sessions a week, about ${program.sessionMinutes} minutes each.",
                    style = R.type.body, color = c.textSecondary, modifier = Modifier.reveal(2),
                )
                Spacer(Modifier.height(Spacing.xl))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    program.days.forEachIndexed { i, d ->
                        RCard(Modifier.reveal(3 + i)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.name, style = R.type.headline, color = c.textPrimary)
                                    Text(d.focus, style = R.type.caption, color = c.textSecondary)
                                }
                                Text("${DurationEstimator.minutes(d.exercises)} min", style = R.type.number, color = c.textPrimary)
                            }
                            Spacer(Modifier.height(Spacing.m))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                d.exercises.filter { !it.isCardio }.take(6).mapNotNull { ExerciseCatalog.get(it.exerciseId) }.forEach {
                                    ExerciseThumb(it, Modifier.size(40.dp), round = true)
                                }
                            }
                        }
                    }
                }
                val base = 3 + program.days.size
                SectionLabel("Why this plan", Modifier.reveal(base))
                program.rationale.forEachIndexed { i, r ->
                    Row(Modifier.padding(vertical = 5.dp).reveal(base + 1 + i)) {
                        Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(c.accent))
                        Spacer(Modifier.width(Spacing.m))
                        Text(r, style = R.type.body, color = c.textPrimary)
                    }
                }
                targets?.let { t ->
                    val tBase = base + 1 + program.rationale.size
                    SectionLabel("Daily food targets", Modifier.reveal(tBase))
                    RCard(Modifier.reveal(tBase + 1)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatBlock("${t.calories}", "kcal")
                            StatBlock("${t.proteinG} g", "protein", accent = true)
                            StatBlock("${t.carbsG} g", "carbs")
                            StatBlock("${t.fatG} g", "fat")
                        }
                        Spacer(Modifier.height(Spacing.m))
                        Text("Estimates. The Food tab explains every number and lets you change them.", style = R.type.caption, color = c.textTertiary)
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
        PrimaryButton("Start training", onContinue, Modifier.padding(Spacing.gutter), enabled = program != null)
    }
}

/** Fades and lifts an element into place, [index] beats after the screen appears. */
private fun Modifier.reveal(index: Int): Modifier = composed {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(620, delayMillis = 90 * index.coerceAtMost(14), easing = RMotion.emphasized)) }
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 28.dp.toPx()
    }
}
