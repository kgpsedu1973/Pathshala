package com.kgps.result.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.provider.OpenableColumns
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kgps.result.SavedTemplate
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import com.kgps.result.Student
import com.kgps.result.TemplateMakerLocalStore
import com.kgps.result.backup.DriveAuthOutcome
import com.kgps.result.backup.GoogleDriveBackupClient
import com.kgps.result.office.OfficeAlign
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeBorderStyle
import com.kgps.result.office.OfficeCell
import com.kgps.result.office.OfficeDocStore
import com.kgps.result.office.OfficeDocVersion
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeExportFormat
import com.kgps.result.office.OfficeFontFamily
import com.kgps.result.office.OfficeFontHelper
import com.kgps.result.office.OfficeFormatExporter
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeListType
import com.kgps.result.office.OfficeNumeralMode
import com.kgps.result.office.OfficeOrientation
import com.kgps.result.office.OfficePdfExporter
import com.kgps.result.office.OfficePresetStore
import com.kgps.result.office.OfficeQuickPreset
import com.kgps.result.office.OfficeTextStylePreset
import com.kgps.result.office.defaultTableRows
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class SelectedTableCell(val tableId: String, val rowIdx: Int, val colIdx: Int)

private data class CopiedTextStyle(
    val fontSizeSp: Float,
    val fontFamily: OfficeFontFamily,
    val fontId: String,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val strikethrough: Boolean,
    val subscript: Boolean,
    val superscript: Boolean,
    val textColorInt: Int,
    val highlightColorInt: Int,
    val align: OfficeAlign,
    val lineSpacing: Float
)

