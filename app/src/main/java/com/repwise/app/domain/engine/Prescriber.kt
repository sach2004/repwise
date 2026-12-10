package com.repwise.app.domain.engine

import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.LoadType
import com.repwise.app.domain.model.Experience
import com.repwise.app.domain.model.Goal
import com.repwise.app.domain.model.Muscle
import com.repwise.app.domain.model.Prescription
import com.repwise.app.domain.model.UserProfile

/**
 * Turns an exercise + slot priority into sets, reps, effort and rest.
 * Values come from RESEARCH.md §1.2–1.6.
 */
object Prescriber {

    enum class GoalStyle { STRENGTH, HYPERTROPHY, CONDITIONING }

    fun style(p: UserProfile): GoalStyle = when {
        p.primaryGoal == Goal.STRENGTH -> GoalStyle.STRENGTH
        p.primaryGoal.isHypertrophyOriented || p.primaryGoal == Goal.ATHLETIC -> GoalStyle.HYPERTROPHY
        else -> GoalStyle.CONDITIONING
    }

    /** Weekly direct-set target range per tracked muscle. */
    fun weeklyTarget(p: UserProfile): Pair<Int, Int> {
        val base = when (p.experience) {
            Experience.BEGINNER -> 8 to 12
            Experience.INTERMEDIATE -> 10 to 16
            Experience.ADVANCED -> 12 to 20
        }
        return when (style(p)) {
            GoalStyle.HYPERTROPHY -> base
            GoalStyle.STRENGTH -> (base.first * 0.8).toInt() to base.second
            GoalStyle.CONDITIONING -> (base.first * 0.75).toInt() to (base.second * 0.85).toInt()
        }
    }

    fun prescribe(p: UserProfile, e: Exercise, priority: Int, isFirstLoadedCompound: Boolean, isMainLift: Boolean): Prescription {
        val st = style(p)
        val xp = p.experience
        if (e.motion.isometric) {
            return Prescription(e.id, sets = 2, repMin = 20, repMax = if (xp == Experience.BEGINNER) 40 else 60,
                rirMin = 1, rirMax = 2, restSec = 60, priority = priority, timed = true)
        }
        val compound = e.isCompound
        val sets = when {
            priority >= 4 -> 2
            isMainLift && st == GoalStyle.STRENGTH -> if (xp == Experience.BEGINNER) 3 else 4
            compound -> if (xp == Experience.ADVANCED && priority == 1) 4 else 3
            else -> if (xp == Experience.BEGINNER) 2 else 3
        }
        val (repMin, repMax) = when {
            st == GoalStyle.STRENGTH && isMainLift -> if (xp == Experience.BEGINNER) 5 to 8 else 3 to 6
            st == GoalStyle.STRENGTH && compound -> 6 to 10
            st == GoalStyle.HYPERTROPHY && compound -> if (e.loadType == LoadType.BODYWEIGHT) 6 to 15 else 6 to 10
            compound -> if (e.loadType == LoadType.BODYWEIGHT) 8 to 15 else 8 to 12
            st == GoalStyle.CONDITIONING -> 12 to 15
            else -> 10 to 15
        }
        val (rirMin, rirMax) = when (xp) {
            Experience.BEGINNER -> 2 to 3
            Experience.INTERMEDIATE -> if (compound) 1 to 3 else 1 to 2
            Experience.ADVANCED -> if (compound) 1 to 2 else 0 to 1
        }
        val lower = e.pattern in Exercise.LOWER_PATTERNS
        val rest = when {
            st == GoalStyle.STRENGTH && isMainLift -> 180
            compound && lower -> 150
            compound -> 120
            else -> 75
        }
        val warmups = when {
            !e.loadType.tracksLoad || !compound -> 0
            isFirstLoadedCompound -> if (xp == Experience.BEGINNER) 2 else 3
            priority == 1 -> 1
            else -> 0
        }
        return Prescription(
            exerciseId = e.id, sets = sets, repMin = repMin, repMax = repMax, rirMin = rirMin, rirMax = rirMax,
            restSec = rest, priority = priority, warmupSets = warmups, isMainLift = isMainLift,
        )
    }

    fun minRest(pr: Prescription, e: Exercise?): Int = when {
        pr.isMainLift && pr.repMax <= 6 -> 150
        e?.isCompound == true -> 90
        else -> 60
    }

    fun cardio(p: UserProfile, exerciseId: String): Prescription {
        val minutes = when (p.primaryGoal) {
            Goal.ENDURANCE -> 25
            Goal.FAT_LOSS -> 15
            else -> 10
        }
        val priority = if (p.primaryGoal == Goal.ENDURANCE) 2 else 4
        return Prescription(exerciseId, sets = 1, repMin = 0, repMax = 0, rirMin = 0, rirMax = 0, restSec = 0,
            priority = priority, cardioMinutes = minutes)
    }

    /** Weekly set equivalents per muscle: primary = 1, secondary = 0.5. */
    fun weeklySets(days: List<List<Prescription>>, lookup: (String) -> Exercise?): Map<Muscle, Double> {
        val out = mutableMapOf<Muscle, Double>()
        days.flatten().filter { !it.isCardio }.forEach { pr ->
            val e = lookup(pr.exerciseId) ?: return@forEach
            e.primary.forEach { out[it] = (out[it] ?: 0.0) + pr.sets }
            e.secondary.forEach { out[it] = (out[it] ?: 0.0) + pr.sets * 0.5 }
        }
        return out
    }
}
