package com.kgps.result.office

import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin genuine OpenXML (.docx) serializer & parser.
 * Produces standard WordprocessingML ZIP packages that open cleanly in Microsoft Word,
 * Google Docs, LibreOffice & MobiOffice — supporting inline runs (`w:rPr`), hyperlinks
 * (`w:hyperlink`), paragraph alignment/spacing/borders/shading, tables, headers/footers,
 * page size/orientation/margins/columns, and optional embedded PNG images.
 */
object OfficeDocxXml {

    private data class DocRel(val id: String, val type: String, val target: String, val external: Boolean = false)

    fun exportDocxBytes(
        doc: OfficeDocument,
        mediaLoader: ((String) -> ByteArray?)? = null
    ): ByteArray {
        val rels = mutableListOf<DocRel>()
        val mediaEntries = mutableListOf<Pair<String, ByteArray>>()
        var relCounter = 1
        var imgCounter = 1

        fun addExternalLink(url: String): String {
            val id = "rId${relCounter++}"
            rels.add(
                DocRel(
                    id = id,
                    type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink",
                    target = url,
                    external = true
                )
            )
            return id
        }

        fun addImage(pngBytes: ByteArray): String {
            val name = "media/image${imgCounter++}.png"
            mediaEntries.add("word/$name" to pngBytes)
            val id = "rId${relCounter++}"
            rels.add(
                DocRel(
                    id = id,
                    type = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image",
                    target = name
                )
            )
            return id
        }

        val hasHeader = doc.headerText.isNotBlank()
        val hasFooter = doc.footerText.isNotBlank()
        val headerRelId = if (hasHeader) {
            "rId${relCounter++}".also {
                rels.add(DocRel(it, "http://schemas.openxmlformats.org/officeDocument/2006/relationships/header", "header1.xml"))
            }
        } else null
        val footerRelId = if (hasFooter) {
            "rId${relCounter++}".also {
                rels.add(DocRel(it, "http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer", "footer1.xml"))
            }
        } else null

        val documentXml = buildDocumentXml(doc, headerRelId, footerRelId, mediaLoader, ::addExternalLink, ::addImage)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun putText(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            putText("[Content_Types].xml", buildContentTypesXml(hasHeader, hasFooter, mediaEntries.isNotEmpty()))
            putText(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
            )
            putText("word/document.xml", documentXml)
            if (rels.isNotEmpty()) {
                putText("word/_rels/document.xml.rels", buildDocumentRelsXml(rels))
            }
            if (hasHeader) {
                putText("word/header1.xml", buildSimpleHeaderFooterXml("hdr", doc.headerText))
            }
            if (hasFooter) {
                putText("word/footer1.xml", buildSimpleHeaderFooterXml("ftr", doc.footerText))
            }
            mediaEntries.forEach { (path, bytes) ->
                zos.putNextEntry(ZipEntry(path))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun buildContentTypesXml(hasHeader: Boolean, hasFooter: Boolean, hasPng: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        if (hasPng) append("""<Default Extension="png" ContentType="image/png"/>""")
        append("""<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
        if (hasHeader) append("""<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
        if (hasFooter) append("""<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
        append("""</Types>""")
    }

    private fun buildDocumentRelsXml(rels: List<DocRel>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        rels.forEach { r ->
            val mode = if (r.external) """ TargetMode="External"""" else ""
            append("""<Relationship Id="${r.id}" Type="${r.type}" Target="${escXml(r.target)}"$mode/>""")
        }
        append("""</Relationships>""")
    }

    private fun buildSimpleHeaderFooterXml(rootTag: String, text: String): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:$rootTag xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:color w:val="64748B"/><w:sz w:val="18"/></w:rPr>""" +
            """<w:t xml:space="preserve">${escXml(text)}</w:t></w:r></w:p></w:$rootTag>"""

    private fun buildDocumentXml(
        doc: OfficeDocument,
        headerRelId: String?,
        footerRelId: String?,
        mediaLoader: ((String) -> ByteArray?)?,
        addExternalLink: (String) -> String,
        addImage: (ByteArray) -> String
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append(
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """ +
                """xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """ +
                """xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """ +
                """xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:body>"""
        )

        var listNum = 0
        doc.blocks.forEach { block ->
            when (block) {
                is OfficeBlock.TextBlock -> {
                    val jc = when (block.align) {
                        OfficeAlign.CENTER -> "center"
                        OfficeAlign.RIGHT -> "right"
                        OfficeAlign.JUSTIFY -> "both"
                        OfficeAlign.LEFT -> "left"
                    }
                    val spaceAfterTwips = (block.spaceAfterDp * 20f).toInt().coerceIn(0, 600)
                    val lineTwips = (block.lineSpacing * 240f).toInt().coerceIn(240, 600)
                    val leftIndentTwips = block.indentLevel.coerceIn(0, 4) * 420
                    append("<w:p><w:pPr><w:jc w:val=\"$jc\"/>")
                    append("<w:spacing w:after=\"$spaceAfterTwips\" w:line=\"$lineTwips\" w:lineRule=\"auto\"/>")
                    if (leftIndentTwips > 0) append("<w:ind w:left=\"$leftIndentTwips\"/>")
                    if (block.paraShadingColorInt != 0) {
                        append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"${hex6(block.paraShadingColorInt)}\"/>")
                    }
                    if (block.paraBorder == OfficeBorderStyle.BOX || block.paraBorder == OfficeBorderStyle.DOUBLE) {
                        val bVal = if (block.paraBorder == OfficeBorderStyle.DOUBLE) "double" else "single"
                        append("<w:pBdr><w:top w:val=\"$bVal\" w:sz=\"6\" w:space=\"4\" w:color=\"475569\"/><w:left w:val=\"$bVal\" w:sz=\"6\" w:space=\"6\" w:color=\"475569\"/><w:bottom w:val=\"$bVal\" w:sz=\"6\" w:space=\"4\" w:color=\"475569\"/><w:right w:val=\"$bVal\" w:sz=\"6\" w:space=\"6\" w:color=\"475569\"/></w:pBdr>")
                    }
                    append("</w:pPr>")

                    val prefix = when (block.listType) {
                        OfficeListType.BULLET -> { listNum = 0; "• " }
                        OfficeListType.NUMBERED -> { listNum++; "${if (doc.numeralMode == OfficeNumeralMode.BENGALI) OfficeFormulaEngine.toBanglaDigits(listNum.toString()) else listNum}. " }
                        OfficeListType.NONE -> { listNum = 0; "" }
                    }
                    if (prefix.isNotEmpty()) {
                        appendRun(prefix, block.bold, block.italic, block.underline, block.strikethrough, block.textColorInt, 0, block.fontSizeSp, block.fontId)
                    }
                    appendSegmentedRuns(block, addExternalLink)
                    append("</w:p>")
                }
                is OfficeBlock.TableBlock -> {
                    listNum = 0
                    append("""<w:tbl><w:tblPr><w:tblBorders><w:top w:val="single" w:sz="4" w:color="94A3B8"/><w:left w:val="single" w:sz="4" w:color="94A3B8"/><w:bottom w:val="single" w:sz="4" w:color="94A3B8"/><w:right w:val="single" w:sz="4" w:color="94A3B8"/><w:insideH w:val="single" w:sz="4" w:color="94A3B8"/><w:insideV w:val="single" w:sz="4" w:color="94A3B8"/></w:tblBorders></w:tblPr>""")
                    block.rows.forEachIndexed { rIdx, row ->
                        append("<w:tr>")
                        row.indices.forEach { cIdx ->
                            val c = row[cIdx]
                            val valTxt = OfficeFormulaEngine.evaluateCellDisplay(block.rows, rIdx, cIdx, doc.numeralMode)
                            val fillHex = when {
                                c.bgColorInt != 0 -> hex6(c.bgColorInt)
                                rIdx == 0 && block.headerRowShaded -> "E2F1F0"
                                else -> null
                            }
                            append("<w:tc>")
                            if (fillHex != null) append("<w:tcPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"$fillHex\"/></w:tcPr>")
                            append("<w:p><w:r><w:rPr>")
                            if (c.bold) append("<w:b/>")
                            if (c.italic) append("<w:i/>")
                            append("<w:color w:val=\"${hex6(c.textColorInt)}\"/>")
                            append("</w:rPr><w:t xml:space=\"preserve\">${escXml(valTxt)}</w:t></w:r></w:p></w:tc>")
                        }
                        append("</w:tr>")
                    }
                    append("</w:tbl>")
                }
                is OfficeBlock.ImageBlock -> {
                    listNum = 0
                    val pngBytes = mediaLoader?.invoke(block.imageFileName)
                    if (pngBytes != null && pngBytes.isNotEmpty()) {
                        val relId = addImage(pngBytes)
                        val cx = (doc.pageWidthPt * 12700f * 0.75f * block.widthFraction.coerceIn(0.15f, 1f)).toLong()
                        val cy = (cx * 0.55f).toLong().coerceAtLeast(300000L)
                        val jc = when (block.align) { OfficeAlign.LEFT -> "left"; OfficeAlign.RIGHT -> "right"; else -> "center" }
                        val docPrId = relId.hashCode() and 0x7FFFFFFF
                        append("""<w:p><w:pPr><w:jc w:val="$jc"/></w:pPr><w:r><w:drawing><wp:inline><wp:extent cx="$cx" cy="$cy"/><wp:docPr id="$docPrId" name="Image"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic><pic:nvPicPr><pic:cNvPr id="$docPrId" name="img.png"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="$relId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>""")
                    }
                    if (block.caption.isNotBlank()) {
                        append("""<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:i/><w:color w:val="475569"/><w:sz w:val="20"/></w:rPr><w:t xml:space="preserve">${escXml(block.caption)}</w:t></w:r></w:p>""")
                    }
                }
                is OfficeBlock.ShapeBlock -> {
                    listNum = 0
                    val label = block.label.ifBlank { "[শেপ: ${block.shapeType.labelBn}]" }
                    append("""<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:color w:val="${hex6(block.strokeColorInt)}"/></w:rPr><w:t xml:space="preserve">${escXml(label)}</w:t></w:r></w:p>""")
                }
                is OfficeBlock.PageBreakBlock -> {
                    listNum = 0
                    append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
            }
        }

        val pw = doc.pageWidthPt * 20
        val ph = doc.pageHeightPt * 20
        val m = (doc.marginMm * 56.7f).toInt().coerceIn(500, 2000)
        append("<w:sectPr>")
        if (headerRelId != null) append("""<w:headerReference w:type="default" r:id="$headerRelId"/>""")
        if (footerRelId != null) append("""<w:footerReference w:type="default" r:id="$footerRelId"/>""")
        append("""<w:pgSz w:w="$pw" w:h="$ph"/>""")
        append("""<w:pgMar w:top="$m" w:right="$m" w:bottom="$m" w:left="$m"/>""")
        if (doc.columnsCount > 1) append("""<w:cols w:num="${doc.columnsCount.coerceIn(1, 3)}" w:space="280"/>""")
        append("</w:sectPr></w:body></w:document>")
    }

    private fun StringBuilder.appendSegmentedRuns(
        block: OfficeBlock.TextBlock,
        addExternalLink: (String) -> String
    ) {
        val text = block.text
        if (text.isEmpty()) return
        val norm = OfficeSpanEngine.clampAndNormalize(block.spans, text.length)
        if (norm.isEmpty()) {
            appendRun(text, block.bold, block.italic, block.underline, block.strikethrough, block.textColorInt, block.highlightColorInt, block.fontSizeSp, block.fontId)
            return
        }
        val pts = sortedSetOf(0, text.length).apply {
            norm.forEach { add(it.start); add(it.end) }
        }.toList()
        for (i in 0 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            if (b <= a) continue
            val segText = text.substring(a, b)
            val sp = norm.firstOrNull { it.start <= a && it.end >= b }
            val link = sp?.hyperlinkUrl
            val isLink = !link.isNullOrBlank()
            if (isLink) {
                val rId = addExternalLink(link!!)
                append("""<w:hyperlink r:id="$rId">""")
            }
            appendRun(
                text = segText,
                bold = sp?.bold ?: block.bold,
                italic = sp?.italic ?: block.italic,
                underline = sp?.underline ?: (isLink || block.underline),
                strike = sp?.strikethrough ?: block.strikethrough,
                colorInt = sp?.textColorInt ?: if (isLink) 0xFF1D4ED8.toInt() else block.textColorInt,
                highlightInt = sp?.highlightColorInt ?: block.highlightColorInt,
                fontSizeSp = sp?.fontSizeSp ?: block.fontSizeSp,
                fontId = sp?.fontId ?: block.fontId
            )
            if (isLink) append("</w:hyperlink>")
        }
    }

    private fun StringBuilder.appendRun(
        text: String,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        strike: Boolean,
        colorInt: Int,
        highlightInt: Int,
        fontSizeSp: Float,
        fontId: String
    ) {
        val halfPts = (fontSizeSp * 2f).toInt().coerceIn(14, 96)
        val lines = text.split("\n")
        lines.forEachIndexed { idx, line ->
            append("<w:r><w:rPr>")
            if (fontId.isNotBlank()) append("""<w:rFonts w:ascii="$fontId" w:hAnsi="$fontId" w:cs="$fontId"/>""")
            if (bold) append("<w:b/>")
            if (italic) append("<w:i/>")
            if (underline) append("""<w:u w:val="single"/>""")
            if (strike) append("<w:strike/>")
            append("""<w:color w:val="${hex6(colorInt)}"/><w:sz w:val="$halfPts"/>""")
            if (highlightInt != 0) append("""<w:shd w:val="clear" w:color="auto" w:fill="${hex6(highlightInt)}"/>""")
            append("""</w:rPr><w:t xml:space="preserve">${escXml(line)}</w:t>""")
            if (idx < lines.lastIndex) append("<w:br/>")
            append("</w:r>")
        }
    }

    // ---- Import genuine OpenXML .docx preserving inline runs, tables, alignment & hyperlinks ----

    fun parseDocxBlocks(zipBytes: ByteArray): List<OfficeBlock> {
        var docXml = ""
        var relsXml = ""
        ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name.equals("word/document.xml", ignoreCase = true) ->
                        docXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    entry.name.equals("word/_rels/document.xml.rels", ignoreCase = true) ->
                        relsXml = zis.bufferedReader(Charsets.UTF_8).readText()
                }
                entry = zis.nextEntry
            }
        }
        if (docXml.isBlank()) return emptyList()

        val linkTargets = mutableMapOf<String, String>()
        Regex("""<Relationship\s+[^>]*?Id="([^"]+)"[^>]*?Target="([^"]+)"[^>]*/?>""").findAll(relsXml).forEach { m ->
            if (m.value.contains("hyperlink", ignoreCase = true)) {
                linkTargets[m.groupValues[1]] = unescXml(m.groupValues[2])
            }
        }

        val blocks = mutableListOf<OfficeBlock>()
        // Parse top-level tables and paragraphs in document order
        val tokenRegex = Regex("""<w:tbl[\s>][\s\S]*?</w:tbl>|<w:p[\s>][\s\S]*?</w:p>""")
        tokenRegex.findAll(docXml).forEach { tok ->
            val xml = tok.value
            if (xml.startsWith("<w:tbl")) {
                parseTableXml(xml)?.let { blocks.add(it) }
            } else {
                parseParagraphXml(xml, linkTargets)?.let { blocks.add(it) }
            }
        }
        return blocks
    }

