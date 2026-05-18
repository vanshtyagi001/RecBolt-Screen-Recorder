package com.recbolt.screenrecorder.service

import android.content.ContentResolver
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.projection.MediaProjection
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.Surface // <-- IMPORT FOR inputSurface
import androidx.annotation.RequiresApi
import com.recbolt.screenrecorder.data.model.SettingsData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.FileDescriptor

@RequiresApi(Build.VERSION_CODES.Q)
class RecordingEngine(
    private val scope: CoroutineScope,
    private val contentResolver: ContentResolver,
    private val mediaProjection: MediaProjection,
    private val settings: SettingsData,
    private val displayWidth: Int,
    private val displayHeight: Int,
    private val displayDensity: Int
) {
    private var muxer: MediaMuxer? = null
    private var videoEncoder: MediaCodec? = null
    private var audioEncoder: MediaCodec? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var audioRecord: AudioRecord? = null
    private var inputSurface: Surface? = null

    @Volatile
    private var isRunning = false
    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    private var muxerStarted = false

    private val videoBufferInfo = MediaCodec.BufferInfo()
    private val audioBufferInfo = MediaCodec.BufferInfo()
    private val audioRecordBuffer = ByteArray(1024 * 2)

    fun prepare(outputUri: Uri) {
        val pfd = contentResolver.openFileDescriptor(outputUri, "w")
            ?: throw IllegalStateException("Failed to get FileDescriptor for output URI.")

        muxer = MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        setupVideoEncoder()

        if (settings.audioSource != "Muted") {
            setupAudioEncoder()
        }
    }

    fun start() {
        if (!isRunning) {
            isRunning = true
            videoEncoder?.start()
            audioEncoder?.start()
            audioRecord?.startRecording()

            scope.launch(Dispatchers.IO) { drainVideoEncoder() }
            if (audioEncoder != null && audioRecord != null) {
                scope.launch(Dispatchers.IO) { drainAudioEncoder() }
                scope.launch(Dispatchers.IO) { feedAudioEncoder() }
            }
        }
    }

    fun stop() {
        if (isRunning) {
            isRunning = false
            try { audioRecord?.stop() } catch (e: Exception) { Log.e("RecordingEngine", "AudioRecord stop failed", e) }
            try { videoEncoder?.stop() } catch (e: Exception) { Log.e("RecordingEngine", "VideoEncoder stop failed", e) }
            try { audioEncoder?.stop() } catch (e: Exception) { Log.e("RecordingEngine", "AudioEncoder stop failed", e) }
            try {
                if(muxerStarted) muxer?.stop()
            } catch (e: Exception) { Log.e("RecordingEngine", "Muxer stop failed", e) }

            audioRecord?.release(); audioRecord = null
            videoEncoder?.release(); videoEncoder = null
            audioEncoder?.release(); audioEncoder = null
            muxer?.release(); muxer = null
            virtualDisplay?.release(); virtualDisplay = null
            inputSurface?.release(); inputSurface = null
        }
    }

    private fun setupVideoEncoder() {
        val format = MediaFormat.createVideoFormat(getMimeType(settings.videoCodec), displayWidth, displayHeight).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, settings.bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, settings.frameRate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        videoEncoder = MediaCodec.createEncoderByType(getMimeType(settings.videoCodec))
        videoEncoder?.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        inputSurface = videoEncoder?.createInputSurface()
        virtualDisplay = mediaProjection.createVirtualDisplay(
            "RecBolt-VD", displayWidth, displayHeight, displayDensity,
            0, inputSurface, null, null
        )
    }

    private fun getMimeType(codecName: String): String {
        return if (codecName == "H.265 (HEVC)" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            MediaFormat.MIMETYPE_VIDEO_HEVC
        } else {
            MediaFormat.MIMETYPE_VIDEO_AVC
        }
    }

    private fun setupAudioEncoder() {
        val sampleRate = 44100
        val channelCount = 1
        val audioBitrate = 128 * 1024

        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, audioBitrate)
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        }

        audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        audioEncoder?.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)

        setupAudioRecord(settings.audioSource, sampleRate, channelCount)
    }

    private fun setupAudioRecord(source: String, sampleRate: Int, channelCount: Int) {
        val channelConfig = if (channelCount == 1) AudioFormat.CHANNEL_IN_MONO else AudioFormat.CHANNEL_IN_STEREO
        val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, AudioFormat.ENCODING_PCM_16BIT)

        audioRecord = when (source) {
            "Microphone" -> {
                AudioRecord.Builder()
                    .setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelConfig)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .build()
            }
            "Internal Audio" -> {
                val config = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                    .build()

                AudioRecord.Builder()
                    .setAudioPlaybackCaptureConfig(config)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelConfig)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .build()
            }
            else -> null
        }
    }

    private fun drainVideoEncoder() {
        while (isRunning) {
            val index = videoEncoder?.dequeueOutputBuffer(videoBufferInfo, 10000) ?: -1
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                videoTrackIndex = muxer?.addTrack(videoEncoder!!.outputFormat) ?: -1
                startMuxerIfReady()
            } else if (index >= 0) {
                val encodedData = videoEncoder?.getOutputBuffer(index)
                if (encodedData != null && videoBufferInfo.size > 0 && muxerStarted) {
                    encodedData.position(videoBufferInfo.offset)
                    encodedData.limit(videoBufferInfo.offset + videoBufferInfo.size)
                    muxer?.writeSampleData(videoTrackIndex, encodedData, videoBufferInfo)
                }
                videoEncoder?.releaseOutputBuffer(index, false)
            }
        }
    }

    private fun drainAudioEncoder() {
        while (isRunning) {
            val index = audioEncoder?.dequeueOutputBuffer(audioBufferInfo, 10000) ?: -1
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                audioTrackIndex = muxer?.addTrack(audioEncoder!!.outputFormat) ?: -1
                startMuxerIfReady()
            } else if (index >= 0) {
                val encodedData = audioEncoder?.getOutputBuffer(index)
                if (encodedData != null && audioBufferInfo.size > 0 && muxerStarted) {
                    encodedData.position(audioBufferInfo.offset)
                    encodedData.limit(audioBufferInfo.offset + audioBufferInfo.size)
                    muxer?.writeSampleData(audioTrackIndex, encodedData, audioBufferInfo)
                }
                audioEncoder?.releaseOutputBuffer(index, false)
            }
        }
    }

    private fun feedAudioEncoder() {
        while (isRunning) {
            val bytesRead = audioRecord?.read(audioRecordBuffer, 0, audioRecordBuffer.size) ?: -1
            if (bytesRead > 0) {
                val index = audioEncoder?.dequeueInputBuffer(10000) ?: -1
                if (index >= 0) {
                    val inputBuffer = audioEncoder?.getInputBuffer(index)
                    inputBuffer?.clear()
                    inputBuffer?.put(audioRecordBuffer, 0, bytesRead)
                    val pts = System.nanoTime() / 1000
                    audioEncoder?.queueInputBuffer(index, 0, bytesRead, pts, 0)
                }
            }
        }
    }

    @Synchronized
    private fun startMuxerIfReady() {
        val audioReady = settings.audioSource == "Muted" || audioTrackIndex != -1
        val videoReady = videoTrackIndex != -1

        if (audioReady && videoReady && !muxerStarted) {
            muxer?.start()
            muxerStarted = true
        }
    }
}