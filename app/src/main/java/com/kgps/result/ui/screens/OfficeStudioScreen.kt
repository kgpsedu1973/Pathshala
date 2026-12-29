package com.kgps.result.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.SavedTemplate
import com.kgps.result.TemplateMakerLocalStore
import com.kgps.result.office.OfficeAlign
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeCell
import com.kgps.result.office.OfficeDocStore
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeFontFamily
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeListType
import com.kgps.result.office.OfficeNumeralMode
import com.kgps.result.office.OfficeOrientation
import com.kgps.result.office.OfficePdfExporter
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SelectedTableCell(
    val tableId: String,
    val rowIdx: Int,
    val colIdx: Int
)

private data class CopiedTextStyle(
    val fontSizeSp: Float,
    val fontFamily: OfficeFontFamily,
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
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var docs by remember { mutableStateOf<List<OfficeDocument>>(emptyList()) }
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

    val undoStack = remember { mutableStateListOf<OfficeDocument>() }
    val redoStack = remember { mutableStateListOf<OfficeDocument>() }
    var isSaving by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    var showTemplatePicker by remember { mutableStateOf(false) }
    var availableTemplates by remember { mutableStateOf<List<SavedTemplate>>(emptyList()) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showHeaderFooterDialog by remember { mutableStateOf(false) }
    var showWordCountDialog by remember { mutableStateOf(false) }
    var showFindReplaceDialog by remember { mutableStateOf(false) }
    var pendingDeleteDoc by remember { mutableStateOf<OfficeDocument?>(null) }

    LaunchedEffect(Unit) {
        docs = withContext(Dispatchers.IO) { OfficeDocStore.loadAll(ctx) }
    }

    LaunchedEffect(activeDoc) {
        val current = activeDoc ?: return@LaunchedEffect
        delay(650)
        isSaving = true
        val savedList = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, current) }
        docs = savedList
        isSaving = false
    }

    fun openDocument(doc: OfficeDocument) {
        undoStack.clear()
        redoStack.clear()
        activeDoc = doc
        selectedBlockId = doc.blocks.firstOrNull()?.id
        selectedCell = null
        activeRibbonTab = OfficeRibbonTab.HOME
        readingMode = false
        ribbonExpanded = true
        zoom = 1f
    }

    fun closeEditor() {
        val current = activeDoc
        if (current != null) {
            scope.launch {
                val savedList = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, current) }
                docs = savedList
            }
        }
        activeDoc = null
        selectedBlockId = null
        selectedCell = null
        readingMode = false
    }

    fun commitDoc(pushUndo: Boolean = true, transform: (OfficeDocument) -> OfficeDocument) {
        val cur = activeDoc ?: return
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
            doc.copy(
                blocks = doc.blocks.map { block ->
                    if (block.id == targetId && block is OfficeBlock.TextBlock) transform(block) else block
                }
            )
        }
    }

    fun updateTableBlock(tableId: String, pushUndo: Boolean = true, transform: (OfficeBlock.TableBlock) -> OfficeBlock.TableBlock) {
        commitDoc(pushUndo) { doc ->
            doc.copy(
                blocks = doc.blocks.map { block ->
                    if (block.id == tableId && block is OfficeBlock.TableBlock) transform(block) else block
                }
            )
        }
    }

    fun openTemplateImportDialog() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { TemplateMakerLocalStore.loadTemplates(ctx) }
            availableTemplates = loaded
            showTemplatePicker = true
        }
    }

    fun exportAndOptionallyShare(shareAfter: Boolean) {
        val doc = activeDoc ?: return
        if (isExporting) return
        isExporting = true
        scope.launch {
            try {
                val pdfFile = withContext(Dispatchers.IO) {
                    OfficeDocStore.upsert(ctx, doc)
                    OfficePdfExporter.exportToPdfFile(ctx, doc)
                }
                if (shareAfter) {
                    OfficePdfExporter.sharePdf(ctx, pdfFile, doc.title)
                } else {
                    onMessage("PDF তৈরি হয়েছে: ${pdfFile.name}")
                    OfficePdfExporter.sharePdf(ctx, pdfFile, doc.title)
                }
            } catch (e: Exception) {
                onMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
            } finally {
                isExporting = false
            }
        }
    }

    val clipboard = remember(ctx) {
        ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    BackHandler(enabled = activeDoc != null) {
        if (readingMode) {
            readingMode = false
        } else {
            closeEditor()
        }
    }

    if (activeDoc == null) {
        OfficeLibraryView(
            docs = docs,
            searchQuery = searchQuery,
            onSearchChange = { searchQuery = it },
            onBack = onBack,
            onCreateBlank = { openDocument(OfficeDocStore.createBlankDocument()) },
            onCreateBudgetStarter = { openDocument(OfficeDocStore.createBudgetFormulaStarter()) },
            onCreateNoticeStarter = { openDocument(OfficeDocStore.createNoticeStarter()) },
            onImportTemplate = ::openTemplateImportDialog,
            onOpenDoc = ::openDocument,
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
        val activeCellObj = selectedCell?.let { sc ->
            activeTableBlock?.rows?.getOrNull(sc.rowIdx)?.getOrNull(sc.colIdx)
        }
        val workspaceBg = if (darkCanvas) MobiCanvasDarkBg else MobiCanvasLightBg

        Scaffold(
            containerColor = workspaceBg,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MobiOfficeTopBar(
                        title = doc.title,
                        activeTab = activeRibbonTab,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        isSaving = isSaving,
                        isExporting = isExporting,
                        readingMode = readingMode,
                        onBackToLibrary = ::closeEditor,
                        onRenameDoc = { showRenameDialog = true },
                        onImportTemplate = ::openTemplateImportDialog,
                        onExportPdf = { exportAndOptionallyShare(shareAfter = false) },
                        onSharePdf = { exportAndOptionallyShare(shareAfter = true) },
                        onSelectTab = {
                            activeRibbonTab = it
                            ribbonExpanded = true
                        },
                        onSaveNow = {
                            scope.launch {
                                isSaving = true
                                val list = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, doc) }
                                docs = list
                                isSaving = false
                                onMessage("সংরক্ষিত হয়েছে")
                            }
                        },
                        onUndo = {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(doc)
                                activeDoc = prev
                            }
                        },
                        onRedo = {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(doc)
                                activeDoc = next
                            }
                        },
                        onToggleReadingMode = {
                            readingMode = !readingMode
                            if (readingMode) selectedCell = null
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
                                    onMessage("পেস্ট করা হয়েছে")
                                } else {
                                    onMessage("ক্লিপবোর্ড ফাঁকা")
                                }
                            },
                            onCut = {
                                val tb = selectedTextBlock ?: return@MobiOfficeTopRibbon
                                if (tb.text.isNotEmpty()) {
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("office_text", tb.text))
                                    updateSelectedTextBlock { it.copy(text = "") }
                                    onMessage("কাট করা হয়েছে")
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
                                    fontSizeSp = tb.fontSizeSp,
                                    fontFamily = tb.fontFamily,
                                    bold = tb.bold,
                                    italic = tb.italic,
                                    underline = tb.underline,
                                    strikethrough = tb.strikethrough,
                                    subscript = tb.subscript,
                                    superscript = tb.superscript,
                                    textColorInt = tb.textColorInt,
                                    highlightColorInt = tb.highlightColorInt,
                                    align = tb.align,
                                    lineSpacing = tb.lineSpacing
                                )
                                onMessage("ফরম্যাট কপি হয়েছে — অন্য প্যারাগ্রাফে ট্যাপ করে পেস্ট ফরম্যাট দিন")
                            },
                            onPasteFormat = {
                                val cf = copiedFormat ?: return@MobiOfficeTopRibbon
                                updateSelectedTextBlock { tb ->
                                    tb.copy(
                                        fontSizeSp = cf.fontSizeSp,
                                        fontFamily = cf.fontFamily,
                                        bold = cf.bold,
                                        italic = cf.italic,
                                        underline = cf.underline,
                                        strikethrough = cf.strikethrough,
                                        subscript = cf.subscript,
                                        superscript = cf.superscript,
                                        textColorInt = cf.textColorInt,
                                        highlightColorInt = cf.highlightColorInt,
                                        align = cf.align,
                                        lineSpacing = cf.lineSpacing
                                    )
                                }
                                onMessage("ফরম্যাট প্রয়োগ হয়েছে")
                            },
                            onSetFontFamily = { ff ->
                                updateSelectedTextBlock { it.copy(fontFamily = ff) }
                            },
                            onAdjustFontSize = { delta ->
                                updateSelectedTextBlock { it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(9f, 32f)) }
                            },
                            onCycleCase = {
                                updateSelectedTextBlock { tb ->
                                    val t = tb.text
                                    val next = when {
                                        t.isEmpty() -> t
                                        t == t.lowercase() -> t.uppercase()
                                        t == t.uppercase() -> t.split(" ").joinToString(" ") { w ->
                                            w.lowercase().replaceFirstChar { it.titlecase() }
                                        }
                                        else -> t.lowercase()
                                    }
                                    tb.copy(text = next)
                                }
                            },
                            onClearFormatting = {
                                updateSelectedTextBlock { tb ->
                                    tb.copy(
                                        fontSizeSp = 12.5f,
                                        fontFamily = OfficeFontFamily.DEFAULT,
                                        bold = false,
                                        italic = false,
                                        underline = false,
                                        strikethrough = false,
                                        subscript = false,
                                        superscript = false,
                                        textColorInt = 0xFF1A202C.toInt(),
                                        highlightColorInt = 0,
                                        indentLevel = 0
                                    )
                                }
                            },
                            onToggleBold = {
                                val sc = selectedCell
                                if (sc != null) {
                                    updateTableBlock(sc.tableId) { tb ->
                                        tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(bold = !it.bold) })
                                    }
                                } else {
                                    updateSelectedTextBlock { it.copy(bold = !it.bold) }
                                }
                            },
                            onToggleItalic = {
                                val sc = selectedCell
                                if (sc != null) {
                                    updateTableBlock(sc.tableId) { tb ->
                                        tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(italic = !it.italic) })
                                    }
                                } else {
                                    updateSelectedTextBlock { it.copy(italic = !it.italic) }
                                }
                            },
                            onToggleUnderline = {
                                updateSelectedTextBlock { it.copy(underline = !it.underline) }
                            },
                            onToggleStrike = {
                                updateSelectedTextBlock { it.copy(strikethrough = !it.strikethrough) }
                            },
                            onToggleSubscript = {
                                updateSelectedTextBlock { it.copy(subscript = !it.subscript, superscript = false) }
                            },
                            onToggleSuperscript = {
                                updateSelectedTextBlock { it.copy(superscript = !it.superscript, subscript = false) }
                            },
                            onSetTextColor = { colorInt ->
                                val sc = selectedCell
                                if (sc != null) {
                                    updateTableBlock(sc.tableId) { tb ->
                                        tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(textColorInt = colorInt) })
                                    }
                                } else {
                                    updateSelectedTextBlock { it.copy(textColorInt = colorInt) }
                                }
                            },
                            onSetHighlightColor = { colorInt ->
                                updateSelectedTextBlock { it.copy(highlightColorInt = colorInt) }
                            },
                            onSetAlign = { align ->
                                val sc = selectedCell
                                if (sc != null) {
                                    updateTableBlock(sc.tableId) { tb ->
                                        tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(align = align) })
                                    }
                                } else {
                                    updateSelectedTextBlock { it.copy(align = align) }
                                }
                            },
                            onSetListType = { lt ->
                                updateSelectedTextBlock { it.copy(listType = lt) }
                            },
                            onAdjustIndent = { delta ->
                                updateSelectedTextBlock { it.copy(indentLevel = (it.indentLevel + delta).coerceIn(0, 4)) }
                            },
                            onCycleLineSpacing = {
                                updateSelectedTextBlock { tb ->
                                    val next = when {
                                        tb.lineSpacing < 1.2f -> 1.3f
                                        tb.lineSpacing < 1.45f -> 1.6f
                                        tb.lineSpacing < 1.85f -> 2.0f
                                        else -> 1.15f
                                    }
                                    tb.copy(lineSpacing = next)
                                }
                            },
                            onCycleSpaceAfter = {
                                updateSelectedTextBlock { tb ->
                                    val next = when {
                                        tb.spaceAfterDp < 4f -> 6f
                                        tb.spaceAfterDp < 10f -> 12f
                                        tb.spaceAfterDp < 18f -> 20f
                                        else -> 2f
                                    }
                                    tb.copy(spaceAfterDp = next)
                                }
                            },
                            onInsertParagraph = {
                                val newPara = OfficeBlock.TextBlock(text = "", fontSizeSp = 12.5f)
                                commitDoc { d ->
                                    val idx = d.blocks.indexOfFirst { it.id == selectedBlockId }.let { if (it >= 0) it + 1 else d.blocks.size }
                                    val mut = d.blocks.toMutableList()
                                    mut.add(idx, newPara)
                                    d.copy(blocks = mut)
                                }
                                selectedBlockId = newPara.id
                                selectedCell = null
                                activeRibbonTab = OfficeRibbonTab.HOME
                            },
                            onInsertTable = {
                                val tbl = OfficeBlock.TableBlock(
                                    rows = defaultTableRows(rowCount = 4, colCount = 3),
                                    columnWeights = listOf(1f, 1f, 1f)
                                )
                                commitDoc { d ->
                                    val idx = d.blocks.indexOfFirst { it.id == selectedBlockId }.let { if (it >= 0) it + 1 else d.blocks.size }
                                    val mut = d.blocks.toMutableList()
                                    mut.add(idx, tbl)
                                    d.copy(blocks = mut)
                                }
                                selectedBlockId = tbl.id
                                selectedCell = SelectedTableCell(tbl.id, 1, 0)
                                activeRibbonTab = OfficeRibbonTab.TABLE
                            },
                            onInsertBudgetTable = {
                                val starterTbl = OfficeDocStore.createBudgetFormulaStarter().blocks.filterIsInstance<OfficeBlock.TableBlock>().firstOrNull()
                                if (starterTbl != null) {
                                    val fresh = starterTbl.copy(id = "tb_${java.util.UUID.randomUUID().toString().take(8)}")
                                    commitDoc { d ->
                                        val idx = d.blocks.indexOfFirst { it.id == selectedBlockId }.let { if (it >= 0) it + 1 else d.blocks.size }
                                        val mut = d.blocks.toMutableList()
                                        mut.add(idx, fresh)
                                        d.copy(blocks = mut)
                                    }
                                    selectedBlockId = fresh.id
                                    selectedCell = SelectedTableCell(fresh.id, fresh.rows.lastIndex, fresh.colCount - 1)
                                    activeRibbonTab = OfficeRibbonTab.TABLE
                                }
                            },
                            onInsertPageBreak = {
                                val pb = OfficeBlock.PageBreakBlock()
                                commitDoc { d ->
                                    val idx = d.blocks.indexOfFirst { it.id == selectedBlockId }.let { if (it >= 0) it + 1 else d.blocks.size }
                                    val mut = d.blocks.toMutableList()
                                    mut.add(idx, pb)
                                    d.copy(blocks = mut)
                                }
                                selectedBlockId = pb.id
                                selectedCell = null
                            },
                            onMoveSelectedBlock = { delta ->
                                val targetId = selectedBlockId ?: return@MobiOfficeTopRibbon
                                commitDoc { d ->
                                    val idx = d.blocks.indexOfFirst { it.id == targetId }
                                    val targetIdx = idx + delta
                                    if (idx >= 0 && targetIdx in d.blocks.indices) {
                                        val mut = d.blocks.toMutableList()
                                        val item = mut.removeAt(idx)
                                        mut.add(targetIdx, item)
                                        d.copy(blocks = mut)
                                    } else d
                                }
                            },
                            onDeleteSelectedBlock = {
                                val targetId = selectedBlockId ?: return@MobiOfficeTopRibbon
                                commitDoc { d ->
                                    if (d.blocks.size <= 1) {
                                        d.copy(blocks = listOf(OfficeBlock.TextBlock(text = "")))
                                    } else {
                                        d.copy(blocks = d.blocks.filterNot { it.id == targetId })
                                    }
                                }
                                selectedBlockId = activeDoc?.blocks?.firstOrNull()?.id
                                selectedCell = null
                            },
                            onAddRowBelow = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val insertIdx = (selectedCell?.rowIdx ?: tb.rows.lastIndex).coerceIn(0, tb.rows.lastIndex) + 1
                                    val cols = tb.colCount.coerceAtLeast(1)
                                    val newRow = List(cols) { OfficeCell() }
                                    val mut = tb.rows.toMutableList()
                                    mut.add(insertIdx, newRow)
                                    tb.copy(rows = mut)
                                }
                            },
                            onAddRowAbove = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val insertIdx = (selectedCell?.rowIdx ?: 0).coerceIn(0, tb.rows.size)
                                    val cols = tb.colCount.coerceAtLeast(1)
                                    val newRow = List(cols) { OfficeCell() }
                                    val mut = tb.rows.toMutableList()
                                    mut.add(insertIdx, newRow)
                                    tb.copy(rows = mut)
                                }
                            },
                            onDeleteRow = {
                                val sc = selectedCell ?: return@MobiOfficeTopRibbon
                                updateTableBlock(sc.tableId) { tb ->
                                    if (tb.rows.size <= 1) tb else {
                                        val mut = tb.rows.toMutableList()
                                        mut.removeAt(sc.rowIdx.coerceIn(0, mut.lastIndex))
                                        tb.copy(rows = mut)
                                    }
                                }
                                selectedCell = null
                            },
                            onAddColumn = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val newColIndex = tb.colCount
                                    val nextRows = tb.rows.mapIndexed { rIdx, row ->
                                        row + OfficeCell(
                                            rawContent = if (rIdx == 0) "কলাম ${newColIndex + 1}" else "",
                                            bold = rIdx == 0,
                                            bgColorInt = if (rIdx == 0 && tb.headerRowShaded) 0xFFE2F1F0.toInt() else 0
                                        )
                                    }
                                    tb.copy(rows = nextRows, columnWeights = tb.columnWeights + 1f)
                                }
                            },
                            onDeleteColumn = {
                                val sc = selectedCell ?: return@MobiOfficeTopRibbon
                                updateTableBlock(sc.tableId) { tb ->
                                    if (tb.colCount <= 1) tb else {
                                        val dropIdx = sc.colIdx.coerceIn(0, tb.colCount - 1)
                                        val nextRows = tb.rows.map { row ->
                                            if (dropIdx in row.indices) row.filterIndexed { i, _ -> i != dropIdx } else row
                                        }
                                        val nextWeights = tb.columnWeights.filterIndexed { i, _ -> i != dropIdx }.ifEmpty { List(nextRows.firstOrNull()?.size ?: 1) { 1f } }
                                        tb.copy(rows = nextRows, columnWeights = nextWeights)
                                    }
                                }
                                selectedCell = null
                            },
                            onInsertAutoSumRow = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { tb ->
                                    val lastDataRow1 = tb.rows.size
                                    val cols = tb.colCount.coerceAtLeast(1)
                                    val sumRow = List(cols) { cIdx ->
                                        if (cIdx == 0) {
                                            OfficeCell(rawContent = "মোট", bold = true, align = OfficeAlign.LEFT, bgColorInt = 0xFFF1F5F9.toInt())
                                        } else {
                                            val colL = OfficeFormulaEngine.colIndexToLetters(cIdx)
                                            val hasNum = tb.rows.drop(1).any { r ->
                                                val txt = OfficeFormulaEngine.toAsciiDigits(r.getOrNull(cIdx)?.rawContent.orEmpty().trim()).replace(",", "")
                                                txt.toDoubleOrNull() != null || txt.startsWith("=")
                                            }
                                            OfficeCell(
                                                rawContent = if (hasNum && lastDataRow1 >= 2) "=SUM(${colL}2:${colL}$lastDataRow1)" else "",
                                                bold = true,
                                                align = OfficeAlign.RIGHT,
                                                bgColorInt = if (hasNum) 0xFFDCFCE7.toInt() else 0xFFF1F5F9.toInt()
                                            )
                                        }
                                    }
                                    tb.copy(rows = tb.rows + listOf(sumRow))
                                }
                                onMessage("অটো SUM সারি যুক্ত হয়েছে")
                            },
                            onToggleTableBorders = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { it.copy(showBorders = !it.showBorders) }
                            },
                            onToggleTableHeaderShade = {
                                val tid = activeTableId ?: return@MobiOfficeTopRibbon
                                updateTableBlock(tid) { it.copy(headerRowShaded = !it.headerRowShaded) }
                            },
                            onSetCellBgColor = { colorInt ->
                                val sc = selectedCell ?: return@MobiOfficeTopRibbon
                                updateTableBlock(sc.tableId) { tb ->
                                    tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(bgColorInt = colorInt) })
                                }
                            },
                            onSetPageSize = { ps -> commitDoc { it.copy(pageSize = ps) } },
                            onToggleOrientation = {
                                commitDoc {
                                    val next = if (it.orientation == OfficeOrientation.PORTRAIT) OfficeOrientation.LANDSCAPE else OfficeOrientation.PORTRAIT
                                    it.copy(orientation = next)
                                }
                            },
                            onSetMarginPreset = { mp -> commitDoc { it.copy(marginMm = mp.marginMm) } },
                            onToggleNumeralMode = {
                                commitDoc {
                                    val next = if (it.numeralMode == OfficeNumeralMode.BENGALI) OfficeNumeralMode.ENGLISH else OfficeNumeralMode.BENGALI
                                    it.copy(numeralMode = next)
                                }
                            },
                            onOpenHeaderFooterDialog = { showHeaderFooterDialog = true },
                            onTogglePageNumbers = { commitDoc { it.copy(showPageNumbers = !it.showPageNumbers) } },
                            onOpenWordCount = { showWordCountDialog = true },
                            onOpenFindReplace = { showFindReplaceDialog = true },
                            onTrimExtraSpaces = {
                                commitDoc { d ->
                                    d.copy(
                                        blocks = d.blocks.map { block ->
                                            if (block is OfficeBlock.TextBlock) {
                                                block.copy(text = block.text.replace(Regex("[ \\t]{2,}"), " ").trim())
                                            } else block
                                        }
                                    )
                                }
                                onMessage("অতিরিক্ত স্পেস পরিষ্কার হয়েছে")
                            },
                            onToggleReadingMode = {
                                readingMode = true
                                selectedCell = null
                            },
                            onZoomOut = { zoom = (zoom - 0.1f).coerceAtLeast(0.75f) },
                            onZoomIn = { zoom = (zoom + 0.1f).coerceAtMost(1.45f) },
                            onZoomReset = { zoom = 1f },
                            onToggleRuler = { showRuler = !showRuler },
                            onToggleDarkCanvas = { darkCanvas = !darkCanvas },
                            onRenameDoc = { showRenameDialog = true },
                            onDuplicateDoc = {
                                scope.launch {
                                    val (copy, list) = withContext(Dispatchers.IO) { OfficeDocStore.duplicate(ctx, doc) }
                                    docs = list
                                    openDocument(copy)
                                    onMessage("ডকুমেন্টের কপি খোলা হয়েছে")
                                }
                            },
                            onImportTemplate = ::openTemplateImportDialog,
                            onSaveNow = {
                                scope.launch {
                                    isSaving = true
                                    val list = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, doc) }
                                    docs = list
                                    isSaving = false
                                    onMessage("সংরক্ষিত হয়েছে")
                                }
                            },
                            onExportPdf = { exportAndOptionallyShare(shareAfter = false) },
                            onSharePdf = { exportAndOptionallyShare(shareAfter = true) }
                        )

                        if (selectedCell != null && activeTableBlock != null && activeCellObj != null) {
                            val sc = selectedCell!!
                            val coord = OfficeFormulaEngine.cellCoordLabel(sc.rowIdx, sc.colIdx)
                            val eval = if (activeCellObj.isFormula) {
                                OfficeFormulaEngine.evaluateCellDisplay(activeTableBlock.rows, sc.rowIdx, sc.colIdx, doc.numeralMode)
                            } else ""
                            OfficeFormulaBar(
                                coordLabel = coord,
                                rawContent = activeCellObj.rawContent,
                                evaluatedPreview = eval,
                                isFormula = activeCellObj.isFormula,
                                onValueChange = { newVal ->
                                    updateTableBlock(sc.tableId, pushUndo = false) { tb ->
                                        tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(rawContent = newVal) })
                                    }
                                },
                                onInsertFormulaTemplate = { fn ->
                                    val colL = OfficeFormulaEngine.colIndexToLetters(sc.colIdx)
                                    val endRow1 = sc.rowIdx
                                    val startRow1 = if (endRow1 >= 2) 2 else 1
                                    val rangeExpr = if (endRow1 >= 1) "${colL}$startRow1:${colL}$endRow1" else "B2:B4"
                                    val template = when (fn) {
                                        "IF" -> "=IF(${colL}${endRow1.coerceAtLeast(1)}>=40,\"পাস\",\"ফেল\")"
                                        else -> "=$fn($rangeExpr)"
                                    }
                                    updateTableBlock(sc.tableId) { tb ->
                                        tb.copy(rows = mapCell(tb.rows, sc.rowIdx, sc.colIdx) { it.copy(rawContent = template, bold = true) })
                                    }
                                },
                                onDismissSelection = { selectedCell = null }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val baseSheetWidth = (if (doc.orientation == OfficeOrientation.LANDSCAPE) 620f else 404f) * zoom
            val sheetPadH = ((doc.marginMm / 18f) * 20f).coerceIn(10f, 32f).dp

            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Optional Horizontal Page Ruler (View Tab!)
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
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(if (i % 2 == 0) 6.dp else 4.dp)
                                            .background(Color(0xFF475569))
                                    )
                                    Text(
                                        text = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                                            OfficeFormulaEngine.toBanglaDigits(i.toString())
                                        } else "$i",
                                        fontSize = 7.5.sp,
                                        color = Color(0xFF475569),
                                        lineHeight = 8.sp
                                    )
                                }
                            }
                        }
                    }

                    // Crisp White Document Page framed by MobiOffice dark surround
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(2.dp),
                        modifier = Modifier
                            .width(baseSheetWidth.dp)
                            .heightIn(min = (if (doc.orientation == OfficeOrientation.LANDSCAPE) 430f else 620f).dp)
                            .shadow(8.dp, RoundedCornerShape(2.dp))
                            .border(0.6.dp, Color(0xFF9E9E9E), RoundedCornerShape(2.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sheetPadH, vertical = 22.dp)
                        ) {
                            if (doc.headerText.isNotBlank()) {
                                Text(
                                    text = doc.headerText,
                                    fontSize = (9.5f * zoom).sp,
                                    color = Color(0xFF64748B),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                HorizontalDivider(
                                    color = Color(0xFFCBD5E1),
                                    thickness = 0.7.dp,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                                )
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
                                                .clickable(enabled = !readingMode) {
                                                    selectedBlockId = block.id
                                                    selectedCell = null
                                                }
                                                .padding(vertical = 10.dp, horizontal = 6.dp)
                                        ) {
                                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF94A3B8))
                                            Text(
                                                text = "  পৃষ্ঠা বিরতি  ",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF64748B)
                                            )
                                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF94A3B8))
                                        }
                                    }

                                    is OfficeBlock.TextBlock -> {
                                        val prefix = when (block.listType) {
                                            OfficeListType.BULLET -> {
                                                numCounter = 0
                                                "• "
                                            }
                                            OfficeListType.NUMBERED -> {
                                                numCounter++
                                                val n = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                                                    OfficeFormulaEngine.toBanglaDigits(numCounter.toString())
                                                } else numCounter.toString()
                                                "$n. "
                                            }
                                            OfficeListType.NONE -> {
                                                numCounter = 0
                                                ""
                                            }
                                        }
                                        val textAlign = when (block.align) {
                                            OfficeAlign.CENTER -> TextAlign.Center
                                            OfficeAlign.RIGHT -> TextAlign.End
                                            OfficeAlign.JUSTIFY -> TextAlign.Justify
                                            OfficeAlign.LEFT -> TextAlign.Start
                                        }
                                        val deco = when {
                                            block.underline && block.strikethrough -> TextDecoration.combine(
                                                listOf(TextDecoration.Underline, TextDecoration.LineThrough)
                                            )
                                            block.underline -> TextDecoration.Underline
                                            block.strikethrough -> TextDecoration.LineThrough
                                            else -> TextDecoration.None
                                        }
                                        val composeFamily = when (block.fontFamily) {
                                            OfficeFontFamily.SERIF -> FontFamily.Serif
                                            OfficeFontFamily.MONO -> FontFamily.Monospace
                                            OfficeFontFamily.SANS -> FontFamily.SansSerif
                                            OfficeFontFamily.DEFAULT -> FontFamily.Default
                                        }
                                        val effectiveSizeSp = (if (block.subscript || block.superscript) block.fontSizeSp * 0.78f else block.fontSizeSp) * zoom
                                        val baselineShift = when {
                                            block.superscript -> BaselineShift.Superscript
                                            block.subscript -> BaselineShift.Subscript
                                            else -> BaselineShift.None
                                        }
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = (block.indentLevel * 18).dp,
                                                    bottom = block.spaceAfterDp.dp
                                                )
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    if (block.highlightColorInt != 0) Color(block.highlightColorInt)
                                                    else Color.Transparent
                                                )
                                                .border(
                                                    width = if (isSelected && selectedCell == null) 0.9.dp else 0.dp,
                                                    color = if (isSelected && selectedCell == null) MobiAccentBlue.copy(alpha = 0.45f) else Color.Transparent,
                                                    shape = RoundedCornerShape(3.dp)
                                                )
                                                .clickable(enabled = !readingMode) {
                                                    selectedBlockId = block.id
                                                    selectedCell = null
                                                    if (activeRibbonTab == OfficeRibbonTab.TABLE) {
                                                        activeRibbonTab = OfficeRibbonTab.HOME
                                                    }
                                                }
                                                .padding(horizontal = 3.dp, vertical = 2.dp)
                                        ) {
                                            if (prefix.isNotEmpty()) {
                                                Text(
                                                    text = prefix,
                                                    fontSize = effectiveSizeSp.sp,
                                                    fontFamily = composeFamily,
                                                    fontWeight = if (block.bold) FontWeight.Bold else FontWeight.Normal,
                                                    color = Color(block.textColorInt)
                                                )
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (block.text.isEmpty() && isSelected) {
                                                    Text(
                                                        text = "এখানে লিখুন...",
                                                        fontSize = effectiveSizeSp.sp,
                                                        fontFamily = composeFamily,
                                                        color = Color(0xFF94A3B8),
                                                        textAlign = textAlign,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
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
                                                    Text(
                                                        text = block.text.ifEmpty { " " },
                                                        style = textStyle,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                } else {
                                                    BasicTextField(
                                                        value = block.text,
                                                        onValueChange = { updated ->
                                                            selectedBlockId = block.id
                                                            selectedCell = null
                                                            commitDoc(pushUndo = false) { d ->
                                                                d.copy(
                                                                    blocks = d.blocks.map {
                                                                        if (it.id == block.id && it is OfficeBlock.TextBlock) {
                                                                            it.copy(text = updated)
                                                                        } else it
                                                                    }
                                                                )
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
                                            onSelectCell = { rIdx, cIdx ->
                                                if (!readingMode) {
                                                    selectedBlockId = block.id
                                                    selectedCell = SelectedTableCell(block.id, rIdx, cIdx)
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(32.dp))

                            if (doc.footerText.isNotBlank() || doc.showPageNumbers) {
                                HorizontalDivider(
                                    color = Color(0xFFCBD5E1),
                                    thickness = 0.7.dp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = doc.footerText,
                                        fontSize = (9.5f * zoom).sp,
                                        color = Color(0xFF64748B)
                                    )
                                    if (doc.showPageNumbers) {
                                        val pageLbl = if (doc.numeralMode == OfficeNumeralMode.BENGALI) "পৃষ্ঠা ১" else "Page 1"
                                        Text(
                                            text = pageLbl,
                                            fontSize = (9.5f * zoom).sp,
                                            color = Color(0xFF64748B)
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

    // ---- Dialogs ----

    if (showWordCountDialog && activeDoc != null) {
        val doc = activeDoc!!
        val allText = doc.blocks.filterIsInstance<OfficeBlock.TextBlock>().joinToString(" ") { it.text }
        val tableTexts = doc.blocks.filterIsInstance<OfficeBlock.TableBlock>().flatMap { tb ->
            tb.rows.flatMap { r -> r.map { it.rawContent } }
        }
        val words = (allText + " " + tableTexts.joinToString(" "))
            .trim()
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
        val chars = allText.length + tableTexts.sumOf { it.length }
        val paragraphs = doc.blocks.count { it is OfficeBlock.TextBlock }
        val tables = doc.blocks.count { it is OfficeBlock.TableBlock }
        val formulas = tableTexts.count { it.trimStart().startsWith("=") }
        val fmt = { n: Int -> if (doc.numeralMode == OfficeNumeralMode.BENGALI) OfficeFormulaEngine.toBanglaDigits(n.toString()) else n.toString() }

        AlertDialog(
            onDismissRequest = { showWordCountDialog = false },
            title = { Text("ডকুমেন্টের পরিসংখ্যান", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatLine("মোট শব্দ", fmt(words))
                    StatLine("মোট অক্ষর", fmt(chars))
                    StatLine("প্যারাগ্রাফ", fmt(paragraphs))
                    StatLine("টেবিল", fmt(tables))
                    StatLine("সক্রিয় ফর্মুলা", fmt(formulas))
                }
            },
            confirmButton = {
                TextButton(onClick = { showWordCountDialog = false }) { Text("ঠিক আছে") }
            }
        )
    }

    if (showFindReplaceDialog && activeDoc != null) {
        var findTxt by remember { mutableStateOf("") }
        var replaceTxt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFindReplaceDialog = false },
            title = { Text("খুঁজুন ও বদলান", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = findTxt,
                        onValueChange = { findTxt = it },
                        singleLine = true,
                        label = { Text("যা খুঁজবেন") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = replaceTxt,
                        onValueChange = { replaceTxt = it },
                        singleLine = true,
                        label = { Text("যার সাথে বদলাবেন") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = findTxt.isNotEmpty(),
                    onClick = {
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
                                        is OfficeBlock.TableBlock -> {
                                            block.copy(
                                                rows = block.rows.map { r ->
                                                    r.map { c ->
                                                        if (!c.isFormula && c.rawContent.contains(findTxt)) {
                                                            count += c.rawContent.split(findTxt).size - 1
                                                            c.copy(rawContent = c.rawContent.replace(findTxt, replaceTxt))
                                                        } else c
                                                    }
                                                }
                                            )
                                        }
                                        is OfficeBlock.PageBreakBlock -> block
                                    }
                                }
                            )
                        }
                        showFindReplaceDialog = false
                        onMessage(
                            if (count > 0) "${OfficeFormulaEngine.toBanglaDigits(count.toString())}টি স্থানে পরিবর্তন হয়েছে"
                            else "কোনো মিল পাওয়া যায়নি"
                        )
                    }
                ) { Text("সব বদলান") }
            },
            dismissButton = {
                TextButton(onClick = { showFindReplaceDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            title = { Text("টেমপ্লেট মেকার থেকে আনুন", fontWeight = FontWeight.Bold) },
            text = {
                if (availableTemplates.isEmpty()) {
                    Text("কোনো সংরক্ষিত টেমপ্লেট পাওয়া যায়নি। আগে 'টেমপ্লেট মেকার'-এ একটি টেমপ্লেট তৈরি করুন।")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        items(availableTemplates, key = { it.id }) { tpl ->
                            Surface(
                                color = IndigoSoft.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val imported = OfficeDocStore.importFromSavedTemplate(tpl)
                                        showTemplatePicker = false
                                        scope.launch {
                                            val list = withContext(Dispatchers.IO) { OfficeDocStore.upsert(ctx, imported) }
                                            docs = list
                                            openDocument(imported)
                                            onMessage("'${tpl.name}' অফিস স্টুডিওতে আনা হয়েছে")
                                        }
                                    }
                                    .testTag("office_pick_template_${tpl.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(IndigoOffice.copy(alpha = 0.14f))
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IndigoOffice, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.name.ifBlank { "নামহীন টেমপ্লেট" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${tpl.columns.count { it.visible }} কলাম · ${tpl.pageSize.name} · ${if (tpl.orientation.name == "LANDSCAPE") "আড়াআড়ি" else "লম্বা"}",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Rounded.FileDownload, contentDescription = "আমদানি", tint = IndigoOffice)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatePicker = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showRenameDialog && activeDoc != null) {
        var draftTitle by remember(activeDoc?.id) { mutableStateOf(activeDoc!!.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("ডকুমেন্টের নাম পরিবর্তন") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    label = { Text("শিরোনাম") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    commitDoc { it.copy(title = draftTitle.trim().ifBlank { "নতুন ডকুমেন্ট" }) }
                    showRenameDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showHeaderFooterDialog && activeDoc != null) {
        val doc = activeDoc!!
        var headerDraft by remember(doc.id) { mutableStateOf(doc.headerText) }
        var footerDraft by remember(doc.id) { mutableStateOf(doc.footerText) }
        var pageNumDraft by remember(doc.id) { mutableStateOf(doc.showPageNumbers) }
        AlertDialog(
            onDismissRequest = { showHeaderFooterDialog = false },
            title = { Text("হেডার, ফুটার ও পৃষ্ঠা নম্বর") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = headerDraft, onValueChange = { headerDraft = it }, singleLine = true, label = { Text("হেডার (উপরে)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = footerDraft, onValueChange = { footerDraft = it }, singleLine = true, label = { Text("ফুটার (নিচে)") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("পৃষ্ঠা নম্বর দেখান", fontWeight = FontWeight.Medium)
                        Switch(checked = pageNumDraft, onCheckedChange = { pageNumDraft = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    commitDoc { it.copy(headerText = headerDraft, footerText = footerDraft, showPageNumbers = pageNumDraft) }
                    showHeaderFooterDialog = false
                }) { Text("প্রয়োগ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showHeaderFooterDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (pendingDeleteDoc != null) {
        val target = pendingDeleteDoc!!
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("ডকুমেন্ট মুছে ফেলবেন?") },
            text = { Text("'${target.title}' স্থায়ীভাবে মুছে ফেলা হবে।") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        pendingDeleteDoc = null
                        scope.launch {
                            val list = withContext(Dispatchers.IO) { OfficeDocStore.delete(ctx, target.id) }
                            docs = list
                            onMessage("ডকুমেন্ট মুছে ফেলা হয়েছে")
                        }
                    }
                ) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold)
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
                Box(modifier = Modifier.width(22.dp))
                for (cIdx in 0 until colCount) {
                    val isColSelected = selectedCell?.colIdx == cIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(weights[cIdx])
                            .background(if (isColSelected) MobiAccentBlue else Color(0xFFE2E8F0))
                            .border(0.5.dp, Color(0xFFCBD5E1))
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = OfficeFormulaEngine.colIndexToLetters(cIdx),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isColSelected) Color.White else Color(0xFF334155)
                        )
                    }
                }
            }
        }

        block.rows.forEachIndexed { rIdx, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                if (showGridHeaders) {
                    val isRowSelected = selectedCell?.rowIdx == rIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(22.dp)
                            .fillMaxHeight()
                            .background(if (isRowSelected) MobiAccentBlue else Color(0xFFE2E8F0))
                            .border(0.5.dp, Color(0xFFCBD5E1))
                    ) {
                        Text(
                            text = "${rIdx + 1}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRowSelected) Color.White else Color(0xFF334155)
                        )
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
                    val align = when (cell.align) {
                        OfficeAlign.LEFT -> TextAlign.Start
                        OfficeAlign.RIGHT -> TextAlign.End
                        else -> TextAlign.Center
                    }
                    Box(
                        contentAlignment = when (cell.align) {
                            OfficeAlign.LEFT -> Alignment.CenterStart
                            OfficeAlign.RIGHT -> Alignment.CenterEnd
                            else -> Alignment.Center
                        },
                        modifier = Modifier
                            .weight(weights[cIdx])
                            .fillMaxHeight()
                            .heightIn(min = 34.dp)
                            .background(bgColor)
                            .border(
                                width = if (isSelected) 2.dp else if (block.showBorders) 0.7.dp else 0.dp,
                                color = if (isSelected) MobiAccentBlue else if (block.showBorders) borderColor else Color.Transparent
                            )
                            .clickable(enabled = !readingMode) { onSelectCell(rIdx, cIdx) }
                            .padding(horizontal = 5.dp, vertical = 4.dp)
                    ) {
                        if (cell.isFormula && !readingMode) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MobiAccentBlue)
                                    .align(Alignment.TopEnd)
                            )
                        }
                        Text(
                            text = display,
                            fontSize = (block.fontSizeSp * zoom).sp,
                            fontWeight = if (cell.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (cell.italic) FontStyle.Italic else FontStyle.Normal,
                            color = if (display.startsWith("#")) Color(0xFFB91C1C) else Color(cell.textColorInt),
                            textAlign = align,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficeLibraryView(
    docs: List<OfficeDocument>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    onCreateBlank: () -> Unit,
    onCreateBudgetStarter: () -> Unit,
    onCreateNoticeStarter: () -> Unit,
    onImportTemplate: () -> Unit,
    onOpenDoc: (OfficeDocument) -> Unit,
    onDuplicateDoc: (OfficeDocument) -> Unit,
    onDeleteDoc: (OfficeDocument) -> Unit
) {
    val filtered = remember(docs, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) docs else docs.filter { it.title.contains(q, ignoreCase = true) }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Scaffold(
        containerColor = SlateBg,
        topBar = {
            Surface(
                color = MobiTopBarBg,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("office_studio_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান", tint = Color.White)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MobiAccentBlue)
                    ) {
                        Icon(Icons.Rounded.Article, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("অফিস স্টুডিও", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(
                            "Word ও Excel ফর্মুলা একক এডিটর",
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateBlank,
                containerColor = MobiAccentBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("office_new_doc_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন ডকুমেন্ট")
            }
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "মুছুন")
                                }
                            }
                        },
                        placeholder = { Text("ডকুমেন্ট খুঁজুন...") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("office_search_input")
                    )
                }

                item {
                    Text(
                        text = "দ্রুত শুরু করুন",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        StarterCard(
                            title = "ফাঁকা ডকুমেন্ট",
                            subtitle = "Word লেখা ও টেবিল",
                            icon = Icons.Rounded.Description,
                            accent = MobiAccentBlue,
                            softBg = MobiAccentBlueSoft,
                            tag = "office_starter_blank_btn",
                            onClick = onCreateBlank
                        )
                        StarterCard(
                            title = "ফর্মুলাসহ হিসাব",
                            subtitle = "=SUM, =AVERAGE",
                            icon = Icons.Rounded.Functions,
                            accent = TealPrimary,
                            softBg = TealSoft,
                            tag = "office_starter_budget_btn",
                            onClick = onCreateBudgetStarter
                        )
                        StarterCard(
                            title = "বিদ্যালয় নোটিশ",
                            subtitle = "প্রস্তুত বিজ্ঞপ্তি ছক",
                            icon = Icons.Rounded.Article,
                            accent = TealDark,
                            softBg = TealSoft,
                            tag = "office_starter_notice_btn",
                            onClick = onCreateNoticeStarter
                        )
                    }
                }

                item {
                    Surface(
                        color = IndigoSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onImportTemplate)
                            .testTag("office_library_import_template_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IndigoOffice)
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "টেমপ্লেট মেকার থেকে ফরমেট আনুন",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = IndigoOffice
                                )
                                Text(
                                    text = "আগের যেকোনো ফরমেট এনে মুক্তভাবে এডিট ও ফর্মুলা যোগ করুন",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "সংরক্ষিত ডকুমেন্ট (${OfficeFormulaEngine.toBanglaDigits(filtered.size.toString())})",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Icon(Icons.Rounded.Article, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("কোনো ডকুমেন্ট নেই", fontWeight = FontWeight.Bold)
                                Text(
                                    "নতুন ডকুমেন্ট শুরু করুন অথবা টেমপ্লেট মেকার থেকে ফরমেট আনুন।",
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenDoc(doc) }
                                .testTag("office_doc_card_${doc.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (tableCount > 0) MobiAccentBlueSoft else TealSoft)
                                ) {
                                    Icon(
                                        imageVector = if (tableCount > 0) Icons.Rounded.TableChart else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (tableCount > 0) MobiAccentBlue else TealPrimary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${doc.pageSize.labelBn} · ${doc.orientation.labelBn}" +
                                            (if (tableCount > 0) " · ${OfficeFormulaEngine.toBanglaDigits(tableCount.toString())}টি টেবিল" else "") +
                                            " · ${dateFmt.format(Date(doc.updatedAtMs))}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDuplicateDoc(doc) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি করুন", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { onDeleteDoc(doc) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .width(146.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(softBg)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(9.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

private fun mapCell(
    rows: List<List<OfficeCell>>,
    rowIdx: Int,
    colIdx: Int,
    transform: (OfficeCell) -> OfficeCell
): List<List<OfficeCell>> = rows.mapIndexed { r, row ->
    if (r != rowIdx) row
    else row.mapIndexed { c, cell ->
        if (c == colIdx) transform(cell) else cell
    }
}
