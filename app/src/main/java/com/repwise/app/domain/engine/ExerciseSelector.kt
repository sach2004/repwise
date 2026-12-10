package com.repwise.app.domain.engine

import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.exercise.LoadType
import com.repwise.app.domain.model.Experience
import com.repwise.app.domain.model.Goal
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.domain.model.UserProfile

/** Chooses exercises for movement slots and finds substitutes. Deterministic for a given seed. */
class ExerciseSelector(
    private val profile: UserProfile,
    private val seed: Long,
    private val catalog: List<Exercise> = ExerciseCatalog.all,
) {
    private companion object {
        val LOADED_EQUIPMENT = setOf("DUMBBELLS", "BARBELL", "CABLE", "LAT_PULLDOWN", "ROW_MACHINE", "CHEST_PRESS_MACHINE", "LEG_PRESS", "SMITH_MACHINE", "KETTLEBELL")
    }

    fun isAvailable(e: Exercise): Boolean =
        profile.availableEquipment.containsAll(e.equipment)

    fun isAllowed(e: Exercise): Boolean =
        isAvailable(e) && e.id !in profile.dislikedExerciseIds && e.stress.none { it in profile.limitations }

    fun candidates(pattern: MovementPattern): List<Exercise> =
        catalog.filter { it.pattern == pattern && it.loadType != LoadType.CARDIO && isAllowed(it) }

    fun score(e: Exercise, priority: Int, usedThisWeek: Set<String>): Double {
        var s = 0.0
        if (e.id in profile.preferredExerciseIds) s += 10
        if (priority == 1 && e.isCompound) s += 3
        s -= when (profile.experience) {
            Experience.BEGINNER -> when (e.difficulty) { 3 -> 7.0; 2 -> 2.0; else -> 0.0 }
            Experience.INTERMEDIATE -> if (e.difficulty == 3) 1.0 else 0.0
            Experience.ADVANCED -> 0.0
        }
        if (profile.primaryGoal == Goal.STRENGTH && priority == 1 && e.loadType == LoadType.BARBELL) {
            s += if (profile.experience == Experience.BEGINNER) 2 else 5
        }
        // Loaded variations progress more measurably than bodyweight ones when equipment exists.
        val hasLoadedOptions = profile.availableEquipment.any { it.name in LOADED_EQUIPMENT }
        if ((e.loadType == LoadType.BODYWEIGHT || e.loadType == LoadType.BAND) && hasLoadedOptions && !e.motion.isometric) {
            s -= if (priority <= 2) 4 else 2
        }
        if (e.id in usedThisWeek) s -= 6
        // Stable, seed-dependent tie-breaker in [0, 1).
        s += ((e.id.hashCode().toLong() * 31 + seed).mod(1000L)) / 1000.0
        return s
    }

    /**
     * Picks an exercise for a slot. [occurrence] differentiates repeated day types (e.g. the second
     * Push day prefers a different press when a comparably good one exists).
     */
    fun pick(slot: Slot, usedToday: Set<String>, usedThisWeek: Set<String>, occurrence: Int): Exercise? {
        val patterns = listOfNotNull(slot.pattern, slot.fallback)
        for (pattern in patterns) {
            val ranked = candidates(pattern)
                .filter { it.id !in usedToday }
                .sortedByDescending { score(it, slot.priority, usedThisWeek) }
            if (ranked.isEmpty()) continue
            if (occurrence > 0 && ranked.size > 1) {
                val best = score(ranked[0], slot.priority, emptySet())
                val alt = ranked[occurrence % ranked.size]
                if (best - score(alt, slot.priority, emptySet()) <= 6.0) return alt
            }
            return ranked.first()
        }
        return null
    }

    /** Substitutes for [current]: same pattern first, then exercises sharing a primary muscle. */
    fun substitutes(current: Exercise, limit: Int = 8): List<Exercise> {
        val samePattern = catalog.filter { it.id != current.id && it.pattern == current.pattern && isAllowed(it) }
        val sameMuscle = catalog.filter {
            it.id != current.id && it.pattern != current.pattern && it.loadType != LoadType.CARDIO && isAllowed(it) &&
                it.primary.any { m -> m in current.primary }
        }
        val listed = (current.easierIds + current.harderIds).mapNotNull { ExerciseCatalog.get(it) }.filter { isAllowed(it) }
        return (samePattern.sortedBy { kotlin.math.abs(it.difficulty - current.difficulty) } + listed + sameMuscle)
            .distinctBy { it.id }
            .take(limit)
    }
}
