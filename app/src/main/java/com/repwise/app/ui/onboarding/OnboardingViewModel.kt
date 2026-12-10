package com.repwise.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.data.repo.ActiveProgram
import com.repwise.app.data.repo.BodyRepository
import com.repwise.app.data.repo.ProgramRepository
import com.repwise.app.domain.model.*
import com.repwise.app.domain.nutrition.NutritionCalculator
import com.repwise.app.domain.nutrition.NutritionTargets
import com.repwise.app.ui.common.today
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingForm(
    val step: Int = 0,
    val age: String = "",
    val sex: Sex = Sex.UNSPECIFIED,
    val height: String = "",
    val weight: String = "",
    val target: String = "",
    val profile: UserProfile = UserProfile(),
    val saving: Boolean = false,
) {
    val ageV get() = com.repwise.app.domain.model.Validation.parseInt(age)
    val heightV get() = com.repwise.app.domain.model.Validation.parseDecimal(height)
    val weightV get() = com.repwise.app.domain.model.Validation.parseDecimal(weight)
    val targetV get() = com.repwise.app.domain.model.Validation.parseDecimal(target)
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val store: SettingsStore,
    private val programs: ProgramRepository,
    private val body: BodyRepository,
) : ViewModel() {
    private val _form = MutableStateFlow(OnboardingForm())
    val form: StateFlow<OnboardingForm> = _form.asStateFlow()
    val lastStep = 6

    fun update(f: (OnboardingForm) -> OnboardingForm) = _form.update(f)
    fun profile(f: (UserProfile) -> UserProfile) = _form.update { it.copy(profile = f(it.profile)) }

    fun canContinue(f: OnboardingForm): Boolean = when (f.step) {
        1 -> Validation.isValidAge(f.ageV) && Validation.isValidHeight(f.heightV) && Validation.isValidWeight(f.weightV) &&
            (f.target.isBlank() || Validation.isValidWeight(f.targetV))
        3 -> f.profile.trainingDays.size == f.profile.daysPerWeek
        else -> true
    }

    fun next() = _form.update { if (canContinue(it)) it.copy(step = (it.step + 1).coerceAtMost(lastStep)) else it }
    fun back() = _form.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }

    fun setDays(n: Int) = profile { p ->
        val suggested = when (n) {
            1 -> setOf(3); 2 -> setOf(2, 5); 3 -> setOf(1, 3, 5); 4 -> setOf(1, 2, 4, 5); 5 -> setOf(1, 2, 3, 5, 6); else -> setOf(1, 2, 3, 4, 5, 6)
        }
        p.copy(daysPerWeek = n, trainingDays = suggested)
    }

    /** Weekday chips drive the days-per-week count (1–6; a rest day is always kept). */
    fun toggleDay(d: Int) = profile { p ->
        val set = when {
            d in p.trainingDays && p.trainingDays.size > 1 -> p.trainingDays - d
            d !in p.trainingDays && p.trainingDays.size < 6 -> p.trainingDays + d
            else -> p.trainingDays
        }
        p.copy(trainingDays = set, daysPerWeek = set.size)
    }

    fun setLocation(l: Location) = profile { it.copy(location = l, equipment = if (l == Location.GYM) Equipment.FULL_GYM else Equipment.HOME_DEFAULT) }

    fun finish(onDone: () -> Unit) {
        val f = _form.value
        val p = f.profile.copy(
            age = f.ageV ?: 28, sex = f.sex, heightCm = f.heightV ?: 170.0, weightKg = f.weightV ?: 70.0,
            targetWeightKg = f.targetV, onboardingComplete = true,
        )
        if (Validation.problems(p).isNotEmpty()) return
        _form.update { it.copy(saving = true) }
        viewModelScope.launch {
            store.saveProfile(p)
            body.logWeight(today(), p.weightKg)
            programs.regenerate(p)
            onDone()
        }
    }
}

data class PlanRevealState(val profile: UserProfile? = null, val program: ActiveProgram? = null, val targets: NutritionTargets? = null)

@HiltViewModel
class PlanRevealViewModel @Inject constructor(store: SettingsStore, programs: ProgramRepository) : ViewModel() {
    val state: StateFlow<PlanRevealState> = combine(store.profile, programs.active, store.overrides) { p, prog, o ->
        PlanRevealState(p, prog, p?.let { NutritionCalculator.targets(it, o) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlanRevealState())
}
