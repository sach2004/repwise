package com.repwise.app.data.repo

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.repwise.app.data.db.*
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.model.Validation
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Versioned, human-readable export of everything the app stores (photos are not embedded). */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAt: Long,
    val settings: Map<String, String>,
    val programs: List<ProgramEntity>,
    val sessions: List<SessionEntity>,
    val sessionExercises: List<SessionExerciseEntity>,
    val sets: List<SetLogEntity>,
    val foodLogs: List<FoodLogEntity>,
    val customFoods: List<CustomFoodEntity>,
    val savedMeals: List<SavedMealEntity>,
    val water: List<WaterLogEntity>,
    val weights: List<BodyWeightEntity>,
    val measurements: List<MeasurementEntity>,
    val pauses: List<StreakPauseEntity>,
) {
    companion object {
        const val FORMAT = "repwise-backup"
        const val VERSION = 1
    }
}

sealed interface ImportResult {
    data class Success(val sessions: Int, val foodLogs: Int) : ImportResult
    data class Failure(val reason: String) : ImportResult
}

@Singleton
class BackupRepository @Inject constructor(
    private val db: AppDatabase,
    private val store: SettingsStore,
    @ApplicationContext private val context: Context,
) {
    suspend fun buildBackup(): BackupFile {
        val w = db.workoutDao(); val n = db.nutritionDao(); val b = db.bodyDao()
        return BackupFile(
            exportedAt = System.currentTimeMillis(), settings = store.exportRaw(), programs = db.programDao().all(),
            sessions = w.allSessions(), sessionExercises = w.allExercises(), sets = w.allSets(),
            foodLogs = n.allLogs(), customFoods = n.allCustom(), savedMeals = n.allMeals(), water = n.allWater(),
            weights = b.allWeights(), measurements = b.allMeasurements(), pauses = b.allPauses(),
        )
    }

    suspend fun exportTo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val text = AppJson.encodeToString(BackupFile.serializer(), buildBackup())
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    /** Validates first, then replaces all data in a single transaction (all-or-nothing). */
    suspend fun importFrom(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { s ->
                val bytes = s.readBytes()
                if (bytes.size > 50 * 1024 * 1024) error("File is too large to be a Repwise backup.")
                String(bytes)
            }
        }.getOrElse { return@withContext ImportResult.Failure(it.message ?: "Couldn't read the file.") }
            ?: return@withContext ImportResult.Failure("Couldn't open the file.")
        val backup = runCatching { AppJson.decodeFromString(BackupFile.serializer(), text) }
            .getOrElse { return@withContext ImportResult.Failure("This isn't a valid Repwise backup file.") }
        validate(backup)?.let { return@withContext ImportResult.Failure(it) }
        restore(backup)
        ImportResult.Success(backup.sessions.size, backup.foodLogs.size)
    }

    fun validate(b: BackupFile): String? {
        if (b.format != BackupFile.FORMAT) return "This isn't a Repwise backup file."
        if (b.version > BackupFile.VERSION) return "This backup was made by a newer version of Repwise. Update the app first."
        b.settings["profile"]?.let { raw ->
            val p = runCatching { AppJson.decodeFromString(UserProfile.serializer(), raw) }.getOrNull() ?: return "The profile in this backup is unreadable."
            if (Validation.problems(p).isNotEmpty()) return "The profile in this backup has invalid values."
        }
        val sessionIds = b.sessions.map { it.id }.toSet()
        if (b.sessionExercises.any { it.sessionId !in sessionIds }) return "The backup's workout data is inconsistent."
        val exIds = b.sessionExercises.map { it.id }.toSet()
        if (b.sets.any { it.sessionExerciseId !in exIds }) return "The backup's set data is inconsistent."
        if (b.sets.any { !Validation.isValidLoad(it.weightKg) || it.reps !in Validation.REPS }) return "The backup contains out-of-range sets."
        if (b.weights.any { it.kg !in Validation.WEIGHT_KG }) return "The backup contains out-of-range weights."
        if (b.foodLogs.any { it.grams < 0 || it.kcal < 0 || !it.kcal.isFinite() }) return "The backup contains invalid food logs."
        return null
    }

    suspend fun restore(b: BackupFile) {
        db.withTransaction {
            db.maintenanceDao().clearAll()
            db.programDao().insertAll(b.programs)
            db.workoutDao().insertSessions(b.sessions)
            db.workoutDao().insertExercisesRaw(b.sessionExercises)
            db.workoutDao().insertSets(b.sets)
            db.nutritionDao().insertAllLogs(b.foodLogs)
            db.nutritionDao().insertAllCustom(b.customFoods)
            db.nutritionDao().insertAllMeals(b.savedMeals)
            db.nutritionDao().insertAllWater(b.water)
            db.bodyDao().insertAllWeights(b.weights)
            db.bodyDao().insertAllMeasurements(b.measurements)
            db.bodyDao().insertAllPauses(b.pauses)
        }
        store.importRaw(b.settings)
    }

    /** Deletes the database, settings and progress photos. */
    suspend fun deleteEverything() = withContext(Dispatchers.IO) {
        db.withTransaction { db.maintenanceDao().clearAll() }
        store.clear()
        File(context.filesDir, "photos").deleteRecursively()
    }
}
