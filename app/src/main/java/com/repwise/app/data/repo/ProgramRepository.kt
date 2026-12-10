package com.repwise.app.data.repo

import com.repwise.app.data.db.AppDatabase
import com.repwise.app.data.db.ProgramEntity
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.domain.engine.ProgramGenerator
import com.repwise.app.domain.model.Program
import com.repwise.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveProgram(val id: Long, val createdAt: Long, val program: Program)

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = true; allowStructuredMapKeys = true }

@Singleton
class ProgramRepository @Inject constructor(
    private val db: AppDatabase,
    private val store: SettingsStore,
) {
    private val dao = db.programDao()
    private val workouts = db.workoutDao()

    private fun decode(e: ProgramEntity) = runCatching {
        ActiveProgram(e.id, e.createdAt, AppJson.decodeFromString(Program.serializer(), e.json))
    }.getOrNull()

    val active: Flow<ActiveProgram?> = dao.observeActive().map { it?.let(::decode) }

    suspend fun activeNow(): ActiveProgram? = dao.active()?.let(::decode)

    /** Builds and activates a programme. [reshuffle] picks a new seed so exercise choices change. */
    suspend fun regenerate(profile: UserProfile, reshuffle: Boolean = false): ActiveProgram {
        val app = store.currentApp()
        val seed = if (reshuffle) app.programSeed + 1 else app.programSeed
        if (reshuffle) store.saveApp(app.copy(programSeed = seed))
        val program = ProgramGenerator().generate(profile, seed)
        val now = System.currentTimeMillis()
        val id = dao.replaceActive(ProgramEntity(createdAt = now, active = true, json = AppJson.encodeToString(Program.serializer(), program)))
        return ActiveProgram(id, now, program)
    }

    /** Permanently swaps an exercise in one programme day, keeping its sets/reps (user customisation). */
    suspend fun replaceExercise(dayIndex: Int, oldId: String, newId: String) {
        val current = activeNow() ?: return
        val days = current.program.days.map { d ->
            if (d.index != dayIndex || d.exercises.any { it.exerciseId == newId }) d
            else d.copy(exercises = d.exercises.map { if (it.exerciseId == oldId) it.copy(exerciseId = newId) else it })
        }
        val updated = current.program.copy(days = days)
        // Update in place: the programme id anchors the rotation and deload week count.
        val entity = dao.byId(current.id) ?: return
        dao.update(entity.copy(json = AppJson.encodeToString(Program.serializer(), updated)))
    }

    /** The programme is a rotation: the next day follows the number of completed sessions, whatever the weekday. */
    suspend fun nextDayIndex(p: ActiveProgram): Int = workouts.completedCount(p.id) % p.program.days.size.coerceAtLeast(1)

    fun observeCompletedInProgram(p: ActiveProgram): Flow<Int> = workouts.observeCompletedCount(p.id)
}
