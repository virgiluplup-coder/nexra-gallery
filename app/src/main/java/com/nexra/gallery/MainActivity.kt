package com.nexra.gallery

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nexra.gallery.repo.VideoRepository
import com.nexra.gallery.ui.GalleryScreen
import com.nexra.gallery.ui.VideoPlayerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = VideoRepository(applicationContext)

        val permLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_VIDEO
        else
            Manifest.permission.READ_EXTERNAL_STORAGE
        permLauncher.launch(permission)

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "gallery") {
                        composable("gallery") {
                            GalleryScreen(repo) { video ->
                                nav.navigate("player/${video.id}")
                            }
                        }
                        composable("player/{id}") { back ->
                            val id = back.arguments?.getString("id")?.toLongOrNull()
                            VideoPlayerScreen(repo, id) { nav.popBackStack() }
                        }
                    }
                }
            }
        }
    }
}