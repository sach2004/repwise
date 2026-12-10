package com.repwise.app.ui.onboarding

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.core.designsystem.*
import com.repwise.app.domain.engine.DurationEstimator

@Composable
fun PlanRevealScreen(onContinue: () -> Unit, vm: PlanRevealViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val program = s.program?.program
    Column(Modifier.fillMaxSize().background(R.colors.bg).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.l)) {
            Text("Your plan", style = R.type.overline, color = R.colors.accent)
            Spacer(Modifier.height(Spacing.s))
            Text(program?.split?.label ?: "Building…", style = R.type.display, color = R.colors.textPrimary)
            if (program != null) {
                Text("${program.days.size} sessions a week · about ${program.sessionMinutes} min each", style = R.type.body, color = R.colors.textSecondary)
                SectionLabel("Why this plan")
                program.rationale.forEach { r ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(R.colors.accent))
                        Spacer(Modifier.padding(start = Spacing.m))
                        Text(r, style = R.type.body, color = R.colors.textPrimary)
                    }
                }
                SectionLabel("Your week")
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    program.days.forEach { d ->
                        RCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.name, style = R.type.headline, color = R.colors.textPrimary)
                                    Text(d.focus, style = R.type.caption, color = R.colors.textSecondary)
                                }
                                Pill("${DurationEstimator.minutes(d.exercises)} min")
                            }
                        }
                    }
                }
            }
            s.targets?.let { t ->
                SectionLabel("Daily nutrition targets")
                RCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBlock("${t.calories}", "kcal")
                        StatBlock("${t.proteinG} g", "protein", accent = true)
                        StatBlock("${t.carbsG} g", "carbs")
                        StatBlock("${t.fatG} g", "fat")
                    }
                    Spacer(Modifier.height(Spacing.m))
                    Text("Estimates — the Nutrition tab explains every number and lets you adjust them.", style = R.type.caption, color = R.colors.textTertiary)
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
        PrimaryButton("Start training", onContinue, Modifier.padding(Spacing.gutter), enabled = program != null)
    }
}