    private fun parseTableXml(tblXml: String): OfficeBlock.TableBlock? {
        val rows = Regex("""<w:tr[\s>][\s\S]*?</w:tr>""").findAll(tblXml).mapNotNull { rm ->
            val cells = Regex("""<w:tc[\s>][\s\S]*?</w:tc>""").findAll(rm.value).map { cm ->
                val txt = Regex("""<w:t(?:\s[^>]*)?>([\s\S]*?)</w:t>""").findAll(cm.value)
                    .joinToString("") { unescXml(it.groupValues[1]) }
                val bold = cm.value.contains("<w:b/>") || cm.value.contains("<w:b ")
                val italic = cm.value.contains("<w:i/>") || cm.value.contains("<w:i ")
                OfficeCell(rawContent = txt, bold = bold, italic = italic)
            }.toList()
            cells.takeIf { it.isNotEmpty() }
        }.toList()
        if (rows.isEmpty()) return null
        val colCount = rows.maxOf { it.size }
        return OfficeBlock.TableBlock(
            rows = rows,
            columnWeights = List(colCount) { 1f },
            showBorders = true,
            headerRowShaded = true
        )
    }

    private fun parseParagraphXml(pXml: String, linkTargets: Map<String, String>): OfficeBlock? {
        if (pXml.contains("""<w:br w:type="page"""")) return OfficeBlock.PageBreakBlock()
        val align = when {
            pXml.contains("""w:val="center"""") -> OfficeAlign.CENTER
            pXml.contains("""w:val="right"""") -> OfficeAlign.RIGHT
            pXml.contains("""w:val="both"""") -> OfficeAlign.JUSTIFY
            else -> OfficeAlign.LEFT
        }
        val sb = StringBuilder()
        val spans = mutableListOf<OfficeTextSpan>()
        val runOrLinkRegex = Regex("""<w:hyperlink\s+[^>]*r:id="([^"]+)"[^>]*>([\s\S]*?)</w:hyperlink>|<w:r[\s>][\s\S]*?</w:r>""")
        runOrLinkRegex.findAll(pXml).forEach { m ->
            val isLink = m.value.startsWith("<w:hyperlink")
            val linkUrl = if (isLink) linkTargets[m.groupValues[1]] else null
            val inner = if (isLink) m.groupValues[2] else m.value
            val subRuns = if (isLink) Regex("""<w:r[\s>][\s\S]*?</w:r>""").findAll(inner).map { it.value }.toList() else listOf(inner)
            subRuns.forEach { rXml ->
                val runText = Regex("""<w:t(?:\s[^>]*)?>([\s\S]*?)</w:t>""").findAll(rXml)
                    .joinToString("") { unescXml(it.groupValues[1]) }
                val hasBreak = rXml.contains("<w:br/>") || rXml.contains("<w:br ")
                val full = if (hasBreak && !runText.endsWith("\n")) "$runText\n" else runText
                if (full.isNotEmpty()) {
                    val start = sb.length
                    sb.append(full)
                    val end = sb.length
                    val rPr = Regex("""<w:rPr>([\s\S]*?)</w:rPr>""").find(rXml)?.groupValues?.get(1).orEmpty()
                    val bold = if (rPr.contains("<w:b/>") || rPr.contains("<w:b ")) true else null
                    val italic = if (rPr.contains("<w:i/>") || rPr.contains("<w:i ")) true else null
                    val under = if (rPr.contains("<w:u ")) true else null
                    val strike = if (rPr.contains("<w:strike")) true else null
                    val colorHex = Regex("""<w:color\s+[^>]*w:val="([0-9A-Fa-f]{6})"""").find(rPr)?.groupValues?.get(1)
                    val fg = colorHex?.toIntOrNull(16)?.or(0xFF000000.toInt())
                    val szHalf = Regex("""<w:sz\s+[^>]*w:val="(\d+)"""").find(rPr)?.groupValues?.get(1)?.toFloatOrNull()
                    val sizeSp = szHalf?.div(2f)?.coerceIn(8f, 48f)
                    val span = OfficeTextSpan(
                        start = start,
                        end = end,
                        bold = bold,
                        italic = italic,
                        underline = under,
                        strikethrough = strike,
                        textColorInt = fg,
                        fontSizeSp = sizeSp,
                        hyperlinkUrl = linkUrl
                    )
                    if (!span.isEmptyStyle) spans.add(span)
                }
            }
        }
        val text = sb.toString().trimEnd('\n')
        if (text.isBlank()) return null
        return OfficeBlock.TextBlock(
            text = text,
            align = align,
            fontSizeSp = 12.5f,
            spans = OfficeSpanEngine.clampAndNormalize(spans, text.length)
        )
    }

    private fun hex6(argb: Int): String = String.format(Locale.US, "%06X", argb and 0xFFFFFF)

    private fun escXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
