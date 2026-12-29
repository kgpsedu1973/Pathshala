package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatColorReset
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Subscript
import androidx.compose.material.icons.rounded.Superscript
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.office.OfficeAlign
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeFontFamily
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeListType
import com.kgps.result.office.OfficeMarginPreset
import com.kgps.result.office.OfficeNumeralMode
import com.kgps.result.office.OfficeOrientation
import com.kgps.result.office.OfficePageSize
import com.kgps.result.office.OfficePalette

// Authentic MobiOffice Android chrome colors
val MobiTopBarBg = Color(0xFF141414)
val MobiMenuBg = Color(0xFF2B2B2B)
val MobiRibbonBg = Color(0xFFEBEBEB)
val MobiRibbonDivider = Color(0xFFC5C5C5)
val MobiRibbonActiveBg = Color(0xFFD0E1F9)
val MobiRibbonActiveBorder = Color(0xFF3B82F6)
val MobiRibbonIcon = Color(0xFF262626)
val MobiRibbonMuted = Color(0xFF707070)
val MobiCanvasDarkBg = Color(0xFF2B2B2B)
val MobiCanvasLightBg = Color(0xFFE2E8F0)
val MobiAccentBlue = Color(0xFF1D4ED8)
val MobiAccentBlueSoft = Color(0xFFDBEAFE)

enum class OfficeRibbonTab(val labelEn: String, val labelBn: String) {
    FILE("File", "ফাইল"),
    HOME("Home", "হোম"),
    INSERT("Insert", "ইনসার্ট"),
    TABLE("Table", "টেবিল (fx)"),
    LAYOUT("Layout", "লেআউট"),
    REVIEW("Review", "রিভিউ"),
    VIEW("View", "ভিউ")
}

/**
 * Authentic MobiOffice Android dark header bar:
 * [≡]  [ Home ▾ ]                 [Save] [Undo] [Redo] [Book/Read]
 */
