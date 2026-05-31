package com.example.recipesearchmobile.data

import android.content.Context
import android.util.Base64
import com.example.recipesearchmobile.BuildConfig
import com.example.recipesearchmobile.data.local.SessionStorage
import com.example.recipesearchmobile.data.model.Difficulty
import com.example.recipesearchmobile.data.model.Ingredient
import com.example.recipesearchmobile.data.model.JwtSession
import com.example.recipesearchmobile.data.model.PreferenceType
import com.example.recipesearchmobile.data.model.AdminActivityLogEntry
import com.example.recipesearchmobile.data.model.AdminUser
import com.example.recipesearchmobile.data.model.Recipe
import com.example.recipesearchmobile.data.model.RecipeDetailsBundle
import com.example.recipesearchmobile.data.model.RecipeTag
import com.example.recipesearchmobile.data.model.Review
import com.example.recipesearchmobile.data.model.SmartScaleDetails
import com.example.recipesearchmobile.data.model.SmartScaleSummary
import com.example.recipesearchmobile.data.model.StockItem
import com.example.recipesearchmobile.data.model.Tag
import com.example.recipesearchmobile.data.model.UserPreference
import com.example.recipesearchmobile.data.remote.AuthApi
import com.example.recipesearchmobile.data.remote.AdminLogApi
import com.example.recipesearchmobile.data.remote.CreatePreferenceRequest
import com.example.recipesearchmobile.data.remote.CreateIngredientRequest
import com.example.recipesearchmobile.data.remote.CreateReviewRequest
import com.example.recipesearchmobile.data.remote.IngredientApi
import com.example.recipesearchmobile.data.remote.LoginRequest
import com.example.recipesearchmobile.data.remote.RecipeApi
import com.example.recipesearchmobile.data.remote.ReviewApi
import com.example.recipesearchmobile.data.remote.TagApi
import com.example.recipesearchmobile.data.remote.TokenResponse
import com.example.recipesearchmobile.data.remote.SmartScaleApi
import com.example.recipesearchmobile.data.remote.StockItemUpdateRequest
import com.example.recipesearchmobile.data.remote.UpdateSmartScaleRequest
import com.example.recipesearchmobile.data.remote.UserApi
import com.example.recipesearchmobile.data.remote.UserPreferenceApi
import com.example.recipesearchmobile.data.remote.RegisterRequest
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AppContainer(context: Context) {
    private val gson = Gson()
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    private val sessionStorage = SessionStorage(context)
    private val authApi = retrofit.create(AuthApi::class.java)
    private val recipeApi = retrofit.create(RecipeApi::class.java)
    private val reviewApi = retrofit.create(ReviewApi::class.java)
    private val tagApi = retrofit.create(TagApi::class.java)
    private val ingredientApi = retrofit.create(IngredientApi::class.java)
    private val smartScaleApi = retrofit.create(SmartScaleApi::class.java)
    private val adminLogApi = retrofit.create(AdminLogApi::class.java)
    private val userApi = retrofit.create(UserApi::class.java)
    private val userPreferenceApi = retrofit.create(UserPreferenceApi::class.java)

    val authRepository = AuthRepository(authApi, sessionStorage)
    val recipeRepository = RecipeRepository(recipeApi, reviewApi)
    val preferenceRepository = PreferenceRepository(userPreferenceApi)
    val tagRepository = TagRepository(tagApi)
    val smartScaleRepository = SmartScaleRepository(smartScaleApi, ingredientApi)
    val adminRepository = AdminRepository(
        recipeApi = recipeApi,
        tagApi = tagApi,
        ingredientApi = ingredientApi,
        adminLogApi = adminLogApi,
        userApi = userApi,
    )
}

