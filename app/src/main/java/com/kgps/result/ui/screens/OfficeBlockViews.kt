package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.office.OfficeAlign
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeBorderStyle
import com.kgps.result.office.OfficeCell
import com.kgps.result.office.OfficeDocStore
import com.kgps.result.office.OfficeFontHelper
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeNumeralMode
import com.kgps.result.office.SelectedTableCell
import com.kgps.result.office.buildOfficeAnnotatedString
import com.kgps.result.ui.theme.TealPrimary

/**
 * Editable rich-text paragraph supporting per-word inline [OfficeBlock.TextBlock.spans],
 * Bengali-safe UTF-16 selection reporting, paragraph borders/shading, and multilevel bullets.
 */
@Composable
internal fun OfficeRichTextBlockView(
    block: OfficeBlock.TextBlock,
    prefix: String,
    isSelected: Boolean,
    hasSelectedCell: Boolean,
    zoom: Float,
    readingMode: Boolean,
    onSelectBlock: () -> Unit,
    onSelectionChange: (TextRange) -> Unit,
    onTextChange: (String, TextRange) -> Unit
) {
    val textAlign = when (block.align) {
        OfficeAlign.LEFT -> TextAlign.Start
        OfficeAlign.CENTER -> TextAlign.Center
        OfficeAlign.RIGHT -> TextAlign.End
        OfficeAlign.JUSTIFY -> TextAlign.Justify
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
    val effectiveSizeSp = (if (block.superscript || block.subscript) block.fontSizeSp * 0.72f else block.fontSizeSp) * zoom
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
    val annotated = remember(block.text, block.spans, block.underline, block.strikethrough, zoom) {
        buildOfficeAnnotatedString(block, zoom)
    }

    var fieldValue by remember(block.id) {
        mutableStateOf(TextFieldValue(annotatedString = annotated, selection = TextRange(annotated.length)))
    }
    // Sync external updates (Undo/Redo, Find&Replace, inline span style toggle, presets)
    LaunchedEffect(annotated) {
        val cur = fieldValue
        val clampedStart = cur.selection.start.coerceIn(0, annotated.length)
        val clampedEnd = cur.selection.end.coerceIn(0, annotated.length)
        if (cur.annotatedString != annotated) {
            fieldValue = cur.copy(
                annotatedString = annotated,
                selection = TextRange(clampedStart, clampedEnd),
                composition = if (cur.text == annotated.text) cur.composition else null
            )
        }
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
                    isSelected && !hasSelectedCell -> 0.9.dp
                    else -> 0.dp
                },
                color = when {
                    block.paraBorder != OfficeBorderStyle.NONE && block.paraBorder != OfficeBorderStyle.LEFT_ACCENT -> Color(0xFF475569)
                    isSelected && !hasSelectedCell -> MobiAccentBlue.copy(alpha = 0.45f)
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(enabled = !readingMode, onClick = onSelectBlock)
            .padding(
                horizontal = if (block.paraBorder != OfficeBorderStyle.NONE || block.paraShadingColorInt != 0) (8f * zoom).dp else (3f * zoom).dp,
                vertical = (3f * zoom).dp
            )
    ) {
        if (block.paraBorder == OfficeBorderStyle.LEFT_ACCENT) {
            Box(modifier = Modifier.width(3.dp).height((24f * zoom).dp).background(TealPrimary))
            Spacer(Modifier.width(6.dp))
        }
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
                    "এখানে লিখুন...",
                    fontSize = effectiveSizeSp.sp,
                    fontFamily = composeFamily,
                    color = Color(0xFF94A3B8),
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (readingMode) {
                Text(
                    text = if (block.text.isEmpty()) androidx.compose.ui.text.AnnotatedString(" ") else annotated,
                    style = textStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { next ->
                        val textChanged = next.text != fieldValue.text
                        fieldValue = if (textChanged) next else next.copy(annotatedString = annotated)
                        onSelectionChange(next.selection)
                        if (textChanged) {
                            onTextChange(next.text, next.selection)
                        }
                    },
                    textStyle = textStyle,
                    cursorBrush = SolidColor(MobiAccentBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { fs ->
                            if (fs.isFocused) {
                                onSelectBlock()
                                onSelectionChange(fieldValue.selection)
                            }
                        }
                )
            }
        }
    }
}

@Composable
internal fun OfficeImageBlockView(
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
internal fun OfficeEditableTableBlock(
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
