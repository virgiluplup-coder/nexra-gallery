package com.nexra.gallery.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import com.nexra.gallery.repo.VideoRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayerScreen(repo: VideoRepository, id: Long?, onBack: () -> Unit) {
    val context = LocalContext.current
    val videos by repo.getAll().collectAsState(initial = emptyList())
    val video = videos.firstOrNull { it.id == id }

    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    LaunchedEffect(video?.id) {
        if (video != null) {
            player.setMediaItem(MediaItem.fromUri(repo.fileFor(video).toURI().toString()))
            player.prepare()
            player.playWhenReady = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(video?.displayName ?: "Video") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
            if (video == null) {
                Text("Video tidak ditemukan")
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}