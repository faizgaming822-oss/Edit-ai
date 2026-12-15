package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.EditorByFaizTheme
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.EditorViewModel
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object StudioRoute

@Serializable
object ExportRoute

@Serializable
object ModelsRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            EditorByFaizTheme {
                Surface(
                    color = ObsidianVoid,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val viewModel: EditorViewModel = viewModel()
                    val navController = rememberNavController()

                    val selectedVideo by viewModel.selectedVideo.collectAsStateWithLifecycle()
                    val selectedStyle by viewModel.selectedStyle.collectAsStateWithLifecycle()
                    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
                    val subtitleStyle by viewModel.subtitleStyle.collectAsStateWithLifecycle()
                    val selectedLut by viewModel.selectedLut.collectAsStateWithLifecycle()
                    val directorState by viewModel.directorState.collectAsStateWithLifecycle()
                    val editPlan by viewModel.editPlan.collectAsStateWithLifecycle()
                    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
                    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
                    val modelCatalog by viewModel.modelCatalog.collectAsStateWithLifecycle()
                    val backendConfig by viewModel.backendConfig.collectAsStateWithLifecycle()
                    val bRollStates by viewModel.bRollStates.collectAsStateWithLifecycle()
                    val copyGenState by viewModel.copyGenState.collectAsStateWithLifecycle()
                    val captionStatus by viewModel.captionStatusMessage.collectAsStateWithLifecycle()
                    val isCaptionBusy by viewModel.isCaptionBusy.collectAsStateWithLifecycle()
                    val backendTestState by viewModel.backendTestState.collectAsStateWithLifecycle()

                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                viewModel = viewModel,
                                selectedVideo = selectedVideo,
                                selectedStyle = selectedStyle,
                                selectedLanguage = selectedLanguage,
                                directorState = directorState,
                                savedProjects = savedProjects,
                                modelCatalog = modelCatalog,
                                onNavigateToStudio = { navController.navigate(StudioRoute) },
                                onNavigateToModels = { navController.navigate(ModelsRoute) }
                            )
                        }

                        composable<StudioRoute> {
                            StudioScreen(
                                viewModel = viewModel,
                                video = selectedVideo,
                                plan = editPlan,
                                selectedStyle = selectedStyle,
                                selectedLanguage = selectedLanguage,
                                subtitleStyle = subtitleStyle,
                                selectedLut = selectedLut,
                                bRollStates = bRollStates,
                                copyGenState = copyGenState,
                                captionStatusMessage = captionStatus,
                                isCaptionBusy = isCaptionBusy,
                                backendConfig = backendConfig,
                                onBack = { navController.popBackStack() },
                                onNavigateToExport = { navController.navigate(ExportRoute) }
                            )
                        }

                        composable<ExportRoute> {
                            ExportScreen(
                                viewModel = viewModel,
                                video = selectedVideo,
                                plan = editPlan,
                                selectedStyle = selectedStyle,
                                selectedLut = selectedLut,
                                exportState = exportState,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<ModelsRoute> {
                            ModelsScreen(
                                viewModel = viewModel,
                                modelCatalog = modelCatalog,
                                backendConfig = backendConfig,
                                backendTestState = backendTestState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
