package com.repwise.app.domain

import com.repwise.app.content.food.FoodDatabase
import com.repwise.app.content.food.FoodSource
import com.repwise.app.domain.engine.SetResult
import com.repwise.app.domain.model.*
import com.repwise.app.domain.nutrition.NutritionCalculator
import com.repwise.app.domain.nutrition.NutritionOverrides
import com.repwise.app.domain.nutrition.WeightTrend
import com.repwise.app.domain.progress.Records
import com.repwise.app.domain.progress.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

class NutritionAndProgressTest {
    private val male = UserProfile(age = 30, sex = Sex.MALE, heightCm = 180.0, weightKg = 80.0, activityLevel = ActivityLevel.MODERATE, primaryGoal = Goal.GENERAL_FITNESS)

    @Test fun mifflinStJeorMatchesHandCalculation() {
        // 10*80 + 6.25*180 - 5*30 + 5 = 1780
        assertEquals(1780.0, NutritionCalculator.bmr(male), 0.01)
        assertEquals(1780.0 * 1.55, NutritionCalculator.maintenance(male), 0.01)
        val female = male.copy(sex = Sex.FEMALE)
        assertEquals(1780.0 - 166, NutritionCalculator.bmr(female), 0.01)
    }

    @Test fun macrosAddUpToCalories() {
        for (g in Goal.entries) {
            val t = NutritionCalculator.targets(male.copy(primaryGoal = g))
            val kcal = t.proteinG * 4 + t.carbsG * 4 + t.fatG * 9
            assertTrue("$g: $kcal vs ${t.calories}", abs(kcal - t.calories) <= 15)
        }
    }

    @Test fun fatLossDeficitIsCappedAndFloored() {
        val t = NutritionCalculator.targets(male.copy(primaryGoal = Goal.FAT_LOSS, weightLossRatePercent = 1.0))
        assertTrue(t.adjustmentKcal >= -(0.25 * t.maintenance) - 1)
        val small = UserProfile(age = 40, sex = Sex.FEMALE, heightCm = 150.0, weightKg = 45.0, activityLevel = ActivityLevel.SEDENTARY, primaryGoal = Goal.FAT_LOSS, weightLossRatePercent = 1.0)
        val ts = NutritionCalculator.targets(small)
        assertTrue(ts.calories >= 1200)
        assertTrue(ts.calories >= ts.bmr)
    }

    @Test fun manualCaloriesCannotGoBelowFloor() {
        val t = NutritionCalculator.targets(male, NutritionOverrides(calories = 800))
        assertTrue(t.floorApplied)
        assertTrue(t.calories >= 1780)
    }

    @Test fun proteinUsesEvidenceRangesAndReferenceWeightForHighBmi() {
        assertEquals(128, NutritionCalculator.targets(male).proteinG) // 1.6 g/kg
        assertEquals(160, NutritionCalculator.targets(male.copy(primaryGoal = Goal.FAT_LOSS)).proteinG) // 2.0 g/kg
        val heavy = male.copy(weightKg = 130.0) // BMI ≈ 40
        assertEquals(kotlin.math.round(25 * 1.8 * 1.8 * 1.6).toInt(), NutritionCalculator.targets(heavy).proteinG)
    }

    @Test fun muscleGainSurplusIsModest() {
        val t = NutritionCalculator.targets(male.copy(primaryGoal = Goal.MUSCLE_GAIN, experience = Experience.BEGINNER))
        assertTrue(t.adjustmentKcal in 100..(0.15 * t.maintenance).toInt() + 1)
    }

    @Test fun weightTrendIgnoresSingleSpike() {
        val start = LocalDate.of(2026, 1, 1)
        val pts = (0 until 21).map { WeightTrend.Point(start.plusDays(it.toLong()), if (it == 20) 83.0 else 80.0) }
        val trend = WeightTrend.smooth(pts)
        assertTrue(trend.last().kg < 80.6)
    }

    @Test fun weeklyRateDetectsSteadyLoss() {
        val start = LocalDate.of(2026, 1, 1)
        val pts = (0 until 28).map { WeightTrend.Point(start.plusDays(it.toLong()), 80.0 - it * 0.07) }
        val rate = WeightTrend.weeklyRate(pts)!!
        assertTrue("rate $rate", rate < -0.3 && rate > -0.6)
    }

