package com.recbolt.screenrecorder

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState // <-- REVERTED IMPORT
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
// REMOVED: import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.recbolt.screenrecorder.service.RecordingService
import com.recbolt.screenrecorder.ui.recordings.RecordingsScreen
import com.recbolt.screenrecorder.ui.settings.SettingsScreen
import com.recbolt.screenrecorder.ui.theme.RecBoltScreenRecorderTheme
import com.recbolt.screenrecorder.util.Constants
import com.recbolt.screenrecorder.util.RecordingState

class MainActivity : ComponentActivity() {

    private lateinit var mediaProjectionManager: MediaProjectionManager

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val serviceIntent = Intent(this, RecordingService::class.java).apply {
                action = Constants.ACTION_START_RECORDING
                putExtra(Constants.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(Constants.EXTRA_RESULT_DATA, result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mediaProjectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager



        setContent {
            RecBoltScreenRecorderTheme {
                AppNavigation(
                    startRecording = {
                        mediaProjectionLauncher.launch(mediaProjectionManager.createScreenCaptureIntent())
                    },
                    stopRecording = { stopRecordingService() }
                )
            }
        }
    }

    private fun stopRecordingService() {
        val serviceIntent = Intent(this, RecordingService::class.java).apply {
            action = Constants.ACTION_STOP_RECORDING
        }
        startService(serviceIntent)
    }
}

@Composable
fun AppNavigation(startRecording: () -> Unit, stopRecording: () -> Unit) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                navController = navController,
                startRecording = startRecording,
                stopRecording = stopRecording
            )
        }
        composable("recordings") {
            RecordingsScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    startRecording: () -> Unit,
    stopRecording: () -> Unit
) {
    val context = LocalContext.current

    // ============================= THIS IS THE FIX =============================
    // Reverting to the original, more stable way of collecting state for this specific singleton.
    // This does not require a LifecycleOwner and is safe from this type of crash.
    val isRecording by RecordingState.isRecording.collectAsState()
    // =========================================================================

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.all { it }) {
            startRecording()
        } else {
            Toast.makeText(context, "Permissions not granted.", Toast.LENGTH_SHORT).show()
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            navController.navigate("recordings")
        } else {
            Toast.makeText(context, "Storage permission is required to view recordings.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RecBolt Screen Recorder") },
                actions = {
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_VIDEO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }

                if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                    navController.navigate("recordings")
                } else {
                    storagePermissionLauncher.launch(permission)
                }
            }) {
                Icon(Icons.Default.VideoLibrary, contentDescription = "View Recordings")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = {
                    if (isRecording) {
                        stopRecording()
                    } else {
                        val permissionsToRequest = mutableListOf(Manifest.permission.RECORD_AUDIO)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                        }

                        val allPermissionsGranted = permissionsToRequest.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }

                        if (allPermissionsGranted) {
                            startRecording()
                        } else {
                            recordPermissionLauncher.launch(permissionsToRequest.toTypedArray())
                        }
                    }
                },
                modifier = Modifier
                    .width(200.dp)
                    .height(60.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = if (isRecording) "Stop Recording" else "Start Recording",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}