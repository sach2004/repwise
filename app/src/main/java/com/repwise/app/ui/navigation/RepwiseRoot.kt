package com.repwise.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.repwise.app.core.designsystem.R
import com.repwise.app.data.prefs.SettingsStore
import com.repwise.app.ui.home.HomeScreen
import com.repwise.app.ui.learn.ArticleScreen
import com.repwise.app.ui.learn.LearnScreen
import com.repwise.app.ui.nutrition.FoodSearchScreen
import com.repwise.app.ui.nutrition.NutritionScreen
import com.repwise.app.ui.nutrition.TargetsScreen
import com.repwise.app.ui.onboarding.OnboardingScreen
import com.repwise.app.ui.onboarding.PlanRevealScreen
import com.repwise.app.ui.profile.EditProfileScreen
import com.repwise.app.ui.profile.ProfileScreen
import com.repwise.app.ui.profile.RemindersScreen
import com.repwise.app.ui.progress.BodyScreen
import com.repwise.app.ui.progress.HistoryScreen
import com.repwise.app.ui.progress.ProgressScreen
import com.repwise.app.ui.workout.ActiveWorkoutScreen
import com.repwise.app.ui.workout.ExerciseDetailScreen
import com.repwise.app.ui.workout.ExerciseLibraryScreen
import com.repwise.app.ui.workout.SessionPreviewScreen
import com.repwise.app.ui.workout.TrainScreen
import com.repwise.app.ui.workout.WorkoutSummaryScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

object Routes {
    const val ONBOARDING = "onboarding"
    const val PLAN_REVEAL = "plan_reveal"
    const val HOME = "home"
    const val TRAIN = "train"
    const val NUTRITION = "nutrition"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val PREVIEW = "preview/{day}"
    const val WORKOUT = "workout"
    const val SUMMARY = "summary/{id}"
    const val EXERCISE = "exercise/{id}"
    const val LIBRARY = "library"
    const val FOOD_SEARCH = "food/{meal}/{day}"
    const val TARGETS = "targets"
    const val BODY = "body"
    const val HISTORY = "history"
    const val LEARN = "learn"
    const val ARTICLE = "article/{id}"
    const val REMINDERS = "reminders"
    const val EDIT_PROFILE = "edit_profile"

    fun preview(day: Int) = "preview/$day"
    fun summary(id: Long) = "summary/$id"
    fun exercise(id: String) = "exercise/$id"
    fun food(meal: String, day: Long) = "food/$meal/$day"
    fun article(id: String) = "article/$id"
}

sealed interface StartState { data object Loading : StartState; data object Onboarding : StartState; data object Main : StartState }

@HiltViewModel
class RootViewModel @Inject constructor(store: SettingsStore) : ViewModel() {
    val start = store.profile.map { p -> if (p?.onboardingComplete == true) StartState.Main else StartState.Onboarding }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StartState.Loading)
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab(Routes.HOME, "Today", Icons.Outlined.Home),
    Tab(Routes.TRAIN, "Train", Icons.Outlined.FitnessCenter),
    Tab(Routes.NUTRITION, "Nutrition", Icons.Outlined.Restaurant),
    Tab(Routes.PROGRESS, "Progress", Icons.Outlined.Insights),
    Tab(Routes.PROFILE, "Profile", Icons.Outlined.Person),
)

fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun RepwiseRoot(vm: RootViewModel = hiltViewModel()) {
    val start by vm.start.collectAsStateWithLifecycle()
    if (start == StartState.Loading) {
        Box(Modifier.fillMaxSize().background(R.colors.bg))
        return
    }
    // Freeze the start destination: later profile changes must not reset the back stack.
    val startRoute = androidx.compose.runtime.remember { if (start == StartState.Main) Routes.HOME else Routes.ONBOARDING }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val showBar = tabs.any { it.route == current }

    Scaffold(
        containerColor = R.colors.bg,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = R.colors.surface, tonalElevation = androidx.compose.ui.unit.Dp(0f)) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = current == t.route,
                            onClick = { nav.goTab(t.route) },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label, style = R.type.caption) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = R.colors.accent, selectedTextColor = R.colors.accent,
                                indicatorColor = R.colors.accentSoft, unselectedIconColor = R.colors.textTertiary,
                                unselectedTextColor = R.colors.textTertiary,
                            ),
                        )
                    }
                }
            }
        },
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier.padding(bottom = inner.calculateBottomPadding()),
            enterTransition = { fadeIn() }, exitTransition = { fadeOut() },
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onDone = { nav.navigate(Routes.PLAN_REVEAL) { popUpTo(Routes.ONBOARDING) { inclusive = true } } })
            }
            composable(Routes.PLAN_REVEAL) {
                PlanRevealScreen(onContinue = { nav.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } } })
            }
            composable(Routes.HOME) {
                HomeScreen(
                    onStartDay = { nav.navigate(Routes.preview(it)) },
                    onResume = { nav.navigate(Routes.WORKOUT) },
                    onNutrition = { nav.goTab(Routes.NUTRITION) },
                    onProgress = { nav.goTab(Routes.PROGRESS) },
                    onArticle = { nav.navigate(Routes.article(it)) },
                )
            }
            composable(Routes.TRAIN) {
                TrainScreen(
                    onPreview = { nav.navigate(Routes.preview(it)) },
                    onResume = { nav.navigate(Routes.WORKOUT) },
                    onExercise = { nav.navigate(Routes.exercise(it)) },
                    onLibrary = { nav.navigate(Routes.LIBRARY) },
                    onEditSetup = { nav.navigate(Routes.EDIT_PROFILE) },
                )
            }
            composable(Routes.NUTRITION) {
                NutritionScreen(onAddFood = { meal, day -> nav.navigate(Routes.food(meal, day)) }, onTargets = { nav.navigate(Routes.TARGETS) })
            }
            composable(Routes.PROGRESS) {
                ProgressScreen(onBody = { nav.navigate(Routes.BODY) }, onHistory = { nav.navigate(Routes.HISTORY) }, onSession = { nav.navigate(Routes.summary(it)) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onEditProfile = { nav.navigate(Routes.EDIT_PROFILE) }, onReminders = { nav.navigate(Routes.REMINDERS) },
                    onLearn = { nav.navigate(Routes.LEARN) }, onTargets = { nav.navigate(Routes.TARGETS) },
                    onDeleted = { nav.navigate(Routes.ONBOARDING) { popUpTo(0) { inclusive = true } } },
                )
            }
            composable(Routes.PREVIEW, arguments = listOf(navArgument("day") { type = NavType.IntType })) { e ->
                SessionPreviewScreen(
                    dayIndex = e.arguments?.getInt("day") ?: 0,
                    onBack = { nav.popBackStack() },
                    onStarted = { nav.navigate(Routes.WORKOUT) { popUpTo(Routes.PREVIEW) { inclusive = true } } },
                    onExercise = { nav.navigate(Routes.exercise(it)) },
                )
            }
            composable(Routes.WORKOUT) {
                ActiveWorkoutScreen(
                    onExit = { nav.popBackStack() },
                    onFinished = { id -> nav.navigate(Routes.summary(id)) { popUpTo(Routes.WORKOUT) { inclusive = true } } },
                    onExercise = { nav.navigate(Routes.exercise(it)) },
                    onArticle = { nav.navigate(Routes.article(it)) },
                )
            }
            composable(Routes.SUMMARY, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                WorkoutSummaryScreen(
                    sessionId = e.arguments?.getLong("id") ?: 0L,
                    onDone = { nav.goTab(Routes.HOME) },
                    onReopened = { nav.navigate(Routes.WORKOUT) { popUpTo(Routes.SUMMARY) { inclusive = true } } },
                )
            }
            composable(Routes.EXERCISE, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                ExerciseDetailScreen(id = e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() }, onExercise = { nav.navigate(Routes.exercise(it)) })
            }
            composable(Routes.LIBRARY) { ExerciseLibraryScreen(onBack = { nav.popBackStack() }, onExercise = { nav.navigate(Routes.exercise(it)) }) }
            composable(Routes.FOOD_SEARCH, arguments = listOf(navArgument("meal") { type = NavType.StringType }, navArgument("day") { type = NavType.LongType })) { e ->
                FoodSearchScreen(meal = e.arguments?.getString("meal") ?: "SNACK", epochDay = e.arguments?.getLong("day") ?: 0L, onBack = { nav.popBackStack() })
            }
            composable(Routes.TARGETS) { TargetsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.BODY) { BodyScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.HISTORY) { HistoryScreen(onBack = { nav.popBackStack() }, onSession = { nav.navigate(Routes.summary(it)) }) }
            composable(Routes.LEARN) { LearnScreen(onBack = { nav.popBackStack() }, onArticle = { nav.navigate(Routes.article(it)) }) }
            composable(Routes.ARTICLE, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                ArticleScreen(id = e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() })
            }
            composable(Routes.REMINDERS) { RemindersScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EDIT_PROFILE) { EditProfileScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
