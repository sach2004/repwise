package com.repwise.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProgramEntity::class, SessionEntity::class, SessionExerciseEntity::class, SetLogEntity::class,
        CustomFoodEntity::class, FoodLogEntity::class, SavedMealEntity::class, WaterLogEntity::class,
        BodyWeightEntity::class, MeasurementEntity::class, PhotoEntity::class, StreakPauseEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun programDao(): ProgramDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun nutritionDao(): NutritionDao
    abstract fun bodyDao(): BodyDao
    abstract fun maintenanceDao(): MaintenanceDao

    companion object {
        const val NAME = "repwise.db"
    }
}
