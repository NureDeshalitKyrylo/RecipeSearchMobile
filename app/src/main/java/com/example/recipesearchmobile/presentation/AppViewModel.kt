package com.example.recipesearchmobile.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipesearchmobile.data.AppContainer
import com.example.recipesearchmobile.data.model.AdminActivityLogEntry
import com.example.recipesearchmobile.data.model.AdminUser
import com.example.recipesearchmobile.data.model.Difficulty
import com.example.recipesearchmobile.data.model.Ingredient
import com.example.recipesearchmobile.data.model.JwtSession
import com.example.recipesearchmobile.data.model.PreferenceType
import com.example.recipesearchmobile.data.model.Recipe
import com.example.recipesearchmobile.data.model.RecipeDetailsBundle
import com.example.recipesearchmobile.data.model.RecipeTag
import com.example.recipesearchmobile.data.model.SmartScaleDetails
import com.example.recipesearchmobile.data.model.SmartScaleSummary
import com.example.recipesearchmobile.data.model.Tag
import com.example.recipesearchmobile.data.model.UserPreference
import kotlin.random.Random
import kotlinx.coroutines.launch

data class RecipeSearchUiState(
    val isBootstrapping: Boolean = true,
    val isRefreshing: Boolean = false,
    val isRecipeDetailsLoading: Boolean = false,
    val recipes: List<Recipe> = emptyList(),
    val searchResults: List<Recipe> = emptyList(),
    val tagFilteredRecipes: List<Recipe>? = null,
    val tags: List<Tag> = emptyList(),
    val randomRecipe: Recipe? = null,
    val selectedTagId: Int? = null,
    val selectedDifficulty: Difficulty? = null,
    val searchQuery: String = "",
    val currentSession: JwtSession? = null,
    val preferences: List<UserPreference> = emptyList(),
    val adminIngredients: List<Ingredient> = emptyList(),
    val adminUsers: List<AdminUser> = emptyList(),
    val adminLogs: List<AdminActivityLogEntry> = emptyList(),
    val smartScales: List<SmartScaleSummary> = emptyList(),
    val smartScaleDetailsById: Map<Int, SmartScaleDetails> = emptyMap(),
    val pantryIngredients: List<Ingredient> = emptyList(),
    val selectedSmartScaleId: Int? = null,
    val recipeTagsByRecipeId: Map<Int, List<RecipeTag>> = emptyMap(),
    val recipeDetails: Map<Int, RecipeDetailsBundle> = emptyMap(),
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isAdminDataLoading: Boolean = false,
    val isPantryLoading: Boolean = false,
)

