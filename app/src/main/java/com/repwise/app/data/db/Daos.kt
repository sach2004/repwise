package com.repwise.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProgramDao {
    @Query("SELECT * FROM programs WHERE active = 1 ORDER BY id DESC LIMIT 1")
    abstract fun observeActive(): Flow<ProgramEntity?>

    @Query("SELECT * FROM programs WHERE active = 1 ORDER BY id DESC LIMIT 1")
    abstract suspend fun active(): ProgramEntity?

    @Query("UPDATE programs SET active = 0")
    abstract suspend fun deactivateAll()

    @Insert
    abstract suspend fun insert(p: ProgramEntity): Long

    @androidx.room.Update
    abstract suspend fun update(p: ProgramEntity)

    @Query("SELECT * FROM programs WHERE id = :id")
    abstract suspend fun byId(id: Long): ProgramEntity?

    @Transaction
    open suspend fun replaceActive(p: ProgramEntity): Long {
        deactivateAll()
        return insert(p)
    }

    @Query("SELECT * FROM programs") abstract suspend fun all(): List<ProgramEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertAll(items: List<ProgramEntity>)
}

@Dao
interface WorkoutDao {
    @Insert suspend fun insertSession(s: SessionEntity): Long
    @Update suspend fun updateSession(s: SessionEntity)
    @Query("SELECT * FROM workout_sessions WHERE id = :id") suspend fun session(id: Long): SessionEntity?
    @Query("SELECT * FROM workout_sessions WHERE id = :id") fun observeSession(id: Long): Flow<SessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY id DESC LIMIT 1")
    fun observeInProgress(): Flow<SessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY id DESC LIMIT 1")
    suspend fun inProgress(): SessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC")
    fun observeCompleted(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC LIMIT 1")
    suspend fun lastCompleted(): SessionEntity?

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE status = 'COMPLETED' AND programId = :programId")
    suspend fun completedCount(programId: Long): Int

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE status = 'COMPLETED' AND programId = :programId")
    fun observeCompletedCount(programId: Long): Flow<Int>

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startedAt DESC LIMIT :n")
    suspend fun recentCompleted(n: Int): List<SessionEntity>

    @Query("DELETE FROM workout_sessions WHERE id = :id") suspend fun deleteSession(id: Long)

    @Insert suspend fun insertExercises(items: List<SessionExerciseEntity>): List<Long>
    @Update suspend fun updateExercise(e: SessionExerciseEntity)
    @Query("SELECT * FROM session_exercises WHERE id = :id") suspend fun exercise(id: Long): SessionExerciseEntity?
    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY position")
    fun observeExercises(sessionId: Long): Flow<List<SessionExerciseEntity>>
    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY position")
    suspend fun exercises(sessionId: Long): List<SessionExerciseEntity>

    @Insert suspend fun insertSet(s: SetLogEntity): Long
    @Update suspend fun updateSet(s: SetLogEntity)
    @Query("DELETE FROM set_logs WHERE id = :id") suspend fun deleteSet(id: Long)
    @Query("SELECT * FROM set_logs WHERE sessionExerciseId IN (SELECT id FROM session_exercises WHERE sessionId = :sessionId) ORDER BY completedAt")
    fun observeSetsForSession(sessionId: Long): Flow<List<SetLogEntity>>
    @Query("SELECT * FROM set_logs WHERE sessionExerciseId IN (SELECT id FROM session_exercises WHERE sessionId = :sessionId) ORDER BY completedAt")
    suspend fun setsForSession(sessionId: Long): List<SetLogEntity>

    /** All logged sets for an exercise from completed sessions, newest session first. */
    @Query(
        """SELECT s.id AS sessionId, s.startedAt AS startedAt, e.exerciseId AS exerciseId, e.id AS sessionExerciseId,
                  l.weightKg AS weightKg, l.reps AS reps, l.rir AS rir, l.isWarmup AS isWarmup, e.formFlag AS formFlag,
                  e.targetSets AS targetSets, s.status AS status
           FROM set_logs l JOIN session_exercises e ON l.sessionExerciseId = e.id
           JOIN workout_sessions s ON e.sessionId = s.id
           WHERE e.exerciseId = :exerciseId AND s.status = 'COMPLETED' AND s.id != :excludeSessionId
           ORDER BY s.startedAt DESC, l.setIndex ASC""",
    )
    suspend fun historyFor(exerciseId: String, excludeSessionId: Long = -1): List<SetWithExercise>

    @Query(
        """SELECT s.id AS sessionId, s.startedAt AS startedAt, e.exerciseId AS exerciseId, e.id AS sessionExerciseId,
                  l.weightKg AS weightKg, l.reps AS reps, l.rir AS rir, l.isWarmup AS isWarmup, e.formFlag AS formFlag,
                  e.targetSets AS targetSets, s.status AS status
           FROM set_logs l JOIN session_exercises e ON l.sessionExerciseId = e.id
           JOIN workout_sessions s ON e.sessionId = s.id
           WHERE s.status = 'COMPLETED' ORDER BY s.startedAt ASC""",
    )
    fun observeAllCompletedSets(): Flow<List<SetWithExercise>>

    @Query("SELECT * FROM workout_sessions") suspend fun allSessions(): List<SessionEntity>
    @Query("SELECT * FROM session_exercises") suspend fun allExercises(): List<SessionExerciseEntity>
    @Query("SELECT * FROM set_logs") suspend fun allSets(): List<SetLogEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSessions(items: List<SessionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertExercisesRaw(items: List<SessionExerciseEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSets(items: List<SetLogEntity>)
}

@Dao
interface NutritionDao {
    @Insert suspend fun insertLog(l: FoodLogEntity): Long
    @Insert suspend fun insertLogs(l: List<FoodLogEntity>)
    @Query("DELETE FROM food_logs WHERE id = :id") suspend fun deleteLog(id: Long)
    @Query("SELECT * FROM food_logs WHERE epochDay = :day ORDER BY loggedAt") fun observeDay(day: Long): Flow<List<FoodLogEntity>>
    @Query("SELECT DISTINCT epochDay FROM food_logs") fun observeLoggedDays(): Flow<List<Long>>
    @Query("SELECT * FROM food_logs ORDER BY loggedAt DESC LIMIT 40") suspend fun recent(): List<FoodLogEntity>

    @Insert suspend fun insertCustom(f: CustomFoodEntity): Long
    @Query("DELETE FROM custom_foods WHERE id = :id") suspend fun deleteCustom(id: Long)
    @Query("SELECT * FROM custom_foods ORDER BY name") fun observeCustom(): Flow<List<CustomFoodEntity>>

    @Insert suspend fun insertMeal(m: SavedMealEntity): Long
    @Query("DELETE FROM saved_meals WHERE id = :id") suspend fun deleteMeal(id: Long)
    @Query("SELECT * FROM saved_meals ORDER BY name") fun observeMeals(): Flow<List<SavedMealEntity>>

    @Insert suspend fun insertWater(w: WaterLogEntity): Long
    @Query("DELETE FROM water_logs WHERE id = (SELECT id FROM water_logs WHERE epochDay = :day ORDER BY at DESC LIMIT 1)")
    suspend fun undoLastWater(day: Long)
    @Query("SELECT COALESCE(SUM(ml), 0) FROM water_logs WHERE epochDay = :day") fun observeWater(day: Long): Flow<Int>

    @Query("SELECT * FROM food_logs") suspend fun allLogs(): List<FoodLogEntity>
    @Query("SELECT * FROM custom_foods") suspend fun allCustom(): List<CustomFoodEntity>
    @Query("SELECT * FROM saved_meals") suspend fun allMeals(): List<SavedMealEntity>
    @Query("SELECT * FROM water_logs") suspend fun allWater(): List<WaterLogEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllLogs(items: List<FoodLogEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllCustom(items: List<CustomFoodEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllMeals(items: List<SavedMealEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllWater(items: List<WaterLogEntity>)
}

@Dao
interface BodyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertWeight(w: BodyWeightEntity)
    @Query("DELETE FROM body_weights WHERE id = :id") suspend fun deleteWeight(id: Long)
    @Query("SELECT * FROM body_weights ORDER BY epochDay") fun observeWeights(): Flow<List<BodyWeightEntity>>
    @Query("SELECT * FROM body_weights WHERE epochDay = :day") suspend fun weightOn(day: Long): BodyWeightEntity?

    @Insert suspend fun insertMeasurement(m: MeasurementEntity)
    @Query("DELETE FROM measurements WHERE id = :id") suspend fun deleteMeasurement(id: Long)
    @Query("SELECT * FROM measurements ORDER BY epochDay DESC") fun observeMeasurements(): Flow<List<MeasurementEntity>>

    @Insert suspend fun insertPhoto(p: PhotoEntity)
    @Query("DELETE FROM photos WHERE id = :id") suspend fun deletePhoto(id: Long)
    @Query("SELECT * FROM photos ORDER BY epochDay DESC") fun observePhotos(): Flow<List<PhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPause(p: StreakPauseEntity)
    @Query("DELETE FROM streak_pauses WHERE weekStartEpochDay = :week") suspend fun deletePause(week: Long)
    @Query("SELECT * FROM streak_pauses") fun observePauses(): Flow<List<StreakPauseEntity>>

    @Query("SELECT * FROM body_weights") suspend fun allWeights(): List<BodyWeightEntity>
    @Query("SELECT * FROM measurements") suspend fun allMeasurements(): List<MeasurementEntity>
    @Query("SELECT * FROM photos") suspend fun allPhotos(): List<PhotoEntity>
    @Query("SELECT * FROM streak_pauses") suspend fun allPauses(): List<StreakPauseEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllWeights(items: List<BodyWeightEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllMeasurements(items: List<MeasurementEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllPauses(items: List<StreakPauseEntity>)
}

@Dao
abstract class MaintenanceDao {
    @Query("DELETE FROM set_logs") abstract suspend fun clearSets()
    @Query("DELETE FROM session_exercises") abstract suspend fun clearSessionExercises()
    @Query("DELETE FROM workout_sessions") abstract suspend fun clearSessions()
    @Query("DELETE FROM programs") abstract suspend fun clearPrograms()
    @Query("DELETE FROM food_logs") abstract suspend fun clearFoodLogs()
    @Query("DELETE FROM custom_foods") abstract suspend fun clearCustomFoods()
    @Query("DELETE FROM saved_meals") abstract suspend fun clearSavedMeals()
    @Query("DELETE FROM water_logs") abstract suspend fun clearWater()
    @Query("DELETE FROM body_weights") abstract suspend fun clearWeights()
    @Query("DELETE FROM measurements") abstract suspend fun clearMeasurements()
    @Query("DELETE FROM photos") abstract suspend fun clearPhotos()
    @Query("DELETE FROM streak_pauses") abstract suspend fun clearPauses()

    @androidx.room.Transaction
    open suspend fun clearAll() {
        clearSets(); clearSessionExercises(); clearSessions(); clearPrograms()
        clearFoodLogs(); clearCustomFoods(); clearSavedMeals(); clearWater()
        clearWeights(); clearMeasurements(); clearPhotos(); clearPauses()
    }
}
