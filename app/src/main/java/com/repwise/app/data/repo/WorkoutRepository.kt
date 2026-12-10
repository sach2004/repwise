package com.repwise.app.data.repo

import androidx.room.withTransaction
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.data.db.AppDatabase
import com.repwise.app.data.db.SessionEntity
import com.repwise.app.data.db.SessionExerciseEntity
import com.repwise.app.data.db.SessionStatus
import com.repwise.app.data.db.SetLogEntity
import com.repwise.app.data.db.SetWithExercise
import com.repwise.app.domain.engine.AdaptationEngine
import com.repwise.app.domain.engine.ExerciseHistory
import com.repwise.app.domain.engine.ProgressionEngine
import com.repwise.app.domain.engine.SetResult
import com.repwise.app.domain.engine.TimeAdapter
import com.repwise.app.domain.model.Prescription
import com.repwise.app.domain.model.Readiness
import com.repwise.app.domain.progress.Records
import com.repwise.app.notifications.RestTimerScheduler
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SessionPlan(
    val exercises: List<Prescription>,
    val estimatedMinutes: Int,
    val changes: List<String>,
    val adaptationNotes: List<String>,
    val isDeload: Boolean,
)

data class WorkoutSummary(
    val sessionId: Long,
    val dayName: String,
    val minutes: Int,
    val workingSets: Int,
    val volumeKg: Double,
    val exercisesDone: Int,
    val prs: List<Pair<String, Records.Pr>>,
    val nextSuggestions: List<Pair<String, String>>,
)

