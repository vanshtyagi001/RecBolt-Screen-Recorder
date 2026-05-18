package com.recbolt.screenrecorder.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object RecordingState {
    private val _isRecording = MutableStateFlow(false)
    val isRecording = _isRecording.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused = _isPaused.asStateFlow()

    // ADDED: State to hold the elapsed recording time in milliseconds.
    private val _recordingTimeMillis = MutableStateFlow(0L)
    val recordingTimeMillis = _recordingTimeMillis.asStateFlow()

    fun onStart() {
        _isRecording.value = true
        _isPaused.value = false
        _recordingTimeMillis.value = 0L // Reset timer on start
    }

    fun onStop() {
        _isRecording.value = false
        _isPaused.value = false
        // Timer will be stopped by the service. Resetting here is also safe.
        _recordingTimeMillis.value = 0L
    }

    fun onPause() {
        _isPaused.value = true
    }

    fun onResume() {
        _isPaused.value = false
    }

    // ADDED: A way for the service to update the timer.
    fun updateTime(time: Long) {
        _recordingTimeMillis.value = time
    }
}