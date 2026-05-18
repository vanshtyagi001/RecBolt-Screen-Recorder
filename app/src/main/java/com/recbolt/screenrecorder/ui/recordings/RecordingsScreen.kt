package com.recbolt.screenrecorder.ui.recordings

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import com.recbolt.screenrecorder.data.model.VideoFile
import java.util.concurrent.TimeUnit

class RecordingsViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RecordingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RecordingsViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingsScreen(
    onNavigateBack: () -> Unit,
    recordingsViewModel: RecordingsViewModel = viewModel(factory = RecordingsViewModelFactory(LocalContext.current.applicationContext as Application))
) {
    // ============================= THIS IS THE FIX (PART 1) =============================
    // Use the safer collectAsState and provide an initial value.
    val videos by recordingsViewModel.videos.collectAsState(initial = emptyList())
    // ====================================================================================

    // ============================= THIS IS THE FIX (PART 2) =============================
    // Use the safer collectAsState and provide an initial value.
    val pendingIntentSender by recordingsViewModel.pendingIntentSender.collectAsState(initial = null)
    // ====================================================================================

    val context = LocalContext.current

    val videoImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .build()
    }

    var showDialogFor by remember { mutableStateOf<VideoFile?>(null) }
    var dialogType by remember { mutableStateOf<DialogType?>(null) }

    val activityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ -> /* No action needed on result */ }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            recordingsViewModel.loadVideos()
        }
    }

    LaunchedEffect(pendingIntentSender) {
        pendingIntentSender?.let { sender ->
            intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
            recordingsViewModel.onIntentSenderHandled()
        }
    }

    LaunchedEffect(Unit) {
        recordingsViewModel.loadVideos()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Recordings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (videos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("No recordings yet.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(paddingValues),
                contentPadding = PaddingValues(8.dp)
            ) {
                items(videos) { video ->
                    VideoListItem(
                        video = video,
                        imageLoader = videoImageLoader,
                        onPlay = { activityLauncher.launch(recordingsViewModel.getPlayIntent(video.uri)) },
                        onShare = { activityLauncher.launch(Intent.createChooser(recordingsViewModel.getShareIntent(video.uri), "Share Video")) },
                        onRename = {
                            showDialogFor = video
                            dialogType = DialogType.RENAME
                        },
                        onDelete = {
                            showDialogFor = video
                            dialogType = DialogType.DELETE
                        }
                    )
                }
            }
        }
    }

    if (showDialogFor != null && dialogType != null) {
        when (dialogType) {
            DialogType.RENAME -> ActionDialog(
                title = "Rename Video",
                confirmButtonText = "Rename",
                showTextField = true,
                initialTextFieldValue = showDialogFor!!.name.removeSuffix(".mp4"),
                onConfirm = { newName ->
                    if (!newName.isNullOrBlank()) {
                        recordingsViewModel.renameVideo(showDialogFor!!.uri, newName)
                    }
                    showDialogFor = null
                    dialogType = null
                },
                onDismiss = {
                    showDialogFor = null
                    dialogType = null
                }
            )
            DialogType.DELETE -> ActionDialog(
                title = "Delete Video?",
                confirmButtonText = "Delete",
                onConfirm = {
                    recordingsViewModel.deleteVideo(showDialogFor!!.uri)
                    showDialogFor = null
                    dialogType = null
                },
                onDismiss = {
                    showDialogFor = null
                    dialogType = null
                }
            )
            null -> {}
        }
    }
}


@Composable
fun VideoListItem(
    video: VideoFile,
    imageLoader: ImageLoader,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
            .clickable(onClick = onPlay),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(width = 120.dp, height = 70.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = video.uri,
                    imageLoader = imageLoader,
                    contentDescription = "Video Thumbnail",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(video.name, maxLines = 2, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${formatDuration(video.duration)} - ${formatSize(video.size)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(text = { Text("Share") }, onClick = { onShare(); showMenu = false })
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { onRename(); showMenu = false })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { onDelete(); showMenu = false })
                }
            }
        }
    }
}

enum class DialogType { RENAME, DELETE }

private fun formatDuration(millis: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
    return String.format("%02d:%02d", minutes, seconds)
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format("%.2f KB", bytes / 1024.0)
        else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }
}