package com.example.recipesearchmobile.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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
import com.example.recipesearchmobile.ui.screens.AdminScreen
import com.example.recipesearchmobile.ui.screens.PantryScreen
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
    val navigationDestinations = remember(uiState.currentSession?.role) {
        TopLevelDestination.entries.filterNot {
            it == TopLevelDestination.Admin && uiState.currentSession?.role != "Admin"
        }
    }

    ShakeToRefreshRandomRecipe(
        enabled = currentRoute == TopLevelDestination.Home.route,
        onShake = viewModel::refreshRandomRecipeFromShake,
    )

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
                navigationDestinations.forEach { destination ->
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
                        onRefresh = viewModel::refreshRandomRecipe,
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
                composable(TopLevelDestination.Pantry.route) {
                    LaunchedEffect(uiState.currentSession?.userId) {
                        viewModel.loadPantry()
                    }
                    PantryScreen(
                        uiState = uiState,
                        onRefresh = viewModel::loadPantry,
                        onCreateScale = viewModel::createSmartScale,
                        onDeleteScale = viewModel::deleteSmartScale,
                        onSelectScale = viewModel::selectSmartScale,
                        onAddIngredientToScale = viewModel::addIngredientToSelectedScale,
                        onRemoveIngredientFromScale = viewModel::removeIngredientFromSelectedScale,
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
                composable(TopLevelDestination.Admin.route) {
                    LaunchedEffect(uiState.currentSession?.role) {
                        if (uiState.currentSession?.role == "Admin") {
                            viewModel.loadAdminDashboard()
                        }
                    }
                    AdminScreen(
                        uiState = uiState,
                        onRefresh = viewModel::loadAdminDashboard,
                        onCreateTag = viewModel::createAdminTag,
                        onDeleteTag = viewModel::deleteAdminTag,
                        onCreateIngredient = viewModel::createAdminIngredient,
                        onDeleteIngredient = viewModel::deleteAdminIngredient,
                        onDeleteRecipe = viewModel::deleteAdminRecipe,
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
                        onOpenPantry = {
                            navController.navigate(TopLevelDestination.Pantry.route) {
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShakeToRefreshRandomRecipe(
    enabled: Boolean,
    onShake: () -> Unit,
) {
    val context = LocalContext.current

    DisposableEffect(context, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            if (sensorManager == null || accelerometer == null) {
                onDispose { }
            } else {
                val listener = object : SensorEventListener {
                    private var lastShakeTimestamp = 0L
                    private var smoothedAcceleration = SensorManager.GRAVITY_EARTH
                    private var currentAcceleration = SensorManager.GRAVITY_EARTH
                    private var firstShakeCandidateTimestamp = 0L
                    private var shakeCandidateCount = 0

                    override fun onSensorChanged(event: SensorEvent) {
                        val x = event.values.getOrNull(0) ?: return
                        val y = event.values.getOrNull(1) ?: return
                        val z = event.values.getOrNull(2) ?: return

                        currentAcceleration = kotlin.math.sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                        val delta = currentAcceleration - smoothedAcceleration
                        smoothedAcceleration = smoothedAcceleration * 0.9f + currentAcceleration
                        val shakeStrength = kotlin.math.abs(delta)
                        val now = System.currentTimeMillis()

                        if (shakeStrength > 13f) {
                            if (firstShakeCandidateTimestamp == 0L || now - firstShakeCandidateTimestamp > 750) {
                                firstShakeCandidateTimestamp = now
                                shakeCandidateCount = 1
                                return
                            }

                            shakeCandidateCount += 1
                            if (shakeCandidateCount >= 2 && now - lastShakeTimestamp > 4_000) {
                                lastShakeTimestamp = now
                                firstShakeCandidateTimestamp = 0L
                                shakeCandidateCount = 0
                                onShake()
                            }
                        } else if (firstShakeCandidateTimestamp != 0L && now - firstShakeCandidateTimestamp > 750) {
                            firstShakeCandidateTimestamp = 0L
                            shakeCandidateCount = 0
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }

                sensorManager.registerListener(
                    listener,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_UI,
                )

                onDispose {
                    sensorManager.unregisterListener(listener)
                }
            }
        }
    }
}