@Composable
fun MobiOfficeTopBar(
    title: String,
    activeTab: OfficeRibbonTab,
    canUndo: Boolean,
    canRedo: Boolean,
    isSaving: Boolean,
    isExporting: Boolean,
    readingMode: Boolean,
    onBackToLibrary: () -> Unit,
    onRenameDoc: () -> Unit,
    onImportTemplate: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onSelectTab: (OfficeRibbonTab) -> Unit,
    onSaveNow: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleReadingMode: () -> Unit
) {
    var tabMenuExpanded by remember { mutableStateOf(false) }
    var hamburgerExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MobiTopBarBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp)
        ) {
            // Hamburger Menu (≡)
            Box {
                IconButton(
                    onClick = { hamburgerExpanded = true },
                    modifier = Modifier.testTag("office_menu_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "মেনু",
                        tint = Color.White
                    )
                }
                DropdownMenu(
                    expanded = hamburgerExpanded,
                    onDismissRequest = { hamburgerExpanded = false },
                    modifier = Modifier
                        .background(MobiMenuBg)
                        .width(220.dp)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    MobiDarkMenuItem("তালিকায় ফিরুন", Icons.Rounded.Description) {
                        hamburgerExpanded = false
                        onBackToLibrary()
                    }
                    MobiDarkMenuItem("নাম পরিবর্তন", Icons.Rounded.Edit) {
                        hamburgerExpanded = false
                        onRenameDoc()
                    }
                    MobiDarkMenuItem("টেমপ্লেট মেকার আনুন", Icons.Rounded.FileDownload) {
                        hamburgerExpanded = false
                        onImportTemplate()
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    MobiDarkMenuItem("PDF তৈরি করুন", Icons.Rounded.PictureAsPdf) {
                        hamburgerExpanded = false
                        onExportPdf()
                    }
                    MobiDarkMenuItem("PDF শেয়ার করুন", Icons.Rounded.Share) {
                        hamburgerExpanded = false
                        onSharePdf()
                    }
                }
            }

            // White Rounded Pill Tab Dropdown ("Home ▾")
            Box {
                Surface(
                    color = if (readingMode) Color(0xFF333333) else Color.White,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (readingMode) onToggleReadingMode()
                            else tabMenuExpanded = true
                        }
                        .testTag("office_tab_dropdown_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = if (readingMode) "পড়ার মোড" else activeTab.labelBn,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (readingMode) Color.White else Color(0xFF1A1A1A),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "ট্যাব বাছুন",
                            tint = if (readingMode) Color.White else Color(0xFF1A1A1A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Authentic Dark Floating Tab List (File, Home, Insert, Table, Layout, Review, View)
                DropdownMenu(
                    expanded = tabMenuExpanded,
                    onDismissRequest = { tabMenuExpanded = false },
                    modifier = Modifier
                        .background(MobiMenuBg)
                        .width(175.dp)
                ) {
                    OfficeRibbonTab.entries.forEach { tab ->
                        val isSelected = tab == activeTab
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = tab.labelBn,
                                        color = if (isSelected) Color(0xFF93C5FD) else Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 15.sp
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF93C5FD),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                tabMenuExpanded = false
                                onSelectTab(tab)
                            },
                            modifier = Modifier.testTag("office_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Save (Floppy)
            IconButton(
                onClick = onSaveNow,
                enabled = !isExporting,
                modifier = Modifier.testTag("office_top_save_btn")
            ) {
                if (isSaving || isExporting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = "সংরক্ষণ",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Undo
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.testTag("office_undo_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "পূর্বাবস্থায়",
                    tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Redo
            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier.testTag("office_redo_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "পুনরায়",
                    tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Reading Mode (Book icon)
            IconButton(
                onClick = onToggleReadingMode,
                modifier = Modifier.testTag("office_reading_mode_btn")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (readingMode) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = if (readingMode) "এডিটিং মোডে ফিরুন" else "পড়ার মোড",
                        tint = if (readingMode) Color(0xFF93C5FD) else Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MobiDarkMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp)
            )
        },
        text = {
            Text(text = label, color = Color.White, fontSize = 14.sp)
        },
        onClick = onClick
    )
}

/**
 * Classic Light-Gray Two-Row MobiOffice Desktop-Style Top Ribbon.
 */
@Composable
fun MobiOfficeTopRibbon(
    doc: OfficeDocument,
    activeTab: OfficeRibbonTab,
    isExpanded: Boolean,
    selectedTextBlock: OfficeBlock.TextBlock?,
    selectedCellBold: Boolean,
    selectedCellItalic: Boolean,
    selectedCellAlign: OfficeAlign?,
    selectedCellBgInt: Int?,
    hasSelectedBlock: Boolean,
    hasSelectedTable: Boolean,
    hasSelectedCell: Boolean,
    hasCopiedFormat: Boolean,
    showRuler: Boolean,
    darkCanvas: Boolean,
    zoom: Float,
    onToggleExpanded: () -> Unit,
    // Clipboard / Format painter
    onPaste: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onCopyFormat: () -> Unit,
    onPasteFormat: () -> Unit,
    // Home / Font / Paragraph
    onSetFontFamily: (OfficeFontFamily) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onCycleCase: () -> Unit,
    onClearFormatting: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrike: () -> Unit,
    onToggleSubscript: () -> Unit,
    onToggleSuperscript: () -> Unit,
    onSetTextColor: (Int) -> Unit,
    onSetHighlightColor: (Int) -> Unit,
    onSetAlign: (OfficeAlign) -> Unit,
    onSetListType: (OfficeListType) -> Unit,
    onAdjustIndent: (Int) -> Unit,
    onCycleLineSpacing: () -> Unit,
    onCycleSpaceAfter: () -> Unit,
    // Insert
    onInsertParagraph: () -> Unit,
    onInsertTable: () -> Unit,
    onInsertBudgetTable: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onMoveSelectedBlock: (Int) -> Unit,
    onDeleteSelectedBlock: () -> Unit,
    // Table (Excel)
    onAddRowBelow: () -> Unit,
    onAddRowAbove: () -> Unit,
    onDeleteRow: () -> Unit,
    onAddColumn: () -> Unit,
    onDeleteColumn: () -> Unit,
    onInsertAutoSumRow: () -> Unit,
    onToggleTableBorders: () -> Unit,
    onToggleTableHeaderShade: () -> Unit,
    onSetCellBgColor: (Int) -> Unit,
    // Layout
    onSetPageSize: (OfficePageSize) -> Unit,
    onToggleOrientation: () -> Unit,
    onSetMarginPreset: (OfficeMarginPreset) -> Unit,
    onToggleNumeralMode: () -> Unit,
    onOpenHeaderFooterDialog: () -> Unit,
    onTogglePageNumbers: () -> Unit,
    // Review
    onOpenWordCount: () -> Unit,
    onOpenFindReplace: () -> Unit,
    onTrimExtraSpaces: () -> Unit,
    // View
    onToggleReadingMode: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomReset: () -> Unit,
    onToggleRuler: () -> Unit,
    onToggleDarkCanvas: () -> Unit,
    // File
    onRenameDoc: () -> Unit,
    onDuplicateDoc: () -> Unit,
    onImportTemplate: () -> Unit,
    onSaveNow: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    Surface(
        color = MobiRibbonBg,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isExpanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    when (activeTab) {
                        OfficeRibbonTab.HOME -> HomeTwoRowContent(
                            doc = doc,
                            selectedTextBlock = selectedTextBlock,
                            selectedCellBold = selectedCellBold,
                            selectedCellItalic = selectedCellItalic,
                            selectedCellAlign = selectedCellAlign,
                            hasSelectedBlock = hasSelectedBlock,
                            hasSelectedCell = hasSelectedCell,
                            hasCopiedFormat = hasCopiedFormat,
                            onPaste = onPaste,
                            onCut = onCut,
                            onCopy = onCopy,
                            onCopyFormat = onCopyFormat,
                            onPasteFormat = onPasteFormat,
                            onSetFontFamily = onSetFontFamily,
                            onAdjustFontSize = onAdjustFontSize,
                            onCycleCase = onCycleCase,
                            onClearFormatting = onClearFormatting,
                            onToggleBold = onToggleBold,
                            onToggleItalic = onToggleItalic,
                            onToggleUnderline = onToggleUnderline,
                            onToggleStrike = onToggleStrike,
                            onToggleSubscript = onToggleSubscript,
                            onToggleSuperscript = onToggleSuperscript,
                            onSetTextColor = onSetTextColor,
                            onSetHighlightColor = onSetHighlightColor,
                            onSetAlign = onSetAlign,
                            onSetListType = onSetListType,
                            onAdjustIndent = onAdjustIndent,
                            onCycleLineSpacing = onCycleLineSpacing,
                            onCycleSpaceAfter = onCycleSpaceAfter
                        )

                        OfficeRibbonTab.INSERT -> InsertTwoRowContent(
                            hasSelectedBlock = hasSelectedBlock,
                            onInsertParagraph = onInsertParagraph,
                            onInsertTable = onInsertTable,
                            onInsertBudgetTable = onInsertBudgetTable,
                            onInsertPageBreak = onInsertPageBreak,
                            onOpenHeaderFooter = onOpenHeaderFooterDialog,
                            onMoveSelectedBlock = onMoveSelectedBlock,
                            onDeleteSelectedBlock = onDeleteSelectedBlock
                        )

                        OfficeRibbonTab.TABLE -> TableTwoRowContent(
                            hasSelectedTable = hasSelectedTable,
                            hasSelectedCell = hasSelectedCell,
                            selectedCellBgInt = selectedCellBgInt,
                            onAddRowBelow = onAddRowBelow,
                            onAddRowAbove = onAddRowAbove,
                            onDeleteRow = onDeleteRow,
                            onAddColumn = onAddColumn,
                            onDeleteColumn = onDeleteColumn,
                            onInsertAutoSumRow = onInsertAutoSumRow,
                            onToggleTableBorders = onToggleTableBorders,
                            onToggleTableHeaderShade = onToggleTableHeaderShade,
                            onSetCellBgColor = onSetCellBgColor
                        )

                        OfficeRibbonTab.LAYOUT -> LayoutTwoRowContent(
                            doc = doc,
                            onSetPageSize = onSetPageSize,
                            onToggleOrientation = onToggleOrientation,
                            onSetMarginPreset = onSetMarginPreset,
                            onToggleNumeralMode = onToggleNumeralMode,
                            onOpenHeaderFooterDialog = onOpenHeaderFooterDialog,
                            onTogglePageNumbers = onTogglePageNumbers
                        )

                        OfficeRibbonTab.REVIEW -> ReviewTwoRowContent(
                            onOpenWordCount = onOpenWordCount,
                            onOpenFindReplace = onOpenFindReplace,
                            onTrimExtraSpaces = onTrimExtraSpaces
                        )

                        OfficeRibbonTab.VIEW -> ViewTwoRowContent(
                            zoom = zoom,
                            showRuler = showRuler,
                            darkCanvas = darkCanvas,
                            onToggleReadingMode = onToggleReadingMode,
                            onZoomOut = onZoomOut,
                            onZoomIn = onZoomIn,
                            onZoomReset = onZoomReset,
                            onToggleRuler = onToggleRuler,
                            onToggleDarkCanvas = onToggleDarkCanvas
                        )

                        OfficeRibbonTab.FILE -> FileTwoRowContent(
                            onRenameDoc = onRenameDoc,
                            onDuplicateDoc = onDuplicateDoc,
                            onImportTemplate = onImportTemplate,
                            onSaveNow = onSaveNow,
                            onExportPdf = onExportPdf,
                            onSharePdf = onSharePdf
                        )
                    }
                }
            }

            // Bottom drag/collapse handle pill (exact MobiOffice detail!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clickable(onClick = onToggleExpanded)
                    .testTag("office_ribbon_toggle_btn")
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFB5B5B5))
                )
            }
            HorizontalDivider(color = MobiRibbonDivider, thickness = 0.8.dp)
        }
    }
}

