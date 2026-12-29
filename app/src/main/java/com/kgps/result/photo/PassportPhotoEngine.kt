package com.kgps.result.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class PassportBgColor(
    val labelBn: String,
    val colorInt: Int?,
    val isOriginal: Boolean = false
) {
    OFF_WHITE("অফ হোয়াইট", 0xFFF7F5F0.toInt()),
    WHITE("সাদা", 0xFFFFFFFF.toInt()),
    LIGHT_BLUE("হালকা নীল", 0xFFD9ECFF.toInt()),
    SKY_BLUE("নীল", 0xFF3E8ED0.toInt()),
    LIGHT_GRAY("ধূসর", 0xFFECEFF1.toInt()),
    CUSTOM("কাস্টম", null),
    ORIGINAL("আসল", null, isOriginal = true)
}

data class PassportEditSettings(
    val autoCrop: Boolean = true,
    val autoStraighten: Boolean = true,
    val removeBg: Boolean = true,
    val bgColor: PassportBgColor = PassportBgColor.OFF_WHITE,
    val customBgColorInt: Int? = null,
    val selectedFaceIndex: Int = 0,
    val smartEnhance: Boolean = true,
    val enhanceStrength: Float = 0.65f,
    val manualRotate90Steps: Int = 0,
    val fineStraightenDeg: Float = 0f,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val featherAmount: Float = 0.55f,
    val brightness: Float = DEFAULT_BRIGHTNESS
) {
    fun resolvedBgColorInt(): Int? = when {
        !removeBg || bgColor.isOriginal -> null
        bgColor == PassportBgColor.CUSTOM -> customBgColorInt
        else -> bgColor.colorInt
    }

    companion object {
        const val DEFAULT_BRIGHTNESS = 0.04f
    }
}

data class PassportFaceInfo(
    val index: Int = 0,
    val bounds: RectF,
    val detectedRollDeg: Float,
    val eyeRollDeg: Float = detectedRollDeg,
    val shoulderRollDeg: Float? = null,
    val eyeCenterX: Float,
    val eyeCenterY: Float,
    val thumbnail: Bitmap? = null
)

data class PassportSubjectMask(
    val startX: Int,
    val startY: Int,
    val width: Int,
    val height: Int,
    val mask: FloatArray
)

data class PassportPreparedSource(
    val rawBitmap: Bitmap,
    val faces: List<PassportFaceInfo>,
    val primaryFaceIndex: Int = 0,
    val personMask: FloatArray?,
    val maskWidth: Int,
    val maskHeight: Int,
    val subjects: List<PassportSubjectMask> = emptyList(),
    val usedFallbackMask: Boolean = false
) {
    val face: PassportFaceInfo?
        get() = faceAt(primaryFaceIndex)

    fun faceAt(index: Int): PassportFaceInfo? {
        if (faces.isEmpty()) return null
        return faces.firstOrNull { it.index == index } ?: faces.getOrNull(index) ?: faces.first()
    }
}

internal data class NeckShoulderMetrics(
    val shoulderRollDeg: Float?,
    val neckLeanDeg: Float
)

internal data class SmartEnhanceParams(
    val exposureShift: Float,
    val contrast: Float,
    val rGain: Float,
    val gGain: Float,
    val bGain: Float,
    val saturation: Float,
    val sharpenAmount: Float
)

internal data class FloatBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

object PassportPhotoEngine {
    const val PASSPORT_ASPECT = 35f / 45f // width / height (7:9)
    const val DEFAULT_OUTPUT_W = 420
    const val DEFAULT_OUTPUT_H = 540
    private const val MAX_WORK_SIDE = 800
    private const val MAX_ML_DETECT_SIDE = 640
    private const val FACE_THUMB_PX = 96
    private const val ML_SAFETY_PREFS = "passport_ml_safety"
    private const val KEY_FACE_IN_FLIGHT = "face_detect_in_flight"
    private const val KEY_FACE_NATIVE_BLOCKED = "face_detect_native_blocked"
    private const val FACE_DETECT_TIMEOUT_MS = 4500L

    private suspend fun <T> Task<T>.awaitResult(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
        addOnFailureListener { if (cont.isActive) cont.resume(null) }
        addOnCanceledListener { if (cont.isActive) cont.resume(null) }
    }

