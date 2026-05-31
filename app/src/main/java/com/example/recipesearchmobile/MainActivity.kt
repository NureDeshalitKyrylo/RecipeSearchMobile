package com.example.recipesearchmobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.recipesearchmobile.ui.theme.RecipeSearchMobileTheme
import com.example.recipesearchmobile.data.AppContainer
import com.example.recipesearchmobile.presentation.AppViewModel
import com.example.recipesearchmobile.presentation.AppViewModelFactory
import com.example.recipesearchmobile.ui.RecipeSearchApp

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<AppViewModel> {
        AppViewModelFactory(AppContainer(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RecipeSearchMobileTheme {
                RecipeSearchApp(viewModel = viewModel)
            }
        }
    }
}
