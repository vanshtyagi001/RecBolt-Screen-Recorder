package com.recbolt.screenrecorder.ui.settings

import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recbolt.screenrecorder.data.model.SettingsData
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModelFactory(LocalContext.current.applicationContext as Application))
) {
    val settings by settingsViewModel.settings.collectAsState(initial = SettingsData())
    val isHevcSupported by settingsViewModel.isHevcSupported.collectAsState()
    val supportedFrameRates by settingsViewModel.supportedFrameRates.collectAsState()
    val showHighFpsWarning by settingsViewModel.showHighFpsWarning.collectAsState()
    val context = LocalContext.current

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (Settings.canDrawOverlays(context)) {
                settingsViewModel.updateBubbleEnabled(true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { paddingValues ->
        LazyColumn(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            item {
                SettingsGroup(title = "Controls") {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        SwitchSetting(
                            title = "Floating Control Bubble",
                            subtitle = "Show a bubble to control recording",
                            checked = settings.isBubbleEnabled,
                            onCheckedChange = { isEnabled ->
                                if (isEnabled) {
                                    if (!Settings.canDrawOverlays(context)) {
                                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())
                                        overlayPermissionLauncher.launch(intent)
                                    } else {
                                        settingsViewModel.updateBubbleEnabled(true)
                                    }
                                } else {
                                    settingsViewModel.updateBubbleEnabled(false)
                                }
                            }
                        )
                        if (settings.isBubbleEnabled) {
                            DropdownSetting(
                                title = "Bubble Style",
                                currentValue = settings.bubbleStyle,
                                options = listOf("Classic", "Enhanced"),
                                onValueChange = { settingsViewModel.updateBubbleStyle(it) }
                            )
                            SliderSetting(
                                title = "Background Opacity",
                                value = settings.bubbleBackgroundOpacity,
                                onValueChange = { settingsViewModel.updateBubbleBackgroundOpacity(it) }
                            )
                            SliderSetting(
                                title = "Overall Opacity",
                                value = settings.bubbleOverallOpacity,
                                onValueChange = { settingsViewModel.updateBubbleOverallOpacity(it) }
                            )
                        }
                    }
                }
            }
            item {
                SettingsGroup(title = "Video Settings") {
                    DropdownSetting(
                        title = "Video Codec",
                        currentValue = settings.videoCodec,
                        options = remember(isHevcSupported) {
                            mutableListOf("H.264 (Default)").apply {
                                if (isHevcSupported) {
                                    add("H.265 (HEVC)")
                                }
                            }
                        },
                        onValueChange = { settingsViewModel.updateVideoCodec(it) }
                    )
                    DropdownSetting(
                        title = "Resolution",
                        currentValue = settings.resolution.let { if (it == "native") "Device Native" else it },
                        options = listOf("Device Native", "1080p", "720p", "480p"),
                        onValueChange = { selectedValue ->
                            val valueToStore = if (selectedValue == "Device Native") "native" else selectedValue
                            settingsViewModel.updateResolution(valueToStore)
                        }
                    )
                    DropdownSetting(
                        title = "Orientation",
                        currentValue = settings.orientation,
                        options = listOf("Auto", "Portrait", "Landscape"),
                        onValueChange = { settingsViewModel.updateOrientation(it) }
                    )
                    DropdownSetting(
                        title = "Frame Rate (FPS)",
                        currentValue = "${settings.frameRate} fps",
                        options = remember(supportedFrameRates) {
                            supportedFrameRates.map { "$it fps" }
                        },
                        onValueChange = { fpsString ->
                            val fps = fpsString.removeSuffix(" fps").toInt()
                            settingsViewModel.updateFrameRate(fps)
                        },
                        subtitle = if (showHighFpsWarning && settings.frameRate > 60) {
                            "High frame rates depend on device performance and may not always be achieved."
                        } else {
                            null
                        }
                    )
                    DropdownSetting(
                        title = "Bitrate",
                        currentValue = "${settings.bitrate / 1_000_000} Mbps",
                        options = listOf(
                            "24 Mbps (Ultra)",
                            "16 Mbps (Very High)",
                            "12 Mbps (Very High)",
                            "10 Mbps (High)",
                            "8 Mbps (High)",
                            "5 Mbps (Medium)",
                            "2 Mbps (Low)"
                        ),
                        onValueChange = { bitrateString ->
                            val bitrate = bitrateString.split(" ")[0].toInt() * 1_000_000
                            settingsViewModel.updateBitrate(bitrate)
                        }
                    )
                }
            }
            item {
                SettingsGroup(title = "Audio Settings") {
                    DropdownSetting(
                        title = "Audio Source",
                        currentValue = settings.audioSource,
                        options = remember {
                            mutableListOf("Muted", "Microphone").apply {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    add("Internal Audio")
                                }
                            }
                        },
                        onValueChange = { settingsViewModel.updateAudioSource(it) },
                        subtitle = if (settings.audioSource == "Internal Audio") {
                            "Captures audio played by other apps. May not work for all apps."
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        content()
    }
}

@Composable
fun DropdownSetting(
    title: String,
    currentValue: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    subtitle: String? = null
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(currentValue, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SwitchSetting(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
fun SliderSetting(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.2f..1.0f,
            steps = 7
        )
    }
}