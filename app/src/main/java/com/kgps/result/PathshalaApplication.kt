package com.kgps.result

import android.app.Application
import android.content.Context

class PathshalaApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        StartupCrashGuard.install(base)
        StartupCrashGuard.captureAbortedStartupIfNeeded(base)
        StartupCrashGuard.markStage(base, "app_attach")
    }

    override fun onCreate() {
        super.onCreate()
        StartupCrashGuard.markStage(this, "app_onCreate")
    }
}
