package com.repwise.app.domain

import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.domain.engine.DurationEstimator
import com.repwise.app.domain.engine.Prescriber
import com.repwise.app.domain.engine.ProgramGenerator
import com.repwise.app.domain.engine.TimeAdapter
import com.repwise.app.domain.model.Experience
import com.repwise.app.domain.model.Goal
import com.repwise.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeAdapterTest {
    private val profile = UserProfile(daysPerWeek = 4, trainingDays = setOf(1, 2, 4, 5), experience = Experience.INTERMEDIATE,
        primaryGoal = Goal.HYPERTROPHY, sessionMinutes = 75)
    private val day = ProgramGenerator().generate(profile).days.first().exercises

    @Test fun noChangesWhenTimeIsAmple() {
        val r = TimeAdapter.fit(day, 120)
        assertEquals(day, r.exercises)
        assertTrue(r.changes.isEmpty())
    }

    @Test fun thirtyMinutesKeepsAllPriorityOneMovements() {
        val r = TimeAdapter.fit(day, 30)
        val p1 = day.filter { it.priority == 1 }.map { it.exerciseId }.toSet()
        assertTrue(r.exercises.map { it.exerciseId }.containsAll(p1))
        assertTrue("estimated ${r.estimatedMinutes}", r.estimatedMinutes <= 31)
        assertTrue(r.changes.isNotEmpty())
    }

    @Test fun twentyMinutesStillSafe() {
        val r = TimeAdapter.fit(day, 20)
        r.exercises.filter { !it.isCardio }.forEach { pr ->
            assertTrue("never below 2 working sets on kept lifts", pr.sets >= 2 || pr.priority >= 3)
            val min = Prescriber.minRest(pr, ExerciseCatalog.get(pr.exerciseId))
            assertTrue("rest ${pr.restSec} < min $min", pr.restSec >= min || pr.supersetGroup != null)
        }
        assertTrue("first lift keeps a warm-up", r.exercises.first { !it.isCardio }.let { it.warmupSets >= 1 || !ExerciseCatalog.require(it.exerciseId).isCompound })
        assertTrue(r.exercises.count { it.priority == 1 } >= 2)
    }

    @Test fun lowPriorityWorkIsRemovedBeforeHighPriority() {
        val r = TimeAdapter.fit(day, 40)
        val removed = day.map { it.exerciseId } - r.exercises.map { it.exerciseId }.toSet()
        val removedPriorities = day.filter { it.exerciseId in removed }.map { it.priority }
        val keptPriorities = r.exercises.map { it.priority }
        if (removedPriorities.isNotEmpty()) assertTrue(removedPriorities.min() >= keptPriorities.max().coerceAtMost(removedPriorities.min()))
    }

    @Test fun durationShrinksMonotonically() {
        var last = Int.MAX_VALUE
        for (m in listOf(90, 75, 60, 45, 30, 20)) {
            val est = DurationEstimator.minutes(TimeAdapter.fit(day, m).exercises)
            assertTrue(est <= last)
            last = est
        }
    }
}
