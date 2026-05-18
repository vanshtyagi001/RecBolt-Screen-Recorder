package com.recbolt.screenrecorder.data.model

data class SettingsData(
    val resolution: String = "native",
    val frameRate: Int = 30,
    val bitrate: Int = 8_000_000,
    val isBubbleEnabled: Boolean = true,
    val orientation: String = "Auto",
    val videoCodec: String = "H.264",
    val bubbleStyle: String = "Enhanced",
    val bubbleBackgroundOpacity: Float = 0.9f,
    val bubbleOverallOpacity: Float = 1.0f,
    val audioSource: String = "Microphone"
)