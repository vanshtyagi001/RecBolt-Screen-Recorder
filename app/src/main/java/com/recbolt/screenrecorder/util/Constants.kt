// File: app/src/main/java/com/recbolt/screenrecorder/util/Constants.kt

package com.recbolt.screenrecorder.util

object Constants {
    // Service Actions
    const val ACTION_START_RECORDING = "ACTION_START_RECORDING"
    const val ACTION_STOP_RECORDING = "ACTION_STOP_RECORDING"
    const val ACTION_PAUSE_RECORDING = "ACTION_PAUSE_RECORDING"
    const val ACTION_RESUME_RECORDING = "ACTION_RESUME_RECORDING"
    const val ACTION_TOGGLE_BUBBLE_CONTROLS = "ACTION_TOGGLE_BUBBLE_CONTROLS"

    // Service Data
    const val EXTRA_RESULT_CODE = "EXTRA_RESULT_CODE"
    const val EXTRA_RESULT_DATA = "EXTRA_RESULT_DATA"

    // Notification
    const val NOTIFICATION_CHANNEL_ID = "RecBolt_Recording_Channel"
    const val NOTIFICATION_CHANNEL_NAME = "RecBolt Screen Recording"
    const val NOTIFICATION_ID = 101
    const val EXTRA_ACTION_START_RECORDING_FROM_TILE = "ACTION_START_FROM_TILE"
}