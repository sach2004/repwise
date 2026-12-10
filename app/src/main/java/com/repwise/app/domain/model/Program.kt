package com.repwise.app.domain.model

import kotlinx.serialization.Serializable

/** One exercise as prescribed inside a programme day. */
@Serializable
data class Prescription(
    val exerciseId: String,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val rirMin: Int,
    val rirMax: Int,
    val restSec: Int,
    /** 1 = must keep … 4 = first to drop when time is short. */
    val priority: Int,
    val warmupSets: Int = 0,
    /** Reps are seconds (isometric holds). */
    val timed: Boolean = false,
    /** Cardio blocks: [sets] = 1 and [cardioMinutes] holds the duration. */
    val cardioMinutes: Int = 0,
    /** Exercises sharing a group number are performed as a superset. */
    val supersetGroup: Int? = null,
    val isMainLift: Boolean = false,
) {
    val isCardio: Boolean get() = cardioMinutes > 0
    val repLabel: String
        get() = when {
            isCardio -> "$cardioMinutes min"
            timed -> "$repMin–${repMax}s"
            repMin == repMax -> "$repMin"
            else -> "$repMin–$repMax"
        }
    val rirLabel: String get() = if (rirMin == rirMax) "$rirMin RIR" else "$rirMin–$rirMax RIR"
}

@Serializable
data class PlannedDay(
    val index: Int,
    val dayType: DayType,
    val name: String,
    val focus: String,
    val exercises: List<Prescription>,
)

@Serializable
data class Program(
    val seed: Long,
    val split: SplitType,
    val days: List<PlannedDay>,
    /** Weekly direct-set equivalents per muscle (primary = 1, secondary = 0.5). */
    val weeklySets: Map<Muscle, Double>,
    val weeklyTarget: Pair<Int, Int>,
    val rationale: List<String>,
    val deloadEveryWeeks: Int,
    val sessionMinutes: Int,
)

@Serializable
enum class SleepQuality(val label: String) { POOR("Poor"), OK("Okay"), GOOD("Good") }

@Serializable
enum class EnergyLevel(val label: String) { LOW("Low"), NORMAL("Normal"), HIGH("High") }

@Serializable
enum class Soreness(val label: String) { HIGH("Very sore"), SOME("A little"), NONE("Fresh") }

@Serializable
data class Readiness(val sleep: SleepQuality, val energy: EnergyLevel, val soreness: Soreness) {
    /** 0 (wrecked) … 6 (great). */
    val score: Int get() = sleep.ordinal + energy.ordinal + soreness.ordinal
    val isLow: Boolean get() = score <= 2 || (sleep == SleepQuality.POOR && energy == EnergyLevel.LOW)
}

/** Hook for a future wearable / Health Connect integration. v1 ships the no-op source. */
interface HealthDataSource {
    val isAvailable: Boolean
    suspend fun restingHeartRate(): Int? = null
    suspend fun lastNightSleepMinutes(): Int? = null
    suspend fun todaySteps(): Int? = null
}

object NoopHealthDataSource : HealthDataSource {
    override val isAvailable: Boolean = false
}
