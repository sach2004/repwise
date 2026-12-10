package com.repwise.app.domain.nutrition

import com.repwise.app.domain.model.Experience
import com.repwise.app.domain.model.Goal
import com.repwise.app.domain.model.Sex
import com.repwise.app.domain.model.UserProfile
import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
data class NutritionTargets(
    val bmr: Int,
    val maintenance: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fibreG: Int,
    val waterMl: Int,
    val proteinPerMealG: Int,
    val proteinRangeG: Pair<Int, Int>,
    /** Planned daily energy change vs maintenance (negative = deficit). */
    val adjustmentKcal: Int,
    val floorApplied: Boolean,
    val explanation: List<String>,
)

/** User overrides set on the targets screen. Null = use the calculated value. */
@Serializable
data class NutritionOverrides(
    val calories: Int? = null,
    val proteinG: Int? = null,
    val fatG: Int? = null,
    val waterMl: Int? = null,
)

/** Calculations documented in RESEARCH.md §2. All numbers are estimates and are labelled as such in the UI. */
object NutritionCalculator {
    private const val KCAL_PER_KG = 7700.0

    fun bmr(p: UserProfile): Double {
        val base = 10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age
        return when (p.sex) {
            Sex.MALE -> base + 5
            Sex.FEMALE -> base - 161
            Sex.UNSPECIFIED -> base - 78 // mean of the male and female equations
        }
    }

    fun maintenance(p: UserProfile): Double = bmr(p) * p.activityLevel.factor

    /** Safety floor (product guardrail, RESEARCH.md §2.2): never below estimated BMR or a fixed minimum. */
    fun floor(p: UserProfile): Int {
        val fixed = when (p.sex) { Sex.MALE -> 1500; Sex.FEMALE -> 1200; Sex.UNSPECIFIED -> 1350 }
        return max(fixed, bmr(p).roundToInt())
    }

    fun gainRatePercent(p: UserProfile): Double = when (p.experience) {
        Experience.BEGINNER -> 0.5
        Experience.INTERMEDIATE -> 0.35
        Experience.ADVANCED -> 0.25
    }

    /** Protein reference weight: actual weight, or weight at BMI 25 when BMI ≥ 30. */
    fun proteinReferenceWeight(p: UserProfile): Double =
        if (p.bmi >= 30) 25.0 * (p.heightCm / 100.0) * (p.heightCm / 100.0) else p.weightKg

    fun targets(p: UserProfile, o: NutritionOverrides = NutritionOverrides(), trainingDay: Boolean = true): NutritionTargets {
        val b = bmr(p)
        val m = maintenance(p)
        val explanation = mutableListOf<String>()
        explanation += "Resting burn (BMR) ≈ ${b.roundToInt()} kcal from the Mifflin–St Jeor equation" +
            (if (p.sex == Sex.UNSPECIFIED) " (average of the male and female versions, since sex wasn't given)." else ".")
        explanation += "× ${p.activityLevel.factor} for \"${p.activityLevel.label.lowercase()}\" ≈ ${m.roundToInt()} kcal/day to maintain your weight. Equations can be off by ±10% for individuals; your weight trend will tell us more after two weeks."

        val adjustment: Double = when (p.primaryGoal) {
            Goal.FAT_LOSS -> {
                val wanted = -p.weightKg * (p.weightLossRatePercent / 100.0) * KCAL_PER_KG / 7.0
                val capped = max(wanted, -0.25 * m)
                explanation += "Fat loss at ~${p.weightLossRatePercent}% of body weight per week ≈ ${(-wanted).roundToInt()} kcal/day below maintenance" +
                    (if (capped > wanted) ", capped at 25% of maintenance." else ".") +
                    " Slower loss (0.5–1%/week) preserves more muscle."
                capped
            }
            Goal.MUSCLE_GAIN, Goal.HYPERTROPHY -> {
                val rate = gainRatePercent(p)
                val wanted = p.weightKg * (rate / 100.0) * KCAL_PER_KG / 7.0
                val capped = minOf(wanted, 0.15 * m)
                explanation += "A small surplus (~${(capped).roundToInt()} kcal/day) targets ~$rate% body-weight gain per week — enough to support muscle growth without excess fat."
                capped
            }
            Goal.RECOMPOSITION -> {
                explanation += "Recomposition: a slight deficit (5%) while training hard and eating plenty of protein."
                -0.05 * m
            }
            else -> {
                explanation += "Eating at maintenance supports training and recovery for your goal."
                0.0
            }
        }

        var calories = (m + adjustment).roundToInt()
        val floor = floor(p)
        var floorApplied = false
        if (calories < floor) {
            calories = floor; floorApplied = true
            explanation += "Raised to $floor kcal: Repwise never sets intake below your estimated BMR or a safe minimum."
        }
        o.calories?.let { requested ->
            calories = max(requested, floor)
            if (requested < floor) floorApplied = true
            explanation += "Calories set manually to $calories kcal."
        }

        val refWeight = proteinReferenceWeight(p)
        val gPerKg = when (p.primaryGoal) {
            Goal.FAT_LOSS, Goal.RECOMPOSITION -> 2.0
            Goal.ENDURANCE -> 1.4
            else -> 1.6
        }
        var protein = (refWeight * gPerKg).roundToInt()
        val range = when (p.primaryGoal) {
            Goal.FAT_LOSS, Goal.RECOMPOSITION -> (refWeight * 1.8).roundToInt() to (refWeight * 2.4).roundToInt()
            Goal.ENDURANCE -> (refWeight * 1.2).roundToInt() to (refWeight * 1.6).roundToInt()
            else -> (refWeight * 1.6).roundToInt() to (refWeight * 2.2).roundToInt()
        }
        explanation += "Protein ${protein} g (${gPerKg} g/kg" + (if (refWeight != p.weightKg) " of a reference weight of ${refWeight.roundToInt()} kg" else "") +
            "). Muscle gains plateau around 1.6 g/kg; higher intakes help preserve muscle in a deficit."
        o.proteinG?.let { protein = it.coerceIn(30, 400); explanation += "Protein set manually to $protein g." }

        var fat = (calories * 0.25 / 9).roundToInt()
        o.fatG?.let { fat = it.coerceIn((calories * 0.20 / 9).roundToInt(), (calories * 0.40 / 9).roundToInt()) }
        val minFat = (calories * 0.20 / 9).roundToInt()
        if (fat < minFat) fat = minFat
        val carbKcal = calories - protein * 4 - fat * 9
        val carbs = max(0, (carbKcal / 4.0).roundToInt())
        explanation += "Fat ≈ 25% of calories (${fat} g); carbohydrate fills the rest (${carbs} g) to fuel training."

        val fibre = max(25, (calories / 1000.0 * 14).roundToInt())
        val waterAi = when (p.sex) { Sex.MALE -> 2500; Sex.FEMALE -> 2000; Sex.UNSPECIFIED -> 2250 }
        var water = (waterAi * 0.8).roundToInt() + if (trainingDay) 500 else 0
        o.waterMl?.let { water = it.coerceIn(1000, 6000) }
        explanation += "Water ≈ ${water / 1000.0} L from drinks: based on EFSA's total-water reference (${waterAi / 1000.0} L incl. food)" +
            (if (trainingDay) " plus ~0.5 L for training." else ".")

        return NutritionTargets(
            bmr = b.roundToInt(), maintenance = m.roundToInt(), calories = calories, proteinG = protein,
            carbsG = carbs, fatG = fat, fibreG = fibre, waterMl = water,
            proteinPerMealG = (refWeight * 0.3).roundToInt(), proteinRangeG = range,
            adjustmentKcal = calories - m.roundToInt(), floorApplied = floorApplied, explanation = explanation,
        )
    }

