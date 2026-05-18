package com.recbolt.screenrecorder.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.recbolt.screenrecorder.TileCaptureActivity // IMPORTED FROM CODE 2
import com.recbolt.screenrecorder.util.Constants
import com.recbolt.screenrecorder.util.RecordingState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.N)
class RecordingTileService : TileService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    override fun onClick() {
        super.onClick()

        if (RecordingState.isRecording.value) {
            // This stop logic is fine and remains unchanged.
            val intent = Intent(this, RecordingService::class.java).apply {
                action = Constants.ACTION_STOP_RECORDING
            }
            startService(intent)
        } else {
            // ============================= CHANGE FROM CODE 2 =============================
            // Create an Intent that now targets our new, invisible activity.
            val intent = Intent(this, TileCaptureActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            // ==============================================================================

            val pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            unlockAndRun {
                startActivityAndCollapseSafely(pendingIntent)
            }
        }
    }

    // ============================= CHANGE FROM CODE 2 =============================
    // This API-aware helper function is correct and remains unchanged from Code 2's implementation.
    private fun startActivityAndCollapseSafely(pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(pendingIntent)
        } else {
            try {
                pendingIntent.send()
                sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS))
            } catch (e: PendingIntent.CanceledException) {
                e.printStackTrace()
            }
        }
    }
    // ==============================================================================

    override fun onStartListening() {
        super.onStartListening()
        serviceScope.launch {
            RecordingState.isRecording.collectLatest { isRecording ->
                updateTile(isRecording)
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        serviceJob.cancel()
    }

    private fun updateTile(isRecording: Boolean) {
        val tile = qsTile ?: return

        if (isRecording) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = "Stop Recording"
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "Start Recording"
        }
        tile.updateTile()
    }
}