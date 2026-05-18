package com.recbolt.screenrecorder

import android.app.Application

// This is the complete file.
// The ImageLoaderFactory implementation has been REMOVED to prevent startup crashes.
class RecBoltApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // This class is now intentionally simple.
        // We can add other safe, simple initializations here later if needed.
    }
}