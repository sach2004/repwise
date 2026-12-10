package com.repwise.app.domain.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek

@Serializable
data class UserProfile(
    val age: Int = 28,
    val sex: Sex = Sex.UNSPECIFIED,
    val heightCm: Double = 170.0,
    val weightKg: Double = 70.0,
    val targetWeightKg: Double? = null,
    val experience: Experience = Experience.BEGINNER,
    val primaryGoal: Goal = Goal.GENERAL_FITNESS,
    val secondaryGoals: Set<Goal> = emptySet(),
    val daysPerWeek: Int = 3,
    /** ISO day numbers 1 = Monday … 7 = Sunday. */
    val trainingDays: Set<Int> = setOf(1, 3, 5),
    val sessionMinutes: Int = 60,
    val trainingTime: TrainingTime = TrainingTime.EVENING,
    val location: Location = Location.GYM,
    val equipment: Set<Equipment> = Equipment.FULL_GYM,
    val preferredExerciseIds: Set<String> = emptySet(),
    val dislikedExerciseIds: Set<String> = emptySet(),
    val splitPreference: SplitPreference = SplitPreference.AUTO,
    val cardioPreference: CardioPreference = CardioPreference.ANY,
    val limitations: Set<Limitation> = emptySet(),
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val sleepHours: Double = 7.0,
    val dietType: DietType = DietType.NON_VEGETARIAN,
    val allergies: Set<String> = emptySet(),
    val weightLossRatePercent: Double = 0.5,
    val onboardingComplete: Boolean = false,
) {
    val allGoals: Set<Goal> get() = secondaryGoals + primaryGoal

    val availableEquipment: Set<Equipment>
        get() = equipment + Equipment.BODYWEIGHT

    val bmi: Double get() = weightKg / ((heightCm / 100.0) * (heightCm / 100.0))

    fun trainingDaysOfWeek(): List<DayOfWeek> = trainingDays.sorted().map { DayOfWeek.of(it) }
}

/** Shared range checks used by onboarding forms, the profile editor and backup import. */
object Validation {
    val AGE = 16..90
    val HEIGHT_CM = 120.0..230.0
    val WEIGHT_KG = 30.0..300.0
    val DAYS = 1..6
    val SESSION_MINUTES = listOf(20, 30, 45, 60, 75, 90)
    val REPS = 0..100
    val LOAD_KG = 0.0..700.0
    val GRAMS = 0.0..3000.0
    val WATER_ML = 0..5000
    val MEASUREMENT_CM = 10.0..300.0
    val SLEEP_HOURS = 3.0..14.0

    fun isValidAge(v: Int?) = v != null && v in AGE
    fun isValidHeight(v: Double?) = v != null && v in HEIGHT_CM
    fun isValidWeight(v: Double?) = v != null && v in WEIGHT_KG
    fun isValidReps(v: Int?) = v != null && v in REPS
    fun isValidLoad(v: Double?) = v != null && v in LOAD_KG && !v.isNaN()
    fun isValidGrams(v: Double?) = v != null && v > 0.0 && v in GRAMS
    fun isValidMeasurement(v: Double?) = v != null && v in MEASUREMENT_CM

    /** Parses user-typed decimals, accepting both "72.5" and "72,5". */
    fun parseDecimal(text: String): Double? =
        text.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.takeIf { it.isFinite() }

    fun parseInt(text: String): Int? = text.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()

    /** Returns a list of human-readable problems; empty when the profile is usable. */
    fun problems(p: UserProfile): List<String> = buildList {
        if (p.age !in AGE) add("Age must be between ${AGE.first} and ${AGE.last}.")
        if (p.heightCm !in HEIGHT_CM) add("Height must be between 120 and 230 cm.")
        if (p.weightKg !in WEIGHT_KG) add("Weight must be between 30 and 300 kg.")
        p.targetWeightKg?.let { if (it !in WEIGHT_KG) add("Target weight must be between 30 and 300 kg.") }
        if (p.daysPerWeek !in DAYS) add("Choose between 1 and 6 training days.")
        if (p.trainingDays.isNotEmpty() && p.trainingDays.size != p.daysPerWeek) {
            add("Pick ${p.daysPerWeek} weekdays to match your days per week.")
        }
        if (p.trainingDays.any { it !in 1..7 }) add("Invalid weekday.")
        if (p.sessionMinutes !in 15..120) add("Session length must be 15–120 minutes.")
        if (p.weightLossRatePercent !in 0.25..1.0) add("Weight-loss rate must be 0.25–1.0% per week.")
    }
}