class AuthRepository(
    private val authApi: AuthApi,
    private val sessionStorage: SessionStorage,
) {
    suspend fun restoreSession(): JwtSession? {
        val token = sessionStorage.getToken() ?: return null
        return decodeJwt(token)
    }

    suspend fun login(email: String, password: String): JwtSession {
        val token = authApi.login(LoginRequest(email = email, password = password)).requireToken()
        sessionStorage.saveToken(token)
        return decodeJwt(token) ?: error("Unable to decode JWT session")
    }

    suspend fun register(username: String, email: String, password: String): JwtSession {
        val token = authApi.register(
            RegisterRequest(username = username, email = email, password = password)
        ).requireToken()
        sessionStorage.saveToken(token)
        return decodeJwt(token) ?: error("Unable to decode JWT session")
    }

    suspend fun logout() {
        sessionStorage.clearToken()
    }

    private fun TokenResponse.requireToken(): String {
        return token ?: throw IllegalStateException(errors?.joinToString() ?: "Authentication failed")
    }

    private fun decodeJwt(token: String): JwtSession? {
        return try {
            val payload = token.split(".").getOrNull(1) ?: return null
            val normalizedPayload = payload.padEnd((payload.length + 3) / 4 * 4, '=')
            val decoded = String(Base64.decode(normalizedPayload, Base64.URL_SAFE or Base64.NO_WRAP))
            val map = Gson().fromJson(decoded, Map::class.java)
            val userId = (map["nameid"] ?: map["http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier"])
                ?.toString()
                ?.toDoubleOrNull()
                ?.toInt()
            val role = (map["role"] ?: map["http://schemas.microsoft.com/ws/2008/06/identity/claims/role"])
                ?.toString()

            JwtSession(token = token, userId = userId, role = role)
        } catch (_: Exception) {
            null
        }
    }
}

class RecipeRepository(
    private val recipeApi: RecipeApi,
    private val reviewApi: ReviewApi,
) {
    suspend fun getAllRecipes(): List<Recipe> = recipeApi.getAllRecipes().map { it.toModel() }

    suspend fun searchRecipes(keyword: String): List<Recipe> = recipeApi.searchRecipes(keyword).map { it.toModel() }

    suspend fun getRecipesByTag(tagId: Int): List<Recipe> = recipeApi.getRecipesByTag(tagId).map { it.toModel() }

    suspend fun getRecipesByDifficulty(difficulty: Difficulty): List<Recipe> =
        recipeApi.getRecipesByDifficulty(difficulty.name).map { it.toModel() }

    suspend fun getRandomRecipe(): Recipe = recipeApi.getRandomRecipe().toModel()

    suspend fun getRecipeTags(recipeId: Int): List<RecipeTag> =
        recipeApi.getRecipeTags(recipeId).map { it.toModel() }

    suspend fun getRecipeDetails(recipeId: Int): RecipeDetailsBundle {
        val recipe = recipeApi.getRecipe(recipeId).toModel()
        val tags = getRecipeTags(recipeId)
        val reviews = reviewApi.getReviewsByRecipe(recipeId).map { it.toModel() }
        return RecipeDetailsBundle(recipe = recipe, tags = tags, reviews = reviews)
    }

    suspend fun addReview(token: String, recipeId: Int, userId: Int, rating: Int, comment: String): Review {
        return reviewApi.addReview(
            recipeId = recipeId,
            authorization = bearer(token),
            body = CreateReviewRequest(userId = userId, rating = rating, comment = comment),
        ).toModel()
    }

    suspend fun deleteRecipe(token: String, recipeId: Int) {
        recipeApi.deleteRecipe(recipeId, bearer(token))
    }

    private fun bearer(token: String): String = "Bearer $token"
}

class PreferenceRepository(
    private val userPreferenceApi: UserPreferenceApi,
) {
    suspend fun getPreferences(token: String): List<UserPreference> {
        return userPreferenceApi.getMyPreferences(bearer(token)).map { it.toModel() }
    }

    suspend fun createPreference(
        token: String,
        tagId: Int,
        preferenceType: PreferenceType,
        markerColor: String,
    ): UserPreference {
        return userPreferenceApi.createPreference(
            authorization = bearer(token),
            body = CreatePreferenceRequest(
                tagId = tagId,
                preferenceType = if (preferenceType == PreferenceType.Dislike) 1 else 0,
                markerColor = markerColor,
            ),
        ).toModel()
    }

    suspend fun deletePreference(token: String, preferenceId: Int) {
        userPreferenceApi.deletePreference(preferenceId, bearer(token))
    }

    private fun bearer(token: String): String = "Bearer $token"
}

