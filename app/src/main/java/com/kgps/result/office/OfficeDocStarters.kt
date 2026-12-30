package com.kgps.result.office

import com.kgps.result.SavedTemplate
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateOrientation
import com.kgps.result.TemplatePageSize
import com.kgps.result.TemplateTotalMode
import java.util.UUID

/**
 * Built-in starter templates and Template Maker -> Office Studio converter.
 * Extracted from [OfficeDocStore] so file storage and templates stay compact and easy to edit.
 */
object OfficeDocStarters {

    fun createBlankDocument(folderName: String = ""): OfficeDocument = OfficeDocument(
        id = UUID.randomUUID().toString(),
        title = "নতুন ডকুমেন্ট",
        folderName = folderName,
        blocks = listOf(
            OfficeBlock.TextBlock(
                text = "নতুন শিরোনাম",
                fontSizeSp = 18f,
                bold = true,
                stylePreset = OfficeTextStylePreset.TITLE,
                align = OfficeAlign.CENTER,
                spaceAfterDp = 8f
            ),
            OfficeBlock.TextBlock(
                text = "এখানে আপনার লেখা শুরু করুন...",
                fontSizeSp = 12.5f
            )
        )
    )

    fun createBudgetFormulaStarter(): OfficeDocument {
        val rows = listOf(
            listOf(
                OfficeCell(rawContent = "ক্রমিক", bold = true, align = OfficeAlign.CENTER, bgColorInt = 0xFFE2F1F0.toInt()),
                OfficeCell(rawContent = "বিবরণ", bold = true, align = OfficeAlign.LEFT, bgColorInt = 0xFFE2F1F0.toInt()),
                OfficeCell(rawContent = "পরিমাণ", bold = true, align = OfficeAlign.CENTER, bgColorInt = 0xFFE2F1F0.toInt()),
                OfficeCell(rawContent = "দর (টাকা)", bold = true, align = OfficeAlign.RIGHT, bgColorInt = 0xFFE2F1F0.toInt()),
                OfficeCell(rawContent = "মোট", bold = true, align = OfficeAlign.RIGHT, bgColorInt = 0xFFE2F1F0.toInt())
            ),
            listOf(
                OfficeCell(rawContent = "১"),
                OfficeCell(rawContent = "খাতা ও কলম", align = OfficeAlign.LEFT),
                OfficeCell(rawContent = "১০"),
                OfficeCell(rawContent = "৫০", align = OfficeAlign.RIGHT),
                OfficeCell(rawContent = "=C2*D2", align = OfficeAlign.RIGHT, bold = true)
            ),
            listOf(
                OfficeCell(rawContent = "২"),
                OfficeCell(rawContent = "চক ও ডাস্টার", align = OfficeAlign.LEFT),
                OfficeCell(rawContent = "৫"),
                OfficeCell(rawContent = "৩০", align = OfficeAlign.RIGHT),
                OfficeCell(rawContent = "=C3*D3", align = OfficeAlign.RIGHT, bold = true)
            ),
            listOf(
                OfficeCell(rawContent = "৩"),
                OfficeCell(rawContent = "ব্যানার ও পোস্টার", align = OfficeAlign.LEFT),
                OfficeCell(rawContent = "২"),
                OfficeCell(rawContent = "২৫০", align = OfficeAlign.RIGHT),
                OfficeCell(rawContent = "=C4*D4", align = OfficeAlign.RIGHT, bold = true)
            ),
            listOf(
                OfficeCell(rawContent = "", bgColorInt = 0xFFF1F5F9.toInt()),
                OfficeCell(rawContent = "সর্বমোট", bold = true, align = OfficeAlign.RIGHT, bgColorInt = 0xFFF1F5F9.toInt()),
                OfficeCell(rawContent = "=SUM(C2:C4)", bold = true, bgColorInt = 0xFFF1F5F9.toInt()),
                OfficeCell(rawContent = "=AVERAGE(D2:D4)", align = OfficeAlign.RIGHT, bgColorInt = 0xFFF1F5F9.toInt()),
                OfficeCell(rawContent = "=SUM(E2:E4)", bold = true, align = OfficeAlign.RIGHT, bgColorInt = 0xFFDCFCE7.toInt())
            )
        )
        return OfficeDocument(
            id = UUID.randomUUID().toString(),
            title = "বিদ্যালয়ের হিসাব বিবরণী",
            folderName = "হিসাব ও বাজেট",
            headerText = "বিদ্যালয়ের অফিসিয়াল নথি",
            footerText = "প্রধান শিক্ষক",
            blocks = listOf(
                OfficeBlock.TextBlock(
                    text = "খরচ ও হিসাব বিবরণী",
                    fontSizeSp = 17f,
                    bold = true,
                    stylePreset = OfficeTextStylePreset.TITLE,
                    align = OfficeAlign.CENTER,
                    spaceAfterDp = 4f
                ),
                OfficeBlock.TextBlock(
                    text = "নিচের টেবিলের 'মোট' ঘরে ক্লিক করে যেকোনো এক্সেল ফর্মুলা (=SUM, =AVERAGE, =IF) পরিবর্তন করতে পারবেন।",
                    fontSizeSp = 11.5f,
                    textColorInt = 0xFF475569.toInt(),
                    align = OfficeAlign.CENTER,
                    spaceAfterDp = 10f
                ),
                OfficeBlock.TableBlock(
                    rows = rows,
                    columnWeights = listOf(0.55f, 1.8f, 0.7f, 1.0f, 1.0f),
                    headerRowShaded = true,
                    showBorders = true
                ),
                OfficeBlock.TextBlock(
                    text = "মন্তব্য: সকল হিসাব যাচাইপূর্বক সংরক্ষণ করা হলো।",
                    fontSizeSp = 11.5f,
                    italic = true,
                    spaceAfterDp = 8f
                )
            )
        )
    }

