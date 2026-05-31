package com.example.recipesearchmobile.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.example.recipesearchmobile.BuildConfig
import com.example.recipesearchmobile.data.model.Difficulty
import com.example.recipesearchmobile.data.model.PreferenceType
import com.example.recipesearchmobile.data.model.Recipe
import com.example.recipesearchmobile.data.model.RecipeTag
import com.example.recipesearchmobile.data.model.UserPreference
import com.example.recipesearchmobile.presentation.RecipeSearchUiState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    uiState: RecipeSearchUiState,
    onRefresh: () -> Unit,
    onRecipeClick: (Int) -> Unit,
) {
    val trackedStockItems = remember(uiState.smartScaleDetailsById) {
        uiState.smartScaleDetailsById.values
            .flatMap { it.stockItems }
            .distinctBy { it.ingredientId }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        when {
            uiState.isBootstrapping -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        HomeHeroCard(
                            recipe = uiState.randomRecipe,
                            recipeTags = uiState.randomRecipe?.recipeId?.let { uiState.recipeTagsByRecipeId[it] }.orEmpty(),
                            preferences = uiState.preferences,
                            trackedStockItems = trackedStockItems,
                            isRefreshing = uiState.isRefreshing,
                            onRefresh = onRefresh,
                            onRecipeClick = onRecipeClick,
                        )
                    }
                    item {
                        SectionHeader(
                            title = "Ingredients",
                            subtitle = "Everything you need for this recipe.",
                        )
                    }
                    items(uiState.recipes, key = { it.recipeId ?: it.title.hashCode() }) { recipe ->
                        RecipeListItem(
                            recipe = recipe,
                            recipeTags = uiState.recipeTagsByRecipeId[recipe.recipeId].orEmpty(),
                            preferences = uiState.preferences,
                            trackedStockItems = trackedStockItems,
                            onRecipeClick = onRecipeClick,
                        )
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    uiState: RecipeSearchUiState,
    onQueryChange: (String) -> Unit,
    onTagClick: (Int?) -> Unit,
    onDifficultyClick: (Difficulty) -> Unit,
    onRecipeClick: (Int) -> Unit,
) {
    val trackedStockItems = remember(uiState.smartScaleDetailsById) {
        uiState.smartScaleDetailsById.values
            .flatMap { it.stockItems }
            .distinctBy { it.ingredientId }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Search and filters",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Keyword") },
                placeholder = { Text("For example: pasta, soup, chicken") },
                singleLine = true,
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Difficulty", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { difficulty ->
                        FilterChip(
                            selected = uiState.selectedDifficulty == difficulty,
                            onClick = { onDifficultyClick(difficulty) },
                            label = { Text(difficulty.name) },
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Tags", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.tags.forEach { tag ->
                        FilterChip(
                            selected = uiState.selectedTagId == tag.tagId,
                            onClick = { onTagClick(tag.tagId) },
                            label = { Text(tag.name) },
                        )
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Users",
                subtitle = "Current account list with role information.",
            )
        }
        if (uiState.searchResults.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No recipes found",
                    subtitle = "Try a different search or clear one of the filters.",
                )
            }
        } else {
            items(uiState.searchResults, key = { it.recipeId ?: it.title.hashCode() }) { recipe ->
                RecipeListItem(
                    recipe = recipe,
                    recipeTags = uiState.recipeTagsByRecipeId[recipe.recipeId].orEmpty(),
                    preferences = uiState.preferences,
                    trackedStockItems = trackedStockItems,
                    onRecipeClick = onRecipeClick,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: RecipeSearchUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onLogout: () -> Unit,
    onCreatePreference: (Int, PreferenceType, String) -> Unit,
    onDeletePreference: (Int) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf("login") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var selectedTagId by rememberSaveable { mutableIntStateOf(0) }
    var selectedPreferenceType by rememberSaveable { mutableStateOf(PreferenceType.Like) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Account and personalization",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (uiState.currentSession == null) {
            item {
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = "Sign in to save your preferences and leave reviews.",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = mode == "login",
                                onClick = { mode = "login" },
                                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            ) {
                                Text("Login")
                            }
                            SegmentedButton(
                                selected = mode == "register",
                                onClick = { mode = "register" },
                                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            ) {
                                Text("Register")
                            }
                        }
                        if (mode == "register") {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Username") },
                                singleLine = true,
                            )
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password") },
                            singleLine = true,
                        )
                        Button(
                            onClick = {
                                if (mode == "login") onLogin(email, password)
                                else onRegister(username, email, password)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (mode == "login") "Sign in" else "Create account")
                        }
                    }
                }
            }
        } else {
            item {
                if (false) {
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Signed in", style = MaterialTheme.typography.titleLarge)
                        Text(if (uiState.currentSession.role == "Admin") "Admin account" else "Your account is ready")
                        OutlinedButton(onClick = onLogout) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign out")
                        }
                    }
                }
                }
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Signed in", style = MaterialTheme.typography.titleLarge)
                        Text(if (uiState.currentSession.role == "Admin") "Admin account" else "Your account is ready")
                        OutlinedButton(onClick = onLogout) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign out")
                        }
                    }
                }
            }
            item {
                ElevatedCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text("Add a preference", style = MaterialTheme.typography.titleLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.tags.forEach { tag ->
                                AssistChip(
                                    onClick = { selectedTagId = tag.tagId ?: 0 },
                                    label = { Text(tag.name) },
                                    leadingIcon = if (selectedTagId == tag.tagId) {
                                        {
                                            Box(
                                                modifier = Modifier
                                                    .width(8.dp)
                                                    .height(8.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedPreferenceType == PreferenceType.Like,
                                onClick = { selectedPreferenceType = PreferenceType.Like },
                                label = { Text("Like") },
                            )
                            FilterChip(
                                selected = selectedPreferenceType == PreferenceType.Dislike,
                                onClick = { selectedPreferenceType = PreferenceType.Dislike },
                                label = { Text("Dislike") },
                            )
                        }
                        Button(
                            onClick = {
                                if (selectedTagId != 0) {
                                    val markerColor = if (selectedPreferenceType == PreferenceType.Like) "#65743A" else "#BF4B3D"
                                    onCreatePreference(selectedTagId, selectedPreferenceType, markerColor)
                                }
                            },
                            enabled = selectedTagId != 0,
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
            item {
                SectionHeader(
                            title = "Ingredients",
                            subtitle = "Everything you need for this recipe.",
                        )
            }
            if (uiState.preferences.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No preferences yet",
                        subtitle = "Add a few tags to personalize your recipe browsing.",
                    )
                }
            } else {
                items(uiState.preferences, key = { it.userPreferencesId }) { preference ->
                    PreferenceItem(
                        preference = preference,
                        onDelete = { onDeletePreference(preference.userPreferencesId) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantryScreen(
    uiState: RecipeSearchUiState,
    onRefresh: () -> Unit,
    onCreateScale: (String) -> Unit,
    onDeleteScale: (Int) -> Unit,
    onSelectScale: (Int) -> Unit,
    onAddIngredientToScale: (Int) -> Unit,
    onRemoveIngredientFromScale: (Int) -> Unit,
) {
    val currentScale = uiState.selectedSmartScaleId?.let { uiState.smartScaleDetailsById[it] }
    val trackedIngredientIds = currentScale?.stockItems?.map { it.ingredientId }?.toSet().orEmpty()
    val availableIngredientsToTrack = uiState.pantryIngredients.filter { ingredient ->
        ingredient.ingredientId != null && ingredient.ingredientId !in trackedIngredientIds
    }
    var newScaleName by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IoT pantry",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Track ingredients with a connected smart scale and check the latest stored weights.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh pantry")
                }
            }
        }
        if (uiState.isPantryLoading) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        if (uiState.currentSession == null) {
            item {
                EmptyStateCard(
                    title = "Sign in to use IoT tracking",
                    subtitle = "Connect a smart scale to see tracked ingredients and their latest weights.",
                )
            }
            item {
                SectionHeader(
                    title = "Available ingredients",
                    subtitle = "These are the ingredients you can connect after signing in.",
                )
            }
            items(uiState.pantryIngredients, key = { it.ingredientId ?: it.name }) { ingredient ->
                ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(ingredient.name, style = MaterialTheme.typography.titleMedium)
                        Text(ingredient.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            return@LazyColumn
        }

        item {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Add a smart scale", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = newScaleName,
                        onValueChange = { newScaleName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Scale name") },
                        placeholder = { Text("Kitchen scale #1") },
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onCreateScale(newScaleName.trim())
                            newScaleName = ""
                        },
                        enabled = newScaleName.isNotBlank(),
                    ) {
                        Text("Create smart scale")
                    }
                }
            }
        }

        if (uiState.smartScales.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No smart scale connected yet",
                    subtitle = "Create a scale first, then attach ingredients to start tracking live stock levels.",
                )
            }
        } else {
            item {
                SectionHeader(
                    title = "My smart scales",
                    subtitle = "Choose a connected scale to see its status and tracked stock.",
                )
            }
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.smartScales.forEach { scale ->
                        FilterChip(
                            selected = uiState.selectedSmartScaleId == scale.smartScaleId,
                            onClick = { onSelectScale(scale.smartScaleId) },
                            label = { Text("${scale.name} (${scale.trackedIngredientsCount})") },
                        )
                    }
                }
            }
            currentScale?.let { scale ->
                item {
                    ElevatedCard {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(scale.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Status: ${scale.status}")
                            Text("Last sync: ${scale.lastSync}")
                            if (!scale.status.equals("Online", ignoreCase = true)) {
                                Text(
                                    text = "This scale is currently offline, so you are seeing the latest saved measurements.",
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Text(
                                    text = "This scale is online, so ingredient weights can update from the connected device.",
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            TextButton(onClick = { onDeleteScale(scale.smartScaleId) }) {
                                Text("Delete scale")
                            }
                        }
                    }
                }
                item {
                    SectionHeader(
                        title = "Tracked ingredients",
                        subtitle = "These ingredients are attached to the selected smart scale and already have weight readings.",
                    )
                }
                if (scale.stockItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Nothing is being tracked yet",
                            subtitle = "Add at least one ingredient below so the smart scale can start tracking stock.",
                        )
                    }
                } else {
                    items(scale.stockItems, key = { it.stockItemId }) { stockItem ->
                        ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stockItem.ingredientName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${stockItem.currentWeight.toInt()} ${stockItem.unit} • ${stockItem.lastMeasured}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                TextButton(onClick = { onRemoveIngredientFromScale(stockItem.stockItemId) }) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
                item {
                    SectionHeader(
                        title = "Add to tracking",
                        subtitle = "These ingredients are available but not yet attached to the selected smart scale.",
                    )
                }
                if (availableIngredientsToTrack.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Everything available is already connected",
                            subtitle = "Add more ingredients from the admin area if you want to expand the list.",
                        )
                    }
                } else {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            availableIngredientsToTrack.forEach { ingredient ->
                                ingredient.ingredientId?.let { ingredientId ->
                                    AssistChip(
                                        onClick = { onAddIngredientToScale(ingredientId) },
                                        label = { Text(ingredient.name) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    uiState: RecipeSearchUiState,
    onRefresh: () -> Unit,
    onCreateTag: (String) -> Unit,
    onDeleteTag: (Int) -> Unit,
    onCreateIngredient: (String, String) -> Unit,
    onDeleteIngredient: (Int) -> Unit,
    onDeleteRecipe: (Int) -> Unit,
) {
    if (uiState.currentSession?.role != "Admin") {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                title = "Admin access required",
                subtitle = "Sign in with an admin account to manage content and review activity.",
            )
        }
        return
    }

    var newTagName by rememberSaveable { mutableStateOf("") }
    var newIngredientName by rememberSaveable { mutableStateOf("") }
    var newIngredientDescription by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Admin console",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Manage tags, ingredients, recipes, users, and activity logs.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh admin data")
                }
            }
        }
        if (uiState.isAdminDataLoading) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AdminMetricCard("Recipes", uiState.recipes.size.toString())
                AdminMetricCard("Tags", uiState.tags.size.toString())
                AdminMetricCard("Ingredients", uiState.adminIngredients.size.toString())
                AdminMetricCard("Users", uiState.adminUsers.size.toString())
            }
        }
        item {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Create tag", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tag name") },
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onCreateTag(newTagName.trim())
                            newTagName = ""
                        },
                        enabled = newTagName.isNotBlank(),
                    ) {
                        Text("Create tag")
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Tags",
                subtitle = "Add or remove tags used for browsing and personalization.",
            )
        }
        items(uiState.tags, key = { it.tagId ?: it.name }) { tag ->
            ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tag.name, style = MaterialTheme.typography.titleMedium)
                    if (tag.tagId != null) {
                        TextButton(onClick = { onDeleteTag(tag.tagId) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
        item {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Create ingredient", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = newIngredientName,
                        onValueChange = { newIngredientName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Ingredient name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = newIngredientDescription,
                        onValueChange = { newIngredientDescription = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Short description") },
                    )
                    Button(
                        onClick = {
                            onCreateIngredient(newIngredientName.trim(), newIngredientDescription.trim())
                            newIngredientName = ""
                            newIngredientDescription = ""
                        },
                        enabled = newIngredientName.isNotBlank() && newIngredientDescription.isNotBlank(),
                    ) {
                        Text("Create ingredient")
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Ingredients",
                subtitle = "Manage the ingredient list used across recipes and tracking.",
            )
        }
        items(uiState.adminIngredients, key = { it.ingredientId ?: it.name }) { ingredient ->
            ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ingredient.name, style = MaterialTheme.typography.titleMedium)
                        Text(ingredient.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    ingredient.ingredientId?.let { ingredientId ->
                        TextButton(onClick = { onDeleteIngredient(ingredientId) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Recipe moderation",
                subtitle = "Remove recipes from the catalog when needed.",
            )
        }
        items(uiState.recipes, key = { it.recipeId ?: it.title }) { recipe ->
            ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(recipe.title, style = MaterialTheme.typography.titleMedium)
                        Text(recipe.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    recipe.recipeId?.let { recipeId ->
                        TextButton(onClick = { onDeleteRecipe(recipeId) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Users",
                subtitle = "Current account list with role information.",
            )
        }
        items(uiState.adminUsers, key = { it.email }) { user ->
            ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(user.username, style = MaterialTheme.typography.titleMedium)
                    Text(user.email, style = MaterialTheme.typography.bodyMedium)
                    Text(user.role, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            SectionHeader(
                title = "Admin activity log",
                subtitle = "Recent admin actions recorded by the backend.",
            )
        }
        items(uiState.adminLogs.take(20), key = { it.adminActivityLogId }) { log ->
            ElevatedCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(log.actionType, style = MaterialTheme.typography.titleMedium)
                    Text(log.details, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = log.timestamp,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailsScreen(
    uiState: RecipeSearchUiState,
    recipeId: Int,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddReview: (Int, Int, String) -> Unit,
    onOpenPantry: () -> Unit,
) {
    val details = uiState.recipeDetails[recipeId]
    val context = LocalContext.current
    val trackedStockItems = remember(uiState.smartScaleDetailsById) {
        uiState.smartScaleDetailsById.values
            .flatMap { it.stockItems }
            .distinctBy { it.ingredientId }
    }
    var rating by rememberSaveable { mutableIntStateOf(5) }
    var comment by rememberSaveable { mutableStateOf("") }
    var keepScreenOn by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(keepScreenOn) {
        val activity = context as? Activity
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(details?.recipe?.title ?: "Recipe details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            uiState.isRecipeDetailsLoading && details == null -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }

            details == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Couldn't load the recipe")
                        Button(onClick = onRetry) { Text("Try again") }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        RecipeHeroCard(
                            recipe = details.recipe,
                            trackedStockItems = trackedStockItems,
                        )
                    }
                    item {
                        PreferenceMatchCard(
                            recipeTags = details.tags,
                            preferences = uiState.preferences,
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(details.recipe.description, style = MaterialTheme.typography.bodyLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                details.tags.forEach { tag ->
                                    AssistChip(onClick = {}, label = { Text(tag.tagName) })
                                }
                            }
                        }
                    }
                    item {
                        NutritionCard(recipe = details.recipe)
                    }
                    item {
                        SectionHeader(
                            title = "Ingredients",
                            subtitle = "Everything you need for this recipe.",
                        )
                    }
                    items(details.recipe.ingredients, key = { it.recipeIngredientId ?: it.ingredientId }) { ingredient ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(ingredient.ingredientName)
                            Text("${ingredient.amount} ${ingredient.unit}")
                        }
                        HorizontalDivider()
                    }
                    item {
                        IoTRecipeMatchCard(
                            recipe = details.recipe,
                            trackedStockItems = trackedStockItems,
                            onOpenPantry = onOpenPantry,
                        )
                    }
                    item {
                        SectionHeader(
                            title = "Cooking mode",
                            subtitle = "Follow the recipe step by step, start timers from the text, and keep the screen awake when you need it.",
                        )
                    }
                    item {
                        FilterChip(
                            selected = keepScreenOn,
                            onClick = { keepScreenOn = !keepScreenOn },
                            label = { Text(if (keepScreenOn) "Screen stays awake" else "Keep screen awake") },
                        )
                    }
                    item {
                        CookingModeCard(instructions = details.recipe.instructions)
                    }
                    item {
                        SectionHeader(
                            title = "Full instructions",
                            subtitle = "Read the full recipe exactly as it was written.",
                        )
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Text(
                                text = details.recipe.instructions,
                                modifier = Modifier.padding(20.dp),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    item {
                        SectionHeader(
                            title = "Reviews",
                            subtitle = "You can post a review after signing in.",
                        )
                    }
                    if (uiState.currentSession != null) {
                        item {
                            ElevatedCard {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text("Add a review", style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        (1..5).forEach { star ->
                                            FilterChip(
                                                selected = rating == star,
                                                onClick = { rating = star },
                                                label = { Text(star.toString()) },
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = comment,
                                        onValueChange = { comment = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Comment") },
                                    )
                                    Button(
                                        onClick = {
                                            if (comment.isNotBlank()) {
                                                onAddReview(recipeId, rating, comment)
                                                comment = ""
                                            }
                                        },
                                    ) {
                                        Text("Post review")
                                    }
                                }
                            }
                        }
                    }
                    if (details.reviews.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No reviews yet",
                                subtitle = "Be the first to rate and review this recipe.",
                            )
                        }
                    } else {
                        items(details.reviews, key = { it.reviewId }) { review ->
                            ElevatedCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${review.userName ?: "Anonymous"} • ${review.rating}/5",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(review.comment)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeroCard(
    recipe: Recipe?,
    recipeTags: List<RecipeTag>,
    preferences: List<UserPreference>,
    trackedStockItems: List<com.example.recipesearchmobile.data.model.StockItem>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onRecipeClick: (Int) -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pick something new",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Refresh for a different recipe or shake your phone on this screen.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh random recipe")
                }
            }
            if (isRefreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (recipe != null && recipe.recipeId != null) {
                RecipeHeroCard(
                    recipe = recipe,
                    recipeTags = recipeTags,
                    preferences = preferences,
                    trackedStockItems = trackedStockItems,
                    onClick = { onRecipeClick(recipe.recipeId) },
                )
            } else {
                EmptyStateCard(
                    title = "No random recipe yet",
                    subtitle = "Refresh this card once the backend is available.",
                )
            }
        }
    }
}

@Composable
private fun RecipeHeroCard(
    recipe: Recipe,
    recipeTags: List<RecipeTag> = emptyList(),
    preferences: List<UserPreference> = emptyList(),
    trackedStockItems: List<com.example.recipesearchmobile.data.model.StockItem> = emptyList(),
    onClick: (() -> Unit)? = null,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(24.dp),
    ) {
        val context = LocalContext.current
        Column {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(recipe.imageUrl.toImageModel())
                    .crossfade(true)
                    .build(),
                imageLoader = rememberSvgImageLoader(),
                contentDescription = recipe.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            )
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AssistChip(onClick = {}, label = { Text(recipe.difficulty.name) })
                    AssistChip(onClick = {}, label = { Text("${recipe.cookingMinutes} min") })
                    AssistChip(onClick = {}, label = { Text("${"%.1f".format(recipe.averageRating)}/5") })
                }
                PreferenceMarkers(recipeTags = recipeTags, preferences = preferences)
                IoTAvailabilityBadge(recipe = recipe, trackedStockItems = trackedStockItems)
                Text(recipe.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(recipe.description, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RecipeListItem(
    recipe: Recipe,
    recipeTags: List<RecipeTag>,
    preferences: List<UserPreference>,
    trackedStockItems: List<com.example.recipesearchmobile.data.model.StockItem>,
    onRecipeClick: (Int) -> Unit,
) {
    val recipeId = recipe.recipeId ?: return
    val context = LocalContext.current
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clickable { onRecipeClick(recipeId) },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(recipe.imageUrl.toImageModel())
                    .crossfade(true)
                    .build(),
                imageLoader = rememberSvgImageLoader(),
                contentDescription = recipe.title,
                modifier = Modifier
                    .width(104.dp)
                    .height(104.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(recipe.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(recipe.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PreferenceMarkers(recipeTags = recipeTags, preferences = preferences, compact = true)
                IoTAvailabilityBadge(recipe = recipe, trackedStockItems = trackedStockItems, compact = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${recipe.cookingMinutes} min", color = MaterialTheme.colorScheme.primary)
                    Text(recipe.difficulty.name, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferenceMatchCard(
    recipeTags: List<RecipeTag>,
    preferences: List<UserPreference>,
) {
    val matches = remember(recipeTags, preferences) {
        recipeTags.mapNotNull { tag ->
            preferences.firstOrNull { it.tagId == tag.tagId }?.let { preference -> tag to preference }
        }
    }

    if (preferences.isEmpty()) return

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Preference matches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (matches.isEmpty()) {
                Text(
                    "None of this recipe's tags match your saved preferences yet.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    matches.forEach { (tag, preference) ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text("${tag.tagName}: ${if (preference.preferenceType == PreferenceType.Like) "match" else "avoid"}")
                            },
                            colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                                containerColor = colorFromHex(preference.markerColor).copy(alpha = 0.18f),
                                labelColor = colorFromHex(preference.markerColor),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IoTAvailabilityBadge(
    recipe: Recipe,
    trackedStockItems: List<com.example.recipesearchmobile.data.model.StockItem>,
    compact: Boolean = false,
) {
    val matchedStock = remember(recipe, trackedStockItems) {
        trackedStockItems.filter { stockItem ->
            recipe.ingredients.any { ingredient -> ingredient.ingredientId == stockItem.ingredientId }
        }
    }

    if (matchedStock.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AssistChip(
            onClick = {},
            label = {
                Text(
                    if (compact) {
                        "IoT ${matchedStock.size}"
                    } else {
                        "IoT tracks ${matchedStock.size} ingredient(s)"
                    }
                )
            },
            colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        )
    }
}

@Composable
private fun IoTRecipeMatchCard(
    recipe: Recipe,
    trackedStockItems: List<com.example.recipesearchmobile.data.model.StockItem>,
    onOpenPantry: () -> Unit,
) {
    val matchedStock = remember(recipe, trackedStockItems) {
        trackedStockItems.filter { stockItem ->
            recipe.ingredients.any { ingredient -> ingredient.ingredientId == stockItem.ingredientId }
        }
    }

    if (matchedStock.isEmpty()) return

    ElevatedCard {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("IoT ingredient status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Some ingredients for this recipe are already being tracked through your smart scale.",
                style = MaterialTheme.typography.bodyMedium,
            )
            matchedStock.forEach { stockItem ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stockItem.ingredientName)
                    Text("${stockItem.currentWeight.toInt()} ${stockItem.unit}")
                }
            }
            TextButton(onClick = onOpenPantry) {
                Text("Open pantry tracking")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferenceMarkers(
    recipeTags: List<RecipeTag>,
    preferences: List<UserPreference>,
    compact: Boolean = false,
) {
    if (preferences.isEmpty()) return

    val matches = remember(recipeTags, preferences) {
        recipeTags.mapNotNull { tag ->
            preferences.firstOrNull { it.tagId == tag.tagId }?.let { preference -> tag to preference }
        }
    }

    if (matches.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        matches.forEach { (tag, preference) ->
            val color = colorFromHex(preference.markerColor)
            AssistChip(
                onClick = {},
                label = {
                    Text(
                        if (compact) tag.tagName else "${tag.tagName} ${if (preference.preferenceType == PreferenceType.Like) "liked" else "avoid"}",
                        maxLines = 1,
                    )
                },
                colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                    containerColor = color.copy(alpha = 0.16f),
                    labelColor = color,
                ),
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(8.dp)
                            .background(color, CircleShape),
                    )
                },
            )
        }
    }
}

@Composable
private fun CookingModeCard(instructions: String) {
    val steps = remember(instructions) { parseInstructionSteps(instructions) }
    var currentStepIndex by rememberSaveable(instructions) { mutableIntStateOf(0) }
    var timerRemainingSeconds by rememberSaveable(instructions, currentStepIndex) { mutableLongStateOf(0L) }
    val currentStep = steps.getOrElse(currentStepIndex) { "" }
    val suggestedMinutes = remember(currentStep) { extractSuggestedMinutes(currentStep) }

    LaunchedEffect(timerRemainingSeconds) {
        while (timerRemainingSeconds > 0) {
            delay(1000)
            timerRemainingSeconds -= 1
        }
    }

    ElevatedCard {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cooking mode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Follow each step in order and start a timer whenever the app detects a cooking time.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                AssistChip(onClick = {}, label = { Text("${currentStepIndex + 1}/${steps.size}") })
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    text = currentStep,
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            if (suggestedMinutes != null || timerRemainingSeconds > 0) {
                TimerPanel(
                    suggestedMinutes = suggestedMinutes,
                    timerRemainingSeconds = timerRemainingSeconds,
                    onStartSuggested = {
                        val minutes = suggestedMinutes ?: return@TimerPanel
                        timerRemainingSeconds = minutes * 60L
                    },
                    onStop = { timerRemainingSeconds = 0L },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(
                    onClick = { currentStepIndex = (currentStepIndex - 1).coerceAtLeast(0) },
                    enabled = currentStepIndex > 0,
                ) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back")
                }
                OutlinedButton(
                    onClick = { currentStepIndex = (currentStepIndex + 1).coerceAtMost(steps.lastIndex) },
                    enabled = currentStepIndex < steps.lastIndex,
                ) {
                    Text("Next")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun TimerPanel(
    suggestedMinutes: Int?,
    timerRemainingSeconds: Long,
    onStartSuggested: () -> Unit,
    onStop: () -> Unit,
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Timer, contentDescription = null)
                Column {
                    Text(
                        text = if (timerRemainingSeconds > 0) "Timer running" else "Step timer",
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (timerRemainingSeconds > 0) {
                            formatTimer(timerRemainingSeconds)
                        } else {
                            suggestedMinutes?.let { "Detected: $it min" } ?: "No time detected in this step"
                        },
                    )
                }
            }
            if (timerRemainingSeconds > 0) {
                TextButton(onClick = onStop) { Text("Stop") }
            } else if (suggestedMinutes != null) {
                Button(onClick = onStartSuggested) { Text("Start") }
            }
        }
    }
}

private fun String.toImageModel(): String? {
    if (isBlank()) return null
    if (startsWith("http://") || startsWith("https://")) return this
    val normalizedBase = BuildConfig.API_BASE_URL.removeSuffix("/")
    val normalizedPath = if (startsWith("/")) this else "/$this"
    return normalizedBase + normalizedPath
}

@Composable
private fun rememberSvgImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}

private fun parseInstructionSteps(instructions: String): List<String> {
    val normalized = instructions
        .replace("\r", "\n")
        .split("\n")
        .flatMap { line -> line.split(Regex("(?<=[.!?])\\s+")) }
        .map { it.trim().trimStart('-', '•', ' ') }
        .filter { it.isNotBlank() }

    return if (normalized.isEmpty()) listOf("No instructions provided.") else normalized
}

private fun extractSuggestedMinutes(step: String): Int? {
    val regex = Regex("(\\d{1,3})\\s*(хв|хвилин|minutes|min)", RegexOption.IGNORE_CASE)
    return regex.find(step)?.groupValues?.get(1)?.toIntOrNull()
}

private fun formatTimer(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun colorFromHex(hex: String): Color {
    val normalized = hex.removePrefix("#")
    val parsed = when (normalized.length) {
        3 -> normalized.map { "$it$it" }.joinToString("")
        6 -> normalized
        else -> return Color(0xFF65743A)
    }
    return runCatching { Color(android.graphics.Color.parseColor("#$parsed")) }
        .getOrDefault(Color(0xFF65743A))
}

@Composable
private fun NutritionCard(recipe: Recipe) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Nutrition", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                NutritionMetric(label = "Calories", value = recipe.calories.toInt().toString())
                NutritionMetric(label = "Protein", value = "${recipe.proteins.toInt()} g")
                NutritionMetric(label = "Carbs", value = "${recipe.carbs.toInt()} g")
                NutritionMetric(label = "Fats", value = "${recipe.fats.toInt()} g")
            }
        }
    }
}

@Composable
private fun NutritionMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String) {
    ElevatedCard {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PreferenceItem(
    preference: UserPreference,
    onDelete: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(preference.tagName ?: "Tag ${preference.tagId}", fontWeight = FontWeight.SemiBold)
                Text(preference.preferenceType.name)
            }
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(subtitle)
        }
    }
}


