package com.repwise.app.ui.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.prefs.AppSettings
import com.repwise.app.data.prefs.ReminderSettings
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.BackupRepository
import com.repwise.app.data.repo.ImportResult
import com.repwise.app.data.repo.ProgramRepository
import com.repwise.app.domain.model.*
import com.repwise.app.notifications.ReminderScheduler
import com.repwise.app.ui.common.ChipGroup
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.NumberField
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val store: SettingsStore,
    private val backup: BackupRepository,
    private val reminders: ReminderScheduler,
    private val programs: ProgramRepository,
) : ViewModel() {
    val profile = store.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val app = store.app.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val reminderSettings = store.reminders.stateIn(viewModelScope, SharingStarted.Eagerly, ReminderSettings())
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    fun clearMessage() { _message.value = null }

    fun saveApp(a: AppSettings) = viewModelScope.launch { store.saveApp(a) }
    fun saveReminders(r: ReminderSettings) = viewModelScope.launch { store.saveReminders(r); reminders.rescheduleAll() }

    fun export(uri: android.net.Uri) = viewModelScope.launch {
        _message.value = if (backup.exportTo(uri)) "Backup saved." else "Couldn't save the backup."
    }

    fun import(uri: android.net.Uri) = viewModelScope.launch {
        _message.value = when (val r = backup.importFrom(uri)) {
            is ImportResult.Success -> { reminders.rescheduleAll(); "Restored ${r.sessions} workouts and ${r.foodLogs} food entries." }
            is ImportResult.Failure -> r.reason
        }
    }

    fun deleteAll(then: () -> Unit) = viewModelScope.launch {
        reminders.cancelAll()
        backup.deleteEverything()
        then()
    }

    /** Saves the profile and rebuilds the programme when anything that shapes training changed. */
    fun saveProfile(updated: UserProfile, then: () -> Unit) = viewModelScope.launch {
        if (Validation.problems(updated).isNotEmpty()) { _message.value = Validation.problems(updated).first(); return@launch }
        val old = store.currentProfile()
        store.saveProfile(updated)
        val trainingChanged = old == null || listOf<(UserProfile) -> Any?>(
            { it.daysPerWeek }, { it.sessionMinutes }, { it.primaryGoal }, { it.secondaryGoals }, { it.experience },
            { it.equipment }, { it.limitations }, { it.splitPreference }, { it.cardioPreference }, { it.dislikedExerciseIds }, { it.preferredExerciseIds },
        ).any { f -> f(old) != f(updated) }
        if (trainingChanged) programs.regenerate(updated)
        if (old?.trainingDays != updated.trainingDays) reminders.rescheduleAll()
        _message.value = if (trainingChanged) "Saved. Your programme was rebuilt — your history is kept." else "Saved."
        then()
    }
}

