package com.kgps.result.photo

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.kgps.result.Student
import com.kgps.result.StudentPhotoStore
import com.kgps.result.bn
import com.kgps.result.fromBn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

/**
 * Unassigned photo captured with the quick student camera and persisted locally
 * until the teacher assigns it to a class/roll/student.
 */
data class PendingQuickPhoto(
    val id: String,
    val fileName: String,
    val capturedAtMs: Long,
    val savedToGallery: Boolean = false
)

data class QuickAssignResult(
    val success: Boolean,
    val savedToGallery: Boolean = false,
    val usedAutoPassportFit: Boolean = false,
    val messageBn: String = ""
)

/**
 * Manages:
 * 1) Persistent pending photo queue (`filesDir/pending_quick_photos/`)
 * 2) Original uncropped JPEG saving to device Gallery (`Pictures/Pathshala/...`)
 * 3) Assigning captured/queued photos to students with optional auto-passport crop
 * 4) Pure helper logic for roll progression and gallery filenames (unit-testable)
 */
object QuickStudentPhotoStore {
    private const val QUEUE_DIR = "pending_quick_photos"
    private const val INDEX_FILE = "queue_index.json"
    private const val GALLERY_ROOT = "Pathshala"
    private const val PREFS_NAME = "quick_student_photo_prefs"
    private const val KEY_SAVE_GALLERY = "save_original_to_gallery"
    private const val KEY_AUTO_PASSPORT = "auto_passport_fit"
    private const val KEY_FAST_MODE = "fast_batch_mode"
    private const val KEY_LAST_CLASS = "last_selected_class"
    private const val KEY_ONLY_MISSING = "only_missing_filter"

    private val _pendingPhotos = MutableStateFlow<List<PendingQuickPhoto>>(emptyList())
    val pendingPhotos: StateFlow<List<PendingQuickPhoto>> = _pendingPhotos.asStateFlow()

    @Volatile
    private var loaded = false

