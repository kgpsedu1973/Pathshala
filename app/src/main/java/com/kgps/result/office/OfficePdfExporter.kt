package com.kgps.result.office

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Generates crisp multi-page PDF documents from Unified Office Studio docs with:
 * - Real bundled Bangla & English fonts (`OfficeFontHelper`)
 * - Images & Head Teacher signatures (`ImageBlock`)
 * - Diagonal watermark, page color & single/double page borders
 * - Paragraph borders, shading, indent, subscript/superscript, highlight
 * - 1, 2 or 3 column layout for paragraphs + formula-evaluated tables
 */
object OfficePdfExporter {

    fun exportToPdfFile(context: Context, doc: OfficeDocument): File {
        val pdf = PdfDocument()
        val pageW = doc.pageWidthPt
        val pageH = doc.pageHeightPt
        val marginPt = (doc.marginMm * 72f / 25.4f).coerceIn(22f, 82f)
        val contentW = (pageW - marginPt * 2f).coerceAtLeast(120f)
        val headerReserved = if (doc.headerText.isNotBlank()) 22f else 0f
        val footerReserved = if (doc.footerText.isNotBlank() || doc.showPageNumbers) 22f else 0f
        val usableTop = marginPt + headerReserved
        val usableBottom = pageH - marginPt - footerReserved
        val colsCount = doc.columnsCount.coerceIn(1, 3)
        val colGapPt = 14f
        val colWidth = if (colsCount == 1) contentW else (contentW - colGapPt * (colsCount - 1)) / colsCount

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        fun drawPageDecorations(c: android.graphics.Canvas, currentPage: Int) {
            // Page background color
            if (doc.pageColorInt != 0xFFFFFFFF.toInt() && doc.pageColorInt != 0) {
                val bg = Paint().apply { color = doc.pageColorInt }
                c.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), bg)
            }

