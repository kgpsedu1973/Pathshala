package com.kgps.result.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.google.android.gms.tflite.java.TfLite
import org.tensorflow.lite.InterpreterApi
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.roundToInt

sealed class ModNetModelState {
    data object Idle : ModNetModelState()
    data class Downloading(val progressPercent: Int) : ModNetModelState()
    data object Ready : ModNetModelState()
    data class Failed(val messageBn: String) : ModNetModelState()
}

data class ModNetLetterbox(
    val dstLeft: Int,
    val dstTop: Int,
    val dstWidth: Int,
    val dstHeight: Int,
    val targetSize: Int
)

/**
 * On-device Apache-2.0 MODNet portrait matting engine running on CPU via Google Play Services
 * TFLite (LiteRT) — minimal APK overhead (~1-2 MB wrapper) and auto-downloads the ~25 MB
 * CPU-exact `modnet.tflite` model once on first use into app internal storage.
 */
object ModNetMattingEngine {
    const val MODEL_URL = "https://huggingface.co/litert-community/MODNet-LiteRT/resolve/main/modnet.tflite"
    private const val MODEL_DIR = "ai_models"
    private const val MODEL_FILE_NAME = "modnet_v1.tflite"
    private const val MIN_VALID_MODEL_BYTES = 20_000_000L
    const val MODEL_INPUT_SIZE = 512

    private val downloadMutex = Mutex()
    private val inferenceMutex = Mutex()

    private val _state = MutableStateFlow<ModNetModelState>(ModNetModelState.Idle)
    val state: StateFlow<ModNetModelState> = _state.asStateFlow()

    @Volatile
    private var cachedInterpreter: InterpreterApi? = null

    @Volatile
    private var runtimeInitialized = false

