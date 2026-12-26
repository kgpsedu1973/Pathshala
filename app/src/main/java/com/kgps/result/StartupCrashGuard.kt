package com.kgps.result

import android.content.Context
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StartupCrashGuard {
    private const val CRASH_FILE_NAME = "last_crash.txt"
    private const val STAGE_FILE_NAME = "startup_stage.txt"
    private const val ABORTED_FILE_NAME = "last_aborted_startup.txt"
    private const val STAGE_IN_PROGRESS_PREFIX = "in_progress|"
    private const val STAGE_OK = "ok"
    private const val MAX_TRACE_CHARS = 16_000

    @Volatile
    private var installed = false

    @Volatile
    private var writing = false

    @Volatile
    private var startupCompletedInSession = false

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

    fun captureAbortedStartupIfNeeded(context: Context) {
        runCatching {
            val stageFile = fileFor(context, STAGE_FILE_NAME) ?: return
            if (!stageFile.exists() || !stageFile.isFile) return
            val raw = stageFile.readText(Charsets.UTF_8).trim()
            if (!raw.startsWith(STAGE_IN_PROGRESS_PREFIX)) return

            val parts = raw.removePrefix(STAGE_IN_PROGRESS_PREFIX).split("|")
            val lastStage = parts.getOrNull(0).orEmpty().ifBlank { "unknown" }
            val stageTime = parts.getOrNull(1).orEmpty().ifBlank { "unknown" }
            val appInfo = parts.getOrNull(2).orEmpty().ifBlank { deviceAppSummary(context) }
            val deviceInfo = parts.getOrNull(3).orEmpty().ifBlank { deviceHardwareSummary() }
            val abisInfo = parts.getOrNull(4).orEmpty().ifBlank { Build.SUPPORTED_ABIS.joinToString() }

            val report = buildString {
                appendLine("Pathshala Startup Abort Report")
                appendLine("Last stage reached: $lastStage")
                appendLine("Stage time: $stageTime")
                appendLine("App: $appInfo")
                appendLine("Device: $deviceInfo")
                appendLine("ABIs: $abisInfo")
                appendLine()
                appendLine("The previous launch stopped abruptly before drawing its first frame")
                appendLine("(for example, a native crash, render-thread crash, OOM, or early kill).")
            }
            val abortedFile = fileFor(context, ABORTED_FILE_NAME) ?: return
            writeTextSynced(abortedFile, report)
            writeTextSynced(stageFile, STAGE_OK)
        }
    }

    fun markStage(context: Context, stage: String) {
        if (startupCompletedInSession) return
        runCatching {
            val file = fileFor(context, STAGE_FILE_NAME) ?: return
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val payload = "$STAGE_IN_PROGRESS_PREFIX$stage|$timestamp|${deviceAppSummary(context)}|${deviceHardwareSummary()}|${Build.SUPPORTED_ABIS.joinToString()}"
            writeTextSynced(file, payload)
        }
    }

    fun markStartupComplete(context: Context) {
        startupCompletedInSession = true
        runCatching {
            val file = fileFor(context, STAGE_FILE_NAME) ?: return
            writeTextSynced(file, STAGE_OK)
        }
    }

    fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        runCatching {
            val file = fileFor(context, CRASH_FILE_NAME) ?: return
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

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
                appendLine("App: ${deviceAppSummary(context)}")
                appendLine("Device: ${deviceHardwareSummary()}")
                appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")
                appendLine("Thread: $threadName")
                appendLine("Error: ${throwable::class.java.name}: ${throwable.message ?: ""}")
                appendLine()
                append(trace)
            }
            writeTextSynced(file, report)
        }
    }

    fun readLastCrash(context: Context): String? = runCatching {
        val crash = fileFor(context, CRASH_FILE_NAME)
        if (crash != null && crash.exists() && crash.isFile) {
            val text = crash.readText(Charsets.UTF_8).trim()
            if (text.isNotEmpty()) return text
        }
        val aborted = fileFor(context, ABORTED_FILE_NAME)
        if (aborted != null && aborted.exists() && aborted.isFile) {
            val text = aborted.readText(Charsets.UTF_8).trim()
            if (text.isNotEmpty()) return text
        }
        null
    }.getOrNull()

    fun clearLastCrash(context: Context) {
        startupCompletedInSession = false
        runCatching {
            fileFor(context, CRASH_FILE_NAME)?.takeIf { it.exists() }?.delete()
            fileFor(context, ABORTED_FILE_NAME)?.takeIf { it.exists() }?.delete()
            fileFor(context, STAGE_FILE_NAME)?.let { writeTextSynced(it, STAGE_OK) }
        }
    }

    private fun deviceAppSummary(context: Context): String {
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
        return "${context.packageName} v$versionInfo"
    }

    private fun deviceHardwareSummary(): String =
        "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})"

    private fun writeTextSynced(file: File, content: String) {
        file.parentFile?.mkdirs()
        FileOutputStream(file, false).use { fos ->
            fos.write(content.toByteArray(Charsets.UTF_8))
            fos.flush()
            runCatching { fos.fd.sync() }
        }
    }

    private fun fileFor(context: Context, name: String): File? = runCatching {
        File(context.filesDir, name)
    }.getOrNull()
}
