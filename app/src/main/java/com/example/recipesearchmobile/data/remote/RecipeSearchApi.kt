package com.example.recipesearchmobile.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.PUT
import retrofit2.http.Query

interface AuthApi {
    @POST("api/Auth/login")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @POST("api/Auth/register")
    suspend fun register(@Body body: RegisterRequest): TokenResponse
}

interface RecipeApi {
    @GET("api/Recipe")
    suspend fun getAllRecipes(): List<RecipeResponse>

    @GET("api/Recipe/{id}")
    suspend fun getRecipe(@Path("id") recipeId: Int): RecipeResponse

    @GET("api/Recipe/random")
    suspend fun getRandomRecipe(): RecipeResponse

    @GET("api/Recipe/search")
    suspend fun searchRecipes(@Query("keyword") keyword: String): List<RecipeResponse>

    @GET("api/Recipe/by-tag/{tagId}")
    suspend fun getRecipesByTag(@Path("tagId") tagId: Int): List<RecipeResponse>

    @GET("api/Recipe/difficulty/{difficulty}")
    suspend fun getRecipesByDifficulty(@Path("difficulty") difficulty: String): List<RecipeResponse>

    @GET("api/Recipe/{recipeId}/tags")
    suspend fun getRecipeTags(@Path("recipeId") recipeId: Int): List<RecipeTagResponse>

    @DELETE("api/Recipe/{id}")
    suspend fun deleteRecipe(
        @Path("id") recipeId: Int,
        @Header("Authorization") authorization: String,
    )
}

interface ReviewApi {
    @GET("api/Review/recipe/{recipeId}")
    suspend fun getReviewsByRecipe(@Path("recipeId") recipeId: Int): List<ReviewResponse>

    @POST("api/Review/recipe/{recipeId}")
    suspend fun addReview(
        @Path("recipeId") recipeId: Int,
        @Header("Authorization") authorization: String,
        @Body body: CreateReviewRequest,
    ): ReviewResponse

    @DELETE("api/Review/{id}")
    suspend fun deleteReview(
        @Path("id") reviewId: Int,
        @Header("Authorization") authorization: String,
    )
}

interface TagApi {
    @GET("api/Tag")
    suspend fun getTags(): List<TagResponse>

    @POST("api/Tag")
    suspend fun createTag(
        @Header("Authorization") authorization: String,
        @Body body: String,
    ): TagResponse

    @DELETE("api/Tag/{id}")
    suspend fun deleteTag(
        @Path("id") tagId: Int,
        @Header("Authorization") authorization: String,
    )
}

interface UserPreferenceApi {
    @GET("api/UserPreference")
    suspend fun getMyPreferences(@Header("Authorization") authorization: String): List<UserPreferenceResponse>

    @POST("api/UserPreference")
    suspend fun createPreference(
        @Header("Authorization") authorization: String,
        @Body body: CreatePreferenceRequest,
    ): UserPreferenceResponse

    @DELETE("api/UserPreference/{id}")
    suspend fun deletePreference(
        @Path("id") preferenceId: Int,
        @Header("Authorization") authorization: String,
    )
}

interface IngredientApi {
    @GET("api/Ingredient")
    suspend fun getIngredients(): List<IngredientResponse>

    @POST("api/Ingredient")
    suspend fun createIngredient(
        @Header("Authorization") authorization: String,
        @Body body: CreateIngredientRequest,
    ): IngredientResponse

    @DELETE("api/Ingredient/{id}")
    suspend fun deleteIngredient(
        @Path("id") ingredientId: Int,
        @Header("Authorization") authorization: String,
    )
}

interface SmartScaleApi {
    @GET("api/SmartScale")
    suspend fun getScales(@Header("Authorization") authorization: String): List<SmartScaleSummaryResponse>

    @GET("api/SmartScale/{id}")
    suspend fun getScaleDetails(
        @Path("id") smartScaleId: Int,
        @Header("Authorization") authorization: String,
    ): SmartScaleDetailsResponse

    @GET("api/SmartScale/{id}/stock")
    suspend fun getScaleStock(
        @Path("id") smartScaleId: Int,
        @Header("Authorization") authorization: String,
    ): List<StockItemResponse>

    @POST("api/SmartScale")
    suspend fun createScale(
        @Header("Authorization") authorization: String,
        @Body body: String,
    ): SmartScaleSummaryResponse

    @PUT("api/SmartScale/{id}")
    suspend fun updateScale(
        @Path("id") smartScaleId: Int,
        @Header("Authorization") authorization: String,
        @Body body: UpdateSmartScaleRequest,
    )

    @DELETE("api/SmartScale/{id}")
    suspend fun deleteScale(
        @Path("id") smartScaleId: Int,
        @Header("Authorization") authorization: String,
    )
}

interface AdminLogApi {
    @GET("api/AdminLog")
    suspend fun getLogs(@Header("Authorization") authorization: String): List<AdminActivityLogResponse>
}

interface UserApi {
    @GET("api/User")
    suspend fun getUsers(@Header("Authorization") authorization: String): List<AdminUserResponse>
}