    private fun isNativeFaceDetectSafe(context: Context?): Boolean {
        if (context == null) return true
        return try {
            val prefs = context.applicationContext.getSharedPreferences(ML_SAFETY_PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_FACE_NATIVE_BLOCKED, false)) {
                return false
            }
            if (prefs.getBoolean(KEY_FACE_IN_FLIGHT, false)) {
                // Previous ML Kit call was killed mid-flight (native SIGSEGV / OS abort).
                // Permanently trip circuit breaker on this device to prevent crash loops.
                prefs.edit()
                    .putBoolean(KEY_FACE_NATIVE_BLOCKED, true)
                    .putBoolean(KEY_FACE_IN_FLIGHT, false)
                    .commit()
                return false
            }
            val availability = GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context.applicationContext)
            availability == ConnectionResult.SUCCESS
        } catch (_: Throwable) {
            false
        }
    }

    private fun markFaceDetectInFlight(context: Context?, inFlight: Boolean) {
        if (context == null) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(ML_SAFETY_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_FACE_IN_FLIGHT, inFlight)
                .commit()
        }
    }

    suspend fun analyzeForPassport(
        src: Bitmap,
        context: Context? = null
    ): PassportPreparedSource = withContext(Dispatchers.Default) {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) {
            return@withContext PassportPreparedSource(
                rawBitmap = src,
                faces = emptyList(),
                primaryFaceIndex = 0,
                personMask = null,
                maskWidth = 0,
                maskHeight = 0
            )
        }
        val work = try {
            downscaleIfNeeded(src, MAX_WORK_SIDE)
        } catch (_: Throwable) {
            src
        }
        if (work.isRecycled || work.width <= 0 || work.height <= 0) {
            return@withContext PassportPreparedSource(
                rawBitmap = src,
                faces = emptyList(),
                primaryFaceIndex = 0,
                personMask = null,
                maskWidth = 0,
                maskHeight = 0
            )
        }
        try {
            val (rawFaces, scaleX, scaleY) = if (isNativeFaceDetectSafe(context)) {
                detectAllFacesSafely(work, context)
            } else {
                Triple(emptyList(), 1f, 1f)
            }
            val sortedFaces = rawFaces.sortedBy { it.boundingBox.centerX() }

            val preparedFaces = sortedFaces.mapIndexed { idx, mlFace ->
                val rawBox = mlFace.boundingBox
                val bounds = RectF(
                    rawBox.left * scaleX,
                    rawBox.top * scaleY,
                    rawBox.right * scaleX,
                    rawBox.bottom * scaleY
                )
                val eyeRoll = computeEyeRollDeg(mlFace)
                val jawRoll = computeJawRollDeg(mlFace)
                val eulerRoll = (-mlFace.headEulerAngleZ).coerceIn(-25f, 25f)
                val (rawEyeCx, rawEyeCy) = computeEyeCenter(mlFace, RectF(rawBox))
                val eyeCx = rawEyeCx * scaleX
                val eyeCy = rawEyeCy * scaleY

                val stableRoll = resolveStableFaceRollDeg(
                    eyeRollDeg = eyeRoll,
                    headEulerRollDeg = eulerRoll,
                    jawRollDeg = jawRoll
                )

                PassportFaceInfo(
                    index = idx,
                    bounds = bounds,
                    detectedRollDeg = stableRoll,
                    eyeRollDeg = eyeRoll,
                    shoulderRollDeg = null,
                    eyeCenterX = eyeCx,
                    eyeCenterY = eyeCy,
                    thumbnail = cropFaceThumbnail(work, bounds)
                )
            }

            val primaryIdx = if (preparedFaces.isEmpty()) {
                0
            } else {
                val imgCx = work.width * 0.5f
                preparedFaces.maxByOrNull { f ->
                    val area = f.bounds.width() * f.bounds.height()
                    val centerPenalty = 1f - (abs(f.bounds.centerX() - imgCx) / work.width.coerceAtLeast(1)).coerceIn(0f, 0.5f) * 0.35f
                    area * centerPenalty
                }?.index ?: 0
            }
            val primaryFaceBounds = preparedFaces.firstOrNull { it.index == primaryIdx }?.bounds

            // Prefer on-device Apache-2.0 MODNet portrait matting via Play Services LiteRT (CPU-only)
            // when the auto-downloaded model is ready; otherwise fall back to the crash-proof
            // pure-Kotlin YCbCr portrait background remover.
            val modnetResult = runCatching {
                ModNetMattingEngine.segmentPersonIfReady(work, context, primaryFaceBounds)
            }.getOrNull()?.takeIf { (mask, mw, mh) ->
                val scaledFace = primaryFaceBounds?.let { fb ->
                    val sx = mw.toFloat() / work.width.coerceAtLeast(1).toFloat()
                    val sy = mh.toFloat() / work.height.coerceAtLeast(1).toFloat()
                    RectF(fb.left * sx, fb.top * sy, fb.right * sx, fb.bottom * sy)
                }
                isMaskUsable(mask, mw, mh, scaledFace)
            }
            val fallback = if (modnetResult == null) {
                runCatching {
                    buildFallbackPortraitMask(work, primaryFaceBounds)
                }.getOrNull()
            } else null
            val finalMask = modnetResult ?: fallback
            val usedFallback = modnetResult == null && fallback != null

            PassportPreparedSource(
                rawBitmap = work,
                faces = preparedFaces,
                primaryFaceIndex = primaryIdx,
                personMask = finalMask?.first,
                maskWidth = finalMask?.second ?: 0,
                maskHeight = finalMask?.third ?: 0,
                subjects = emptyList(),
                usedFallbackMask = usedFallback
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            PassportPreparedSource(
                rawBitmap = work,
                faces = emptyList(),
                primaryFaceIndex = 0,
                personMask = null,
                maskWidth = 0,
                maskHeight = 0
            )
        }
    }

    private suspend fun detectAllFacesSafely(work: Bitmap, context: Context?): Triple<List<Face>, Float, Float> {
        if (work.isRecycled || work.width < 32 || work.height < 32) return Triple(emptyList(), 1f, 1f)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            work.config == Bitmap.Config.HARDWARE
        ) {
            return Triple(emptyList(), 1f, 1f)
        }

        val mlBitmap = try {
            downscaleIfNeeded(work, MAX_ML_DETECT_SIDE)
        } catch (_: Throwable) {
            return Triple(emptyList(), 1f, 1f)
        }
        if (mlBitmap.isRecycled || mlBitmap.width < 32 || mlBitmap.height < 32 ||
            mlBitmap.config != Bitmap.Config.ARGB_8888
        ) {
            return Triple(emptyList(), 1f, 1f)
        }
        val scaleBackX = work.width.toFloat() / mlBitmap.width.toFloat().coerceAtLeast(1f)
        val scaleBackY = work.height.toFloat() / mlBitmap.height.toFloat().coerceAtLeast(1f)

        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setMinFaceSize(0.10f)
            .build()

        val detector = try {
            FaceDetection.getClient(options)
        } catch (_: Throwable) {
            return Triple(emptyList(), 1f, 1f)
        }

        // Verify the dynamic GMS face module is already installed before invoking native code
        // so we never trigger a race/broker crash mid-download.
        if (context != null) {
            val moduleReady = try {
                withTimeoutOrNull(1800L) {
                    ModuleInstall.getClient(context.applicationContext)
                        .areModulesAvailable(detector)
                        .awaitResult()
                        ?.areModulesAvailable() == true
                } ?: false
            } catch (ce: CancellationException) {
                runCatching { detector.close() }
                throw ce
            } catch (_: Throwable) {
                false
            }
            if (!moduleReady) {
                runCatching { detector.close() }
                return Triple(emptyList(), 1f, 1f)
            }
        }

        val inputImage = try {
            InputImage.fromBitmap(mlBitmap, 0)
        } catch (_: Throwable) {
            runCatching { detector.close() }
            return Triple(emptyList(), 1f, 1f)
        }

        var taskStarted = false
        return try {
            markFaceDetectInFlight(context, true)
            val detected = withTimeoutOrNull(FACE_DETECT_TIMEOUT_MS) {
                suspendCancellableCoroutine<List<Face>?> { cont ->
                    try {
                        taskStarted = true
                        detector.process(inputImage)
                            .addOnSuccessListener { list ->
                                if (cont.isActive) cont.resume(list)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(emptyList())
                            }
                            .addOnCanceledListener {
                                if (cont.isActive) cont.resume(emptyList())
                            }
                            .addOnCompleteListener {
                                // Clear crash guard & close strictly AFTER native inference finishes
                                // to prevent use-after-free SIGSEGV crashes.
                                markFaceDetectInFlight(context, false)
                                runCatching { detector.close() }
                            }
                    } catch (_: Throwable) {
                        markFaceDetectInFlight(context, false)
                        runCatching { detector.close() }
                        if (cont.isActive) cont.resume(emptyList())
                    }
                }
            }
            if (detected == null) {
                // Timed out — leave close() to addOnCompleteListener when native task finishes.
                return Triple(emptyList(), 1f, 1f)
            }
            val validFaces = detected.filter { it.boundingBox.width() >= 18 && it.boundingBox.height() >= 18 }
            Triple(validFaces, scaleBackX, scaleBackY)
        } catch (ce: CancellationException) {
            if (!taskStarted) {
                markFaceDetectInFlight(context, false)
                runCatching { detector.close() }
            }
            throw ce
        } catch (_: Throwable) {
            if (!taskStarted) {
                markFaceDetectInFlight(context, false)
                runCatching { detector.close() }
            }
            Triple(emptyList(), 1f, 1f)
        }
    }

    private fun computeEyeRollDeg(face: Face): Float {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        return if (leftEye != null && rightEye != null) {
            val (p1, p2) = if (leftEye.x <= rightEye.x) leftEye to rightEye else rightEye to leftEye
            val dx = (p2.x - p1.x).toDouble()
            val dy = (p2.y - p1.y).toDouble()
            if (abs(dx) > 1.0) Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f) else 0f
        } else {
            (-face.headEulerAngleZ).coerceIn(-25f, 25f)
        }
    }

    private fun computeJawRollDeg(face: Face): Float? {
        val mLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        if (mLeft != null && mRight != null) {
            val (p1, p2) = if (mLeft.x <= mRight.x) mLeft to mRight else mRight to mLeft
            val dx = (p2.x - p1.x).toDouble()
            val dy = (p2.y - p1.y).toDouble()
            if (abs(dx) > 2.0) return Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f)
        }
        val cLeft = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
        val cRight = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position
        if (cLeft != null && cRight != null) {
            val (p1, p2) = if (cLeft.x <= cRight.x) cLeft to cRight else cRight to cLeft
            val dx = (p2.x - p1.x).toDouble()
            val dy = (p2.y - p1.y).toDouble()
            if (abs(dx) > 2.0) return Math.toDegrees(atan2(dy, dx)).toFloat().coerceIn(-25f, 25f)
        }
        return null
    }

    private fun computeEyeCenter(face: Face, bounds: RectF): Pair<Float, Float> {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        return if (leftEye != null && rightEye != null) {
            (leftEye.x + rightEye.x) * 0.5f to (leftEye.y + rightEye.y) * 0.5f
        } else {
            bounds.centerX() to (bounds.top + bounds.height() * 0.40f)
        }
    }

    private fun cropFaceThumbnail(src: Bitmap, bounds: RectF): Bitmap? = runCatching {
        val padX = bounds.width() * 0.32f
        val padTop = bounds.height() * 0.42f
        val padBot = bounds.height() * 0.35f
        val l = (bounds.left - padX).roundToInt().coerceIn(0, src.width - 1)
        val t = (bounds.top - padTop).roundToInt().coerceIn(0, src.height - 1)
        val r = (bounds.right + padX).roundToInt().coerceIn(l + 1, src.width)
        val b = (bounds.bottom + padBot).roundToInt().coerceIn(t + 1, src.height)
        val cropped = Bitmap.createBitmap(src, l, t, r - l, b - t)
        val scaled = Bitmap.createScaledBitmap(cropped, FACE_THUMB_PX, FACE_THUMB_PX, true)
        if (scaled !== cropped && !cropped.isRecycled) cropped.recycle()
        scaled
    }.getOrNull()

    /**
     * Estimates neck/shoulder roll angle and slight head-over-neck lean from the foreground mask
     * directly below the chin. Pure testable math using no external libraries.
     */
    internal fun estimateShoulderAndNeckTilt(
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        faceBounds: RectF
    ): NeckShoulderMetrics {
        if (maskW <= 4 || maskH <= 4 || mask.size < maskW * maskH) {
            return NeckShoulderMetrics(shoulderRollDeg = null, neckLeanDeg = 0f)
        }
        val faceW = faceBounds.width().coerceAtLeast(8f)
        val faceH = faceBounds.height().coerceAtLeast(8f)
        val cx = faceBounds.centerX()
        val yStart = (faceBounds.bottom + faceH * 0.08f).roundToInt().coerceIn(0, maskH - 1)
        val yEnd = (faceBounds.bottom + faceH * 1.15f).roundToInt().coerceIn(yStart, maskH - 1)
        if (yEnd - yStart < 6) {
            return NeckShoulderMetrics(shoulderRollDeg = null, neckLeanDeg = 0f)
        }

        // Measure shoulder silhouette top edge on left & right of neck
        val leftXMin = (cx - faceW * 1.35f).roundToInt().coerceIn(0, maskW - 1)
        val leftXMax = (cx - faceW * 0.50f).roundToInt().coerceIn(leftXMin, maskW - 1)
        val rightXMin = (cx + faceW * 0.50f).roundToInt().coerceIn(0, maskW - 1)
        val rightXMax = (cx + faceW * 1.35f).roundToInt().coerceIn(rightXMin, maskW - 1)

        val leftPts = mutableListOf<Pair<Int, Int>>()
        val rightPts = mutableListOf<Pair<Int, Int>>()
        val step = max(1, (faceW / 24f).roundToInt())

        for (x in leftXMin..leftXMax step step) {
            val topY = findFirstForegroundY(mask, maskW, x, yStart, yEnd)
            if (topY != null && topY > yStart) leftPts.add(x to topY)
        }
        for (x in rightXMin..rightXMax step step) {
            val topY = findFirstForegroundY(mask, maskW, x, yStart, yEnd)
            if (topY != null && topY > yStart) rightPts.add(x to topY)
        }

        val shoulderRoll = if (leftPts.size >= 3 && rightPts.size >= 3) {
            val leftMedX = leftPts.map { it.first }.sorted()[leftPts.size / 2].toDouble()
            val leftMedY = leftPts.map { it.second }.sorted()[leftPts.size / 2].toDouble()
            val rightMedX = rightPts.map { it.first }.sorted()[rightPts.size / 2].toDouble()
            val rightMedY = rightPts.map { it.second }.sorted()[rightPts.size / 2].toDouble()
            val dx = rightMedX - leftMedX
            if (dx > faceW * 0.5) {
                Math.toDegrees(atan2(rightMedY - leftMedY, dx)).toFloat().coerceIn(-20f, 20f)
            } else null
        } else null

        // Measure head-to-neck lateral shift (detects tilted head over a centered neck)
        val neckYMin = (faceBounds.bottom + faceH * 0.04f).roundToInt().coerceIn(0, maskH - 1)
        val neckYMax = (faceBounds.bottom + faceH * 0.34f).roundToInt().coerceIn(neckYMin, maskH - 1)
        val neckXMin = (cx - faceW * 0.65f).roundToInt().coerceIn(0, maskW - 1)
        val neckXMax = (cx + faceW * 0.65f).roundToInt().coerceIn(neckXMin, maskW - 1)
        var sumX = 0.0
        var sumW = 0.0
        for (y in neckYMin..neckYMax step max(1, (neckYMax - neckYMin) / 6)) {
            val off = y * maskW
            for (x in neckXMin..neckXMax step step) {
                val conf = mask[off + x]
                if (conf >= 0.55f) {
                    sumX += x * conf
                    sumW += conf
                }
            }
        }
        val neckLeanDeg = if (sumW > 2.0) {
            val neckCx = (sumX / sumW).toFloat()
            val dx = cx - neckCx
            val dy = faceH * 0.70f
            Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())).toFloat().coerceIn(-8f, 8f)
        } else 0f

        return NeckShoulderMetrics(shoulderRollDeg = shoulderRoll, neckLeanDeg = neckLeanDeg)
    }

    private fun findFirstForegroundY(mask: FloatArray, maskW: Int, x: Int, yStart: Int, yEnd: Int): Int? {
        for (y in yStart..yEnd) {
            if (mask[y * maskW + x] >= 0.55f) return y
        }
        return null
    }

    /**
     * Computes a rock-solid face roll angle strictly from facial geometry (eye line, ML Kit Euler Z,
     * and agreeing jaw line). Excludes noisy shoulder/neck tilt that can make straight portraits crooked,
     * and applies a dead-zone so near-level photos stay completely straight (0°).
     */
    internal fun resolveStableFaceRollDeg(
        eyeRollDeg: Float,
        headEulerRollDeg: Float? = null,
        jawRollDeg: Float? = null,
        deadZoneDeg: Float = 1.8f
    ): Float {
        val eye = eyeRollDeg.coerceIn(-22f, 22f)
        var blended = if (headEulerRollDeg != null && abs(headEulerRollDeg - eye) <= 7f) {
            eye * 0.65f + headEulerRollDeg.coerceIn(-22f, 22f) * 0.35f
        } else {
            eye
        }
        if (jawRollDeg != null && abs(jawRollDeg - blended) <= 6f) {
            blended = blended * 0.80f + jawRollDeg.coerceIn(-22f, 22f) * 0.20f
        }
        val clamped = blended.coerceIn(-18f, 18f)
        return if (abs(clamped) < deadZoneDeg) 0f else clamped
    }

    /**
     * Validates that a segmentation mask is neither empty/all-white nor erasing the detected face.
     */
    internal fun isMaskUsable(
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        faceBounds: RectF?
    ): Boolean = isMaskUsableBounds(
        mask = mask,
        maskW = maskW,
        maskH = maskH,
        faceBounds = faceBounds?.let { FloatBox(it.left, it.top, it.right, it.bottom) }
    )

    internal fun isMaskUsableBounds(
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        faceBounds: FloatBox?
    ): Boolean {
        if (maskW <= 0 || maskH <= 0 || mask.size < maskW * maskH) return false
        val total = maskW * maskH
        val step = max(1, total / 8000)
        var fgCount = 0
        var sampleCount = 0
        var i = 0
        while (i < total) {
            if (mask[i] >= 0.5f) fgCount++
            sampleCount++
            i += step
        }
        if (sampleCount == 0) return false
        val fgRatio = fgCount.toFloat() / sampleCount.toFloat()
        if (fgRatio < 0.06f || fgRatio > 0.96f) return false

        if (faceBounds != null && faceBounds.width > 4f && faceBounds.height > 4f) {
            val insetX = faceBounds.width * 0.2f
            val insetY = faceBounds.height * 0.2f
            val x0 = (faceBounds.left + insetX).roundToInt().coerceIn(0, maskW - 1)
            val y0 = (faceBounds.top + insetY).roundToInt().coerceIn(0, maskH - 1)
            val x1 = (faceBounds.right - insetX).roundToInt().coerceIn(x0, maskW - 1)
            val y1 = (faceBounds.bottom - insetY).roundToInt().coerceIn(y0, maskH - 1)
            val sx = max(1, (x1 - x0) / 10)
            val sy = max(1, (y1 - y0) / 10)
            var sum = 0f
            var cnt = 0
            for (y in y0..y1 step sy) {
                val off = y * maskW
                for (x in x0..x1 step sx) {
                    sum += mask[off + x]
                    cnt++
                }
            }
            if (cnt > 0 && (sum / cnt) < 0.25f) return false
        }
        return true
    }

    /**
     * Fast offline fallback portrait background remover using border-seeded flood-fill with
     * inner face & torso protection so white shirts/faces stay solid against plain walls.
     */
    private fun buildFallbackPortraitMask(
        src: Bitmap,
        faceBounds: RectF?
    ): Triple<FloatArray, Int, Int>? {
        val w = src.width
        val h = src.height
        if (w < 24 || h < 24 || src.isRecycled) return null
        val maxGridSide = 260
        val longest = max(w, h)
        val scale = if (longest > maxGridSide) maxGridSide.toFloat() / longest.toFloat() else 1f
        val gw = (w * scale).roundToInt().coerceAtLeast(24)
        val gh = (h * scale).roundToInt().coerceAtLeast(24)
        val small = runCatching { Bitmap.createScaledBitmap(src, gw, gh, true) }.getOrNull() ?: return null
        val pixels = IntArray(gw * gh)
        try {
            small.getPixels(pixels, 0, gw, 0, 0, gw, gh)
        } catch (_: Throwable) {
            if (small !== src && !small.isRecycled) small.recycle()
            return null
        }
        if (small !== src && !small.isRecycled) small.recycle()

        val scaledFace = faceBounds?.let {
            RectF(it.left * (gw.toFloat() / w), it.top * (gh.toFloat() / h), it.right * (gw.toFloat() / w), it.bottom * (gh.toFloat() / h))
        }
        val mask = computeFallbackPortraitMaskForPixels(pixels, gw, gh, scaledFace) ?: return null
        return Triple(mask, gw, gh)
    }

    internal fun computeFallbackPortraitMaskForPixels(
        pixels: IntArray,
        w: Int,
        h: Int,
        faceBounds: RectF?
    ): FloatArray? = computeFallbackPortraitMaskForBounds(
        pixels = pixels,
        w = w,
        h = h,
        faceBounds = faceBounds?.let { FloatBox(it.left, it.top, it.right, it.bottom) }
    )

    internal fun computeFallbackPortraitMaskForBounds(
        pixels: IntArray,
        w: Int,
        h: Int,
        faceBounds: FloatBox?
    ): FloatArray? {
        if (w < 12 || h < 12 || pixels.size < w * h) return null
        val total = w * h

        // Precompute perceptual YCbCr channels (flat primitive arrays: fast, zero boxing)
        val pxY = FloatArray(total)
        val pxCb = FloatArray(total)
        val pxCr = FloatArray(total)
        for (i in 0 until total) {
            val px = pixels[i]
            val r = ((px shr 16) and 0xFF).toFloat()
            val g = ((px shr 8) and 0xFF).toFloat()
            val b = (px and 0xFF).toFloat()
            val yVal = 0.299f * r + 0.587f * g + 0.114f * b
            pxY[i] = yVal
            pxCb[i] = (b - yVal) * 0.564f + 128f
            pxCr[i] = (r - yVal) * 0.713f + 128f
        }

        // Geometric anchors from detected face (or centered portrait defaults)
        val rawFaceW = (faceBounds?.width ?: (w * 0.30f)).coerceAtLeast(6f)
        val rawFaceH = (faceBounds?.height ?: (h * 0.32f)).coerceAtLeast(6f)
        val fCx = faceBounds?.centerX ?: (w * 0.5f)
        val fCy = (faceBounds?.centerY ?: (h * 0.37f)) + rawFaceH * 0.04f
        val faceTop = faceBounds?.top ?: (fCy - rawFaceH * 0.5f)
        val faceBottom = faceBounds?.bottom ?: (fCy + rawFaceH * 0.5f)
        val fRx = (rawFaceW * 0.30f).coerceAtLeast(3f)
        val fRy = (rawFaceH * 0.36f).coerceAtLeast(3f)
        val shoulderLineY = faceBottom + rawFaceH * 0.30f

        // Tight inner face core & narrow inner chest strip ONLY so wall beside hair, ears,
        // cheeks, and neck is never trapped inside a giant oval.
        val isProtected = BooleanArray(total)
        for (y in 0 until h) {
            val rowOff = y * w
            val inTorsoBand = y > (fCy + fRy * 1.85f) && y < h
            for (x in 0 until w) {
                val dx = (x - fCx) / fRx
                val dy = (y - fCy) / fRy
                val inInnerFace = (dx * dx + dy * dy) <= 1.0f
                val inInnerChest = inTorsoBand && abs(x - fCx) <= rawFaceW * 0.24f
                if (inInnerFace || inInnerChest) {
                    isProtected[rowOff + x] = true
                }
            }
        }

        // --- Stage 1: Foreground Appearance Models (Skin, Hair, Shirt/Torso) ---
        var hasSkin = false
        var skinY = 0f
        var skinCb = 128f
        var skinCr = 128f
        run {
            val sx0 = (fCx - rawFaceW * 0.24f).roundToInt().coerceIn(0, w - 1)
            val sx1 = (fCx + rawFaceW * 0.24f).roundToInt().coerceIn(sx0, w - 1)
            val sy0 = (fCy - rawFaceH * 0.08f).roundToInt().coerceIn(0, h - 1)
            val sy1 = (fCy + rawFaceH * 0.30f).roundToInt().coerceIn(sy0, h - 1)
            val skinIdxs = IntArray(((sx1 - sx0) + 1) * ((sy1 - sy0) + 1))
            var n = 0
            for (y in sy0..sy1) {
                val off = y * w
                for (x in sx0..sx1) {
                    val idx = off + x
                    skinIdxs[n++] = idx
                }
            }
            if (n >= 4) {
                val ys = FloatArray(n) { pxY[skinIdxs[it]] }
                val cbs = FloatArray(n) { pxCb[skinIdxs[it]] }
                val crs = FloatArray(n) { pxCr[skinIdxs[it]] }
                ys.sort()
                val loLuma = ys[(n * 0.20f).toInt().coerceIn(0, n - 1)]
                val hiLuma = ys[(n * 0.90f).toInt().coerceIn(0, n - 1)]
                var sumY = 0f
                var sumCb = 0f
                var sumCr = 0f
                var cnt = 0
                for (i in 0 until n) {
                    val idx = skinIdxs[i]
                    val l = pxY[idx]
                    if (l >= loLuma && l <= hiLuma) {
                        sumY += l
                        sumCb += pxCb[idx]
                        sumCr += pxCr[idx]
                        cnt++
                    }
                }
                if (cnt > 0) {
                    hasSkin = true
                    skinY = sumY / cnt
                    skinCb = sumCb / cnt
                    skinCr = sumCr / cnt
                } else {
                    cbs.sort()
                    crs.sort()
                    hasSkin = true
                    skinY = ys[n / 2]
                    skinCb = cbs[n / 2]
                    skinCr = crs[n / 2]
                }
            }
        }

        var hasHair = false
        var hairY = 0f
        var hairCb = 128f
        var hairCr = 128f
        run {
            val hx0 = (fCx - rawFaceW * 0.34f).roundToInt().coerceIn(0, w - 1)
            val hx1 = (fCx + rawFaceW * 0.34f).roundToInt().coerceIn(hx0, w - 1)
            val hy0 = (faceTop - rawFaceH * 0.32f).roundToInt().coerceIn(0, h - 1)
            val hy1 = (faceTop + rawFaceH * 0.16f).roundToInt().coerceIn(hy0, h - 1)
            val darkCap = if (hasSkin) min(skinY - 20f, 120f).coerceAtLeast(55f) else 95f
            var sumY = 0f
            var sumCb = 0f
            var sumCr = 0f
            var cnt = 0
            for (y in hy0..hy1) {
                val off = y * w
                for (x in hx0..hx1) {
                    val idx = off + x
                    val l = pxY[idx]
                    if (l <= darkCap) {
                        sumY += l
                        sumCb += pxCb[idx]
                        sumCr += pxCr[idx]
                        cnt++
                    }
                }
            }
            if (cnt >= 4) {
                hasHair = true
                hairY = sumY / cnt
                hairCb = sumCb / cnt
                hairCr = sumCr / cnt
            }
        }

        // Up to 2 dominant torso/shirt clusters (handles uniform + collar/tie/stripes)
        val maxShirtClusters = 4
        val shirtCY = FloatArray(maxShirtClusters)
        val shirtCCb = FloatArray(maxShirtClusters)
        val shirtCCr = FloatArray(maxShirtClusters)
        val shirtCCnt = IntArray(maxShirtClusters)
        var shirtClusterCount = 0
        run {
            val tx0 = (fCx - rawFaceW * 0.44f).roundToInt().coerceIn(0, w - 1)
            val tx1 = (fCx + rawFaceW * 0.44f).roundToInt().coerceIn(tx0, w - 1)
            val ty0 = (shoulderLineY + rawFaceH * 0.10f).roundToInt().coerceIn(0, h - 1)
            val ty1 = (faceBottom + rawFaceH * 1.55f).roundToInt().coerceIn(ty0, h - 1)
            var totalChest = 0
            val sStep = max(1, min(tx1 - tx0, ty1 - ty0) / 18)
            for (y in ty0..ty1 step sStep) {
                val off = y * w
                for (x in tx0..tx1 step sStep) {
                    val idx = off + x
                    val yv = pxY[idx]
                    val cbv = pxCb[idx]
                    val crv = pxCr[idx]
                    totalChest++
                    var bestK = -1
                    var bestD = 26f
                    for (k in 0 until shirtClusterCount) {
                        val d = perceptualYCbCrDist(yv, cbv, crv, shirtCY[k], shirtCCb[k], shirtCCr[k])
                        if (d < bestD) {
                            bestD = d
                            bestK = k
                        }
                    }
                    if (bestK >= 0) {
                        val c = shirtCCnt[bestK].toFloat()
                        val nc = c + 1f
                        shirtCY[bestK] = (shirtCY[bestK] * c + yv) / nc
                        shirtCCb[bestK] = (shirtCCb[bestK] * c + cbv) / nc
                        shirtCCr[bestK] = (shirtCCr[bestK] * c + crv) / nc
                        shirtCCnt[bestK]++
                    } else if (shirtClusterCount < maxShirtClusters) {
                        val k = shirtClusterCount++
                        shirtCY[k] = yv
                        shirtCCb[k] = cbv
                        shirtCCr[k] = crv
                        shirtCCnt[k] = 1
                    }
                }
            }
            // Keep only top 2 well-supported shirt clusters
            val minShirtSupport = max(3, (totalChest * 0.12f).roundToInt())
            var keep = 0
            // Simple selection sort descending by count
            for (i in 0 until shirtClusterCount) {
                var best = i
                for (j in i + 1 until shirtClusterCount) {
                    if (shirtCCnt[j] > shirtCCnt[best]) best = j
                }
                if (best != i) {
                    val ty = shirtCY[i]; shirtCY[i] = shirtCY[best]; shirtCY[best] = ty
                    val tcb = shirtCCb[i]; shirtCCb[i] = shirtCCb[best]; shirtCCb[best] = tcb
                    val tcr = shirtCCr[i]; shirtCCr[i] = shirtCCr[best]; shirtCCr[best] = tcr
                    val tc = shirtCCnt[i]; shirtCCnt[i] = shirtCCnt[best]; shirtCCnt[best] = tc
                }
                if (i < 2 && shirtCCnt[i] >= minShirtSupport) keep++
            }
            shirtClusterCount = keep
        }

        // --- Stage 2: Multi-Cluster Background Palette (Top, Left, Right + Upper Corners) ---
        val topRows = max(2, (h * 0.06f).roundToInt())
        val sideCols = max(2, (w * 0.055f).roundToInt())
        val sideMaxY = (shoulderLineY + rawFaceH * 0.35f)
            .roundToInt()
            .coerceIn((h * 0.48f).roundToInt(), (h * 0.80f).roundToInt())
            .coerceAtMost(h)
        val cornerMaxY = (h * 0.24f).roundToInt().coerceIn(topRows, sideMaxY)
        val cornerW = (w * 0.16f).roundToInt().coerceIn(sideCols, w / 3)

        val maxSampleCap = (w * topRows + sideMaxY * sideCols * 2 + cornerMaxY * cornerW * 2).coerceAtLeast(64)
        val sampY = FloatArray(maxSampleCap)
        val sampCb = FloatArray(maxSampleCap)
        val sampCr = FloatArray(maxSampleCap)
        val sampZone = ByteArray(maxSampleCap) // 0=left, 1=top, 2=right
        var sampCount = 0

        fun addSample(x: Int, y: Int, zone: Byte) {
            if (sampCount >= maxSampleCap) return
            val idx = y * w + x
            sampY[sampCount] = pxY[idx]
            sampCb[sampCount] = pxCb[idx]
            sampCr[sampCount] = pxCr[idx]
            sampZone[sampCount] = zone
            sampCount++
        }

        val xTopStep = max(1, w / 110)
        for (y in 0 until topRows) {
            for (x in 0 until w step xTopStep) {
                // Avoid sampling hair/head if the top of the head is right up against the frame top
                if (faceTop < topRows * 2.5f && abs(x - fCx) < rawFaceW * 0.28f) continue
                addSample(x, y, 1)
            }
        }
        val ySideStep = max(1, sideMaxY / 85)
        for (y in topRows until sideMaxY step ySideStep) {
            for (x in 0 until sideCols) {
                addSample(x, y, 0)
            }
            for (x in (w - sideCols) until w) {
                addSample(x, y, 2)
            }
        }
        // Upper-left & upper-right corner pockets capture peeling paint/secondary wall tones cleanly
        val cStep = max(2, min(cornerW, cornerMaxY) / 14)
        for (y in topRows until cornerMaxY step cStep) {
            for (x in sideCols until cornerW step cStep) {
                if (abs(x - fCx) < rawFaceW * 0.58f && y > faceTop - rawFaceH * 0.35f) continue
                addSample(x, y, 0)
            }
            for (x in (w - cornerW) until (w - sideCols) step cStep) {
                if (abs(x - fCx) < rawFaceW * 0.58f && y > faceTop - rawFaceH * 0.35f) continue
                addSample(x, y, 2)
            }
        }
        if (sampCount == 0) return null

        // Online leader clustering (captures two-toned peeling walls, teal + white, stains, gradients)
        val maxBgClusters = 12
        val mergeRadius = 24f
        val bgCY = FloatArray(maxBgClusters)
        val bgCCb = FloatArray(maxBgClusters)
        val bgCCr = FloatArray(maxBgClusters)
        val bgCCnt = IntArray(maxBgClusters)
        val bgZoneL = IntArray(maxBgClusters)
        val bgZoneT = IntArray(maxBgClusters)
        val bgZoneR = IntArray(maxBgClusters)
        var bgClusterCount = 0

        for (i in 0 until sampCount) {
            val yv = sampY[i]
            val cbv = sampCb[i]
            val crv = sampCr[i]
            val z = sampZone[i]
            var bestK = -1
            var bestD = mergeRadius
            for (k in 0 until bgClusterCount) {
                val d = perceptualYCbCrDist(yv, cbv, crv, bgCY[k], bgCCb[k], bgCCr[k])
                if (d < bestD) {
                    bestD = d
                    bestK = k
                }
            }
            if (bestK >= 0) {
                val c = bgCCnt[bestK].toFloat()
                val nc = c + 1f
                bgCY[bestK] = (bgCY[bestK] * c + yv) / nc
                bgCCb[bestK] = (bgCCb[bestK] * c + cbv) / nc
                bgCCr[bestK] = (bgCCr[bestK] * c + crv) / nc
                bgCCnt[bestK]++
                when (z.toInt()) {
                    0 -> bgZoneL[bestK]++
                    1 -> bgZoneT[bestK]++
                    else -> bgZoneR[bestK]++
                }
            } else if (bgClusterCount < maxBgClusters) {
                val k = bgClusterCount++
                bgCY[k] = yv
                bgCCb[k] = cbv
                bgCCr[k] = crv
                bgCCnt[k] = 1
                when (z.toInt()) {
                    0 -> bgZoneL[k] = 1
                    1 -> bgZoneT[k] = 1
                    else -> bgZoneR[k] = 1
                }
            }
        }

        // Refinement pass: reassign samples to nearest centroid to stabilize cluster means
        if (bgClusterCount > 1) {
            val rSumY = FloatArray(bgClusterCount)
            val rSumCb = FloatArray(bgClusterCount)
            val rSumCr = FloatArray(bgClusterCount)
            val rCnt = IntArray(bgClusterCount)
            val rL = IntArray(bgClusterCount)
            val rT = IntArray(bgClusterCount)
            val rR = IntArray(bgClusterCount)
            for (i in 0 until sampCount) {
                val yv = sampY[i]
                val cbv = sampCb[i]
                val crv = sampCr[i]
                var bestK = 0
                var bestD = Float.MAX_VALUE
                for (k in 0 until bgClusterCount) {
                    val d = perceptualYCbCrDist(yv, cbv, crv, bgCY[k], bgCCb[k], bgCCr[k])
                    if (d < bestD) {
                        bestD = d
                        bestK = k
                    }
                }
                rSumY[bestK] += yv
                rSumCb[bestK] += cbv
                rSumCr[bestK] += crv
                rCnt[bestK]++
                when (sampZone[i].toInt()) {
                    0 -> rL[bestK]++
                    1 -> rT[bestK]++
                    else -> rR[bestK]++
                }
            }
            for (k in 0 until bgClusterCount) {
                if (rCnt[k] > 0) {
                    bgCY[k] = rSumY[k] / rCnt[k]
                    bgCCb[k] = rSumCb[k] / rCnt[k]
                    bgCCr[k] = rSumCr[k] / rCnt[k]
                    bgCCnt[k] = rCnt[k]
                    bgZoneL[k] = rL[k]
                    bgZoneT[k] = rT[k]
                    bgZoneR[k] = rR[k]
                }
            }
        }

        // Filter out tiny noise clusters and minor shoulder-bleed clusters on side edges
        val minBgSupport = max(2, sampCount / 80)
        val filteredCount = run {
            var dst = 0
            for (k in 0 until bgClusterCount) {
                if (bgCCnt[k] < minBgSupport) continue
                var closeToShirt = false
                for (s in 0 until shirtClusterCount) {
                    if (perceptualYCbCrDist(bgCY[k], bgCCb[k], bgCCr[k], shirtCY[s], shirtCCb[s], shirtCCr[s]) < 30f) {
                        closeToShirt = true
                        break
                    }
                }
                // Drop low-support side-edge cluster that looks just like the student's shirt
                if (closeToShirt && bgZoneT[k] == 0 && bgCCnt[k] < (sampCount * 0.08f).roundToInt()) {
                    continue
                }
                if (dst != k) {
                    bgCY[dst] = bgCY[k]
                    bgCCb[dst] = bgCCb[k]
                    bgCCr[dst] = bgCCr[k]
                    bgCCnt[dst] = bgCCnt[k]
                    bgZoneL[dst] = bgZoneL[k]
                    bgZoneT[dst] = bgZoneT[k]
                    bgZoneR[dst] = bgZoneR[k]
                }
                dst++
            }
            dst
        }
        if (filteredCount > 0) bgClusterCount = filteredCount

        // Sort background clusters descending by support so top wall tones are indices 0..3
        for (i in 0 until bgClusterCount) {
            var best = i
            for (j in i + 1 until bgClusterCount) {
                if (bgCCnt[j] > bgCCnt[best]) best = j
            }
            if (best != i) {
                val ty = bgCY[i]; bgCY[i] = bgCY[best]; bgCY[best] = ty
                val tcb = bgCCb[i]; bgCCb[i] = bgCCb[best]; bgCCb[best] = tcb
                val tcr = bgCCr[i]; bgCCr[i] = bgCCr[best]; bgCCr[best] = tcr
                val tc = bgCCnt[i]; bgCCnt[i] = bgCCnt[best]; bgCCnt[best] = tc
                val tl = bgZoneL[i]; bgZoneL[i] = bgZoneL[best]; bgZoneL[best] = tl
                val tt = bgZoneT[i]; bgZoneT[i] = bgZoneT[best]; bgZoneT[best] = tt
                val tr = bgZoneR[i]; bgZoneR[i] = bgZoneR[best]; bgZoneR[best] = tr
            }
        }

        // Measure intra-cluster wall noise spread (75th percentile distance to nearest cluster)
        val intraDists = FloatArray(sampCount)
        for (i in 0 until sampCount) {
            var bestD = Float.MAX_VALUE
            for (k in 0 until bgClusterCount) {
                val d = perceptualYCbCrDist(sampY[i], sampCb[i], sampCr[i], bgCY[k], bgCCb[k], bgCCr[k])
                if (d < bestD) bestD = d
            }
            intraDists[i] = bestD
        }
        intraDists.sort()
        val intraSpread = intraDists[((sampCount - 1) * 3) / 4].coerceIn(6f, 26f)

        // Distinguish unambiguously non-person wall colors (e.g. turquoise/teal vs skin & magenta)
        val bgDistinctFromFg = BooleanArray(bgClusterCount)
        var shirtSimilarToBg = false
        for (k in 0 until bgClusterCount) {
            var minFgD = Float.MAX_VALUE
            if (hasSkin) {
                minFgD = min(minFgD, perceptualYCbCrDist(bgCY[k], bgCCb[k], bgCCr[k], skinY, skinCb, skinCr))
            }
            if (hasHair) {
                minFgD = min(minFgD, perceptualYCbCrDist(bgCY[k], bgCCb[k], bgCCr[k], hairY, hairCb, hairCr))
            }
            for (s in 0 until shirtClusterCount) {
                val sd = perceptualYCbCrDist(bgCY[k], bgCCb[k], bgCCr[k], shirtCY[s], shirtCCb[s], shirtCCr[s])
                if (sd < 38f) shirtSimilarToBg = true
                minFgD = min(minFgD, sd)
            }
            // Also guard pure neutral whites if they could appear as headband/eye highlight next to dark hair
            bgDistinctFromFg[k] = minFgD >= 46f
        }

        // Build unit chroma vectors for dominant wall hues that are strictly distinct from skin, hair, and shirt.
        // This catches shaded/pale variations of a colored wall (e.g. teal behind neck or inside shoulder-strap loops)
        // without risking false positives when a student wears a uniform matching the wall color.
        val maxHueVecs = 4
        val hueUCb = FloatArray(maxHueVecs)
        val hueUCr = FloatArray(maxHueVecs)
        val hueY = FloatArray(maxHueVecs)
        var hueVecCount = 0
        val minHueSupport = max(3, sampCount / 25)
        for (k in 0 until bgClusterCount) {
            if (hueVecCount >= maxHueVecs) break
            if (!bgDistinctFromFg[k] || bgCCnt[k] < minHueSupport) continue
            val dcb = bgCCb[k] - 128f
            val dcr = bgCCr[k] - 128f
            val chroma = sqrt(dcb * dcb + dcr * dcr)
            if (chroma < 14f) continue
            val ucb = dcb / chroma
            val ucr = dcr / chroma
            // Safety: verify no foreground prototype shares this hue direction
            var conflictsFg = false
            if (hasSkin) {
                val scb = skinCb - 128f
                val scr = skinCr - 128f
                val sc = sqrt(scb * scb + scr * scr)
                if (sc >= 10f && (scb * ucb + scr * ucr) / sc >= 0.35f) conflictsFg = true
            }
            if (!conflictsFg && hasHair) {
                val hcb = hairCb - 128f
                val hcr = hairCr - 128f
                val hc = sqrt(hcb * hcb + hcr * hcr)
                if (hc >= 10f && (hcb * ucb + hcr * ucr) / hc >= 0.35f) conflictsFg = true
            }
            if (!conflictsFg) {
                for (s in 0 until shirtClusterCount) {
                    val tcb = shirtCCb[s] - 128f
                    val tcr = shirtCCr[s] - 128f
                    val tc = sqrt(tcb * tcb + tcr * tcr)
                    if (tc >= 10f && (tcb * ucb + tcr * ucr) / tc >= 0.35f) {
                        conflictsFg = true
                        break
                    }
                }
            }
            if (!conflictsFg) {
                hueUCb[hueVecCount] = ucb
                hueUCr[hueVecCount] = ucr
                hueY[hueVecCount] = bgCY[k]
                hueVecCount++
            }
        }

        // Precompute zone-affinity weights per cluster (0..1)
        val bgFracL = FloatArray(bgClusterCount) { k -> bgZoneL[k].toFloat() / max(1, bgCCnt[k]).toFloat() }
        val bgFracT = FloatArray(bgClusterCount) { k -> bgZoneT[k].toFloat() / max(1, bgCCnt[k]).toFloat() }
        val bgFracR = FloatArray(bgClusterCount) { k -> bgZoneR[k].toFloat() / max(1, bgCCnt[k]).toFloat() }

        // Pairs of top distinct wall clusters for peeling-paint blend interpolation (e.g. white plaster <-> teal)
        val topMixCount = min(4, bgClusterCount)

        // Adaptive tolerances driven by intra-cluster spread (NOT single-wall spread!)
        val bgStrongTol = (28f + intraSpread * 1.15f).coerceIn(30f, 52f)
        val bgLooseTol = (42f + intraSpread * 1.45f).coerceIn(44f, 70f)
        val stepTol = (24f + intraSpread * 0.75f).coerceIn(24f, 44f)
        val belowShoulderTol = if (shirtSimilarToBg) bgStrongTol * 0.62f else bgStrongTol * 0.86f
        val belowShoulderStepTol = if (shirtSimilarToBg) stepTol * 0.58f else stepTol * 0.78f
        val hairLumaFloor = if (hasHair) max(64f, hairY + 18f) else 64f

        // --- Stage 3: Precompute Per-Pixel Background & Foreground Distances ---
        val dBgArr = FloatArray(total)
        val dFgArr = FloatArray(total)
        val dShirtArr = FloatArray(total)
        val bgIsDistinct = BooleanArray(total)
        val sameDistinctWallHue = BooleanArray(total)
        val invW = 1f / w.toFloat()
        val invH = 1f / h.toFloat()

        for (y in 0 until h) {
            val rowOff = y * w
            val yNorm = y * invH
            val inSkinY = y >= faceTop - rawFaceH * 0.14f && y <= shoulderLineY + rawFaceH * 0.18f
            val inHairY = y >= faceTop - rawFaceH * 0.44f && y <= shoulderLineY + rawFaceH * 0.40f
            val inShirtY = y >= faceBottom + rawFaceH * 0.10f
            val torsoHalfW = if (inShirtY) {
                val t = ((y - faceBottom) / (rawFaceH * 1.25f)).coerceIn(0f, 1f)
                rawFaceW * (0.55f + 1.30f * t)
            } else 0f

            for (x in 0 until w) {
                val idx = rowOff + x
                val yv = pxY[idx]
                val cbv = pxCb[idx]
                val crv = pxCr[idx]
                val xNorm = x * invW

                // Best background cluster distance (with gentle spatial zone bonus)
                var bestBg = Float.MAX_VALUE
                var bestDistinct = false
                for (k in 0 until bgClusterCount) {
                    val rawD = perceptualYCbCrDist(yv, cbv, crv, bgCY[k], bgCCb[k], bgCCr[k])
                    val zoneMatch =
                        bgFracL[k] * (1f - xNorm).coerceIn(0f, 1f) +
                        bgFracR[k] * xNorm.coerceIn(0f, 1f) +
                        bgFracT[k] * (1f - yNorm).coerceIn(0f, 1f)
                    val effD = (rawD - zoneMatch * 7f).coerceAtLeast(0f)
                    if (effD < bestBg) {
                        bestBg = effD
                        bestDistinct = bgDistinctFromFg[k]
                    }
                }
                // Peeling-wall seam interpolation between top distinct background clusters
                if (bestBg > 18f && topMixCount >= 2) {
                    for (a in 0 until topMixCount) {
                        for (b in (a + 1) until topMixCount) {
                            if (!bgDistinctFromFg[a] && !bgDistinctFromFg[b]) continue
                            val segD = segmentYCbCrDist(
                                yv, cbv, crv,
                                bgCY[a], bgCCb[a], bgCCr[a],
                                bgCY[b], bgCCb[b], bgCCr[b]
                            )
                            if (segD < bestBg) {
                                bestBg = segD
                                bestDistinct = bgDistinctFromFg[a] && bgDistinctFromFg[b]
                            }
                        }
                    }
                }
                // Hue-direction affinity for shaded/pale variations of a distinct chromatic wall color
                var matchesWallHue = false
                if (hueVecCount > 0 && yv >= hairLumaFloor) {
                    val pcb = cbv - 128f
                    val pcr = crv - 128f
                    val pChroma = sqrt(pcb * pcb + pcr * pcr)
                    if (pChroma >= 7.5f) {
                        for (hIdx in 0 until hueVecCount) {
                            val cos = (pcb * hueUCb[hIdx] + pcr * hueUCr[hIdx]) / pChroma
                            if (cos >= 0.86f) {
                                matchesWallHue = true
                                bestDistinct = true
                                val effHueD = (1f - cos) * 45f + abs(yv - hueY[hIdx]) * 0.25f
                                if (effHueD < bestBg) bestBg = effHueD
                            }
                        }
                    }
                }
                dBgArr[idx] = bestBg
                bgIsDistinct[idx] = bestDistinct
                sameDistinctWallHue[idx] = matchesWallHue

                // Spatially gated foreground distance (prevents corner stains/beams matching skin or hair)
                var bestFg = 160f
                val absDx = abs(x - fCx)
                if (hasSkin && inSkinY) {
                    val maxSkinDx = if (y > faceBottom - rawFaceH * 0.04f) rawFaceW * 0.34f else rawFaceW * 0.58f
                    if (absDx <= maxSkinDx) {
                        bestFg = min(bestFg, perceptualYCbCrDist(yv, cbv, crv, skinY, skinCb, skinCr))
                    }
                }
                if (hasHair && inHairY) {
                    val maxHairDx = if (y > fCy) rawFaceW * 0.78f else rawFaceW * 0.68f
                    if (absDx <= maxHairDx) {
                        bestFg = min(bestFg, perceptualYCbCrDist(yv, cbv, crv, hairY, hairCb, hairCr))
                    }
                }
                var bestShirt = 160f
                if (shirtClusterCount > 0 && inShirtY && absDx <= torsoHalfW) {
                    for (s in 0 until shirtClusterCount) {
                        bestShirt = min(bestShirt, perceptualYCbCrDist(yv, cbv, crv, shirtCY[s], shirtCCb[s], shirtCCr[s]))
                    }
                    bestFg = min(bestFg, bestShirt)
                }
                dShirtArr[idx] = bestShirt
                dFgArr[idx] = bestFg
            }
        }

        // --- Stage 4: Multi-Cluster Border-Seeded Competitive Flood Fill ---
        val isBg = BooleanArray(total)
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var qHead = 0
        var qTail = 0
        val seedMaxY = (h * 0.86f).roundToInt().coerceIn(topRows, h)

        fun trySeed(idx: Int) {
            if (idx !in 0 until total || visited[idx] || isProtected[idx]) return
            val db = dBgArr[idx]
            val df = dFgArr[idx]
            val seedOk = db <= bgStrongTol * 1.35f || (db <= bgLooseTol && db + 14f < df)
            if (seedOk) {
                visited[idx] = true
                isBg[idx] = true
                if (qTail < total) queue[qTail++] = idx
            }
        }
        for (x in 0 until w) trySeed(x)
        for (y in 0 until seedMaxY) {
            trySeed(y * w)
            trySeed(y * w + (w - 1))
        }

        val dirs = intArrayOf(-1, 1, -w, w)
        while (qHead < qTail) {
            val cur = queue[qHead++]
            val cx = cur % w
            val cy = pxY[cur]
            val ccb = pxCb[cur]
            val ccr = pxCr[cur]

            for (d in dirs) {
                val n = cur + d
                if (n < 0 || n >= total || visited[n] || isProtected[n]) continue
                if (d == -1 && cx == 0) continue
                if (d == 1 && cx == w - 1) continue
                val ny = n / w
                if (ny >= h) continue

                val db = dBgArr[n]
                val df = dFgArr[n]
                val dLocal = perceptualYCbCrDist(pxY[n], pxCb[n], pxCr[n], cy, ccb, ccr)
                val belowShoulders = ny > shoulderLineY

                val accept = if (belowShoulders) {
                    val nx = n % w
                    val ds = dShirtArr[n]
                    if (shirtClusterCount > 0 && ds <= 30f && ds + 6f < db && !bgIsDistinct[n]) {
                        false
                    } else if (shirtSimilarToBg && abs(nx - fCx) <= rawFaceW * 1.15f && ds <= 32f) {
                        db <= belowShoulderTol * 0.78f && dLocal <= belowShoulderStepTol * 0.78f
                    } else if (sameDistinctWallHue[n]) {
                        db + 8f < df
                    } else if (bgIsDistinct[n]) {
                        // Clearly non-person wall color right beside shoulders/arms (e.g. teal wall vs magenta shirt)
                        db <= bgStrongTol && db + 10f < df
                    } else {
                        (db <= belowShoulderTol && db + 8f < df) ||
                            (db <= belowShoulderTol * 1.25f && dLocal <= belowShoulderStepTol && db + 14f < df)
                    }
                } else {
                    // Above shoulders: allow seamless crossing across peeling seams between distinct wall clusters!
                    (sameDistinctWallHue[n] && db + 8f < df) ||
                        (db <= bgStrongTol && db + 10f < df) ||
                        (bgIsDistinct[n] && db <= bgLooseTol && db + 18f < df) ||
                        (db <= bgLooseTol && dLocal <= stepTol && db + 12f < df)
                }

                if (accept) {
                    visited[n] = true
                    isBg[n] = true
                    if (qTail < total) queue[qTail++] = n
                }
            }
        }

        // --- Stage 5: Clear Detached Unambiguous Wall Pockets (e.g. teal inside shoulder straps & neck gap) ---
        val headClearRx = (rawFaceW * 0.40f).coerceAtLeast(4f)
        val headClearRy = (rawFaceH * 0.46f).coerceAtLeast(4f)
        for (y in 0 until h) {
            val rowOff = y * w
            val dy = (y - fCy) / headClearRy
            for (x in 0 until w) {
                val idx = rowOff + x
                if (isBg[idx] || isProtected[idx]) continue
                if (!bgIsDistinct[idx]) continue
                val dx = (x - fCx) / headClearRx
                if (dx * dx + dy * dy <= 1.0f) continue
                val clearByHue = sameDistinctWallHue[idx] && dBgArr[idx] + 10f < dFgArr[idx]
                val clearByColor = dBgArr[idx] <= bgStrongTol * 0.92f && dBgArr[idx] + 30f < dFgArr[idx]
                if (clearByHue || clearByColor) {
                    isBg[idx] = true
                }
            }
        }

        // --- Stage 6: Connected-Component Cleanup (Remove floating stains/wood bars/wall islands) ---
        run {
            val ccVisited = BooleanArray(total)
            val compQueue = IntArray(total)
            val minKeepArea = (total * 0.18f).roundToInt()
            for (start in 0 until total) {
                if (isBg[start] || ccVisited[start]) continue
                var ch = 0
                var ct = 0
                var hasProtectedPixel = false
                var touchesBottom = false
                ccVisited[start] = true
                compQueue[ct++] = start
                while (ch < ct) {
                    val cur = compQueue[ch++]
                    if (isProtected[cur]) hasProtectedPixel = true
                    val cx = cur % w
                    val cy = cur / w
                    if (cy >= h - 2) touchesBottom = true
                    for (d in dirs) {
                        val n = cur + d
                        if (n < 0 || n >= total || isBg[n] || ccVisited[n]) continue
                        if (d == -1 && cx == 0) continue
                        if (d == 1 && cx == w - 1) continue
                        ccVisited[n] = true
                        compQueue[ct++] = n
                    }
                }
                // Drop floating wall debris/stains disconnected from the person
                val keepComponent = hasProtectedPixel || (touchesBottom && ct >= minKeepArea)
                if (!keepComponent) {
                    for (i in 0 until ct) {
                        isBg[compQueue[i]] = true
                    }
                }
            }
        }

        // --- Stage 7: Trim 1px anti-aliased wall-colored fringe around hair, ears, and shoulders ---
        val trimmedBg = isBg.copyOf()
        for (y in 1 until h - 1) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val idx = rowOff + x
                if (isBg[idx] || isProtected[idx]) continue
                var bgNeighbors = 0
                if (isBg[idx - 1]) bgNeighbors++
                if (isBg[idx + 1]) bgNeighbors++
                if (isBg[idx - w]) bgNeighbors++
                if (isBg[idx + w]) bgNeighbors++
                if (bgNeighbors == 0) continue

                val db = dBgArr[idx]
                val df = dFgArr[idx]
                val fringeLimit = if (bgNeighbors >= 2) bgLooseTol * 1.15f else bgStrongTol * 1.12f
                if (sameDistinctWallHue[idx] && db + 4f < df) {
                    trimmedBg[idx] = true
                } else if (db <= fringeLimit && db + 6f < df) {
                    trimmedBg[idx] = true
                }
            }
        }
        // Second tight chromatic-hue halo pass removes 2px cyan/teal bleed along ears & shoulder straps
        if (hueVecCount > 0) {
            val pass2 = trimmedBg.copyOf()
            for (y in 1 until h - 1) {
                val rowOff = y * w
                for (x in 1 until w - 1) {
                    val idx = rowOff + x
                    if (trimmedBg[idx] || isProtected[idx] || !sameDistinctWallHue[idx]) continue
                    if (trimmedBg[idx - 1] || trimmedBg[idx + 1] || trimmedBg[idx - w] || trimmedBg[idx + w]) {
                        if (dBgArr[idx] + 6f < dFgArr[idx]) pass2[idx] = true
                    }
                }
            }
            pass2.copyInto(trimmedBg)
        }

        // Convert to soft float foreground mask with 1-pass 3x3 box blur for crisp, natural edges
        val rawMask = FloatArray(total) { idx -> if (trimmedBg[idx]) 0f else 1f }
        val smooth = FloatArray(total)
        for (y in 0 until h) {
            val y0 = max(0, y - 1)
            val y1 = min(h - 1, y + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x1 = min(w - 1, x + 1)
                var sum = 0f
                var cnt = 0
                for (yy in y0..y1) {
                    val off = yy * w
                    for (xx in x0..x1) {
                        sum += rawMask[off + xx]
                        cnt++
                    }
                }
                smooth[y * w + x] = sum / cnt
            }
        }
        return if (isMaskUsableBounds(smooth, w, h, faceBounds)) smooth else null
    }

    private fun perceptualYCbCrDist(
        y1: Float, cb1: Float, cr1: Float,
        y2: Float, cb2: Float, cr2: Float
    ): Float {
        val dy = abs(y1 - y2)
        val dcb = cb1 - cb2
        val dcr = cr1 - cr2
        val chroma = sqrt(dcb * dcb + dcr * dcr)
        return dy * 0.72f + chroma * 2.10f
    }

    /**
     * Distance from a pixel to the color-space segment connecting two confirmed background tones,
     * allowing peeling paint edges (e.g. white plaster flaking over turquoise paint) to match cleanly.
     */
    private fun segmentYCbCrDist(
        py: Float, pcb: Float, pcr: Float,
        ay: Float, acb: Float, acr: Float,
        by: Float, bcb: Float, bcr: Float
    ): Float {
        val vy = by - ay
        val vcb = bcb - acb
        val vcr = bcr - acr
        val lenSq = vy * vy + vcb * vcb + vcr * vcr
        if (lenSq < 1f) return perceptualYCbCrDist(py, pcb, pcr, ay, acb, acr)
        val t = (((py - ay) * vy + (pcb - acb) * vcb + (pcr - acr) * vcr) / lenSq)
        if (t <= 0.08f || t >= 0.92f) return Float.MAX_VALUE
        val qy = ay + vy * t
        val qcb = acb + vcb * t
        val qcr = acr + vcr * t
        return perceptualYCbCrDist(py, pcb, pcr, qy, qcb, qcr) + 4f
    }

    /**
     * Blends eye-line roll, lower-face/jaw roll, shoulder contour slope, and subtle neck-lean angle
     * (kept for backwards compatibility with existing unit tests).
     */
    internal fun combineHeadAndNeckRollDeg(
        eyeRollDeg: Float,
        jawRollDeg: Float?,
        shoulderRollDeg: Float?,
        neckLeanDeg: Float
    ): Float {
        val facePart = if (jawRollDeg != null && abs(jawRollDeg - eyeRollDeg) <= 10f) {
            eyeRollDeg * 0.78f + jawRollDeg * 0.22f
        } else {
            eyeRollDeg
        }
        val base = if (shoulderRollDeg != null) {
            val sameDir = facePart * shoulderRollDeg >= 0f || abs(facePart - shoulderRollDeg) <= 4f
            if (sameDir) {
                facePart * 0.62f + shoulderRollDeg * 0.38f
            } else {
                // Opposite tilt (e.g., tilted head over straight shoulders): keep eyes mostly level, ease shoulders gently
                facePart * 0.72f + shoulderRollDeg * 0.28f
            }
        } else {
            facePart
        }
        val adjusted = base + neckLeanDeg.coerceIn(-4f, 4f) * 0.35f
        return adjusted.coerceIn(-22f, 22f)
    }

    /**
     * Isolates only the chosen person's mask and suppresses any other detected people so they are
     * replaced by the background color just like the rest of the backdrop.
     */
    internal fun buildSelectedPersonMask(
        fullW: Int,
        fullH: Int,
        foregroundMask: FloatArray,
        subjects: List<PassportSubjectMask>,
        selectedBounds: RectF,
        otherBounds: List<RectF>
    ): FloatArray {
        val baseMask: FloatArray = if (subjects.size >= 2) {
            val winner = pickBestSubjectForFace(subjects, selectedBounds, otherBounds)
            if (winner != null) {
                FloatArray(fullW * fullH).also { out ->
                    for (sy in 0 until winner.height) {
                        val dy = winner.startY + sy
                        if (dy !in 0 until fullH) continue
                        val srcOff = sy * winner.width
                        val dstOff = dy * fullW
                        for (sx in 0 until winner.width) {
                            val dx = winner.startX + sx
                            if (dx !in 0 until fullW) continue
                            out[dstOff + dx] = winner.mask[srcOff + sx]
                        }
                    }
                }
            } else {
                foregroundMask.copyOf()
            }
        } else {
            foregroundMask.copyOf()
        }

        if (otherBounds.isEmpty()) return baseMask

        // Extra spatial guard: even if two people touch/share a merged mask, softly suppress other faces & bodies
        val selCx = selectedBounds.centerX()
        val selW = selectedBounds.width().coerceAtLeast(12f)
        for (other in otherBounds) {
            val othCx = other.centerX()
            val othW = other.width().coerceAtLeast(12f)
            val othH = other.height().coerceAtLeast(12f)
            val isOtherRight = othCx >= selCx

            val midGap = (selCx + othCx) * 0.5f
            val horizontalDist = abs(othCx - selCx)
            val featherHalf = (horizontalDist * 0.14f).coerceIn(10f, max(selW, othW) * 0.35f)
            val topY = (other.top - othH * 0.75f).roundToInt().coerceIn(0, fullH - 1)
            val botY = fullH - 1

            val zoneLeft = if (isOtherRight) {
                (midGap - featherHalf).roundToInt().coerceIn(0, fullW - 1)
            } else {
                (other.left - othW * 1.4f).roundToInt().coerceIn(0, fullW - 1)
            }
            val zoneRight = if (isOtherRight) {
                (other.right + othW * 1.4f).roundToInt().coerceIn(0, fullW - 1)
            } else {
                (midGap + featherHalf).roundToInt().coerceIn(0, fullW - 1)
            }

            // Never cut into the selected student's own inner face box
            val safeSelLeft = selectedBounds.left - selW * 0.08f
            val safeSelRight = selectedBounds.right + selW * 0.08f

            for (y in topY..botY) {
                val rowOff = y * fullW
                val verticalFade = if (y < other.top) {
                    val vSpan = (othH * 0.35f).coerceAtLeast(6f)
                    ((y - topY) / vSpan).coerceIn(0f, 1f)
                } else 1f
                for (x in zoneLeft..zoneRight) {
                    val fx = x.toFloat()
                    if (fx in safeSelLeft..safeSelRight && y <= selectedBounds.bottom + selectedBounds.height() * 0.25f) {
                        continue
                    }
                    val suppressWeight = if (isOtherRight) {
                        ((fx - (midGap - featherHalf)) / (featherHalf * 2f)).coerceIn(0f, 1f)
                    } else {
                        (((midGap + featherHalf) - fx) / (featherHalf * 2f)).coerceIn(0f, 1f)
                    } * verticalFade
                    val keepFactor = 1f - smoothstep(suppressWeight)
                    baseMask[rowOff + x] *= keepFactor
                }
            }
        }
        return baseMask
    }

    private fun pickBestSubjectForFace(
        subjects: List<PassportSubjectMask>,
        selectedBounds: RectF,
        otherBounds: List<RectF>
    ): PassportSubjectMask? {
        var best: PassportSubjectMask? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (subj in subjects) {
            val selScore = sampleMeanInRect(subj, selectedBounds)
            val otherPenalty = otherBounds.sumOf { sampleMeanInRect(subj, it).toDouble() }.toFloat() * 0.65f
            val score = selScore - otherPenalty
            if (score > bestScore) {
                bestScore = score
                best = subj
            }
        }
        return if (bestScore > 0.08f) best else null
    }

    private fun sampleMeanInRect(subj: PassportSubjectMask, rect: RectF): Float {
        val x0 = max(subj.startX, rect.left.roundToInt())
        val y0 = max(subj.startY, rect.top.roundToInt())
        val x1 = min(subj.startX + subj.width - 1, rect.right.roundToInt())
        val y1 = min(subj.startY + subj.height - 1, rect.bottom.roundToInt())
        if (x1 < x0 || y1 < y0) return 0f
        var sum = 0f
        var count = 0
        val sx = max(1, (x1 - x0) / 10)
        val sy = max(1, (y1 - y0) / 10)
        for (y in y0..y1 step sy) {
            val localY = y - subj.startY
            val off = localY * subj.width
            for (x in x0..x1 step sx) {
                val localX = x - subj.startX
                sum += subj.mask[off + localX]
                count++
            }
        }
        return if (count > 0) sum / count else 0f
    }

    private fun smoothstep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    /**
     * Composites the background mask onto the raw bitmap once so interactive pan/zoom/slider
     * updates can reuse the cutout at 60+ fps without re-processing the full mask every frame.
     */
    fun buildCompositedBaseBitmap(
        source: PassportPreparedSource,
        bgColor: Int,
        featherAmount: Float,
        selectedFaceIndex: Int
    ): Bitmap {
        val raw = source.rawBitmap
        if (raw.isRecycled || raw.width <= 0 || raw.height <= 0) return raw
        val hasMask = source.personMask != null &&
            source.maskWidth > 0 &&
            source.maskHeight > 0 &&
            source.personMask.size >= source.maskWidth * source.maskHeight
        if (!hasMask) return raw
        return try {
            val activeFace = source.faceAt(selectedFaceIndex)
            val maskSx = source.maskWidth.toFloat() / raw.width.toFloat().coerceAtLeast(1f)
            val maskSy = source.maskHeight.toFloat() / raw.height.toFloat().coerceAtLeast(1f)
            val activeMask = if (activeFace != null && source.faces.size > 1) {
                buildSelectedPersonMask(
                    fullW = source.maskWidth,
                    fullH = source.maskHeight,
                    foregroundMask = source.personMask!!,
                    subjects = source.subjects,
                    selectedBounds = RectF(
                        activeFace.bounds.left * maskSx,
                        activeFace.bounds.top * maskSy,
                        activeFace.bounds.right * maskSx,
                        activeFace.bounds.bottom * maskSy
                    ),
                    otherBounds = source.faces.filter { it.index != activeFace.index }.map { f ->
                        RectF(
                            f.bounds.left * maskSx,
                            f.bounds.top * maskSy,
                            f.bounds.right * maskSx,
                            f.bounds.bottom * maskSy
                        )
                    }
                )
            } else {
                source.personMask!!
            }
            compositeBackground(
                src = raw,
                mask = activeMask,
                maskW = source.maskWidth,
                maskH = source.maskHeight,
                bgColor = bgColor,
                featherAmount = featherAmount,
                usedFallbackMask = source.usedFallbackMask
            )
        } catch (_: Throwable) {
            raw
        }
    }

    fun renderPassportBitmap(
        source: PassportPreparedSource,
        settings: PassportEditSettings,
        outputWidth: Int = DEFAULT_OUTPUT_W,
        outputHeight: Int = DEFAULT_OUTPUT_H,
        preCompositedBase: Bitmap? = null,
        skipSharpen: Boolean = false
    ): Bitmap {
        val raw = source.rawBitmap
        if (raw.isRecycled || raw.width <= 0 || raw.height <= 0) {
            return raw
        }
        val safeOutW = outputWidth.coerceAtLeast(16)
        val safeOutH = outputHeight.coerceAtLeast(16)
        return try {
            val activeFace = source.faceAt(settings.selectedFaceIndex)
            val resolvedBgColor = settings.resolvedBgColorInt()
            val hasMask = source.personMask != null &&
                source.maskWidth > 0 &&
                source.maskHeight > 0 &&
                source.personMask.size >= source.maskWidth * source.maskHeight
            val applyBgRemove = resolvedBgColor != null && hasMask

            val usablePrecomp = preCompositedBase?.takeIf {
                applyBgRemove && !it.isRecycled && it.width > 0 && it.height > 0
            }
            val baseBitmap = when {
                usablePrecomp != null -> usablePrecomp
                applyBgRemove -> buildCompositedBaseBitmap(
                    source = source,
                    bgColor = resolvedBgColor!!,
                    featherAmount = settings.featherAmount,
                    selectedFaceIndex = settings.selectedFaceIndex
                )
                else -> raw
            }
            val ownsBaseBitmap = baseBitmap !== raw && baseBitmap !== usablePrecomp

        val manual90 = (settings.manualRotate90Steps % 4 + 4) % 4
        // Skip autoStraighten after manual 90°/180°/270° rotation because original face angle is stale
        val autoRotDeg = if (settings.autoStraighten && activeFace != null && manual90 == 0) {
            -activeFace.detectedRollDeg
        } else {
            0f
        }
        val fineDeg = settings.fineStraightenDeg
        val totalRotDeg = (manual90 * 90f) + autoRotDeg + fineDeg
        val smallRotDeg = autoRotDeg + fineDeg

        val srcW = baseBitmap.width.toFloat()
        val srcH = baseBitmap.height.toFloat()
        val pivotX = if (activeFace != null && manual90 == 0) activeFace.eyeCenterX else (srcW * 0.5f)
        val pivotY = if (activeFace != null && manual90 == 0) activeFace.eyeCenterY else (srcH * 0.45f)

        val rotMatrix = Matrix().apply { postRotate(totalRotDeg, pivotX, pivotY) }
        val rotatedImageBounds = RectF().also { rotMatrix.mapRect(it, RectF(0f, 0f, srcW, srcH)) }
        val rotatedFaceRect = if (activeFace != null && settings.autoCrop) {
            RectF().also { rotMatrix.mapRect(it, activeFace.bounds) }
        } else {
            null
        }

        // Always keep crop anchored inside the photo bounds when zoom >= 0.99f so the student's
        // shoulders/shirt never float above a blank colored strip at the bottom or sides.
        val keepInside = !applyBgRemove || settings.zoom >= 0.99f
        val cropRect = computeAutoPassportCropRect(
            imageW = rotatedImageBounds.width(),
            imageH = rotatedImageBounds.height(),
            rotatedFace = rotatedFaceRect?.let {
                RectF(
                    it.left - rotatedImageBounds.left,
                    it.top - rotatedImageBounds.top,
                    it.right - rotatedImageBounds.left,
                    it.bottom - rotatedImageBounds.top
                )
            },
            aspect = safeOutW.toFloat() / safeOutH.toFloat(),
            autoCrop = settings.autoCrop,
            zoom = settings.zoom,
            panX = settings.panX,
            panY = settings.panY,
            keepInsideBounds = keepInside,
            rotationDeg = if (applyBgRemove) 0f else smallRotDeg
        ).let { r ->
            RectF(
                r.left + rotatedImageBounds.left,
                r.top + rotatedImageBounds.top,
                r.right + rotatedImageBounds.left,
                r.bottom + rotatedImageBounds.top
            )
        }

        val out = Bitmap.createBitmap(safeOutW, safeOutH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val fillColor = if (applyBgRemove) resolvedBgColor!! else Color.rgb(247, 245, 240)
        canvas.drawColor(fillColor)

        val safeCropW = cropRect.width().coerceAtLeast(1f)
        val safeCropH = cropRect.height().coerceAtLeast(1f)
        val drawMatrix = Matrix().apply {
            postRotate(totalRotDeg, pivotX, pivotY)
            postTranslate(-cropRect.left, -cropRect.top)
            postScale(safeOutW.toFloat() / safeCropW, safeOutH.toFloat() / safeCropH)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (abs(settings.brightness) > 0.005f) {
            val shift = settings.brightness * 255f
            val cm = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, shift,
                    0f, 1f, 0f, 0f, shift,
                    0f, 0f, 1f, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        canvas.drawBitmap(baseBitmap, drawMatrix, paint)
        if (ownsBaseBitmap && !baseBitmap.isRecycled) {
            baseBitmap.recycle()
        }

        if (settings.smartEnhance && settings.enhanceStrength > 0.02f) {
            val focusOutRect = if (rotatedFaceRect != null) {
                RectF(rotatedFaceRect).also { r ->
                    Matrix().apply {
                        postTranslate(-cropRect.left, -cropRect.top)
                        postScale(safeOutW.toFloat() / safeCropW, safeOutH.toFloat() / safeCropH)
                    }.mapRect(r)
                }
            } else {
                // Default central portrait zone covering face & hair (excludes outer passport background)
                RectF(
                    safeOutW * 0.24f,
                    safeOutH * 0.16f,
                    safeOutW * 0.76f,
                    safeOutH * 0.74f
                )
            }
            applySmartPortraitPolish(
                bitmap = out,
                focusRect = focusOutRect,
                strength = settings.enhanceStrength.coerceIn(0f, 1f),
                skipSharpen = skipSharpen
            )
        }

        out
        } catch (_: Throwable) {
            raw
        }
    }

    /**
     * Pure testable passport crop geometry helper.
     * Reserves generous headroom above ML Kit's eyebrow-to-chin face box so hair and crown
     * never look clipped inside the 35:45 passport portrait frame.
     */
    internal fun computeAutoPassportCropRect(
        imageW: Float,
        imageH: Float,
        rotatedFace: RectF?,
        aspect: Float = PASSPORT_ASPECT,
        autoCrop: Boolean = true,
        zoom: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f,
        keepInsideBounds: Boolean = false,
        rotationDeg: Float = 0f
    ): RectF = computeAutoPassportCropBounds(
        imageW = imageW,
        imageH = imageH,
        rotatedFace = rotatedFace?.let { FloatBox(it.left, it.top, it.right, it.bottom) },
        aspect = aspect,
        autoCrop = autoCrop,
        zoom = zoom,
        panX = panX,
        panY = panY,
        keepInsideBounds = keepInsideBounds,
        rotationDeg = rotationDeg
    ).let { RectF(it.left, it.top, it.right, it.bottom) }

    internal fun computeAutoPassportCropBounds(
        imageW: Float,
        imageH: Float,
        rotatedFace: FloatBox?,
        aspect: Float = PASSPORT_ASPECT,
        autoCrop: Boolean = true,
        zoom: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f,
        keepInsideBounds: Boolean = false,
        rotationDeg: Float = 0f
    ): FloatBox {
        val safeW = imageW.coerceAtLeast(1f)
        val safeH = imageH.coerceAtLeast(1f)
        val safeAspect = aspect.coerceIn(0.4f, 1.8f)

        // When keeping the original background under a small rotation angle, inset the valid crop
        // area slightly so corner triangles never show blank filler bars.
        val rotRad = Math.toRadians(abs(rotationDeg).coerceIn(0f, 25f).toDouble())
        val rotShrink = if (keepInsideBounds && rotRad > 0.005) {
            val sinA = sin(rotRad).toFloat()
            val cosA = cos(rotRad).toFloat()
            (1f / (cosA + sinA * max(safeW / safeH, safeH / safeW))).coerceIn(0.75f, 1f)
        } else 1f
        val availW = safeW * rotShrink
        val availH = safeH * rotShrink
        val marginX = (safeW - availW) * 0.5f
        val marginY = (safeH - availH) * 0.5f

        val baseW: Float
        val baseH: Float
        val centerX: Float
        val centerY: Float

        if (autoCrop && rotatedFace != null && rotatedFace.width > 4f && rotatedFace.height > 4f) {
            val faceH = rotatedFace.height
            val maxFitH = if (keepInsideBounds) min(availH, availW / safeAspect) else (safeH * 1.15f)
            val targetH = (faceH * 2.25f).coerceIn(min(availH * 0.30f, maxFitH), maxFitH.coerceAtLeast(16f))
            baseH = targetH
            baseW = targetH * safeAspect
            centerX = rotatedFace.centerX
            centerY = rotatedFace.centerY + faceH * 0.04f
        } else {
            val imgAspect = availW / availH
            if (imgAspect > safeAspect) {
                baseH = availH
                baseW = availH * safeAspect
            } else {
                baseW = availW
                baseH = availW / safeAspect
            }
            centerX = safeW * 0.5f
            centerY = safeH * 0.5f
        }

        val safeZoom = zoom.coerceIn(0.6f, 3.0f)
        val finalW = (baseW / safeZoom).coerceAtLeast(16f)
        val finalH = (baseH / safeZoom).coerceAtLeast(16f)

        val offsetX = panX.coerceIn(-1.5f, 1.5f) * finalW * 0.45f
        val offsetY = panY.coerceIn(-1.5f, 1.5f) * finalH * 0.45f
        var cx = centerX + offsetX
        var cy = centerY + offsetY

        if (keepInsideBounds && finalH <= availH) {
            val minCy = marginY + finalH * 0.5f
            val maxCy = (safeH - marginY) - finalH * 0.5f
            if (minCy <= maxCy) cy = cy.coerceIn(minCy, maxCy)
        }
        if (keepInsideBounds && finalW <= availW) {
            val minCx = marginX + finalW * 0.5f
            val maxCx = (safeW - marginX) - finalW * 0.5f
            if (minCx <= maxCx) cx = cx.coerceIn(minCx, maxCx)
        }

        return FloatBox(cx - finalW * 0.5f, cy - finalH * 0.5f, cx + finalW * 0.5f, cy + finalH * 0.5f)
    }

    /**
     * Computes subtle, bounded enhancement parameters by sampling the subject/face region only
     * so pure white/blue passport backgrounds never distort metering.
     */
    internal fun computeSmartEnhanceParams(
        pixels: IntArray,
        width: Int,
        height: Int,
        focusRect: RectF,
        strength: Float
    ): SmartEnhanceParams {
        val s = strength.coerceIn(0f, 1f)
        if (s <= 0.01f || width <= 0 || height <= 0 || pixels.size < width * height) {
            return SmartEnhanceParams(0f, 1f, 1f, 1f, 1f, 1f, 0f)
        }

        val x0 = focusRect.left.roundToInt().coerceIn(0, width - 1)
        val y0 = focusRect.top.roundToInt().coerceIn(0, height - 1)
        val x1 = focusRect.right.roundToInt().coerceIn(x0, width - 1)
        val y1 = focusRect.bottom.roundToInt().coerceIn(y0, height - 1)

        val hist = IntArray(256)
        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var sumLuma = 0.0
        var count = 0

        val stepX = max(1, (x1 - x0) / 48)
        val stepY = max(1, (y1 - y0) / 48)
        for (y in y0..y1 step stepY) {
            val off = y * width
            for (x in x0..x1 step stepX) {
                val px = pixels[off + x]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val luma = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                // Skip near-pure-white background pixels leaking into the box
                if (luma >= 248 && abs(r - g) < 8 && abs(g - b) < 8) continue
                hist[luma]++
                sumR += r
                sumG += g
                sumB += b
                sumLuma += luma
                count++
            }
        }
        if (count < 20) {
            return SmartEnhanceParams(0f, 1f, 1f, 1f, 1f, 1f, 0f)
        }

        val meanLuma = (sumLuma / count / 255.0).toFloat()
        val p10 = histogramPercentile(hist, count, 0.10f) / 255f
        val p90 = histogramPercentile(hist, count, 0.90f) / 255f
        val spread = (p90 - p10).coerceAtLeast(0.15f)

        // Balanced portrait brightness lift targeting ~0.62 so faces never look dark/dim,
        // while keeping bright faces from overexposing.
        val rawExposure = ((0.62f - meanLuma) * 0.48f + 0.022f).coerceIn(-0.04f, 0.13f)
        val exposureShift = rawExposure * s

        // Subtle contrast lift only when image looks flat
        val rawContrast = (0.64f / spread).coerceIn(1.00f, 1.09f)
        val contrast = 1f + (rawContrast - 1f) * s

        // Very mild gray-world cast correction (strictly capped at ±3.5% so skin tones stay natural)
        val avgR = (sumR / count).toFloat().coerceAtLeast(1f)
        val avgG = (sumG / count).toFloat().coerceAtLeast(1f)
        val avgB = (sumB / count).toFloat().coerceAtLeast(1f)
        val avgAll = (avgR + avgG + avgB) / 3f
        val rGain = 1f + ((avgAll / avgR) - 1f).coerceIn(-0.035f, 0.035f) * 0.45f * s
        val gGain = 1f + ((avgAll / avgG) - 1f).coerceIn(-0.030f, 0.030f) * 0.45f * s
        val bGain = 1f + ((avgAll / avgB) - 1f).coerceIn(-0.035f, 0.035f) * 0.45f * s

        // Slight crispness/vibrance & light micro-sharpen
        val saturation = 1f + 0.065f * s
        val sharpenAmount = 0.16f * s

        return SmartEnhanceParams(
            exposureShift = exposureShift,
            contrast = contrast,
            rGain = rGain,
            gGain = gGain,
            bGain = bGain,
            saturation = saturation,
            sharpenAmount = sharpenAmount
        )
    }

    private fun histogramPercentile(hist: IntArray, total: Int, fraction: Float): Int {
        val target = (total * fraction).roundToInt().coerceIn(0, total)
        var acc = 0
        for (i in hist.indices) {
            acc += hist[i]
            if (acc >= target) return i
        }
        return 255
    }

    private fun applySmartPortraitPolish(
        bitmap: Bitmap,
        focusRect: RectF,
        strength: Float,
        skipSharpen: Boolean = false
    ) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3 || !bitmap.isMutable) return

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val params = computeSmartEnhanceParams(pixels, w, h, focusRect, strength)

        val expAdd = params.exposureShift * 255f
        val contrast = params.contrast
        val sat = params.saturation
        val rGain = params.rGain
        val gGain = params.gGain
        val bGain = params.bGain

        // Soft face-centered radial fill-light geometry (luma-weighted so highlights never clip)
        val faceCx = focusRect.centerX()
        val faceCy = focusRect.centerY()
        val faceRx = (focusRect.width() * 0.72f).coerceAtLeast(w * 0.24f)
        val faceRy = (focusRect.height() * 0.78f).coerceAtLeast(h * 0.26f)
        val maxFaceFill = 19f * strength.coerceIn(0f, 1f)

        // Step 1: Tone + soft face fill-light + subtle white balance + tiny saturation polish
        for (y in 0 until h) {
            val rowOff = y * w
            val dy = (y - faceCy) / faceRy
            val dy2 = dy * dy
            for (x in 0 until w) {
                val i = rowOff + x
                val px = pixels[i]
                var r = ((px shr 16) and 0xFF) * rGain + expAdd
                var g = ((px shr 8) and 0xFF) * gGain + expAdd
                var b = (px and 0xFF) * bGain + expAdd

                val dx = (x - faceCx) / faceRx
                val dist2 = dx * dx + dy2
                if (dist2 < 1.0f && maxFaceFill > 0.2f) {
                    val radial = 1f - dist2
                    val smoothFalloff = radial * radial
                    val rawLuma = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 255f)
                    // Emphasize midtones/shadows so dark faces brighten cleanly without blowing out whites
                    val normL = rawLuma / 255f
                    val shadowWeight = (1f - normL * normL * 0.88f).coerceIn(0f, 1f)
                    val fillBoost = maxFaceFill * smoothFalloff * shadowWeight
                    r += fillBoost
                    g += fillBoost
                    b += fillBoost
                }

                r = (r - 127.5f) * contrast + 127.5f
                g = (g - 127.5f) * contrast + 127.5f
                b = (b - 127.5f) * contrast + 127.5f

                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                r = luma + (r - luma) * sat
                g = luma + (g - luma) * sat
                b = luma + (b - luma) * sat

                val ri = r.roundToInt().coerceIn(0, 255)
                val gi = g.roundToInt().coerceIn(0, 255)
                val bi = b.roundToInt().coerceIn(0, 255)
                pixels[i] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }

        // Step 2: Light 3x3 micro-sharpen (subtle clarity, no halo; skipped during fast drag previews)
        val sharp = if (skipSharpen) 0f else params.sharpenAmount
        if (sharp > 0.01f) {
            val srcCopy = pixels.copyOf()
            for (y in 1 until h - 1) {
                val rowOff = y * w
                val upOff = rowOff - w
                val dnOff = rowOff + w
                for (x in 1 until w - 1) {
                    val idx = rowOff + x
                    val c = srcCopy[idx]
                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF

                    val l = srcCopy[idx - 1]
                    val riP = srcCopy[idx + 1]
                    val u = srcCopy[upOff + x]
                    val d = srcCopy[dnOff + x]

                    val avgR = (((l shr 16) and 0xFF) + ((riP shr 16) and 0xFF) + ((u shr 16) and 0xFF) + ((d shr 16) and 0xFF)) * 0.25f
                    val avgG = (((l shr 8) and 0xFF) + ((riP shr 8) and 0xFF) + ((u shr 8) and 0xFF) + ((d shr 8) and 0xFF)) * 0.25f
                    val avgB = ((l and 0xFF) + (riP and 0xFF) + (u and 0xFF) + (d and 0xFF)) * 0.25f

                    val nr = (cr + (cr - avgR) * sharp).roundToInt().coerceIn(0, 255)
                    val ng = (cg + (cg - avgG) * sharp).roundToInt().coerceIn(0, 255)
                    val nb = (cb + (cb - avgB) * sharp).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Pure JVM portrait matte refinement & background-color decontamination.
     * Eliminates remaining wall tufts/halos and chromatic wall spill (e.g., teal/green/blue
     * walls bleeding into wispy hair, ears, or shoulders) while protecting distinct foreground
     * features like a white headband, warm skin, or uniform colors.
     */
    internal fun compositeBackgroundPixels(
        srcPixels: IntArray,
        w: Int,
        h: Int,
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        bgColor: Int,
        featherAmount: Float,
        usedFallbackMask: Boolean = false
    ): IntArray {
        val outPixels = IntArray(w * h)
        if (w <= 0 || h <= 0 || srcPixels.size < w * h || maskW <= 0 || maskH <= 0 || mask.size < maskW * maskH) {
            return srcPixels.copyOf()
        }

        val bgR = (bgColor shr 16) and 0xFF
        val bgG = (bgColor shr 8) and 0xFF
        val bgB = bgColor and 0xFF

        val feather = featherAmount.coerceIn(0f, 1f)
        // Firmer default curve wipes faint wall wisps outside wispy hair while keeping smooth anti-aliasing
        val low = 0.34f + (1f - feather) * 0.20f
        val high = (if (usedFallbackMask) 0.84f else 0.88f) - (1f - feather) * 0.16f
        val span = (high - low).coerceAtLeast(0.06f)

        // Build compact coarse grid (~160px long side) for fast local background & foreground propagation
        val maxCoarse = 160
        val longest = max(w, h)
        val gw = max(16, (w.toFloat() * maxCoarse / longest).roundToInt()).coerceAtMost(w)
        val gh = max(16, (h.toFloat() * maxCoarse / longest).roundToInt()).coerceAtMost(h)
        val gTotal = gw * gh

        val gR = FloatArray(gTotal)
        val gG = FloatArray(gTotal)
        val gB = FloatArray(gTotal)
        val gConf = FloatArray(gTotal)

        for (gy in 0 until gh) {
            val sy = ((gy + 0.5f) * h / gh).toInt().coerceIn(0, h - 1)
            val my = ((gy + 0.5f) * maskH / gh).toInt().coerceIn(0, maskH - 1)
            val sRow = sy * w
            val mRow = my * maskW
            val gRow = gy * gw
            for (gx in 0 until gw) {
                val sx = ((gx + 0.5f) * w / gw).toInt().coerceIn(0, w - 1)
                val mx = ((gx + 0.5f) * maskW / gw).toInt().coerceIn(0, maskW - 1)
                val px = srcPixels[sRow + sx]
                val idx = gRow + gx
                gR[idx] = ((px shr 16) and 0xFF).toFloat()
                gG[idx] = ((px shr 8) and 0xFF).toFloat()
                gB[idx] = (px and 0xFF).toFloat()
                gConf[idx] = mask[mRow + mx].coerceIn(0f, 1f)
            }
        }

        val bandRadius = max(3, (min(gw, gh) * 0.036f).roundToInt()).coerceAtMost(10)
        val bgMaxDist = bandRadius + 6
        val fgMaxDist = bandRadius + 8

        // Propagate true local background color inward from confident background pixels (conf <= 0.14)
        val bgDistMap = IntArray(gTotal) { Int.MAX_VALUE }
        val locBgR = FloatArray(gTotal) { -1f }
        val locBgG = FloatArray(gTotal)
        val locBgB = FloatArray(gTotal)
        val queue = IntArray(gTotal)
        var head = 0
        var tail = 0
        for (i in 0 until gTotal) {
            if (gConf[i] <= 0.14f) {
                bgDistMap[i] = 0
                locBgR[i] = gR[i]
                locBgG[i] = gG[i]
                locBgB[i] = gB[i]
                queue[tail++] = i
            }
        }
        val dx4 = intArrayOf(-1, 1, 0, 0)
        val dy4 = intArrayOf(0, 0, -1, 1)
        while (head < tail) {
            val cur = queue[head++]
            val d = bgDistMap[cur]
            if (d >= bgMaxDist) continue
            val cx = cur % gw
            val cy = cur / gw
            for (k in 0 until 4) {
                val nx = cx + dx4[k]
                val ny = cy + dy4[k]
                if (nx < 0 || nx >= gw || ny < 0 || ny >= gh) continue
                val nIdx = ny * gw + nx
                if (bgDistMap[nIdx] > d + 1) {
                    bgDistMap[nIdx] = d + 1
                    locBgR[nIdx] = locBgR[cur]
                    locBgG[nIdx] = locBgG[cur]
                    locBgB[nIdx] = locBgB[cur]
                    queue[tail++] = nIdx
                }
            }
        }

        // Propagate confident interior foreground color outward (pixels well inside subject)
        val fgDistMap = IntArray(gTotal) { Int.MAX_VALUE }
        val locFgR = FloatArray(gTotal) { -1f }
        val locFgG = FloatArray(gTotal)
        val locFgB = FloatArray(gTotal)
        head = 0
        tail = 0
        for (i in 0 until gTotal) {
            if (gConf[i] >= 0.96f && bgDistMap[i] >= 2) {
                fgDistMap[i] = 0
                locFgR[i] = gR[i]
                locFgG[i] = gG[i]
                locFgB[i] = gB[i]
                queue[tail++] = i
            }
        }
        while (head < tail) {
            val cur = queue[head++]
            val d = fgDistMap[cur]
            if (d >= fgMaxDist) continue
            val cx = cur % gw
            val cy = cur / gw
            for (k in 0 until 4) {
                val nx = cx + dx4[k]
                val ny = cy + dy4[k]
                if (nx < 0 || nx >= gw || ny < 0 || ny >= gh) continue
                val nIdx = ny * gw + nx
                if (fgDistMap[nIdx] > d + 1) {
                    fgDistMap[nIdx] = d + 1
                    locFgR[nIdx] = locFgR[cur]
                    locFgG[nIdx] = locFgG[cur]
                    locFgB[nIdx] = locFgB[cur]
                    queue[tail++] = nIdx
                }
            }
        }

        val scaleX = maskW.toFloat() / w.toFloat()
        val scaleY = maskH.toFloat() / h.toFloat()
        val gScaleX = gw.toFloat() / w.toFloat()
        val gScaleY = gh.toFloat() / h.toFloat()

        for (y in 0 until h) {
            val myF = ((y + 0.5f) * scaleY - 0.5f).coerceIn(0f, (maskH - 1).toFloat())
            val my0 = myF.toInt()
            val my1 = min(my0 + 1, maskH - 1)
            val fy = myF - my0
            val rowOff = y * w
            val mRow0 = my0 * maskW
            val mRow1 = my1 * maskW
            val gy = ((y + 0.5f) * gScaleY).toInt().coerceIn(0, gh - 1)
            val gRow = gy * gw

            for (x in 0 until w) {
                val mxF = ((x + 0.5f) * scaleX - 0.5f).coerceIn(0f, (maskW - 1).toFloat())
                val mx0 = mxF.toInt()
                val mx1 = min(mx0 + 1, maskW - 1)
                val fx = mxF - mx0

                val c00 = mask[mRow0 + mx0]
                val c10 = mask[mRow0 + mx1]
                val c01 = mask[mRow1 + mx0]
                val c11 = mask[mRow1 + mx1]
                val top = c00 + (c10 - c00) * fx
                val bot = c01 + (c11 - c01) * fx
                val conf = top + (bot - top) * fy

                val t = ((conf - low) / span).coerceIn(0f, 1f)
                var alpha = (t * t * (3f - 2f * t)).let { a -> if (a < 0.08f) 0f else a }

                val px = srcPixels[rowOff + x]
                if (alpha <= 0.005f) {
                    outPixels[rowOff + x] = bgColor
                    continue
                }

                var pr = ((px shr 16) and 0xFF).toFloat()
                var pg = ((px shr 8) and 0xFF).toFloat()
                var pb = (px and 0xFF).toFloat()

                val gx = ((x + 0.5f) * gScaleX).toInt().coerceIn(0, gw - 1)
                val gIdx = gRow + gx
                val dBg = bgDistMap[gIdx]
                val hasLocalBg = locBgR[gIdx] >= 0f && dBg <= bandRadius
                val isTransitionBand = hasLocalBg || alpha < 0.99f

                if (isTransitionBand && locBgR[gIdx] >= 0f && dBg <= bgMaxDist) {
                    val lbr = locBgR[gIdx]
                    val lbg = locBgG[gIdx]
                    val lbb = locBgB[gIdx]

                    // 1) Color-distance & chromatic wall-hue check in the outer boundary rim
                    val drB = pr - lbr
                    val dgB = pg - lbg
                    val dbB = pb - lbb
                    val distToBg = kotlin.math.sqrt(drB * drB + dgB * dgB + dbB * dbB)

                    val bgMean = (lbr + lbg + lbb) / 3f
                    val bgVr = lbr - bgMean
                    val bgVg = lbg - bgMean
                    val bgVb = lbb - bgMean
                    val bgChroma = kotlin.math.sqrt(bgVr * bgVr + bgVg * bgVg + bgVb * bgVb)

                    val pMean = (pr + pg + pb) / 3f
                    val pVr = pr - pMean
                    val pVg = pg - pMean
                    val pVb = pb - pMean
                    val pChroma = kotlin.math.sqrt(pVr * pVr + pVg * pVg + pVb * pVb)

                    val hueCos = if (bgChroma >= 18f && pChroma >= 8f) {
                        (bgVr * pVr + bgVg * pVg + bgVb * pVb) / (bgChroma * pChroma)
                    } else {
                        0f
                    }

                    // Smooth radial falloff toward interior so core subject stays untouched
                    val rimWeight = if (hasLocalBg) {
                        (1f - (dBg.toFloat() / (bandRadius + 1f))).coerceIn(0f, 1f)
                    } else {
                        0.45f
                    }

                    // Tighten wall-tinted tufts & fringes (strictly skips neutral white headbands, dark hair sheen & warm skin!)
                    if (bgChroma >= 18f && pChroma >= 20f && hueCos >= 0.86f) {
                        val chromaRatio = pChroma / bgChroma.coerceAtLeast(1f)
                        if (distToBg <= 36f || (pChroma >= 22f && chromaRatio >= 0.28f && hueCos >= 0.90f)) {
                            // Clear wall tuft / peeling-paint fringe even if MODNet gave high confidence
                            val eraseFactor = when {
                                distToBg <= 26f && hueCos >= 0.92f -> 1f
                                chromaRatio >= 0.36f && hueCos >= 0.90f -> 1f
                                else -> ((chromaRatio - 0.24f) / 0.20f).coerceIn(0f, 1f) *
                                    ((hueCos - 0.86f) / 0.08f).coerceIn(0f, 1f)
                            }
                            alpha *= (1f - eraseFactor).coerceIn(0f, 1f)
                        }
                    }

                    // 2) Segment projection alpha tightening (also cleans white/gray walls around dark hair)
                    if (alpha > 0.01f && locFgR[gIdx] >= 0f && hasLocalBg) {
                        val lfr = locFgR[gIdx]
                        val lfg = locFgG[gIdx]
                        val lfb = locFgB[gIdx]
                        val dfr = lfr - lbr
                        val dfg = lfg - lbg
                        val dfb = lfb - lbb
                        val segLenSq = dfr * dfr + dfg * dfg + dfb * dfb
                        if (segLenSq >= 45f * 45f) {
                            val proj = ((drB * dfr + dgB * dfg + dbB * dfb) / segLenSq)
                            val clProj = proj.coerceIn(0f, 1f)
                            val pxOnSegR = lbr + dfr * clProj
                            val pxOnSegG = lbg + dfg * clProj
                            val pxOnSegB = lbb + dfb * clProj
                            val erR = pr - pxOnSegR
                            val erG = pg - pxOnSegG
                            val erB = pb - pxOnSegB
                            val perpDist = kotlin.math.sqrt(erR * erR + erG * erG + erB * erB)
                            val distToFg = kotlin.math.sqrt((pr - lfr) * (pr - lfr) + (pg - lfg) * (pg - lfg) + (pb - lfb) * (pb - lfb))

                            // Strictly require pixel to lie near the Bg-to-Fg line segment so white headbands stay solid!
                            if (perpDist <= 24f && proj < 0.78f && distToBg < distToFg * 1.35f) {
                                val projAlpha = ((proj - 0.16f) / 0.56f).coerceIn(0f, 1f)
                                val tightened = projAlpha * projAlpha * (3f - 2f * projAlpha)
                                if (tightened < alpha) {
                                    val blendTight = if (conf < 0.96f || dBg <= 2) 1f else 0.75f * rimWeight + 0.25f
                                    alpha = alpha * (1f - blendTight) + tightened * blendTight
                                }
                            }
                        }
                    }

                    if (alpha <= 0.015f) {
                        outPixels[rowOff + x] = bgColor
                        continue
                    }

                    // 3) Foreground color spill decontamination (kills teal/green/blue glow on hair & ears!)
                    if (bgChroma >= 18f && pChroma >= 8f && hueCos >= 0.78f) {
                        val spillStrength = (((hueCos - 0.78f) / 0.16f).coerceIn(0f, 1f)) *
                            (if (alpha < 0.92f) 1f else (0.55f + 0.45f * rimWeight))
                        // Pull color back toward neutral min-channel (keeps dark hair dark instead of turning gray!)
                        val minCh = min(pr, min(pg, pb))
                        val lumTarget = if (pMean < 115f) minCh else pMean
                        val pull = (spillStrength * 0.95f).coerceIn(0f, 0.95f)
                        pr += (lumTarget - pr) * pull
                        pg += (lumTarget - pg) * pull
                        pb += (lumTarget - pb) * pull
                    } else if (alpha < 0.90f) {
                        // Gentle linear unmixing for neutral semi-transparent hair pixels
                        val safeA = alpha.coerceIn(0.32f, 1f)
                        val uR = (pr - lbr * (1f - safeA)) / safeA
                        val uG = (pg - lbg * (1f - safeA)) / safeA
                        val uB = (pb - lbb * (1f - safeA)) / safeA
                        val unmixW = ((0.90f - alpha) / 0.65f).coerceIn(0f, 0.65f)
                        pr += (uR.coerceIn(0f, 255f) - pr) * unmixW
                        pg += (uG.coerceIn(0f, 255f) - pg) * unmixW
                        pb += (uB.coerceIn(0f, 255f) - pb) * unmixW
                    }
                }

                if (alpha >= 0.992f) {
                    outPixels[rowOff + x] = (0xFF shl 24) or
                        (pr.roundToInt().coerceIn(0, 255) shl 16) or
                        (pg.roundToInt().coerceIn(0, 255) shl 8) or
                        pb.roundToInt().coerceIn(0, 255)
                } else {
                    val pullFactor = if (usedFallbackMask) 0.78f else 0.86f
                    val edgePull = if (alpha < 0.70f) alpha * pullFactor else alpha
                    val inv = 1f - edgePull
                    val r = (pr * edgePull + bgR * inv).roundToInt().coerceIn(0, 255)
                    val g = (pg * edgePull + bgG * inv).roundToInt().coerceIn(0, 255)
                    val b = (pb * edgePull + bgB * inv).roundToInt().coerceIn(0, 255)
                    outPixels[rowOff + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return outPixels
    }

    private fun compositeBackground(
        src: Bitmap,
        mask: FloatArray,
        maskW: Int,
        maskH: Int,
        bgColor: Int,
        featherAmount: Float,
        usedFallbackMask: Boolean = false
    ): Bitmap {
        val w = src.width
        val h = src.height
        if (src.isRecycled || w <= 0 || h <= 0 || maskW <= 0 || maskH <= 0 || mask.size < maskW * maskH) {
            return src
        }
        return try {
            val srcPixels = IntArray(w * h)
            src.getPixels(srcPixels, 0, w, 0, 0, w, h)
            val outPixels = compositeBackgroundPixels(
                srcPixels = srcPixels,
                w = w,
                h = h,
                mask = mask,
                maskW = maskW,
                maskH = maskH,
                bgColor = bgColor,
                featherAmount = featherAmount,
                usedFallbackMask = usedFallbackMask
            )
            val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            result.setPixels(outPixels, 0, w, 0, 0, w, h)
            result
        } catch (_: Throwable) {
            src
        }
    }

    private fun downscaleIfNeeded(src: Bitmap, maxSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (src.isRecycled || w <= 0 || h <= 0) return src
        val safeSrc = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            src.config == Bitmap.Config.HARDWARE
        ) {
            runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: src
        } else {
            src
        }
        val longest = max(w, h)
        if (longest <= maxSide) {
            return if (safeSrc.config == Bitmap.Config.ARGB_8888) safeSrc
            else runCatching { safeSrc.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: safeSrc
        }
        val ratio = maxSide.toFloat() / longest.toFloat()
        val dw = (w * ratio).roundToInt().coerceAtLeast(1)
        val dh = (h * ratio).roundToInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(safeSrc, dw, dh, true) }.getOrNull() ?: safeSrc
    }
}