@Composable
fun OfficeStudioScreen(
    settings: Settings = Settings(),
    students: List<Student> = emptyList(),
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var docs by remember { mutableStateOf<List<OfficeDocument>>(emptyList()) }
    var folders by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedFolderFilter by remember { mutableStateOf("__ALL__") }
    var recoveryDraft by remember { mutableStateOf<OfficeDocument?>(null) }
    var activeDoc by remember { mutableStateOf<OfficeDocument?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedBlockId by remember { mutableStateOf<String?>(null) }
    var selectedCell by remember { mutableStateOf<SelectedTableCell?>(null) }
    var activeRibbonTab by remember { mutableStateOf(OfficeRibbonTab.HOME) }
    var ribbonExpanded by remember { mutableStateOf(true) }
    var readingMode by remember { mutableStateOf(false) }
    var showRuler by remember { mutableStateOf(false) }
    var darkCanvas by remember { mutableStateOf(true) }
    var copiedFormat by remember { mutableStateOf<CopiedTextStyle?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var showZoomBar by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<OfficeDocument>() }
    val redoStack = remember { mutableStateListOf<OfficeDocument>() }
    var isSaving by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    var smartPresets by remember { mutableStateOf<List<OfficeQuickPreset>>(emptyList()) }
    var userPresets by remember { mutableStateOf<List<OfficeQuickPreset>>(emptyList()) }
    var docVersions by remember { mutableStateOf<List<OfficeDocVersion>>(emptyList()) }

    // Dialog states
    var showTemplatePicker by remember { mutableStateOf(false) }
    var availableTemplates by remember { mutableStateOf<List<SavedTemplate>>(emptyList()) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showPresetsDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showSymbolsDialog by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var showMailMergeDialog by remember { mutableStateOf(false) }
    var showGoToDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showHeaderFooterDialog by remember { mutableStateOf(false) }
    var showWordCountDialog by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var pendingUnlockDoc by remember { mutableStateOf<OfficeDocument?>(null) }
    var pendingDeleteDoc by remember { mutableStateOf<OfficeDocument?>(null) }

    // Pending external save format for SAF CreateDocument or Drive consent
    var pendingSafBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingDrivePayload by remember { mutableStateOf<Triple<String, String, ByteArray>?>(null) }

    // Initial load
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            docs = OfficeDocStore.loadAll(ctx)
            folders = OfficeDocStore.loadFolders(ctx)
            recoveryDraft = OfficeDocStore.loadRecoveryDraft(ctx)
            userPresets = OfficePresetStore.loadUserPresets(ctx)
            smartPresets = OfficePresetStore.buildSmartSchoolPresets(ctx, settings)
        }
    }

    // Debounced auto-save + crash-recovery draft
    LaunchedEffect(activeDoc) {
        val current = activeDoc ?: return@LaunchedEffect
        delay(650)
        isSaving = true
        val savedList = withContext(Dispatchers.IO) {
            OfficeDocStore.saveRecoveryDraft(ctx, current)
            OfficeDocStore.upsert(ctx, current)
        }
        docs = savedList
        isSaving = false
    }

    // SAF CreateDocument launcher (zero-permission Internal Storage Save!)
    val safSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val bytes = pendingSafBytes
        pendingSafBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { OfficeFormatExporter.writeToUri(ctx, uri, bytes) }
                if (res.isSuccess) onMessage("ফোনের স্টোরেজে সফলভাবে সেভ হয়েছে")
                else onMessage("সেভ ব্যর্থ হয়েছে: ${res.exceptionOrNull()?.message ?: "ত্রুটি"}")
            }
        }
    }

    // Google Drive upload executor
    fun uploadPendingToDrive(accessToken: String) {
        val payload = pendingDrivePayload ?: return
        pendingDrivePayload = null
        val (fileName, mimeType, bytes) = payload
        isExporting = true
        scope.launch {
            try {
                val folderRes = GoogleDriveBackupClient.ensureOfficeDocsFolder(accessToken)
                val folderId = folderRes.getOrThrow()
                val uploadRes = GoogleDriveBackupClient.uploadBinaryFileToFolder(
                    accessToken = accessToken,
                    folderId = folderId,
                    fileName = fileName,
                    mimeType = mimeType,
                    bytes = bytes
                )
                if (uploadRes.isSuccess) {
                    onMessage("Google Drive-এ সফলভাবে সেভ হয়েছে: $fileName")
                } else {
                    onMessage("Drive আপলোড ব্যর্থ: ${uploadRes.exceptionOrNull()?.message ?: "ত্রুটি"}")
                }
            } catch (e: Exception) {
                onMessage("Google Drive ত্রুটি: ${e.message ?: "সংযোগ ব্যর্থ"}")
            } finally {
                isExporting = false
            }
        }
    }

    // Drive OAuth consent launcher
    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val outcome = GoogleDriveBackupClient.handleConsentResult(ctx, result.data)
            if (outcome is DriveAuthOutcome.Authorized) {
                uploadPendingToDrive(outcome.accessToken)
            } else {
                pendingDrivePayload = null
                onMessage("Google Drive অনুমতি সম্পন্ন হয়নি")
            }
        } else {
            pendingDrivePayload = null
            onMessage("Google Drive আপলোড বাতিল হয়েছে")
        }
    }

    // SAF OpenDocument launcher (Import DOCX / HTML / TXT)
    val openExternalFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val displayName = withContext(Dispatchers.IO) {
                    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }
                val res = withContext(Dispatchers.IO) { OfficeFormatExporter.importFromUri(ctx, uri, displayName) }
                val imported = res.getOrNull()
                if (imported != null) {
                    docs = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, imported) }
                    activeDoc = imported
                    selectedBlockId = imported.blocks.firstOrNull()?.id
                    onMessage("'${imported.title}' খোলা হয়েছে")
                } else {
                    onMessage("ফাইলটি খোলা যায়নি: ${res.exceptionOrNull()?.message ?: "ত্রুটি"}")
                }
            }
        }
    }

    // Zero-permission Photo Picker for ImageBlock insertion
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && activeDoc != null) {
            scope.launch {
                val fileName = withContext(Dispatchers.IO) { OfficeDocStore.saveImageFromUri(ctx, uri) }
                if (fileName != null) {
                    val imgBlock = OfficeBlock.ImageBlock(imageFileName = fileName, caption = "", widthFraction = 0.65f, align = OfficeAlign.CENTER)
                    val cur = activeDoc!!
                    undoStack.add(cur)
                    val idx = cur.blocks.indexOfFirst { it.id == selectedBlockId }.let { if (it >= 0) it + 1 else cur.blocks.size }
                    val mut = cur.blocks.toMutableList()
                    mut.add(idx, imgBlock)
                    activeDoc = cur.copy(blocks = mut)
                    selectedBlockId = imgBlock.id
                    selectedCell = null
                    onMessage("ছবি যুক্ত হয়েছে")
                } else {
                    onMessage("ছবিটি যুক্ত করা যায়নি")
                }
            }
        }
    }

    fun openDocument(doc: OfficeDocument, bypassLock: Boolean = false) {
        if (!bypassLock && doc.isLocked) {
            pendingUnlockDoc = doc
            return
        }
        undoStack.clear()
        redoStack.clear()
        activeDoc = doc
        selectedBlockId = doc.blocks.firstOrNull()?.id
        selectedCell = null
        activeRibbonTab = OfficeRibbonTab.HOME
        readingMode = doc.readOnly
        ribbonExpanded = true
        zoom = 1f
        showZoomBar = false
    }

    fun closeEditor() {
        val current = activeDoc
        if (current != null) {
            scope.launch {
                val savedList = withContext(Dispatchers.IO) {
                    OfficeDocStore.clearRecoveryDraft(ctx)
                    OfficeDocStore.upsert(ctx, current)
                }
                docs = savedList
                recoveryDraft = null
            }
        }
        activeDoc = null
        selectedBlockId = null
        selectedCell = null
        readingMode = false
        showZoomBar = false
    }

    fun commitDoc(pushUndo: Boolean = true, transform: (OfficeDocument) -> OfficeDocument) {
        val cur = activeDoc ?: return
        if (cur.readOnly) {
            onMessage("রিড-অনলি চালু আছে — এডিট করতে পিন লক থেকে বন্ধ করুন")
            return
        }
        val next = transform(cur)
        if (next == cur) return
        if (pushUndo) {
            undoStack.add(cur)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        activeDoc = next
    }

    fun updateSelectedTextBlock(pushUndo: Boolean = true, transform: (OfficeBlock.TextBlock) -> OfficeBlock.TextBlock) {
        val targetId = selectedBlockId ?: return
        commitDoc(pushUndo) { doc ->
            doc.copy(blocks = doc.blocks.map { if (it.id == targetId && it is OfficeBlock.TextBlock) transform(it) else it })
        }
    }

    fun updateTableBlock(tableId: String, pushUndo: Boolean = true, transform: (OfficeBlock.TableBlock) -> OfficeBlock.TableBlock) {
        commitDoc(pushUndo) { doc ->
            doc.copy(blocks = doc.blocks.map { if (it.id == tableId && it is OfficeBlock.TableBlock) transform(it) else it })
        }
    }

    fun insertBlocksAfterSelection(newBlocks: List<OfficeBlock>) {
        if (newBlocks.isEmpty()) return
        commitDoc { d ->
            val idx = d.blocks.indexOfFirst { it.id == selectedBlockId }.let { if (it >= 0) it + 1 else d.blocks.size }
            val mut = d.blocks.toMutableList()
            mut.addAll(idx, newBlocks)
            d.copy(blocks = mut)
        }
        selectedBlockId = newBlocks.first().id
        selectedCell = null
    }

    fun openTemplateImportDialog() {
        scope.launch {
            availableTemplates = withContext(Dispatchers.IO) { TemplateMakerLocalStore.loadTemplates(ctx) }
            showTemplatePicker = true
        }
    }

    fun handleExportAction(format: OfficeExportFormat, mode: String) {
        val doc = activeDoc ?: return
        if (isExporting) return
        isExporting = true
        showSaveAsDialog = false
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    OfficeDocStore.upsert(ctx, doc)
                    OfficeFormatExporter.exportToBytes(ctx, doc, format)
                }
                val fileName = "${OfficePdfExporter.sanitizeFileName(doc.title)}.${format.ext}"
                when (mode) {
                    "internal" -> {
                        pendingSafBytes = bytes
                        safSaveLauncher.launch(fileName)
                    }
                    "drive" -> {
                        pendingDrivePayload = Triple(fileName, format.mimeType, bytes)
                        when (val outcome = GoogleDriveBackupClient.authorizeDrive(ctx)) {
                            is DriveAuthOutcome.Authorized -> uploadPendingToDrive(outcome.accessToken)
                            is DriveAuthOutcome.NeedsConsent -> driveConsentLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                            is DriveAuthOutcome.Failed -> {
                                pendingDrivePayload = null
                                onMessage(outcome.message)
                            }
                        }
                    }
                    else -> {
                        val outDir = File(ctx.cacheDir, "office_exports").apply { mkdirs() }
                        val outFile = File(outDir, fileName)
                        withContext(Dispatchers.IO) { FileOutputStream(outFile).use { it.write(bytes) } }
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = format.mimeType
                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                            putExtra(android.content.Intent.EXTRA_SUBJECT, doc.title)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(android.content.Intent.createChooser(intent, "শেয়ার করুন"))
                    }
                }
            } catch (e: Exception) {
                onMessage("এক্সপোর্ট ব্যর্থ: ${e.message ?: "ত্রুটি"}")
            } finally {
                isExporting = false
            }
        }
    }

    val clipboard = remember(ctx) { ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }

    BackHandler(enabled = activeDoc != null) {
        if (readingMode && activeDoc?.readOnly != true) readingMode = false
        else closeEditor()
    }

    if (activeDoc == null) {
        OfficeLibraryView(
            docs = docs,
            folders = folders,
            selectedFolderFilter = selectedFolderFilter,
            recoveryDraft = recoveryDraft,
            searchQuery = searchQuery,
            onSearchChange = { searchQuery = it },
            onSelectFolderFilter = { selectedFolderFilter = it },
            onRecoverDraft = { draft ->
                recoveryDraft = null
                openDocument(draft, bypassLock = true)
            },
            onDismissRecovery = {
                recoveryDraft = null
                scope.launch { withContext(Dispatchers.IO) { OfficeDocStore.clearRecoveryDraft(ctx) } }
            },
            onBack = onBack,
            onCreateBlank = { openDocument(OfficeDocStore.createBlankDocument(folderName = if (selectedFolderFilter.startsWith("__")) "" else selectedFolderFilter)) },
            onCreateBudgetStarter = { openDocument(OfficeDocStore.createBudgetFormulaStarter()) },
            onCreateNoticeStarter = { openDocument(OfficeDocStore.createNoticeStarter()) },
            onImportTemplate = ::openTemplateImportDialog,
            onOpenExternalFile = {
                openExternalFileLauncher.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "text/html", "*/*"))
            },
            onOpenPresets = { showPresetsDialog = true },
            onOpenDoc = { openDocument(it) },
            onDuplicateDoc = { doc ->
                scope.launch {
                    val (_, updated) = withContext(Dispatchers.IO) { OfficeDocStore.duplicate(ctx, doc) }
                    docs = updated
                    onMessage("ডকুমেন্টের কপি তৈরি হয়েছে")
                }
            },
            onDeleteDoc = { pendingDeleteDoc = it }
        )
    } else {
        val doc = activeDoc!!
        val selectedBlock = doc.blocks.firstOrNull { it.id == selectedBlockId }
        val selectedTextBlock = selectedBlock as? OfficeBlock.TextBlock
        val activeTableId = selectedCell?.tableId ?: (selectedBlock as? OfficeBlock.TableBlock)?.id
        val activeTableBlock = doc.blocks.firstOrNull { it.id == activeTableId } as? OfficeBlock.TableBlock
        val activeCellObj = selectedCell?.let { sc -> activeTableBlock?.rows?.getOrNull(sc.rowIdx)?.getOrNull(sc.colIdx) }
        val workspaceBg = if (darkCanvas) MobiCanvasDarkBg else MobiCanvasLightBg

        Scaffold(
            containerColor = workspaceBg,
            modifier = Modifier.onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed) {
                    when (ev.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_B -> { updateSelectedTextBlock { it.copy(bold = !it.bold) }; true }
                        KeyEvent.KEYCODE_I -> { updateSelectedTextBlock { it.copy(italic = !it.italic) }; true }
                        KeyEvent.KEYCODE_U -> { updateSelectedTextBlock { it.copy(underline = !it.underline) }; true }
                        KeyEvent.KEYCODE_Z -> {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(doc); activeDoc = prev
                            }; true
                        }
                        KeyEvent.KEYCODE_Y -> {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(doc); activeDoc = next
                            }; true
                        }
                        KeyEvent.KEYCODE_S -> {
                            scope.launch {
                                OfficeDocStore.saveVersionSnapshot(ctx, doc, "দ্রুত সেভ")
                                docs = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, doc) }
                                onMessage("সংরক্ষিত হয়েছে")
                            }; true
                        }
                        KeyEvent.KEYCODE_F -> { showFindReplaceDialog = true; true }
                        KeyEvent.KEYCODE_P -> { OfficeFormatExporter.printDocument(ctx, doc); true }
                        else -> false
                    }
                } else false
            },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MobiOfficeTopBar(
                        title = doc.title,
                        activeTab = activeRibbonTab,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        isSaving = isSaving,
                        isExporting = isExporting,
                        isLocked = doc.isLocked,
                        isReadOnly = doc.readOnly,
                        readingMode = readingMode,
                        onBackToLibrary = ::closeEditor,
                        onRenameDoc = { showRenameDialog = true },
                        onOpenSaveAsDialog = { showSaveAsDialog = true },
                        onOpenPresets = {
                            scope.launch {
                                userPresets = withContext(Dispatchers.IO) { OfficePresetStore.loadUserPresets(ctx) }
                                smartPresets = withContext(Dispatchers.IO) { OfficePresetStore.buildSmartSchoolPresets(ctx, settings) }
                                showPresetsDialog = true
                            }
                        },
                        onImportTemplate = ::openTemplateImportDialog,
                        onPrint = {
                            runCatching { OfficeFormatExporter.printDocument(ctx, doc) }
                                .onFailure { onMessage("প্রিন্ট চালু করা যায়নি: ${it.message}") }
                        },
                        onSelectTab = { activeRibbonTab = it; ribbonExpanded = true },
                        onSaveNow = {
                            scope.launch {
                                isSaving = true
                                val list = withContext(Dispatchers.IO) {
                                    OfficeDocStore.saveVersionSnapshot(ctx, doc, "সেভ স্ন্যাপশট")
                                    OfficeDocStore.upsert(ctx, doc)
                                }
                                docs = list
                                isSaving = false
                                onMessage("সংরক্ষণ ও ভার্সন স্ন্যাপশট রাখা হয়েছে")
                            }
                        },
                        onUndo = {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(doc); activeDoc = prev
                            }
                        },
                        onRedo = {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(doc); activeDoc = next
                            }
                        },
                        onToggleReadingMode = {
                            readingMode = !readingMode
                            if (readingMode) { selectedCell = null; showZoomBar = true }
                        }
                    )

                    if (!readingMode) {
                        MobiOfficeTopRibbon(
                            doc = doc,
                            activeTab = activeRibbonTab,
                            isExpanded = ribbonExpanded,
                            selectedTextBlock = selectedTextBlock,
                            selectedCellBold = activeCellObj?.bold == true,
                            selectedCellItalic = activeCellObj?.italic == true,
                            selectedCellAlign = activeCellObj?.align,
                            selectedCellBgInt = activeCellObj?.bgColorInt,
                            hasSelectedBlock = selectedBlock != null,
                            hasSelectedTable = activeTableBlock != null,
                            hasSelectedCell = activeCellObj != null,
                            hasCopiedFormat = copiedFormat != null,
                            showRuler = showRuler,
                            darkCanvas = darkCanvas,
                            zoom = zoom,
                            onToggleExpanded = { ribbonExpanded = !ribbonExpanded },
                            onPaste = {
                                val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                                if (clipText.isNotEmpty()) {
                                    updateSelectedTextBlock { tb -> tb.copy(text = tb.text + clipText) }
                                    onMessage("পেস্ট স্পেশাল (টেক্সট) সম্পন্ন")
                                } else onMessage("ক্লিপবোর্ড ফাঁকা")
                            },
                            onCut = {
                                val tb = selectedTextBlock ?: return@MobiOfficeTopRibbon
                                if (tb.text.isNotEmpty()) {
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("office_text", tb.text))
                                    updateSelectedTextBlock { it.copy(text = "") }
                                }
                            },
                            onCopy = {
                                val tb = selectedTextBlock ?: return@MobiOfficeTopRibbon
                                if (tb.text.isNotEmpty()) {
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("office_text", tb.text))
                                    onMessage("কপি করা হয়েছে")
                                }
                            },
                            onCopyFormat = {
                                val tb = selectedTextBlock ?: return@MobiOfficeTopRibbon
                                copiedFormat = CopiedTextStyle(
                                    tb.fontSizeSp, tb.fontFamily, tb.fontId, tb.bold, tb.italic,
                                    tb.underline, tb.strikethrough, tb.subscript, tb.superscript,
                                    tb.textColorInt, tb.highlightColorInt, tb.align, tb.lineSpacing
                                )
                                onMessage("ফরম্যাট কপি হয়েছে")
                            },
                            onPasteFormat = {
                                val cf = copiedFormat ?: return@MobiOfficeTopRibbon
                                updateSelectedTextBlock { tb ->
                                    tb.copy(
                                        fontSizeSp = cf.fontSizeSp, fontFamily = cf.fontFamily, fontId = cf.fontId,
                                        bold = cf.bold, italic = cf.italic, underline = cf.underline,
                                        strikethrough = cf.strikethrough, subscript = cf.subscript,
                                        superscript = cf.superscript, textColorInt = cf.textColorInt,
                                        highlightColorInt = cf.highlightColorInt, align = cf.align,
                                        lineSpacing = cf.lineSpacing
                                    )
                                }
                            },
                            onSetFontId = { fid -> updateSelectedTextBlock { it.copy(fontId = fid) } },
                            onApplyStylePreset = { st ->
                                updateSelectedTextBlock {
                                    it.copy(stylePreset = st, fontSizeSp = st.fontSizeSp, bold = st.bold, italic = st.italic, spaceAfterDp = st.spaceAfterDp)
                                }
                            },
                            onAdjustFontSize = { delta -> updateSelectedTextBlock { it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(8f, 36f)) } },
                            onCycleCase = {
                                updateSelectedTextBlock { tb ->
                                    val t = tb.text
                                    val next = when {
                                        t.isEmpty() -> t
                                        t == t.lowercase() -> t.uppercase()
                                        t == t.uppercase() -> t.split(" ").joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.titlecase() } }
                                        else -> t.lowercase()
                                    }
                                    tb.copy(text = next)
                                }
                            },
                            onClearFormatting = {
                                updateSelectedTextBlock {
                                    it.copy(
                                        fontSizeSp = 12.5f, fontId = "noto_serif", fontFamily = OfficeFontFamily.DEFAULT,
                                        stylePreset = OfficeTextStylePreset.NORMAL, bold = false, italic = false,
                                        underline = false, strikethrough = false, subscript = false, superscript = false,
                                        textColorInt = 0xFF1A202C.toInt(), highlightColorInt = 0, paraShadingColorInt = 0,
                                        paraBorder = OfficeBorderStyle.NONE, indentLevel = 0
                                    )
                                }
                            },
                            onToggleBold = {
                                val sc = selectedCell
                                if (sc != null) updateTableBlock(sc.tableId) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(bold = !it.bold) }) }
                                else updateSelectedTextBlock { it.copy(bold = !it.bold) }
                            },
                            onToggleItalic = {
                                val sc = selectedCell
                                if (sc != null) updateTableBlock(sc.tableId) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(italic = !it.italic) }) }
                                else updateSelectedTextBlock { it.copy(italic = !it.italic) }
                            },
                            onToggleUnderline = { updateSelectedTextBlock { it.copy(underline = !it.underline) } },
                            onToggleStrike = { updateSelectedTextBlock { it.copy(strikethrough = !it.strikethrough) } },
                            onToggleSubscript = { updateSelectedTextBlock { it.copy(subscript = !it.subscript, superscript = false) } },
                            onToggleSuperscript = { updateSelectedTextBlock { it.copy(superscript = !it.superscript, subscript = false) } },
                            onSetTextColor = { c ->
                                val sc = selectedCell
                                if (sc != null) updateTableBlock(sc.tableId) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(textColorInt = c) }) }
                                else updateSelectedTextBlock { it.copy(textColorInt = c) }
                            },
                            onSetHighlightColor = { c -> updateSelectedTextBlock { it.copy(highlightColorInt = c) } },
                            onCycleParaBorder = {
                                updateSelectedTextBlock { tb ->
                                    val values = OfficeBorderStyle.entries
                                    val next = values[(values.indexOf(tb.paraBorder) + 1) % values.size]
                                    tb.copy(paraBorder = next)
                                }
                            },
                            onSetParaShading = { c -> updateSelectedTextBlock { it.copy(paraShadingColorInt = c) } },
                            onSetAlign = { a ->
                                val sc = selectedCell
                                if (sc != null) updateTableBlock(sc.tableId) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(align = a) }) }
                                else updateSelectedTextBlock { it.copy(align = a) }
                            },
                            onSetListType = { lt -> updateSelectedTextBlock { it.copy(listType = lt) } },
                            onAdjustIndent = { d -> updateSelectedTextBlock { it.copy(indentLevel = (it.indentLevel + d).coerceIn(0, 4)) } },
                            onCycleLineSpacing = {
                                updateSelectedTextBlock { tb ->
                                    val next = when { tb.lineSpacing < 1.2f -> 1.3f; tb.lineSpacing < 1.45f -> 1.6f; tb.lineSpacing < 1.85f -> 2.0f; else -> 1.15f }
                                    tb.copy(lineSpacing = next)
                                }
                            },
                            onCycleSpaceAfter = {
                                updateSelectedTextBlock { tb ->
                                    val next = when { tb.spaceAfterDp < 4f -> 6f; tb.spaceAfterDp < 10f -> 12f; tb.spaceAfterDp < 18f -> 20f; else -> 2f }
                                    tb.copy(spaceAfterDp = next)
                                }
                            },
                            onOpenPresets = {
                                scope.launch {
                                    userPresets = withContext(Dispatchers.IO) { OfficePresetStore.loadUserPresets(ctx) }
                                    smartPresets = withContext(Dispatchers.IO) { OfficePresetStore.buildSmartSchoolPresets(ctx, settings) }
                                    showPresetsDialog = true
                                }
                            },
                            onInsertParagraph = {
                                val p = OfficeBlock.TextBlock(text = "", fontSizeSp = 12.5f)
                                insertBlocksAfterSelection(listOf(p))
                                activeRibbonTab = OfficeRibbonTab.HOME
                            },
                            onInsertTextBox = {
                                val box = OfficeBlock.TextBlock(
                                    text = "টেক্সট বক্স: এখানে গুরুত্বপূর্ণ তথ্য লিখুন।",
                                    fontSizeSp = 12.5f,
                                    paraBorder = OfficeBorderStyle.BOX,
                                    paraShadingColorInt = 0xFFF8FAFC.toInt()
                                )
                                insertBlocksAfterSelection(listOf(box))
                            },
                            onInsertTable = {
                                val tbl = OfficeBlock.TableBlock(rows = defaultTableRows(4, 3), columnWeights = listOf(1f, 1f, 1f))
                                insertBlocksAfterSelection(listOf(tbl))
                                selectedCell = SelectedTableCell(tbl.id, 1, 0)
                                activeRibbonTab = OfficeRibbonTab.TABLE
                            },
                            onInsertBudgetTable = {
                                val starter = OfficeDocStore.createBudgetFormulaStarter().blocks.filterIsInstance<OfficeBlock.TableBlock>().firstOrNull()
                                if (starter != null) {
                                    val fresh = starter.copy(id = "tb_${UUID.randomUUID().toString().take(8)}")
                                    insertBlocksAfterSelection(listOf(fresh))
                                    selectedCell = SelectedTableCell(fresh.id, fresh.rows.lastIndex, fresh.colCount - 1)
                                    activeRibbonTab = OfficeRibbonTab.TABLE
                                }
                            },
                            onInsertImage = {
                                imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onInsertSignature = {
                                scope.launch {
                                    val bmp = withContext(Dispatchers.IO) { SignatureHubStore.loadHeadmasterSignatureBitmap(ctx) }
                                    if (bmp != null) {
                                        val fn = withContext(Dispatchers.IO) { OfficeDocStore.saveImageBitmap(ctx, bmp, prefix = "head_sig") }
                                        if (fn != null) {
                                            insertBlocksAfterSelection(
                                                listOf(OfficeBlock.ImageBlock(imageFileName = fn, widthFraction = 0.28f, align = OfficeAlign.RIGHT, isSignature = true))
                                            )
                                            onMessage("প্রধান শিক্ষকের স্বাক্ষর যুক্ত হয়েছে")
                                        }
                                    } else {
                                        onMessage("Signature Hub-এ কোনো স্বাক্ষর পাওয়া যায়নি — আগে সেটিংস থেকে স্বাক্ষর সেভ করুন")
                                    }
                                }
                            },
                            onInsertDateTime = {
                                val ds = OfficeFormulaEngine.toBanglaDigits(SimpleDateFormat("dd/MM/yyyy, hh:mm a", Locale.US).format(Date()))
                                if (selectedTextBlock != null) updateSelectedTextBlock { it.copy(text = if (it.text.isEmpty()) ds else "${it.text} $ds") }
                                else insertBlocksAfterSelection(listOf(OfficeBlock.TextBlock(text = "তারিখ: $ds")))
                            },
                            onOpenSymbols = { showSymbolsDialog = true },
                            onInsertPageBreak = { insertBlocksAfterSelection(listOf(OfficeBlock.PageBreakBlock())) },
                            onMoveSelectedBlock = { delta ->
                                val tid = selectedBlockId ?: return@MobiOfficeTopRibbon
                                commitDoc { d ->
                                    val idx = d.blocks.indexOfFirst { it.id == tid }
                                    val target = idx + delta
                                    if (idx >= 0 && target in d.blocks.indices) {
                                        val mut = d.blocks.toMutableList()
                                        val item = mut.removeAt(idx)
                                        mut.add(target, item)
                                        d.copy(blocks = mut)
                                    } else d
                                }
                            },
                            onDeleteSelectedBlock = {
                                val tid = selectedBlockId ?: return@MobiOfficeTopRibbon
                                commitDoc { d -> if (d.blocks.size <= 1) d.copy(blocks = listOf(OfficeBlock.TextBlock(text = ""))) else d.copy(blocks = d.blocks.filterNot { it.id == tid }) }
                                selectedBlockId = activeDoc?.blocks?.firstOrNull()?.id
                                selectedCell = null
                            },
                            onAddRowBelow = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val idx = (selectedCell?.rowIdx ?: tb.rows.lastIndex).coerceIn(0, tb.rows.lastIndex) + 1
                                    val mut = tb.rows.toMutableList()
                                    mut.add(idx, List(tb.colCount.coerceAtLeast(1)) { OfficeCell() })
                                    tb.copy(rows = mut)
                                }
                            },
                            onAddRowAbove = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val idx = (selectedCell?.rowIdx ?: 0).coerceIn(0, tb.rows.size)
                                    val mut = tb.rows.toMutableList()
                                    mut.add(idx, List(tb.colCount.coerceAtLeast(1)) { OfficeCell() })
                                    tb.copy(rows = mut)
                                }
                            },
                            onDeleteRow = {
                                val sc = selectedCell ?: return@MobiOfficeTopRibbon
                                updateTableBlock(sc.tableId) { tb -> if (tb.rows.size <= 1) tb else tb.copy(rows = tb.rows.filterIndexed { i, _ -> i != sc.rowIdx }) }
                                selectedCell = null
                            },
                            onAddColumn = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val n = tb.colCount
                                    tb.copy(
                                        rows = tb.rows.mapIndexed { r, row -> row + OfficeCell(rawContent = if (r == 0) "কলাম ${n + 1}" else "", bold = r == 0, bgColorInt = if (r == 0 && tb.headerRowShaded) 0xFFE2F1F0.toInt() else 0) },
                                        columnWeights = tb.columnWeights + 1f
                                    )
                                }
                            },
                            onDeleteColumn = {
                                val sc = selectedCell ?: return@MobiOfficeTopRibbon
                                updateTableBlock(sc.tableId) { tb ->
                                    if (tb.colCount <= 1) tb else {
                                        val nextRows = tb.rows.map { r -> r.filterIndexed { i, _ -> i != sc.colIdx } }
                                        tb.copy(rows = nextRows, columnWeights = tb.columnWeights.filterIndexed { i, _ -> i != sc.colIdx }.ifEmpty { List(nextRows.firstOrNull()?.size ?: 1) { 1f } })
                                    }
                                }
                                selectedCell = null
                            },
                            onInsertAutoSumRow = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val lastR = tb.rows.size
                                    val sumRow = List(tb.colCount.coerceAtLeast(1)) { cIdx ->
                                        if (cIdx == 0) OfficeCell(rawContent = "মোট", bold = true, align = OfficeAlign.LEFT, bgColorInt = 0xFFF1F5F9.toInt())
                                        else {
                                            val cl = OfficeFormulaEngine.colIndexToLetters(cIdx)
                                            val hasNum = tb.rows.drop(1).any { r ->
                                                val t = OfficeFormulaEngine.toAsciiDigits(r.getOrNull(cIdx)?.rawContent.orEmpty().trim()).replace(",", "")
                                                t.toDoubleOrNull() != null || t.startsWith("=")
                                            }
                                            OfficeCell(rawContent = if (hasNum && lastR >= 2) "=SUM(${cl}2:${cl}$lastR)" else "", bold = true, align = OfficeAlign.RIGHT, bgColorInt = if (hasNum) 0xFFDCFCE7.toInt() else 0xFFF1F5F9.toInt())
                                        }
                                    }
                                    tb.copy(rows = tb.rows + listOf(sumRow))
                                }
                            },
                            onToggleTableBorders = { val tid = activeTableId ?: return@MobiOfficeTopRibbon; updateTableBlock(tid) { it.copy(showBorders = !it.showBorders) } },
                            onToggleTableHeaderShade = { val tid = activeTableId ?: return@MobiOfficeTopRibbon; updateTableBlock(tid) { it.copy(headerRowShaded = !it.headerRowShaded) } },
                            onSetCellBgColor = { c -> val sc = selectedCell ?: return@MobiOfficeTopRibbon; updateTableBlock(sc.tableId) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(bgColorInt = c) }) } },
                            onSetPageSize = { ps -> commitDoc { it.copy(pageSize = ps) } },
                            onToggleOrientation = { commitDoc { it.copy(orientation = if (it.orientation == OfficeOrientation.PORTRAIT) OfficeOrientation.LANDSCAPE else OfficeOrientation.PORTRAIT) } },
                            onSetMarginPreset = { mp -> commitDoc { it.copy(marginMm = mp.marginMm) } },
                            onOpenWatermarkDecor = { showWatermarkDialog = true },
                            onToggleNumeralMode = { commitDoc { it.copy(numeralMode = if (it.numeralMode == OfficeNumeralMode.BENGALI) OfficeNumeralMode.ENGLISH else OfficeNumeralMode.BENGALI) } },
                            onOpenHeaderFooterDialog = { showHeaderFooterDialog = true },
                            onTogglePageNumbers = { commitDoc { it.copy(showPageNumbers = !it.showPageNumbers) } },
                            onOpenWordCount = { showWordCountDialog = true },
                            onOpenFindReplace = { showFindReplaceDialog = true },
                            onOpenGoTo = { showGoToDialog = true },
                            onTrimExtraSpaces = {
                                commitDoc { d -> d.copy(blocks = d.blocks.map { if (it is OfficeBlock.TextBlock) it.copy(text = it.text.replace(Regex("[ \\t]{2,}"), " ").trim()) else it }) }
                                onMessage("অতিরিক্ত স্পেস পরিষ্কার হয়েছে")
                            },
                            onToggleReadingMode = { readingMode = true; selectedCell = null; showZoomBar = true },
                            onZoomOut = { zoom = (zoom - 0.15f).coerceAtLeast(0.4f); showZoomBar = true },
                            onZoomIn = { zoom = (zoom + 0.15f).coerceAtMost(3.0f); showZoomBar = true },
                            onZoomReset = { zoom = 1f; showZoomBar = !showZoomBar },
                            onToggleRuler = { showRuler = !showRuler },
                            onToggleDarkCanvas = { darkCanvas = !darkCanvas },
                            onOpenSaveAsDialog = { showSaveAsDialog = true },
                            onPrint = { runCatching { OfficeFormatExporter.printDocument(ctx, doc) }.onFailure { onMessage("প্রিন্ট চালু করা যায়নি") } },
                            onOpenVersionHistory = {
                                scope.launch {
                                    docVersions = withContext(Dispatchers.IO) { OfficeDocStore.loadVersions(ctx, doc.id) }
                                    showVersionDialog = true
                                }
                            },
                            onOpenLockDialog = { showLockDialog = true },
                            onOpenFolderDialog = { showFolderDialog = true },
                            onOpenMailMerge = { showMailMergeDialog = true },
                            onImportExternalFile = { openExternalFileLauncher.launch(arrayOf("*/*")) },
                            onImportTemplate = ::openTemplateImportDialog,
                            onRenameDoc = { showRenameDialog = true },
                            onDuplicateDoc = {
                                scope.launch {
                                    val (copy, list) = withContext(Dispatchers.IO) { OfficeDocStore.duplicate(ctx, doc) }
                                    docs = list; openDocument(copy)
                                }
                            },
                            onSaveNow = {
                                scope.launch {
                                    isSaving = true
                                    val list = withContext(Dispatchers.IO) {
                                        OfficeDocStore.saveVersionSnapshot(ctx, doc, "সেভ স্ন্যাপশট")
                                        OfficeDocStore.upsert(ctx, doc)
                                    }
                                    docs = list; isSaving = false
                                    onMessage("সংরক্ষিত হয়েছে")
                                }
                            }
                        )

                        if (selectedCell != null && activeTableBlock != null && activeCellObj != null) {
                            val sc = selectedCell!!
                            val coord = OfficeFormulaEngine.cellCoordLabel(sc.rowIdx, sc.colIdx)
                            val eval = if (activeCellObj.isFormula) OfficeFormulaEngine.evaluateCellDisplay(activeTableBlock.rows, sc.rowIdx, sc.colIdx, doc.numeralMode) else ""
                            OfficeFormulaBar(
                                coordLabel = coord,
                                rawContent = activeCellObj.rawContent,
                                evaluatedPreview = eval,
                                isFormula = activeCellObj.isFormula,
                                onValueChange = { nv -> updateTableBlock(sc.tableId, pushUndo = false) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(rawContent = nv) }) } },
                                onInsertFormulaTemplate = { fn ->
                                    val cl = OfficeFormulaEngine.colIndexToLetters(sc.colIdx)
                                    val endR = sc.rowIdx
                                    val startR = if (endR >= 2) 2 else 1
                                    val tpl = if (fn == "IF") "=IF(${cl}${endR.coerceAtLeast(1)}>=40,\"পাস\",\"ফেল\")" else "=$fn(${cl}$startR:${cl}${endR.coerceAtLeast(1)})"
                                    updateTableBlock(sc.tableId) { tb -> tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(rawContent = tpl, bold = true) }) }
                                },
                                onDismissSelection = { selectedCell = null }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val baseSheetWidth = (if (doc.orientation == OfficeOrientation.LANDSCAPE) 620f else 404f) * zoom
            val sheetPadH = ((doc.marginMm / 18f) * 20f).coerceIn(8f, 44f).dp * zoom
            val pageBg = if (doc.pageColorInt != 0) Color(doc.pageColorInt) else Color.White

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    // True 2-finger pinch-to-zoom (0.4x to 3.0x)!
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, gestureZoom, _ ->
                            if (gestureZoom != 1f) {
                                zoom = (zoom * gestureZoom).coerceIn(0.4f, 3.0f)
                            }
                        }
                    }
            ) {
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (showRuler && !readingMode) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .width(baseSheetWidth.dp)
                                    .height(18.dp)
                                    .background(Color(0xFFF3F4F6))
                                    .border(0.6.dp, Color(0xFFBDBDBD))
                                    .padding(horizontal = sheetPadH)
                            ) {
                                for (i in 0..7) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(modifier = Modifier.width(1.dp).height(if (i % 2 == 0) 6.dp else 4.dp).background(Color(0xFF475569)))
                                        Text(if (doc.numeralMode == OfficeNumeralMode.BENGALI) OfficeFormulaEngine.toBanglaDigits(i.toString()) else "$i", fontSize = 7.5.sp, color = Color(0xFF475569), lineHeight = 8.sp)
                                    }
                                }
                            }
                        }

                        // Document Paper Sheet with Watermark, Page Color & Page Borders
                        Surface(
                            color = pageBg,
                            shape = RoundedCornerShape(2.dp),
                            modifier = Modifier
                                .width(baseSheetWidth.dp)
                                .heightIn(min = (if (doc.orientation == OfficeOrientation.LANDSCAPE) 430f else 620f).dp)
                                .shadow(8.dp, RoundedCornerShape(2.dp))
                                .border(
                                    width = when (doc.pageBorderStyle) {
                                        OfficeBorderStyle.DOUBLE -> 3.dp
                                        OfficeBorderStyle.BOX -> 1.5.dp
                                        else -> 0.6.dp
                                    },
                                    color = if (doc.pageBorderStyle == OfficeBorderStyle.NONE) Color(0xFF9E9E9E) else Color(0xFF334155),
                                    shape = RoundedCornerShape(2.dp)
                                )
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (doc.watermarkText.isNotBlank()) {
                                    Text(
                                        text = doc.watermarkText,
                                        fontSize = (42f * zoom).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1E293B).copy(alpha = 0.08f),
                                        modifier = Modifier.align(Alignment.Center).rotate(-35f)
                                    )
                                }

                                if (doc.pageBorderStyle == OfficeBorderStyle.LEFT_ACCENT) {
                                    Box(modifier = Modifier.matchParentSize()) {
                                        Box(
                                            modifier = Modifier
                                                .width((5f * zoom).dp)
                                                .fillMaxHeight()
                                                .background(TealPrimary)
                                                .align(Alignment.CenterStart)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = sheetPadH, vertical = (22f * zoom).dp)
                                ) {
                                    if (doc.headerText.isNotBlank()) {
                                        Text(doc.headerText, fontSize = (9.5f * zoom).sp, color = Color(0xFF64748B), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                        HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 0.7.dp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                                    }

                                    var numCounter = 0
                                    doc.blocks.forEach { block ->
                                        val isSelected = !readingMode && block.id == selectedBlockId
                                        when (block) {
                                            is OfficeBlock.PageBreakBlock -> {
                                                numCounter = 0
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isSelected) MobiAccentBlueSoft.copy(alpha = 0.6f) else Color.Transparent)
                                                        .clickable(enabled = !readingMode) { selectedBlockId = block.id; selectedCell = null }
                                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                                ) {
                                                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF94A3B8))
                                                    Text("  পৃষ্ঠা বিরতি  ", fontSize = (10f * zoom).sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF94A3B8))
                                                }
                                            }

                                            is OfficeBlock.ImageBlock -> {
                                                numCounter = 0
                                                OfficeImageBlockView(
                                                    block = block,
                                                    isSelected = isSelected,
                                                    zoom = zoom,
                                                    readingMode = readingMode,
                                                    onSelect = { selectedBlockId = block.id; selectedCell = null },
                                                    onResize = { nextW ->
                                                        commitDoc(pushUndo = false) { d ->
                                                            d.copy(blocks = d.blocks.map { if (it.id == block.id && it is OfficeBlock.ImageBlock) it.copy(widthFraction = nextW) else it })
                                                        }
                                                    },
                                                    onCaptionChange = { cap ->
                                                        commitDoc(pushUndo = false) { d ->
                                                            d.copy(blocks = d.blocks.map { if (it.id == block.id && it is OfficeBlock.ImageBlock) it.copy(caption = cap) else it })
                                                        }
                                                    }
                                                )
                                            }

                                            is OfficeBlock.TextBlock -> {
                                                val prefix = when (block.listType) {
                                                    OfficeListType.BULLET -> {
                                                        numCounter = 0
                                                        when (block.indentLevel % 3) { 1 -> "◦ "; 2 -> "▪ "; else -> "• " }
                                                    }
                                                    OfficeListType.NUMBERED -> {
                                                        numCounter++
                                                        val n = if (doc.numeralMode == OfficeNumeralMode.BENGALI) OfficeFormulaEngine.toBanglaDigits(numCounter.toString()) else numCounter.toString()
                                                        "$n. "
                                                    }
                                                    OfficeListType.NONE -> { numCounter = 0; "" }
                                                }
                                                val textAlign = when (block.align) {
                                                    OfficeAlign.CENTER -> TextAlign.Center
                                                    OfficeAlign.RIGHT -> TextAlign.End
                                                    OfficeAlign.JUSTIFY -> TextAlign.Justify
                                                    OfficeAlign.LEFT -> TextAlign.Start
                                                }
                                                val deco = when {
                                                    block.underline && block.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                                                    block.underline -> TextDecoration.Underline
                                                    block.strikethrough -> TextDecoration.LineThrough
                                                    else -> TextDecoration.None
                                                }
                                                val composeFamily = remember(block.fontId, block.fontFamily) {
                                                    OfficeFontHelper.getComposeFontFamily(block.fontId, block.fontFamily)
                                                }
                                                val effectiveSizeSp = (if (block.subscript || block.superscript) block.fontSizeSp * 0.78f else block.fontSizeSp) * zoom
                                                val baselineShift = when {
                                                    block.superscript -> BaselineShift.Superscript
                                                    block.subscript -> BaselineShift.Subscript
                                                    else -> BaselineShift.None
                                                }
                                                val paraBg = when {
                                                    block.paraShadingColorInt != 0 -> Color(block.paraShadingColorInt)
                                                    block.highlightColorInt != 0 -> Color(block.highlightColorInt)
                                                    else -> Color.Transparent
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.Top,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = (block.indentLevel * 18f * zoom).dp, bottom = (block.spaceAfterDp * zoom).dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(paraBg)
                                                        .border(
                                                            width = when {
                                                                block.paraBorder == OfficeBorderStyle.DOUBLE -> 2.dp
                                                                block.paraBorder == OfficeBorderStyle.BOX -> 1.dp
                                                                isSelected && selectedCell == null -> 0.9.dp
                                                                else -> 0.dp
                                                            },
                                                            color = when {
                                                                block.paraBorder != OfficeBorderStyle.NONE && block.paraBorder != OfficeBorderStyle.LEFT_ACCENT -> Color(0xFF475569)
                                                                isSelected && selectedCell == null -> MobiAccentBlue.copy(alpha = 0.45f)
                                                                else -> Color.Transparent
                                                            },
                                                            shape = RoundedCornerShape(3.dp)
                                                        )
                                                        .clickable(enabled = !readingMode) {
                                                            selectedBlockId = block.id
                                                            selectedCell = null
                                                            if (activeRibbonTab == OfficeRibbonTab.TABLE) activeRibbonTab = OfficeRibbonTab.HOME
                                                        }
                                                        .padding(horizontal = if (block.paraBorder != OfficeBorderStyle.NONE || block.paraShadingColorInt != 0) (8f * zoom).dp else (3f * zoom).dp, vertical = (3f * zoom).dp)
                                                ) {
                                                    if (block.paraBorder == OfficeBorderStyle.LEFT_ACCENT) {
                                                        Box(modifier = Modifier.width(3.dp).height((24f * zoom).dp).background(TealPrimary))
                                                        Spacer(Modifier.width(6.dp))
                                                    }
                                                    if (prefix.isNotEmpty()) {
                                                        Text(prefix, fontSize = effectiveSizeSp.sp, fontFamily = composeFamily, fontWeight = if (block.bold) FontWeight.Bold else FontWeight.Normal, color = Color(block.textColorInt))
                                                    }
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        if (block.text.isEmpty() && isSelected) {
                                                            Text("এখানে লিখুন...", fontSize = effectiveSizeSp.sp, fontFamily = composeFamily, color = Color(0xFF94A3B8), textAlign = textAlign, modifier = Modifier.fillMaxWidth())
                                                        }
                                                        val textStyle = TextStyle(
                                                            color = Color(block.textColorInt),
                                                            fontSize = effectiveSizeSp.sp,
                                                            fontFamily = composeFamily,
                                                            fontWeight = if (block.bold) FontWeight.Bold else FontWeight.Normal,
                                                            fontStyle = if (block.italic) FontStyle.Italic else FontStyle.Normal,
                                                            textDecoration = deco,
                                                            textAlign = textAlign,
                                                            baselineShift = baselineShift,
                                                            lineHeight = (block.fontSizeSp * block.lineSpacing * zoom).sp
                                                        )
                                                        if (readingMode) {
                                                            Text(block.text.ifEmpty { " " }, style = textStyle, modifier = Modifier.fillMaxWidth())
                                                        } else {
                                                            BasicTextField(
                                                                value = block.text,
                                                                onValueChange = { updated ->
                                                                    selectedBlockId = block.id
                                                                    selectedCell = null
                                                                    commitDoc(pushUndo = false) { d ->
                                                                        d.copy(blocks = d.blocks.map { if (it.id == block.id && it is OfficeBlock.TextBlock) it.copy(text = updated) else it })
                                                                    }
                                                                },
                                                                textStyle = textStyle,
                                                                cursorBrush = SolidColor(MobiAccentBlue),
                                                                modifier = Modifier.fillMaxWidth()
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            is OfficeBlock.TableBlock -> {
                                                numCounter = 0
                                                val isTableFocused = !readingMode && (selectedCell?.tableId == block.id || isSelected)
                                                OfficeEditableTableBlock(
                                                    block = block,
                                                    numeralMode = doc.numeralMode,
                                                    zoom = zoom,
                                                    selectedCell = if (readingMode) null else selectedCell?.takeIf { it.tableId == block.id },
                                                    showGridHeaders = isTableFocused,
                                                    readingMode = readingMode,
                                                    onSelectCell = { r, c ->
                                                        if (!readingMode) {
                                                            selectedBlockId = block.id
                                                            selectedCell = SelectedTableCell(block.id, r, c)
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = (8f * zoom).dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height((32f * zoom).dp))

                                    if (doc.footerText.isNotBlank() || doc.showPageNumbers) {
                                        HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 0.7.dp, modifier = Modifier.padding(bottom = 6.dp))
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(doc.footerText, fontSize = (9.5f * zoom).sp, color = Color(0xFF64748B))
                                            if (doc.showPageNumbers) {
                                                Text(if (doc.numeralMode == OfficeNumeralMode.BENGALI) "পৃষ্ঠা ১" else "Page 1", fontSize = (9.5f * zoom).sp, color = Color(0xFF64748B))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(72.dp))
                    }
                }

                // Smooth Floating Zoom Slider (always shown in Preview/Reading mode or toggled in Editor!)
                if (showZoomBar || readingMode) {
                    Surface(
                        color = MobiTopBarBg.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                            .widthIn(max = 360.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.4f) }) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "জুম-", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                            Slider(
                                value = zoom,
                                onValueChange = { zoom = it },
                                valueRange = 0.4f..3.0f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF93C5FD), activeTrackColor = Color(0xFF93C5FD)),
                                modifier = Modifier.weight(1f).testTag("office_zoom_slider")
                            )
                            Text("${(zoom * 100).toInt()}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(42.dp), textAlign = TextAlign.Center)
                            IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(3.0f) }) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "জুম+", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Dialogs ----

    if (showSaveAsDialog && activeDoc != null) {
        SaveDestinationDialog(
            docTitle = activeDoc!!.title,
            isBusy = isExporting,
            onDismiss = { showSaveAsDialog = false },
            onSaveInternal = { fmt -> handleExportAction(fmt, "internal") },
            onSaveDrive = { fmt -> handleExportAction(fmt, "drive") },
            onShare = { fmt -> handleExportAction(fmt, "share") }
        )
    }

    if (showPresetsDialog) {
        PresetsManagerDialog(
            smartPresets = smartPresets,
            userPresets = userPresets,
            canSaveCurrent = activeDoc != null && selectedBlockId != null,
            onDismiss = { showPresetsDialog = false },
            onInsertPreset = { preset ->
                showPresetsDialog = false
                val cloned = OfficePresetStore.cloneBlocksWithFreshIds(preset.blocks)
                if (activeDoc == null) {
                    val freshDoc = OfficeDocStore.createBlankDocument().copy(title = preset.name, blocks = cloned)
                    openDocument(freshDoc)
                } else {
                    insertBlocksAfterSelection(cloned)
                }
                onMessage("'${preset.name}' যুক্ত হয়েছে")
            },
            onDeleteUserPreset = { pid ->
                scope.launch {
                    userPresets = withContext(Dispatchers.IO) { OfficePresetStore.deleteUserPreset(ctx, pid) }
                    onMessage("প্রিসেট মুছে ফেলা হয়েছে")
                }
            },
            onRequestSaveCurrentPreset = { showPresetsDialog = false; showSavePresetDialog = true }
        )
    }

    if (showSavePresetDialog && activeDoc != null) {
        SavePresetDialog(
            onDismiss = { showSavePresetDialog = false },
            onSave = { name, cat ->
                showSavePresetDialog = false
                val selected = activeDoc!!.blocks.firstOrNull { it.id == selectedBlockId }
                val blocksToSave = if (selected != null) listOf(selected) else activeDoc!!.blocks.take(2)
                scope.launch {
                    userPresets = withContext(Dispatchers.IO) { OfficePresetStore.saveUserPreset(ctx, name, cat, blocksToSave) }
                    onMessage("'$name' প্রিসেট হিসেবে সংরক্ষিত হয়েছে")
                }
            }
        )
    }

    if (showSymbolsDialog && activeDoc != null) {
        SymbolsPickerDialog(
            onDismiss = { showSymbolsDialog = false },
            onPick = { sym ->
                showSymbolsDialog = false
                val tb = activeDoc!!.blocks.firstOrNull { it.id == selectedBlockId } as? OfficeBlock.TextBlock
                if (tb != null) updateSelectedTextBlock { it.copy(text = it.text + sym) }
                else insertBlocksAfterSelection(listOf(OfficeBlock.TextBlock(text = sym)))
            }
        )
    }

    if (showVersionDialog && activeDoc != null) {
        val doc = activeDoc!!
        VersionHistoryDialog(
            versions = docVersions,
            onDismiss = { showVersionDialog = false },
            onSaveSnapshotNow = {
                scope.launch {
                    docVersions = withContext(Dispatchers.IO) { OfficeDocStore.saveVersionSnapshot(ctx, doc, "ম্যানুয়াল স্ন্যাপশট") }
                    onMessage("নতুন ভার্সন স্ন্যাপশট সেভ হয়েছে")
                }
            },
            onRestore = { v ->
                val restored = OfficeDocStore.restoreVersion(v)
                if (restored != null) {
                    undoStack.add(doc)
                    activeDoc = restored
                    showVersionDialog = false
                    onMessage("পুরোনো সংস্করণ ফেরত আনা হয়েছে")
                }
            }
        )
    }

    if (showLockDialog && activeDoc != null) {
        DocumentLockDialog(
            currentPin = activeDoc!!.lockPin,
            currentReadOnly = activeDoc!!.readOnly,
            onDismiss = { showLockDialog = false },
            onApply = { pin, ro ->
                activeDoc = activeDoc!!.copy(lockPin = pin, readOnly = ro)
                readingMode = ro
                showLockDialog = false
                onMessage(if (pin.isNotEmpty() || ro) "ডকুমেন্ট সুরক্ষা আপডেট হয়েছে" else "লক ও রিড-অনলি বন্ধ হয়েছে")
            }
        )
    }

    if (pendingUnlockDoc != null) {
        val target = pendingUnlockDoc!!
        UnlockPinDialog(
            docTitle = target.title,
            expectedPin = target.lockPin,
            onDismiss = { pendingUnlockDoc = null },
            onUnlocked = { pendingUnlockDoc = null; openDocument(target, bypassLock = true) }
        )
    }

    if (showFolderDialog && activeDoc != null) {
        FolderAssignDialog(
            folders = folders,
            currentFolder = activeDoc!!.folderName,
            onDismiss = { showFolderDialog = false },
            onSelectFolder = { f ->
                activeDoc = activeDoc!!.copy(folderName = f)
                showFolderDialog = false
                onMessage(if (f.isEmpty()) "সাধারণ তালিকায় সরানো হয়েছে" else "'$f' ফোল্ডারে সরানো হয়েছে")
            },
            onCreateAndSelect = { name ->
                scope.launch {
                    folders = withContext(Dispatchers.IO) { OfficeDocStore.addFolder(ctx, name) }
                    activeDoc = activeDoc!!.copy(folderName = name)
                    showFolderDialog = false
                    onMessage("'$name' ফোল্ডার তৈরি হয়েছে")
                }
            }
        )
    }

    if (showWatermarkDialog && activeDoc != null) {
        WatermarkAndPageDecorDialog(
            doc = activeDoc!!,
            onDismiss = { showWatermarkDialog = false },
            onApply = { wm, colorInt, border, cols ->
                commitDoc { it.copy(watermarkText = wm, pageColorInt = colorInt, pageBorderStyle = border, columnsCount = cols) }
                showWatermarkDialog = false
            }
        )
    }

    if (showMailMergeDialog && activeDoc != null) {
        val template = activeDoc!!
        MailMergeDialog(
            students = students,
            onDismiss = { showMailMergeDialog = false },
            onGenerate = { chosen ->
                showMailMergeDialog = false
                val merged = OfficeFormatExporter.buildMailMergeDocument(template, chosen, settings)
                scope.launch {
                    docs = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, merged) }
                    openDocument(merged)
                    onMessage("${OfficeFormulaEngine.toBanglaDigits(chosen.size.toString())} জনের মেইল মার্জ তৈরি হয়েছে")
                }
            }
        )
    }

    if (showGoToDialog && activeDoc != null) {
        GoToDialog(
            doc = activeDoc!!,
            onDismiss = { showGoToDialog = false },
            onJumpToBlock = { bid -> selectedBlockId = bid; selectedCell = null; showGoToDialog = false }
        )
    }

    if (showWordCountDialog && activeDoc != null) {
        WordCountDialog(activeDoc!!, onDismiss = { showWordCountDialog = false })
    }

    if (showFindReplaceDialog && activeDoc != null) {
        FindReplaceDialog(
            onDismiss = { showFindReplaceDialog = false },
            onReplaceAll = { findTxt, replaceTxt ->
                var count = 0
                commitDoc { d ->
                    d.copy(
                        blocks = d.blocks.map { block ->
                            when (block) {
                                is OfficeBlock.TextBlock -> {
                                    if (block.text.contains(findTxt)) {
                                        count += block.text.split(findTxt).size - 1
                                        block.copy(text = block.text.replace(findTxt, replaceTxt))
                                    } else block
                                }
                                is OfficeBlock.TableBlock -> block.copy(
                                    rows = block.rows.map { r ->
                                        r.map { c ->
                                            if (!c.isFormula && c.rawContent.contains(findTxt)) {
                                                count += c.rawContent.split(findTxt).size - 1
                                                c.copy(rawContent = c.rawContent.replace(findTxt, replaceTxt))
                                            } else c
                                        }
                                    }
                                )
                                else -> block
                            }
                        }
                    )
                }
                showFindReplaceDialog = false
                onMessage(if (count > 0) "${OfficeFormulaEngine.toBanglaDigits(count.toString())}টি স্থানে পরিবর্তন হয়েছে" else "কোনো মিল পাওয়া যায়নি")
            }
        )
    }

    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            title = { Text("টেমপ্লেট মেকার থেকে আনুন", fontWeight = FontWeight.Bold) },
            text = {
                if (availableTemplates.isEmpty()) Text("কোনো সংরক্ষিত টেমপ্লেট পাওয়া যায়নি।")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    items(availableTemplates, key = { it.id }) { tpl ->
                        Surface(
                            color = IndigoSoft.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                val imported = OfficeDocStore.importFromSavedTemplate(tpl)
                                showTemplatePicker = false
                                scope.launch {
                                    docs = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, imported) }
                                    openDocument(imported)
                                    onMessage("'${tpl.name}' অফিস স্টুডিওতে আনা হয়েছে")
                                }
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoOffice)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.name.ifBlank { "নামহীন টেমপ্লেট" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${tpl.columns.count { it.visible }} কলাম · ${tpl.pageSize.name}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.FileDownload, contentDescription = "আনুন", tint = IndigoOffice)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTemplatePicker = false }) { Text("বন্ধ করুন") } }
        )
    }

    if (showRenameDialog && activeDoc != null) {
        var draftTitle by remember(activeDoc?.id) { mutableStateOf(activeDoc!!.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("ডকুমেন্টের নাম পরিবর্তন") },
            text = { OutlinedTextField(value = draftTitle, onValueChange = { draftTitle = it }, singleLine = true, label = { Text("শিরোনাম") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { commitDoc { it.copy(title = draftTitle.trim().ifBlank { "নতুন ডকুমেন্ট" }) }; showRenameDialog = false }) { Text("সংরক্ষণ") } },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("বাতিল") } }
        )
    }

    if (showHeaderFooterDialog && activeDoc != null) {
        val d = activeDoc!!
        var h by remember(d.id) { mutableStateOf(d.headerText) }
        var f by remember(d.id) { mutableStateOf(d.footerText) }
        var p by remember(d.id) { mutableStateOf(d.showPageNumbers) }
        AlertDialog(
            onDismissRequest = { showHeaderFooterDialog = false },
            title = { Text("হেডার, ফুটার ও পৃষ্ঠা নম্বর") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = h, onValueChange = { h = it }, singleLine = true, label = { Text("হেডার (উপরে)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = f, onValueChange = { f = it }, singleLine = true, label = { Text("ফুটার (নিচে)") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("পৃষ্ঠা নম্বর দেখান")
                        Switch(checked = p, onCheckedChange = { p = it })
                    }
                }
            },
            confirmButton = { Button(onClick = { commitDoc { it.copy(headerText = h, footerText = f, showPageNumbers = p) }; showHeaderFooterDialog = false }) { Text("প্রয়োগ") } },
            dismissButton = { TextButton(onClick = { showHeaderFooterDialog = false }) { Text("বাতিল") } }
        )
    }

    if (pendingDeleteDoc != null) {
        val target = pendingDeleteDoc!!
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("ডকুমেন্ট মুছে ফেলবেন?") },
            text = { Text("'${target.title}' স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), onClick = {
                    pendingDeleteDoc = null
                    scope.launch { docs = withContext(Dispatchers.IO) { OfficeDocStore.delete(ctx, target.id) }; onMessage("ডকুমেন্ট মুছে ফেলা হয়েছে") }
                }) { Text("মুছুন") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteDoc = null }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun OfficeImageBlockView(
    block: OfficeBlock.ImageBlock,
    isSelected: Boolean,
    zoom: Float,
    readingMode: Boolean,
    onSelect: () -> Unit,
    onResize: (Float) -> Unit,
    onCaptionChange: (String) -> Unit
) {
    val ctx = LocalContext.current
    val bmp: Bitmap? = remember(block.imageFileName) { OfficeDocStore.loadImageBitmap(ctx, block.imageFileName) }
    val alignment = when (block.align) {
        OfficeAlign.LEFT -> Alignment.Start
        OfficeAlign.RIGHT -> Alignment.End
        else -> Alignment.CenterHorizontally
    }
    Column(
        horizontalAlignment = alignment,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = (6f * zoom).dp)
            .clip(RoundedCornerShape(4.dp))
            .border(if (isSelected) 1.2.dp else 0.dp, if (isSelected) MobiAccentBlue else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(enabled = !readingMode, onClick = onSelect)
            .padding(4.dp)
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = block.caption.ifBlank { if (block.isSignature) "স্বাক্ষর" else "সংযুক্ত ছবি" },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth(block.widthFraction.coerceIn(0.15f, 1f))
            )
        } else {
            Text("[ছবি পাওয়া যায়নি]", fontSize = 11.sp, color = Color.Gray)
        }
        if (block.caption.isNotBlank() || (isSelected && !readingMode && !block.isSignature)) {
            if (readingMode) {
                Text(block.caption, fontSize = (10f * zoom).sp, color = Color(0xFF475569), textAlign = TextAlign.Center)
            } else {
                BasicTextField(
                    value = block.caption,
                    onValueChange = onCaptionChange,
                    textStyle = TextStyle(fontSize = (10f * zoom).sp, color = Color(0xFF475569), textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp)
                )
            }
        }
        if (isSelected && !readingMode) {
            Slider(
                value = block.widthFraction,
                onValueChange = onResize,
                valueRange = 0.18f..1.0f,
                modifier = Modifier.fillMaxWidth(0.7f).height(26.dp)
            )
        }
    }
}