@Composable
private fun HomeTwoRowContent(
    doc: OfficeDocument,
    selectedTextBlock: OfficeBlock.TextBlock?,
    selectedCellBold: Boolean,
    selectedCellItalic: Boolean,
    selectedCellAlign: OfficeAlign?,
    hasSelectedBlock: Boolean,
    hasSelectedCell: Boolean,
    hasCopiedFormat: Boolean,
    onPaste: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onCopyFormat: () -> Unit,
    onPasteFormat: () -> Unit,
    onSetFontFamily: (OfficeFontFamily) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onCycleCase: () -> Unit,
    onClearFormatting: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrike: () -> Unit,
    onToggleSubscript: () -> Unit,
    onToggleSuperscript: () -> Unit,
    onSetTextColor: (Int) -> Unit,
    onSetHighlightColor: (Int) -> Unit,
    onSetAlign: (OfficeAlign) -> Unit,
    onSetListType: (OfficeListType) -> Unit,
    onAdjustIndent: (Int) -> Unit,
    onCycleLineSpacing: () -> Unit,
    onCycleSpaceAfter: () -> Unit
) {
    val isBold = if (hasSelectedCell) selectedCellBold else selectedTextBlock?.bold == true
    val isItalic = if (hasSelectedCell) selectedCellItalic else selectedTextBlock?.italic == true
    val isUnderline = selectedTextBlock?.underline == true
    val isStrike = selectedTextBlock?.strikethrough == true
    val isSub = selectedTextBlock?.subscript == true
    val isSup = selectedTextBlock?.superscript == true
    val curAlign = (if (hasSelectedCell) selectedCellAlign else selectedTextBlock?.align) ?: OfficeAlign.LEFT
    val curList = selectedTextBlock?.listType ?: OfficeListType.NONE
    val enabledFmt = hasSelectedBlock || hasSelectedCell
    val textEnabled = selectedTextBlock != null

    var fontMenuOpen by remember { mutableStateOf(false) }
    var textColorMenuOpen by remember { mutableStateOf(false) }
    var highlightMenuOpen by remember { mutableStateOf(false) }

    // Group 1: Clipboard (Tall Paste + Cut/Copy + Copy/Paste Format!)
    MobiTallButton(
        icon = Icons.Rounded.ContentPaste,
        label = "পেস্ট",
        enabled = textEnabled,
        onClick = onPaste
    )
    Column {
        MobiCompactTextBtn(Icons.Rounded.ContentCut, "কাট", enabled = textEnabled, onClick = onCut)
        MobiCompactTextBtn(Icons.Rounded.ContentCopy, "কপি", enabled = textEnabled, onClick = onCopy)
    }
    Column {
        MobiCompactTextBtn(
            icon = Icons.Rounded.FormatPaint,
            label = "কপি ফরম্যাট",
            enabled = textEnabled,
            active = hasCopiedFormat,
            onClick = onCopyFormat
        )
        MobiCompactTextBtn(
            icon = Icons.Rounded.ContentPaste,
            label = "পেস্ট ফরম্যাট",
            enabled = textEnabled && hasCopiedFormat,
            onClick = onPasteFormat
        )
    }

    MobiGroupDivider()

    // Group 2: Font (Top: Font Name + Size | Bottom: B I U S X₂ X²)
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Box {
                Surface(
                    color = Color.White,
                    border = BorderStroke(0.8.dp, Color(0xFFBCBCBC)),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clickable(enabled = textEnabled) { fontMenuOpen = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = (selectedTextBlock?.fontFamily ?: OfficeFontFamily.DEFAULT).labelBn,
                            fontSize = 12.sp,
                            color = if (textEnabled) MobiRibbonIcon else MobiRibbonMuted
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "ফন্ট",
                            tint = MobiRibbonIcon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = fontMenuOpen,
                    onDismissRequest = { fontMenuOpen = false }
                ) {
                    OfficeFontFamily.entries.forEach { ff ->
                        DropdownMenuItem(
                            text = { Text("${ff.labelBn} (${ff.shortLabel})") },
                            onClick = {
                                fontMenuOpen = false
                                onSetFontFamily(ff)
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            // Font size stepper
            Surface(
                color = Color.White,
                border = BorderStroke(0.8.dp, Color(0xFFBCBCBC)),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MobiIconSquare(Icons.Rounded.Remove, "ছোট", enabled = textEnabled, sizeDp = 34) {
                        onAdjustFontSize(-1f)
                    }
                    val fontPt = (selectedTextBlock?.fontSizeSp ?: 13f).toInt()
                    Text(
                        text = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                            "${OfficeFormulaEngine.toBanglaDigits(fontPt.toString())} pt"
                        } else "$fontPt pt",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MobiRibbonIcon,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    MobiIconSquare(Icons.Rounded.Add, "বড়", enabled = textEnabled, sizeDp = 34) {
                        onAdjustFontSize(1f)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            MobiIconSquare(Icons.Rounded.FormatBold, "বোল্ড", active = isBold, enabled = enabledFmt, tag = "office_bold_btn", onClick = onToggleBold)
            MobiIconSquare(Icons.Rounded.FormatItalic, "ইটালিক", active = isItalic, enabled = enabledFmt, tag = "office_italic_btn", onClick = onToggleItalic)
            MobiIconSquare(Icons.Rounded.FormatUnderlined, "আন্ডারলাইন", active = isUnderline, enabled = textEnabled, tag = "office_underline_btn", onClick = onToggleUnderline)
            MobiIconSquare(Icons.Rounded.FormatStrikethrough, "স্ট্রাইকথ্রু", active = isStrike, enabled = textEnabled, tag = "office_strike_btn", onClick = onToggleStrike)
            MobiIconSquare(Icons.Rounded.Subscript, "সাবস্ক্রিপ্ট", active = isSub, enabled = textEnabled, onClick = onToggleSubscript)
            MobiIconSquare(Icons.Rounded.Superscript, "সুপারস্ক্রিপ্ট", active = isSup, enabled = textEnabled, onClick = onToggleSuperscript)
        }
    }

    MobiGroupDivider()

    // Group 3: Case, Clear, Highlight & Text Color (Screenshot 2 left side!)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = textEnabled, onClick = onCycleCase)
            ) {
                Text(
                    text = "Aa",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (textEnabled) MobiRibbonIcon else MobiRibbonMuted
                )
            }
            MobiIconSquare(Icons.Rounded.FormatClear, "ফরম্যাট মুছুন", enabled = textEnabled, sizeDp = 44, onClick = onClearFormatting)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Highlight color button ("ab" + yellow underline)
            Box {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = textEnabled) { highlightMenuOpen = true }
                ) {
                    Text(
                        text = "ab",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (textEnabled) MobiRibbonIcon else MobiRibbonMuted
                    )
                    val curHl = selectedTextBlock?.highlightColorInt ?: 0
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(4.dp)
                            .background(if (curHl != 0) Color(curHl) else Color(0xFFFEF08A))
                            .border(0.4.dp, Color(0xFF94A3B8))
                    )
                }
                DropdownMenu(
                    expanded = highlightMenuOpen,
                    onDismissRequest = { highlightMenuOpen = false }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        OfficePalette.HIGHLIGHT_COLORS.forEach { colInt ->
                            SwatchDot(
                                colorInt = colInt,
                                selected = selectedTextBlock?.highlightColorInt == colInt,
                                isClear = colInt == 0
                            ) {
                                highlightMenuOpen = false
                                onSetHighlightColor(colInt)
                            }
                        }
                    }
                }
            }
            // Text color button ("A" + color bar)
            Box {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = enabledFmt) { textColorMenuOpen = true }
                ) {
                    Text(
                        text = "A",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (enabledFmt) MobiRibbonIcon else MobiRibbonMuted
                    )
                    val curCol = selectedTextBlock?.textColorInt ?: 0xFF1A202C.toInt()
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(4.dp)
                            .background(Color(curCol))
                    )
                }
                DropdownMenu(
                    expanded = textColorMenuOpen,
                    onDismissRequest = { textColorMenuOpen = false }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        OfficePalette.TEXT_COLORS.forEach { colInt ->
                            SwatchDot(
                                colorInt = colInt,
                                selected = selectedTextBlock?.textColorInt == colInt
                            ) {
                                textColorMenuOpen = false
                                onSetTextColor(colInt)
                            }
                        }
                    }
                }
            }
        }
    }

    MobiGroupDivider()

    // Group 4: Paragraph (Top: Lists & Indent | Bottom: Alignments + Line Spacing + Space After)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MobiIconSquare(
                Icons.AutoMirrored.Rounded.FormatListBulleted,
                "বুলেট",
                active = curList == OfficeListType.BULLET,
                enabled = textEnabled,
                sizeDp = 44
            ) {
                onSetListType(if (curList == OfficeListType.BULLET) OfficeListType.NONE else OfficeListType.BULLET)
            }
            MobiIconSquare(
                Icons.Rounded.FormatListNumbered,
                "নাম্বার",
                active = curList == OfficeListType.NUMBERED,
                enabled = textEnabled,
                sizeDp = 44
            ) {
                onSetListType(if (curList == OfficeListType.NUMBERED) OfficeListType.NONE else OfficeListType.NUMBERED)
            }
            MobiIconSquare(Icons.AutoMirrored.Rounded.FormatIndentIncrease, "ইন্ডেন্ট+", enabled = textEnabled, sizeDp = 44) {
                onAdjustIndent(1)
            }
            MobiIconSquare(Icons.AutoMirrored.Rounded.FormatIndentDecrease, "ইন্ডেন্ট-", enabled = textEnabled, sizeDp = 44) {
                onAdjustIndent(-1)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            MobiIconSquare(Icons.AutoMirrored.Rounded.FormatAlignLeft, "বামে", active = curAlign == OfficeAlign.LEFT, enabled = enabledFmt, sizeDp = 44) {
                onSetAlign(OfficeAlign.LEFT)
            }
            MobiIconSquare(Icons.Rounded.FormatAlignCenter, "মাঝে", active = curAlign == OfficeAlign.CENTER, enabled = enabledFmt, sizeDp = 44) {
                onSetAlign(OfficeAlign.CENTER)
            }
            MobiIconSquare(Icons.AutoMirrored.Rounded.FormatAlignRight, "ডানে", active = curAlign == OfficeAlign.RIGHT, enabled = enabledFmt, sizeDp = 44) {
                onSetAlign(OfficeAlign.RIGHT)
            }
            MobiIconSquare(Icons.Rounded.FormatAlignJustify, "সমান", active = curAlign == OfficeAlign.JUSTIFY, enabled = textEnabled, sizeDp = 44) {
                onSetAlign(OfficeAlign.JUSTIFY)
            }
            MobiIconSquare(Icons.Rounded.FormatLineSpacing, "লাইন স্পেসিং", enabled = textEnabled, sizeDp = 44, onClick = onCycleLineSpacing)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = textEnabled, onClick = onCycleSpaceAfter)
            ) {
                Text(
                    text = "¶",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (textEnabled) MobiRibbonIcon else MobiRibbonMuted
                )
            }
        }
    }
}

