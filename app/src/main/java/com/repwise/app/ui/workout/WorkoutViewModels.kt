package com.repwise.app.ui.workout

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.data.db.SessionEntity
import com.repwise.app.data.db.SessionExerciseEntity
import com.repwise.app.data.db.SetLogEntity
import com.repwise.app.data.prefs.AppSettings
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.ActiveProgram
import com.repwise.app.data.repo.ProgramRepository
import com.repwise.app.data.repo.SessionPlan
import com.repwise.app.data.repo.WorkoutRepository
import com.repwise.app.data.repo.WorkoutSummary
import com.repwise.app.domain.engine.ExerciseSelector
import com.repwise.app.domain.engine.OneRepMax
import com.repwise.app.domain.engine.SetResult
import com.repwise.app.domain.model.EnergyLevel
import com.repwise.app.domain.model.Readiness
import com.repwise.app.domain.model.SleepQuality
import com.repwise.app.domain.model.Soreness
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.model.Validation
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ---------------------------------------------------------------------------------------------
// Train tab
// ---------------------------------------------------------------------------------------------

data class TrainState(
    val profile: UserProfile? = null,
    val program: ActiveProgram? = null,
    val nextIndex: Int = 0,
    val completed: Int = 0,
    val inProgress: SessionEntity? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TrainViewModel @Inject constructor(
    private val store: SettingsStore,
    private val programs: ProgramRepository,
    workouts: WorkoutRepository,
) : ViewModel() {
    private val completed: Flow<Int> = programs.active.flatMapLatest { p -> if (p == null) flowOf(0) else programs.observeCompletedInProgram(p) }
    val state: StateFlow<TrainState> = combine(store.profile, programs.active, completed, workouts.inProgress) { prof, prog, done, active ->
        TrainState(prof, prog, if (prog == null) 0 else done % prog.program.days.size.coerceAtLeast(1), done, active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrainState())

    fun reshuffle() = viewModelScope.launch { store.currentProfile()?.let { programs.regenerate(it, reshuffle = true) } }

    fun substitutes(exerciseId: String): List<Exercise> {
        val p = state.value.profile ?: return emptyList()
        val e = ExerciseCatalog.get(exerciseId) ?: return emptyList()
        return ExerciseSelector(p, state.value.program?.program?.seed ?: 1).substitutes(e)
    }

    fun swap(dayIndex: Int, oldId: String, newId: String) = viewModelScope.launch { programs.replaceExercise(dayIndex, oldId, newId) }
}

// ---------------------------------------------------------------------------------------------
// Session preview
// ---------------------------------------------------------------------------------------------

data class PreviewState(
    val program: ActiveProgram? = null,
    val minutes: Int = 60,
    val sleep: SleepQuality? = null,
    val energy: EnergyLevel? = null,
    val soreness: Soreness? = null,
    val plan: SessionPlan? = null,
    val starting: Boolean = false,
) {
    val readiness: Readiness? get() = if (sleep != null && energy != null && soreness != null) Readiness(sleep, energy, soreness) else null
}

@HiltViewModel
class SessionPreviewViewModel @Inject constructor(
    private val store: SettingsStore,
    private val programs: ProgramRepository,
    private val workouts: WorkoutRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(PreviewState())
    val state = _state.asStateFlow()
    private var dayIndex = 0

    fun init(day: Int) {
        if (_state.value.program != null) return
        dayIndex = day
        viewModelScope.launch {
            val p = programs.activeNow() ?: return@launch
            val minutes = store.currentProfile()?.sessionMinutes ?: 60
            _state.update { it.copy(program = p, minutes = minutes) }
            refresh()
        }
    }

    fun setMinutes(m: Int) { _state.update { it.copy(minutes = m) }; refresh() }
    fun setSleep(v: SleepQuality) { _state.update { it.copy(sleep = v) }; refresh() }
    fun setEnergy(v: EnergyLevel) { _state.update { it.copy(energy = v) }; refresh() }
    fun setSoreness(v: Soreness) { _state.update { it.copy(soreness = v) }; refresh() }

    private fun refresh() = viewModelScope.launch {
        val s = _state.value
        val p = s.program ?: return@launch
        val plan = workouts.plan(p, dayIndex.coerceIn(0, p.program.days.lastIndex), s.minutes, s.readiness)
        _state.update { it.copy(plan = plan) }
    }

    fun start(onStarted: () -> Unit) {
        val s = _state.value
        val p = s.program ?: return
        _state.update { it.copy(starting = true) }
        viewModelScope.launch {
            workouts.startSession(p, dayIndex.coerceIn(0, p.program.days.lastIndex), s.minutes, s.readiness)
            onStarted()
        }
    }

    fun dayName(): String = _state.value.program?.program?.days?.getOrNull(dayIndex)?.name ?: ""
}

// ---------------------------------------------------------------------------------------------
// Live workout
// ---------------------------------------------------------------------------------------------

data class SetEditor(val weight: Double = 0.0, val reps: Int = 0, val rir: Int? = null)

data class ExerciseUi(
    val row: SessionExerciseEntity,
    val exercise: Exercise?,
    val warmups: List<SetLogEntity>,
    val sets: List<SetLogEntity>,
) {
    val name: String get() = exercise?.name ?: row.exerciseId
    val done: Boolean get() = row.skipped || (if (row.cardioMinutes > 0) sets.isNotEmpty() else sets.size >= row.targetSets)
}

data class ActiveState(
    val loading: Boolean = true,
    val session: SessionEntity? = null,
    val exercises: List<ExerciseUi> = emptyList(),
    val currentIndex: Int = 0,
    val editor: SetEditor = SetEditor(),
    val warmupMode: Boolean = false,
    val now: Long = System.currentTimeMillis(),
    val lastTime: List<SetResult> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val profile: UserProfile? = null,
) {
    val current: ExerciseUi? get() = exercises.getOrNull(currentIndex)
    val elapsedSec: Long
        get() = session?.let { s ->
            val pausedNow = s.pausedAt?.let { now - it } ?: 0
            ((now - s.startedAt - s.pausedTotalMs - pausedNow) / 1000).coerceAtLeast(0)
        } ?: 0
    val restRemaining: Long? get() = session?.restEndsAt?.let { ((it - now) / 1000).coerceAtLeast(0) }
    val totalSets: Int get() = exercises.filter { !it.row.skipped }.sumOf { if (it.row.cardioMinutes > 0) 1 else it.row.targetSets }
    val doneSets: Int get() = exercises.filter { !it.row.skipped }.sumOf { minOf(it.sets.size, if (it.row.cardioMinutes > 0) 1 else it.row.targetSets) }
}

class RestAlert @Inject constructor(@ApplicationContext private val context: Context) {
    fun fire(sound: Boolean, vibrate: Boolean) {
        if (vibrate) runCatching {
            val v: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1))
        }
        if (sound) runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tg.release() }, 600)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    private val workouts: WorkoutRepository,
    private val store: SettingsStore,
    private val alert: RestAlert,
) : ViewModel() {
    private val local = MutableStateFlow(ActiveState())
    private var alertedFor: Long? = null
    private var initialisedFor: Long? = null

    private val ticker = flow { while (true) { emit(System.currentTimeMillis()); delay(500) } }

    private val data = workouts.inProgress.flatMapLatest { s ->
        if (s == null) flowOf(Triple<SessionEntity?, List<SessionExerciseEntity>, List<SetLogEntity>>(null, emptyList(), emptyList()))
        else combine(workouts.observeSession(s.id), workouts.observeExercises(s.id), workouts.observeSets(s.id)) { a, b, c -> Triple(a, b, c) }
    }

    val state: StateFlow<ActiveState> = combine(data, local, ticker, store.app, store.profile) { (session, rows, sets), l, now, app, profile ->
        val ex = rows.map { r ->
            val mine = sets.filter { it.sessionExerciseId == r.id }
            ExerciseUi(r, ExerciseCatalog.get(r.exerciseId), mine.filter { it.isWarmup }, mine.filter { !it.isWarmup })
        }
        l.copy(loading = false, session = session, exercises = ex, now = now, settings = app, profile = profile)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ActiveState())

    init {
        // First load: jump to the first unfinished exercise and prefill its editor.
        viewModelScope.launch {
            state.first { !it.loading && it.session != null && it.exercises.isNotEmpty() }.let { s ->
                if (initialisedFor != s.session?.id) {
                    initialisedFor = s.session?.id
                    select(s.exercises.indexOfFirst { !it.done }.let { if (it < 0) 0 else it })
                }
            }
        }
        // Rest timer completion in the foreground.
        viewModelScope.launch {
            state.collect { s ->
                val ends = s.session?.restEndsAt ?: return@collect
                if (s.now >= ends && alertedFor != ends) {
                    alertedFor = ends
                    alert.fire(s.settings.restSound, s.settings.restVibrate)
                    s.session?.let { workouts.clearRest(it.id) }
                }
            }
        }
    }

    fun select(index: Int) {
        val s = state.value
        val ex = s.exercises.getOrNull(index) ?: return
        local.update { it.copy(currentIndex = index, editor = editorFor(ex), warmupMode = false, lastTime = emptyList()) }
        viewModelScope.launch {
            val last = workouts.lastPerformance(ex.row.exerciseId, s.session?.id ?: -1)
            local.update { if (it.currentIndex == index) it.copy(lastTime = last) else it }
        }
    }

    private fun editorFor(ex: ExerciseUi): SetEditor {
        val last = ex.sets.lastOrNull()
        return when {
            last != null -> SetEditor(last.weightKg, last.reps, last.rir)
            ex.row.cardioMinutes > 0 -> SetEditor(0.0, ex.row.cardioMinutes, null)
            else -> SetEditor(ex.row.suggestedKg ?: 0.0, ex.row.suggestedReps ?: ex.row.repMin, null)
        }
    }

    fun editWeight(delta: Double) = local.update { it.copy(editor = it.editor.copy(weight = (it.editor.weight + delta).coerceIn(0.0, 700.0))) }
    fun setWeight(w: Double) { if (Validation.isValidLoad(w)) local.update { it.copy(editor = it.editor.copy(weight = w)) } }
    fun editReps(delta: Int) = local.update { it.copy(editor = it.editor.copy(reps = (it.editor.reps + delta).coerceIn(0, 100))) }
    fun setRir(r: Int?) = local.update { it.copy(editor = it.editor.copy(rir = r)) }
    fun toggleWarmup() = local.update { it.copy(warmupMode = !it.warmupMode) }

    fun completeSet() {
        val s = state.value
        val ex = s.current ?: return
        val e = s.editor
        if (!Validation.isValidReps(e.reps) || e.reps == 0 || !Validation.isValidLoad(e.weight)) return
        val warm = s.warmupMode
        viewModelScope.launch {
            workouts.logSet(ex.row.id, e.weight, e.reps, if (warm) null else e.rir, warm)
            val session = s.session ?: return@launch
            val nowDone = ex.sets.size + (if (warm) 0 else 1)
            val exerciseFinished = !warm && nowDone >= ex.row.targetSets
            // Superset: move to the partner before resting.
            val partnerIndex = ex.row.supersetGroup?.let { g -> s.exercises.indexOfFirst { it.row.supersetGroup == g && it.row.id != ex.row.id } } ?: -1
            val partner = s.exercises.getOrNull(partnerIndex)
            when {
                warm -> workouts.startRest(session.id, 60)
                partner != null && !partner.done && partner.sets.size <= ex.sets.size -> select(partnerIndex)
                exerciseFinished -> {
                    workouts.startRest(session.id, ex.row.restSec.coerceAtLeast(60))
                    s.exercises.withIndex().firstOrNull { (i, x) -> i > s.currentIndex && !x.done }?.let { select(it.index) }
                }
                else -> workouts.startRest(session.id, ex.row.restSec)
            }
            local.update { it.copy(editor = it.editor.copy(rir = null)) }
        }
    }

    fun completeCardio() {
        val s = state.value
        val ex = s.current ?: return
        viewModelScope.launch { workouts.logSet(ex.row.id, 0.0, s.editor.reps.coerceAtLeast(1), null, false) }
    }

    fun updateSet(set: SetLogEntity, weight: Double, reps: Int, rir: Int?) {
        if (!Validation.isValidLoad(weight) || !Validation.isValidReps(reps)) return
        viewModelScope.launch { workouts.updateSet(set.copy(weightKg = weight, reps = reps, rir = rir)) }
    }

    fun deleteSet(set: SetLogEntity) = viewModelScope.launch { workouts.deleteSet(set.id) }
    fun skip(ex: ExerciseUi) = viewModelScope.launch {
        workouts.setSkipped(ex.row.id, !ex.row.skipped)
        if (!ex.row.skipped) state.value.exercises.withIndex().firstOrNull { (i, x) -> i > state.value.currentIndex && !x.done }?.let { select(it.index) }
    }
    fun toggleForm(ex: ExerciseUi) = viewModelScope.launch { workouts.setFormFlag(ex.row.id, !ex.row.formFlag) }

    fun substitutes(ex: ExerciseUi): List<Exercise> {
        val p = state.value.profile ?: return emptyList()
        val e = ex.exercise ?: return emptyList()
        return ExerciseSelector(p, 1).substitutes(e)
    }

    fun substitute(ex: ExerciseUi, newId: String) = viewModelScope.launch {
        workouts.substitute(ex.row.id, newId)
        delay(150)
        select(state.value.currentIndex)
    }

    fun pauseOrResume() = viewModelScope.launch {
        val s = state.value.session ?: return@launch
        if (s.pausedAt == null) workouts.pause(s.id) else workouts.resume(s.id)
    }

    fun adjustRest(delta: Int) = viewModelScope.launch { state.value.session?.let { workouts.adjustRest(it.id, delta) } }
    fun skipRest() = viewModelScope.launch { state.value.session?.let { workouts.clearRest(it.id) } }

    fun finish(onDone: (Long) -> Unit) = viewModelScope.launch {
        val s = state.value.session ?: return@launch
        workouts.finish(s.id)
        onDone(s.id)
    }

    fun discard(onDone: () -> Unit) = viewModelScope.launch {
        state.value.session?.let { workouts.discard(it.id) }
        onDone()
    }
}