    fun createNoticeStarter(): OfficeDocument = OfficeDocument(
        id = UUID.randomUUID().toString(),
        title = "বিদ্যালয়ের নোটিশ",
        folderName = "নোটিশ ও চিঠি",
        headerText = "জরুরি বিজ্ঞপ্তি",
        blocks = listOf(
            OfficeBlock.TextBlock(
                text = "সরকারি প্রাথমিক বিদ্যালয়",
                fontSizeSp = 17f,
                bold = true,
                stylePreset = OfficeTextStylePreset.TITLE,
                align = OfficeAlign.CENTER,
                spaceAfterDp = 2f
            ),
            OfficeBlock.TextBlock(
                text = "নোটিশ / বিজ্ঞপ্তি",
                fontSizeSp = 14f,
                bold = true,
                underline = true,
                stylePreset = OfficeTextStylePreset.HEADING1,
                align = OfficeAlign.CENTER,
                textColorInt = 0xFF0F766E.toInt(),
                spaceAfterDp = 10f
            ),
            OfficeBlock.TextBlock(
                text = "সকল শিক্ষার্থী ও অভিভাবকদের অবগতির জন্য জানানো যাচ্ছে যে,",
                fontSizeSp = 12.5f,
                spaceAfterDp = 6f
            ),
            OfficeBlock.TextBlock(
                text = "আগামী রবিবার যথাসময়ে বিদ্যালয়ে উপস্থিত থাকতে হবে।",
                fontSizeSp = 12.5f,
                listType = OfficeListType.NUMBERED
            ),
            OfficeBlock.TextBlock(
                text = "নির্ধারিত ইউনিফর্ম ও প্রয়োজনীয় খাতা-কলম সঙ্গে আনতে হবে।",
                fontSizeSp = 12.5f,
                listType = OfficeListType.NUMBERED,
                spaceAfterDp = 18f
            ),
            OfficeBlock.TextBlock(
                text = "প্রধান শিক্ষক",
                fontSizeSp = 12.5f,
                bold = true,
                align = OfficeAlign.RIGHT
            )
        )
    )

