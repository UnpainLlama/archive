package com.unpainllama.archive

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private object Routes {
    const val NOTES = "notes"
    const val FILES = "files"
    const val GALLERY = "gallery"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val nav = rememberNavController()
                NavHost(
                    navController = nav,
                    startDestination = Routes.NOTES,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                ) {
                    composable(Routes.NOTES) {
                        NotesScreen(onUnlock = {
                            nav.navigate(Routes.FILES) {
                                popUpTo(Routes.NOTES) { inclusive = true }
                            }
                        })
                    }
                    composable(Routes.FILES) {
                        BackHandler { finishAndRemoveTask() }
                        FileManagerScreen(onOpenPhotos = {
                            nav.navigate(Routes.GALLERY) { launchSingleTop = true }
                        })
                    }
                    composable(Routes.GALLERY) { GalleryScreen() }
                }
            }
        }
    }
}