@Composable
private fun InsertTwoRowContent(
    hasSelectedBlock: Boolean,
    onInsertParagraph: () -> Unit,
    onInsertTable: () -> Unit,
    onInsertBudgetTable: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onOpenHeaderFooter: () -> Unit,
    onMoveSelectedBlock: (Int) -> Unit,
    onDeleteSelectedBlock: () -> Unit
) {
    MobiTallButton(Icons.Rounded.Description, "প্যারাগ্রাফ", tag = "office_insert_paragraph_btn", onClick = onInsertParagraph)
    MobiTallButton(Icons.Rounded.TableChart, "টেবিল ৩×৪", accent = MobiAccentBlue, tag = "office_insert_table_btn", onClick = onInsertTable)
    MobiTallButton(Icons.Rounded.Functions, "হিসাব টেবিল", accent = MobiAccentBlue, tag = "office_insert_budget_btn", onClick = onInsertBudgetTable)
    MobiGroupDivider()
    Column {
        MobiCompactTextBtn(Icons.Rounded.HorizontalRule, "পেজ ব্রেক", tag = "office_insert_pagebreak_btn", onClick = onInsertPageBreak)
        MobiCompactTextBtn(Icons.Rounded.Edit, "হেডার/ফুটার", onClick = onOpenHeaderFooter)
    }
    MobiGroupDivider()
    Column {
        MobiCompactTextBtn(Icons.Rounded.ArrowUpward, "উপরে নিন", enabled = hasSelectedBlock) { onMoveSelectedBlock(-1) }
        MobiCompactTextBtn(Icons.Rounded.ArrowDownward, "নিচে নিন", enabled = hasSelectedBlock) { onMoveSelectedBlock(1) }
    }
    MobiTallButton(Icons.Rounded.DeleteOutline, "মুছুন", accent = Color(0xFFB91C1C), enabled = hasSelectedBlock, onClick = onDeleteSelectedBlock)
}

