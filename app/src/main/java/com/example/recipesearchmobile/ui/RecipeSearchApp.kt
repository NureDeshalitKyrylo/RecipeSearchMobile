package com.example.recipesearchmobile.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recipesearchmobile.presentation.AppRoutes
import com.example.recipesearchmobile.presentation.AppViewModel
import com.example.recipesearchmobile.presentation.TopLevelDestination
import com.example.recipesearchmobile.ui.screens.HomeScreen
import com.example.recipesearchmobile.ui.screens.ProfileScreen
import com.example.recipesearchmobile.ui.screens.RecipeDetailsScreen
import com.example.recipesearchmobile.ui.screens.SearchScreen

@Composable
fun RecipeSearchApp(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState = viewModel.uiState
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeErrorMessage()
        }
    }

    LaunchedEffect(uiState.infoMessage) {
        uiState.infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeInfoMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                TopLevelDestination.entries.forEach { destination ->
                    item(
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            },
            modifier = Modifier.padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.Home.route,
            ) {
                composable(TopLevelDestination.Home.route) {
                    HomeScreen(
                        uiState = uiState,
                        onRefresh = viewModel::refreshHome,
                        onRecipeClick = { recipeId -> navController.navigate(AppRoutes.recipeDetails(recipeId)) },
                    )
                }
                composable(TopLevelDestination.Search.route) {
                    SearchScreen(
                        uiState = uiState,
                        onQueryChange = viewModel::updateSearchQuery,
                        onTagClick = viewModel::toggleTag,
                        onDifficultyClick = viewModel::toggleDifficulty,
                        onRecipeClick = { recipeId -> navController.navigate(AppRoutes.recipeDetails(recipeId)) },
                    )
                }
                composable(TopLevelDestination.Profile.route) {
                    ProfileScreen(
                        uiState = uiState,
                        onLogin = viewModel::login,
                        onRegister = viewModel::register,
                        onLogout = viewModel::logout,
                        onCreatePreference = viewModel::createPreference,
                        onDeletePreference = viewModel::deletePreference,
                    )
                }
                composable(
                    route = AppRoutes.recipeDetails,
                    arguments = listOf(navArgument("recipeId") { type = NavType.IntType }),
                ) { entry ->
                    val recipeId = entry.arguments?.getInt("recipeId") ?: return@composable
                    LaunchedEffect(recipeId) {
                        viewModel.loadRecipeDetails(recipeId)
                    }
                    RecipeDetailsScreen(
                        uiState = uiState,
                        recipeId = recipeId,
                        onBack = { navController.popBackStack() },
                        onRetry = { viewModel.loadRecipeDetails(recipeId) },
                        onAddReview = viewModel::addReview,
                    )
                }
            }
        }
    }
}
