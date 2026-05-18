package com.recbolt.screenrecorder.util

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.annotation.RequiresApi
import kotlin.math.roundToInt

object DisplayUtils {

    // A predefined list of standard frame rates we want to offer.
    private val STANDARD_FPS_OPTIONS = listOf(120, 90, 60, 30, 24)

    /**
     * Gets a list of supported frame rates for the device's primary display.
     * It intersects the device's actual supported refresh rates with a list of
     * standard, desirable FPS options.
     *
     * @param context The application context to access system services.
     * @return A sorted list of supported frame rates (e.g., [120, 90, 60, 30, 24]).
     */
    fun getSupportedFrameRates(context: Context): List<Int> {
        // On modern APIs, we can query all supported display modes.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
            val supportedModes = display.supportedModes

            // Get a unique set of refresh rates from the supported modes.
            val supportedRefreshRates = supportedModes.map { it.refreshRate.roundToInt() }.toSet()

            // Return our standard options that the device actually supports.
            // Sorted in descending order for the UI.
            return STANDARD_FPS_OPTIONS.filter { it in supportedRefreshRates }.sortedDescending()
        } else {
            // On older APIs, reliably getting all supported rates is difficult.
            // We'll return a safe, standard list that all devices can handle.
            return listOf(60, 30, 24)
        }
    }
}