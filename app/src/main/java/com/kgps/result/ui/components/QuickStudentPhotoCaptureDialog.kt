package com.kgps.result.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings as AndroidSettings
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentPhotoStore
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.photo.QuickStudentPhotoStore
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

private enum class QuickPhotoScreenMode {
    CAMERA,
    ASSIGN_CAPTURED,
    PENDING_QUEUE,
    ASSIGN_QUEUED
}

/**
 * Full-screen quick student photo capture dialog featuring:
 * - Live CameraX preview with facial oval + neck + curved shoulder alignment guide
 * - Default preview-after-capture workflow ("অ্যাসাইন করুন" or "পরে মেলাব")
 * - Optional "দ্রুত মোড" (instant continuous capture directly into the persistent queue)
 * - Auto-advancing Class -> Roll -> Name selection backed by app's real students
 * - Optional original uncropped JPEG saving to device Gallery (`Pictures/Pathshala/...`)
 * - Optional auto-passport crop & straighten (while preserving uncropped original master)
 */
@Composable
fun QuickStudentPhotoCaptureDialog(
    students: List<Student>,
    settings: Settings,
    availableClasses: List<Int>,
    initialClass: Int,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        QuickStudentPhotoStore.ensureLoaded(context)
    }

    val pendingPhotos by QuickStudentPhotoStore.pendingPhotos.collectAsStateWithLifecycle()
    val photoVersion by StudentPhotoStore.photoVersion.collectAsStateWithLifecycle()

    // Existing photo lookup refreshed whenever StudentPhotoStore changes
    val existingPhotoIds = remember(students, photoVersion) {
        students.asSequence()
            .filter { StudentPhotoStore.hasPhoto(context, it.id) }
            .map { it.id }
            .toSet()
    }

    // Persistent preferences
    var saveOriginalToGallery by remember {
        mutableStateOf(QuickStudentPhotoStore.getSaveOriginalToGallery(context))
    }
    var autoPassportFit by remember {
        mutableStateOf(QuickStudentPhotoStore.getAutoPassportFit(context))
    }
    var fastBatchMode by remember {
        mutableStateOf(QuickStudentPhotoStore.getFastBatchMode(context))
    }
    var onlyMissing by remember {
        mutableStateOf(QuickStudentPhotoStore.getOnlyMissingFilter(context))
    }

    // Class & student selection state (auto-advances by roll!)
    var selectedClass by remember(availableClasses) {
        val saved = QuickStudentPhotoStore.getLastSelectedClass(context)
        val picked = when {
            initialClass > 0 && initialClass in availableClasses -> initialClass
            saved > 0 && saved in availableClasses -> saved
            else -> availableClasses.firstOrNull() ?: 0
        }
        mutableIntStateOf(picked)
    }
    val classStudents = remember(students, selectedClass) {
        QuickStudentPhotoStore.sortStudentsByRoll(students, selectedClass)
    }
    var selectedStudentId by remember(selectedClass, classStudents) {
        mutableStateOf(
            QuickStudentPhotoStore.pickInitialStudentId(
                classStudents = classStudents,
                existingPhotoIds = existingPhotoIds,
                onlyMissing = onlyMissing
            )
        )
    }
    val selectedStudent = remember(classStudents, selectedStudentId) {
        classStudents.firstOrNull { it.id == selectedStudentId } ?: classStudents.firstOrNull()
    }

    // Navigation & transient capture state
    var mode by remember { mutableStateOf(QuickPhotoScreenMode.CAMERA) }
    var capturedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var capturedPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var activeQueueIndex by remember { mutableIntStateOf(0) }
    var queuePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var queueBytes by remember { mutableStateOf<ByteArray?>(null) }
    var lastThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var isCapturing by remember { mutableStateOf(false) }
    var isAssigning by remember { mutableStateOf(false) }
    var isSavingGalleryBatch by remember { mutableStateOf(false) }
    var shutterFlashTrigger by remember { mutableStateOf(false) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    // Camera controls
    var flashEnabled by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var classPickerOpen by remember { mutableStateOf(false) }

    // Permission handling
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val handleImportedGalleryUris: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                if (uris.size == 1 && !fastBatchMode) {
                    val uri = uris.first()
                    val loaded = withContext(Dispatchers.IO) {
                        val bytes = runCatching {
                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        }.getOrNull()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val bmp = QuickStudentPhotoStore.decodeOrientedBitmap(bytes, maxSide = 1280)
                            if (bmp != null) bytes to bmp else null
                        } else null
                    }
                    if (loaded != null) {
                        capturedBytes = loaded.first
                        capturedPreviewBitmap = loaded.second
                        mode = QuickPhotoScreenMode.ASSIGN_CAPTURED
                    } else {
                        onMessage("গ্যালারির ছবি পড়া যায়নি")
                    }
                } else {
                    var imported = 0
                    for (uri in uris) {
                        val bytes = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            }.getOrNull()
                        }
                        if (bytes != null && bytes.isNotEmpty()) {
                            val queued = QuickStudentPhotoStore.enqueueOriginalBytes(
                                ctx = context,
                                originalBytes = bytes,
                                saveToGalleryNow = false
                            )
                            if (queued != null) imported++
                        }
                    }
                    if (imported > 0) {
                        onMessage("${bn(imported.toString())} টি ছবি গ্যালারি থেকে যুক্ত হয়েছে")
                        mode = QuickPhotoScreenMode.PENDING_QUEUE
                    } else {
                        onMessage("গ্যালারির ছবি আনা যায়নি")
                    }
                }
            }
        }
    }

    val galleryMultiGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris -> if (uris.isNotEmpty()) handleImportedGalleryUris(uris) }

    val galleryMultiPhotoPickerFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris -> if (uris.isNotEmpty()) handleImportedGalleryUris(uris) }

    val openGalleryImport: () -> Unit = {
        runCatching {
            galleryMultiGetContentLauncher.launch("image/*")
        }.onFailure {
            runCatching {
                galleryMultiPhotoPickerFallback.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                onMessage("গ্যালারি খোলা যায়নি")
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Load last captured thumbnail from queue on open if any
    LaunchedEffect(pendingPhotos.lastOrNull()?.id) {
        val last = pendingPhotos.lastOrNull() ?: run {
            lastThumbBitmap = null
            return@LaunchedEffect
        }
        lastThumbBitmap = withContext(Dispatchers.IO) {
            val bytes = QuickStudentPhotoStore.readPendingBytes(context, last) ?: return@withContext null
            QuickStudentPhotoStore.decodeOrientedBitmap(bytes, maxSide = 160)
        }
    }

    // Load active pending photo when reviewing queue
    val activeQueuePhoto = pendingPhotos.getOrNull(activeQueueIndex)
    LaunchedEffect(mode, activeQueuePhoto?.id) {
        if (mode != QuickPhotoScreenMode.ASSIGN_QUEUED || activeQueuePhoto == null) return@LaunchedEffect
        queuePreviewBitmap = null
        queueBytes = null
        val loaded = withContext(Dispatchers.IO) {
            val bytes = QuickStudentPhotoStore.readPendingBytes(context, activeQueuePhoto) ?: return@withContext null
            val bmp = QuickStudentPhotoStore.decodeOrientedBitmap(bytes, maxSide = 1280) ?: return@withContext null
            bytes to bmp
        }
        queueBytes = loaded?.first
        queuePreviewBitmap = loaded?.second
    }

    // Clean shutter flash pulse
    LaunchedEffect(shutterFlashTrigger) {
        if (shutterFlashTrigger) {
            delay(130L)
            shutterFlashTrigger = false
        }
    }
    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(750L)
            focusTapOffset = null
        }
    }

    // Apply flash updates live without rebinding
    LaunchedEffect(flashEnabled, imageCapture) {
        imageCapture?.flashMode = if (flashEnabled && !useFrontCamera) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    // Sync selectedStudentId if class changes
    fun selectClass(newClass: Int) {
        selectedClass = newClass
        QuickStudentPhotoStore.setLastSelectedClass(context, newClass)
        val sorted = QuickStudentPhotoStore.sortStudentsByRoll(students, newClass)
        selectedStudentId = QuickStudentPhotoStore.pickInitialStudentId(
            classStudents = sorted,
            existingPhotoIds = existingPhotoIds,
            onlyMissing = onlyMissing
        )
    }

    fun captureShot() {
        val cap = imageCapture ?: return
        if (isCapturing) return
        isCapturing = true
        shutterFlashTrigger = true
        val tmpFile = File(context.cacheDir, "quick_cam_${System.currentTimeMillis()}.jpg")
        val outputOpts = ImageCapture.OutputFileOptions.Builder(tmpFile).build()
        cap.takePicture(
            outputOpts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        val bytes = withContext(Dispatchers.IO) {
                            runCatching { tmpFile.readBytes() }.getOrNull().also {
                                runCatching { tmpFile.delete() }
                            }
                        }
                        if (bytes == null || bytes.isEmpty()) {
                            isCapturing = false
                            onMessage("ছবি সংরক্ষণ করা যায়নি, আবার চেষ্টা করুন")
                            return@launch
                        }
                        if (fastBatchMode) {
                            val item = QuickStudentPhotoStore.enqueueOriginalBytes(
                                ctx = context,
                                originalBytes = bytes,
                                saveToGalleryNow = saveOriginalToGallery
                            )
                            isCapturing = false
                            if (item != null) {
                                onMessage("অপেক্ষমাণ তালিকায় জমা হয়েছে (${bn(pendingPhotos.size.toString())})")
                            } else {
                                onMessage("ছবি জমা করা যায়নি")
                            }
                        } else {
                            val preview = withContext(Dispatchers.IO) {
                                QuickStudentPhotoStore.decodeOrientedBitmap(bytes, maxSide = 1280)
                            }
                            capturedBytes = bytes
                            capturedPreviewBitmap = preview
                            isCapturing = false
                            mode = QuickPhotoScreenMode.ASSIGN_CAPTURED
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runCatching { tmpFile.delete() }
                    isCapturing = false
                    onMessage("ছবি তোলা যায়নি: ${exception.message ?: "ত্রুটি"}")
                }
            }
        )
    }

    fun clearCapturedTransient() {
        capturedBytes = null
        capturedPreviewBitmap = null
    }

    fun handleBack() {
        when (mode) {
            QuickPhotoScreenMode.CAMERA -> onDismiss()
            QuickPhotoScreenMode.ASSIGN_CAPTURED -> {
                clearCapturedTransient()
                mode = QuickPhotoScreenMode.CAMERA
            }
            QuickPhotoScreenMode.PENDING_QUEUE -> mode = QuickPhotoScreenMode.CAMERA
            QuickPhotoScreenMode.ASSIGN_QUEUED -> mode = QuickPhotoScreenMode.PENDING_QUEUE
        }
    }

    Dialog(
        onDismissRequest = { handleBack() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { handleBack() }

        when (mode) {
            QuickPhotoScreenMode.ASSIGN_CAPTURED -> {
                QuickPhotoAssignContent(
                    previewBitmap = capturedPreviewBitmap,
                    settings = settings,
                    availableClasses = availableClasses,
                    selectedClass = selectedClass,
                    classStudents = classStudents,
                    selectedStudent = selectedStudent,
                    existingPhotoIds = existingPhotoIds,
                    onlyMissing = onlyMissing,
                    saveOriginalToGallery = saveOriginalToGallery,
                    autoPassportFit = autoPassportFit,
                    isFromQueue = false,
                    isBusy = isAssigning,
                    onSelectClass = { selectClass(it) },
                    onSelectStudent = { selectedStudentId = it.id },
                    onToggleOnlyMissing = { v ->
                        onlyMissing = v
                        QuickStudentPhotoStore.setOnlyMissingFilter(context, v)
                    },
                    onToggleSaveGallery = { v ->
                        saveOriginalToGallery = v
                        QuickStudentPhotoStore.setSaveOriginalToGallery(context, v)
                    },
                    onToggleAutoPassport = { v ->
                        autoPassportFit = v
                        QuickStudentPhotoStore.setAutoPassportFit(context, v)
                    },
                    onAssignAndNext = {
                        val st = selectedStudent ?: return@QuickPhotoAssignContent
                        val bytes = capturedBytes ?: return@QuickPhotoAssignContent
                        if (isAssigning) return@QuickPhotoAssignContent
                        isAssigning = true
                        scope.launch {
                            val result = QuickStudentPhotoStore.assignPhotoToStudent(
                                ctx = context,
                                student = st,
                                classLabel = classNameBn(selectedClass, settings),
                                originalBytes = bytes,
                                autoPassportFit = autoPassportFit,
                                saveOriginalToGallery = saveOriginalToGallery
                            )
                            isAssigning = false
                            onMessage(result.messageBn)
                            if (result.success) {
                                val nextExisting = existingPhotoIds + st.id
                                selectedStudentId = QuickStudentPhotoStore.pickNextStudentId(
                                    classStudents = classStudents,
                                    currentStudentId = st.id,
                                    existingPhotoIds = nextExisting,
                                    onlyMissing = onlyMissing
                                )
                                clearCapturedTransient()
                                mode = QuickPhotoScreenMode.CAMERA
                            }
                        }
                    },
                    onSaveForLater = {
                        val bytes = capturedBytes ?: return@QuickPhotoAssignContent
                        if (isAssigning) return@QuickPhotoAssignContent
                        isAssigning = true
                        scope.launch {
                            val queued = QuickStudentPhotoStore.enqueueOriginalBytes(
                                ctx = context,
                                originalBytes = bytes,
                                saveToGalleryNow = saveOriginalToGallery
                            )
                            isAssigning = false
                            if (queued != null) {
                                onMessage("পরে মেলানোর জন্য জমা হয়েছে")
                                clearCapturedTransient()
                                mode = QuickPhotoScreenMode.CAMERA
                            } else {
                                onMessage("জমা করা যায়নি")
                            }
                        }
                    },
                    onRetakeOrClose = {
                        clearCapturedTransient()
                        mode = QuickPhotoScreenMode.CAMERA
                    }
                )
            }

            QuickPhotoScreenMode.PENDING_QUEUE -> {
                QuickPhotoPendingContent(
                    pendingPhotos = pendingPhotos,
                    isSavingGallery = isSavingGalleryBatch,
                    onBackToCamera = { mode = QuickPhotoScreenMode.CAMERA },
                    onOpenPhoto = { idx ->
                        activeQueueIndex = idx.coerceIn(0, (pendingPhotos.size - 1).coerceAtLeast(0))
                        mode = QuickPhotoScreenMode.ASSIGN_QUEUED
                    },
                    onDeletePhoto = { item ->
                        scope.launch {
                            QuickStudentPhotoStore.removePending(context, item.id)
                            onMessage("ছবি মুছে ফেলা হয়েছে")
                        }
                    },
                    onSaveAllToGallery = {
                        val unsaved = pendingPhotos.filter { !it.savedToGallery }
                        if (unsaved.isEmpty() || isSavingGalleryBatch) return@QuickPhotoPendingContent
                        isSavingGalleryBatch = true
                        scope.launch {
                            var savedCount = 0
                            for (item in unsaved) {
                                val bytes = QuickStudentPhotoStore.readPendingBytes(context, item) ?: continue
                                val ok = QuickStudentPhotoStore.saveUnassignedOriginalToGallery(
                                    ctx = context,
                                    originalBytes = bytes,
                                    timestampMs = item.capturedAtMs
                                )
                                if (ok) {
                                    QuickStudentPhotoStore.markSavedToGallery(context, item.id)
                                    savedCount++
                                }
                            }
                            isSavingGalleryBatch = false
                            onMessage("${bn(savedCount.toString())} টি মূল ছবি গ্যালারিতে সেভ হয়েছে")
                        }
                    },
                    onImportFromGallery = openGalleryImport
                )
            }

            QuickPhotoScreenMode.ASSIGN_QUEUED -> {
                val item = activeQueuePhoto
                QuickPhotoAssignContent(
                    previewBitmap = queuePreviewBitmap,
                    settings = settings,
                    availableClasses = availableClasses,
                    selectedClass = selectedClass,
                    classStudents = classStudents,
                    selectedStudent = selectedStudent,
                    existingPhotoIds = existingPhotoIds,
                    onlyMissing = onlyMissing,
                    saveOriginalToGallery = saveOriginalToGallery,
                    autoPassportFit = autoPassportFit,
                    isFromQueue = true,
                    queueIndex = activeQueueIndex,
                    queueTotal = pendingPhotos.size,
                    isBusy = isAssigning,
                    onSelectClass = { selectClass(it) },
                    onSelectStudent = { selectedStudentId = it.id },
                    onToggleOnlyMissing = { v ->
                        onlyMissing = v
                        QuickStudentPhotoStore.setOnlyMissingFilter(context, v)
                    },
                    onToggleSaveGallery = { v ->
                        saveOriginalToGallery = v
                        QuickStudentPhotoStore.setSaveOriginalToGallery(context, v)
                    },
                    onToggleAutoPassport = { v ->
                        autoPassportFit = v
                        QuickStudentPhotoStore.setAutoPassportFit(context, v)
                    },
                    onAssignAndNext = {
                        val targetItem = item ?: return@QuickPhotoAssignContent
                        val st = selectedStudent ?: return@QuickPhotoAssignContent
                        val bytes = queueBytes ?: return@QuickPhotoAssignContent
                        if (isAssigning) return@QuickPhotoAssignContent
                        isAssigning = true
                        scope.launch {
                            val result = QuickStudentPhotoStore.assignPhotoToStudent(
                                ctx = context,
                                student = st,
                                classLabel = classNameBn(selectedClass, settings),
                                originalBytes = bytes,
                                autoPassportFit = autoPassportFit,
                                saveOriginalToGallery = saveOriginalToGallery,
                                alreadySavedToGallery = targetItem.savedToGallery,
                                pendingPhotoId = targetItem.id
                            )
                            isAssigning = false
                            onMessage(result.messageBn)
                            if (result.success) {
                                val nextExisting = existingPhotoIds + st.id
                                selectedStudentId = QuickStudentPhotoStore.pickNextStudentId(
                                    classStudents = classStudents,
                                    currentStudentId = st.id,
                                    existingPhotoIds = nextExisting,
                                    onlyMissing = onlyMissing
                                )
                                val remaining = (pendingPhotos.size - 1).coerceAtLeast(0)
                                if (remaining == 0) {
                                    mode = QuickPhotoScreenMode.PENDING_QUEUE
                                } else {
                                    activeQueueIndex = activeQueueIndex.coerceIn(0, remaining - 1)
                                }
                            }
                        }
                    },
                    onRetakeOrClose = { mode = QuickPhotoScreenMode.PENDING_QUEUE },
                    onDeleteQueueItem = {
                        val targetItem = item ?: return@QuickPhotoAssignContent
                        scope.launch {
                            QuickStudentPhotoStore.removePending(context, targetItem.id)
                            val remaining = (pendingPhotos.size - 1).coerceAtLeast(0)
                            if (remaining == 0) {
                                mode = QuickPhotoScreenMode.PENDING_QUEUE
                            } else {
                                activeQueueIndex = activeQueueIndex.coerceIn(0, remaining - 1)
                            }
                            onMessage("ছবি মুছে ফেলা হয়েছে")
                        }
                    },
                    onPrevQueueItem = {
                        if (activeQueueIndex > 0) activeQueueIndex--
                    },
                    onNextQueueItem = {
                        if (activeQueueIndex + 1 < pendingPhotos.size) activeQueueIndex++
                    }
                )
            }

            QuickPhotoScreenMode.CAMERA -> {
                // Live portrait camera viewfinder
                val flashAlpha by animateFloatAsState(
                    targetValue = if (shutterFlashTrigger) 0.72f else 0f,
                    animationSpec = tween(durationMillis = if (shutterFlashTrigger) 40 else 160),
                    label = "shutter_flash"
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    if (!hasCameraPermission) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "ক্যামেরার অনুমতি প্রয়োজন",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "শিক্ষার্থীর ছবি তুলতে অ্যাপের ক্যামেরা ব্যবহারের অনুমতি দিন।",
                                color = Color.White.copy(alpha = 0.76f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("অনুমতি দিন", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("সেটিংস খুলুন", color = Color.White)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("বন্ধ করুন", color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    } else {
                        // CameraX PreviewView (rebinds cleanly when switching front/back lens)
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    setOnTouchListener { v, event ->
                                        if (event.action == MotionEvent.ACTION_UP) {
                                            v.performClick()
                                            val cam = boundCamera
                                            if (cam != null && v.width > 0 && v.height > 0) {
                                                val factory = SurfaceOrientedMeteringPointFactory(
                                                    v.width.toFloat(),
                                                    v.height.toFloat()
                                                )
                                                val pt = factory.createPoint(event.x, event.y)
                                                val action = FocusMeteringAction.Builder(pt)
                                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                                    .build()
                                                runCatching { cam.cameraControl.startFocusAndMetering(action) }
                                                focusTapOffset = Offset(event.x, event.y)
                                            }
                                        }
                                        true
                                    }
                                }
                            },
                            update = { previewView ->
                                val targetLensTag = if (useFrontCamera) "front" else "back"
                                if (previewView.tag == targetLensTag) return@AndroidView
                                previewView.tag = targetLensTag

                                val future = ProcessCameraProvider.getInstance(context)
                                future.addListener(
                                    {
                                        runCatching {
                                            val provider = future.get()
                                            val resolutionSelector = ResolutionSelector.Builder()
                                                .setAspectRatioStrategy(
                                                    AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                                                )
                                                .setResolutionStrategy(
                                                    ResolutionStrategy(
                                                        android.util.Size(1440, 1920),
                                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                                    )
                                                )
                                                .build()
                                            val previewUseCase = Preview.Builder()
                                                .setResolutionSelector(resolutionSelector)
                                                .build()
                                                .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                                            val captureUseCase = ImageCapture.Builder()
                                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                                .setResolutionSelector(resolutionSelector)
                                                .setFlashMode(
                                                    if (flashEnabled && !useFrontCamera) ImageCapture.FLASH_MODE_ON
                                                    else ImageCapture.FLASH_MODE_OFF
                                                )
                                                .build()
                                            previewView.display?.rotation?.let { rot ->
                                                runCatching { captureUseCase.targetRotation = rot }
                                            }
                                            val selector = if (useFrontCamera) {
                                                CameraSelector.DEFAULT_FRONT_CAMERA
                                            } else {
                                                CameraSelector.DEFAULT_BACK_CAMERA
                                            }
                                            provider.unbindAll()
                                            val cam = provider.bindToLifecycle(
                                                lifecycleOwner,
                                                selector,
                                                previewUseCase,
                                                captureUseCase
                                            )
                                            imageCapture = captureUseCase
                                            boundCamera = cam
                                            hasFlashUnit = cam.cameraInfo.hasFlashUnit()
                                            cameraError = null
                                        }.onFailure { err ->
                                            cameraError = "ক্যামেরা চালু করা যায়নি: ${err.message ?: "ত্রুটি"}"
                                        }
                                    },
                                    ContextCompat.getMainExecutor(context)
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Facial oval + neck + curved shoulder alignment guide
                        FaceAndShoulderGuideOverlay(
                            showGrid = showGrid,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Focus tap ring
                        focusTapOffset?.let { tap ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = EmeraldGrade,
                                    radius = 28.dp.toPx(),
                                    center = tap,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }

                        // Shutter flash
                        if (flashAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = flashAlpha))
                            )
                        }

                        // Camera error fallback banner
                        cameraError?.let { msg ->
                            Surface(
                                color = Color(0xD9B71C1C),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = msg,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(14.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Top overlay bar
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .background(Color(0x66000000))
                                .statusBarsPadding()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("quick_cam_close_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "দ্রুত ছবি তুলুন",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (fastBatchMode) "দ্রুত মোড চালু — ছবি জমছে"
                                    else "মুখ ও কাঁধ দাগের ভেতরে রাখুন",
                                    color = if (fastBatchMode) Color(0xFFFFE082) else Color.White.copy(alpha = 0.82f),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            if (hasFlashUnit && !useFrontCamera) {
                                IconButton(
                                    onClick = { flashEnabled = !flashEnabled },
                                    modifier = Modifier.testTag("quick_cam_flash_btn")
                                ) {
                                    Icon(
                                        imageVector = if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                        contentDescription = "ফ্ল্যাশ",
                                        tint = if (flashEnabled) Color(0xFFFFD54F) else Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showGrid = !showGrid },
                                modifier = Modifier.testTag("quick_cam_grid_btn")
                            ) {
                                Icon(
                                    imageVector = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                    contentDescription = "গ্রিড",
                                    tint = if (showGrid) EmeraldGrade else Color.White
                                )
                            }
                            IconButton(
                                onClick = { useFrontCamera = !useFrontCamera },
                                modifier = Modifier.testTag("quick_cam_switch_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "ক্যামেরা পরিবর্তন",
                                    tint = Color.White
                                )
                            }
                        }

                        // Bottom camera deck
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color(0x99081214))
                                .navigationBarsPadding()
                                .padding(top = 10.dp, bottom = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Mode toggles strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CameraToggleChip(
                                    label = "গ্যালারি থেকে আনুন",
                                    selected = false,
                                    icon = Icons.Rounded.PhotoLibrary,
                                    activeColor = TealPrimary,
                                    testTag = "quick_cam_gallery_import_chip",
                                    onClick = openGalleryImport
                                )
                                CameraToggleChip(
                                    label = "দ্রুত মোড",
                                    selected = fastBatchMode,
                                    icon = Icons.Rounded.Bolt,
                                    activeColor = Color(0xFFFFB300),
                                    testTag = "quick_cam_fast_mode_chip",
                                    onClick = {
                                        val next = !fastBatchMode
                                        fastBatchMode = next
                                        QuickStudentPhotoStore.setFastBatchMode(context, next)
                                        onMessage(
                                            if (next) "দ্রুত মোড চালু: ছবি সরাসরি অপেক্ষমাণ তালিকায় জমবে"
                                            else "প্রিভিউ মোড চালু: প্রতি ছবির পর অ্যাসাইন করা যাবে"
                                        )
                                    }
                                )
                                CameraToggleChip(
                                    label = "গ্যালারিতে মূল ছবি",
                                    selected = saveOriginalToGallery,
                                    icon = Icons.Rounded.SaveAlt,
                                    activeColor = EmeraldGrade,
                                    testTag = "quick_cam_gallery_chip",
                                    onClick = {
                                        val next = !saveOriginalToGallery
                                        saveOriginalToGallery = next
                                        QuickStudentPhotoStore.setSaveOriginalToGallery(context, next)
                                    }
                                )
                                CameraToggleChip(
                                    label = "অটো পাসপোর্ট ফিট",
                                    selected = autoPassportFit,
                                    icon = Icons.Rounded.AutoAwesome,
                                    activeColor = Color(0xFF4DD0E1),
                                    testTag = "quick_cam_auto_passport_chip",
                                    onClick = {
                                        val next = !autoPassportFit
                                        autoPassportFit = next
                                        QuickStudentPhotoStore.setAutoPassportFit(context, next)
                                    }
                                )
                            }

                            // Active target Class / Roll / Name pill (tap to change class quickly)
                            AnimatedVisibility(visible = !fastBatchMode, enter = fadeIn(), exit = fadeOut()) {
                                Box {
                                    Surface(
                                        color = Color(0xCC112A2E),
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 16.dp)
                                            .clickable { classPickerOpen = true }
                                            .testTag("quick_cam_target_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = EmeraldGrade,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (selectedStudent != null) {
                                                    "পরবর্তী: ${classNameBn(selectedClass, settings)} · রোল ${bn(selectedStudent.roll.toString())} · ${selectedStudent.name.ifBlank { "নামহীন" }}"
                                                } else if (selectedClass > 0) {
                                                    classNameBn(selectedClass, settings)
                                                } else {
                                                    "শ্রেণি নির্বাচন করুন"
                                                },
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = classPickerOpen,
                                        onDismissRequest = { classPickerOpen = false }
                                    ) {
                                        availableClasses.forEach { c ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = classNameBn(c, settings),
                                                        fontWeight = if (c == selectedClass) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (c == selectedClass) TealDark else Color.Unspecified
                                                    )
                                                },
                                                trailingIcon = if (c == selectedClass) {
                                                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary) }
                                                } else null,
                                                onClick = {
                                                    classPickerOpen = false
                                                    selectClass(c)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Shutter row: [Pending Queue Thumb]   (Shutter)   [Flip / Spacer]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 26.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Pending queue shortcut with live badge
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clickable { mode = QuickPhotoScreenMode.PENDING_QUEUE }
                                        .testTag("quick_cam_queue_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = Color(0xFF1A2D30),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
                                        modifier = Modifier.size(50.dp)
                                    ) {
                                        if (lastThumbBitmap != null && !lastThumbBitmap!!.isRecycled) {
                                            Image(
                                                bitmap = lastThumbBitmap!!.asImageBitmap(),
                                                contentDescription = "অপেক্ষমাণ ছবি",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoLibrary,
                                                    contentDescription = "অপেক্ষমাণ তালিকা",
                                                    tint = Color.White.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (pendingPhotos.isNotEmpty()) {
                                        Surface(
                                            color = AmberNotice,
                                            shape = CircleShape,
                                            border = BorderStroke(1.5.dp, Color.White),
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Text(
                                                text = bn(pendingPhotos.size.toString()),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                // Expressive circular shutter button
                                Surface(
                                    color = if (fastBatchMode) Color(0xFFFFB300) else Color.White,
                                    shape = CircleShape,
                                    border = BorderStroke(4.dp, if (fastBatchMode) Color.White else TealPrimary),
                                    modifier = Modifier
                                        .size(76.dp)
                                        .alpha(if (isCapturing) 0.7f else 1f)
                                        .clickable(enabled = !isCapturing) { captureShot() }
                                        .testTag("quick_cam_shutter_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isCapturing) {
                                            CircularProgressIndicator(
                                                color = TealDark,
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (fastBatchMode) Color(0xFFFFA000) else Color.White
                                                    )
                                            )
                                        }
                                    }
                                }

                                // Pending Queue text shortcut (or camera flip balance)
                                IconButton(
                                    onClick = { useFrontCamera = !useFrontCamera },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("quick_cam_flip_bottom_btn")
                                ) {
                                    Surface(
                                        color = Color(0x55FFFFFF),
                                        shape = CircleShape,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Cameraswitch,
                                                contentDescription = "ক্যামেরা ঘোরান",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
        }
    }
}

@Composable
private fun CameraToggleChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) activeColor.copy(alpha = 0.24f) else Color(0x88152326),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) activeColor else Color.White.copy(alpha = 0.28f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeColor else Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.88f),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/**
 * Draws a crisp, teacher-friendly portrait alignment overlay:
 * - Soft dark vignette outside a vertical passport-proportion window
 * - Dashed facial oval + subtle eye-level tick marks
 * - Neck & curved shoulder contour guide
 * - Optional rule-of-thirds grid
 */
@Composable
private fun FaceAndShoulderGuideOverlay(
    showGrid: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Portrait guide box centered slightly above middle (leaves room for bottom shutter deck)
        val guideW = (w * 0.72f).coerceAtMost(h * 0.50f)
        val guideH = guideW * (55f / 45f) // matches classic passport ratio
        val cx = w * 0.5f
        val topY = ((h * 0.44f) - guideH * 0.5f).coerceAtLeast(h * 0.11f)
        val leftX = cx - guideW * 0.5f
        val rightX = cx + guideW * 0.5f
        val bottomY = topY + guideH

        // Soft outer dimming leaving portrait frame crisp and clear
        val framePath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(leftX, topY, rightX, bottomY),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                )
            )
        }
        clipPath(framePath, clipOp = ClipOp.Difference) {
            drawRect(color = Color(0x66000000))
        }

        // Subtle frame border + bright corner brackets
        drawRoundRect(
            color = Color.White.copy(alpha = 0.40f),
            topLeft = Offset(leftX, topY),
            size = Size(guideW, guideH),
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )

        val cornerLen = 22.dp.toPx()
        val cornerStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        val cornerColor = Color(0xFF4DD0E1)
        // Top-left
        drawLine(cornerColor, Offset(leftX, topY + cornerLen), Offset(leftX, topY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(cornerColor, Offset(leftX, topY), Offset(leftX + cornerLen, topY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        // Top-right
        drawLine(cornerColor, Offset(rightX - cornerLen, topY), Offset(rightX, topY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(cornerColor, Offset(rightX, topY), Offset(rightX, topY + cornerLen), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        // Bottom-left
        drawLine(cornerColor, Offset(leftX, bottomY - cornerLen), Offset(leftX, bottomY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(cornerColor, Offset(leftX, bottomY), Offset(leftX + cornerLen, bottomY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        // Bottom-right
        drawLine(cornerColor, Offset(rightX - cornerLen, bottomY), Offset(rightX, bottomY), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(cornerColor, Offset(rightX, bottomY), Offset(rightX, bottomY - cornerLen), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)

        // Optional rule-of-thirds grid inside portrait window
        if (showGrid) {
            val gridColor = Color.White.copy(alpha = 0.28f)
            drawLine(gridColor, Offset(leftX + guideW / 3f, topY), Offset(leftX + guideW / 3f, bottomY), 1.dp.toPx())
            drawLine(gridColor, Offset(leftX + (guideW * 2f) / 3f, topY), Offset(leftX + (guideW * 2f) / 3f, bottomY), 1.dp.toPx())
            drawLine(gridColor, Offset(leftX, topY + guideH / 3f), Offset(rightX, topY + guideH / 3f), 1.dp.toPx())
            drawLine(gridColor, Offset(leftX, topY + (guideH * 2f) / 3f), Offset(rightX, topY + (guideH * 2f) / 3f), 1.dp.toPx())
        }

        val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
        val guideStroke = Stroke(width = 2.dp.toPx(), pathEffect = dash, cap = StrokeCap.Round)
        val guideColor = Color.White.copy(alpha = 0.88f)

        // Facial oval guide
        val headW = guideW * 0.50f
        val headH = guideH * 0.49f
        val headLeft = cx - headW * 0.5f
        val headTop = topY + guideH * 0.13f
        drawOval(
            color = guideColor,
            topLeft = Offset(headLeft, headTop),
            size = Size(headW, headH),
            style = guideStroke
        )

        // Eye-level alignment line (subtle horizontal ticks)
        val eyeY = headTop + headH * 0.44f
        drawLine(
            color = Color(0xAA4DD0E1),
            start = Offset(headLeft + headW * 0.08f, eyeY),
            end = Offset(headLeft + headW * 0.30f, eyeY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xAA4DD0E1),
            start = Offset(headLeft + headW * 0.70f, eyeY),
            end = Offset(headLeft + headW * 0.92f, eyeY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Neck + curved shoulder contour guide
        val chinY = headTop + headH
        val neckHalfW = headW * 0.24f
        val shoulderTopY = chinY + guideH * 0.08f
        val shoulderPath = Path().apply {
            // Left neck & shoulder curve
            moveTo(cx - neckHalfW, chinY - headH * 0.03f)
            quadraticTo(cx - neckHalfW * 1.05f, shoulderTopY * 0.5f + chinY * 0.5f, cx - headW * 0.42f, shoulderTopY)
            quadraticTo(cx - guideW * 0.46f, shoulderTopY + guideH * 0.04f, leftX + guideW * 0.03f, bottomY)
            // Right neck & shoulder curve
            moveTo(cx + neckHalfW, chinY - headH * 0.03f)
            quadraticTo(cx + neckHalfW * 1.05f, shoulderTopY * 0.5f + chinY * 0.5f, cx + headW * 0.42f, shoulderTopY)
            quadraticTo(cx + guideW * 0.46f, shoulderTopY + guideH * 0.04f, rightX - guideW * 0.03f, bottomY)
        }
        drawPath(
            path = shoulderPath,
            color = guideColor,
            style = guideStroke
        )

        // Keep unused variable warning away
        @Suppress("UNUSED_EXPRESSION")
        cornerStroke
    }
}
