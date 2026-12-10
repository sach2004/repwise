package com.repwise.app.domain.engine

import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.exercise.LoadType
import com.repwise.app.domain.model.Prescription
import kotlin.math.floor
import kotlin.math.roundToInt

/** One logged working set. */
data class SetResult(val weightKg: Double, val reps: Int, val rir: Int? = null, val isWarmup: Boolean = false)

/** All working sets of one exercise in one past session. */
data class ExerciseHistory(
    val sets: List<SetResult>,
    val prescribedSets: Int,
    val formFlag: Boolean = false,
    val sessionCompleted: Boolean = true,
) {
    val working: List<SetResult> get() = sets.filter { !it.isWarmup }
    /** The load used for most working sets (ties → heavier). */
    val workingWeight: Double?
        get() = working.groupingBy { it.weightKg }.eachCount().maxWithOrNull(compareBy({ it.value }, { it.key }))?.key
}

enum class ProgressionAction { CALIBRATE, INCREASE_LOAD, ADD_REPS, HOLD, REDUCE_LOAD, TRY_HARDER_VARIATION }

data class Suggestion(
    val action: ProgressionAction,
    val weightKg: Double?,
    val targetReps: Int,
    val reason: String,
)

object OneRepMax {
    /** Epley estimate, counting reps in reserve as reps you could have done. Reliable to ~12 reps. */
    fun epley(weightKg: Double, reps: Int, rir: Int? = null): Double {
        if (weightKg <= 0 || reps <= 0) return 0.0
        val effective = (reps + (rir ?: 0)).coerceAtMost(15)
        return if (effective == 1) weightKg else weightKg * (1 + effective / 30.0)
    }

    fun best(sets: List<SetResult>): Double = sets.filter { !it.isWarmup }.maxOfOrNull { epley(it.weightKg, it.reps, it.rir) } ?: 0.0
}

/**
 * Double progression (RESEARCH.md §1.8): add reps inside the range; add load only when every
 * working set reached the top of the range at the target effort with acceptable technique.
 */
object ProgressionEngine {

    fun roundTo(value: Double, step: Double): Double =
        if (step <= 0) value else (floor(value / step + 0.5) * step).let { (it * 100).roundToInt() / 100.0 }

    fun suggest(
        exercise: Exercise,
        pr: Prescription,
        last: ExerciseHistory?,
        previous: ExerciseHistory? = null,
        holdForReadiness: Boolean = false,
    ): Suggestion {
        val load = exercise.loadType.tracksLoad

        if (last == null || last.working.isEmpty()) {
            return if (load) Suggestion(
                ProgressionAction.CALIBRATE, exercise.calibrationStartKg, pr.repMin,
                "First time: start with ${fmt(exercise.calibrationStartKg)} kg and add weight each set until ${pr.repMin}–${pr.repMax} reps leaves about ${pr.rirMax} reps in the tank. Log that weight — it becomes your baseline.",
            ) else Suggestion(
                ProgressionAction.CALIBRATE, null, pr.repMin,
                "First time: do as many clean reps as you can up to ${pr.repMax}, stopping with ${pr.rirMax} in reserve.",
            )
        }

        val working = last.working
        val lowest = working.minOf { it.reps }
        val hitAllTop = working.size >= pr.sets && working.all { it.reps >= pr.repMax }
        val effortOk = working.mapNotNull { it.rir }.let { rirs -> rirs.isEmpty() || rirs.average() >= pr.rirMin - 0.5 }

        if (!load) {
            if (hitAllTop) {
                val harder = exercise.harderIds.firstOrNull()?.let { ExerciseCatalog.get(it) }
                return Suggestion(
                    ProgressionAction.TRY_HARDER_VARIATION, null, pr.repMax,
                    if (harder != null) "You hit ${pr.repMax} reps on every set. Try ${harder.name}, or slow the lowering to 3 seconds."
                    else "You hit ${pr.repMax} reps on every set. Slow the lowering to 3 seconds or add a pause to keep progressing.",
                )
            }
            return Suggestion(ProgressionAction.ADD_REPS, null, (lowest + 1).coerceIn(pr.repMin, pr.repMax),
                "Aim for one more rep on your weakest set.")
        }

        val weight = last.workingWeight ?: working.first().weightKg
        val step = exercise.loadIncrementKg

        when {
            !last.sessionCompleted -> return Suggestion(ProgressionAction.HOLD, weight, pr.repMin,
                "Last session wasn't finished, so repeat ${fmt(weight)} kg before progressing.")
            last.formFlag -> return Suggestion(ProgressionAction.HOLD, weight, pr.repMin,
                "You flagged your technique last time. Stay at ${fmt(weight)} kg and own every rep.")
            holdForReadiness -> return Suggestion(ProgressionAction.HOLD, weight, pr.repMin,
                "Low readiness today — keep ${fmt(weight)} kg and don't chase extra reps.")
        }

        if (hitAllTop && effortOk) {
            val next = roundTo(weight + step, step.coerceAtMost(2.5).coerceAtLeast(0.5))
            return Suggestion(ProgressionAction.INCREASE_LOAD, next, pr.repMin,
                "You hit ${pr.repMax} reps on all sets. Go up to ${fmt(next)} kg and aim for ${pr.repMin}+ reps.")
        }
        if (hitAllTop && !effortOk) {
            return Suggestion(ProgressionAction.HOLD, weight, pr.repMax,
                "Top of the range, but closer to failure than planned. Repeat ${fmt(weight)} kg until it feels easier.")
        }

        val belowNow = working.first().reps < pr.repMin
        val prevWeight = previous?.workingWeight
        val belowBefore = previous != null && prevWeight == weight && previous.working.firstOrNull()?.let { it.reps < pr.repMin } == true
        if (belowNow && belowBefore) {
            val reduced = roundTo(weight * 0.9, step.coerceAtMost(2.5).coerceAtLeast(0.5)).coerceAtLeast(0.0)
            return Suggestion(ProgressionAction.REDUCE_LOAD, reduced, pr.repMin,
                "Two sessions below ${pr.repMin} reps. Reset to ${fmt(reduced)} kg and build back up — this usually breaks a stall.")
        }
        if (lowest < pr.repMin) {
            return Suggestion(ProgressionAction.HOLD, weight, pr.repMin,
                "Stay at ${fmt(weight)} kg and aim for at least ${pr.repMin} reps on every set.")
        }
        val target = (lowest + 1).coerceAtMost(pr.repMax)
        return Suggestion(ProgressionAction.ADD_REPS, weight, target,
            "Same weight, aim for $target+ reps on each set.")
    }

