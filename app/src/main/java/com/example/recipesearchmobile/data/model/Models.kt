package com.example.recipesearchmobile.data.model

enum class Difficulty {
    Easy,
    Medium,
    Hard,
}

enum class PreferenceType {
    Like,
    Dislike,
}

data class Recipe(
    val recipeId: Int? = null,
    val title: String = "",
    val imageUrl: String = "",
    val description: String = "",
    val instructions: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val difficulty: Difficulty = Difficulty.Easy,
    val calories: Float = 0f,
    val proteins: Float = 0f,
    val carbs: Float = 0f,
    val fats: Float = 0f,
    val cookingMinutes: Int = 0,
    val reviewCount: Int = 0,
    val averageRating: Double = 0.0,
)

data class RecipeIngredient(
    val recipeIngredientId: Int? = null,
    val recipeId: Int = 0,
    val ingredientId: Int = 0,
    val ingredientName: String = "",
    val amount: Float = 0f,
    val unit: String = "",
)

data class RecipeTag(
    val recipeTagId: Int = 0,
    val recipeId: Int = 0,
    val tagId: Int = 0,
    val tagName: String = "",
)

data class Tag(
    val tagId: Int? = null,
    val name: String = "",
)

data class Ingredient(
    val ingredientId: Int? = null,
    val name: String = "",
    val description: String = "",
)

data class SmartScaleSummary(
    val smartScaleId: Int = 0,
    val name: String = "",
    val status: String = "",
    val lastSync: String = "",
    val trackedIngredientsCount: Int = 0,
)

data class StockItem(
    val stockItemId: Int = 0,
    val ingredientId: Int = 0,
    val ingredientName: String = "",
    val currentWeight: Float = 0f,
    val unit: String = "g",
    val lastMeasured: String = "",
)

data class SmartScaleDetails(
    val smartScaleId: Int = 0,
    val name: String = "",
    val status: String = "",
    val lastSync: String = "",
    val stockItems: List<StockItem> = emptyList(),
)

data class Review(
    val reviewId: Int = 0,
    val recipeId: Int = 0,
    val recipeName: String? = null,
    val userId: Int = 0,
    val userName: String? = null,
    val rating: Int = 0,
    val comment: String = "",
    val createdAt: String = "",
)

data class UserPreference(
    val userPreferencesId: Int = 0,
    val userId: Int = 0,
    val tagId: Int = 0,
    val tagName: String? = null,
    val preferenceType: PreferenceType = PreferenceType.Like,
    val markerColor: String = "#65743A",
)

data class JwtSession(
    val token: String,
    val userId: Int?,
    val role: String?,
)

data class AdminUser(
    val username: String = "",
    val email: String = "",
    val role: String = "User",
)

data class AdminActivityLogEntry(
    val adminActivityLogId: Int = 0,
    val userId: Int = 0,
    val actionType: String = "",
    val details: String = "",
    val timestamp: String = "",
)

data class RecipeDetailsBundle(
    val recipe: Recipe,
    val tags: List<RecipeTag>,
    val reviews: List<Review>,
)
