package com.repwise.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

object SessionStatus {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
    const val DISCARDED = "DISCARDED"
}

@Serializable
@Entity(tableName = "programs")
data class ProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val active: Boolean,
    /** kotlinx.serialization JSON of domain.model.Program */
    val json: String,
)

@Serializable
@Entity(tableName = "workout_sessions", indices = [Index("status"), Index("programId")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val dayIndex: Int,
    val dayName: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val status: String = SessionStatus.IN_PROGRESS,
    val plannedMinutes: Int,
    val readinessScore: Int? = null,
    val lowReadiness: Boolean = false,
    val deload: Boolean = false,
    val reentry: Boolean = false,
    val pausedAt: Long? = null,
    val pausedTotalMs: Long = 0,
    val restEndsAt: Long? = null,
    val notes: String? = null,
)

@Serializable
@Entity(
    tableName = "session_exercises",
    foreignKeys = [ForeignKey(entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SessionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val position: Int,
    val exerciseId: String,
    val targetSets: Int,
    val repMin: Int,
    val repMax: Int,
    val rirMin: Int,
    val rirMax: Int,
    val restSec: Int,
    val priority: Int,
    val warmupSets: Int,
    val timed: Boolean,
    val cardioMinutes: Int,
    val supersetGroup: Int? = null,
    val suggestedKg: Double? = null,
    val suggestedReps: Int? = null,
    val suggestion: String? = null,
    val skipped: Boolean = false,
    val substitutedFrom: String? = null,
    val formFlag: Boolean = false,
)

@Serializable
@Entity(
    tableName = "set_logs",
    foreignKeys = [ForeignKey(entity = SessionExerciseEntity::class, parentColumns = ["id"], childColumns = ["sessionExerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionExerciseId")],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionExerciseId: Long,
    val setIndex: Int,
    val weightKg: Double,
    val reps: Int,
    val rir: Int? = null,
    val isWarmup: Boolean = false,
    val completedAt: Long,
)

@Serializable
@Entity(tableName = "custom_foods")
data class CustomFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fibre: Double,
    val servingLabel: String? = null,
    val servingGrams: Double? = null,
    val liquid: Boolean = false,
)

@Serializable
@Entity(tableName = "food_logs", indices = [Index("epochDay")])
data class FoodLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val meal: String,
    val foodRef: String,
    val name: String,
    val grams: Double,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fibre: Double,
    val estimated: Boolean,
    val loggedAt: Long,
)

@Serializable
@Entity(tableName = "saved_meals")
data class SavedMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** JSON list of {foodRef, name, grams, kcal, protein, carbs, fat, fibre, estimated} per item. */
    val itemsJson: String,
)

@Serializable
@Entity(tableName = "water_logs", indices = [Index("epochDay")])
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val ml: Int,
    val at: Long,
)

@Serializable
@Entity(tableName = "body_weights", indices = [Index(value = ["epochDay"], unique = true)])
data class BodyWeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val kg: Double,
)

@Serializable
@Entity(tableName = "measurements", indices = [Index("epochDay")])
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val type: String,
    val cm: Double,
)

@Serializable
@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    /** File name inside the app-private photos directory (never a full external path). */
    val fileName: String,
)

@Serializable
@Entity(tableName = "streak_pauses")
data class StreakPauseEntity(
    @PrimaryKey val weekStartEpochDay: Long,
)

/** Flattened row used by history queries. */
data class SetWithExercise(
    val sessionId: Long,
    val startedAt: Long,
    val exerciseId: String,
    val sessionExerciseId: Long,
    val weightKg: Double,
    val reps: Int,
    val rir: Int?,
    val isWarmup: Boolean,
    val formFlag: Boolean,
    val targetSets: Int,
    val status: String,
)

enum class MeasurementType(val label: String) { WAIST("Waist"), CHEST("Chest"), HIPS("Hips"), ARM("Arm"), THIGH("Thigh"), NECK("Neck") }
