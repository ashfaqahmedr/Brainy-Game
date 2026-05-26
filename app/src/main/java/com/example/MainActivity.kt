package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.AppDatabase
import com.example.data.ProgressRepository
import com.example.ui.AppViewModel
import com.example.ui.AppViewModelFactory
import com.example.ui.screens.ColoringScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.PuzzleScreen
import com.example.ui.screens.BubbleShooterScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(this)
        val repository = ProgressRepository(database.progressDao())
        val factory = AppViewModelFactory(repository)

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val viewModel: AppViewModel = viewModel(factory = factory)
                val appState by viewModel.uiState.collectAsStateWithLifecycle()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                progress = appState,
                                onNavigateToMemory = { navController.navigate("memory") },
                                onNavigateToColoring = { navController.navigate("coloring") },
                                onNavigateToPuzzle = { navController.navigate("puzzle") },
                                onNavigateToBubble = { navController.navigate("bubble") }
                            )
                        }
                        composable("memory") {
                            MemoryScreen(
                                level = appState?.memoryLevel ?: 1,
                                onNavigateBack = { navController.popBackStack() },
                                onLevelUp = { viewModel.levelUpMemory() }
                            )
                        }
                        composable("coloring") {
                            ColoringScreen(
                                level = appState?.coloringLevel ?: 1,
                                onNavigateBack = { navController.popBackStack() },
                                onLevelUp = { viewModel.levelUpColoring() }
                            )
                        }
                        composable("puzzle") {
                            PuzzleScreen(
                                level = appState?.puzzleLevel ?: 1,
                                onNavigateBack = { navController.popBackStack() },
                                onLevelUp = { viewModel.levelUpPuzzle() }
                            )
                        }
                        composable("bubble") {
                            BubbleShooterScreen(
                                level = appState?.bubbleLevel ?: 1,
                                onNavigateBack = { navController.popBackStack() },
                                onLevelUp = { viewModel.levelUpBubble() }
                            )
                        }
                    }
                }
            }
        }
    }
}
