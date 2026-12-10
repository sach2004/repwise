package com.repwise.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.repwise.app.core.designsystem.RMotion
import com.repwise.app.core.designsystem.rememberHaptics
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

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)
private val tabs = listOf(
    Tab(Routes.HOME, "Today", Icons.Outlined.Home, Icons.Rounded.Home),
    Tab(Routes.TRAIN, "Train", Icons.Outlined.FitnessCenter, Icons.Rounded.FitnessCenter),
    Tab(Routes.NUTRITION, "Food", Icons.Outlined.Restaurant, Icons.Rounded.Restaurant),
    Tab(Routes.PROGRESS, "Progress", Icons.Outlined.Insights, Icons.Rounded.Insights),
    Tab(Routes.PROFILE, "You", Icons.Outlined.Person, Icons.Rounded.Person),
)
private val tabRoutes = tabs.map { it.route }.toSet()

fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private val pushSpring = spring(dampingRatio = 0.9f, stiffness = 420f, visibilityThreshold = IntOffset(1, 1))
private val fadeQuick = tween<Float>(180)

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
    val showBar = current in tabRoutes

    Scaffold(
        containerColor = R.colors.bg,
        bottomBar = {
            AnimatedVisibility(showBar, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                FloatingTabBar(current) { nav.goTab(it) }
            }
        },
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier.padding(bottom = inner.calculateBottomPadding()),
            enterTransition = {
                val from = initialState.destination.route; val to = targetState.destination.route
                when {
                    from in tabRoutes && to in tabRoutes -> fadeIn(tween(240, delayMillis = 60)) + scaleIn(tween(320, easing = RMotion.emphasized), initialScale = 0.985f)
                    to == Routes.WORKOUT -> slideInVertically(pushSpring) { it } + fadeIn(fadeQuick)
                    else -> slideInHorizontally(pushSpring) { it / 3 } + fadeIn(fadeQuick)
                }
            },
            exitTransition = {
                val from = initialState.destination.route; val to = targetState.destination.route
                when {
                    from in tabRoutes && to in tabRoutes -> fadeOut(tween(120))
                    to == Routes.WORKOUT -> fadeOut(tween(260)) + scaleOut(tween(320), targetScale = 0.96f)
                    else -> slideOutHorizontally(pushSpring) { -it / 8 } + fadeOut(tween(220))
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == Routes.WORKOUT) fadeIn(tween(260)) + scaleIn(tween(320), initialScale = 0.96f)
                else slideInHorizontally(pushSpring) { -it / 8 } + fadeIn(fadeQuick)
            },
            popExitTransition = {
                if (initialState.destination.route == Routes.WORKOUT) slideOutVertically(pushSpring) { it } + fadeOut(tween(220))
                else slideOutHorizontally(pushSpring) { it / 3 } + fadeOut(fadeQuick)
            },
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

/**
 * Floating tab bar. A pill indicator slides to the selected tab on a spring; the selected icon
 * swaps to its filled variant and pops slightly.
 */
@Composable
private fun FloatingTabBar(current: String?, onSelect: (String) -> Unit) {
    val c = R.colors
    val haptics = rememberHaptics()
    val index = tabs.indexOfFirst { it.route == current }.coerceAtLeast(0)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 10.dp, top = 6.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(64.dp)
                .shadow(if (c.isDark) 0.dp else 18.dp, CircleShape, ambientColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.08f), spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.12f))
                .clip(CircleShape).background(if (c.isDark) c.surfaceAlt else c.surface).padding(6.dp),
        ) {
            val w = maxWidth / tabs.size
            val x by animateDpAsState(w * index, spring(dampingRatio = 0.72f, stiffness = 520f), label = "tabIndicator")
            Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape).background(if (c.isDark) c.surfaceHigh else c.surfaceAlt))
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                tabs.forEachIndexed { i, t ->
                    val sel = i == index
                    val pop by animateFloatAsState(if (sel) 1f else 0.92f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "tabPop")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .clickable(interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }, indication = null, role = Role.Tab) {
                                if (!sel) { haptics.tick(); onSelect(t.route) }
                            }
                            .semantics { selected = sel; contentDescription = t.label },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Icon(
                            if (sel) t.selectedIcon else t.icon, null,
                            tint = if (sel) c.textPrimary else c.textTertiary,
                            modifier = Modifier.size(22.dp).graphicsLayer { scaleX = pop; scaleY = pop },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(t.label, style = R.type.caption, color = if (sel) c.textPrimary else c.textTertiary, maxLines = 1)
                    }
                }
            }
        }
    }
}
