package com.recbolt.screenrecorder

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.recbolt.screenrecorder.service.RecordingService
import com.recbolt.screenrecorder.util.Constants

/**
 * A completely invisible activity that acts as a trampoline to request
 * MediaProjection permission and start the service. It has no UI and
 * destroys itself as soon as its job is done.
 */
class TileCaptureActivity : ComponentActivity() {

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
        // CRUCIAL: No matter the outcome, finish this invisible activity immediately.
        finishAndRemoveTask()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // There is no setContent {} call. This activity has no layout.

        val mediaProjectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mediaProjectionManager.createScreenCaptureIntent())
    }
}