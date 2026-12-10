package com.repwise.app.data.repo

import android.content.Context
import android.net.Uri
import com.repwise.app.content.food.Food
import com.repwise.app.content.food.FoodDatabase
import com.repwise.app.content.food.FoodSource
import com.repwise.app.content.food.DietTag
import com.repwise.app.content.food.Serving
import com.repwise.app.data.db.AppDatabase
import com.repwise.app.data.db.BodyWeightEntity
import com.repwise.app.data.db.CustomFoodEntity
import com.repwise.app.data.db.FoodLogEntity
import com.repwise.app.data.db.MeasurementEntity
import com.repwise.app.data.db.PhotoEntity
import com.repwise.app.data.db.SavedMealEntity
import com.repwise.app.data.db.StreakPauseEntity
import com.repwise.app.data.db.WaterLogEntity
import com.repwise.app.domain.model.MealType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SavedItem(
    val foodRef: String, val name: String, val grams: Double, val kcal: Double, val protein: Double,
    val carbs: Double, val fat: Double, val fibre: Double, val estimated: Boolean,
)

fun CustomFoodEntity.toFood(): Food = Food(
    id = "custom_$id", name = name, kcal = kcal, protein = protein, carbs = carbs, fat = fat, fibre = fibre,
    source = FoodSource.CUSTOM, diet = DietTag.VEGAN,
    servings = if (servingLabel != null && servingGrams != null) listOf(Serving(servingLabel, servingGrams)) else emptyList(),
    liquid = liquid,
)

@Singleton
class NutritionRepository @Inject constructor(private val db: AppDatabase) {
    private val dao = db.nutritionDao()

    fun day(epochDay: Long): Flow<List<FoodLogEntity>> = dao.observeDay(epochDay)
    fun water(epochDay: Long): Flow<Int> = dao.observeWater(epochDay)
    val loggedDays: Flow<List<Long>> = dao.observeLoggedDays()
    val customFoods: Flow<List<Food>> = dao.observeCustom().map { list -> list.map { it.toFood() } }
    val savedMeals: Flow<List<SavedMealEntity>> = dao.observeMeals()

    suspend fun log(food: Food, grams: Double, meal: MealType, epochDay: Long) {
        val m = food.scaled(grams)
        dao.insertLog(
            FoodLogEntity(
                epochDay = epochDay, meal = meal.name, foodRef = food.id, name = food.name, grams = grams,
                kcal = m.kcal, protein = m.protein, carbs = m.carbs, fat = m.fat, fibre = m.fibre,
                estimated = food.source.isEstimate, loggedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun logCombo(comboId: String, meal: MealType, epochDay: Long) {
        val combo = FoodDatabase.combos.firstOrNull { it.id == comboId } ?: return
        combo.items.forEach { (id, g) -> FoodDatabase.get(id)?.let { log(it, g, meal, epochDay) } }
    }

    suspend fun delete(id: Long) = dao.deleteLog(id)

    suspend fun addCustom(name: String, kcal: Double, protein: Double, carbs: Double, fat: Double, fibre: Double, servingLabel: String?, servingGrams: Double?, liquid: Boolean): Food {
        val id = dao.insertCustom(CustomFoodEntity(name = name.trim().take(80), kcal = kcal, protein = protein, carbs = carbs, fat = fat, fibre = fibre, servingLabel = servingLabel, servingGrams = servingGrams, liquid = liquid))
        return CustomFoodEntity(id, name, kcal, protein, carbs, fat, fibre, servingLabel, servingGrams, liquid).toFood()
    }

    suspend fun deleteCustom(foodId: String) { foodId.removePrefix("custom_").toLongOrNull()?.let { dao.deleteCustom(it) } }

    suspend fun saveMeal(name: String, logs: List<FoodLogEntity>) {
        val items = logs.map { SavedItem(it.foodRef, it.name, it.grams, it.kcal, it.protein, it.carbs, it.fat, it.fibre, it.estimated) }
        dao.insertMeal(SavedMealEntity(name = name.trim().take(60), itemsJson = AppJson.encodeToString(ListSerializer(SavedItem.serializer()), items)))
    }

    fun mealItems(m: SavedMealEntity): List<SavedItem> =
        runCatching { AppJson.decodeFromString(ListSerializer(SavedItem.serializer()), m.itemsJson) }.getOrDefault(emptyList())

    suspend fun logSavedMeal(m: SavedMealEntity, meal: MealType, epochDay: Long) {
        val now = System.currentTimeMillis()
        dao.insertLogs(mealItems(m).map {
            FoodLogEntity(epochDay = epochDay, meal = meal.name, foodRef = it.foodRef, name = it.name, grams = it.grams, kcal = it.kcal,
                protein = it.protein, carbs = it.carbs, fat = it.fat, fibre = it.fibre, estimated = it.estimated, loggedAt = now)
        })
    }

    suspend fun deleteMeal(id: Long) = dao.deleteMeal(id)
    suspend fun addWater(epochDay: Long, ml: Int) = dao.insertWater(WaterLogEntity(epochDay = epochDay, ml = ml, at = System.currentTimeMillis()))
    suspend fun undoWater(epochDay: Long) = dao.undoLastWater(epochDay)
    suspend fun recentFoodRefs(): List<String> = dao.recent().map { it.foodRef }.distinct().take(8)
}

@Singleton
class BodyRepository @Inject constructor(private val db: AppDatabase, @ApplicationContext private val context: Context) {
    private val dao = db.bodyDao()
    val weights = dao.observeWeights()
    val measurements = dao.observeMeasurements()
    val photos = dao.observePhotos()
    val pauses = dao.observePauses()

    val photoDir: File get() = File(context.filesDir, "photos").apply { mkdirs() }

    suspend fun logWeight(epochDay: Long, kg: Double) {
        val existing = dao.weightOn(epochDay)
        dao.upsertWeight(BodyWeightEntity(id = existing?.id ?: 0, epochDay = epochDay, kg = kg))
    }
    suspend fun deleteWeight(id: Long) = dao.deleteWeight(id)
    suspend fun addMeasurement(epochDay: Long, type: String, cm: Double) = dao.insertMeasurement(MeasurementEntity(epochDay = epochDay, type = type, cm = cm))
    suspend fun deleteMeasurement(id: Long) = dao.deleteMeasurement(id)

    /** Copies a picked image into app-private storage; the original stays where it was. */
    suspend fun addPhoto(uri: Uri, epochDay: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val name = "p_${UUID.randomUUID()}.jpg"
            context.contentResolver.openInputStream(uri)?.use { input -> File(photoDir, name).outputStream().use { input.copyTo(it) } } ?: return@runCatching false
            dao.insertPhoto(PhotoEntity(epochDay = epochDay, fileName = name))
            true
        }.getOrDefault(false)
    }

    suspend fun deletePhoto(p: PhotoEntity) = withContext(Dispatchers.IO) {
        File(photoDir, p.fileName).delete()
        dao.deletePhoto(p.id)
    }

    suspend fun setPaused(weekStartEpochDay: Long, paused: Boolean) =
        if (paused) dao.insertPause(StreakPauseEntity(weekStartEpochDay)) else dao.deletePause(weekStartEpochDay)
}
