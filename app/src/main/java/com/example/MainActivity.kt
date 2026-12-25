package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.SoundManager
import com.example.data.GameRepository
import com.example.data.SugarPopDatabase
import com.example.ui.AppViewModelFactory
import com.example.ui.GameViewModel
import com.example.ui.MapViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.theme.SugarPopTheme

private const val ROUTE_HOME = "home"
private const val ROUTE_MAP = "level_map"
private const val ROUTE_GAME = "game/{levelNumber}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = SugarPopDatabase.getInstance(applicationContext)
        val repository = GameRepository(database.gameDao())
        val soundManager = SoundManager()

        setContent {
            SugarPopTheme {
                val navController = rememberNavController()
                val factory = remember { AppViewModelFactory(repository, soundManager) }
                val mapViewModel: MapViewModel = viewModel(factory = factory)
                val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = mapState,
                            onPlayHighest = { levelNum ->
                                soundManager.playButtonClick()
                                navController.navigate("game/$levelNum")
                            },
                            onOpenMap = {
                                soundManager.playButtonClick()
                                navController.navigate(ROUTE_MAP)
                            },
                            onClaimDaily = { mapViewModel.claimDailyReward() },
                            onToggleSound = { mapViewModel.setSoundEnabled(it) },
                            onToggleHaptics = { mapViewModel.setHapticsEnabled(it) },
                            onSaveRepoAndSync = { mapViewModel.saveGithubRepoAndSync(it) },
                            onCheckUpdatesNow = { mapViewModel.checkNow() },
                            onDismissUpdate = { mapViewModel.dismissUpdate(it) },
                            onResetProgress = { mapViewModel.resetAllProgress() },
                            onDismissMessage = { mapViewModel.clearMessage() },
                        )
                    }

                    composable(ROUTE_MAP) {
                        LevelMapScreen(
                            uiState = mapState,
                            onBack = {
                                soundManager.playButtonClick()
                                navController.popBackStack()
                            },
                            onPlayLevel = { levelNum ->
                                soundManager.playButtonClick()
                                navController.navigate("game/$levelNum")
                            },
                            onClaimChest = { levelNum ->
                                mapViewModel.claimMilestoneChest(levelNum)
                            },
                            onDismissMessage = { mapViewModel.clearMessage() },
                        )
                    }

                    composable(
                        route = ROUTE_GAME,
                        arguments = listOf(navArgument("levelNumber") { type = NavType.IntType }),
                    ) { backStackEntry ->
                        val levelNum = backStackEntry.arguments?.getInt("levelNumber") ?: 1
                        val gameViewModel: GameViewModel = viewModel(
                            viewModelStoreOwner = backStackEntry,
                            factory = factory,
                        )
                        val gameState by gameViewModel.uiState.collectAsStateWithLifecycle()

                        LaunchedEffect(levelNum) {
                            gameViewModel.startLevel(levelNum)
                        }

                        GameScreen(
                            uiState = gameState,
                            onCellTapped = { gameViewModel.onCellTapped(it) },
                            onSwipe = { from, to -> gameViewModel.onSwipe(from, to) },
                            onBoosterClick = { gameViewModel.onBoosterClicked(it) },
                            onCancelBooster = { gameViewModel.cancelArmedBooster() },
                            onRestartLevel = { gameViewModel.startLevel(levelNum) },
                            onNextLevel = { nextLevelNum ->
                                soundManager.playButtonClick()
                                navController.navigate("game/$nextLevelNum") {
                                    popUpTo(ROUTE_GAME) { inclusive = true }
                                }
                            },
                            onBackToMap = {
                                soundManager.playButtonClick()
                                if (!navController.popBackStack(ROUTE_MAP, inclusive = false)) {
                                    navController.navigate(ROUTE_MAP) {
                                        popUpTo(ROUTE_HOME) { inclusive = false }
                                    }
                                }
                            },
                            onToggleSound = { gameViewModel.toggleSound() },
                            onToggleHaptics = { gameViewModel.toggleHaptics() },
                        )
                    }
                }
            }
        }
    }
}
