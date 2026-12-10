package com.repwise.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.core.designsystem.*
import com.repwise.app.domain.model.*
import com.repwise.app.content.food.Allergen
import com.repwise.app.ui.common.ChipGroup
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.NumberField
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(onDone: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    BackHandler(enabled = f.step > 0) { vm.back() }
    Column(Modifier.fillMaxSize().background(R.colors.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        if (f.step > 0) {
            Row(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                LinearMeter(f.step / vm.lastStep.toFloat(), R.colors.accent, Modifier.weight(1f), height = 4.dp)
                Spacer(Modifier.padding(start = Spacing.m))
                Text("${f.step} of ${vm.lastStep}", style = R.type.caption, color = R.colors.textTertiary)
            }
        }
        AnimatedContent(f.step, transitionSpec = { fadeIn() togetherWith fadeOut() }, modifier = Modifier.weight(1f), label = "step") { step ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.l)) {
                when (step) {
                    0 -> Welcome()
                    1 -> AboutYou(f, vm)
                    2 -> Goals(f, vm)
                    3 -> Schedule(f, vm)
                    4 -> EquipmentStep(f, vm)
                    5 -> ExperienceStep(f, vm)
                    else -> Lifestyle(f, vm)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            if (f.step > 0) SecondaryButton("Back", vm::back)
            PrimaryButton(
                text = when { f.step == 0 -> "Get started"; f.step == vm.lastStep -> if (f.saving) "Building your plan…" else "Build my plan"; else -> "Continue" },
                onClick = { if (f.step == vm.lastStep) vm.finish(onDone) else vm.next() },
                enabled = vm.canContinue(f) && !f.saving,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StepTitle(title: String, why: String) {
    Text(title, style = R.type.title, color = R.colors.textPrimary)
    Spacer(Modifier.height(Spacing.s))
    Text(why, style = R.type.body, color = R.colors.textSecondary)
    Spacer(Modifier.height(Spacing.xl))
}

@Composable
private fun Welcome() {
    Spacer(Modifier.height(Spacing.xxl))
    Text("Repwise", style = R.type.display, color = R.colors.textPrimary)
    Spacer(Modifier.height(Spacing.m))
    Text("A training plan built around your goals, schedule and equipment — with clear demonstrations, smart progression and simple nutrition tracking.", style = R.type.body, color = R.colors.textSecondary)
    Spacer(Modifier.height(Spacing.xl))
    listOf(
        "What to do today" to "A coherent programme that adapts when life gets in the way.",
        "How to do it" to "Every exercise has an animated demonstration and cues.",
        "How much to lift" to "Weights go up only when your performance says so.",
        "What to eat" to "Explained calorie and protein targets, with Indian foods.",
    ).forEach { (t, b) ->
        Column(Modifier.padding(vertical = Spacing.s)) {
            Text(t, style = R.type.bodyStrong, color = R.colors.textPrimary)
            Text(b, style = R.type.body, color = R.colors.textSecondary)
        }
    }
    Spacer(Modifier.height(Spacing.xl))
    RCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lock, null, tint = R.colors.textSecondary)
            Spacer(Modifier.padding(start = Spacing.m))
            Text("Your data stays on this phone. Repwise has no account, no ads and no internet access.", style = R.type.caption, color = R.colors.textSecondary)
        }
    }
}

@Composable
private fun AboutYou(f: OnboardingForm, vm: OnboardingViewModel) {
    StepTitle("About you", "Used to estimate your calorie needs and pick sensible starting points. You can change any of this later.")
    NumberField("Age", f.age, { v -> vm.update { it.copy(age = v) } }, suffix = "years", decimal = false,
        error = if (f.age.isNotBlank() && !Validation.isValidAge(f.ageV)) "Enter an age between 16 and 90" else null)
    Spacer(Modifier.height(Spacing.m))
    NumberField("Height", f.height, { v -> vm.update { it.copy(height = v) } }, suffix = "cm",
        error = if (f.height.isNotBlank() && !Validation.isValidHeight(f.heightV)) "Enter a height between 120 and 230 cm" else null)
    Spacer(Modifier.height(Spacing.m))
    NumberField("Current weight", f.weight, { v -> vm.update { it.copy(weight = v) } }, suffix = "kg",
        error = if (f.weight.isNotBlank() && !Validation.isValidWeight(f.weightV)) "Enter a weight between 30 and 300 kg" else null)
    Spacer(Modifier.height(Spacing.m))
    NumberField("Target weight (optional)", f.target, { v -> vm.update { it.copy(target = v) } }, suffix = "kg",
        error = if (f.target.isNotBlank() && !Validation.isValidWeight(f.targetV)) "Enter a weight between 30 and 300 kg" else null)
    SectionLabel("Sex")
    SegmentedControl(Sex.entries, f.sex, { if (it == Sex.UNSPECIFIED) "Prefer not" else it.label }, { s -> vm.update { it.copy(sex = s) } })
    Spacer(Modifier.height(Spacing.s))
    Text("Only used in the resting-energy equation. \"Prefer not to say\" uses an average of both.", style = R.type.caption, color = R.colors.textTertiary)
}

@Composable
private fun Goals(f: OnboardingForm, vm: OnboardingViewModel) {
    StepTitle("Your goals", "Your main goal shapes rep ranges, weekly volume and nutrition. Extra goals add things like cardio.")
    SectionLabel("Main goal")
    ChipGroup(Goal.entries, { it == f.profile.primaryGoal }, { it.label }, { g -> vm.profile { it.copy(primaryGoal = g, secondaryGoals = it.secondaryGoals - g) } })
    SectionLabel("Also interested in (optional)")
    ChipGroup(Goal.entries.filter { it != f.profile.primaryGoal }, { it in f.profile.secondaryGoals }, { it.label }, { g ->
        vm.profile { p -> p.copy(secondaryGoals = if (g in p.secondaryGoals) p.secondaryGoals - g else p.secondaryGoals + g) }
    })
}

@Composable
private fun Schedule(f: OnboardingForm, vm: OnboardingViewModel) {
    val p = f.profile
    StepTitle("Your week", "How often and how long you can train decides the split. Missed days never break the plan — it simply moves to the next session.")
    SectionLabel("Days per week")
    SegmentedControl((1..6).toList(), p.daysPerWeek, { it.toString() }, vm::setDays)
    SectionLabel("Which days")
    ChipGroup((1..7).toList(), { it in p.trainingDays }, { Fmt.weekdayShort(it) }, vm::toggleDay)
    if (p.trainingDays.size != p.daysPerWeek) Text("Pick ${p.daysPerWeek} days.", style = R.type.caption, color = R.colors.caution)
    SectionLabel("Session length")
    ChipGroup(Validation.SESSION_MINUTES, { it == p.sessionMinutes }, { "$it min" }, { m -> vm.profile { it.copy(sessionMinutes = m) } })
    Spacer(Modifier.height(Spacing.s))
    Text("You can shorten any single session later — the plan adapts that day.", style = R.type.caption, color = R.colors.textTertiary)
    SectionLabel("Usual training time")
    SegmentedControl(TrainingTime.entries, p.trainingTime, { it.label }, { t -> vm.profile { it.copy(trainingTime = t) } })
}

@Composable
private fun EquipmentStep(f: OnboardingForm, vm: OnboardingViewModel) {
    val p = f.profile
    var custom by remember { mutableStateOf(false) }
    StepTitle("Where you train", "Exercises are only chosen if you have what they need. Bodyweight options are always available.")
    SegmentedControl(Location.entries, p.location, { it.label }, vm::setLocation)
    Spacer(Modifier.height(Spacing.m))
    Text(
        if (p.location == Location.GYM) "Assuming a typical commercial gym." else "Starting with dumbbells and bands — adjust below.",
        style = R.type.caption, color = R.colors.textSecondary,
    )
    Spacer(Modifier.height(Spacing.s))
    GhostButton(if (custom) "Hide equipment list" else "Customise equipment", { custom = !custom })
    AnimatedVisibility(custom) {
        ChipGroup(Equipment.entries.filter { it != Equipment.BODYWEIGHT }, { it in p.equipment }, { it.label }, { e ->
            vm.profile { it.copy(equipment = if (e in it.equipment) it.equipment - e else it.equipment + e) }
        })
    }
    SectionLabel("Cardio")
    ChipGroup(CardioPreference.entries, { it == p.cardioPreference }, { it.label }, { c -> vm.profile { it.copy(cardioPreference = c) } })
}

@Composable
private fun ExperienceStep(f: OnboardingForm, vm: OnboardingViewModel) {
    val p = f.profile
    var showSplit by remember { mutableStateOf(p.splitPreference != SplitPreference.AUTO) }
    StepTitle("Experience", "Sets how much volume you start with, how close to failure you train, and how technical the exercises are.")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Experience.entries.forEach { e ->
            ChoiceChip(e.label, e == p.experience, { vm.profile { it.copy(experience = e) } }, Modifier.fillMaxWidth(), sub = e.blurb)
        }
    }
    Spacer(Modifier.height(Spacing.s))
    GhostButton(if (showSplit) "Hide split preference" else "I have a preferred split", { showSplit = !showSplit })
    AnimatedVisibility(showSplit) {
        ChipGroup(SplitPreference.entries, { it == p.splitPreference }, { it.label }, { s -> vm.profile { it.copy(splitPreference = s) } })
    }
    SectionLabel("Anything to go easy on? (optional)")
    ChipGroup(Limitation.entries, { it in p.limitations }, { it.label }, { l ->
        vm.profile { it.copy(limitations = if (l in it.limitations) it.limitations - l else it.limitations + l) }
    })
    Spacer(Modifier.height(Spacing.s))
    Text("Repwise will avoid exercises that load these areas heavily. It can't diagnose or treat injuries — if something hurts, please see a qualified professional.", style = R.type.caption, color = R.colors.textTertiary)
}

@Composable
private fun Lifestyle(f: OnboardingForm, vm: OnboardingViewModel) {
    val p = f.profile
    StepTitle("Daily life & food", "Activity outside the gym is the biggest swing factor in calorie needs. Diet type filters food suggestions.")
    SectionLabel("Daily activity")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ActivityLevel.entries.forEach { a -> ChoiceChip(a.label, a == p.activityLevel, { vm.profile { it.copy(activityLevel = a) } }, Modifier.fillMaxWidth(), sub = a.description) }
    }
    SectionLabel("Typical sleep: ${p.sleepHours.roundToInt()} h")
    Slider(
        value = p.sleepHours.toFloat(), onValueChange = { v -> vm.profile { it.copy(sleepHours = v.roundToInt().toDouble()) } },
        valueRange = 4f..10f, steps = 5,
        colors = SliderDefaults.colors(thumbColor = R.colors.accent, activeTrackColor = R.colors.accent),
    )
    if (p.primaryGoal == Goal.FAT_LOSS) {
        SectionLabel("Rate of loss: ${p.weightLossRatePercent}% of body weight / week")
        SegmentedControl(listOf(0.25, 0.5, 0.75, 1.0), p.weightLossRatePercent, { "$it%" }, { r -> vm.profile { it.copy(weightLossRatePercent = r) } })
        Spacer(Modifier.height(Spacing.s))
        Text("0.5% is the default — slower loss keeps more muscle.", style = R.type.caption, color = R.colors.textTertiary)
    }
    SectionLabel("Diet")
    ChipGroup(DietType.entries, { it == p.dietType }, { it.label }, { d -> vm.profile { it.copy(dietType = d) } })
    SectionLabel("Allergies or foods to avoid (optional)")
    ChipGroup(Allergen.entries, { it.name in p.allergies }, { it.label }, { a ->
        vm.profile { it.copy(allergies = if (a.name in it.allergies) it.allergies - a.name else it.allergies + a.name) }
    })
}
