package com.kgps.result

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StartupCrashGuard {
    private const val CRASH_FILE_NAME = "last_crash.txt"
    private const val MAX_TRACE_CHARS = 16_000

    @Volatile
    private var installed = false

    @Volatile
    private var writing = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val safeContext = context.applicationContext ?: context
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                if (!writing) {
                    writing = true
                    try {
                        recordCrash(safeContext, thread.name, throwable)
                    } catch (_: Throwable) {
                    } finally {
                        writing = false
                    }
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        runCatching {
            val file = crashFile(context) ?: return
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val versionInfo = runCatching {
                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pInfo.versionCode.toLong()
                }
                "${pInfo.versionName ?: "?"} ($code)"
            }.getOrDefault("?")

            val stackWriter = StringWriter()
            throwable.printStackTrace(PrintWriter(stackWriter))
            val rawTrace = stackWriter.toString()
            val trace = if (rawTrace.length > MAX_TRACE_CHARS) {
                rawTrace.take(MAX_TRACE_CHARS) + "\n... (truncated)"
            } else {
                rawTrace
            }

            val report = buildString {
                appendLine("Pathshala Crash Report")
                appendLine("Time: $timestamp")
                appendLine("App: ${context.packageName} v$versionInfo")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
                appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")
                appendLine("Thread: $threadName")
                appendLine("Error: ${throwable::class.java.name}: ${throwable.message ?: ""}")
                appendLine()
                append(trace)
            }
            file.parentFile?.mkdirs()
            file.writeText(report, Charsets.UTF_8)
        }
    }

    fun readLastCrash(context: Context): String? = runCatching {
        val file = crashFile(context) ?: return null
        if (!file.exists() || !file.isFile) return null
        file.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun clearLastCrash(context: Context) {
        runCatching {
            val file = crashFile(context) ?: return
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun crashFile(context: Context): File? = runCatching {
        File(context.filesDir, CRASH_FILE_NAME)
    }.getOrNull()
}