@Singleton
class WorkoutRepository @Inject constructor(
    private val db: AppDatabase,
    private val restTimer: RestTimerScheduler,
) {
    private val dao = db.workoutDao()

    val inProgress: Flow<SessionEntity?> = dao.observeInProgress()
    val completedSessions: Flow<List<SessionEntity>> = dao.observeCompleted()
    val allCompletedSets: Flow<List<SetWithExercise>> = dao.observeAllCompletedSets()

    fun observeSession(id: Long) = dao.observeSession(id)
    fun observeExercises(sessionId: Long) = dao.observeExercises(sessionId)
    fun observeSets(sessionId: Long) = dao.observeSetsForSession(sessionId)

    private suspend fun context(program: ActiveProgram, readiness: Readiness?): AdaptationEngine.Context {
        val last = dao.lastCompleted()
        val days = last?.let { TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - (it.endedAt ?: it.startedAt)).toInt() }
        val recentLows = dao.recentCompleted(4).count { it.lowReadiness }
        return AdaptationEngine.Context(
            daysSinceLastWorkout = days,
            completedSessionsInProgram = dao.completedCount(program.id),
            daysPerWeek = program.program.days.size,
            deloadEveryWeeks = program.program.deloadEveryWeeks,
            readiness = readiness,
            recentLowReadinessCount = recentLows,
        )
    }

    /** Preview of what today's session will look like for the chosen time and readiness. */
    suspend fun plan(program: ActiveProgram, dayIndex: Int, minutes: Int, readiness: Readiness?): SessionPlan {
        val day = program.program.days[dayIndex]
        val fitted = TimeAdapter.fit(day.exercises, minutes)
        val adj = AdaptationEngine.adjust(fitted.exercises, context(program, readiness))
        return SessionPlan(adj.exercises, fitted.estimatedMinutes, fitted.changes, adj.notes, adj.isDeload)
    }

    /** History of an exercise grouped by session, newest first. */
    suspend fun history(exerciseId: String, excludeSessionId: Long = -1): List<ExerciseHistory> =
        dao.historyFor(exerciseId, excludeSessionId).groupBy { it.sessionId }.values.map { rows ->
            ExerciseHistory(
                sets = rows.map { SetResult(it.weightKg, it.reps, it.rir, it.isWarmup) },
                prescribedSets = rows.first().targetSets,
                formFlag = rows.first().formFlag,
                sessionCompleted = rows.count { !it.isWarmup } >= rows.first().targetSets,
            )
        }

    suspend fun startSession(program: ActiveProgram, dayIndex: Int, minutes: Int, readiness: Readiness?): Long {
        dao.inProgress()?.let { return it.id }
        val day = program.program.days[dayIndex]
        val ctx = context(program, readiness)
        val fitted = TimeAdapter.fit(day.exercises, minutes)
        val adj = AdaptationEngine.adjust(fitted.exercises, ctx)
        return db.withTransaction {
            val sessionId = dao.insertSession(
                SessionEntity(
                    programId = program.id, dayIndex = dayIndex, dayName = day.name, startedAt = System.currentTimeMillis(),
                    plannedMinutes = minutes, readinessScore = readiness?.score, lowReadiness = readiness?.isLow == true,
                    deload = adj.isDeload, reentry = adj.isReentry,
                    notes = (fitted.changes + adj.notes).joinToString("\n").ifBlank { null },
                ),
            )
            val rows = adj.exercises.mapIndexed { i, pr -> buildRow(sessionId, i, pr, adj.holdProgression, adj.loadMultiplier) }
            dao.insertExercises(rows)
            sessionId
        }
    }

    private suspend fun buildRow(sessionId: Long, position: Int, pr: Prescription, hold: Boolean, mult: Double): SessionExerciseEntity {
        val ex = ExerciseCatalog.get(pr.exerciseId)
        val hist = history(pr.exerciseId)
        val sug = if (ex == null || pr.isCardio) null else ProgressionEngine.suggest(ex, pr, hist.getOrNull(0), hist.getOrNull(1), hold)
        val kg = sug?.weightKg?.let { w ->
            if (mult < 1.0 && ex != null) ProgressionEngine.roundTo(w * mult, ex.loadIncrementKg.coerceAtMost(2.5).coerceAtLeast(0.5)) else w
        }
        return SessionExerciseEntity(
            sessionId = sessionId, position = position, exerciseId = pr.exerciseId, targetSets = pr.sets,
            repMin = pr.repMin, repMax = pr.repMax, rirMin = pr.rirMin, rirMax = pr.rirMax, restSec = pr.restSec,
            priority = pr.priority, warmupSets = pr.warmupSets, timed = pr.timed, cardioMinutes = pr.cardioMinutes,
            supersetGroup = pr.supersetGroup, suggestedKg = kg, suggestedReps = sug?.targetReps, suggestion = sug?.reason,
        )
    }

    suspend fun logSet(sessionExerciseId: Long, weightKg: Double, reps: Int, rir: Int?, warmup: Boolean): Long {
        val sessionId = dao.exercise(sessionExerciseId)?.sessionId ?: return -1
        val index = dao.setsForSession(sessionId).count { it.sessionExerciseId == sessionExerciseId && it.isWarmup == warmup } + 1
        return dao.insertSet(SetLogEntity(sessionExerciseId = sessionExerciseId, setIndex = index, weightKg = weightKg, reps = reps, rir = rir, isWarmup = warmup, completedAt = System.currentTimeMillis()))
    }

    suspend fun updateSet(s: SetLogEntity) = dao.updateSet(s)
    suspend fun deleteSet(id: Long) = dao.deleteSet(id)

    suspend fun setSkipped(exId: Long, skipped: Boolean) { dao.exercise(exId)?.let { dao.updateExercise(it.copy(skipped = skipped)) } }
    suspend fun setFormFlag(exId: Long, flag: Boolean) { dao.exercise(exId)?.let { dao.updateExercise(it.copy(formFlag = flag)) } }

    suspend fun substitute(exId: Long, newExerciseId: String) {
        val row = dao.exercise(exId) ?: return
        val ex = ExerciseCatalog.get(newExerciseId) ?: return
        val pr = Prescription(newExerciseId, row.targetSets, row.repMin, row.repMax, row.rirMin, row.rirMax, row.restSec, row.priority, warmupSets = if (ex.isCompound && ex.loadType.tracksLoad) row.warmupSets.coerceAtLeast(1) else 0, timed = ex.motion.isometric)
        val hist = history(newExerciseId)
        val sug = ProgressionEngine.suggest(ex, pr, hist.getOrNull(0), hist.getOrNull(1))
        dao.updateExercise(
            row.copy(
                exerciseId = newExerciseId, substitutedFrom = row.substitutedFrom ?: row.exerciseId, warmupSets = pr.warmupSets,
                timed = pr.timed, suggestedKg = sug.weightKg, suggestedReps = sug.targetReps, suggestion = sug.reason, skipped = false,
            ),
        )
    }

    suspend fun pause(sessionId: Long) { dao.session(sessionId)?.let { if (it.pausedAt == null) dao.updateSession(it.copy(pausedAt = System.currentTimeMillis(), restEndsAt = null)) }; restTimer.cancel() }
    suspend fun resume(sessionId: Long) {
        dao.session(sessionId)?.let { s ->
            val p = s.pausedAt ?: return
            dao.updateSession(s.copy(pausedAt = null, pausedTotalMs = s.pausedTotalMs + (System.currentTimeMillis() - p)))
        }
    }

    suspend fun startRest(sessionId: Long, seconds: Int) {
        val ends = System.currentTimeMillis() + seconds * 1000L
        dao.session(sessionId)?.let { dao.updateSession(it.copy(restEndsAt = ends)) }
        restTimer.schedule(seconds)
    }

    suspend fun adjustRest(sessionId: Long, deltaSec: Int) {
        dao.session(sessionId)?.let { s ->
            val ends = (s.restEndsAt ?: return) + deltaSec * 1000L
            val remaining = ((ends - System.currentTimeMillis()) / 1000).toInt()
            if (remaining <= 0) { clearRest(sessionId); return }
            dao.updateSession(s.copy(restEndsAt = ends))
            restTimer.schedule(remaining)
        }
    }

    suspend fun clearRest(sessionId: Long) {
        dao.session(sessionId)?.let { dao.updateSession(it.copy(restEndsAt = null)) }
        restTimer.cancel()
    }

    suspend fun finish(sessionId: Long): WorkoutSummary? {
        val s = dao.session(sessionId) ?: return null
        val now = System.currentTimeMillis()
        val pausedExtra = s.pausedAt?.let { now - it } ?: 0
        dao.updateSession(s.copy(status = SessionStatus.COMPLETED, endedAt = now, restEndsAt = null, pausedAt = null, pausedTotalMs = s.pausedTotalMs + pausedExtra))
        restTimer.cancel()
        return summary(sessionId)
    }

    suspend fun summary(sessionId: Long): WorkoutSummary? {
        val s = dao.session(sessionId) ?: return null
        val exercises = dao.exercises(sessionId)
        val sets = dao.setsForSession(sessionId)
        val working = sets.filter { !it.isWarmup }
        val prs = mutableListOf<Pair<String, Records.Pr>>()
        val next = mutableListOf<Pair<String, String>>()
        for (e in exercises) {
            val mine = sets.filter { it.sessionExerciseId == e.id }.map { SetResult(it.weightKg, it.reps, it.rir, it.isWarmup) }
            if (mine.none { !it.isWarmup }) continue
            val name = ExerciseCatalog.get(e.exerciseId)?.name ?: e.exerciseId
            val previous = dao.historyFor(e.exerciseId, sessionId).map { SetResult(it.weightKg, it.reps, it.rir, it.isWarmup) }
            Records.newRecords(e.exerciseId, mine, previous).forEach { prs += name to it }
            val ex = ExerciseCatalog.get(e.exerciseId) ?: continue
            val pr = Prescription(e.exerciseId, e.targetSets, e.repMin, e.repMax, e.rirMin, e.rirMax, e.restSec, e.priority)
            val h = ExerciseHistory(mine, e.targetSets, e.formFlag, mine.count { !it.isWarmup } >= e.targetSets)
            next += name to ProgressionEngine.suggest(ex, pr, h).reason
        }
        val end = s.endedAt ?: System.currentTimeMillis()
        val minutes = ((end - s.startedAt - s.pausedTotalMs) / 60000).toInt().coerceAtLeast(1)
        return WorkoutSummary(
            sessionId, s.dayName, minutes, working.size, Records.volume(working.map { SetResult(it.weightKg, it.reps) }),
            exercises.count { e -> sets.any { it.sessionExerciseId == e.id && !it.isWarmup } },
            prs.distinctBy { it.first + it.second.kind }, next,
        )
    }

    suspend fun discard(sessionId: Long) { restTimer.cancel(); dao.deleteSession(sessionId) }

    /** Re-opens a finished session — the safety net for accidentally tapping "Finish". */
    suspend fun reopen(sessionId: Long) {
        if (dao.inProgress() != null) return
        dao.session(sessionId)?.let { dao.updateSession(it.copy(status = SessionStatus.IN_PROGRESS, endedAt = null)) }
    }

    suspend fun lastPerformance(exerciseId: String, excludeSessionId: Long): List<SetResult> =
        history(exerciseId, excludeSessionId).firstOrNull()?.working ?: emptyList()
}