            // Page border (single / double / left accent)
            if (doc.pageBorderStyle != OfficeBorderStyle.NONE) {
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(51, 65, 85)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                }
                val pad = (marginPt * 0.55f).coerceAtLeast(12f)
                when (doc.pageBorderStyle) {
                    OfficeBorderStyle.BOX -> c.drawRect(pad, pad, pageW - pad, pageH - pad, bp)
                    OfficeBorderStyle.DOUBLE -> {
                        c.drawRect(pad, pad, pageW - pad, pageH - pad, bp)
                        bp.strokeWidth = 0.6f
                        c.drawRect(pad + 3.5f, pad + 3.5f, pageW - pad - 3.5f, pageH - pad - 3.5f, bp)
                    }
                    OfficeBorderStyle.LEFT_ACCENT -> {
                        val bar = Paint().apply { color = Color.rgb(15, 118, 110) }
                        c.drawRect(pad, pad, pad + 5f, pageH - pad, bar)
                    }
                    OfficeBorderStyle.NONE -> Unit
                }
            }

            // Diagonal Watermark
            if (doc.watermarkText.isNotBlank()) {
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(26, 30, 41, 59)
                    textSize = (pageW * 0.085f).coerceIn(32f, 64f)
                    textAlign = Paint.Align.CENTER
                    typeface = OfficeFontHelper.getTypeface(context, "noto_serif", bold = true)
                }
                c.save()
                c.rotate(-35f, pageW / 2f, pageH / 2f)
                c.drawText(doc.watermarkText, pageW / 2f, pageH / 2f + wmPaint.textSize * 0.3f, wmPaint)
                c.restore()
            }

            // Header & Footer
            val hfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.5f
                typeface = OfficeFontHelper.getTypeface(context, "noto_sans")
            }
            if (doc.headerText.isNotBlank()) {
                hfPaint.textAlign = Paint.Align.CENTER
                c.drawText(doc.headerText, pageW / 2f, marginPt + 8f, hfPaint)
                val lineP = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 0.6f }
                c.drawLine(marginPt, marginPt + 13f, pageW - marginPt, marginPt + 13f, lineP)
            }
            if (doc.footerText.isNotBlank() || doc.showPageNumbers) {
                val fy = pageH - marginPt + 4f
                val lineP = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 0.6f }
                c.drawLine(marginPt, fy - 12f, pageW - marginPt, fy - 12f, lineP)
                if (doc.footerText.isNotBlank()) {
                    hfPaint.textAlign = Paint.Align.LEFT
                    c.drawText(doc.footerText, marginPt, fy, hfPaint)
                }
                if (doc.showPageNumbers) {
                    hfPaint.textAlign = Paint.Align.RIGHT
                    val numStr = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                        "পৃষ্ঠা ${OfficeFormulaEngine.toBanglaDigits(currentPage.toString())}"
                    } else "Page $currentPage"
                    c.drawText(numStr, pageW - marginPt, fy, hfPaint)
                }
            }
        }

        drawPageDecorations(canvas, pageNum)
        var y = usableTop
        var colIdx = 0

        fun startNewPage() {
            pdf.finishPage(page)
            pageNum++
            pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            drawPageDecorations(canvas, pageNum)
            y = usableTop
            colIdx = 0
        }

        fun advanceColumnOrPage() {
            if (colsCount > 1 && colIdx + 1 < colsCount) {
                colIdx++
                y = usableTop
            } else {
                startNewPage()
            }
        }

        var numberedCounter = 0
        for (block in doc.blocks) {
            when (block) {
                is OfficeBlock.PageBreakBlock -> {
                    numberedCounter = 0
                    startNewPage()
                }

                is OfficeBlock.ImageBlock -> {
                    numberedCounter = 0
                    if (colIdx > 0) startNewPage()
                    val bmp = OfficeDocStore.loadImageBitmap(context, block.imageFileName)
                    if (bmp != null) {
                        val drawW = (contentW * block.widthFraction.coerceIn(0.15f, 1f))
                        val aspect = if (bmp.width > 0) bmp.height.toFloat() / bmp.width.toFloat() else 0.5f
                        val drawH = (drawW * aspect).coerceIn(24f, pageH * 0.45f)
                        val capH = if (block.caption.isNotBlank()) 14f else 0f
                        if (y + drawH + capH > usableBottom && y > usableTop + 4f) {
                            startNewPage()
                        }
                        val left = when (block.align) {
                            OfficeAlign.LEFT -> marginPt
                            OfficeAlign.RIGHT -> pageW - marginPt - drawW
                            else -> marginPt + (contentW - drawW) * 0.5f
                        }
                        canvas.drawBitmap(bmp, null, RectF(left, y, left + drawW, y + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                        y += drawH + 3f
                        if (block.caption.isNotBlank()) {
                            val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                textSize = 9f
                                color = Color.rgb(71, 85, 105)
                                textAlign = Paint.Align.CENTER
                                typeface = OfficeFontHelper.getTypeface(context, "noto_sans")
                            }
                            canvas.drawText(block.caption, left + drawW * 0.5f, y + 9f, cp)
                            y += 14f
                        }
                        y += 6f
                    }
                }

                is OfficeBlock.ShapeBlock -> {
                    numberedCounter = 0
                    val shapeH = block.heightDp.coerceIn(14f, 180f)
                    if (y + shapeH > usableBottom && y > usableTop + 4f) advanceColumnOrPage()
                    val drawW = (contentW * block.widthFraction.coerceIn(0.2f, 1f))
                    val left = when (block.align) {
                        OfficeAlign.LEFT -> marginPt
                        OfficeAlign.RIGHT -> pageW - marginPt - drawW
                        else -> marginPt + (contentW - drawW) * 0.5f
                    }
                    val rect = RectF(left, y, left + drawW, y + shapeH)
                    val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = block.strokeColorInt
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                    }
                    val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = block.fillColorInt
                        style = Paint.Style.FILL
                    }
                    when (block.shapeType) {
                        OfficeShapeType.LINE -> {
                            val cy = rect.centerY()
                            canvas.drawLine(rect.left, cy, rect.right, cy, strokeP)
                        }
                        OfficeShapeType.RECTANGLE -> {
                            if (block.fillColorInt != 0) canvas.drawRoundRect(rect, 4f, 4f, fillP)
                            canvas.drawRoundRect(rect, 4f, 4f, strokeP)
                        }
                        OfficeShapeType.CIRCLE -> {
                            if (block.fillColorInt != 0) canvas.drawOval(rect, fillP)
                            canvas.drawOval(rect, strokeP)
                        }
                        OfficeShapeType.ARROW -> {
                            val cy = rect.centerY()
                            val head = 10f.coerceAtMost(drawW * 0.3f)
                            canvas.drawLine(rect.left, cy, rect.right - head * 0.4f, cy, strokeP)
                            val path = Path().apply {
                                moveTo(rect.right, cy)
                                lineTo(rect.right - head, cy - head * 0.65f)
                                lineTo(rect.right - head, cy + head * 0.65f)
                                close()
                            }
                            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = block.strokeColorInt })
                        }
                    }
                    if (block.label.isNotBlank() && block.shapeType != OfficeShapeType.LINE && block.shapeType != OfficeShapeType.ARROW) {
                        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = block.strokeColorInt
                            textSize = 11f
                            textAlign = Paint.Align.CENTER
                            typeface = OfficeFontHelper.getTypeface(context, "noto_sans", bold = true)
                        }
                        canvas.drawText(block.label, rect.centerX(), rect.centerY() + 4f, lp)
                    }
                    y += shapeH + 8f
                }

                is OfficeBlock.TextBlock -> {
                    val prefix = when (block.listType) {
                        OfficeListType.BULLET -> {
                            numberedCounter = 0
                            when (block.indentLevel % 3) {
                                1 -> "◦  "
                                2 -> "▪  "
                                else -> "•  "
                            }
                        }
                        OfficeListType.NUMBERED -> {
                            numberedCounter++
                            val n = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                                OfficeFormulaEngine.toBanglaDigits(numberedCounter.toString())
                            } else numberedCounter.toString()
                            "$n.  "
                        }
                        OfficeListType.NONE -> {
                            numberedCounter = 0
                            ""
                        }
                    }
                    val fullText = prefix + block.text
                    val effectiveFontSize = if (block.subscript || block.superscript) {
                        (block.fontSizeSp * 0.78f).coerceIn(6.5f, 32f)
                    } else {
                        block.fontSizeSp.coerceIn(7f, 40f)
                    }
                    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = effectiveFontSize
                        color = block.textColorInt
                        typeface = OfficeFontHelper.getTypeface(
                            context = context,
                            fontId = block.fontId,
                            bold = block.bold,
                            italic = block.italic,
                            fallback = block.fontFamily
                        )
                        isUnderlineText = block.underline
                        isStrikeThruText = block.strikethrough
                        baselineShift = when {
                            block.superscript -> -(effectiveFontSize * 0.35f).toInt()
                            block.subscript -> (effectiveFontSize * 0.2f).toInt()
                            else -> 0
                        }
                    }
                    val alignment = when (block.align) {
                        OfficeAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                        OfficeAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                        else -> Layout.Alignment.ALIGN_NORMAL
                    }
                    val indentPt = (block.indentLevel.coerceIn(0, 4) * 16f)
                    val boxPad = if (block.paraBorder != OfficeBorderStyle.NONE || block.paraShadingColorInt != 0) 6f else 0f
                    val targetW = (colWidth - indentPt - boxPad * 2f).toInt().coerceAtLeast(40)
                    val displaySeq: CharSequence = if (block.spans.isEmpty() || fullText.isEmpty()) {
                        fullText.ifEmpty { " " }
                    } else {
                        val spStr = SpannableString(fullText)
                        val offset = prefix.length
                        OfficeSpanEngine.clampAndNormalize(block.spans, block.text.length).forEach { sp ->
                            val s = (offset + sp.start).coerceIn(0, spStr.length)
                            val e = (offset + sp.end).coerceIn(0, spStr.length)
                            if (e > s) {
                                val styleFlags = when {
                                    sp.bold == true && sp.italic == true -> Typeface.BOLD_ITALIC
                                    sp.bold == true -> Typeface.BOLD
                                    sp.italic == true -> Typeface.ITALIC
                                    else -> null
                                }
                                styleFlags?.let { spStr.setSpan(StyleSpan(it), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
                                val isLink = !sp.hyperlinkUrl.isNullOrBlank()
                                if (sp.underline == true || isLink) spStr.setSpan(UnderlineSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                if (sp.strikethrough == true) spStr.setSpan(StrikethroughSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                val fg = sp.textColorInt ?: if (isLink) 0xFF1D4ED8.toInt() else null
                                fg?.let { spStr.setSpan(ForegroundColorSpan(it), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
                                sp.highlightColorInt?.takeIf { it != 0 }?.let { spStr.setSpan(BackgroundColorSpan(it), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
                                sp.fontSizeSp?.let { sz ->
                                    spStr.setSpan(RelativeSizeSpan((sz / effectiveFontSize).coerceIn(0.6f, 2.5f)), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                                }
                            }
                        }
                        spStr
                    }
                    val layout = StaticLayout.Builder.obtain(
                        displaySeq,
                        0,
                        displaySeq.length,
                        tp,
                        targetW
                    )
                        .setAlignment(alignment)
                        .setLineSpacing(0f, block.lineSpacing.coerceIn(1f, 2.5f))
                        .setIncludePad(false)
                        .build()

                    val h = layout.height.toFloat() + boxPad * 2f
                    if (y + h > usableBottom && y > usableTop + 4f) {
                        advanceColumnOrPage()
                    }
                    val xLeft = marginPt + colIdx * (colWidth + colGapPt) + indentPt
                    val boxRect = RectF(xLeft, y, xLeft + colWidth - indentPt, y + h)

                    if (block.paraShadingColorInt != 0) {
                        canvas.drawRect(boxRect, Paint().apply { color = block.paraShadingColorInt })
                    } else if (block.highlightColorInt != 0 && fullText.isNotBlank()) {
                        canvas.drawRect(RectF(xLeft, y - 1f, xLeft + colWidth - indentPt, y + h + 1f), Paint().apply { color = block.highlightColorInt })
                    }
                    if (block.paraBorder != OfficeBorderStyle.NONE) {
                        val pbp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(71, 85, 105)
                            style = Paint.Style.STROKE
                            strokeWidth = 0.9f
                        }
                        when (block.paraBorder) {
                            OfficeBorderStyle.BOX -> canvas.drawRect(boxRect, pbp)
                            OfficeBorderStyle.DOUBLE -> {
                                canvas.drawRect(boxRect, pbp)
                                pbp.strokeWidth = 0.5f
                                canvas.drawRect(RectF(boxRect.left + 2.5f, boxRect.top + 2.5f, boxRect.right - 2.5f, boxRect.bottom - 2.5f), pbp)
                            }
                            OfficeBorderStyle.LEFT_ACCENT -> {
                                canvas.drawRect(RectF(boxRect.left, boxRect.top, boxRect.left + 3.2f, boxRect.bottom), Paint().apply { color = Color.rgb(15, 118, 110) })
                            }
                            OfficeBorderStyle.NONE -> Unit
                        }
                    }
                    canvas.save()
                    canvas.translate(xLeft + boxPad, y + boxPad)
                    layout.draw(canvas)
                    canvas.restore()
                    y += h + block.spaceAfterDp.coerceAtLeast(2f)
                }

                is OfficeBlock.TableBlock -> {
                    numberedCounter = 0
                    if (colIdx > 0) startNewPage()
                    val colCount = max(1, block.colCount)
                    val weights = List(colCount) { idx -> block.columnWeights.getOrNull(idx)?.coerceAtLeast(0.3f) ?: 1f }
                    val sumW = weights.sum().coerceAtLeast(0.1f)
                    val colWidths = weights.map { contentW * (it / sumW) }
                    val padH = 5f
                    val padV = 4f
                    val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = block.borderColorInt
                        style = Paint.Style.STROKE
                        strokeWidth = 0.7f
                    }
                    val bgP = Paint()
                    val tableFontId = doc.blocks.filterIsInstance<OfficeBlock.TextBlock>().firstOrNull()?.fontId ?: "noto_sans"

                    for (rIdx in block.rows.indices) {
                        val row = block.rows[rIdx]
                        val cellLayouts = List(colCount) { cIdx ->
                            val cell = row.getOrNull(cIdx) ?: OfficeCell()
                            val display = OfficeFormulaEngine.evaluateCellDisplay(block.rows, rIdx, cIdx, doc.numeralMode)
                            val ctp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                textSize = block.fontSizeSp.coerceIn(7f, 22f)
                                color = cell.textColorInt
                                typeface = OfficeFontHelper.getTypeface(context, tableFontId, cell.bold, cell.italic)
                            }
                            val al = when (cell.align) {
                                OfficeAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                                OfficeAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                                else -> Layout.Alignment.ALIGN_NORMAL
                            }
                            val cw = (colWidths[cIdx] - padH * 2f).toInt().coerceAtLeast(16)
                            val txt = display.ifEmpty { " " }
                            StaticLayout.Builder.obtain(txt, 0, txt.length, ctp, cw)
                                .setAlignment(al)
                                .setLineSpacing(0f, 1.15f)
                                .setIncludePad(false)
                                .build()
                        }
                        val rowH = (cellLayouts.maxOfOrNull { it.height.toFloat() } ?: 14f) + padV * 2f
                        if (y + rowH > usableBottom && y > usableTop + 4f) {
                            startNewPage()
                        }
                        var cx = marginPt
                        for (cIdx in 0 until colCount) {
                            val cw = colWidths[cIdx]
                            val cell = row.getOrNull(cIdx) ?: OfficeCell()
                            val rect = RectF(cx, y, cx + cw, y + rowH)
                            val fill = when {
                                cell.bgColorInt != 0 -> cell.bgColorInt
                                rIdx == 0 && block.headerRowShaded -> 0xFFE2F1F0.toInt()
                                else -> 0
                            }
                            if (fill != 0) {
                                bgP.color = fill
                                canvas.drawRect(rect, bgP)
                            }
                            if (block.showBorders) canvas.drawRect(rect, borderP)
                            val lay = cellLayouts[cIdx]
                            val textY = y + (rowH - lay.height) * 0.5f
                            canvas.save()
                            canvas.translate(cx + padH, textY)
                            lay.draw(canvas)
                            canvas.restore()
                            cx += cw
                        }
                        y += rowH
                    }
                    y += 10f
                }
            }
        }

        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "office_exports")
        if (!outDir.exists()) outDir.mkdirs()
        val safeName = sanitizeFileName(doc.title)
        val outFile = File(outDir, "$safeName.pdf")
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        return outFile
    }

    fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").trim('_').ifBlank { "office_doc" }

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "PDF শেয়ার করুন"))
    }
}