@Composable
fun ProfileScreen(onEditProfile: () -> Unit, onReminders: () -> Unit, onLearn: () -> Unit, onTargets: () -> Unit, onDeleted: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val p by vm.profile.collectAsStateWithLifecycle()
    val app by vm.app.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    var confirmImport by remember { mutableStateOf<android.net.Uri?>(null) }
    var deleteStep by remember { mutableStateOf(0) }
    val c = R.colors
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(vm::export) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> confirmImport = uri }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("You")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            p?.let { pr ->
                RCard(onClick = onEditProfile) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBlock("${pr.age}", "years")
                        StatBlock("${Fmt.kg(pr.heightCm)}", "cm")
                        StatBlock("${Fmt.kg(pr.weightKg)}", "kg")
                        StatBlock("${pr.daysPerWeek}×", "a week")
                    }
                    Spacer(Modifier.height(Spacing.m))
                    Text("${pr.primaryGoal.label}, ${pr.experience.label.lowercase()}, ${pr.sessionMinutes} min sessions", style = R.type.body, color = c.textSecondary)
                    Spacer(Modifier.height(Spacing.m))
                    Text("Edit profile and training setup", style = R.type.label, color = c.textPrimary)
                }
            }
            msg?.let {
                Spacer(Modifier.height(Spacing.s))
                RCard(onClick = vm::clearMessage, color = c.accentSoft) { Text(it, style = R.type.body, color = c.textPrimary) }
            }
            SectionLabel("Settings")
            RowGroup {
                ListRow("Edit profile", icon = Icons.Outlined.Person, onClick = onEditProfile)
                Divider()
                ListRow("Food targets", subtitle = "How they're calculated, and adjust them", icon = Icons.Outlined.Restaurant, onClick = onTargets)
                Divider()
                ListRow("Reminders", subtitle = "Workouts, meals, water, weigh-ins", icon = Icons.Outlined.Notifications, onClick = onReminders)
                Divider()
                ListRow("Learn", subtitle = "Short, evidence-based guides", icon = Icons.Outlined.Lightbulb, onClick = onLearn)
            }
            SectionLabel("During workouts")
            RowGroup {
                ToggleRow("Rest timer sound", app.restSound) { vm.saveApp(app.copy(restSound = it)) }
                Divider()
                ToggleRow("Rest timer vibration", app.restVibrate) { vm.saveApp(app.copy(restVibrate = it)) }
                Divider()
                ToggleRow("Keep screen on", app.keepScreenOn) { vm.saveApp(app.copy(keepScreenOn = it)) }
            }
            SectionLabel("Your data")
            RowGroup {
                ListRow("Export backup", subtitle = "A JSON file you control. It contains your health data.", icon = Icons.Outlined.Download, onClick = { exporter.launch("repwise-backup-${LocalDate.now()}.json") })
                Divider()
                ListRow("Restore from backup", subtitle = "Replaces all current data", icon = Icons.Outlined.Upload, onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
                Divider()
                ListRow("Delete all data", subtitle = "Profile, workouts, food logs, photos", icon = Icons.Outlined.DeleteForever, onClick = { deleteStep = 1 })
            }
            Text("Everything stays on this phone. Repwise has no internet permission, no account and no analytics.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = Spacing.m))
            SectionLabel("About")
            Text("Repwise 1.0. Training guidance is general information based on published research (see Learn). It isn't medical advice. Stop if anything hurts and see a qualified professional.", style = R.type.caption, color = c.textTertiary)
            Spacer(Modifier.height(Spacing.xl))
        }
    }
    confirmImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmImport = null },
            title = { Text("Restore this backup?") },
            text = { Text("All data currently in Repwise will be replaced by the backup. Progress photos aren't included in backups.") },
            confirmButton = { TextButton(onClick = { vm.import(uri); confirmImport = null }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirmImport = null }) { Text("Cancel") } },
        )
    }
    if (deleteStep > 0) AlertDialog(
        onDismissRequest = { deleteStep = 0 },
        title = { Text(if (deleteStep == 1) "Delete all data?" else "Are you sure?") },
        text = { Text(if (deleteStep == 1) "This permanently removes your profile, programme, workouts, food logs, measurements and photos from this phone. Export a backup first if you might want them later." else "This can't be undone.") },
        confirmButton = { TextButton(onClick = { if (deleteStep == 1) deleteStep = 2 else { deleteStep = 0; vm.deleteAll(onDeleted) } }) { Text(if (deleteStep == 1) "Continue" else "Delete everything", color = R.colors.critical) } },
        dismissButton = { TextButton(onClick = { deleteStep = 0 }) { Text("Cancel") } },
    )
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) {
    ListRow(title, subtitle = subtitle, onClick = { onChange(!checked) }, trailing = {
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = R.colors.selected, checkedThumbColor = R.colors.onSelected, checkedBorderColor = R.colors.selected,
                uncheckedTrackColor = R.colors.surfaceAlt, uncheckedThumbColor = R.colors.textTertiary, uncheckedBorderColor = R.colors.surfaceAlt,
            ),
        )
    })
}

