package com.repwise.app.domain

import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.domain.engine.DurationEstimator
import com.repwise.app.domain.engine.ExerciseSelector
import com.repwise.app.domain.engine.ProgramGenerator
import com.repwise.app.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramGeneratorTest {
    private val gen = ProgramGenerator()
    private fun profile(days: Int, xp: Experience = Experience.INTERMEDIATE, goal: Goal = Goal.HYPERTROPHY, minutes: Int = 60) =
        UserProfile(daysPerWeek = days, trainingDays = (1..days).toSet(), experience = xp, primaryGoal = goal, sessionMinutes = minutes)

    @Test fun splitMatchesAvailableDays() {
        assertEquals(SplitType.FULL_BODY, gen.generate(profile(3)).split)
        assertEquals(SplitType.UPPER_LOWER, gen.generate(profile(4)).split)
        assertEquals(SplitType.UPPER_LOWER_PPL, gen.generate(profile(5)).split)
        assertEquals(SplitType.PUSH_PULL_LEGS, gen.generate(profile(6)).split)
        for (d in 1..6) assertEquals(d, gen.generate(profile(d)).days.size)
    }

    @Test fun everyMajorMuscleTrainedTwicePerWeekFrom3Days() {
        for (d in 3..6) {
            val p = gen.generate(profile(d, minutes = 75))
            for (m in listOf(Muscle.CHEST, Muscle.LATS, Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES)) {
                val freq = p.days.count { day -> day.exercises.any { ExerciseCatalog.get(it.exerciseId)?.primary?.contains(m) == true } }
                assertTrue("$m trained $freq×/week with $d days", freq >= 2)
            }
        }
    }

    @Test fun weeklyVolumeNearTargetForIntermediate60min() {
        val p = gen.generate(profile(4))
        val (min, _) = p.weeklyTarget
        for (m in listOf(Muscle.CHEST, Muscle.QUADS, Muscle.LATS, Muscle.HAMSTRINGS)) {
            val v = p.weeklySets[m] ?: 0.0
            assertTrue("$m has $v sets, target min $min", v >= min * 0.7)
        }
    }

    @Test fun plannedSessionsFitTheUsersStandardLength() {
        for (minutes in Validation.SESSION_MINUTES) for (d in 1..6) {
            val p = gen.generate(profile(d, minutes = minutes))
            p.days.forEach { day ->
                val est = DurationEstimator.minutes(day.exercises)
                assertTrue("$d days/$minutes min: ${day.name} estimated $est", est <= minutes + 3)
                assertTrue("day keeps at least two exercises", day.exercises.count { !it.isCardio } >= 2)
            }
        }
    }

    @Test fun generatorIsDeterministicForSameSeed() {
        assertEquals(gen.generate(profile(4), seed = 7), gen.generate(profile(4), seed = 7))
    }

    @Test fun respectsEquipmentDislikesAndLimitations() {
        val p = profile(3).copy(
            location = Location.HOME, equipment = setOf(Equipment.DUMBBELLS, Equipment.BENCH),
            dislikedExerciseIds = setOf("goblet_squat"), limitations = setOf(Limitation.LOWER_BACK),
        )
        val prog = gen.generate(p)
        val sel = ExerciseSelector(p, 1)
        prog.days.flatMap { it.exercises }.forEach { pr ->
            val e = ExerciseCatalog.require(pr.exerciseId)
            assertTrue("${e.id} needs unavailable equipment", sel.isAvailable(e))
            assertFalse(e.id == "goblet_squat")
            assertFalse("${e.id} stresses lower back", Limitation.LOWER_BACK in e.stress)
        }
    }

    @Test fun bodyweightOnlyStillProducesAFullPlan() {
        val p = profile(3, Experience.BEGINNER, Goal.GENERAL_FITNESS).copy(location = Location.HOME, equipment = emptySet())
        val prog = gen.generate(p)
        prog.days.forEach { assertTrue(it.exercises.size >= 4) }
    }

    @Test fun beginnersAvoidHighSkillLiftsWhenAlternativesExist() {
        val prog = gen.generate(profile(3, Experience.BEGINNER))
        val hard = prog.days.flatMap { it.exercises }.map { ExerciseCatalog.require(it.exerciseId) }.filter { it.difficulty == 3 }
        assertTrue("beginner got ${hard.map { it.id }}", hard.isEmpty())
    }

    @Test fun strengthGoalUsesLowRepMainLifts() {
        val prog = gen.generate(profile(4, Experience.INTERMEDIATE, Goal.STRENGTH))
        val mains = prog.days.flatMap { it.exercises }.filter { it.isMainLift }
        assertTrue(mains.isNotEmpty())
        mains.forEach { assertTrue(it.repMax <= 6) }
    }

    @Test fun fatLossAddsCardioAfterLifting() {
        val prog = gen.generate(profile(3, goal = Goal.FAT_LOSS, minutes = 75))
        prog.days.forEach { day ->
            val idx = day.exercises.indexOfFirst { it.isCardio }
            if (idx >= 0) assertEquals(day.exercises.lastIndex, idx)
        }
        assertTrue(prog.days.any { d -> d.exercises.any { it.isCardio } })
    }

    @Test fun rationaleExplainsChoice() {
        val prog = gen.generate(profile(4))
        assertTrue(prog.rationale.size >= 4)
        assertNotNull(prog.rationale.firstOrNull { it.contains("upper/lower", ignoreCase = true) })
    }

    @Test fun noDuplicateExerciseWithinADay() {
        for (d in 1..6) gen.generate(profile(d)).days.forEach { day ->
            val ids = day.exercises.map { it.exerciseId }
            assertEquals(ids.size, ids.toSet().size)
        }
    }
}
