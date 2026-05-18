package com.recbolt.screenrecorder.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.recbolt.screenrecorder.data.model.SettingsData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val dataStore = context.dataStore

    private object PreferencesKeys {
        val RESOLUTION = stringPreferencesKey("resolution")
        val FRAME_RATE = intPreferencesKey("frame_rate")
        val BITRATE = intPreferencesKey("bitrate")
        val BUBBLE_ENABLED = booleanPreferencesKey("bubble_enabled")
        val ORIENTATION = stringPreferencesKey("orientation")
        val VIDEO_CODEC = stringPreferencesKey("video_codec")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val BUBBLE_BACKGROUND_OPACITY = floatPreferencesKey("bubble_background_opacity")
        val BUBBLE_OVERALL_OPACITY = floatPreferencesKey("bubble_overall_opacity")
        val AUDIO_SOURCE = stringPreferencesKey("audio_source")
    }

    val settingsFlow: Flow<SettingsData> = dataStore.data.map { preferences ->
        SettingsData(
            resolution = preferences[PreferencesKeys.RESOLUTION] ?: "native",
            frameRate = preferences[PreferencesKeys.FRAME_RATE] ?: 30,
            bitrate = preferences[PreferencesKeys.BITRATE] ?: 8_000_000,
            isBubbleEnabled = preferences[PreferencesKeys.BUBBLE_ENABLED] ?: true,
            orientation = preferences[PreferencesKeys.ORIENTATION] ?: "Auto",
            videoCodec = preferences[PreferencesKeys.VIDEO_CODEC] ?: "H.264 (Default)",
            bubbleStyle = preferences[PreferencesKeys.BUBBLE_STYLE] ?: "Enhanced",
            bubbleBackgroundOpacity = preferences[PreferencesKeys.BUBBLE_BACKGROUND_OPACITY] ?: 0.9f,
            bubbleOverallOpacity = preferences[PreferencesKeys.BUBBLE_OVERALL_OPACITY] ?: 1.0f,
            audioSource = preferences[PreferencesKeys.AUDIO_SOURCE] ?: "Microphone"
        )
    }

    suspend fun updateResolution(resolution: String) {
        dataStore.edit { it[PreferencesKeys.RESOLUTION] = resolution }
    }

    suspend fun updateFrameRate(frameRate: Int) {
        dataStore.edit { it[PreferencesKeys.FRAME_RATE] = frameRate }
    }

    suspend fun updateBitrate(bitrate: Int) {
        dataStore.edit { it[PreferencesKeys.BITRATE] = bitrate }
    }

    suspend fun updateBubbleEnabled(isEnabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.BUBBLE_ENABLED] = isEnabled }
    }

    suspend fun updateOrientation(orientation: String) {
        dataStore.edit { it[PreferencesKeys.ORIENTATION] = orientation }
    }

    suspend fun updateVideoCodec(codec: String) {
        dataStore.edit { it[PreferencesKeys.VIDEO_CODEC] = codec }
    }

    suspend fun updateBubbleStyle(style: String) {
        dataStore.edit { it[PreferencesKeys.BUBBLE_STYLE] = style }
    }

    suspend fun updateBubbleBackgroundOpacity(opacity: Float) {
        dataStore.edit { it[PreferencesKeys.BUBBLE_BACKGROUND_OPACITY] = opacity }
    }

    suspend fun updateBubbleOverallOpacity(opacity: Float) {
        dataStore.edit { it[PreferencesKeys.BUBBLE_OVERALL_OPACITY] = opacity }
    }

    suspend fun updateAudioSource(source: String) {
        dataStore.edit { it[PreferencesKeys.AUDIO_SOURCE] = source }
    }
}