@Composable
private fun TableTwoRowContent(
    hasSelectedTable: Boolean,
    hasSelectedCell: Boolean,
    selectedCellBgInt: Int?,
    onAddRowBelow: () -> Unit,
    onAddRowAbove: () -> Unit,
    onDeleteRow: () -> Unit,
    onAddColumn: () -> Unit,
    onDeleteColumn: () -> Unit,
    onInsertAutoSumRow: () -> Unit,
    onToggleTableBorders: () -> Unit,
    onToggleTableHeaderShade: () -> Unit,
    onSetCellBgColor: (Int) -> Unit
) {
    MobiTallButton(Icons.Rounded.Functions, "অটো SUM", accent = MobiAccentBlue, enabled = hasSelectedTable, tag = "office_auto_sum_btn", onClick = onInsertAutoSumRow)
    MobiGroupDivider()
    Column {
        MobiCompactTextBtn(Icons.Rounded.ViewStream, "সারি+ নিচে", enabled = hasSelectedTable, tag = "office_add_row_btn", onClick = onAddRowBelow)
        MobiCompactTextBtn(Icons.Rounded.ArrowUpward, "সারি+ উপরে", enabled = hasSelectedTable, onClick = onAddRowAbove)
    }
    Column {
        MobiCompactTextBtn(Icons.Rounded.ViewColumn, "কলাম+", enabled = hasSelectedTable, tag = "office_add_col_btn", onClick = onAddColumn)
        MobiCompactTextBtn(Icons.Rounded.DeleteOutline, "সারি মুছুন", accent = Color(0xFFB91C1C), enabled = hasSelectedCell, onClick = onDeleteRow)
    }
    Column {
        MobiCompactTextBtn(Icons.Rounded.DeleteOutline, "কলাম মুছুন", accent = Color(0xFFB91C1C), enabled = hasSelectedCell, onClick = onDeleteColumn)
        MobiCompactTextBtn(Icons.Rounded.BorderAll, "বর্ডার", enabled = hasSelectedTable, onClick = onToggleTableBorders)
    }
    MobiTallButton(Icons.Rounded.GridOn, "হেডার শেড", enabled = hasSelectedTable, onClick = onToggleTableHeaderShade)
    if (hasSelectedCell) {
        MobiGroupDivider()
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text("সেল রং", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MobiRibbonMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                OfficePalette.CELL_BG_COLORS.forEach { colInt ->
                    SwatchDot(
                        colorInt = colInt,
                        selected = selectedCellBgInt == colInt,
                        isClear = colInt == 0
                    ) { onSetCellBgColor(colInt) }
                }
            }
        }
    }
}