// ---------------------------------------------------------------------------------------------
// Summary
// ---------------------------------------------------------------------------------------------

@HiltViewModel
class SummaryViewModel @Inject constructor(private val workouts: WorkoutRepository) : ViewModel() {
    private val _summary = MutableStateFlow<WorkoutSummary?>(null)
    val summary = _summary.asStateFlow()
    val inProgress = workouts.inProgress.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _session = MutableStateFlow<SessionEntity?>(null)
    val session = _session.asStateFlow()

    fun load(id: Long) = viewModelScope.launch {
        _summary.value = workouts.summary(id)
        _session.value = workouts.observeSession(id).first()
    }

    fun reopen(id: Long, then: () -> Unit) = viewModelScope.launch { workouts.reopen(id); then() }
}

// ---------------------------------------------------------------------------------------------
// Exercise detail
// ---------------------------------------------------------------------------------------------

data class ExerciseStats(val sessions: Int, val bestE1rm: Double, val bestWeight: Double, val last: List<SetResult>)

@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    private val workouts: WorkoutRepository,
    private val store: SettingsStore,
) : ViewModel() {
    private val _stats = MutableStateFlow<ExerciseStats?>(null)
    val stats = _stats.asStateFlow()
    val profile = store.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun load(id: String) = viewModelScope.launch {
        val h = workouts.history(id)
        val all = h.flatMap { it.working }
        _stats.value = ExerciseStats(h.size, OneRepMax.best(all), all.maxOfOrNull { it.weightKg } ?: 0.0, h.firstOrNull()?.working ?: emptyList())
    }

    fun toggleDislike(id: String) = viewModelScope.launch {
        val p = store.currentProfile() ?: return@launch
        store.saveProfile(p.copy(
            dislikedExerciseIds = if (id in p.dislikedExerciseIds) p.dislikedExerciseIds - id else p.dislikedExerciseIds + id,
            preferredExerciseIds = p.preferredExerciseIds - id,
        ))
    }

    fun togglePrefer(id: String) = viewModelScope.launch {
        val p = store.currentProfile() ?: return@launch
        store.saveProfile(p.copy(
            preferredExerciseIds = if (id in p.preferredExerciseIds) p.preferredExerciseIds - id else p.preferredExerciseIds + id,
            dislikedExerciseIds = p.dislikedExerciseIds - id,
        ))
    }
}
