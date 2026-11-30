package com.thepoo7an.unimate

import android.app.Application
import com.thepoo7an.unimate.data.crash.LocalCrashLogger
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point configured for Hilt dependency injection.
 */
@HiltAndroidApp
class UniMateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalCrashLogger.install(this)
    }
}
