// File: app/src/main/java/com/recbolt/screenrecorder/ui/recordings/RecordingsViewModel.kt
package com.recbolt.screenrecorder.ui.recordings

import android.app.Application
import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.recbolt.screenrecorder.data.model.VideoFile
import com.recbolt.screenrecorder.data.repository.VideoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RecordingsViewModel(application: Application) : AndroidViewModel(application) {

    private val videoRepository = VideoRepository(application)
    private val contentResolver = application.contentResolver

    private val _videos = MutableStateFlow<List<VideoFile>>(emptyList())
    val videos = _videos.asStateFlow()

    // ADDED: State to hold the intent sender for permission requests (rename/delete)
    private val _pendingIntentSender = MutableStateFlow<IntentSender?>(null)
    val pendingIntentSender = _pendingIntentSender.asStateFlow()

    fun loadVideos() {
        viewModelScope.launch {
            _videos.value = videoRepository.getVideos()
        }
    }

    // ADDED: Play video logic (creates an intent)
    fun getPlayIntent(videoUri: Uri): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(videoUri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    // ADDED: Share video logic (creates an intent)
    fun getShareIntent(videoUri: Uri): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, videoUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    // ADDED: Delete video logic
    fun deleteVideo(videoUri: Uri) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    contentResolver.delete(videoUri, null, null)
                }
                // Refresh list on success
                loadVideos()
            } catch (e: SecurityException) {
                // On Android 10+, we might get a RecoverableSecurityException.
                // We extract the IntentSender to ask the user for permission.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                    _pendingIntentSender.update { e.userAction.actionIntent.intentSender }
                } else {
                    // Handle other security exceptions if needed
                }
            }
        }
    }

    // ADDED: Rename video logic
    fun renameVideo(videoUri: Uri, newName: String) {
        // Ensure the new name has the .mp4 extension
        val finalName = if (newName.endsWith(".mp4")) newName else "$newName.mp4"

        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, finalName)
        }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    contentResolver.update(videoUri, contentValues, null, null)
                }
                // Refresh list on success
                loadVideos()
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                    _pendingIntentSender.update { e.userAction.actionIntent.intentSender }
                } else {
                    // Handle other security exceptions
                }
            }
        }
    }

    // ADDED: Function to clear the pending intent sender after it's been handled
    fun onIntentSenderHandled() {
        _pendingIntentSender.update { null }
    }
}