package com.example.recipesearchmobile.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipesearchmobile.data.AppContainer
import com.example.recipesearchmobile.data.model.Difficulty
import com.example.recipesearchmobile.data.model.JwtSession
import com.example.recipesearchmobile.data.model.PreferenceType
import com.example.recipesearchmobile.data.model.Recipe
import com.example.recipesearchmobile.data.model.RecipeDetailsBundle
import com.example.recipesearchmobile.data.model.RecipeTag
import com.example.recipesearchmobile.data.model.Tag
import com.example.recipesearchmobile.data.model.UserPreference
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
    val recipeTagsByRecipeId: Map<Int, List<RecipeTag>> = emptyMap(),
    val recipeDetails: Map<Int, RecipeDetailsBundle> = emptyMap(),
    val errorMessage: String? = null,
    val infoMessage: String? = null,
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
                val randomRecipe = runCatching { appContainer.recipeRepository.getRandomRecipe() }.getOrNull()
                val preferences = session?.token?.let { appContainer.preferenceRepository.getPreferences(it) }.orEmpty()
                val recipeTagsByRecipeId = loadRecipeTags(recipes)
                uiState = uiState.copy(
                    isBootstrapping = false,
                    recipes = recipes,
                    searchResults = recipes,
                    tags = tags,
                    randomRecipe = randomRecipe,
                    currentSession = session,
                    preferences = preferences,
                    recipeTagsByRecipeId = recipeTagsByRecipeId,
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isBootstrapping = false,
                    errorMessage = throwable.message ?: "Не вдалося завантажити дані",
                )
            }
        }
    }

    fun refreshHome() {
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, errorMessage = null)
            runCatching {
                val recipes = appContainer.recipeRepository.getAllRecipes()
                val randomRecipe = runCatching { appContainer.recipeRepository.getRandomRecipe() }.getOrNull()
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
                    errorMessage = throwable.message ?: "Не вдалося оновити список рецептів",
                )
            }
        }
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
                        uiState = uiState.copy(errorMessage = it.message ?: "Не вдалося фільтрувати за тегом")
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
                    errorMessage = throwable.message ?: "Не вдалося завантажити рецепт",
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
                uiState = uiState.copy(
                    isRefreshing = false,
                    currentSession = session,
                    preferences = preferences,
                    infoMessage = "Вхід виконано успішно",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Не вдалося увійти",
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
                    infoMessage = "Реєстрація завершена успішно",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Не вдалося зареєструватися",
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
                infoMessage = "Сесію очищено",
            )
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
                    infoMessage = "Уподобання збережено",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Не вдалося зберегти уподобання",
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
                    infoMessage = "Уподобання видалено",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Не вдалося видалити уподобання",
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
                    infoMessage = "Відгук опубліковано",
                )
            }.getOrElse { throwable ->
                uiState = uiState.copy(
                    isRefreshing = false,
                    errorMessage = throwable.message ?: "Не вдалося додати відгук",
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
}