    /**
     * After ≥14 days of weigh-ins, compares the observed weekly trend with the goal and suggests a
     * small calorie change (the user decides). Returns null when there isn't enough data.
     */
    fun adaptiveSuggestion(p: UserProfile, weeklyChangeKg: Double?, daysOfData: Int): Int? {
        if (weeklyChangeKg == null || daysOfData < 14) return null
        val goalWeekly = when (p.primaryGoal) {
            Goal.FAT_LOSS -> -p.weightKg * p.weightLossRatePercent / 100.0
            Goal.MUSCLE_GAIN, Goal.HYPERTROPHY -> p.weightKg * gainRatePercent(p) / 100.0
            Goal.RECOMPOSITION -> -p.weightKg * 0.0025
            else -> 0.0
        }
        val diffKgPerWeek = weeklyChangeKg - goalWeekly
        if (kotlin.math.abs(diffKgPerWeek) < p.weightKg * 0.0015) return null
        val kcal = -(diffKgPerWeek * KCAL_PER_KG / 7.0)
        return (kcal / 50.0).roundToInt().times(50).coerceIn(-300, 300).takeIf { it != 0 }
    }
}

/** Exponentially smoothed weight trend: a single weigh-in never drives decisions (RESEARCH.md §2.2). */
object WeightTrend {
    data class Point(val date: LocalDate, val kg: Double)

    fun smooth(points: List<Point>, alpha: Double = 0.15): List<Point> {
        val sorted = points.sortedBy { it.date }
        if (sorted.isEmpty()) return emptyList()
        var t = sorted.first().kg
        return sorted.map { p -> t += alpha * (p.kg - t); Point(p.date, t) }
    }

    /** Least-squares slope of the smoothed trend over the last [days] days, in kg per week. */
    fun weeklyRate(points: List<Point>, days: Int = 21): Double? {
        val trend = smooth(points)
        if (trend.size < 4) return null
        val last = trend.last().date
        val window = trend.filter { !it.date.isBefore(last.minusDays(days.toLong())) }
        if (window.size < 4) return null
        val xs = window.map { (it.date.toEpochDay() - last.toEpochDay()).toDouble() }
        val ys = window.map { it.kg }
        val mx = xs.average(); val my = ys.average()
        val num = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) }
        val den = xs.sumOf { (it - mx) * (it - mx) }
        if (den == 0.0) return null
        return num / den * 7.0
    }

    fun spanDays(points: List<Point>): Int =
        if (points.size < 2) 0 else (points.maxOf { it.date.toEpochDay() } - points.minOf { it.date.toEpochDay() }).toInt()
}
