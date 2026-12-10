package com.repwise.app.ui.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.repwise.app.content.food.Food
import com.repwise.app.content.food.FoodDatabase
import com.repwise.app.data.db.FoodLogEntity
import com.repwise.app.data.db.SavedMealEntity
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.BodyRepository
import com.repwise.app.data.repo.NutritionRepository
import com.repwise.app.domain.model.MealType
import com.repwise.app.domain.model.UserProfile
import com.repwise.app.domain.model.Validation
import com.repwise.app.domain.nutrition.NutritionCalculator
import com.repwise.app.domain.nutrition.NutritionOverrides
import com.repwise.app.domain.nutrition.NutritionTargets
import com.repwise.app.domain.nutrition.WeightTrend
import com.repwise.app.ui.common.today
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class NutritionState(
    val day: Long = today(),
    val profile: UserProfile? = null,
    val targets: NutritionTargets? = null,
    val logs: List<FoodLogEntity> = emptyList(),
    val water: Int = 0,
) {
    val kcal get() = logs.sumOf { it.kcal }
    val protein get() = logs.sumOf { it.protein }
    val carbs get() = logs.sumOf { it.carbs }
    val fat get() = logs.sumOf { it.fat }
    val fibre get() = logs.sumOf { it.fibre }
    fun meal(m: MealType) = logs.filter { it.meal == m.name }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val repo: NutritionRepository,
    store: SettingsStore,
) : ViewModel() {
    private val day = MutableStateFlow(today())

    val state: StateFlow<NutritionState> = day.flatMapLatest { d ->
        combine(store.profile, store.overrides, repo.day(d), repo.water(d)) { p, o, logs, water ->
            val training = p?.trainingDays?.contains(LocalDate.ofEpochDay(d).dayOfWeek.value) == true
            NutritionState(d, p, p?.let { NutritionCalculator.targets(it, o, training) }, logs, water)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NutritionState())

    fun shiftDay(delta: Int) { day.value = (day.value + delta).coerceAtMost(today()) }
    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }
    fun addWater(ml: Int) = viewModelScope.launch { repo.addWater(day.value, ml) }
    fun undoWater() = viewModelScope.launch { repo.undoWater(day.value) }
    fun saveMeal(name: String, logs: List<FoodLogEntity>) = viewModelScope.launch { if (name.isNotBlank() && logs.isNotEmpty()) repo.saveMeal(name, logs) }
}

data class FoodSearchState(
    val query: String = "",
    val results: List<Food> = emptyList(),
    val custom: List<Food> = emptyList(),
    val saved: List<SavedMealEntity> = emptyList(),
    val recent: List<Food> = emptyList(),
    val profile: UserProfile? = null,
)

@HiltViewModel
class FoodSearchViewModel @Inject constructor(
    private val repo: NutritionRepository,
    store: SettingsStore,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val recent = MutableStateFlow<List<Food>>(emptyList())

    val state: StateFlow<FoodSearchState> = combine(query, repo.customFoods, repo.savedMeals, store.profile, recent) { q, custom, saved, p, rec ->
        val allergens = p?.allergies ?: emptySet()
        val results = FoodDatabase.search(q, p?.dietType, custom).filter { f -> f.allergens.none { it.name in allergens } }
        FoodSearchState(q, results, custom, saved, rec, p)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FoodSearchState())

    init {
        viewModelScope.launch {
            val refs = repo.recentFoodRefs()
            recent.value = refs.mapNotNull { FoodDatabase.get(it) }
        }
    }

    fun setQuery(q: String) { query.value = q.take(60) }
    fun log(food: Food, grams: Double, meal: MealType, day: Long) = viewModelScope.launch { if (Validation.isValidGrams(grams)) repo.log(food, grams, meal, day) }
    fun logCombo(id: String, meal: MealType, day: Long) = viewModelScope.launch { repo.logCombo(id, meal, day) }
    fun logSaved(m: SavedMealEntity, meal: MealType, day: Long) = viewModelScope.launch { repo.logSavedMeal(m, meal, day) }
    fun deleteSaved(id: Long) = viewModelScope.launch { repo.deleteMeal(id) }
    fun deleteCustom(f: Food) = viewModelScope.launch { repo.deleteCustom(f.id) }
    fun mealSummary(m: SavedMealEntity) = repo.mealItems(m)

    fun addCustom(name: String, kcal: Double, p: Double, c: Double, f: Double, fibre: Double, servingLabel: String?, servingGrams: Double?, liquid: Boolean, then: (Food) -> Unit) =
        viewModelScope.launch { then(repo.addCustom(name, kcal, p, c, f, fibre, servingLabel, servingGrams, liquid)) }
}

data class TargetsState(
    val profile: UserProfile? = null,
    val overrides: NutritionOverrides = NutritionOverrides(),
    val targets: NutritionTargets? = null,
    val weeklyRate: Double? = null,
    val suggestion: Int? = null,
)

@HiltViewModel
class TargetsViewModel @Inject constructor(private val store: SettingsStore, body: BodyRepository) : ViewModel() {
    val state: StateFlow<TargetsState> = combine(store.profile, store.overrides, body.weights) { p, o, w ->
        val pts = w.map { WeightTrend.Point(LocalDate.ofEpochDay(it.epochDay), it.kg) }
        val rate = WeightTrend.weeklyRate(pts)
        TargetsState(p, o, p?.let { NutritionCalculator.targets(it, o) }, rate, p?.let { NutritionCalculator.adaptiveSuggestion(it, rate, WeightTrend.spanDays(pts)) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TargetsState())

    fun save(o: NutritionOverrides) = viewModelScope.launch { store.saveOverrides(o) }
    fun applySuggestion(delta: Int) = viewModelScope.launch {
        val s = state.value
        val current = s.targets?.calories ?: return@launch
        store.saveOverrides(s.overrides.copy(calories = current + delta))
    }
}
