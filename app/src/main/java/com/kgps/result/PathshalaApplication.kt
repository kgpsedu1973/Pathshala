package com.kgps.result

import android.app.Application
import android.content.Context

class PathshalaApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        StartupCrashGuard.install(base)
        StartupCrashGuard.captureAbortedStartupIfNeeded(base)
    }

    override fun onCreate() {
        super.onCreate()
        // Do not mark an in-progress UI startup stage here: Android often creates Application
        // in the background for WorkManager (AutoBackupWorker), backup agents, or pre-warming
        // without launching MainActivity. UI startup tracking starts in MainActivity.onCreate().
    }
}