@Composable
private fun LayoutTwoRowContent(
    doc: OfficeDocument,
    onSetPageSize: (OfficePageSize) -> Unit,
    onToggleOrientation: () -> Unit,
    onSetMarginPreset: (OfficeMarginPreset) -> Unit,
    onToggleNumeralMode: () -> Unit,
    onOpenHeaderFooterDialog: () -> Unit,
    onTogglePageNumbers: () -> Unit
) {
    Column {
        MobiCompactTextBtn(
            label = "A4 পেজ",
            active = doc.pageSize == OfficePageSize.A4,
            onClick = { onSetPageSize(OfficePageSize.A4) }
        )
        MobiCompactTextBtn(
            label = "লিগ্যাল পেজ",
            active = doc.pageSize == OfficePageSize.LEGAL,
            onClick = { onSetPageSize(OfficePageSize.LEGAL) }
        )
    }
    MobiTallButton(
        icon = Icons.Rounded.Description,
        label = doc.orientation.labelBn,
        onClick = onToggleOrientation
    )
    MobiGroupDivider()
    Column {
        Row {
            OfficeMarginPreset.entries.forEach { mp ->
                MobiCompactTextBtn(
                    label = mp.labelBn,
                    active = kotlin.math.abs(doc.marginMm - mp.marginMm) <= 3,
                    onClick = { onSetMarginPreset(mp) }
                )
            }
        }
        Row {
            MobiCompactTextBtn(
                label = doc.numeralMode.labelBn,
                active = doc.numeralMode == OfficeNumeralMode.BENGALI,
                onClick = onToggleNumeralMode
            )
            MobiCompactTextBtn(
                label = if (doc.showPageNumbers) "পৃষ্ঠা নং: চালু" else "পৃষ্ঠা নং: বন্ধ",
                active = doc.showPageNumbers,
                onClick = onTogglePageNumbers
            )
        }
    }
    MobiGroupDivider()
    MobiTallButton(Icons.Rounded.Edit, "হেডার/ফুটার", onClick = onOpenHeaderFooterDialog)
}

