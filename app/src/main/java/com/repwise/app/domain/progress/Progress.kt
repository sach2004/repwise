package com.repwise.app.domain.progress

import com.repwise.app.domain.engine.OneRepMax
import com.repwise.app.domain.engine.SetResult
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Weekly consistency streaks (RESEARCH.md §3.3): a week "counts" when the planned number of
 * sessions was completed. Rest days never matter, the current week never breaks a streak while it
 * is still in progress, and paused weeks (illness, travel) are skipped without breaking it.
 */
object StreakCalculator {
    data class Streaks(val current: Int, val longest: Int, val thisWeekDone: Int, val thisWeekTarget: Int)

    fun weekStart(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun compute(workoutDates: List<LocalDate>, perWeekTarget: Int, pausedWeeks: Set<LocalDate>, today: LocalDate): Streaks {
        val target = perWeekTarget.coerceAtLeast(1)
        val counts = workoutDates.groupingBy { weekStart(it) }.eachCount()
        val thisWeek = weekStart(today)
        val doneThisWeek = counts[thisWeek] ?: 0

        fun met(w: LocalDate) = (counts[w] ?: 0) >= target

        var current = if (met(thisWeek)) 1 else 0
        var w = thisWeek.minusWeeks(1)
        val earliest = counts.keys.minOrNull() ?: thisWeek
        while (!w.isBefore(earliest)) {
            when {
                w in pausedWeeks -> {}
                met(w) -> current++
                else -> break
            }
            w = w.minusWeeks(1)
        }

        var longest = 0
        var run = 0
        var cursor = earliest
        while (!cursor.isAfter(thisWeek)) {
            when {
                cursor in pausedWeeks -> {}
                met(cursor) -> { run++; longest = maxOf(longest, run) }
                cursor == thisWeek -> {}
                else -> run = 0
            }
            cursor = cursor.plusWeeks(1)
        }
        return Streaks(current, maxOf(longest, current), doneThisWeek, target)
    }
}

/** Personal records, from logged working sets. */
object Records {
    data class Pr(val exerciseId: String, val kind: Kind, val value: Double, val weightKg: Double, val reps: Int)
    enum class Kind(val label: String) { E1RM("Estimated 1RM"), HEAVIEST("Heaviest weight"), REPS_AT_WEIGHT("Most reps") }

    /**
     * New records set by [session] compared with all [previous] sets of the same exercise.
     * The first ever session sets a baseline and is not reported as a PR.
     */
    fun newRecords(exerciseId: String, session: List<SetResult>, previous: List<SetResult>): List<Pr> {
        val work = session.filter { !it.isWarmup && it.reps > 0 }
        val prev = previous.filter { !it.isWarmup && it.reps > 0 }
        if (work.isEmpty() || prev.isEmpty()) return emptyList()
        val out = mutableListOf<Pr>()
        val bestE = work.maxBy { OneRepMax.epley(it.weightKg, it.reps) }
        val e = OneRepMax.epley(bestE.weightKg, bestE.reps)
        val prevE = prev.maxOf { OneRepMax.epley(it.weightKg, it.reps) }
        if (e > prevE + 0.01 && bestE.weightKg > 0) out += Pr(exerciseId, Kind.E1RM, e, bestE.weightKg, bestE.reps)
        val heaviest = work.maxBy { it.weightKg }
        if (heaviest.weightKg > prev.maxOf { it.weightKg } + 0.01) out += Pr(exerciseId, Kind.HEAVIEST, heaviest.weightKg, heaviest.weightKg, heaviest.reps)
        if (heaviest.weightKg == 0.0) {
            val reps = work.maxOf { it.reps }
            if (reps > prev.maxOf { it.reps }) out += Pr(exerciseId, Kind.REPS_AT_WEIGHT, reps.toDouble(), 0.0, reps)
        }
        return out
    }

    fun volume(sets: List<SetResult>): Double = sets.filter { !it.isWarmup }.sumOf { it.weightKg * it.reps }
}

/** Milestones are informational, never loss-framed. */
object Milestones {
    data class Milestone(val id: String, val title: String, val detail: String)

    fun earned(totalWorkouts: Int, longestStreakWeeks: Int, prCount: Int, nutritionDaysLogged: Int): List<Milestone> = buildList {
        listOf(1, 10, 25, 50, 100, 200).filter { totalWorkouts >= it }.forEach {
            add(Milestone("workouts_$it", if (it == 1) "First workout" else "$it workouts", "Completed $it training session${if (it > 1) "s" else ""}."))
        }
        listOf(4, 12, 26).filter { longestStreakWeeks >= it }.forEach {
            add(Milestone("streak_$it", "$it-week streak", "Hit your planned sessions $it weeks running."))
        }
        if (prCount >= 1) add(Milestone("pr_1", "First personal record", "You lifted more than ever before."))
        if (prCount >= 10) add(Milestone("pr_10", "10 personal records", "Consistent progress adds up."))
        if (nutritionDaysLogged >= 7) add(Milestone("food_7", "A week of food logs", "Seven days of nutrition logged."))
    }
}