    fun queueDir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, QUEUE_DIR).apply {
            if (!exists()) mkdirs()
        }

    fun photoFile(ctx: Context, photo: PendingQuickPhoto): File =
        File(queueDir(ctx), photo.fileName)

    private fun indexFile(ctx: Context): File =
        File(queueDir(ctx), INDEX_FILE)

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val items = loadIndexFromDisk(ctx.applicationContext)
            _pendingPhotos.value = items
            loaded = true
        }
    }

    fun refresh(ctx: Context) {
        synchronized(this) {
            _pendingPhotos.value = loadIndexFromDisk(ctx.applicationContext)
            loaded = true
        }
    }

    private fun loadIndexFromDisk(ctx: Context): List<PendingQuickPhoto> {
        val dir = queueDir(ctx)
        val idxFile = indexFile(ctx)
        if (!idxFile.exists()) return emptyList()
        return runCatching {
            val raw = idxFile.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            val result = mutableListOf<PendingQuickPhoto>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val fileName = obj.optString("fileName").trim()
                if (id.isBlank() || fileName.isBlank()) continue
                val f = File(dir, fileName)
                if (!f.exists() || f.length() <= 0L) continue
                result.add(
                    PendingQuickPhoto(
                        id = id,
                        fileName = fileName,
                        capturedAtMs = obj.optLong("capturedAtMs", f.lastModified()),
                        savedToGallery = obj.optBoolean("savedToGallery", false)
                    )
                )
            }
            result.sortedBy { it.capturedAtMs }
        }.getOrDefault(emptyList())
    }

    private fun persistIndexToDisk(ctx: Context, items: List<PendingQuickPhoto>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("fileName", item.fileName)
                        put("capturedAtMs", item.capturedAtMs)
                        put("savedToGallery", item.savedToGallery)
                    }
                )
            }
            val target = indexFile(ctx)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    // --- Lightweight Preferences ---

    fun getSaveOriginalToGallery(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SAVE_GALLERY, true)

    fun setSaveOriginalToGallery(ctx: Context, value: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SAVE_GALLERY, value).apply()
    }

    fun getAutoPassportFit(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_PASSPORT, false)

    fun setAutoPassportFit(ctx: Context, value: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_PASSPORT, value).apply()
    }

    fun getFastBatchMode(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_FAST_MODE, false)

    fun setFastBatchMode(ctx: Context, value: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_FAST_MODE, value).apply()
    }

    fun getLastSelectedClass(ctx: Context): Int =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LAST_CLASS, 0)

    fun setLastSelectedClass(ctx: Context, cls: Int) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_LAST_CLASS, cls).apply()
    }

    fun getOnlyMissingFilter(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONLY_MISSING, false)

    fun setOnlyMissingFilter(ctx: Context, value: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ONLY_MISSING, value).apply()
    }

    // --- Queue Operations ---

    suspend fun enqueueOriginalBytes(
        ctx: Context,
        originalBytes: ByteArray,
        saveToGalleryNow: Boolean
    ): PendingQuickPhoto? = withContext(Dispatchers.IO) {
        if (originalBytes.isEmpty()) return@withContext null
        val appCtx = ctx.applicationContext
        ensureLoaded(appCtx)
        val id = UUID.randomUUID().toString()
        val fileName = "q_${System.currentTimeMillis()}_${id.take(6)}.jpg"
        val target = File(queueDir(appCtx), fileName)
        val ok = runCatching {
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(originalBytes)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            true
        }.getOrDefault(false)
        if (!ok) return@withContext null

        val galleryOk = if (saveToGalleryNow) {
            saveUnassignedOriginalToGallery(appCtx, originalBytes, System.currentTimeMillis())
        } else {
            false
        }
        val item = PendingQuickPhoto(
            id = id,
            fileName = fileName,
            capturedAtMs = System.currentTimeMillis(),
            savedToGallery = galleryOk
        )
        synchronized(this) {
            val updated = _pendingPhotos.value + item
            _pendingPhotos.value = updated
            persistIndexToDisk(appCtx, updated)
        }
        item
    }

    suspend fun markSavedToGallery(ctx: Context, photoId: String) = withContext(Dispatchers.IO) {
        val appCtx = ctx.applicationContext
        ensureLoaded(appCtx)
        synchronized(this) {
            val updated = _pendingPhotos.value.map {
                if (it.id == photoId) it.copy(savedToGallery = true) else it
            }
            _pendingPhotos.value = updated
            persistIndexToDisk(appCtx, updated)
        }
    }

    suspend fun removePending(ctx: Context, photoId: String) = withContext(Dispatchers.IO) {
        val appCtx = ctx.applicationContext
        ensureLoaded(appCtx)
        val toDelete = synchronized(this) {
            val target = _pendingPhotos.value.firstOrNull { it.id == photoId }
            val updated = _pendingPhotos.value.filterNot { it.id == photoId }
            _pendingPhotos.value = updated
            persistIndexToDisk(appCtx, updated)
            target
        }
        if (toDelete != null) {
            runCatching { photoFile(appCtx, toDelete).delete() }
        }
    }

    suspend fun readPendingBytes(ctx: Context, photo: PendingQuickPhoto): ByteArray? =
        withContext(Dispatchers.IO) {
            val f = photoFile(ctx.applicationContext, photo)
            if (!f.exists() || f.length() <= 0L) return@withContext null
            runCatching { f.readBytes() }.getOrNull()?.takeIf { it.isNotEmpty() }
        }

    // --- Orientation-Safe Decode ---

    fun decodeOrientedBitmap(bytes: ByteArray, maxSide: Int = 1600): Bitmap? {
        if (bytes.isEmpty()) return null
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var sample = 1
            val longest = max(rawW, rawH)
            while (longest / (sample * 2) >= maxSide) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            val orient = runCatching {
                ExifInterface(ByteArrayInputStream(bytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            applyExifOrientation(bmp, orient)
        }.getOrNull()
    }

    private fun applyExifOrientation(src: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return src
        }
        return runCatching {
            val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            if (rotated !== src && !src.isRecycled) src.recycle()
            rotated
        }.getOrDefault(src)
    }

    // --- Gallery Export (Original Uncropped JPEG) ---

    internal fun buildGallerySubfolder(classLabel: String): String {
        val clean = classLabel.trim()
            .replace(Regex("[/\\\\:*?\"<>|]+"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_', '.')
            .take(32)
            .ifBlank { "General" }
        return "$GALLERY_ROOT/$clean"
    }

    internal fun buildStudentGalleryFileName(roll: Int, name: String, timestampMs: Long): String {
        val rollStr = bn(roll.coerceIn(0, 9999).toString().padStart(2, '0'))
        val safeName = name.trim()
            .replace(Regex("[/\\\\:*?\"<>|]+"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_', '.')
            .take(32)
            .ifBlank { "শিক্ষার্থী" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMs))
        return "${rollStr}_${safeName}_${stamp}.jpg"
    }

    suspend fun saveAssignedOriginalToGallery(
        ctx: Context,
        originalBytes: ByteArray,
        classLabel: String,
        roll: Int,
        studentName: String,
        timestampMs: Long = System.currentTimeMillis()
    ): Boolean = withContext(Dispatchers.IO) {
        val subDir = buildGallerySubfolder(classLabel)
        val fileName = buildStudentGalleryFileName(roll, studentName, timestampMs)
        writeJpegToMediaStore(ctx.applicationContext, originalBytes, subDir, fileName)
    }

    suspend fun saveUnassignedOriginalToGallery(
        ctx: Context,
        originalBytes: ByteArray,
        timestampMs: Long = System.currentTimeMillis()
    ): Boolean = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(timestampMs))
        val fileName = "Photo_${stamp}.jpg"
        writeJpegToMediaStore(ctx.applicationContext, originalBytes, "$GALLERY_ROOT/অনির্ধারিত", fileName)
    }

    private fun writeJpegToMediaStore(
        ctx: Context,
        bytes: ByteArray,
        relativeSubDir: String,
        fileName: String
    ): Boolean {
        if (bytes.isEmpty()) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$relativeSubDir")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: error("Output stream unavailable")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    true
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    false
                }
            } else {
                @Suppress("DEPRECATION")
                val root = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val dir = File(root, relativeSubDir).apply { if (!exists()) mkdirs() }
                val target = File(dir, fileName)
                FileOutputStream(target).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                MediaScannerConnection.scanFile(ctx, arrayOf(target.absolutePath), arrayOf("image/jpeg"), null)
                true
            }
        }.getOrDefault(false)
    }

    // --- Assign Photo to Student ---

    suspend fun assignPhotoToStudent(
        ctx: Context,
        student: Student,
        classLabel: String,
        originalBytes: ByteArray,
        autoPassportFit: Boolean,
        saveOriginalToGallery: Boolean,
        alreadySavedToGallery: Boolean = false,
        pendingPhotoId: String? = null
    ): QuickAssignResult = withContext(Dispatchers.IO) {
        val appCtx = ctx.applicationContext
        if (originalBytes.isEmpty()) {
            return@withContext QuickAssignResult(success = false, messageBn = "ছবির তথ্য পাওয়া যায়নি")
        }
        val oriented = decodeOrientedBitmap(originalBytes, maxSide = 1600)
            ?: return@withContext QuickAssignResult(success = false, messageBn = "ছবি পড়া যায়নি")

        try {
            // Always preserve uncropped original as master photo
            StudentPhotoStore.saveMasterPhotoBitmap(appCtx, student.id, oriented)

            var appliedPassport = false
            val displayBitmap = if (autoPassportFit) {
                runCatching {
                    val prepared = PassportPhotoEngine.analyzeForPassport(oriented, appCtx)
                    val size = PassportPhotoPrefsStore.load(appCtx)
                    val rendered = PassportPhotoEngine.renderPassportBitmap(
                        source = prepared,
                        settings = PassportEditSettings(
                            autoCrop = true,
                            autoStraighten = true,
                            removeBg = false,
                            smartEnhance = true,
                            selectedFaceIndex = prepared.primaryFaceIndex
                        ),
                        outputWidth = size.saveWidth,
                        outputHeight = size.saveHeight
                    )
                    appliedPassport = true
                    rendered
                }.getOrDefault(oriented)
            } else {
                oriented
            }

            val saved = StudentPhotoStore.savePhotoBitmap(appCtx, student.id, displayBitmap)
            if (displayBitmap !== oriented && !displayBitmap.isRecycled) displayBitmap.recycle()
            if (saved == null) {
                return@withContext QuickAssignResult(success = false, messageBn = "ছবি সেভ করা যায়নি")
            }

            val gallerySaved = if (saveOriginalToGallery && !alreadySavedToGallery) {
                saveAssignedOriginalToGallery(
                    ctx = appCtx,
                    originalBytes = originalBytes,
                    classLabel = classLabel,
                    roll = student.roll,
                    studentName = student.name
                )
            } else {
                alreadySavedToGallery
            }

            if (!pendingPhotoId.isNullOrBlank()) {
                removePending(appCtx, pendingPhotoId)
            }

            val suffix = buildString {
                if (appliedPassport) append(" · পাসপোর্ট ফিট")
                if (gallerySaved && !alreadySavedToGallery) append(" · গ্যালারিতে মূল ছবি সেভ")
            }
            QuickAssignResult(
                success = true,
                savedToGallery = gallerySaved,
                usedAutoPassportFit = appliedPassport,
                messageBn = "${student.name.ifBlank { "শিক্ষার্থী" }} (রোল ${bn(student.roll.toString())}) সেভ হয়েছে$suffix"
            )
        } finally {
            if (!oriented.isRecycled) oriented.recycle()
        }
    }

    // --- Pure Helper Logic for Class/Roll Progression ---

    fun sortStudentsByRoll(students: List<Student>, cls: Int): List<Student> =
        students
            .filter { it.cls == cls }
            .sortedWith(compareBy({ it.roll }, { fromBn(it.roll.toString()) }, { it.name }))

    fun pickNextStudentId(
        classStudents: List<Student>,
        currentStudentId: String?,
        existingPhotoIds: Set<String>,
        onlyMissing: Boolean
    ): String? {
        if (classStudents.isEmpty()) return null
        val curIdx = classStudents.indexOfFirst { it.id == currentStudentId }
        val searchPool = if (curIdx >= 0) {
            classStudents.drop(curIdx + 1) + classStudents.take(curIdx)
        } else {
            classStudents
        }
        return if (onlyMissing) {
            searchPool.firstOrNull { it.id !in existingPhotoIds }?.id
                ?: classStudents.firstOrNull { it.id !in existingPhotoIds }?.id
        } else {
            if (curIdx >= 0 && curIdx + 1 < classStudents.size) {
                classStudents[curIdx + 1].id
            } else {
                classStudents.first().id
            }
        }
    }

    fun pickInitialStudentId(
        classStudents: List<Student>,
        existingPhotoIds: Set<String>,
        onlyMissing: Boolean
    ): String? {
        if (classStudents.isEmpty()) return null
        return if (onlyMissing) {
            classStudents.firstOrNull { it.id !in existingPhotoIds }?.id ?: classStudents.first().id
        } else {
            classStudents.firstOrNull { it.id !in existingPhotoIds }?.id ?: classStudents.first().id
        }
    }
}
