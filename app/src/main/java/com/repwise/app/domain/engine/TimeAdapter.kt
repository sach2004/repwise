package com.repwise.app.domain.engine

import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.domain.model.Prescription
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Estimates session length from a prescription list. */
object DurationEstimator {
    const val GENERAL_WARMUP_SEC = 300
    private const val SEC_PER_REP = 4
    private const val TRANSITION_SEC = 60
    private const val WARMUP_SET_SEC = 75

    fun workSec(pr: Prescription): Int = when {
        pr.timed -> (pr.repMin + pr.repMax) / 2
        else -> (((pr.repMin + pr.repMax) / 2.0) * SEC_PER_REP).roundToInt().coerceAtLeast(20)
    }

    fun seconds(list: List<Prescription>, includeGeneralWarmup: Boolean = true): Int {
        var total = if (includeGeneralWarmup && list.any { !it.isCardio }) GENERAL_WARMUP_SEC else 0
        val grouped = mutableSetOf<Int>()
        for (pr in list) {
            if (pr.isCardio) { total += pr.cardioMinutes * 60; continue }
            total += pr.warmupSets * WARMUP_SET_SEC
            val g = pr.supersetGroup
            if (g != null) {
                if (g in grouped) continue
                grouped += g
                val pair = list.filter { it.supersetGroup == g }
                val rounds = pair.maxOf { it.sets }
                val rest = pair.maxOf { it.restSec }
                total += rounds * (pair.sumOf { workSec(it) } + 20 * (pair.size - 1)) + (rounds - 1) * rest + TRANSITION_SEC
                continue
            }
            total += pr.sets * workSec(pr) + (pr.sets - 1) * pr.restSec + TRANSITION_SEC
        }
        return total
    }

    fun minutes(list: List<Prescription>): Int = ceil(seconds(list) / 60.0).toInt()
}

data class AdaptedSession(
    val exercises: List<Prescription>,
    val estimatedMinutes: Int,
    val changes: List<String>,
    val fits: Boolean,
)

/**
 * Fits a planned session into the available minutes by trimming the least important work first
 * (RESEARCH.md §1.6, §1.9). It never drops the priority-1 movements, never goes below two working
 * sets on them, never cuts rest below safe minimums, and always keeps a warm-up for the first lift.
 */
object TimeAdapter {

    fun fit(
        planned: List<Prescription>,
        minutes: Int,
        lookup: (String) -> Exercise? = { ExerciseCatalog.get(it) },
        name: (String) -> String = { lookup(it)?.name ?: it },
    ): AdaptedSession {
        val budget = minutes * 60
        var list = planned.toMutableList()
        val changes = mutableListOf<String>()
        fun over() = DurationEstimator.seconds(list) > budget

        if (!over()) {
            return AdaptedSession(list, DurationEstimator.minutes(list), changes, true)
        }

        // 1. Drop low-priority cardio finishers.
        list.filter { it.isCardio && it.priority >= 3 }.forEach {
            list.remove(it); changes += "Skipped the ${name(it.exerciseId).lowercase()} finisher"
        }
        // 1b. Shorten priority cardio.
        if (over()) list = list.map {
            if (it.isCardio && it.cardioMinutes > 10) { changes += "Cardio shortened to 10 min"; it.copy(cardioMinutes = 10) } else it
        }.toMutableList()

        // 2. Trim rest toward safe minimums.
        if (over()) {
            var trimmed = false
            list = list.map { pr ->
                val min = Prescriber.minRest(pr, lookup(pr.exerciseId))
                if (!pr.isCardio && pr.restSec > min) { trimmed = true; pr.copy(restSec = min) } else pr
            }.toMutableList()
            if (trimmed) changes += "Rest trimmed to the shorter end of each range"
        }

        // 3. Remove priority-4 work.
        removeByPriority(list, 4, changes, name, ::over)

        // 4. Priority-3 to two sets, then remove from the end.
        if (over()) reduceSets(list, 3, 2, changes, name)
        if (over()) supersetize(list, lookup, changes, name)
        removeByPriority(list, 3, changes, name, ::over)

        // 5. Priority-2 to two sets, then remove.
        if (over()) reduceSets(list, 2, 2, changes, name)
        if (over()) supersetize(list, lookup, changes, name)
        removeByPriority(list, 2, changes, name, ::over)

        // 6. Later warm-up ramps, then priority-1 down to two sets.
        if (over()) {
            val firstLoaded = list.indexOfFirst { it.warmupSets > 0 }
            list = list.mapIndexed { i, pr ->
                when {
                    i == firstLoaded && pr.warmupSets > 2 -> pr.copy(warmupSets = 2)
                    i != firstLoaded && pr.warmupSets > 0 -> pr.copy(warmupSets = 0)
                    else -> pr
                }
            }.toMutableList()
        }
        if (over()) reduceSets(list, 1, 2, changes, name)
        if (over()) supersetize(list, lookup, changes, name)

        val est = DurationEstimator.minutes(list)
        return AdaptedSession(list, est, netChanges(planned, list, name), est <= minutes)
    }

