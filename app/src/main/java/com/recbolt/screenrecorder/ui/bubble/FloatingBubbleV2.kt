package com.recbolt.screenrecorder.ui.bubble

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recbolt.screenrecorder.data.model.SettingsData
import com.recbolt.screenrecorder.data.repository.SettingsRepository
import com.recbolt.screenrecorder.util.RecordingState
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@Composable
fun FloatingBubbleV2(
    onDrag: (Offset) -> Unit,
    onAction: (BubbleAction) -> Unit
) {
    val isPaused by RecordingState.isPaused.collectAsState()
    val recordingTimeMillis by RecordingState.recordingTimeMillis.collectAsState()

    val context = LocalContext.current
    val settingsRepository = remember { SettingsRepository(context) }
    val settings by settingsRepository.settingsFlow.collectAsState(initial = SettingsData())

    var isExpanded by remember { mutableStateOf(false) }
    var interactionCounter by remember { mutableStateOf(0) }

    LaunchedEffect(isExpanded, interactionCounter) {
        if (isExpanded) {
            delay(4000)
            isExpanded = false
        }
    }

    fun onUserInteraction() {
        interactionCounter++
    }

    val formattedTime = remember(recordingTimeMillis) {
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(recordingTimeMillis)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        String.format("%02d:%02d", minutes, seconds)
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                alpha = settings.bubbleOverallOpacity
            }
            .shadow(elevation = 8.dp, shape = CircleShape)
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = settings.bubbleBackgroundOpacity),
                shape = CircleShape
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            .pointerInput(Unit) {
                detectDragGestures { _, dragAmount ->
                    onUserInteraction()
                    onDrag(dragAmount)
                }
            }
            .clickable {
                isExpanded = !isExpanded
                onUserInteraction()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.RadioButtonChecked,
                contentDescription = "Recording Indicator",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )

            if (isExpanded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    Text(text = formattedTime, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))

                    if (isPaused) {
                        IconButton(onClick = { onAction(BubbleAction.RESUME); onUserInteraction() }) {
                            Icon(Icons.Default.PlayArrow, "Resume", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    } else {
                        IconButton(onClick = { onAction(BubbleAction.PAUSE); onUserInteraction() }) {
                            Icon(Icons.Default.Pause, "Pause", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    IconButton(onClick = { onAction(BubbleAction.STOP); onUserInteraction() }) {
                        Icon(Icons.Default.Stop, "Stop", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}