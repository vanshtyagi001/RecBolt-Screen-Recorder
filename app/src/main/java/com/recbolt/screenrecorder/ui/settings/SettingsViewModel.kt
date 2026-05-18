package com.recbolt.screenrecorder.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recbolt.screenrecorder.data.model.SettingsData
import com.recbolt.screenrecorder.data.repository.SettingsRepository
import com.recbolt.screenrecorder.util.CodecUtils
import com.recbolt.screenrecorder.util.DisplayUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)

    val settings: StateFlow<SettingsData> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsData()
    )

    // State to inform the UI if HEVC is supported on this device.
    private val _isHevcSupported = MutableStateFlow(false)
    val isHevcSupported = _isHevcSupported.asStateFlow()

    // State to hold the dynamic list of supported frame rates.
    private val _supportedFrameRates = MutableStateFlow<List<Int>>(emptyList())
    val supportedFrameRates = _supportedFrameRates.asStateFlow()

    // State to determine if we should show a high FPS warning.
    private val _showHighFpsWarning = MutableStateFlow(false)
    val showHighFpsWarning = _showHighFpsWarning.asStateFlow()

    init {
        // Check for HEVC support once when the ViewModel is created.
        _isHevcSupported.value = CodecUtils.isHevcSupported()

        // Get the supported frame rates once when the ViewModel is created.
        val supportedRates = DisplayUtils.getSupportedFrameRates(application)
        _supportedFrameRates.value = supportedRates

        // Check if any supported rate is higher than 60.
        // The warning will be shown if 90 or 120 FPS options are present.
        _showHighFpsWarning.value = supportedRates.any { it > 60 }
    }

    fun updateResolution(resolution: String) {
        viewModelScope.launch { settingsRepository.updateResolution(resolution) }
    }

    fun updateFrameRate(frameRate: Int) {
        viewModelScope.launch { settingsRepository.updateFrameRate(frameRate) }
    }

    fun updateBitrate(bitrate: Int) {
        viewModelScope.launch { settingsRepository.updateBitrate(bitrate) }
    }

    fun updateAudioSource(source: String) {
        viewModelScope.launch { settingsRepository.updateAudioSource(source) }
    }

    fun updateBubbleEnabled(isEnabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateBubbleEnabled(isEnabled) }
    }

    fun updateOrientation(orientation: String) {
        viewModelScope.launch { settingsRepository.updateOrientation(orientation) }
    }

    fun updateVideoCodec(codec: String) {
        viewModelScope.launch { settingsRepository.updateVideoCodec(codec) }
    }

    fun updateBubbleStyle(style: String) {
        viewModelScope.launch { settingsRepository.updateBubbleStyle(style) }
    }
    fun updateBubbleBackgroundOpacity(opacity: Float) {
        viewModelScope.launch { settingsRepository.updateBubbleBackgroundOpacity(opacity) }
    }

    // ADDED
    fun updateBubbleOverallOpacity(opacity: Float) {
        viewModelScope.launch { settingsRepository.updateBubbleOverallOpacity(opacity) }
    }
}

// The factory remains unchanged but is included for completeness.
class SettingsViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}