class AppViewModel(
    private val appContainer: AppContainer,
) : ViewModel() {
    var uiState by mutableStateOf(RecipeSearchUiState())
        private set

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            uiState = uiState.copy(isBootstrapping = true, errorMessage = null)
            runCatching {
                val session = appContainer.authRepository.restoreSession()
                val recipes = appContainer.recipeRepository.getAllRecipes()
                val tags = appContainer.tagRepository.getTags()
                val randomRecipe = runCatching { nextRandomRecipe(previousRecipeId = null) }.getOrNull()
                val preferences = session?.token?.let { appContainer.preferenceRepository.getPreferences(it) }.orEmpty()
                val recipeTagsByRecipeId = loadRecipeTags(recipes)
                val adminIngredients = if (session?.role == "Admin") {
                    runCatching { appContainer.adminRepository.getIngredients() }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val adminUsers = if (session?.role == "Admin") {
                    session.token.let { token ->
                        runCatching { appContainer.adminRepository.getUsers(token) }.getOrDefault(emptyList())
                    }
                } else {
                    emptyList()
                }
                val adminLogs = if (session?.role == "Admin") {
                    session.token.let { token ->
                        runCatching { appContainer.adminRepository.getLogs(token) }.getOrDefault(emptyList())
                    }
                } else {
                    emptyList()
                }
                val pantryIngredients = runCatching {
                    appContainer.smartScaleRepository.getAvailableIngredients()
                }.getOrDefault(emptyList())
                val smartScales = session?.token?.let { token ->
                    runCatching { appContainer.smartScaleRepository.getScales(token) }.getOrDefault(emptyList())
                }.orEmpty()
                val initialSelectedScaleId = smartScales.firstOrNull()?.smartScaleId
                val smartScaleDetailsById = initialSelectedScaleId?.let { scaleId ->
                    session?.token?.let { token ->
                        runCatching {
                            mapOf(scaleId to appContainer.smartScaleRepository.getScaleDetails(token, scaleId))
                        }.getOrDefault(emptyMap())
                    }
                }.orEmpty()
                uiState = uiState.copy(
                    isBootstrapping = false,
                    recipes = recipes,
                    searchResults = recipes,
                    tags = tags,
                    randomRecipe = randomRecipe,
                    currentSession = session,
                    preferences = preferences,
                    adminIngredients = adminIngredients,
                    adminUsers = adminUsers,
                    adminLogs = adminLogs,
                    pantryIngredients = pantryIngredients,
                    smartScales = smartScales,
                    selectedSmartScaleId = initialSelectedScaleId,
                    smartScaleDetailsById = smartScaleDetailsById,
                    recipeTagsByRecipeId = recipeTagsByRecipeId,
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isBootstrapping = false,
                    errorMessage = throwable.message ?: "Couldn't load the app data",
                )
            }
        }
    }

    fun refreshHome() {
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null)
            runCatching {
                val recipes = appContainer.recipeRepository.getAllRecipes()
                val randomRecipe = runCatching { nextRandomRecipe(previousRecipeId = uiState.randomRecipe?.recipeId) }.getOrNull()
                val recipeTagsByRecipeId = loadRecipeTags(recipes)
                uiState = uiState.copy(
                    isRefreshing = false,
                    recipes = recipes,
                    randomRecipe = randomRecipe,
                    recipeTagsByRecipeId = recipeTagsByRecipeId,
                )
                recomputeSearchResults(baseRecipes = uiState.tagFilteredRecipes ?: recipes)
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't refresh the recipe list",
                )
            }
        }
    }

    fun refreshRandomRecipe() {
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, infoMessage = null)
            runCatching {
                val randomRecipe = nextRandomRecipe(previousRecipeId = uiState.randomRecipe?.recipeId)
                val recipeTagsByRecipeId = randomRecipe.recipeId
                    ?.let { recipeId ->
                        uiState.recipeTagsByRecipeId + (
                            recipeId to runCatching {
                                appContainer.recipeRepository.getRecipeTags(recipeId)
                            }.getOrDefault(emptyList())
                        )
                    }
                    ?: uiState.recipeTagsByRecipeId

                uiState = uiState.copy(
                    isRefreshing = false,
                    randomRecipe = randomRecipe,
                    recipeTagsByRecipeId = recipeTagsByRecipeId,
                    infoMessage = "Recipe refreshed",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't load a new recipe",
                )
            }
        }
    }

    fun refreshRandomRecipeFromShake() {
        uiState = uiState.copy(infoMessage = "Shake detected. Finding another recipe.")
        refreshRandomRecipe()
    }

    fun updateSearchQuery(query: String) {
        uiState = uiState.copy(searchQuery = query)
        if (query.isBlank() && uiState.selectedTagId == null && uiState.selectedDifficulty == null) {
            uiState = uiState.copy(searchResults = uiState.recipes)
            return
        }

        viewModelScope.launch {
            val baseRecipes = if (query.isNotBlank() && uiState.selectedTagId == null) {
                runCatching { appContainer.recipeRepository.searchRecipes(query) }.getOrDefault(uiState.recipes)
            } else {
                uiState.tagFilteredRecipes ?: uiState.recipes
            }
            val recipeTagsByRecipeId = loadRecipeTags(baseRecipes, uiState.recipeTagsByRecipeId)
            uiState = uiState.copy(recipeTagsByRecipeId = recipeTagsByRecipeId)
            recomputeSearchResults(baseRecipes)
        }
    }

    fun toggleDifficulty(difficulty: Difficulty) {
        uiState = uiState.copy(
            selectedDifficulty = if (uiState.selectedDifficulty == difficulty) null else difficulty
        )
        recomputeSearchResults(uiState.tagFilteredRecipes ?: uiState.recipes)
    }

    fun toggleTag(tagId: Int?) {
        val nextTagId = if (uiState.selectedTagId == tagId) null else tagId
        uiState = uiState.copy(selectedTagId = nextTagId, errorMessage = null)
        viewModelScope.launch {
            val baseRecipes = when (nextTagId) {
                null -> uiState.recipes
                else -> runCatching { appContainer.recipeRepository.getRecipesByTag(nextTagId) }
                    .getOrElse {
                        uiState = uiState.copy(errorMessage = it.message ?: "Couldn't filter by tag")
                        emptyList()
                    }
            }
            val recipeTagsByRecipeId = loadRecipeTags(baseRecipes, uiState.recipeTagsByRecipeId)
            uiState = uiState.copy(
                tagFilteredRecipes = if (nextTagId == null) null else baseRecipes,
                recipeTagsByRecipeId = recipeTagsByRecipeId,
            )
            recomputeSearchResults(baseRecipes)
        }
    }

    fun loadRecipeDetails(recipeId: Int) {
        if (uiState.recipeDetails.containsKey(recipeId)) return

        viewModelScope.launch {
            uiState = uiState.copy(isRecipeDetailsLoading = true, errorMessage = null)
            runCatching {
                val details = appContainer.recipeRepository.getRecipeDetails(recipeId)
                uiState = uiState.copy(
                    isRecipeDetailsLoading = false,
                    recipeTagsByRecipeId = uiState.recipeTagsByRecipeId + (recipeId to details.tags),
                    recipeDetails = uiState.recipeDetails + (recipeId to details),
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRecipeDetailsLoading = false,
                    errorMessage = throwable.message ?: "Couldn't load the recipe",
                )
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, infoMessage = null)
            runCatching {
                val session = appContainer.authRepository.login(email, password)
                val preferences = appContainer.preferenceRepository.getPreferences(session.token)
                val adminIngredients = if (session.role == "Admin") {
                    runCatching { appContainer.adminRepository.getIngredients() }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val adminUsers = if (session.role == "Admin") {
                    runCatching { appContainer.adminRepository.getUsers(session.token) }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val adminLogs = if (session.role == "Admin") {
                    runCatching { appContainer.adminRepository.getLogs(session.token) }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val pantryIngredients = runCatching {
                    appContainer.smartScaleRepository.getAvailableIngredients()
                }.getOrDefault(emptyList())
                val smartScales = runCatching {
                    appContainer.smartScaleRepository.getScales(session.token)
                }.getOrDefault(emptyList())
                val initialSelectedScaleId = smartScales.firstOrNull()?.smartScaleId
                val smartScaleDetailsById = initialSelectedScaleId?.let { scaleId ->
                    runCatching {
                        mapOf(scaleId to appContainer.smartScaleRepository.getScaleDetails(session.token, scaleId))
                    }.getOrDefault(emptyMap())
                }.orEmpty()
                uiState = uiState.copy(
                    isRefreshing = false,
                    currentSession = session,
                    preferences = preferences,
                    adminIngredients = adminIngredients,
                    adminUsers = adminUsers,
                    adminLogs = adminLogs,
                    pantryIngredients = pantryIngredients,
                    smartScales = smartScales,
                    selectedSmartScaleId = initialSelectedScaleId,
                    smartScaleDetailsById = smartScaleDetailsById,
                    infoMessage = "Signed in successfully",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't sign in",
                )
            }
        }
    }

    fun register(username: String, email: String, password: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, infoMessage = null)
            runCatching {
                val session = appContainer.authRepository.register(username, email, password)
                val preferences = appContainer.preferenceRepository.getPreferences(session.token)
                uiState = uiState.copy(
                    isRefreshing = false,
                    currentSession = session,
                    preferences = preferences,
                    infoMessage = "Account created successfully",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't create the account",
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            appContainer.authRepository.logout()
            uiState = uiState.copy(
                currentSession = null,
                preferences = emptyList(),
                adminIngredients = emptyList(),
                adminUsers = emptyList(),
                adminLogs = emptyList(),
                smartScales = emptyList(),
                smartScaleDetailsById = emptyMap(),
                selectedSmartScaleId = null,
                infoMessage = "Signed out",
            )
        }
    }

    fun loadPantry() {
        viewModelScope.launch {
            uiState = uiState.copy(isPantryLoading = true, errorMessage = null)
            runCatching {
                val pantryIngredients = appContainer.smartScaleRepository.getAvailableIngredients()
                val session = uiState.currentSession
                if (session == null) {
                    uiState = uiState.copy(
                        isPantryLoading = false,
                        pantryIngredients = pantryIngredients,
                        smartScales = emptyList(),
                        smartScaleDetailsById = emptyMap(),
                        selectedSmartScaleId = null,
                    )
                } else {
                    val smartScales = appContainer.smartScaleRepository.getScales(session.token)
                    val selectedScaleId = uiState.selectedSmartScaleId
                        ?.takeIf { existingId -> smartScales.any { it.smartScaleId == existingId } }
                        ?: smartScales.firstOrNull()?.smartScaleId
                    val smartScaleDetailsById = selectedScaleId?.let { scaleId ->
                        uiState.smartScaleDetailsById + (
                            scaleId to appContainer.smartScaleRepository.getScaleDetails(session.token, scaleId)
                        )
                    } ?: emptyMap()
                    uiState = uiState.copy(
                        isPantryLoading = false,
                        pantryIngredients = pantryIngredients,
                        smartScales = smartScales,
                        selectedSmartScaleId = selectedScaleId,
                        smartScaleDetailsById = smartScaleDetailsById,
                    )
                }
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isPantryLoading = false,
                    errorMessage = throwable.message ?: "Couldn't load pantry data",
                )
            }
        }
    }

    fun selectSmartScale(smartScaleId: Int) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isPantryLoading = true, errorMessage = null)
            runCatching {
                val details = appContainer.smartScaleRepository.getScaleDetails(token, smartScaleId)
                uiState = uiState.copy(
                    isPantryLoading = false,
                    selectedSmartScaleId = smartScaleId,
                    smartScaleDetailsById = uiState.smartScaleDetailsById + (smartScaleId to details),
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isPantryLoading = false,
                    errorMessage = throwable.message ?: "Couldn't open the smart scale",
                )
            }
        }
    }

    fun createSmartScale(name: String) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isPantryLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.smartScaleRepository.createScale(token, name)
                val smartScales = appContainer.smartScaleRepository.getScales(token)
                val selectedScaleId = smartScales.lastOrNull()?.smartScaleId ?: smartScales.firstOrNull()?.smartScaleId
                val smartScaleDetailsById = selectedScaleId?.let { scaleId ->
                    uiState.smartScaleDetailsById + (
                        scaleId to appContainer.smartScaleRepository.getScaleDetails(token, scaleId)
                    )
                } ?: emptyMap()
                uiState = uiState.copy(
                    isPantryLoading = false,
                    smartScales = smartScales,
                    selectedSmartScaleId = selectedScaleId,
                    smartScaleDetailsById = smartScaleDetailsById,
                    infoMessage = "Smart scale created",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isPantryLoading = false,
                    errorMessage = throwable.message ?: "Couldn't create the smart scale",
                )
            }
        }
    }

    fun deleteSmartScale(smartScaleId: Int) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isPantryLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.smartScaleRepository.deleteScale(token, smartScaleId)
                val smartScales = appContainer.smartScaleRepository.getScales(token)
                val selectedScaleId = if (uiState.selectedSmartScaleId == smartScaleId) {
                    smartScales.firstOrNull()?.smartScaleId
                } else {
                    uiState.selectedSmartScaleId?.takeIf { currentId -> smartScales.any { it.smartScaleId == currentId } }
                }
                val smartScaleDetailsById = uiState.smartScaleDetailsById
                    .filterKeys { it != smartScaleId }
                    .toMutableMap()
                if (selectedScaleId != null && !smartScaleDetailsById.containsKey(selectedScaleId)) {
                    smartScaleDetailsById[selectedScaleId] =
                        appContainer.smartScaleRepository.getScaleDetails(token, selectedScaleId)
                }
                uiState = uiState.copy(
                    isPantryLoading = false,
                    smartScales = smartScales,
                    selectedSmartScaleId = selectedScaleId,
                    smartScaleDetailsById = smartScaleDetailsById,
                    infoMessage = "Smart scale deleted",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isPantryLoading = false,
                    errorMessage = throwable.message ?: "Couldn't delete the smart scale",
                )
            }
        }
    }

    fun addIngredientToSelectedScale(ingredientId: Int) {
        val token = uiState.currentSession?.token ?: return
        val scaleId = uiState.selectedSmartScaleId ?: return
        val currentDetails = uiState.smartScaleDetailsById[scaleId] ?: return

        if (currentDetails.stockItems.any { it.ingredientId == ingredientId }) {
            uiState = uiState.copy(infoMessage = "This ingredient is already being tracked")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isPantryLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.smartScaleRepository.updateScale(
                    token = token,
                    smartScaleId = scaleId,
                    name = currentDetails.name,
                    stockItems = currentDetails.stockItems,
                    extraIngredientIds = listOf(ingredientId),
                )
                val updatedSummary = appContainer.smartScaleRepository.getScales(token)
                val updatedDetails = appContainer.smartScaleRepository.getScaleDetails(token, scaleId)
                uiState = uiState.copy(
                    isPantryLoading = false,
                    smartScales = updatedSummary,
                    smartScaleDetailsById = uiState.smartScaleDetailsById + (scaleId to updatedDetails),
                    infoMessage = "Ingredient added to smart scale tracking",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isPantryLoading = false,
                    errorMessage = throwable.message ?: "Couldn't add the ingredient to the smart scale",
                )
            }
        }
    }

    fun removeIngredientFromSelectedScale(stockItemId: Int) {
        val token = uiState.currentSession?.token ?: return
        val scaleId = uiState.selectedSmartScaleId ?: return
        val currentDetails = uiState.smartScaleDetailsById[scaleId] ?: return

        viewModelScope.launch {
            uiState = uiState.copy(isPantryLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.smartScaleRepository.updateScale(
                    token = token,
                    smartScaleId = scaleId,
                    name = currentDetails.name,
                    stockItems = currentDetails.stockItems.filterNot { it.stockItemId == stockItemId },
                )
                val updatedSummary = appContainer.smartScaleRepository.getScales(token)
                val updatedDetails = appContainer.smartScaleRepository.getScaleDetails(token, scaleId)
                uiState = uiState.copy(
                    isPantryLoading = false,
                    smartScales = updatedSummary,
                    smartScaleDetailsById = uiState.smartScaleDetailsById + (scaleId to updatedDetails),
                    infoMessage = "Ingredient removed from smart scale tracking",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isPantryLoading = false,
                    errorMessage = throwable.message ?: "Couldn't update the tracking list",
                )
            }
        }
    }

    fun loadAdminDashboard() {
        val token = uiState.currentSession?.token ?: return
        if (uiState.currentSession?.role != "Admin") return

        viewModelScope.launch {
            uiState = uiState.copy(isAdminDataLoading = true, errorMessage = null)
            runCatching {
                val ingredients = appContainer.adminRepository.getIngredients()
                val users = appContainer.adminRepository.getUsers(token)
                val logs = appContainer.adminRepository.getLogs(token)
                val tags = appContainer.tagRepository.getTags()
                val recipes = appContainer.recipeRepository.getAllRecipes()
                val recipeTagsByRecipeId = loadRecipeTags(recipes, uiState.recipeTagsByRecipeId)

                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    adminIngredients = ingredients,
                    adminUsers = users,
                    adminLogs = logs,
                    tags = tags,
                    recipes = recipes,
                    searchResults = recipes,
                    recipeTagsByRecipeId = recipeTagsByRecipeId,
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    errorMessage = throwable.message ?: "Couldn't load admin data",
                )
            }
        }
    }

    fun createAdminTag(name: String) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isAdminDataLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.adminRepository.createTag(token, name)
                val tags = appContainer.tagRepository.getTags()
                val logs = appContainer.adminRepository.getLogs(token)
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    tags = tags,
                    adminLogs = logs,
                    infoMessage = "Tag created",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    errorMessage = throwable.message ?: "Couldn't create the tag",
                )
            }
        }
    }

    fun deleteAdminTag(tagId: Int) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isAdminDataLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.adminRepository.deleteTag(token, tagId)
                val tags = appContainer.tagRepository.getTags()
                val logs = appContainer.adminRepository.getLogs(token)
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    tags = tags,
                    adminLogs = logs,
                    infoMessage = "Tag deleted",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    errorMessage = throwable.message ?: "Couldn't delete the tag",
                )
            }
        }
    }

    fun createAdminIngredient(name: String, description: String) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isAdminDataLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                val ingredient = appContainer.adminRepository.createIngredient(token, name, description)
                val logs = appContainer.adminRepository.getLogs(token)
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    adminIngredients = uiState.adminIngredients + ingredient,
                    adminLogs = logs,
                    infoMessage = "Ingredient created",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    errorMessage = throwable.message ?: "Couldn't create the ingredient",
                )
            }
        }
    }

    fun deleteAdminIngredient(ingredientId: Int) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isAdminDataLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.adminRepository.deleteIngredient(token, ingredientId)
                val ingredients = appContainer.adminRepository.getIngredients()
                val logs = appContainer.adminRepository.getLogs(token)
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    adminIngredients = ingredients,
                    adminLogs = logs,
                    infoMessage = "Ingredient deleted",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    errorMessage = throwable.message ?: "Couldn't delete the ingredient",
                )
            }
        }
    }

    fun deleteAdminRecipe(recipeId: Int) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isAdminDataLoading = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.adminRepository.deleteRecipe(token, recipeId)
                val recipes = appContainer.recipeRepository.getAllRecipes()
                val randomRecipe = runCatching { nextRandomRecipe(previousRecipeId = uiState.randomRecipe?.recipeId) }.getOrNull()
                val logs = appContainer.adminRepository.getLogs(token)
                val recipeTagsByRecipeId = loadRecipeTags(recipes)
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    recipes = recipes,
                    searchResults = recipes,
                    randomRecipe = randomRecipe,
                    adminLogs = logs,
                    recipeTagsByRecipeId = recipeTagsByRecipeId,
                    infoMessage = "Recipe deleted",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isAdminDataLoading = false,
                    errorMessage = throwable.message ?: "Couldn't delete the recipe",
                )
            }
        }
    }

    fun createPreference(tagId: Int, preferenceType: PreferenceType, markerColor: String) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.preferenceRepository.createPreference(token, tagId, preferenceType, markerColor)
                val preferences = appContainer.preferenceRepository.getPreferences(token)
                uiState = uiState.copy(
                    isRefreshing = false,
                    preferences = preferences,
                    infoMessage = "Preference saved",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't save the preference",
                )
            }
        }
    }

    fun deletePreference(preferenceId: Int) {
        val token = uiState.currentSession?.token ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.preferenceRepository.deletePreference(token, preferenceId)
                val preferences = appContainer.preferenceRepository.getPreferences(token)
                uiState = uiState.copy(
                    isRefreshing = false,
                    preferences = preferences,
                    infoMessage = "Preference deleted",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't delete the preference",
                )
            }
        }
    }

    fun addReview(recipeId: Int, rating: Int, comment: String) {
        val session = uiState.currentSession ?: return
        val userId = session.userId ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null, infoMessage = null)
            runCatching {
                appContainer.recipeRepository.addReview(
                    token = session.token,
                    recipeId = recipeId,
                    userId = userId,
                    rating = rating,
                    comment = comment,
                )
                val refreshed = appContainer.recipeRepository.getRecipeDetails(recipeId)
                uiState = uiState.copy(
                    isRefreshing = false,
                    recipeDetails = uiState.recipeDetails + (recipeId to refreshed),
                    infoMessage = "Review posted",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Couldn't post the review",
                )
            }
        }
    }

    fun consumeInfoMessage() {
        uiState = uiState.copy(infoMessage = null)
    }

    fun consumeErrorMessage() {
        uiState = uiState.copy(errorMessage = null)
    }

    private fun recomputeSearchResults(baseRecipes: List<Recipe>) {
        val query = uiState.searchQuery.trim().lowercase()
        val difficulty = uiState.selectedDifficulty
        val filtered = baseRecipes.filter { recipe ->
            val queryMatches = query.isBlank() ||
                recipe.title.lowercase().contains(query) ||
                recipe.description.lowercase().contains(query)
            val difficultyMatches = difficulty == null || recipe.difficulty == difficulty
            queryMatches && difficultyMatches
        }

        uiState = uiState.copy(searchResults = filtered)
    }

    private suspend fun loadRecipeTags(
        recipes: List<Recipe>,
        existing: Map<Int, List<RecipeTag>> = uiState.recipeTagsByRecipeId,
    ): Map<Int, List<RecipeTag>> {
        val result = existing.toMutableMap()
        recipes.mapNotNull { it.recipeId }
            .filterNot { result.containsKey(it) }
            .forEach { recipeId ->
                val tags = runCatching { appContainer.recipeRepository.getRecipeTags(recipeId) }.getOrDefault(emptyList())
                result[recipeId] = tags
            }
        return result
    }

    private suspend fun nextRandomRecipe(previousRecipeId: Int?): Recipe {
        val apiRecipe = appContainer.recipeRepository.getRandomRecipe()
        val candidates = uiState.recipes.filter { it.recipeId != null && it.recipeId != previousRecipeId }

        return if (apiRecipe.recipeId != null && apiRecipe.recipeId != previousRecipeId) {
            apiRecipe
        } else if (candidates.isNotEmpty()) {
            candidates[Random.nextInt(candidates.size)]
        } else {
            apiRecipe
        }
    }
}