@Composable
private fun OfficeEditableTableBlock(
    block: OfficeBlock.TableBlock,
    numeralMode: OfficeNumeralMode,
    zoom: Float,
    selectedCell: SelectedTableCell?,
    showGridHeaders: Boolean,
    readingMode: Boolean,
    onSelectCell: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colCount = block.colCount.coerceAtLeast(1)
    val weights = List(colCount) { idx -> block.columnWeights.getOrNull(idx)?.coerceAtLeast(0.35f) ?: 1f }
    val borderColor = Color(block.borderColorInt)

    Column(modifier = modifier) {
        if (showGridHeaders) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.width((22f * zoom).dp))
                for (cIdx in 0 until colCount) {
                    val isColSelected = selectedCell?.colIdx == cIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(weights[cIdx]).background(if (isColSelected) MobiAccentBlue else Color(0xFFE2E8F0)).border(0.5.dp, Color(0xFFCBD5E1)).padding(vertical = 2.dp)
                    ) {
                        Text(OfficeFormulaEngine.colIndexToLetters(cIdx), fontSize = (9.5f * zoom).sp, fontWeight = FontWeight.Bold, color = if (isColSelected) Color.White else Color(0xFF334155))
                    }
                }
            }
        }
        block.rows.forEachIndexed { rIdx, row ->
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                if (showGridHeaders) {
                    val isRowSelected = selectedCell?.rowIdx == rIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.width((22f * zoom).dp).fillMaxHeight().background(if (isRowSelected) MobiAccentBlue else Color(0xFFE2E8F0)).border(0.5.dp, Color(0xFFCBD5E1))
                    ) {
                        Text("${rIdx + 1}", fontSize = (9.5f * zoom).sp, fontWeight = FontWeight.Bold, color = if (isRowSelected) Color.White else Color(0xFF334155))
                    }
                }
                for (cIdx in 0 until colCount) {
                    val cell = row.getOrNull(cIdx) ?: OfficeCell()
                    val isSelected = selectedCell?.rowIdx == rIdx && selectedCell.colIdx == cIdx
                    val bgColor = when {
                        cell.bgColorInt != 0 -> Color(cell.bgColorInt)
                        rIdx == 0 && block.headerRowShaded -> Color(0xFFE2F1F0)
                        else -> Color.White
                    }
                    val display = OfficeFormulaEngine.evaluateCellDisplay(block.rows, rIdx, cIdx, numeralMode)
                    val align = when (cell.align) { OfficeAlign.LEFT -> TextAlign.Start; OfficeAlign.RIGHT -> TextAlign.End; else -> TextAlign.Center }
                    Box(
                        contentAlignment = when (cell.align) { OfficeAlign.LEFT -> Alignment.CenterStart; OfficeAlign.RIGHT -> Alignment.CenterEnd; else -> Alignment.Center },
                        modifier = Modifier
                            .weight(weights[cIdx])
                            .fillMaxHeight()
                            .heightIn(min = (32f * zoom).dp)
                            .background(bgColor)
                            .border(width = if (isSelected) 2.dp else if (block.showBorders) 0.7.dp else 0.dp, color = if (isSelected) MobiAccentBlue else if (block.showBorders) borderColor else Color.Transparent)
                            .clickable(enabled = !readingMode) { onSelectCell(rIdx, cIdx) }
                            .padding(horizontal = (5f * zoom).dp, vertical = (4f * zoom).dp)
                    ) {
                        if (cell.isFormula && !readingMode) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(MobiAccentBlue).align(Alignment.TopEnd))
                        }
                        Text(display, fontSize = (block.fontSizeSp * zoom).sp, fontWeight = if (cell.bold) FontWeight.Bold else FontWeight.Normal, fontStyle = if (cell.italic) FontStyle.Italic else FontStyle.Normal, color = if (display.startsWith("#")) Color(0xFFB91C1C) else Color(cell.textColorInt), textAlign = align, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficeLibraryView(
    docs: List<OfficeDocument>,
    folders: List<String>,
    selectedFolderFilter: String,
    recoveryDraft: OfficeDocument?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectFolderFilter: (String) -> Unit,
    onRecoverDraft: (OfficeDocument) -> Unit,
    onDismissRecovery: () -> Unit,
    onBack: () -> Unit,
    onCreateBlank: () -> Unit,
    onCreateBudgetStarter: () -> Unit,
    onCreateNoticeStarter: () -> Unit,
    onImportTemplate: () -> Unit,
    onOpenExternalFile: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenDoc: (OfficeDocument) -> Unit,
    onDuplicateDoc: (OfficeDocument) -> Unit,
    onDeleteDoc: (OfficeDocument) -> Unit
) {
    val filtered = remember(docs, searchQuery, selectedFolderFilter) {
        val q = searchQuery.trim()
        val byFolder = when (selectedFolderFilter) {
            "__ALL__" -> docs
            "__RECENT__" -> docs.sortedByDescending { it.lastOpenedAtMs }.take(8)
            else -> docs.filter { it.folderName == selectedFolderFilter }
        }
        if (q.isEmpty()) byFolder else byFolder.filter { it.title.contains(q, ignoreCase = true) }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Scaffold(
        containerColor = SlateBg,
        topBar = {
            Surface(color = MobiTopBarBg, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("office_studio_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান", tint = Color.White)
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(MobiAccentBlue)) {
                        Icon(Icons.Rounded.Article, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("অফিস স্টুডিও", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Word, Excel ফর্মুলা, প্রিসেট ও PDF", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateBlank, containerColor = MobiAccentBlue, contentColor = Color.White, modifier = Modifier.testTag("office_new_doc_fab")) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন ডকুমেন্ট")
            }
        }
    ) { innerPadding ->
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 88.dp), verticalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)) {
                if (recoveryDraft != null) {
                    item {
                        Surface(
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFD97706)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, tint = Color(0xFFB45309))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("অসমাপ্ত খসড়া পাওয়া গেছে", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF92400E))
                                    Text(recoveryDraft.title, fontSize = 11.5.sp, color = Color(0xFF78350F), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = onDismissRecovery) { Text("বাদ") }
                                Button(onClick = { onRecoverDraft(recoveryDraft) }) { Text("খুলুন") }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { onSearchChange("") }) { Icon(Icons.Rounded.Close, contentDescription = "মুছুন") } },
                        placeholder = { Text("ডকুমেন্ট খুঁজুন...") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("office_search_input")
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        StarterCard("ফাঁকা ডকুমেন্ট", "Word ও টেবিল", Icons.Rounded.Description, MobiAccentBlue, MobiAccentBlueSoft, "office_starter_blank_btn", onCreateBlank)
                        StarterCard("ফর্মুলাসহ হিসাব", "=SUM, =AVERAGE", Icons.Rounded.Functions, TealPrimary, TealSoft, "office_starter_budget_btn", onCreateBudgetStarter)
                        StarterCard("বিদ্যালয় নোটিশ", "প্রস্তুত ছক", Icons.Rounded.Article, TealDark, TealSoft, "office_starter_notice_btn", onCreateNoticeStarter)
                        StarterCard("প্রিসেট লাইব্রেরি", "নাম/ঠিকানা/স্বাক্ষর", Icons.Rounded.Bookmark, IndigoOffice, IndigoSoft, "office_library_presets_btn", onOpenPresets)
                        StarterCard("DOCX / TXT খুলুন", "ফোন থেকে ইমপোর্ট", Icons.Rounded.FileOpen, Color(0xFF475569), Color(0xFFE2E8F0), "office_library_open_ext_btn", onOpenExternalFile)
                    }
                }

                item {
                    Surface(
                        color = IndigoSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onImportTemplate).testTag("office_library_import_template_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(IndigoOffice)) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("টেমপ্লেট মেকার থেকে ফরমেট আনুন", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = IndigoOffice)
                                Text("যেকোনো টেমপ্লেট এনে মুক্তভাবে এডিট, প্রিসেট ও ফর্মুলা যোগ করুন", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Folder Filter Chips
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        val chips = listOf("__ALL__" to "সব", "__RECENT__" to "সাম্প্রতিক") + folders.map { it to it }
                        chips.forEach { (key, label) ->
                            val sel = key == selectedFolderFilter
                            Surface(
                                color = if (sel) MobiAccentBlue else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, if (sel) MobiAccentBlue else Color(0xFFCBD5E1)),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(999.dp)).clickable { onSelectFolderFilter(key) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                    if (!key.startsWith("__")) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = if (sel) Color.White else MobiAccentBlue, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                                Icon(Icons.Rounded.Article, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("কোনো ডকুমেন্ট নেই", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { doc ->
                        val tableCount = doc.blocks.count { it is OfficeBlock.TableBlock }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onOpenDoc(doc) }.testTag("office_doc_card_${doc.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(if (tableCount > 0) MobiAccentBlueSoft else TealSoft)) {
                                    Icon(if (tableCount > 0) Icons.Rounded.TableChart else Icons.Rounded.Description, contentDescription = null, tint = if (tableCount > 0) MobiAccentBlue else TealPrimary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(doc.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        if (doc.isLocked) {
                                            Spacer(Modifier.width(5.dp))
                                            Icon(Icons.Rounded.Lock, contentDescription = "লক করা", tint = Color(0xFFB45309), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = (if (doc.folderName.isNotBlank()) "${doc.folderName} · " else "") + "${doc.pageSize.labelBn} · ${dateFmt.format(Date(doc.updatedAtMs))}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDuplicateDoc(doc) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { onDeleteDoc(doc) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterCard(title: String, subtitle: String, icon: ImageVector, accent: Color, softBg: Color, tag: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        shadowElevation = 1.dp,
        modifier = Modifier.width(142.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).testTag(tag)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(softBg)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

private fun mapCell(rows: List<List<OfficeCell>>, rowIdx: Int, colIdx: Int, transform: (OfficeCell) -> OfficeCell): List<List<OfficeCell>> =
    rows.mapIndexed { r, row -> if (r != rowIdx) row else row.mapIndexed { c, cell -> if (c == colIdx) transform(cell) else cell } }
