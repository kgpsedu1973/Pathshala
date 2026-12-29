package com.kgps.result.office

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Generates crisp multi-page PDF documents from Unified Office Studio docs
 * (styled paragraphs, lists, highlights, formula-evaluated tables, headers/footers & page numbers).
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

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        fun drawHeaderFooter(c: android.graphics.Canvas, currentPage: Int) {
            val hfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8.5f
            }
            if (doc.headerText.isNotBlank()) {
                hfPaint.textAlign = Paint.Align.CENTER
                c.drawText(doc.headerText, pageW / 2f, marginPt + 8f, hfPaint)
                val lineP = Paint().apply {
                    color = Color.rgb(203, 213, 225)
                    strokeWidth = 0.6f
                }
                c.drawLine(marginPt, marginPt + 13f, pageW - marginPt, marginPt + 13f, lineP)
            }
            if (doc.footerText.isNotBlank() || doc.showPageNumbers) {
                val fy = pageH - marginPt + 4f
                val lineP = Paint().apply {
                    color = Color.rgb(203, 213, 225)
                    strokeWidth = 0.6f
                }
                c.drawLine(marginPt, fy - 12f, pageW - marginPt, fy - 12f, lineP)
                if (doc.footerText.isNotBlank()) {
                    hfPaint.textAlign = Paint.Align.LEFT
                    c.drawText(doc.footerText, marginPt, fy, hfPaint)
                }
                if (doc.showPageNumbers) {
                    hfPaint.textAlign = Paint.Align.RIGHT
                    val numStr = if (doc.numeralMode == OfficeNumeralMode.BENGALI) {
                        "পৃষ্ঠা ${OfficeFormulaEngine.toBanglaDigits(currentPage.toString())}"
                    } else {
                        "Page $currentPage"
                    }
                    c.drawText(numStr, pageW - marginPt, fy, hfPaint)
                }
            }
        }

        drawHeaderFooter(canvas, pageNum)
        var y = usableTop

        fun startNewPage() {
            pdf.finishPage(page)
            pageNum++
            pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            drawHeaderFooter(canvas, pageNum)
            y = usableTop
        }

        var numberedCounter = 0
        for (block in doc.blocks) {
            when (block) {
                is OfficeBlock.PageBreakBlock -> {
                    numberedCounter = 0
                    startNewPage()
                }
                is OfficeBlock.TextBlock -> {
                    val prefix = when (block.listType) {
                        OfficeListType.BULLET -> {
                            numberedCounter = 0
                            "•  "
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
                    val style = when {
                        block.bold && block.italic -> Typeface.BOLD_ITALIC
                        block.bold -> Typeface.BOLD
                        block.italic -> Typeface.ITALIC
                        else -> Typeface.NORMAL
                    }
                    val baseTf = when (block.fontFamily) {
                        OfficeFontFamily.SERIF -> Typeface.SERIF
                        OfficeFontFamily.MONO -> Typeface.MONOSPACE
                        OfficeFontFamily.SANS -> Typeface.SANS_SERIF
                        OfficeFontFamily.DEFAULT -> Typeface.DEFAULT
                    }
                    val effectiveFontSize = if (block.subscript || block.superscript) {
                        (block.fontSizeSp * 0.78f).coerceIn(6.5f, 32f)
                    } else {
                        block.fontSizeSp.coerceIn(7f, 40f)
                    }
                    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = effectiveFontSize
                        color = block.textColorInt
                        typeface = Typeface.create(baseTf, style)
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
                    val indentPt = (block.indentLevel.coerceIn(0, 4) * 18f)
                    val layoutW = (contentW - indentPt).toInt().coerceAtLeast(40)
                    val layout = StaticLayout.Builder.obtain(
                        fullText.ifEmpty { " " },
                        0,
                        fullText.ifEmpty { " " }.length,
                        tp,
                        layoutW
                    )
                        .setAlignment(alignment)
                        .setLineSpacing(0f, block.lineSpacing.coerceIn(1f, 2.5f))
                        .setIncludePad(false)
                        .build()

                    val h = layout.height.toFloat()
                    if (y + h > usableBottom && y > usableTop + 4f) {
                        startNewPage()
                    }
                    if (block.highlightColorInt != 0 && fullText.isNotBlank()) {
                        val hlPaint = Paint().apply { color = block.highlightColorInt }
                        canvas.drawRect(RectF(marginPt + indentPt, y - 1f, pageW - marginPt, y + h + 2f), hlPaint)
                    }
                    canvas.save()
                    canvas.translate(marginPt + indentPt, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += h + block.spaceAfterDp.coerceAtLeast(2f)
                }
                is OfficeBlock.TableBlock -> {
                    numberedCounter = 0
                    val colCount = max(1, block.colCount)
                    val weights = List(colCount) { idx ->
                        block.columnWeights.getOrNull(idx)?.coerceAtLeast(0.3f) ?: 1f
                    }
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

                    for (rIdx in block.rows.indices) {
                        val row = block.rows[rIdx]
                        // Measure row height dynamically for wrapped Bangla text
                        val cellLayouts = List(colCount) { cIdx ->
                            val cell = row.getOrNull(cIdx) ?: OfficeCell()
                            val display = OfficeFormulaEngine.evaluateCellDisplay(
                                block.rows,
                                rIdx,
                                cIdx,
                                doc.numeralMode
                            )
                            val st = when {
                                cell.bold && cell.italic -> Typeface.BOLD_ITALIC
                                cell.bold -> Typeface.BOLD
                                cell.italic -> Typeface.ITALIC
                                else -> Typeface.NORMAL
                            }
                            val ctp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                textSize = block.fontSizeSp.coerceIn(7f, 22f)
                                color = cell.textColorInt
                                typeface = Typeface.create(Typeface.DEFAULT, st)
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
                            if (block.showBorders) {
                                canvas.drawRect(rect, borderP)
                            }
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
        val safeName = doc.title.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").trim('_').ifBlank { "office_doc" }
        val outFile = File(outDir, "${safeName}.pdf")
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        return outFile
    }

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
