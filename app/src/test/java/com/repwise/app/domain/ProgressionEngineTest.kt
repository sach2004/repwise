package com.repwise.app.domain

import com.repwise.app.content.exercise.ExerciseCatalog
import com.repwise.app.domain.engine.*
import com.repwise.app.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionEngineTest {
    private val bench = ExerciseCatalog.require("barbell_bench_press")
    private val pushUp = ExerciseCatalog.require("push_up")
    private val pr = Prescription("barbell_bench_press", sets = 3, repMin = 8, repMax = 12, rirMin = 1, rirMax = 3, restSec = 120, priority = 1)
    private fun hist(vararg reps: Int, w: Double = 60.0, rir: Int? = null, form: Boolean = false, done: Boolean = true) =
        ExerciseHistory(reps.map { SetResult(w, it, rir) }, prescribedSets = 3, formFlag = form, sessionCompleted = done)

    @Test fun noHistoryCalibrates() {
        val s = ProgressionEngine.suggest(bench, pr, null)
        assertEquals(ProgressionAction.CALIBRATE, s.action)
        assertEquals(20.0, s.weightKg!!, 0.01)
    }

    @Test fun allSetsAtTopIncreasesLoadOnce() {
        val s = ProgressionEngine.suggest(bench, pr, hist(12, 12, 12))
        assertEquals(ProgressionAction.INCREASE_LOAD, s.action)
        assertEquals(62.5, s.weightKg!!, 0.01)
        assertEquals(8, s.targetReps)
    }

    @Test fun repsInRangeAddsRepsNotWeight() {
        val s = ProgressionEngine.suggest(bench, pr, hist(12, 10, 9))
        assertEquals(ProgressionAction.ADD_REPS, s.action)
        assertEquals(60.0, s.weightKg!!, 0.01)
        assertEquals(10, s.targetReps)
    }

    @Test fun neverIncreasesAfterFormFlagIncompleteOrLowReadiness() {
        assertEquals(ProgressionAction.HOLD, ProgressionEngine.suggest(bench, pr, hist(12, 12, 12, form = true)).action)
        assertEquals(ProgressionAction.HOLD, ProgressionEngine.suggest(bench, pr, hist(12, 12, 12, done = false)).action)
        assertEquals(ProgressionAction.HOLD, ProgressionEngine.suggest(bench, pr, hist(12, 12, 12), holdForReadiness = true).action)
    }

    @Test fun incompleteSetCountDoesNotTriggerIncrease() {
        val s = ProgressionEngine.suggest(bench, pr, hist(12, 12))
        assertFalse(s.action == ProgressionAction.INCREASE_LOAD)
    }

    @Test fun topOfRangeAtFailureHolds() {
        val s = ProgressionEngine.suggest(bench, pr, hist(12, 12, 12, rir = 0))
        assertEquals(ProgressionAction.HOLD, s.action)
    }

    @Test fun twoStalledSessionsReduceTenPercent() {
        val s = ProgressionEngine.suggest(bench, pr, hist(6, 6, 5), previous = hist(7, 6, 6))
        assertEquals(ProgressionAction.REDUCE_LOAD, s.action)
        assertEquals(55.0, s.weightKg!!, 0.01)
    }

    @Test fun bodyweightProgressesWithRepsThenVariation() {
        val p = pr.copy(exerciseId = "push_up", repMin = 6, repMax = 15)
        assertEquals(ProgressionAction.ADD_REPS, ProgressionEngine.suggest(pushUp, p, hist(10, 9, 8, w = 0.0)).action)
        assertEquals(ProgressionAction.TRY_HARDER_VARIATION, ProgressionEngine.suggest(pushUp, p, hist(15, 15, 15, w = 0.0)).action)
    }

    @Test fun epleyEstimates() {
        assertEquals(100.0, OneRepMax.epley(100.0, 1), 0.01)
        assertEquals(80.0 * (1 + 10 / 30.0), OneRepMax.epley(80.0, 8, rir = 2), 0.01)
    }

    // ---- Adaptation edge cases -----------------------------------------------------------
    private val planned = listOf(pr, pr.copy(exerciseId = "lat_pulldown", priority = 2), pr.copy(exerciseId = "lateral_raise", priority = 3, sets = 3))
    private fun ctx(gap: Int?, sessions: Int = 5, readiness: Readiness? = null, lows: Int = 0) =
        AdaptationEngine.Context(gap, sessions, daysPerWeek = 4, deloadEveryWeeks = 6, readiness = readiness, recentLowReadinessCount = lows)

    @Test fun missedSeveralWorkoutsTriggersReentry() {
        val a = AdaptationEngine.adjust(planned, ctx(gap = 14))
        assertTrue(a.isReentry); assertEquals(0.9, a.loadMultiplier, 0.001)
        assertTrue(a.exercises.all { it.sets == 2 })
        assertEquals(0.8, AdaptationEngine.adjust(planned, ctx(gap = 30)).loadMultiplier, 0.001)
        assertFalse(AdaptationEngine.adjust(planned, ctx(gap = 4)).isReentry)
    }

    @Test fun plannedDeloadHalvesSets() {
        val a = AdaptationEngine.adjust(planned, ctx(gap = 2, sessions = 20)) // week 5 (0-based) → 6th week
        assertTrue(a.isDeload)
        assertTrue(a.exercises.all { it.sets <= 2 && it.rirMin == 3 })
    }

    @Test fun lowReadinessRemovesASetAndHoldsProgression() {
        val low = Readiness(SleepQuality.POOR, EnergyLevel.LOW, Soreness.HIGH)
        val a = AdaptationEngine.adjust(planned, ctx(gap = 2, readiness = low))
        assertTrue(a.holdProgression)
        assertEquals(2, a.exercises[0].sets)
        assertEquals(3, a.exercises[2].sets)
    }

    @Test fun repeatedLowReadinessSuggestsDeload() {
        assertTrue(AdaptationEngine.adjust(planned, ctx(gap = 2, lows = 3)).notes.any { it.contains("lighter week") })
    }
}
