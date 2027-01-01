package com.nexra.gallery.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nexra.gallery.data.VideoEntity
import com.nexra.gallery.repo.VideoRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(repo: VideoRepository, onOpen: (VideoEntity) -> Unit) {
    val videos by repo.getAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var pendingDeviceDelete by remember { mutableStateOf<VideoEntity?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            val v = repo.importFromUri(uri)
            snack.showSnackbar(
                if (v != null) "Diimpor: ${v.displayName}" else "Gagal impor"
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Nexra Gallery") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                picker.launch(arrayOf("video/*"))
            }) { Icon(Icons.Default.Add, contentDescription = "Impor video") }
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { padding ->
        if (videos.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada video. Tekan + untuk impor.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = padding,
                modifier = Modifier.fillMaxSize()
            ) {
                items(videos, key = { it.id }) { video ->
                    VideoCard(
                        video = video,
                        fileProvider = { repo.fileFor(video) },
                        onClick = { onOpen(video) },
                        onDeleteFromApp = {
                            scope.launch {
                                repo.deleteFromApp(video)
                                snack.showSnackbar("Dihapus dari aplikasi")
                            }
                        },
                        onDeleteFromDevice = { pendingDeviceDelete = video }
                    )
                }
            }
        }

        pendingDeviceDelete?.let { video ->
            AlertDialog(
                onDismissRequest = { pendingDeviceDelete = null },
                title = { Text("Hapus dari perangkat?") },
                text = { Text("Video akan dihapus dari galeri perangkat, tapi salinan di aplikasi ini TETAP ADA dan bisa dibuka offline.") },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            val ok = repo.deleteFromDevice(video)
                            snack.showSnackbar(
                                if (ok) "Dihapus dari perangkat (salinan aplikasi aman)"
                                else "Gagal hapus dari perangkat"
                            )
                            pendingDeviceDelete = null
                        }
                    }) { Text("Hapus") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeviceDelete = null }) { Text("Batal") }
                }
            )
        }
    }
}

@Composable
fun VideoCard(
    video: VideoEntity,
    fileProvider: () -> java.io.File,
    onClick: () -> Unit,
    onDeleteFromApp: () -> Unit,
    onDeleteFromDevice: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Box(Modifier.padding(4.dp)) {
        Column(Modifier.clickable(onClick = onClick)) {
            AsyncImage(
                model = fileProvider(),
                contentDescription = video.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .height(180.dp)
            )
            Text(
                video.displayName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
            )
        }
        Box(Modifier.align(Alignment.TopEnd)) {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Default.Delete, contentDescription = null)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Hapus dari aplikasi") },
                    onClick = { menu = false; onDeleteFromApp() }
                )
                DropdownMenuItem(
                    text = { Text("Hapus dari perangkat") },
                    leadingIcon = { Icon(Icons.Default.PhoneAndroid, null) },
                    onClick = { menu = false; onDeleteFromDevice() }
                )
            }
        }
    }
}