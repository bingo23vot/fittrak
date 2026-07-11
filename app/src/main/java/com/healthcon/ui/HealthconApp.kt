package com.healthcon.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.healthcon.ui.dashboard.DashboardScreen
import com.healthcon.ui.deficiency.DeficiencyScreen
import com.healthcon.ui.exercise.ExerciseScreen
import com.healthcon.ui.food.custom.CustomFoodScreen
import com.healthcon.ui.food.log.LogFoodScreen
import com.healthcon.ui.food.search.FoodSearchScreen
import com.healthcon.ui.food.today.TodayFoodScreen
import com.healthcon.ui.navigation.TopLevelDestination
import com.healthcon.ui.onboarding.OnboardingScreen
import com.healthcon.ui.profile.ProfileScreen
import com.healthcon.ui.recipe.RecipeDetailScreen

@Composable
fun HealthconApp(viewModel: HealthconAppViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (state) {
        RootUiState.Loading    -> LoadingScaffold()
        RootUiState.Onboarding -> OnboardingScreen()
        is RootUiState.Ready   -> MainScaffold()
    }
}

@Composable
private fun LoadingScaffold() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MainScaffold() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                ) {
                    TopLevelDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = backStack?.destination?.hierarchy?.any { it.route == dest.route } == true,
                            onClick = {
                                nav.navigate(dest.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = TopLevelDestination.Dashboard.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(TopLevelDestination.Dashboard.route) { DashboardScreen() }
            composable(TopLevelDestination.Food.route) {
                TodayFoodScreen(
                    onAddFood = { nav.navigate("food-search") },
                    onOpenDeficiency = { nav.navigate("deficiency") },
                    onEditLog = { foodItemId, logId -> nav.navigate("food-log/$foodItemId/$logId") },
                )
            }
            composable(TopLevelDestination.Exercise.route) { ExerciseScreen() }
            composable(TopLevelDestination.Profile.route)  { ProfileScreen() }

            composable("food-search") {
                FoodSearchScreen(
                    onBack = { nav.popBackStack() },
                    onPick = { foodItemId -> nav.navigate("food-log/$foodItemId") },
                    onViewRecipe = { foodItemId -> nav.navigate("recipe/$foodItemId") },
                    onCreateCustom = { prefilledName ->
                        val encoded = java.net.URLEncoder.encode(prefilledName, "UTF-8")
                        nav.navigate("food-custom?name=$encoded")
                    },
                )
            }

            composable(
                route = "food-custom?name={name}",
                arguments = listOf(navArgument("name") {
                    type = NavType.StringType
                    defaultValue = ""
                }),
            ) {
                CustomFoodScreen(
                    onBack = { nav.popBackStack() },
                    onSaved = { foodItemId ->
                        // Replace the custom-create screen with the log screen so back returns to search.
                        nav.popBackStack()
                        nav.navigate("food-log/$foodItemId")
                    },
                )
            }

            composable(
                route = "food-log/{foodItemId}",
                arguments = listOf(navArgument("foodItemId") { type = NavType.IntType }),
            ) {
                LogFoodScreen(
                    onBack = { nav.popBackStack() },
                    onViewRecipe = { foodItemId -> nav.navigate("recipe/$foodItemId") },
                    onSaved = {
                        // Pop the log screen and the search above it, back to Food tab.
                        nav.popBackStack(route = TopLevelDestination.Food.route, inclusive = false)
                    },
                )
            }

            composable(
                route = "food-log/{foodItemId}/{logId}",
                arguments = listOf(
                    navArgument("foodItemId") { type = NavType.IntType },
                    navArgument("logId") { type = NavType.LongType },
                ),
            ) {
                LogFoodScreen(
                    onBack = { nav.popBackStack() },
                    onViewRecipe = { foodItemId -> nav.navigate("recipe/$foodItemId") },
                    onSaved = { nav.popBackStack() },
                )
            }

            composable(
                route = "recipe/{foodItemId}",
                arguments = listOf(navArgument("foodItemId") { type = NavType.IntType }),
            ) {
                RecipeDetailScreen(onBack = { nav.popBackStack() })
            }

            composable("deficiency") {
                DeficiencyScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}
