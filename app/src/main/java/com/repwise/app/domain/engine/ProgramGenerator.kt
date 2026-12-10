package com.repwise.app.domain.engine

import com.repwise.app.content.exercise.Exercise
import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.content.exercise.LoadType
import com.repwise.app.domain.model.CardioPreference
import com.repwise.app.domain.model.DayType
import com.repwise.app.domain.model.Equipment
import com.repwise.app.domain.model.Experience
import com.repwise.app.domain.model.Goal
import com.repwise.app.domain.model.Muscle
import com.repwise.app.domain.model.PlannedDay
import com.repwise.app.domain.model.Prescription
import com.repwise.app.domain.model.Program
import com.repwise.app.domain.model.UserProfile
import kotlin.math.roundToInt

/**
 * Builds a coherent weekly programme from the profile:
 * split → slots → exercises → prescriptions → weekly volume balancing → fit to session length.
 */
class ProgramGenerator(private val lookup: (String) -> Exercise? = { ExerciseCatalog.get(it) }) {

    fun generate(profile: UserProfile, seed: Long = 1L): Program {
        val choice = SplitTemplates.choose(profile)
        val selector = ExerciseSelector(profile, seed)
        val usedThisWeek = mutableSetOf<String>()
        val occurrences = mutableMapOf<DayType, Int>()

        val rawDays: MutableList<MutableList<Prescription>> = choice.rotation.map { dayType ->
            val occ = occurrences.getOrDefault(dayType, 0)
            occurrences[dayType] = occ + 1
            val usedToday = mutableSetOf<String>()
            var firstLoadedCompound = true
            var mainLiftAssigned = false
            val list = mutableListOf<Prescription>()
            for (slot in SplitTemplates.templates.getValue(dayType)) {
                val ex = selector.pick(slot, usedToday, usedThisWeek, occ) ?: continue
                usedToday += ex.id
                usedThisWeek += ex.id
                val isMain = slot.priority == 1 && ex.isCompound && ex.loadType.tracksLoad && !mainLiftAssigned
                if (isMain) mainLiftAssigned = true
                val first = firstLoadedCompound && ex.isCompound && ex.loadType.tracksLoad
                if (first) firstLoadedCompound = false
                list += Prescriber.prescribe(profile, ex, slot.priority, first, isMain)
            }
            list
        }.toMutableList()

        balanceVolume(profile, rawDays)
        addCardio(profile, rawDays)

        // Fit each day to the user's standard session length; this is the baseline plan.
        val fitted = rawDays.map { day -> TimeAdapter.fit(day, profile.sessionMinutes, lookup).exercises }
        val weekly = Prescriber.weeklySets(fitted, lookup)
        val target = Prescriber.weeklyTarget(profile)

        val days = choice.rotation.mapIndexed { i, dt ->
            val occ = choice.rotation.take(i + 1).count { it == dt }
            val label = if (choice.rotation.count { it == dt } > 1 && dt.name.last() !in "ABC") "${dt.label} ${occ}" else dt.label
            PlannedDay(index = i, dayType = dt, name = label, focus = SplitTemplates.focus.getValue(dt), exercises = fitted[i])
        }

        return Program(
            seed = seed,
            split = choice.split,
            days = days,
            weeklySets = weekly,
            weeklyTarget = target,
            rationale = rationale(profile, choice.reason, weekly, target, days),
            deloadEveryWeeks = if (profile.experience == Experience.BEGINNER) 8 else 6,
            sessionMinutes = profile.sessionMinutes,
        )
    }

    /** Adds sets where a tracked muscle is under target and trims isolation work far above it. */
    private fun balanceVolume(profile: UserProfile, days: MutableList<MutableList<Prescription>>) {
        val (minT, maxT) = Prescriber.weeklyTarget(profile)
        for (round in 0 until 12) {
            val weekly = Prescriber.weeklySets(days, lookup)
            val under = Muscle.TRACKED.filter { (weekly[it] ?: 0.0) < minT && it != Muscle.ABS }
                .sortedBy { weekly[it] ?: 0.0 }
            if (under.isEmpty()) break
            var changed = false
            for (m in under) {
                // Prefer isolation work for the muscle, then compounds; one extra set at a time.
                val target = days.flatMapIndexed { d, list -> list.mapIndexed { i, pr -> Triple(d, i, pr) } }
                    .filter { (_, _, pr) -> !pr.isCardio && !pr.timed && lookup(pr.exerciseId)?.primary?.contains(m) == true }
                    .filter { (_, _, pr) -> pr.sets < if (lookup(pr.exerciseId)?.isCompound == true) 5 else 4 }
                    .minByOrNull { (_, _, pr) -> (if (lookup(pr.exerciseId)?.isCompound == true) 10 else 0) + pr.sets }
                    ?: continue
                val (d, i, pr) = target
                days[d][i] = pr.copy(sets = pr.sets + 1)
                changed = true
            }
            if (!changed) break
        }
        // Trim gross excess on isolation exercises.
        val weekly = Prescriber.weeklySets(days, lookup)
        Muscle.TRACKED.filter { (weekly[it] ?: 0.0) > maxT + 2 }.forEach { m ->
            for (list in days) for (i in list.indices) {
                val pr = list[i]
                val e = lookup(pr.exerciseId) ?: continue
                if (!e.isCompound && m in e.primary && pr.sets > 2) list[i] = pr.copy(sets = pr.sets - 1)
            }
        }
    }

