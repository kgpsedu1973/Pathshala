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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorReset
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeListType
import com.kgps.result.office.OfficeMarginPreset
import com.kgps.result.office.OfficeNumeralMode
import com.kgps.result.office.OfficeOrientation
import com.kgps.result.office.OfficePageSize
import com.kgps.result.office.OfficePalette
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

enum class OfficeRibbonTab(val labelBn: String) {
    HOME("হোম"),
    INSERT("ইনসার্ট"),
    TABLE("টেবিল"),
    LAYOUT("লেআউট"),
    FILE("ফাইল")
}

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
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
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
                    color = IndigoSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = coordLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IndigoOffice,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isFormula) IndigoOffice else MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = "fx",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isFormula) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .border(
                            1.dp,
                            if (isFormula) IndigoOffice.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    if (rawContent.isEmpty()) {
                        Text(
                            text = "লেখা বা ফর্মুলা (=SUM(...)) লিখুন",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = rawContent,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = if (isFormula) IndigoOffice else MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = if (isFormula) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(IndigoOffice),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("office_formula_input")
                    )
                }
                if (isFormula && evaluatedPreview.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "= $evaluatedPreview",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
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
                        contentDescription = "সেল নির্বাচন বন্ধ",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Quick Excel formula chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 8.dp, end = 8.dp, bottom = 6.dp)
            ) {
                val quickFormulas = listOf("SUM", "AVERAGE", "COUNT", "MIN", "MAX", "IF")
                quickFormulas.forEach { fn ->
                    Surface(
                        color = IndigoSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, IndigoOffice.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onInsertFormulaTemplate(fn) }
                            .testTag("office_fn_${fn.lowercase()}_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "=$fn",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IndigoOffice,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun OfficeRibbonBar(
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
    onSelectTab: (OfficeRibbonTab) -> Unit,
    onToggleExpanded: () -> Unit,
    // Home actions
    onAdjustFontSize: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrike: () -> Unit,
    onSetAlign: (OfficeAlign) -> Unit,
    onSetListType: (OfficeListType) -> Unit,
    onCycleLineSpacing: () -> Unit,
    onSetTextColor: (Int) -> Unit,
    onSetHighlightColor: (Int) -> Unit,
    // Insert actions
    onInsertParagraph: () -> Unit,
    onInsertTable: () -> Unit,
    onInsertBudgetTable: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onMoveSelectedBlock: (Int) -> Unit,
    onDeleteSelectedBlock: () -> Unit,
    // Table actions
    onAddRowBelow: () -> Unit,
    onAddRowAbove: () -> Unit,
    onDeleteRow: () -> Unit,
    onAddColumn: () -> Unit,
    onDeleteColumn: () -> Unit,
    onInsertAutoSumRow: () -> Unit,
    onToggleTableBorders: () -> Unit,
    onToggleTableHeaderShade: () -> Unit,
    onSetCellBgColor: (Int) -> Unit,
    // Layout actions
    onSetPageSize: (OfficePageSize) -> Unit,
    onToggleOrientation: () -> Unit,
    onSetMarginPreset: (OfficeMarginPreset) -> Unit,
    onToggleNumeralMode: () -> Unit,
    onOpenHeaderFooterDialog: () -> Unit,
    onTogglePageNumbers: () -> Unit,
    // File actions
    onRenameDoc: () -> Unit,
    onDuplicateDoc: () -> Unit,
    onImportTemplate: () -> Unit,
    onSaveNow: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top ribbon tab strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    OfficeRibbonTab.entries.forEach { tab ->
                        val selected = tab == activeTab && isExpanded
                        val accent = if (tab == OfficeRibbonTab.TABLE) IndigoOffice else TealPrimary
                        val soft = if (tab == OfficeRibbonTab.TABLE) IndigoSoft else TealSoft
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) soft else Color.Transparent)
                                .clickable {
                                    if (tab == activeTab && isExpanded) {
                                        onToggleExpanded()
                                    } else {
                                        onSelectTab(tab)
                                        if (!isExpanded) onToggleExpanded()
                                    }
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("office_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.labelBn,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("office_ribbon_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = if (isExpanded) "টুলবার লুকান" else "টুলবার দেখান",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isExpanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    when (activeTab) {
                        OfficeRibbonTab.HOME -> {
                            val fontPt = selectedTextBlock?.fontSizeSp ?: 13f
                            val isBold = if (hasSelectedCell) selectedCellBold else selectedTextBlock?.bold == true
                            val isItalic = if (hasSelectedCell) selectedCellItalic else selectedTextBlock?.italic == true
                            val isUnderline = selectedTextBlock?.underline == true
                            val isStrike = selectedTextBlock?.strikethrough == true
                            val curAlign = (if (hasSelectedCell) selectedCellAlign else selectedTextBlock?.align) ?: OfficeAlign.LEFT
                            val curList = selectedTextBlock?.listType ?: OfficeListType.NONE
                            val enabledFmt = hasSelectedBlock || hasSelectedCell

                            // Font size stepper
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RibbonMiniIconBtn(
                                        icon = Icons.Rounded.Remove,
                                        contentDesc = "ফন্ট ছোট করুন",
                                        enabled = selectedTextBlock != null,
                                        onClick = { onAdjustFontSize(-1f) }
                                    )
                                    Text(
                                        text = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                                            OfficeFormulaEngine.toBanglaDigits(fontPt.toInt().toString())
                                        } else fontPt.toInt().toString(),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    RibbonMiniIconBtn(
                                        icon = Icons.Rounded.Add,
                                        contentDesc = "ফন্ট বড় করুন",
                                        enabled = selectedTextBlock != null,
                                        onClick = { onAdjustFontSize(1f) }
                                    )
                                }
                            }

                            RibbonDivider()
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatBold,
                                contentDesc = "বোল্ড",
                                active = isBold,
                                enabled = enabledFmt,
                                tag = "office_bold_btn",
                                onClick = onToggleBold
                            )
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatItalic,
                                contentDesc = "ইটালিক",
                                active = isItalic,
                                enabled = enabledFmt,
                                tag = "office_italic_btn",
                                onClick = onToggleItalic
                            )
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatUnderlined,
                                contentDesc = "আন্ডারলাইন",
                                active = isUnderline,
                                enabled = selectedTextBlock != null,
                                tag = "office_underline_btn",
                                onClick = onToggleUnderline
                            )
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatStrikethrough,
                                contentDesc = "স্ট্রাইকথ্রু",
                                active = isStrike,
                                enabled = selectedTextBlock != null,
                                tag = "office_strike_btn",
                                onClick = onToggleStrike
                            )

                            RibbonDivider()
                            RibbonToggleBtn(
                                icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                                contentDesc = "বামে সাজান",
                                active = curAlign == OfficeAlign.LEFT,
                                enabled = enabledFmt,
                                onClick = { onSetAlign(OfficeAlign.LEFT) }
                            )
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatAlignCenter,
                                contentDesc = "মাঝে সাজান",
                                active = curAlign == OfficeAlign.CENTER,
                                enabled = enabledFmt,
                                onClick = { onSetAlign(OfficeAlign.CENTER) }
                            )
                            RibbonToggleBtn(
                                icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
                                contentDesc = "ডানে সাজান",
                                active = curAlign == OfficeAlign.RIGHT,
                                enabled = enabledFmt,
                                onClick = { onSetAlign(OfficeAlign.RIGHT) }
                            )
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatAlignJustify,
                                contentDesc = "সমান করুন",
                                active = curAlign == OfficeAlign.JUSTIFY,
                                enabled = selectedTextBlock != null,
                                onClick = { onSetAlign(OfficeAlign.JUSTIFY) }
                            )

                            RibbonDivider()
                            RibbonToggleBtn(
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDesc = "বুলেট লিস্ট",
                                active = curList == OfficeListType.BULLET,
                                enabled = selectedTextBlock != null,
                                onClick = {
                                    onSetListType(if (curList == OfficeListType.BULLET) OfficeListType.NONE else OfficeListType.BULLET)
                                }
                            )
                            RibbonToggleBtn(
                                icon = Icons.Rounded.FormatListNumbered,
                                contentDesc = "নাম্বার লিস্ট",
                                active = curList == OfficeListType.NUMBERED,
                                enabled = selectedTextBlock != null,
                                onClick = {
                                    onSetListType(if (curList == OfficeListType.NUMBERED) OfficeListType.NONE else OfficeListType.NUMBERED)
                                }
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.FormatLineSpacing,
                                label = "ফাঁকা ${String.format(java.util.Locale.US, "%.1f", selectedTextBlock?.lineSpacing ?: 1.3f)}",
                                enabled = selectedTextBlock != null,
                                onClick = onCycleLineSpacing
                            )

                            RibbonDivider()
                            Text(
                                text = "রং",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OfficePalette.TEXT_COLORS.forEach { colInt ->
                                ColorSwatchCircle(
                                    colorInt = colInt,
                                    selected = (selectedTextBlock?.textColorInt == colInt),
                                    onClick = { onSetTextColor(colInt) }
                                )
                            }

                            RibbonDivider()
                            Text(
                                text = "হাইলাইট",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OfficePalette.HIGHLIGHT_COLORS.forEach { colInt ->
                                ColorSwatchCircle(
                                    colorInt = colInt,
                                    selected = (selectedTextBlock?.highlightColorInt == colInt),
                                    isClear = colInt == 0,
                                    onClick = { onSetHighlightColor(colInt) }
                                )
                            }
                        }

                        OfficeRibbonTab.INSERT -> {
                            RibbonActionChip(
                                icon = Icons.Rounded.Description,
                                label = "প্যারাগ্রাফ",
                                accent = TealPrimary,
                                tag = "office_insert_paragraph_btn",
                                onClick = onInsertParagraph
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.TableChart,
                                label = "টেবিল (৩×৪)",
                                accent = IndigoOffice,
                                tag = "office_insert_table_btn",
                                onClick = onInsertTable
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.Functions,
                                label = "হিসাব টেবিল",
                                accent = IndigoOffice,
                                tag = "office_insert_budget_btn",
                                onClick = onInsertBudgetTable
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.HorizontalRule,
                                label = "পেজ ব্রেক",
                                tag = "office_insert_pagebreak_btn",
                                onClick = onInsertPageBreak
                            )
                            RibbonDivider()
                            RibbonActionChip(
                                icon = Icons.Rounded.ArrowUpward,
                                label = "উপরে",
                                enabled = hasSelectedBlock,
                                onClick = { onMoveSelectedBlock(-1) }
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.ArrowDownward,
                                label = "নিচে",
                                enabled = hasSelectedBlock,
                                onClick = { onMoveSelectedBlock(1) }
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "মুছুন",
                                accent = MaterialTheme.colorScheme.error,
                                enabled = hasSelectedBlock,
                                onClick = onDeleteSelectedBlock
                            )
                        }

                        OfficeRibbonTab.TABLE -> {
                            RibbonActionChip(
                                icon = Icons.Rounded.ViewStream,
                                label = "সারি+ নিচে",
                                accent = IndigoOffice,
                                enabled = hasSelectedTable,
                                tag = "office_add_row_btn",
                                onClick = onAddRowBelow
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.ArrowUpward,
                                label = "সারি+ উপরে",
                                enabled = hasSelectedTable,
                                onClick = onAddRowAbove
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "সারি মুছুন",
                                accent = MaterialTheme.colorScheme.error,
                                enabled = hasSelectedCell,
                                onClick = onDeleteRow
                            )
                            RibbonDivider()
                            RibbonActionChip(
                                icon = Icons.Rounded.ViewColumn,
                                label = "কলাম+",
                                accent = IndigoOffice,
                                enabled = hasSelectedTable,
                                tag = "office_add_col_btn",
                                onClick = onAddColumn
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "কলাম মুছুন",
                                accent = MaterialTheme.colorScheme.error,
                                enabled = hasSelectedCell,
                                onClick = onDeleteColumn
                            )
                            RibbonDivider()
                            RibbonActionChip(
                                icon = Icons.Rounded.Functions,
                                label = "অটো SUM",
                                accent = TealDark,
                                enabled = hasSelectedTable,
                                tag = "office_auto_sum_btn",
                                onClick = onInsertAutoSumRow
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.BorderAll,
                                label = "বর্ডার",
                                enabled = hasSelectedTable,
                                onClick = onToggleTableBorders
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.GridOn,
                                label = "হেডার শেড",
                                enabled = hasSelectedTable,
                                onClick = onToggleTableHeaderShade
                            )
                            if (hasSelectedCell) {
                                RibbonDivider()
                                Text(
                                    text = "সেল রং",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OfficePalette.CELL_BG_COLORS.forEach { colInt ->
                                    ColorSwatchCircle(
                                        colorInt = colInt,
                                        selected = selectedCellBgInt == colInt,
                                        isClear = colInt == 0,
                                        onClick = { onSetCellBgColor(colInt) }
                                    )
                                }
                            }
                        }

                        OfficeRibbonTab.LAYOUT -> {
                            OfficePageSize.entries.forEach { ps ->
                                RibbonActionChip(
                                    label = ps.labelBn,
                                    active = doc.pageSize == ps,
                                    onClick = { onSetPageSize(ps) }
                                )
                            }
                            RibbonDivider()
                            RibbonActionChip(
                                label = doc.orientation.labelBn,
                                active = doc.orientation == OfficeOrientation.LANDSCAPE,
                                onClick = onToggleOrientation
                            )
                            RibbonDivider()
                            OfficeMarginPreset.entries.forEach { mp ->
                                RibbonActionChip(
                                    label = mp.labelBn,
                                    active = kotlin.math.abs(doc.marginMm - mp.marginMm) <= 3,
                                    onClick = { onSetMarginPreset(mp) }
                                )
                            }
                            RibbonDivider()
                            RibbonActionChip(
                                label = doc.numeralMode.labelBn,
                                active = doc.numeralMode == OfficeNumeralMode.BENGALI,
                                onClick = onToggleNumeralMode
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.Edit,
                                label = "হেডার/ফুটার",
                                onClick = onOpenHeaderFooterDialog
                            )
                            RibbonActionChip(
                                label = if (doc.showPageNumbers) "পৃষ্ঠা নং: চালু" else "পৃষ্ঠা নং: বন্ধ",
                                active = doc.showPageNumbers,
                                onClick = onTogglePageNumbers
                            )
                        }

                        OfficeRibbonTab.FILE -> {
                            RibbonActionChip(
                                icon = Icons.Rounded.Edit,
                                label = "নাম বদল",
                                onClick = onRenameDoc
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.ContentCopy,
                                label = "ডুপ্লিকেট",
                                onClick = onDuplicateDoc
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.FileDownload,
                                label = "টেমপ্লেট আনুন",
                                accent = IndigoOffice,
                                tag = "office_import_template_btn",
                                onClick = onImportTemplate
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.Save,
                                label = "সংরক্ষণ",
                                accent = TealDark,
                                onClick = onSaveNow
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.PictureAsPdf,
                                label = "PDF তৈরি",
                                accent = MaterialTheme.colorScheme.error,
                                tag = "office_export_pdf_btn",
                                onClick = onExportPdf
                            )
                            RibbonActionChip(
                                icon = Icons.Rounded.Share,
                                label = "শেয়ার",
                                accent = TealPrimary,
                                tag = "office_share_pdf_btn",
                                onClick = onSharePdf
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RibbonDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    )
}

@Composable
private fun RibbonMiniIconBtn(
    icon: ImageVector,
    contentDesc: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun RibbonToggleBtn(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> Color.Transparent
        active -> TealSoft
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        active -> TealDark
        else -> MaterialTheme.colorScheme.onSurface
    }
    val baseMod = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(bg)
        .border(
            width = if (active && enabled) 1.dp else 0.dp,
            color = if (active && enabled) TealPrimary.copy(alpha = 0.6f) else Color.Transparent,
            shape = RoundedCornerShape(10.dp)
        )
        .clickable(enabled = enabled, onClick = onClick)
    Box(
        contentAlignment = Alignment.Center,
        modifier = if (tag != null) baseMod.testTag(tag) else baseMod
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RibbonActionChip(
    label: String,
    icon: ImageVector? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    accent: Color = TealPrimary,
    tag: String? = null,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        active -> accent.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        active -> accent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (active && enabled) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null
    Surface(
        color = bg,
        border = border,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else fg,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    colorInt: Int,
    selected: Boolean,
    isClear: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isClear) MaterialTheme.colorScheme.surface else Color(colorInt))
                .border(
                    width = if (selected) 2.2.dp else 1.dp,
                    color = if (selected) TealDark else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    shape = CircleShape
                )
        ) {
            if (isClear) {
                Icon(
                    imageVector = Icons.Rounded.FormatColorReset,
                    contentDescription = "রং মুছুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            } else if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "নির্বাচিত রং",
                    tint = if (isLightColor(colorInt)) Color.Black else Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

private fun isLightColor(argb: Int): Boolean {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val luminance = (0.299 * r + 0.587 * g + 0.114 * b)
    return luminance > 165.0
}
