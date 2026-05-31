package com.example.recipesearchmobile.data.remote

import com.example.recipesearchmobile.data.model.Difficulty
import com.example.recipesearchmobile.data.model.PreferenceType
import com.example.recipesearchmobile.data.model.Recipe
import com.example.recipesearchmobile.data.model.RecipeIngredient
import com.example.recipesearchmobile.data.model.RecipeTag
import com.example.recipesearchmobile.data.model.Review
import com.example.recipesearchmobile.data.model.Tag
import com.example.recipesearchmobile.data.model.UserPreference
import com.google.gson.annotations.SerializedName

private fun difficultyFromApi(value: Int?): Difficulty = when (value) {
    0 -> Difficulty.Easy
    1 -> Difficulty.Medium
    2 -> Difficulty.Hard
    else -> Difficulty.Easy
}

private fun preferenceTypeFromApi(value: Int?): PreferenceType = when (value) {
    1 -> PreferenceType.Dislike
    else -> PreferenceType.Like
}

private fun preferenceTypeToApi(value: PreferenceType): Int = when (value) {
    PreferenceType.Like -> 0
    PreferenceType.Dislike -> 1
}

data class TokenResponse(
    @SerializedName("token") val token: String? = null,
    @SerializedName("errors") val errors: List<String>? = null,
)

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
)

data class RegisterRequest(
    @SerializedName("username") val username: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
)

data class CreateReviewRequest(
    @SerializedName("userId") val userId: Int,
    @SerializedName("rating") val rating: Int,
    @SerializedName("comment") val comment: String,
)

data class CreatePreferenceRequest(
    @SerializedName("tagId") val tagId: Int,
    @SerializedName("preferenceType") val preferenceType: Int,
    @SerializedName("markerColor") val markerColor: String,
)

data class RecipeResponse(
    @SerializedName("recipeId") val recipeId: Int? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("imageUrl") val imageUrl: String = "",
    @SerializedName("description") val description: String = "",
    @SerializedName("instructions") val instructions: String = "",
    @SerializedName("ingredients") val ingredients: List<RecipeIngredientResponse>? = null,
    @SerializedName("difficulty") val difficulty: Int? = 0,
    @SerializedName("calories") val calories: Float = 0f,
    @SerializedName("proteins") val proteins: Float = 0f,
    @SerializedName("carbs") val carbs: Float = 0f,
    @SerializedName("fats") val fats: Float = 0f,
    @SerializedName("cookingMinutes") val cookingMinutes: Int = 0,
    @SerializedName("reviewCount") val reviewCount: Int? = 0,
    @SerializedName("averageRating") val averageRating: Double? = 0.0,
) {
    fun toModel(): Recipe = Recipe(
        recipeId = recipeId,
        title = title,
        imageUrl = imageUrl,
        description = description,
        instructions = instructions,
        ingredients = ingredients.orEmpty().map { it.toModel() },
        difficulty = difficultyFromApi(difficulty),
        calories = calories,
        proteins = proteins,
        carbs = carbs,
        fats = fats,
        cookingMinutes = cookingMinutes,
        reviewCount = reviewCount ?: 0,
        averageRating = averageRating ?: 0.0,
    )
}

data class RecipeIngredientResponse(
    @SerializedName("recipeIngredientId") val recipeIngredientId: Int? = null,
    @SerializedName("recipeId") val recipeId: Int = 0,
    @SerializedName("ingredientId") val ingredientId: Int = 0,
    @SerializedName("ingredientName") val ingredientName: String = "",
    @SerializedName("amount") val amount: Float = 0f,
    @SerializedName("unit") val unit: String = "",
) {
    fun toModel(): RecipeIngredient = RecipeIngredient(
        recipeIngredientId = recipeIngredientId,
        recipeId = recipeId,
        ingredientId = ingredientId,
        ingredientName = ingredientName,
        amount = amount,
        unit = unit,
    )
}

data class RecipeTagResponse(
    @SerializedName("recipeTagId") val recipeTagId: Int = 0,
    @SerializedName("recipeId") val recipeId: Int = 0,
    @SerializedName("tagId") val tagId: Int = 0,
    @SerializedName("tagName") val tagName: String = "",
) {
    fun toModel(): RecipeTag = RecipeTag(
        recipeTagId = recipeTagId,
        recipeId = recipeId,
        tagId = tagId,
        tagName = tagName,
    )
}

data class TagResponse(
    @SerializedName("tagId") val tagId: Int? = null,
    @SerializedName("name") val name: String = "",
) {
    fun toModel(): Tag = Tag(tagId = tagId, name = name)
}

data class ReviewResponse(
    @SerializedName("reviewId") val reviewId: Int = 0,
    @SerializedName("recipeId") val recipeId: Int = 0,
    @SerializedName("recipeName") val recipeName: String? = null,
    @SerializedName("userId") val userId: Int = 0,
    @SerializedName("userName") val userName: String? = null,
    @SerializedName("rating") val rating: Int = 0,
    @SerializedName("comment") val comment: String = "",
    @SerializedName("createdAt") val createdAt: String = "",
) {
    fun toModel(): Review = Review(
        reviewId = reviewId,
        recipeId = recipeId,
        recipeName = recipeName,
        userId = userId,
        userName = userName,
        rating = rating,
        comment = comment,
        createdAt = createdAt,
    )
}

data class UserPreferenceResponse(
    @SerializedName("userPreferencesId") val userPreferencesId: Int = 0,
    @SerializedName("userId") val userId: Int = 0,
    @SerializedName("tagId") val tagId: Int = 0,
    @SerializedName("tagName") val tagName: String? = null,
    @SerializedName("preferenceType") val preferenceType: Int? = 0,
    @SerializedName("markerColor") val markerColor: String = "#65743A",
) {
    fun toModel(): UserPreference = UserPreference(
        userPreferencesId = userPreferencesId,
        userId = userId,
        tagId = tagId,
        tagName = tagName,
        preferenceType = preferenceTypeFromApi(preferenceType),
        markerColor = markerColor,
    )
}
