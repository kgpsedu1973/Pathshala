package com.kgps.result

import android.app.ActivityManager
import android.app.ApplicationExitInfo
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

    private val BACKGROUND_ONLY_STAGES = setOf("app_attach", "app_onCreate")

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

            val exitSummary = readLatestExitSummary(context)

            // Earlier versions marked app_attach / app_onCreate inside Application, which also runs
            // during background WorkManager / backup / pre-warm launches with no Activity.
            // Ignore those unless the OS explicitly reports a real crash or ANR.
            if (lastStage in BACKGROUND_ONLY_STAGES) {
                val isConfirmedFault = exitSummary?.isHardFault == true
                if (!isConfirmedFault) {
                    writeTextSynced(stageFile, STAGE_OK)
                    return
                }
            }

            // Skip benign OS exits (user swipe/force-stop, app update, permission change, background kill).
            if (exitSummary != null && exitSummary.isBenignExit) {
                writeTextSynced(stageFile, STAGE_OK)
                return
            }

            val report = buildString {
                appendLine("Pathshala Startup Abort Report")
                appendLine("Last stage reached: $lastStage")
                appendLine("Stage time: $stageTime")
                appendLine("App: $appInfo")
                appendLine("Device: $deviceInfo")
                appendLine("ABIs: $abisInfo")
                if (exitSummary != null) {
                    appendLine("Exit reason: ${exitSummary.reasonLabel} (${exitSummary.reasonCode})")
                    appendLine("Process importance: ${exitSummary.importanceLabel} (${exitSummary.importanceCode})")
                    if (exitSummary.description.isNotBlank()) {
                        appendLine("Exit detail: ${exitSummary.description}")
                    }
                    if (exitSummary.status != 0) {
                        appendLine("Exit status: ${exitSummary.status}")
                    }
                    if (exitSummary.pssKb > 0) {
                        appendLine("Last PSS: ${exitSummary.pssKb / 1024} MB")
                    }
                }
                appendLine()
                appendLine("The previous launch stopped abruptly before drawing its first frame")
                appendLine("(for example, a native crash, render-thread crash, OOM, or early kill).")
            }
            val abortedFile = fileFor(context, ABORTED_FILE_NAME) ?: return
            writeTextSynced(abortedFile, report)
            writeTextSynced(stageFile, STAGE_OK)
        }
    }

    private data class ExitSummary(
        val reasonCode: Int,
        val reasonLabel: String,
        val importanceCode: Int,
        val importanceLabel: String,
        val status: Int,
        val pssKb: Long,
        val description: String,
        val isHardFault: Boolean,
        val isBenignExit: Boolean
    )

    private fun readLatestExitSummary(context: Context): ExitSummary? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
            val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            val info = exits.firstOrNull { it.processName == context.packageName } ?: exits.firstOrNull()
                ?: return null
            val reason = info.reason
            val importance = info.importance
            val isForegroundOrVisible = importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
            val isHardFault = reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
                reason == ApplicationExitInfo.REASON_CRASH ||
                reason == ApplicationExitInfo.REASON_ANR
            val isBenign = when (reason) {
                ApplicationExitInfo.REASON_USER_REQUESTED,
                ApplicationExitInfo.REASON_USER_STOPPED,
                ApplicationExitInfo.REASON_PACKAGE_UPDATED,
                ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE,
                ApplicationExitInfo.REASON_PERMISSION_CHANGE,
                ApplicationExitInfo.REASON_EXIT_SELF -> true
                ApplicationExitInfo.REASON_LOW_MEMORY,
                ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
                ApplicationExitInfo.REASON_OTHER,
                ApplicationExitInfo.REASON_SIGNALED -> !isForegroundOrVisible
                else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    reason == ApplicationExitInfo.REASON_FREEZER
                ) {
                    !isForegroundOrVisible
                } else {
                    false
                }
            }
            ExitSummary(
                reasonCode = reason,
                reasonLabel = formatExitReason(reason),
                importanceCode = importance,
                importanceLabel = formatImportance(importance),
                status = info.status,
                pssKb = info.pss,
                description = info.description.orEmpty().trim().take(240),
                isHardFault = isHardFault,
                isBenignExit = isBenign && !isHardFault
            )
        }.getOrNull()
    }

    private fun formatExitReason(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_CRASH -> "CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
        ApplicationExitInfo.REASON_OTHER -> "OTHER"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                when (reason) {
                    ApplicationExitInfo.REASON_FREEZER -> "FREEZER"
                    ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
                    ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
                    else -> "UNKNOWN"
                }
            } else {
                "UNKNOWN"
            }
        }
    }

    private fun formatImportance(importance: Int): String = when {
        importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "FOREGROUND"
        importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE -> "FOREGROUND_SERVICE"
        importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE -> "VISIBLE"
        importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE -> "PERCEPTIBLE"
        importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE -> "SERVICE"
        importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED -> "CACHED"
        else -> "BACKGROUND"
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