@Composable
private fun ReviewTwoRowContent(
    onOpenWordCount: () -> Unit,
    onOpenFindReplace: () -> Unit,
    onTrimExtraSpaces: () -> Unit
) {
    MobiTallButton(Icons.Rounded.TextFields, "শব্দ গণনা", tag = "office_word_count_btn", onClick = onOpenWordCount)
    MobiTallButton(Icons.Rounded.FindReplace, "খুঁজুন ও বদলান", accent = MobiAccentBlue, tag = "office_find_replace_btn", onClick = onOpenFindReplace)
    MobiTallButton(Icons.Rounded.CleaningServices, "ফাঁকা স্পেস পরিষ্কার", onClick = onTrimExtraSpaces)
}

@Composable
private fun ViewTwoRowContent(
    zoom: Float,
    showRuler: Boolean,
    darkCanvas: Boolean,
    onToggleReadingMode: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomReset: () -> Unit,
    onToggleRuler: () -> Unit,
    onToggleDarkCanvas: () -> Unit
) {
    MobiTallButton(Icons.AutoMirrored.Rounded.MenuBook, "পড়ার মোড", onClick = onToggleReadingMode)
    MobiGroupDivider()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MobiCompactTextBtn(Icons.Rounded.ZoomOut, "জুম-", onClick = onZoomOut)
            MobiCompactTextBtn(label = "${(zoom * 100).toInt()}%", active = kotlin.math.abs(zoom - 1f) < 0.02f, onClick = onZoomReset)
            MobiCompactTextBtn(Icons.Rounded.ZoomIn, "জুম+", onClick = onZoomIn)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            MobiCompactTextBtn(Icons.Rounded.Straighten, if (showRuler) "রুলার: চালু" else "রুলার: বন্ধ", active = showRuler, onClick = onToggleRuler)
            MobiCompactTextBtn(
                icon = if (darkCanvas) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                label = if (darkCanvas) "ডার্ক ব্যাকড্রপ" else "লাইট ব্যাকড্রপ",
                active = darkCanvas,
                onClick = onToggleDarkCanvas
            )
        }
    }
}

@Composable
private fun FileTwoRowContent(
    onRenameDoc: () -> Unit,
    onDuplicateDoc: () -> Unit,
    onImportTemplate: () -> Unit,
    onSaveNow: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    MobiTallButton(Icons.Rounded.FileDownload, "টেমপ্লেট আনুন", accent = MobiAccentBlue, tag = "office_import_template_btn", onClick = onImportTemplate)
    MobiTallButton(Icons.Rounded.PictureAsPdf, "PDF তৈরি", accent = Color(0xFFB91C1C), tag = "office_export_pdf_btn", onClick = onExportPdf)
    MobiTallButton(Icons.Rounded.Share, "শেয়ার", tag = "office_share_pdf_btn", onClick = onSharePdf)
    MobiGroupDivider()
    Column {
        MobiCompactTextBtn(Icons.Rounded.Edit, "নাম বদল", onClick = onRenameDoc)
        MobiCompactTextBtn(Icons.Rounded.ContentCopy, "ডুপ্লিকেট", onClick = onDuplicateDoc)
    }
    MobiTallButton(Icons.Rounded.Save, "সংরক্ষণ", onClick = onSaveNow)
}