    /** Human-readable summary of what differs between the plan and the adapted session. */
    fun netChanges(planned: List<Prescription>, final: List<Prescription>, name: (String) -> String): List<String> = buildList {
        val finalById = final.associateBy { it.exerciseId }
        planned.forEach { p ->
            val f = finalById[p.exerciseId]
            when {
                f == null && p.isCardio -> add("Skipped the ${name(p.exerciseId).lowercase()} block")
                f == null -> add("Removed ${name(p.exerciseId)}")
                f.isCardio && f.cardioMinutes < p.cardioMinutes -> add("${name(p.exerciseId)} shortened to ${f.cardioMinutes} min")
                f.sets < p.sets -> add("${name(p.exerciseId)}: ${p.sets} → ${f.sets} sets")
            }
        }
        if (final.any { f -> planned.firstOrNull { it.exerciseId == f.exerciseId }?.let { f.restSec < it.restSec } == true }) {
            add("Rest trimmed to the shorter end of each range")
        }
        if (final.sumOf { it.warmupSets } < planned.filter { p -> finalById.containsKey(p.exerciseId) }.sumOf { it.warmupSets }) {
            add("Fewer warm-up sets on later lifts")
        }
        final.mapNotNull { it.supersetGroup }.distinct().forEach { g ->
            val pair = final.filter { it.supersetGroup == g }
            if (pair.size == 2) add("Superset: ${name(pair[0].exerciseId)} + ${name(pair[1].exerciseId)} (shared rest)")
        }
    }

    private fun removeByPriority(
        list: MutableList<Prescription>, priority: Int, changes: MutableList<String>,
        name: (String) -> String, over: () -> Boolean,
    ) {
        while (over()) {
            val idx = list.indexOfLast { it.priority == priority && !it.isCardio }
            if (idx < 0) return
            val removed = list.removeAt(idx)
            // Keep the partner of a broken superset as a straight set.
            removed.supersetGroup?.let { g ->
                list.replaceAll { if (it.supersetGroup == g) it.copy(supersetGroup = null) else it }
            }
            changes += "Removed ${name(removed.exerciseId)}"
        }
    }

    private fun reduceSets(list: MutableList<Prescription>, priority: Int, floor: Int, changes: MutableList<String>, name: (String) -> String) {
        for (i in list.indices) {
            val pr = list[i]
            if (pr.priority == priority && !pr.isCardio && pr.sets > floor) {
                list[i] = pr.copy(sets = floor)
                changes += "${name(pr.exerciseId)}: ${pr.sets} → $floor sets"
            }
        }
    }

    /**
     * Pairs exercises that share no primary muscle (e.g. a press with a row) so one rest period
     * serves both. Main lifts with long rests are never paired.
     */
    private fun supersetize(list: MutableList<Prescription>, lookup: (String) -> Exercise?, changes: MutableList<String>, name: (String) -> String) {
        var group = (list.mapNotNull { it.supersetGroup }.maxOrNull() ?: 0) + 1
        val free = list.indices.filter { list[it].supersetGroup == null && !list[it].isCardio && !list[it].isMainLift && !list[it].timed }
        val used = mutableSetOf<Int>()
        for (i in free) {
            if (i in used) continue
            val a = lookup(list[i].exerciseId) ?: continue
            val j = free.firstOrNull { it != i && it !in used && it > i &&
                lookup(list[it].exerciseId)?.let { b -> b.primary.none { m -> m in a.primary } && b.primary.none { m -> m in a.secondary } } == true
            } ?: continue
            used += i; used += j
            list[i] = list[i].copy(supersetGroup = group)
            list[j] = list[j].copy(supersetGroup = group)
            changes += "Paired ${name(list[i].exerciseId)} with ${name(list[j].exerciseId)} as a superset"
            group++
        }
        // Order: put each partner right after its first member.
        val ordered = mutableListOf<Prescription>()
        val placed = mutableSetOf<Int>()
        list.forEachIndexed { idx, pr ->
            if (idx in placed) return@forEachIndexed
            ordered += pr; placed += idx
            pr.supersetGroup?.let { g ->
                list.forEachIndexed { k, other -> if (k !in placed && other.supersetGroup == g) { ordered += other; placed += k } }
            }
        }
        list.clear(); list.addAll(ordered)
    }
}