    fun fmt(kg: Double): String = if (kg % 1.0 == 0.0) kg.toInt().toString() else "%.1f".format(kg).trimEnd('0').trimEnd('.')
}

/** Session-level adjustments: deloads, returning after a break, readiness. */
object AdaptationEngine {

    data class Context(
        val daysSinceLastWorkout: Int?,
        val completedSessionsInProgram: Int,
        val daysPerWeek: Int,
        val deloadEveryWeeks: Int,
        val readiness: com.repwise.app.domain.model.Readiness? = null,
        val recentLowReadinessCount: Int = 0,
    )

    data class Adjusted(
        val exercises: List<Prescription>,
        val loadMultiplier: Double,
        val isDeload: Boolean,
        val isReentry: Boolean,
        val holdProgression: Boolean,
        val notes: List<String>,
    )

    fun currentWeek(c: Context): Int = c.completedSessionsInProgram / c.daysPerWeek.coerceAtLeast(1)

    fun isPlannedDeload(c: Context): Boolean = c.deloadEveryWeeks > 0 && (currentWeek(c) + 1) % c.deloadEveryWeeks == 0 && currentWeek(c) > 0

    fun suggestReactiveDeload(c: Context): Boolean = c.recentLowReadinessCount >= 3

    fun adjust(planned: List<Prescription>, c: Context): Adjusted {
        var list = planned
        val notes = mutableListOf<String>()
        var mult = 1.0
        var hold = false
        val gap = c.daysSinceLastWorkout
        val reentry = gap != null && gap > 10
        val deload = isPlannedDeload(c)

        if (deload) {
            list = list.map { if (it.isCardio) it else it.copy(sets = ((it.sets + 1) / 2).coerceAtLeast(1), rirMin = it.rirMin + 2, rirMax = it.rirMax + 2) }
            notes += "Deload week: about half the sets and 2 more reps in reserve. Same exercises and weights — let your body catch up."
            hold = true
        } else if (reentry) {
            mult = if (gap!! > 21) 0.8 else 0.9
            list = list.map { if (it.isCardio || it.sets <= 2) it else it.copy(sets = it.sets - 1) }
            notes += "Welcome back — it's been $gap days. Loads are ${((1 - mult) * 100).roundToInt()}% lighter with one less set so you can ease back in."
            hold = true
        }

        c.readiness?.let { r ->
            if (r.isLow && !deload) {
                list = list.map { if (!it.isCardio && it.priority <= 2 && it.sets > 2) it.copy(sets = it.sets - 1) else it }
                notes += "You're not feeling great today, so main lifts have one less set and no progression. Showing up still counts."
                hold = true
            }
        }
        if (!deload && suggestReactiveDeload(c)) {
            notes += "You've reported low readiness in several recent sessions. Consider a lighter week — you can switch this session to deload volume."
        }
        return Adjusted(list, mult, deload, reentry, hold, notes)
    }
}