    fun modelFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, MODEL_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, MODEL_FILE_NAME)
    }

    fun isModelDownloaded(context: Context): Boolean {
        val f = modelFile(context)
        val ok = f.exists() && f.length() >= MIN_VALID_MODEL_BYTES
        if (ok && _state.value !is ModNetModelState.Ready) {
            _state.value = ModNetModelState.Ready
        }
        return ok
    }

    /**
     * Pure helper: computes aspect-preserving letterbox destination rectangle inside targetSize x targetSize.
     */
    internal fun computeLetterbox(srcW: Int, srcH: Int, targetSize: Int = MODEL_INPUT_SIZE): ModNetLetterbox {
        val safeW = srcW.coerceAtLeast(1)
        val safeH = srcH.coerceAtLeast(1)
        val safeTarget = targetSize.coerceAtLeast(16)
        val scale = safeTarget.toFloat() / max(safeW, safeH).toFloat()
        val dstW = (safeW * scale).roundToInt().coerceIn(1, safeTarget)
        val dstH = (safeH * scale).roundToInt().coerceIn(1, safeTarget)
        val left = (safeTarget - dstW) / 2
        val top = (safeTarget - dstH) / 2
        return ModNetLetterbox(
            dstLeft = left,
            dstTop = top,
            dstWidth = dstW,
            dstHeight = dstH,
            targetSize = safeTarget
        )
    }

    /**
     * Pure helper: extracts the active unpadded sub-rectangle from the square model alpha matte.
     */
    internal fun unletterboxMask(
        squareMask: FloatArray,
        box: ModNetLetterbox
    ): Triple<FloatArray, Int, Int> {
        val outW = box.dstWidth
        val outH = box.dstHeight
        val out = FloatArray(outW * outH)
        val stride = box.targetSize
        for (y in 0 until outH) {
            val srcOff = (box.dstTop + y) * stride + box.dstLeft
            val dstOff = y * outW
            for (x in 0 until outW) {
                out[dstOff + x] = squareMask[srcOff + x].coerceIn(0f, 1f)
            }
        }
        return Triple(out, outW, outH)
    }

    /**
     * Automatically downloads `modnet.tflite` once into app internal storage.
     * Safe to invoke multiple times concurrently — deduplicates via [downloadMutex].
     */
    suspend fun ensureModelDownloaded(context: Context): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (isModelDownloaded(appCtx)) {
            _state.value = ModNetModelState.Ready
            return@withContext true
        }
        downloadMutex.withLock {
            if (isModelDownloaded(appCtx)) {
                _state.value = ModNetModelState.Ready
                return@withLock true
            }
            _state.value = ModNetModelState.Downloading(0)
            val target = modelFile(appCtx)
            val tmp = File(target.parentFile, "${target.name}.part")
            var conn: HttpURLConnection? = null
            try {
                if (tmp.exists()) tmp.delete()
                conn = openFollowingRedirects(MODEL_URL)
                val code = conn.responseCode
                if (code !in 200..299) {
                    _state.value = ModNetModelState.Failed("ডাউনলোড ব্যর্থ (কোড $code)")
                    return@withLock false
                }
                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: 26_166_776L
                var downloaded = 0L
                var lastPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            if (pct != lastPct) {
                                lastPct = pct
                                _state.value = ModNetModelState.Downloading(pct)
                            }
                        }
                        output.flush()
                    }
                }
                if (tmp.length() < MIN_VALID_MODEL_BYTES) {
                    runCatching { tmp.delete() }
                    _state.value = ModNetModelState.Failed("মডেল ফাইল অসম্পূর্ণ")
                    return@withLock false
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                _state.value = ModNetModelState.Ready
                true
            } catch (ce: CancellationException) {
                runCatching { tmp.delete() }
                if (!isModelDownloaded(appCtx)) _state.value = ModNetModelState.Idle
                throw ce
            } catch (_: Throwable) {
                runCatching { tmp.delete() }
                _state.value = ModNetModelState.Failed("ইন্টারনেট সংযোগ পরীক্ষা করুন")
                false
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
    }

    private fun openFollowingRedirects(startUrl: String, maxRedirects: Int = 5): HttpURLConnection {
        var current = startUrl
        repeat(maxRedirects + 1) {
            val url = URL(current)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 45_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "PathshalaAndroid/1.0")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) error("Empty redirect")
                current = URL(url, loc).toString()
            } else {
                return conn
            }
        }
        error("Too many redirects")
    }

    /**
     * Runs MODNet portrait matting on CPU if the model is already cached locally.
     * Returns `(alphaMask, maskWidth, maskHeight)` or `null` if unavailable/failed.
     */
    suspend fun segmentPersonIfReady(
        src: Bitmap,
        context: Context?
    ): Triple<FloatArray, Int, Int>? = withContext(Dispatchers.Default) {
        if (context == null || src.isRecycled || src.width < 16 || src.height < 16) return@withContext null
        val appCtx = context.applicationContext
        if (!isModelDownloaded(appCtx)) return@withContext null

        inferenceMutex.withLock {
            try {
                val interpreter = getOrCreateInterpreter(appCtx) ?: return@withLock null
                val inputShape = interpreter.getInputTensor(0).shape() // expect [1, 3, 512, 512]
                val isNchw = inputShape.size == 4 && inputShape[1] == 3
                val targetSize = if (isNchw) inputShape[2].coerceAtLeast(64) else inputShape.getOrNull(1)?.coerceAtLeast(64) ?: MODEL_INPUT_SIZE

                val box = computeLetterbox(src.width, src.height, targetSize)
                val padded = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(padded)
                canvas.drawColor(Color.rgb(128, 128, 128))
                val dstRect = Rect(box.dstLeft, box.dstTop, box.dstLeft + box.dstWidth, box.dstTop + box.dstHeight)
                canvas.drawBitmap(src, null, dstRect, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))

                val pixels = IntArray(targetSize * targetSize)
                padded.getPixels(pixels, 0, targetSize, 0, 0, targetSize, targetSize)
                if (!padded.isRecycled) padded.recycle()

                val planeSize = targetSize * targetSize
                val inputBuffer = ByteBuffer.allocateDirect(4 * 3 * planeSize).order(ByteOrder.nativeOrder())
                if (isNchw) {
                    // [1, 3, H, W] RGB normalized to [-1, 1]
                    for (i in 0 until planeSize) {
                        val r = ((pixels[i] shr 16) and 0xFF) / 127.5f - 1f
                        inputBuffer.putFloat(r)
                    }
                    for (i in 0 until planeSize) {
                        val g = ((pixels[i] shr 8) and 0xFF) / 127.5f - 1f
                        inputBuffer.putFloat(g)
                    }
                    for (i in 0 until planeSize) {
                        val b = (pixels[i] and 0xFF) / 127.5f - 1f
                        inputBuffer.putFloat(b)
                    }
                } else {
                    // Fallback NHWC [1, H, W, 3]
                    for (i in 0 until planeSize) {
                        val px = pixels[i]
                        inputBuffer.putFloat(((px shr 16) and 0xFF) / 127.5f - 1f)
                        inputBuffer.putFloat(((px shr 8) and 0xFF) / 127.5f - 1f)
                        inputBuffer.putFloat((px and 0xFF) / 127.5f - 1f)
                    }
                }
                inputBuffer.rewind()

                val outputBuffer = ByteBuffer.allocateDirect(4 * planeSize).order(ByteOrder.nativeOrder())
                interpreter.run(inputBuffer, outputBuffer)
                outputBuffer.rewind()

                val squareAlpha = FloatArray(planeSize)
                val fb = outputBuffer.asFloatBuffer()
                fb.get(squareAlpha)

                unletterboxMask(squareAlpha, box)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Safe degradation: clear broken interpreter handle and let fallback take over
                runCatching { cachedInterpreter?.close() }
                cachedInterpreter = null
                null
            }
        }
    }

    private suspend fun getOrCreateInterpreter(appCtx: Context): InterpreterApi? {
        cachedInterpreter?.let { return it }
        if (!runtimeInitialized) {
            val initOk = try {
                withTimeoutOrNull(8_000L) {
                    TfLite.initialize(appCtx).awaitTask()
                    true
                } ?: false
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                false
            }
            if (!initOk) return null
            runtimeInitialized = true
        }

        val f = modelFile(appCtx)
        if (!f.exists() || f.length() < MIN_VALID_MODEL_BYTES) return null
        return runCatching {
            val mapped = FileInputStream(f).use { fis ->
                fis.channel.map(FileChannel.MapMode.READ_ONLY, 0, f.length())
            }
            val options = InterpreterApi.Options()
                .setRuntime(InterpreterApi.Options.TfLiteRuntime.FROM_SYSTEM_ONLY)
                .setNumThreads(4)
            InterpreterApi.create(mapped, options).also { cachedInterpreter = it }
        }.getOrNull()
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