class TagRepository(private val tagApi: TagApi) {
    suspend fun getTags(): List<Tag> = tagApi.getTags().map { it.toModel() }
}

class SmartScaleRepository(
    private val smartScaleApi: SmartScaleApi,
    private val ingredientApi: IngredientApi,
) {
    suspend fun getScales(token: String): List<SmartScaleSummary> =
        smartScaleApi.getScales(bearer(token)).map { it.toModel() }

    suspend fun getScaleDetails(token: String, smartScaleId: Int): SmartScaleDetails =
        smartScaleApi.getScaleDetails(smartScaleId, bearer(token)).toModel()

    suspend fun getScaleStock(token: String, smartScaleId: Int): List<StockItem> =
        smartScaleApi.getScaleStock(smartScaleId, bearer(token)).map { it.toModel() }

    suspend fun createScale(token: String, name: String): SmartScaleSummary =
        smartScaleApi.createScale(bearer(token), name).toModel()

    suspend fun updateScale(
        token: String,
        smartScaleId: Int,
        name: String,
        stockItems: List<StockItem>,
        extraIngredientIds: List<Int> = emptyList(),
    ) {
        val updateItems = buildList {
            addAll(
                stockItems.map {
                    StockItemUpdateRequest(
                        stockItemId = it.stockItemId,
                        ingredientId = it.ingredientId,
                    )
                }
            )
            addAll(extraIngredientIds.map { ingredientId ->
                StockItemUpdateRequest(stockItemId = null, ingredientId = ingredientId)
            })
        }

        smartScaleApi.updateScale(
            smartScaleId = smartScaleId,
            authorization = bearer(token),
            body = UpdateSmartScaleRequest(
                name = name,
                stockItems = updateItems,
            ),
        )
    }

    suspend fun deleteScale(token: String, smartScaleId: Int) {
        smartScaleApi.deleteScale(smartScaleId, bearer(token))
    }

    suspend fun getAvailableIngredients(): List<Ingredient> =
        ingredientApi.getIngredients().map { it.toModel() }

    private fun bearer(token: String): String = "Bearer $token"
}

class AdminRepository(
    private val recipeApi: RecipeApi,
    private val tagApi: TagApi,
    private val ingredientApi: IngredientApi,
    private val adminLogApi: AdminLogApi,
    private val userApi: UserApi,
) {
    suspend fun getIngredients(): List<Ingredient> =
        ingredientApi.getIngredients().map { it.toModel() }

    suspend fun createIngredient(token: String, name: String, description: String): Ingredient =
        ingredientApi.createIngredient(
            authorization = bearer(token),
            body = CreateIngredientRequest(name = name, description = description),
        ).toModel()

    suspend fun deleteIngredient(token: String, ingredientId: Int) {
        ingredientApi.deleteIngredient(ingredientId, bearer(token))
    }

    suspend fun createTag(token: String, name: String): Tag =
        tagApi.createTag(bearer(token), name).toModel()

    suspend fun deleteTag(token: String, tagId: Int) {
        tagApi.deleteTag(tagId, bearer(token))
    }

    suspend fun deleteRecipe(token: String, recipeId: Int) {
        recipeApi.deleteRecipe(recipeId, bearer(token))
    }

    suspend fun getUsers(token: String): List<AdminUser> =
        userApi.getUsers(bearer(token)).map { it.toModel() }

    suspend fun getLogs(token: String): List<AdminActivityLogEntry> =
        adminLogApi.getLogs(bearer(token)).map { it.toModel() }

    private fun bearer(token: String): String = "Bearer $token"
}
