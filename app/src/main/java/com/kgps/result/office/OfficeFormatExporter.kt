package com.kgps.result.office

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.kgps.result.Settings
import com.kgps.result.Student
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class OfficeExportFormat(val labelBn: String, val ext: String, val mimeType: String) {
    PDF("PDF (প্রিন্ট/শেয়ার)", "pdf", "application/pdf"),
    DOCX("DOCX (Word)", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    HTML("HTML (ওয়েব পেজ)", "html", "text/html"),
    TXT("TXT (সাধারণ টেক্সট)", "txt", "text/plain");
}

/**
 * Pure-Kotlin exporters & importers (DOCX, HTML, TXT), Android PrintManager integration,
 * SAF Internal Storage saving, and Student-list Mail Merge builder.
 */
object OfficeFormatExporter {

    fun exportToBytes(context: Context, doc: OfficeDocument, format: OfficeExportFormat): ByteArray = when (format) {
        OfficeExportFormat.PDF -> OfficePdfExporter.exportToPdfFile(context, doc).readBytes()
        OfficeExportFormat.DOCX -> exportDocxBytes(doc)
        OfficeExportFormat.HTML -> exportHtmlString(doc).toByteArray(Charsets.UTF_8)
        OfficeExportFormat.TXT -> exportTxtString(doc).toByteArray(Charsets.UTF_8)
    }

    fun writeToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("ফাইলে লেখা যায়নি")
    }

    fun printDocument(context: Context, doc: OfficeDocument) {
        val pdfFile = OfficePdfExporter.exportToPdfFile(context, doc)
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = doc.title.ifBlank { "অফিস ডকুমেন্ট" }
        pm.print(jobName, PdfFilePrintAdapter(pdfFile, "$jobName.pdf"), PrintAttributes.Builder().build())
    }

    // ---- TXT ----

    fun exportTxtString(doc: OfficeDocument): String = buildString {
        if (doc.headerText.isNotBlank()) appendLine(doc.headerText).appendLine()
        doc.blocks.forEach { block ->
            when (block) {
                is OfficeBlock.TextBlock -> appendLine(block.text)
                is OfficeBlock.TableBlock -> {
                    block.rows.forEachIndexed { rIdx, row ->
                        val line = row.indices.joinToString("\t") { cIdx ->
                            OfficeFormulaEngine.evaluateCellDisplay(block.rows, rIdx, cIdx, doc.numeralMode)
                        }
                        appendLine(line)
                    }
                    appendLine()
                }
                is OfficeBlock.ImageBlock -> if (block.caption.isNotBlank()) appendLine("[ছবি: ${block.caption}]")
                is OfficeBlock.PageBreakBlock -> appendLine("\n--- পৃষ্ঠা বিরতি ---\n")
            }
        }
        if (doc.footerText.isNotBlank()) appendLine().appendLine(doc.footerText)
    }

    // ---- HTML ----

    fun exportHtmlString(doc: OfficeDocument): String = buildString {
        val bgHex = String.format(Locale.US, "#%06X", doc.pageColorInt and 0xFFFFFF)
        appendLine("<!DOCTYPE html><html lang=\"bn\"><head><meta charset=\"UTF-8\">")
        appendLine("<title>${escXml(doc.title)}</title>")
        appendLine("<style>body{font-family:'Noto Sans Bengali',sans-serif;background:#e5e7eb;padding:24px;} .page{background:$bgHex;max-width:794px;margin:auto;padding:42px;box-shadow:0 2px 10px rgba(0,0,0,.15);} table{border-collapse:collapse;width:100%;margin:10px 0;} td,th{border:1px solid #94a3b8;padding:6px 8px;}</style>")
        appendLine("</head><body><div class=\"page\">")
        if (doc.headerText.isNotBlank()) appendLine("<p style=\"text-align:center;color:#64748b;font-size:12px;\">${escXml(doc.headerText)}</p><hr/>")
        doc.blocks.forEach { block ->
            when (block) {
                is OfficeBlock.TextBlock -> {
                    val colorHex = String.format(Locale.US, "#%06X", block.textColorInt and 0xFFFFFF)
                    val align = when (block.align) {
                        OfficeAlign.CENTER -> "center"
                        OfficeAlign.RIGHT -> "right"
                        OfficeAlign.JUSTIFY -> "justify"
                        OfficeAlign.LEFT -> "left"
                    }
                    val hl = if (block.highlightColorInt != 0) "background:${String.format(Locale.US, "#%06X", block.highlightColorInt and 0xFFFFFF)};" else ""
                    val fw = if (block.bold) "font-weight:bold;" else ""
                    val fs = if (block.italic) "font-style:italic;" else ""
                    val dec = when {
                        block.underline && block.strikethrough -> "text-decoration:underline line-through;"
                        block.underline -> "text-decoration:underline;"
                        block.strikethrough -> "text-decoration:line-through;"
                        else -> ""
                    }
                    val tag = when (block.stylePreset) {
                        OfficeTextStylePreset.TITLE -> "h1"
                        OfficeTextStylePreset.HEADING1 -> "h2"
                        OfficeTextStylePreset.HEADING2 -> "h3"
                        OfficeTextStylePreset.QUOTE -> "blockquote"
                        OfficeTextStylePreset.NORMAL -> "p"
                    }
                    appendLine("<$tag style=\"color:$colorHex;text-align:$align;font-size:${block.fontSizeSp}px;$fw$fs$dec$hl\">${escXml(block.text).replace("\n", "<br/>")}</$tag>")
                }
                is OfficeBlock.TableBlock -> {
                    appendLine("<table>")
                    block.rows.forEachIndexed { rIdx, row ->
                        appendLine("<tr>")
                        row.indices.forEach { cIdx ->
                            val c = row[cIdx]
                            val valTxt = OfficeFormulaEngine.evaluateCellDisplay(block.rows, rIdx, cIdx, doc.numeralMode)
                            val bg = when {
                                c.bgColorInt != 0 -> "background:${String.format(Locale.US, "#%06X", c.bgColorInt and 0xFFFFFF)};"
                                rIdx == 0 && block.headerRowShaded -> "background:#E2F1F0;"
                                else -> ""
                            }
                            val fw = if (c.bold) "font-weight:bold;" else ""
                            appendLine("<td style=\"$bg$fw\">${escXml(valTxt)}</td>")
                        }
                        appendLine("</tr>")
                    }
                    appendLine("</table>")
                }
                is OfficeBlock.ImageBlock -> if (block.caption.isNotBlank()) appendLine("<p style=\"text-align:center;color:#475569;font-size:12px;\">[ছবি: ${escXml(block.caption)}]</p>")
                is OfficeBlock.PageBreakBlock -> appendLine("<hr style=\"page-break-after:always;border-style:dashed;\"/>")
            }
        }
        if (doc.footerText.isNotBlank()) appendLine("<hr/><p style=\"color:#64748b;font-size:12px;\">${escXml(doc.footerText)}</p>")
        appendLine("</div></body></html>")
    }

    // ---- Real OpenXML DOCX Export (opens in Microsoft Word, Google Docs & MobiOffice) ----

    fun exportDocxBytes(doc: OfficeDocument): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun putEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            putEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""
            )
            putEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
            )
            putEntry("word/document.xml", buildDocxDocumentXml(doc))
        }
        return baos.toByteArray()
    }

    private fun buildDocxDocumentXml(doc: OfficeDocument): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
        if (doc.headerText.isNotBlank()) {
            append("""<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:color w:val="64748B"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${escXml(doc.headerText)}</w:t></w:r></w:p>""")
        }
        doc.blocks.forEach { block ->
            when (block) {
                is OfficeBlock.TextBlock -> {
                    val jc = when (block.align) {
                        OfficeAlign.CENTER -> "center"
                        OfficeAlign.RIGHT -> "right"
                        OfficeAlign.JUSTIFY -> "both"
                        OfficeAlign.LEFT -> "left"
                    }
                    val halfPts = (block.fontSizeSp * 2f).toInt().coerceIn(14, 72)
                    val hexColor = String.format(Locale.US, "%06X", block.textColorInt and 0xFFFFFF)
                    append("<w:p><w:pPr><w:jc w:val=\"$jc\"/></w:pPr>")
                    val lines = block.text.split("\n")
                    lines.forEachIndexed { idx, line ->
                        append("<w:r><w:rPr>")
                        if (block.bold) append("<w:b/>")
                        if (block.italic) append("<w:i/>")
                        if (block.underline) append("<w:u w:val=\"single\"/>")
                        if (block.strikethrough) append("<w:strike/>")
                        append("<w:color w:val=\"$hexColor\"/><w:sz w:val=\"$halfPts\"/>")
                        append("</w:rPr><w:t xml:space=\"preserve\">${escXml(line)}</w:t>")
                        if (idx < lines.lastIndex) append("<w:br/>")
                        append("</w:r>")
                    }
                    append("</w:p>")
                }
                is OfficeBlock.TableBlock -> {
                    append("""<w:tbl><w:tblPr><w:tblBorders><w:top w:val="single" w:sz="4" w:color="94A3B8"/><w:left w:val="single" w:sz="4" w:color="94A3B8"/><w:bottom w:val="single" w:sz="4" w:color="94A3B8"/><w:right w:val="single" w:sz="4" w:color="94A3B8"/><w:insideH w:val="single" w:sz="4" w:color="94A3B8"/><w:insideV w:val="single" w:sz="4" w:color="94A3B8"/></w:tblBorders></w:tblPr>""")
                    block.rows.forEachIndexed { rIdx, row ->
                        append("<w:tr>")
                        row.indices.forEach { cIdx ->
                            val c = row[cIdx]
                            val valTxt = OfficeFormulaEngine.evaluateCellDisplay(block.rows, rIdx, cIdx, doc.numeralMode)
                            append("<w:tc><w:p><w:r><w:rPr>")
                            if (c.bold) append("<w:b/>")
                            if (c.italic) append("<w:i/>")
                            append("</w:rPr><w:t xml:space=\"preserve\">${escXml(valTxt)}</w:t></w:r></w:p></w:tc>")
                        }
                        append("</w:tr>")
                    }
                    append("</w:tbl>")
                }
                is OfficeBlock.PageBreakBlock -> append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                is OfficeBlock.ImageBlock -> if (block.caption.isNotBlank()) {
                    append("""<w:p><w:r><w:t>[ছবি: ${escXml(block.caption)}]</w:t></w:r></w:p>""")
                }
            }
        }
        val pw = doc.pageWidthPt * 20
        val ph = doc.pageHeightPt * 20
        val m = (doc.marginMm * 56.7f).toInt().coerceIn(500, 2000)
        append("""<w:sectPr><w:pgSz w:w="$pw" w:h="$ph"/><w:pgMar w:top="$m" w:right="$m" w:bottom="$m" w:left="$m"/></w:sectPr>""")
        append("</w:body></w:document>")
    }

    // ---- Import TXT / HTML / DOCX ----

    fun importFromUri(context: Context, uri: Uri, displayName: String?): Result<OfficeDocument> = runCatching {
        val rawName = displayName?.substringBeforeLast('.')?.trim().orEmpty().ifBlank { "আমদানিকৃত ডকুমেন্ট" }
        val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("ফাইল পড়া যায়নি")
        val blocks = when {
            ext == "docx" || (bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) -> parseDocxBlocks(bytes)
            ext == "html" || ext == "htm" -> parseHtmlBlocks(String(bytes, Charsets.UTF_8))
            else -> parseTxtBlocks(String(bytes, Charsets.UTF_8))
        }
        OfficeDocument(
            id = UUID.randomUUID().toString(),
            title = rawName,
            blocks = blocks.ifEmpty { listOf(OfficeBlock.TextBlock(text = "")) }
        )
    }

    private fun parseTxtBlocks(text: String): List<OfficeBlock> =
        text.split(Regex("\\r?\\n")).map { line ->
            OfficeBlock.TextBlock(text = line, fontSizeSp = 12.5f)
        }

    private fun parseHtmlBlocks(html: String): List<OfficeBlock> {
        val stripped = html
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|h1|h2|h3|li|tr)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
        return stripped.split(Regex("\\r?\\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { OfficeBlock.TextBlock(text = it, fontSizeSp = 12.5f) }
    }

    private fun parseDocxBlocks(zipBytes: ByteArray): List<OfficeBlock> {
        var docXml = ""
        ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    docXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    break
                }
                entry = zis.nextEntry
            }
        }
        if (docXml.isBlank()) return emptyList()
        val pMatches = Regex("<w:p[\\s>][\\s\\S]*?</w:p>").findAll(docXml)
        return pMatches.mapNotNull { m ->
            val pXml = m.value
            val txt = Regex("<w:t(?:\\s[^>]*)?>([\\s\\S]*?)</w:t>").findAll(pXml)
                .joinToString("") { unescXml(it.groupValues[1]) }
                .trim()
            if (txt.isEmpty()) null
            else OfficeBlock.TextBlock(
                text = txt,
                bold = pXml.contains("<w:b/>") || pXml.contains("<w:b "),
                italic = pXml.contains("<w:i/>") || pXml.contains("<w:i "),
                underline = pXml.contains("<w:u "),
                fontSizeSp = 12.5f
            )
        }.toList()
    }

    // ---- Mail Merge from Student List ----

    fun buildMailMergeDocument(
        template: OfficeDocument,
        selectedStudents: List<Student>,
        settings: Settings
    ): OfficeDocument {
        val dateStr = OfficeFormulaEngine.toBanglaDigits(SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()))
        val mergedBlocks = mutableListOf<OfficeBlock>()
        selectedStudents.forEachIndexed { idx, st ->
            if (idx > 0) mergedBlocks.add(OfficeBlock.PageBreakBlock())
            val clsLabel = when (st.cls) {
                1 -> "প্রথম"
                2 -> "দ্বিতীয়"
                3 -> "তৃতীয়"
                4 -> "চতুর্থ"
                5 -> "পঞ্চম"
                else -> OfficeFormulaEngine.toBanglaDigits(st.cls.toString())
            }
            val map = mapOf(
                "{{নাম}}" to st.name,
                "{{রোল}}" to OfficeFormulaEngine.toBanglaDigits(st.roll.toString()),
                "{{শ্রেণি}}" to clsLabel,
                "{{অভিভাবক}}" to st.guardian,
                "{{পিতা}}" to st.guardian,
                "{{গ্রাম}}" to st.village,
                "{{উপজেলা}}" to st.upazila,
                "{{জেলা}}" to st.district,
                "{{মোবাইল}}" to st.mobile,
                "{{বিদ্যালয়}}" to settings.school.ifBlank { "বিদ্যালয়" },
                "{{ঠিকানা}}" to settings.schoolAddress,
                "{{তারিখ}}" to dateStr
            )
            template.blocks.forEach { b ->
                val fresh = OfficePresetStore.cloneBlocksWithFreshIds(listOf(b)).first()
                when (fresh) {
                    is OfficeBlock.TextBlock -> {
                        var t = fresh.text
                        map.forEach { (k, v) -> t = t.replace(k, v) }
                        mergedBlocks.add(fresh.copy(text = t))
                    }
                    is OfficeBlock.TableBlock -> {
                        mergedBlocks.add(
                            fresh.copy(
                                rows = fresh.rows.map { row ->
                                    row.map { c ->
                                        var r = c.rawContent
                                        map.forEach { (k, v) -> r = r.replace(k, v) }
                                        c.copy(rawContent = r)
                                    }
                                }
                            )
                        )
                    }
                    else -> mergedBlocks.add(fresh)
                }
            }
        }
        return template.copy(
            id = UUID.randomUUID().toString(),
            title = "${template.title} (মেইল মার্জ ${OfficeFormulaEngine.toBanglaDigits(selectedStudents.size.toString())} জন)",
            blocks = mergedBlocks.ifEmpty { template.blocks },
            updatedAtMs = System.currentTimeMillis()
        )
    }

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

private class PdfFilePrintAdapter(
    private val pdfFile: File,
    private val displayName: String
) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(displayName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .build()
        callback?.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        try {
            if (destination == null) {
                callback?.onWriteFailed("গন্তব্য পাওয়া যায়নি")
                return
            }
            FileInputStream(pdfFile).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    input.copyTo(output)
                }
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback?.onWriteFailed(e.message)
        }
    }
}
