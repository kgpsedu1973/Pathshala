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
     * Pure helper: computes a tight head-and-shoulders crop box around a detected face
     * in source pixel coordinates, or returns null if the face already fills most of the frame.
     */
    internal fun computeHeadShoulderCropRect(
        srcW: Int,
        srcH: Int,
        faceLeft: Float,
        faceTop: Float,
        faceRight: Float,
        faceBottom: Float
    ): IntArray? {
        if (srcW < 64 || srcH < 64) return null
        val fw = (faceRight - faceLeft).coerceAtLeast(1f)
        val fh = (faceBottom - faceTop).coerceAtLeast(1f)
        // Skip second pass if face already fills a large share of the frame
        if (fw / srcW.toFloat() >= 0.56f && fh / srcH.toFloat() >= 0.52f) return null

        val rawL = (faceLeft - fw * 0.95f).roundToInt()
        val rawR = (faceRight + fw * 0.95f).roundToInt()
        val rawT = (faceTop - fh * 0.85f).roundToInt()
        val rawB = (faceBottom + fh * 1.55f).roundToInt()

        val l = rawL.coerceIn(0, srcW - 1)
        val r = rawR.coerceIn(l + 1, srcW)
        val t = rawT.coerceIn(0, srcH - 1)
        val b = rawB.coerceIn(t + 1, srcH)

        val cw = r - l
        val ch = b - t
        // Only worthwhile if the crop genuinely zooms in meaningfully
        if (cw < 48 || ch < 48) return null
        if (cw.toFloat() / srcW.toFloat() > 0.84f && ch.toFloat() / srcH.toFloat() > 0.84f) return null
        return intArrayOf(l, t, r, b)
    }

    /**
     * Pure helper: smoothly fuses a high-res sub-crop alpha matte onto the full-frame matte
     * with cosine edge feathering so there is no visible seam at the crop boundary.
     */
    internal fun fuseRefinedSubMask(
        baseMask: FloatArray,
        baseW: Int,
        baseH: Int,
        subMask: FloatArray,
        subW: Int,
        subH: Int,
        cropRect: IntArray, // [left, top, right, bottom] in src coords
        srcW: Int,
        srcH: Int
    ): FloatArray {
        if (baseW <= 0 || baseH <= 0 || subW <= 0 || subH <= 0 || srcW <= 0 || srcH <= 0) return baseMask
        if (baseMask.size < baseW * baseH || subMask.size < subW * subH || cropRect.size < 4) return baseMask
        val out = baseMask.copyOf()
        val cL = cropRect[0].toFloat()
        val cT = cropRect[1].toFloat()
        val cR = cropRect[2].toFloat()
        val cB = cropRect[3].toFloat()
        val cW = (cR - cL).coerceAtLeast(1f)
        val cH = (cB - cT).coerceAtLeast(1f)

        val bL = (cL * baseW / srcW).toInt().coerceIn(0, baseW - 1)
        val bR = (cR * baseW / srcW).toInt().coerceIn(bL, baseW - 1)
        val bT = (cT * baseH / srcH).toInt().coerceIn(0, baseH - 1)
        val bB = (cB * baseH / srcH).toInt().coerceIn(bT, baseH - 1)

        val featherFrac = 0.12f
        val touchesLeft = cropRect[0] <= 1
        val touchesTop = cropRect[1] <= 1
        val touchesRight = cropRect[2] >= srcW - 1
        val touchesBottom = cropRect[3] >= srcH - 1

        for (by in bT..bB) {
            val srcY = (by + 0.5f) * srcH / baseH
            val normY = ((srcY - cT) / cH).coerceIn(0f, 1f)
            val wTop = if (touchesTop) 1f else (normY / featherFrac).coerceIn(0f, 1f)
            val wBot = if (touchesBottom) 1f else ((1f - normY) / featherFrac).coerceIn(0f, 1f)
            val wy = kotlin.math.min(wTop, wBot)
            val sYf = (normY * (subH - 1)).coerceIn(0f, (subH - 1).toFloat())
            val sy0 = sYf.toInt()
            val sy1 = kotlin.math.min(sy0 + 1, subH - 1)
            val fy = sYf - sy0
            val sRow0 = sy0 * subW
            val sRow1 = sy1 * subW
            val bRow = by * baseW

            for (bx in bL..bR) {
                val srcX = (bx + 0.5f) * srcW / baseW
                val normX = ((srcX - cL) / cW).coerceIn(0f, 1f)
                val wLeft = if (touchesLeft) 1f else (normX / featherFrac).coerceIn(0f, 1f)
                val wRight = if (touchesRight) 1f else ((1f - normX) / featherFrac).coerceIn(0f, 1f)
                val wx = kotlin.math.min(wLeft, wRight)
                val rawW = kotlin.math.min(wx, wy)
                if (rawW <= 0.001f) continue
                val blend = rawW * rawW * (3f - 2f * rawW)

                val sXf = (normX * (subW - 1)).coerceIn(0f, (subW - 1).toFloat())
                val sx0 = sXf.toInt()
                val sx1 = kotlin.math.min(sx0 + 1, subW - 1)
                val fx = sXf - sx0

                val v00 = subMask[sRow0 + sx0]
                val v10 = subMask[sRow0 + sx1]
                val v01 = subMask[sRow1 + sx0]
                val v11 = subMask[sRow1 + sx1]
                val top = v00 + (v10 - v00) * fx
                val bot = v01 + (v11 - v01) * fx
                val refined = (top + (bot - top) * fy).coerceIn(0f, 1f)

                val baseVal = out[bRow + bx]
                // Blend high-res head/shoulder matte cleanly, favoring slightly firmer edge removal
                val blended = baseVal * (1f - blend) + refined * blend
                out[bRow + bx] = if (blend >= 0.7f) kotlin.math.min(blended, baseVal * 0.25f + refined * 0.75f) else blended
            }
        }
        return out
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
     * When [primaryFaceBounds] is provided and the face occupies a smaller share of the frame,
     * executes a second zoomed head-and-shoulders pass for ~2x sharper hair/ear/epaulette edges.
     * Returns `(alphaMask, maskWidth, maskHeight)` or `null` if unavailable/failed.
     */
    suspend fun segmentPersonIfReady(
        src: Bitmap,
        context: Context?,
        primaryFaceBounds: android.graphics.RectF? = null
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

                val baseResult = runSinglePassLocked(interpreter, src, isNchw, targetSize) ?: return@withLock null
                val (baseMask, baseW, baseH) = baseResult

                // Second zoomed pass on head + shoulders for dramatically crisper hair, ears & epaulettes
                val cropRect = primaryFaceBounds?.let { fb ->
                    computeHeadShoulderCropRect(src.width, src.height, fb.left, fb.top, fb.right, fb.bottom)
                }
                if (cropRect != null && primaryFaceBounds != null) {
                    val cropW = cropRect[2] - cropRect[0]
                    val cropH = cropRect[3] - cropRect[1]
                    var headCrop: Bitmap? = null
                    try {
                        headCrop = Bitmap.createBitmap(src, cropRect[0], cropRect[1], cropW, cropH)
                        val subResult = runSinglePassLocked(interpreter, headCrop, isNchw, targetSize)
                        if (subResult != null) {
                            val (subMask, subW, subH) = subResult
                            // Sanity check: confirm face center remains solid in the zoomed sub-pass
                            val fCx = (((primaryFaceBounds.centerX() - cropRect[0]) / cropW.toFloat()) * subW).toInt().coerceIn(0, subW - 1)
                            val fCy = (((primaryFaceBounds.centerY() - cropRect[1]) / cropH.toFloat()) * subH).toInt().coerceIn(0, subH - 1)
                            val rX = (subW * 0.08f).toInt().coerceAtLeast(1)
                            val rY = (subH * 0.08f).toInt().coerceAtLeast(1)
                            var sum = 0f
                            var cnt = 0
                            for (yy in (fCy - rY).coerceAtLeast(0)..(fCy + rY).coerceAtMost(subH - 1)) {
                                val off = yy * subW
                                for (xx in (fCx - rX).coerceAtLeast(0)..(fCx + rX).coerceAtMost(subW - 1)) {
                                    sum += subMask[off + xx]
                                    cnt++
                                }
                            }
                            if (cnt > 0 && (sum / cnt) >= 0.45f) {
                                val fused = fuseRefinedSubMask(
                                    baseMask = baseMask,
                                    baseW = baseW,
                                    baseH = baseH,
                                    subMask = subMask,
                                    subW = subW,
                                    subH = subH,
                                    cropRect = cropRect,
                                    srcW = src.width,
                                    srcH = src.height
                                )
                                return@withLock Triple(fused, baseW, baseH)
                            }
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        // Keep full-frame baseResult safely
                    } finally {
                        if (headCrop != null && !headCrop.isRecycled && headCrop !== src) {
                            headCrop.recycle()
                        }
                    }
                }

                baseResult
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

    private fun runSinglePassLocked(
        interpreter: InterpreterApi,
        src: Bitmap,
        isNchw: Boolean,
        targetSize: Int
    ): Triple<FloatArray, Int, Int>? {
        if (src.isRecycled || src.width < 16 || src.height < 16) return null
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
                inputBuffer.putFloat(((pixels[i] shr 16) and 0xFF) / 127.5f - 1f)
            }
            for (i in 0 until planeSize) {
                inputBuffer.putFloat(((pixels[i] shr 8) and 0xFF) / 127.5f - 1f)
            }
            for (i in 0 until planeSize) {
                inputBuffer.putFloat((pixels[i] and 0xFF) / 127.5f - 1f)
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
        outputBuffer.asFloatBuffer().get(squareAlpha)

        return unletterboxMask(squareAlpha, box)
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