/**
 * MobiOffice Sheets-style contextual Formula Bar right underneath the light-gray ribbon.
 */
@Composable
fun OfficeFormulaBar(
    coordLabel: String,
    rawContent: String,
    evaluatedPreview: String,
    isFormula: Boolean,
    onValueChange: (String) -> Unit,
    onInsertFormulaTemplate: (String) -> Unit,
    onDismissSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFF7F7F7),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Surface(
                    color = MobiAccentBlueSoft,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MobiAccentBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = coordLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MobiAccentBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isFormula) MobiAccentBlue else Color(0xFFD9D9D9))
                ) {
                    Text(
                        text = "fx",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isFormula) Color.White else MobiRibbonIcon
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .border(
                            1.dp,
                            if (isFormula) MobiAccentBlue else Color(0xFFBDBDBD),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    if (rawContent.isEmpty()) {
                        Text(
                            text = "লেখা বা ফর্মুলা (=SUM(...)) লিখুন",
                            fontSize = 12.sp,
                            color = MobiRibbonMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = rawContent,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = if (isFormula) MobiAccentBlue else Color(0xFF1A1A1A),
                            fontSize = 13.sp,
                            fontWeight = if (isFormula) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(MobiAccentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("office_formula_input")
                    )
                }
                if (isFormula && evaluatedPreview.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = "= $evaluatedPreview",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF166534),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismissSelection,
                    modifier = Modifier.testTag("office_formula_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "বন্ধ",
                        tint = MobiRibbonMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 8.dp, end = 8.dp, bottom = 5.dp)
            ) {
                listOf("SUM", "AVERAGE", "COUNT", "MIN", "MAX", "IF").forEach { fn ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, MobiAccentBlue.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onInsertFormulaTemplate(fn) }
                            .testTag("office_fn_${fn.lowercase()}_chip")
                    ) {
                        Text(
                            text = "=$fn",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MobiAccentBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MobiRibbonDivider, thickness = 0.8.dp)
        }
    }
}

// ---- Reusable MobiOffice Ribbon Primitives ----

@Composable
private fun MobiGroupDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(74.dp)
            .background(MobiRibbonDivider)
    )
}

@Composable
private fun MobiTallButton(
    icon: ImageVector,
    label: String,
    accent: Color = MobiRibbonIcon,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .heightIn(min = 82.dp)
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) accent else MobiRibbonMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) MobiRibbonIcon else MobiRibbonMuted.copy(alpha = 0.5f),
            maxLines = 1
        )
    }
}

@Composable
private fun MobiCompactTextBtn(
    icon: ImageVector? = null,
    label: String,
    accent: Color = MobiRibbonIcon,
    active: Boolean = false,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) MobiRibbonActiveBg else Color.Transparent)
            .border(
                width = if (active) 0.8.dp else 0.dp,
                color = if (active) MobiRibbonActiveBorder else Color.Transparent,
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) (if (active) MobiAccentBlue else accent) else MobiRibbonMuted.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (enabled) (if (active) MobiAccentBlue else MobiRibbonIcon) else MobiRibbonMuted.copy(alpha = 0.45f),
            maxLines = 1
        )
    }
}

@Composable
private fun MobiIconSquare(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean = false,
    enabled: Boolean = true,
    sizeDp: Int = 44,
    tag: String? = null,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (active && enabled) MobiRibbonActiveBg else Color.Transparent)
            .border(
                width = if (active && enabled) 1.dp else 0.dp,
                color = if (active && enabled) MobiRibbonActiveBorder else Color.Transparent,
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = when {
                !enabled -> MobiRibbonMuted.copy(alpha = 0.4f)
                active -> MobiAccentBlue
                else -> MobiRibbonIcon
            },
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SwatchDot(
    colorInt: Int,
    selected: Boolean,
    isClear: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (isClear) Color.White else Color(colorInt))
                .border(
                    width = if (selected) 2.dp else 0.8.dp,
                    color = if (selected) MobiAccentBlue else Color(0xFF94A3B8),
                    shape = CircleShape
                )
        ) {
            if (isClear) {
                Icon(
                    imageVector = Icons.Rounded.FormatColorReset,
                    contentDescription = "রং মুছুন",
                    tint = MobiRibbonMuted,
                    modifier = Modifier.size(14.dp)
                )
            } else if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "নির্বাচিত",
                    tint = if (isLightColor(colorInt)) Color.Black else Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

private fun isLightColor(argb: Int): Boolean {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return (0.299 * r + 0.587 * g + 0.114 * b) > 165.0
}