    private fun addCardio(profile: UserProfile, days: MutableList<MutableList<Prescription>>) {
        val wantsCardio = profile.cardioPreference != CardioPreference.NONE &&
            profile.allGoals.any { it == Goal.FAT_LOSS || it == Goal.ENDURANCE || it == Goal.GENERAL_FITNESS || it == Goal.ATHLETIC }
        if (!wantsCardio) return
        val eq = profile.availableEquipment
        val id = when (profile.cardioPreference) {
            CardioPreference.CYCLING -> if (Equipment.BIKE in eq) "stationary_bike" else null
            CardioPreference.WALKING -> if (Equipment.TREADMILL in eq) "incline_walk" else null
            else -> when {
                // Cycling interferes least with leg hypertrophy (RESEARCH.md §1.13).
                Equipment.BIKE in eq && profile.primaryGoal.isHypertrophyOriented -> "stationary_bike"
                Equipment.TREADMILL in eq -> "incline_walk"
                Equipment.BIKE in eq -> "stationary_bike"
                else -> null
            }
        } ?: return
        if (lookup(id)?.loadType != LoadType.CARDIO) return
        days.forEach { it += Prescriber.cardio(profile, id) }
    }

    private fun rationale(
        p: UserProfile, splitReason: String, weekly: Map<Muscle, Double>, target: Pair<Int, Int>, days: List<PlannedDay>,
    ): List<String> = buildList {
        add(splitReason)
        val st = Prescriber.style(p)
        add(
            when (st) {
                Prescriber.GoalStyle.STRENGTH -> "Main lifts use heavier sets of 3–6 reps (about 80–90% of your max), which research shows builds maximal strength best. Accessories use 6–10 reps."
                Prescriber.GoalStyle.HYPERTROPHY -> "Compound lifts use 6–10 reps and isolation work 10–15 reps. Muscle growth is similar across rep ranges when sets are taken close to failure, so these ranges balance effectiveness, safety and time."
                Prescriber.GoalStyle.CONDITIONING -> "Moderate reps (8–15) keep sessions efficient and joint-friendly while still building strength and muscle — which helps you keep muscle while losing fat."
            },
        )
        val trackedVals = Muscle.TRACKED.filter { it != Muscle.ABS }.map { weekly[it] ?: 0.0 }
        val median = trackedVals.sorted().let { it[it.size / 2] }
        add("You'll do about ${median.roundToInt()} hard sets per muscle each week (target ${target.first}–${target.second} for your experience). Research links ~10+ weekly sets to better muscle growth.")
        val low = Muscle.TRACKED.filter { it != Muscle.ABS && (weekly[it] ?: 0.0) < target.first * 0.7 }
        if (low.isNotEmpty()) {
            add("With ${p.sessionMinutes}-minute sessions, ${low.joinToString { it.label.lowercase() }} get${if (low.size == 1) "s" else ""} less than ideal volume. More time per session or another training day would close the gap.")
        }
        add(
            when (p.experience) {
                Experience.BEGINNER -> "Stop each set with 2–3 reps still in the tank while you learn the movements. Failure isn't required to grow."
                Experience.INTERMEDIATE -> "Most sets end 1–3 reps short of failure; that's close enough to drive growth without excessive fatigue."
                Experience.ADVANCED -> "Compounds stop 1–2 reps short of failure; isolation work can go to 0–1 reps in reserve on the last set."
            },
        )
        add("Weights go up only when you hit the top of the rep range on every set at the target effort — never on a fixed schedule.")
        if (days.any { d -> d.exercises.any { it.isCardio } }) {
            add("Short, easy cardio is placed after lifting so it doesn't take away from your strength work.")
        } else if (p.allGoals.any { it == Goal.FAT_LOSS || it == Goal.ENDURANCE }) {
            add("Your sessions are fully used by lifting, so add 20–30 minutes of brisk walking or easy cycling on rest days. WHO recommends 150–300 minutes of moderate activity a week.")
        }
        if (p.limitations.isNotEmpty()) add("Exercises that heavily load your ${p.limitations.joinToString { it.label.lowercase() }} were avoided. If anything hurts, stop and speak to a qualified professional.")
    }
}