    fun importFromSavedTemplate(tpl: SavedTemplate): OfficeDocument {
        val blocks = mutableListOf<OfficeBlock>()
        if (tpl.showHeader) {
            tpl.headerLines.forEach { line ->
                if (line.text.isNotBlank()) {
                    blocks.add(
                        OfficeBlock.TextBlock(
                            text = line.text,
                            fontSizeSp = line.fontPt.coerceIn(9f, 24f),
                            bold = line.bold,
                            italic = line.italic,
                            underline = line.underline,
                            align = mapAlign(line.align),
                            spaceAfterDp = line.spaceAfterPt.coerceIn(1f, 16f)
                        )
                    )
                }
            }
        }
        tpl.titleLines.forEach { line ->
            if (line.text.isNotBlank()) {
                blocks.add(
                    OfficeBlock.TextBlock(
                        text = line.text,
                        fontSizeSp = line.fontPt.coerceIn(10f, 26f),
                        bold = line.bold,
                        italic = line.italic,
                        underline = line.underline,
                        align = mapAlign(line.align),
                        stylePreset = OfficeTextStylePreset.TITLE,
                        spaceAfterDp = line.spaceAfterPt.coerceIn(2f, 16f)
                    )
                )
            }
        }
        tpl.metaRows.forEach { mr ->
            val joined = mr.items.joinToString("    ") { item ->
                if (item.valueTemplate.isNotBlank()) "${item.label} ${item.valueTemplate}" else item.label
            }.trim()
            if (joined.isNotEmpty()) {
                blocks.add(
                    OfficeBlock.TextBlock(
                        text = joined,
                        fontSizeSp = mr.fontPt.coerceIn(9f, 18f),
                        align = OfficeAlign.LEFT,
                        spaceAfterDp = mr.spaceAfterPt.coerceIn(2f, 12f)
                    )
                )
            }
        }
        tpl.introBlocks.forEach { tb ->
            if (tb.text.isNotBlank()) {
                blocks.add(
                    OfficeBlock.TextBlock(
                        text = tb.text,
                        fontSizeSp = tb.fontPt.coerceIn(9f, 20f),
                        bold = tb.bold,
                        italic = tb.italic,
                        underline = tb.underline,
                        align = mapAlign(tb.align),
                        spaceAfterDp = tb.spaceAfterPt.coerceIn(2f, 16f)
                    )
                )
            }
        }
        if (tpl.showTable) {
            val visibleCols = tpl.columns.filter { it.visible }
            if (visibleCols.isNotEmpty()) {
                val rows = mutableListOf<List<OfficeCell>>()
                rows.add(
                    visibleCols.map { col ->
                        OfficeCell(
                            rawContent = col.header,
                            bold = true,
                            align = mapAlign(col.align),
                            bgColorInt = if (tpl.headerShading) 0xFFE2F1F0.toInt() else 0
                        )
                    }
                )
                val dataRows = if (tpl.fixedRows.isNotEmpty()) tpl.fixedRows
                else List(tpl.minBlankRows.coerceIn(1, 15)) { List(visibleCols.size) { "" } }
                dataRows.forEach { r ->
                    rows.add(
                        visibleCols.mapIndexed { cIdx, col ->
                            OfficeCell(
                                rawContent = r.getOrNull(cIdx).orEmpty(),
                                bold = col.bold,
                                align = mapAlign(col.align)
                            )
                        }
                    )
                }
                if (tpl.showTotalRow) {
                    val lastDataRow1 = rows.size
                    val totalRow = visibleCols.mapIndexed { cIdx, col ->
                        val colLetter = OfficeFormulaEngine.colIndexToLetters(cIdx)
                        val content = when {
                            cIdx == 0 -> tpl.totalLabel.ifBlank { "মোট" }
                            col.totalMode == TemplateTotalMode.SUM -> "=SUM(${colLetter}2:${colLetter}$lastDataRow1)"
                            col.totalMode == TemplateTotalMode.AVG -> "=AVERAGE(${colLetter}2:${colLetter}$lastDataRow1)"
                            col.totalMode == TemplateTotalMode.COUNT -> "=COUNT(${colLetter}2:${colLetter}$lastDataRow1)"
                            col.totalMode == TemplateTotalMode.LABEL -> tpl.totalLabel.ifBlank { "মোট" }
                            col.totalCustomText.isNotBlank() -> col.totalCustomText
                            else -> ""
                        }
                        OfficeCell(
                            rawContent = content,
                            bold = true,
                            align = mapAlign(col.align),
                            bgColorInt = 0xFFF1F5F9.toInt()
                        )
                    }
                    rows.add(totalRow)
                }
                blocks.add(
                    OfficeBlock.TableBlock(
                        rows = rows,
                        columnWeights = visibleCols.map { it.widthWeight.coerceAtLeast(0.4f) },
                        showBorders = true,
                        headerRowShaded = tpl.headerShading,
                        fontSizeSp = tpl.tableFontPt.coerceIn(8.5f, 16f)
                    )
                )
            }
        }
        tpl.closingBlocks.forEach { tb ->
            if (tb.text.isNotBlank()) {
                blocks.add(
                    OfficeBlock.TextBlock(
                        text = tb.text,
                        fontSizeSp = tb.fontPt.coerceIn(9f, 20f),
                        bold = tb.bold,
                        italic = tb.italic,
                        underline = tb.underline,
                        align = mapAlign(tb.align),
                        spaceAfterDp = tb.spaceAfterPt.coerceIn(2f, 16f)
                    )
                )
            }
        }
        if (tpl.showSignatures && tpl.signatureSlots.isNotEmpty()) {
            val sigLine = tpl.signatureSlots.joinToString("          ") { it.title }
            blocks.add(
                OfficeBlock.TextBlock(
                    text = sigLine,
                    fontSizeSp = 11f,
                    bold = true,
                    align = if (tpl.signatureSlots.size == 1) OfficeAlign.RIGHT else OfficeAlign.CENTER,
                    spaceAfterDp = 6f
                )
            )
        }
        if (blocks.isEmpty()) {
            blocks.add(OfficeBlock.TextBlock(text = tpl.name, fontSizeSp = 16f, bold = true))
        }
        return OfficeDocument(
            id = UUID.randomUUID().toString(),
            title = tpl.name.ifBlank { "টেমপ্লেট ডকুমেন্ট" },
            folderName = "অফিসিয়াল নথি",
            pageSize = if (tpl.pageSize == TemplatePageSize.LEGAL) OfficePageSize.LEGAL else OfficePageSize.A4,
            orientation = if (tpl.orientation == TemplateOrientation.LANDSCAPE) OfficeOrientation.LANDSCAPE else OfficeOrientation.PORTRAIT,
            marginMm = (tpl.marginLeftIn * 25.4f).toInt().coerceIn(8, 30),
            footerText = listOf(tpl.footerLeft, tpl.footerCenter, tpl.footerRight).filter { it.isNotBlank() }.joinToString(" · "),
            showPageNumbers = tpl.showPageNumbers,
            numeralMode = if (tpl.numeralMode == TabulationNumeralMode.ENGLISH) OfficeNumeralMode.ENGLISH else OfficeNumeralMode.BENGALI,
            blocks = blocks,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun mapAlign(a: TemplateAlign): OfficeAlign = when (a) {
        TemplateAlign.LEFT -> OfficeAlign.LEFT
        TemplateAlign.CENTER -> OfficeAlign.CENTER
        TemplateAlign.RIGHT -> OfficeAlign.RIGHT
        TemplateAlign.JUSTIFY -> OfficeAlign.JUSTIFY
    }
}
