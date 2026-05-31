package com.example.recipesearchmobile.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Home("home", "Discover", Icons.Outlined.Home),
    Search("search", "Search", Icons.AutoMirrored.Outlined.ManageSearch),
    Pantry("pantry", "Pantry", Icons.Outlined.AutoAwesome),
    Profile("profile", "Profile", Icons.Outlined.Person),
    Admin("admin", "Admin", Icons.Outlined.AdminPanelSettings),
}

object AppRoutes {
    const val recipeDetails = "recipe/{recipeId}"

    fun recipeDetails(recipeId: Int): String = "recipe/$recipeId"
}