    @Test fun adaptiveSuggestionNeedsTwoWeeks() {
        val p = male.copy(primaryGoal = Goal.FAT_LOSS)
        assertNull(NutritionCalculator.adaptiveSuggestion(p, -0.1, 10))
        val s = NutritionCalculator.adaptiveSuggestion(p, 0.1, 21)
        assertNotNull(s); assertTrue(s!! < 0)
    }

    @Test fun foodEnergyIsConsistentWithMacros() {
        FoodDatabase.foods.forEach { f ->
            val calc = f.protein * 4 + f.carbs * 4 + f.fat * 9
            val tol = maxOf(12.0, f.kcal * 0.15) + f.fibre * 2
            assertTrue("${f.id}: ${f.kcal} vs $calc", abs(calc - f.kcal) <= tol)
        }
    }

    @Test fun compositeIndianDishesAreLabelledEstimated() {
        listOf("dal_tadka", "chicken_curry", "paneer_butter_masala", "samosa", "idli").forEach {
            assertTrue(FoodDatabase.get(it)!!.source.isEstimate)
        }
        assertTrue(FoodDatabase.foods.none { it.source == FoodSource.CUSTOM })
    }

    @Test fun combosReferenceRealFoodsAndSearchWorks() {
        FoodDatabase.combos.flatMap { it.items }.forEach { assertNotNull(it.first, FoodDatabase.get(it.first)) }
        assertTrue(FoodDatabase.search("dal").take(5).any { it.id == "dal_tadka" })
        assertTrue(FoodDatabase.search("chawal").any { it.id == "rice_white" })
        assertTrue(FoodDatabase.search("chicken", DietType.VEGETARIAN).isEmpty())
    }

    // ---- Streaks & PRs ------------------------------------------------------------------------
    private val monday = LocalDate.of(2026, 12, 7)

    @Test fun streakCountsWeeksMeetingTargetAndIgnoresRestDays() {
        val dates = (1..3).flatMap { w -> listOf(0L, 2L, 4L).map { monday.minusWeeks(w.toLong()).plusDays(it) } }
        val s = StreakCalculator.compute(dates, 3, emptySet(), monday.plusDays(1))
        assertEquals(3, s.current) // current week in progress doesn't break it
    }

    @Test fun missedWeekBreaksStreakButPauseDoesNot() {
        val weeks = listOf(1L, 3L)
        val dates = weeks.flatMap { w -> listOf(0L, 2L, 4L).map { monday.minusWeeks(w).plusDays(it) } }
        assertEquals(1, StreakCalculator.compute(dates, 3, emptySet(), monday).current)
        assertEquals(2, StreakCalculator.compute(dates, 3, setOf(monday.minusWeeks(2)), monday).current)
    }

    @Test fun prsDetectedOnlyAgainstHistory() {
        val prev = listOf(SetResult(60.0, 10), SetResult(60.0, 9))
        assertTrue(Records.newRecords("x", listOf(SetResult(60.0, 10)), emptyList()).isEmpty())
        val prs = Records.newRecords("x", listOf(SetResult(62.5, 10)), prev)
        assertTrue(prs.any { it.kind == Records.Kind.HEAVIEST })
        assertTrue(prs.any { it.kind == Records.Kind.E1RM })
    }

    @Test fun validationRejectsBadInput() {
        assertTrue(Validation.problems(UserProfile(age = 10)).isNotEmpty())
        assertTrue(Validation.problems(UserProfile(daysPerWeek = 3, trainingDays = setOf(1, 2))).isNotEmpty())
        assertTrue(Validation.problems(UserProfile()).isEmpty())
        assertEquals(72.5, Validation.parseDecimal("72,5")!!, 0.0)
        assertNull(Validation.parseDecimal("abc"))
        assertNull(Validation.parseDecimal("NaN"))
        assertTrue(!Validation.isValidLoad(-5.0))
        assertTrue(!Validation.isValidGrams(0.0))
    }
}
