package com.example.musicapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.musicapp.ui.theme.OfflineMusicAppTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.navigation.compose.composable

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OfflineMusicAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = androidx.navigation.compose.rememberNavController()
                    // Scope ViewModel to the NavGraph or Activity to share it
                    val viewModel: com.example.musicapp.ui.viewmodel.MusicViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                    
                    androidx.navigation.compose.NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {
                            com.example.musicapp.ui.screens.HomeScreen(
                                viewModel = viewModel,
                                onSongClick = {
                                    navController.navigate("player")
                                },
                                onDownloadClick = {
                                    navController.navigate("download")
                                },
                                onPlaylistClick = { playlistId ->
                                    navController.navigate("playlist_detail/$playlistId")
                                },
                                onDiscoverClick = {
                                    navController.navigate("discover")
                                },
                                onSettingsClick = {
                                    navController.navigate("settings")
                                }
                            )
                        }
                        composable("player") {
                            com.example.musicapp.ui.screens.PlayerScreen(
                                viewModel = viewModel,
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("download") {
                            com.example.musicapp.ui.screens.DownloadScreen(
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("discover") {
                            com.example.musicapp.ui.screens.DiscoverScreen(
                                viewModel = viewModel,
                                onBackClick = {
                                    navController.popBackStack()
                                },
                                onPlaylistClick = { playlistId ->
                                    navController.navigate("playlist_detail/$playlistId")
                                }
                            )
                        }
                        composable(
                            route = "playlist_detail/{playlistId}",
                            arguments = listOf(androidx.navigation.navArgument("playlistId") {
                                type = androidx.navigation.NavType.StringType
                            })
                        ) {
                            val playlistId = it.arguments?.getString("playlistId")?.toLongOrNull() ?: 0L
                            com.example.musicapp.ui.screens.PlaylistDetailScreen(
                                musicViewModel = viewModel,
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("settings") {
                            com.example.musicapp.ui.screens.SettingsScreen(
                                onBackClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
