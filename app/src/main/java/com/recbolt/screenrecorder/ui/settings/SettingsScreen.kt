package com.recbolt.screenrecorder.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.WindowMetricsCalculator
import com.recbolt.screenrecorder.MainActivity
import com.recbolt.screenrecorder.R
import com.recbolt.screenrecorder.data.model.SettingsData
import com.recbolt.screenrecorder.data.repository.SettingsRepository
import com.recbolt.screenrecorder.util.Constants
import com.recbolt.screenrecorder.util.RecordingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecordingService : LifecycleService() {

    private lateinit var mediaProjectionManager: MediaProjectionManager
    private var mediaProjection: MediaProjection? = null
    private lateinit var notificationManager: NotificationManager
    private var screenDensity: Int = 0
    private var displayWidth: Int = 0
    private var displayHeight: Int = 0
    private var videoUri: Uri? = null
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var currentSettings: SettingsData
    private lateinit var floatingBubbleManager: FloatingBubbleManager

    private var timerJob: Job? = null
    private var recordingEngine: RecordingEngine? = null
    private var legacyMediaRecorder: MediaRecorder? = null

    override fun onCreate() {
        super.onCreate()
        mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        settingsRepository = SettingsRepository(this)
        floatingBubbleManager = FloatingBubbleManager(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            Constants.ACTION_START_RECORDING -> {
                val resultCode = intent.getIntExtra(Constants.EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Constants.EXTRA_RESULT_DATA, Intent::class.java)
                } else { @Suppress("DEPRECATION") intent.getParcelableExtra(Constants.EXTRA_RESULT_DATA) }

                if (resultCode == Activity.RESULT_OK && data != null) {
                    lifecycleScope.launch {
                        currentSettings = settingsRepository.settingsFlow.first()
                        startForeground(Constants.NOTIFICATION_ID, createNotification())
                        startRecording(resultCode, data)
                    }
                }
            }
            Constants.ACTION_STOP_RECORDING -> stopRecording()
            Constants.ACTION_PAUSE_RECORDING -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) pauseRecording()
            Constants.ACTION_RESUME_RECORDING -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) resumeRecording()
        }
        return START_STICKY
    }

    private fun startRecording(resultCode: Int, data: Intent) {
        if (RecordingState.isRecording.value) return

        val metrics = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(this)
        val nativeWidth = metrics.bounds.width()
        val nativeHeight = metrics.bounds.height()
        screenDensity = resources.displayMetrics.densityDpi

        val dimensions = getDimensions(currentSettings.resolution, nativeWidth, nativeHeight)
        displayWidth = dimensions.first
        displayHeight = dimensions.second

        mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)
        mediaProjection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { if (RecordingState.isRecording.value) stopRecording() }
        }, null)

        videoUri = createVideoFile()
        if (videoUri == null) { stopRecording(); return }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            recordingEngine = RecordingEngine(
                scope = lifecycleScope,
                contentResolver = contentResolver,
                mediaProjection = mediaProjection!!,
                settings = currentSettings,
                displayWidth = displayWidth,
                displayHeight = displayHeight,
                displayDensity = screenDensity
            )
            try {
                recordingEngine?.prepare(videoUri!!)
                recordingEngine?.start()
            } catch (e: Exception) {
                e.printStackTrace()
                stopRecording()
                return
            }
        } else {
            try {
                setupLegacyMediaRecorder()
            } catch (e: Exception) {
                e.printStackTrace(); stopRecording(); return
            }
        }

        RecordingState.onStart()
        startTimer()

        if (currentSettings.isBubbleEnabled && (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this))) {
            floatingBubbleManager.show()
        }
    }

    private fun stopRecording() {
        if (!RecordingState.isRecording.value) return
        RecordingState.onStop()
        stopTimer()
        floatingBubbleManager.hide()

        recordingEngine?.stop()
        recordingEngine = null

        try { legacyMediaRecorder?.stop(); legacyMediaRecorder?.release() } catch (e: Exception) { e.printStackTrace() }
        legacyMediaRecorder = null

        mediaProjection?.stop(); mediaProjection = null

        videoUri?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                contentResolver.update(it, contentValues, null, null)
            }
        }
        videoUri = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE)
        else @Suppress("DEPRECATION") stopForeground(true)
        stopSelf()
    }

    @RequiresApi(Build.VERSION_CODES.N)
    fun pauseRecording() {
        // Pausing with MediaMuxer is complex. For now, this is a TODO.
    }

    @RequiresApi(Build.VERSION_CODES.N)
    fun resumeRecording() {
        // Resuming with MediaMuxer is complex.
    }

    private fun setupLegacyMediaRecorder() {
        legacyMediaRecorder = MediaRecorder().apply {
            if (currentSettings.audioSource == "Microphone") {
                setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            val pfd = contentResolver.openFileDescriptor(videoUri!!, "w")
                ?: throw IOException("Failed to get file descriptor for legacy recorder.")
            setOutputFile(pfd.fileDescriptor)
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (currentSettings.audioSource == "Microphone") {
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            }
            setVideoEncodingBitRate(currentSettings.bitrate)
            setVideoFrameRate(currentSettings.frameRate)
            setVideoSize(displayWidth, displayHeight)
            prepare()
        }
        val vd = mediaProjection?.createVirtualDisplay("Legacy-VD", displayWidth, displayHeight, screenDensity, 0, legacyMediaRecorder!!.surface, null, null)
        legacyMediaRecorder!!.start()
    }

    private fun startTimer() {
        timerJob?.cancel()
        val startTime = System.currentTimeMillis() - RecordingState.recordingTimeMillis.value
        timerJob = lifecycleScope.launch {
            while (true) {
                val elapsedTime = System.currentTimeMillis() - startTime
                RecordingState.updateTime(elapsedTime)
                delay(1000)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun getDimensions(resolution: String, nativeWidth: Int, nativeHeight: Int): Pair<Int, Int> {
        var (baseWidth, baseHeight) = when (resolution) {
            "1080p" -> 1920 to 1080
            "720p" -> 1280 to 720
            "480p" -> 854 to 480
            else -> nativeWidth to nativeHeight
        }
        when (currentSettings.orientation) {
            "Auto" -> {
                if (nativeHeight > nativeWidth) { if (baseWidth > baseHeight) { val temp = baseWidth; baseWidth = baseHeight; baseHeight = temp } }
                else { if (baseHeight > baseWidth) { val temp = baseWidth; baseWidth = baseHeight; baseHeight = temp } }
            }
            "Portrait" -> { if (baseWidth > baseHeight) { val temp = baseWidth; baseWidth = baseHeight; baseHeight = temp } }
            "Landscape" -> { if (baseHeight > baseWidth) { val temp = baseWidth; baseWidth = baseHeight; baseHeight = temp } }
        }
        return (baseWidth / 2 * 2) to (baseHeight / 2 * 2)
    }

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) createNotificationChannel()
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopIntent = Intent(this, RecordingService::class.java).apply { action = Constants.ACTION_STOP_RECORDING }
        val stopPendingIntent = PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID).setContentTitle("RecBolt is Recording").setSmallIcon(R.drawable.ic_launcher_foreground).setContentIntent(pendingIntent).setOngoing(true)
        if (RecordingState.isPaused.value) {
            builder.setContentText("Recording is paused.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val resumeIntent = Intent(this, RecordingService::class.java).apply { action = Constants.ACTION_RESUME_RECORDING }
                val resumePendingIntent = PendingIntent.getService(this, 1, resumeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                builder.addAction(R.drawable.ic_launcher_foreground, "RESUME", resumePendingIntent)
            }
        } else {
            builder.setContentText("Your screen is being recorded.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val pauseIntent = Intent(this, RecordingService::class.java).apply { action = Constants.ACTION_PAUSE_RECORDING }
                val pausePendingIntent = PendingIntent.getService(this, 2, pauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                builder.addAction(R.drawable.ic_launcher_foreground, "PAUSE", pausePendingIntent)
            }
        }
        builder.addAction(R.drawable.ic_launcher_foreground, "STOP", stopPendingIntent)
        return builder.build()
    }

    private fun updateNotification() {
        val notification = createNotification()
        notificationManager.notify(Constants.NOTIFICATION_ID, notification)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel() {
        val channel = NotificationChannel(Constants.NOTIFICATION_CHANNEL_ID, Constants.NOTIFICATION_CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun createVideoFile(): Uri? {
        val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
        val fileName = "Record_$timestamp.mp4"
        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/RecBolt")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        return contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRecording()
    }

    override fun onBind(intent: Intent): IBinder? = null
}