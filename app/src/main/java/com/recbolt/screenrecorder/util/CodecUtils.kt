package com.recbolt.screenrecorder.util

import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build

object CodecUtils {

    /**
     * Checks if the device has a hardware-accelerated encoder for the HEVC (H.265) codec.
     * @return True if a hardware HEVC encoder is supported, false otherwise.
     */
    fun isHevcSupported(): Boolean {
        // HEVC was standardized later, no need to check on very old devices.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            return false
        }

        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        for (codecInfo in codecs.codecInfos) {
            // We are only interested in encoders.
            if (!codecInfo.isEncoder) {
                continue
            }

            // Check if this encoder supports the HEVC MIME type.
            val types = codecInfo.supportedTypes
            for (type in types) {
                if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                    // We found an HEVC encoder. For a "Top Notch" app, we prefer
                    // hardware acceleration for performance.
                    return !codecInfo.isSoftwareOnly
                }
            }
        }
        return false
    }
}