@Composable
fun RemindersScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val r by vm.reminderSettings.collectAsStateWithLifecycle()
    val c = R.colors
    var picking by remember { mutableStateOf<Pair<Int, (Int) -> Unit>?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun enable(update: ReminderSettings) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        vm.saveReminders(update)
    }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Reminders", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            Text("All reminders are off by default. Turn on only what helps — you can change times or switch them off anytime.", style = R.type.body, color = c.textSecondary)
            SectionLabel("Training")
            ToggleRow("Workout reminder", r.workoutEnabled, "On your training days at ${Fmt.minuteOfDay(r.workoutTime)}. Skipped if you've already trained.") { on -> if (on) enable(r.copy(workoutEnabled = true)) else vm.saveReminders(r.copy(workoutEnabled = false)) }
            if (r.workoutEnabled) GhostButton("Change time", { picking = r.workoutTime to { t -> vm.saveReminders(r.copy(workoutTime = t)) } })
            SectionLabel("Nutrition")
            ToggleRow("Meal logging", r.mealsEnabled, "At ${r.mealTimes.joinToString { Fmt.minuteOfDay(it) }}") { on -> if (on) enable(r.copy(mealsEnabled = true)) else vm.saveReminders(r.copy(mealsEnabled = false)) }
            if (r.mealsEnabled) Row {
                r.mealTimes.forEachIndexed { i, t ->
                    GhostButton("Edit ${Fmt.minuteOfDay(t)}", { picking = t to { nt -> vm.saveReminders(r.copy(mealTimes = r.mealTimes.toMutableList().also { it[i] = nt }.sorted())) } })
                }
            }
            ToggleRow("Hydration", r.hydrationEnabled, "About every ${r.hydrationIntervalMin / 60.0} h between ${Fmt.minuteOfDay(r.hydrationStart)} and ${Fmt.minuteOfDay(r.hydrationEnd)}") { on -> if (on) enable(r.copy(hydrationEnabled = true)) else vm.saveReminders(r.copy(hydrationEnabled = false)) }
            if (r.hydrationEnabled) {
                SegmentedControl(listOf(90, 120, 150, 180), r.hydrationIntervalMin, { "${it / 60.0}h".replace(".0h", "h") }, { vm.saveReminders(r.copy(hydrationIntervalMin = it)) })
            }
            SectionLabel("Progress")
            ToggleRow("Weekly weigh-in", r.weighInEnabled, "${Fmt.weekdayShort(r.weighInDay)} at ${Fmt.minuteOfDay(r.weighInTime)}") { on -> if (on) enable(r.copy(weighInEnabled = true)) else vm.saveReminders(r.copy(weighInEnabled = false)) }
            if (r.weighInEnabled) ChipGroup((1..7).toList(), { it == r.weighInDay }, { Fmt.weekdayShort(it) }, { vm.saveReminders(r.copy(weighInDay = it)) })
            ToggleRow("Weekly summary", r.weeklySummaryEnabled, "${Fmt.weekdayShort(r.weeklySummaryDay)} at ${Fmt.minuteOfDay(r.weeklySummaryTime)}") { on -> if (on) enable(r.copy(weeklySummaryEnabled = true)) else vm.saveReminders(r.copy(weeklySummaryEnabled = false)) }
            Spacer(Modifier.height(Spacing.l))
            Text("Reminders use Android's battery-friendly scheduler, so they may arrive a few minutes late in battery-saving modes.", style = R.type.caption, color = c.textTertiary)
            Spacer(Modifier.height(Spacing.xl))
        }
    }
    picking?.let { (initial, onPick) ->
        val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text("Choose time") },
            text = { TimePicker(state = state) },
            confirmButton = { TextButton(onClick = { onPick(state.hour * 60 + state.minute); picking = null }) { Text("Set") } },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun EditProfileScreen(onBack: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val current by vm.profile.collectAsStateWithLifecycle()
    val base = current ?: return
    var p by remember(base) { mutableStateOf(base) }
    var age by remember(base) { mutableStateOf(base.age.toString()) }
    var height by remember(base) { mutableStateOf(Fmt.kg(base.heightCm)) }
    var weight by remember(base) { mutableStateOf(Fmt.kg(base.weightKg)) }
    var target by remember(base) { mutableStateOf(base.targetWeightKg?.let { Fmt.kg(it) } ?: "") }
    val c = R.colors
    val candidate = p.copy(
        age = Validation.parseInt(age) ?: -1, heightCm = Validation.parseDecimal(height) ?: -1.0,
        weightKg = Validation.parseDecimal(weight) ?: -1.0, targetWeightKg = Validation.parseDecimal(target),
    )
    val problems = Validation.problems(candidate)
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Edit profile", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            SectionLabel("About you")
            NumberField("Age", age, { age = it }, decimal = false, suffix = "years")
            NumberField("Height", height, { height = it }, suffix = "cm")
            NumberField("Weight", weight, { weight = it }, suffix = "kg")
            NumberField("Target weight (optional)", target, { target = it }, suffix = "kg")
            Spacer(Modifier.height(Spacing.s))
            SegmentedControl(Sex.entries, p.sex, { if (it == Sex.UNSPECIFIED) "Prefer not" else it.label }, { p = p.copy(sex = it) })
            SectionLabel("Goal")
            ChipGroup(Goal.entries, { it == p.primaryGoal }, { it.label }, { g -> p = p.copy(primaryGoal = g, secondaryGoals = p.secondaryGoals - g) })
            SectionLabel("Experience")
            SegmentedControl(Experience.entries, p.experience, { it.label }, { p = p.copy(experience = it) })
            SectionLabel("Training days")
            ChipGroup((1..7).toList(), { it in p.trainingDays }, { Fmt.weekdayShort(it) }, { d ->
                val set = if (d in p.trainingDays) p.trainingDays - d else p.trainingDays + d
                if (set.size in 1..6) p = p.copy(trainingDays = set, daysPerWeek = set.size)
            })
            Text("${p.daysPerWeek} days a week", style = R.type.caption, color = c.textSecondary)
            SectionLabel("Session length")
            ChipGroup(Validation.SESSION_MINUTES, { it == p.sessionMinutes }, { "$it min" }, { p = p.copy(sessionMinutes = it) })
            SectionLabel("Split")
            ChipGroup(SplitPreference.entries, { it == p.splitPreference }, { it.label }, { p = p.copy(splitPreference = it) })
            SectionLabel("Location & equipment")
            SegmentedControl(Location.entries, p.location, { it.label }, { l -> p = p.copy(location = l, equipment = if (l == Location.GYM) Equipment.FULL_GYM else Equipment.HOME_DEFAULT) })
            Spacer(Modifier.height(Spacing.s))
            ChipGroup(Equipment.entries.filter { it != Equipment.BODYWEIGHT }, { it in p.equipment }, { it.label }, { e -> p = p.copy(equipment = if (e in p.equipment) p.equipment - e else p.equipment + e) })
            SectionLabel("Cardio")
            ChipGroup(CardioPreference.entries, { it == p.cardioPreference }, { it.label }, { p = p.copy(cardioPreference = it) })
            SectionLabel("Go easy on")
            ChipGroup(Limitation.entries, { it in p.limitations }, { it.label }, { l -> p = p.copy(limitations = if (l in p.limitations) p.limitations - l else p.limitations + l) })
            SectionLabel("Daily activity")
            ChipGroup(ActivityLevel.entries, { it == p.activityLevel }, { it.label }, { p = p.copy(activityLevel = it) })
            if (p.primaryGoal == Goal.FAT_LOSS) {
                SectionLabel("Weight-loss rate")
                SegmentedControl(listOf(0.25, 0.5, 0.75, 1.0), p.weightLossRatePercent, { "$it%" }, { p = p.copy(weightLossRatePercent = it) })
            }
            SectionLabel("Diet")
            ChipGroup(DietType.entries, { it == p.dietType }, { it.label }, { p = p.copy(dietType = it) })
            if (p.dislikedExerciseIds.isNotEmpty()) {
                SectionLabel("Avoided exercises")
                ChipGroup(p.dislikedExerciseIds.toList(), { true }, { com.repwise.app.content.exercise.ExerciseCatalog.get(it)?.name ?: it }, { id -> p = p.copy(dislikedExerciseIds = p.dislikedExerciseIds - id) })
                Text("Tap to stop avoiding.", style = R.type.caption, color = c.textTertiary)
            }
            if (problems.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.m))
                problems.forEach { Text(it, style = R.type.caption, color = c.critical) }
            }
            Spacer(Modifier.height(Spacing.l))
            Text("Changing goal, days, session length, experience or equipment rebuilds your programme. Your workout history and records are kept.", style = R.type.caption, color = c.textTertiary)
            Spacer(Modifier.height(Spacing.xl))
        }
        PrimaryButton("Save", { vm.saveProfile(candidate, onBack) }, Modifier.padding(Spacing.gutter).navigationBarsPadding(), enabled = problems.isEmpty())
    }
}
