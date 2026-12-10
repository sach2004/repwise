package com.repwise.app.content.exercise

import com.repwise.app.animation.model.Motion
import com.repwise.app.domain.model.Equipment
import com.repwise.app.domain.model.Limitation
import com.repwise.app.domain.model.MovementPattern
import com.repwise.app.domain.model.Muscle

enum class LoadType(val unitHint: String) {
    BARBELL("Total bar weight"),
    DUMBBELL("Per dumbbell"),
    MACHINE("Stack / plates"),
    CABLE("Stack"),
    KETTLEBELL("Kettlebell"),
    BODYWEIGHT("Bodyweight"),
    BAND("Band tension"),
    CARDIO("Minutes");

    val tracksLoad: Boolean get() = this != BODYWEIGHT && this != BAND && this != CARDIO
}

data class Exercise(
    val id: String,
    val name: String,
    val pattern: MovementPattern,
    val primary: List<Muscle>,
    val secondary: List<Muscle> = emptyList(),
    /** Every item here must be available. Bodyweight-only exercises use BODYWEIGHT. */
    val equipment: Set<Equipment>,
    val loadType: LoadType,
    val isCompound: Boolean,
    /** 1 = beginner-friendly, 2 = moderate skill, 3 = high skill/stability demand. */
    val difficulty: Int,
    /** Areas this exercise loads heavily; avoided when a user flags the area. */
    val stress: Set<Limitation> = emptySet(),
    val unilateral: Boolean = false,
    val setup: List<String>,
    val steps: List<String>,
    val mistakes: List<String>,
    val breathing: String,
    val safety: List<String>,
    val easierIds: List<String> = emptyList(),
    val harderIds: List<String> = emptyList(),
    val motion: Motion,
) {
    val allMuscles: List<Muscle> get() = primary + secondary

    /** Smallest sensible load jump for double progression. */
    val loadIncrementKg: Double
        get() = when (loadType) {
            LoadType.BARBELL -> if (pattern in LOWER_PATTERNS) 5.0 else 2.5
            LoadType.DUMBBELL -> 2.0
            LoadType.MACHINE -> if (pattern in LOWER_PATTERNS) 5.0 else 2.5
            LoadType.CABLE -> 2.5
            LoadType.KETTLEBELL -> 4.0
            else -> 0.0
        }

    /** Conservative calibration start: the lightest common load for this equipment type. */
    val calibrationStartKg: Double
        get() = when (loadType) {
            LoadType.BARBELL -> if (Equipment.SMITH_MACHINE in equipment) 10.0 else 20.0
            LoadType.DUMBBELL -> 4.0
            LoadType.MACHINE -> 10.0
            LoadType.CABLE -> 5.0
            LoadType.KETTLEBELL -> 8.0
            else -> 0.0
        }

    companion object {
        val LOWER_PATTERNS = setOf(
            MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.LUNGE,
            MovementPattern.HIP_THRUST, MovementPattern.CALF,
        )
    }
}
