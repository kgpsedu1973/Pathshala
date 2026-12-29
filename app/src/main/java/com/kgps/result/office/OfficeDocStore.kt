package com.kgps.result.office

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.kgps.result.SavedTemplate
import com.kgps.result.TabulationNumeralMode
import com.kgps.result.TemplateAlign
import com.kgps.result.TemplateOrientation
import com.kgps.result.TemplatePageSize
import com.kgps.result.TemplateTotalMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Offline atomic JSON persistence for unified Office Studio documents (`filesDir/office_docs_v1/`).
 * Supports folders, media (images & signatures), crash-recovery drafts, version history snapshots,
 * and Template Maker -> Office Studio import.
 */
object OfficeDocStore {
    private const val DIR_NAME = "office_docs_v1"
    private const val MEDIA_DIR = "media"
    private const val VERSIONS_DIR = "versions"
    private const val FILE_NAME = "documents.json"
    private const val FOLDERS_FILE = "folders.json"
    private const val RECOVERY_FILE = "draft_recovery.json"
    private const val MAX_DOCS = 100
    private const val MAX_VERSIONS_PER_DOC = 10

    private fun rootDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun mediaDir(context: Context): File {
        val dir = File(rootDir(context), MEDIA_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun versionsDir(context: Context): File {
        val dir = File(rootDir(context), VERSIONS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun storeFile(context: Context): File = File(rootDir(context), FILE_NAME)

    // ---- Documents CRUD ----

    fun loadAll(context: Context): List<OfficeDocument> {
        val file = storeFile(context)
        if (!file.exists()) {
            val starters = listOf(createBudgetFormulaStarter())
            saveAll(context, starters)
            return starters
        }
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(docFromJson(it)) }
                }
            }.sortedByDescending { it.updatedAtMs }
        }.getOrElse { emptyList() }
    }

    fun saveAll(context: Context, docs: List<OfficeDocument>) {
        val file = storeFile(context)
        val arr = JSONArray()
        docs.sortedByDescending { it.updatedAtMs }.take(MAX_DOCS).forEach {
            arr.put(docToJson(it))
        }
        atomicWriteText(file, arr.toString())
    }

    fun upsert(context: Context, doc: OfficeDocument): List<OfficeDocument> {
        val now = System.currentTimeMillis()
        val updated = doc.copy(updatedAtMs = now, lastOpenedAtMs = now)
        val current = loadAll(context).toMutableList()
        val idx = current.indexOfFirst { it.id == updated.id }
        if (idx >= 0) current[idx] = updated else current.add(0, updated)
        val sorted = current.sortedByDescending { it.updatedAtMs }
        saveAll(context, sorted)
        return sorted
    }

    fun delete(context: Context, docId: String): List<OfficeDocument> {
        val next = loadAll(context).filterNot { it.id == docId }
        saveAll(context, next)
        runCatching { File(versionsDir(context), "$docId.json").delete() }
        return next
    }

    fun duplicate(context: Context, doc: OfficeDocument): Pair<OfficeDocument, List<OfficeDocument>> {
        val now = System.currentTimeMillis()
        val copy = doc.copy(
            id = UUID.randomUUID().toString(),
            title = "${doc.title} (কপি)",
            updatedAtMs = now,
            lastOpenedAtMs = now
        )
        val list = upsert(context, copy)
        return copy to list
    }

    // ---- Folders ----

    fun loadFolders(context: Context): List<String> {
        val file = File(rootDir(context), FOLDERS_FILE)
        if (!file.exists()) return listOf("অফিসিয়াল নথি", "হিসাব ও বাজেট", "নোটিশ ও চিঠি")
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }.distinct()
        }.getOrElse { emptyList() }
    }

    fun addFolder(context: Context, name: String): List<String> {
        val clean = name.trim()
        if (clean.isEmpty()) return loadFolders(context)
        val next = (loadFolders(context) + clean).distinct()
        val arr = JSONArray().apply { next.forEach { put(it) } }
        atomicWriteText(File(rootDir(context), FOLDERS_FILE), arr.toString())
        return next
    }

    // ---- Crash Recovery Draft ----

    fun saveRecoveryDraft(context: Context, doc: OfficeDocument) {
        atomicWriteText(File(rootDir(context), RECOVERY_FILE), docToJson(doc).toString())
    }

    fun loadRecoveryDraft(context: Context): OfficeDocument? {
        val file = File(rootDir(context), RECOVERY_FILE)
        if (!file.exists()) return null
        return runCatching {
            docFromJson(JSONObject(file.readText(Charsets.UTF_8)))
        }.getOrNull()
    }

    fun clearRecoveryDraft(context: Context) {
        runCatching { File(rootDir(context), RECOVERY_FILE).delete() }
    }

    // ---- Version History ----

    fun saveVersionSnapshot(context: Context, doc: OfficeDocument, label: String = "ম্যানুয়াল সেভ"): List<OfficeDocVersion> {
        val file = File(versionsDir(context), "${doc.id}.json")
        val existing = loadVersions(context, doc.id).toMutableList()
        val snapshot = OfficeDocVersion(
            id = UUID.randomUUID().toString(),
            savedAtMs = System.currentTimeMillis(),
            label = label,
            docJson = docToJson(doc).toString()
        )
        existing.add(0, snapshot)
        val trimmed = existing.take(MAX_VERSIONS_PER_DOC)
        val arr = JSONArray()
        trimmed.forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("savedAtMs", v.savedAtMs)
                    put("label", v.label)
                    put("docJson", v.docJson)
                }
            )
        }
        atomicWriteText(file, arr.toString())
        return trimmed
    }

    fun loadVersions(context: Context, docId: String): List<OfficeDocVersion> {
        val file = File(versionsDir(context), "$docId.json")
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val raw = o.optString("docJson")
                    if (raw.isNotBlank()) {
                        add(
                            OfficeDocVersion(
                                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                savedAtMs = o.optLong("savedAtMs"),
                                label = o.optString("label").ifBlank { "সংস্করণ" },
                                docJson = raw
                            )
                        )
                    }
                }
            }.sortedByDescending { it.savedAtMs }
        }.getOrElse { emptyList() }
    }

    fun restoreVersion(version: OfficeDocVersion): OfficeDocument? = runCatching {
        docFromJson(JSONObject(version.docJson))
    }.getOrNull()

    // ---- Media Storage (Images & Signatures) ----

    fun saveImageBitmap(
        context: Context,
        bitmap: Bitmap,
        prefix: String = "img",
        fixedFileName: String? = null
    ): String? = runCatching {
        val maxSide = 1280
        val w = bitmap.width
        val h = bitmap.height
        val scaled = if (w > maxSide || h > maxSide) {
            val ratio = minOf(maxSide.toFloat() / w, maxSide.toFloat() / h)
            Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
        } else bitmap
        val fileName = fixedFileName ?: "${prefix}_${UUID.randomUUID().toString().take(8)}.png"
        val outFile = File(mediaDir(context), fileName)
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.PNG, 92, fos)
        }
        fileName
    }.getOrNull()

    fun saveImageFromUri(context: Context, uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        saveImageBitmap(context, bmp, prefix = "photo")
    }.getOrNull()

    fun loadImageBitmap(context: Context, fileName: String): Bitmap? {
        if (fileName.isBlank()) return null
        val file = File(mediaDir(context), fileName)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    // ---- Built-in Quick Starters ----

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

    // ---- Template Maker -> Unified Office Importer ----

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

    private fun atomicWriteText(file: File, text: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            tmp.writeText(text, Charsets.UTF_8)
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    // ---- JSON Serialization (shared with OfficePresetStore) ----

    fun blockToJson(block: OfficeBlock): JSONObject = when (block) {
        is OfficeBlock.TextBlock -> JSONObject().apply {
            put("type", "text")
            put("id", block.id)
            put("text", block.text)
            put("fontSizeSp", block.fontSizeSp.toDouble())
            put("bold", block.bold)
            put("italic", block.italic)
            put("underline", block.underline)
            put("strikethrough", block.strikethrough)
            put("subscript", block.subscript)
            put("superscript", block.superscript)
            put("fontFamily", block.fontFamily.name)
            put("fontId", block.fontId)
            put("stylePreset", block.stylePreset.name)
            put("textColorInt", block.textColorInt)
            put("highlightColorInt", block.highlightColorInt)
            put("paraShadingColorInt", block.paraShadingColorInt)
            put("paraBorder", block.paraBorder.name)
            put("align", block.align.name)
            put("listType", block.listType.name)
            put("indentLevel", block.indentLevel)
            put("lineSpacing", block.lineSpacing.toDouble())
            put("spaceAfterDp", block.spaceAfterDp.toDouble())
        }
        is OfficeBlock.TableBlock -> JSONObject().apply {
            put("type", "table")
            put("id", block.id)
            put("showBorders", block.showBorders)
            put("headerRowShaded", block.headerRowShaded)
            put("borderColorInt", block.borderColorInt)
            put("fontSizeSp", block.fontSizeSp.toDouble())
            val cw = JSONArray()
            block.columnWeights.forEach { cw.put(it.toDouble()) }
            put("columnWeights", cw)
            val rowsArr = JSONArray()
            block.rows.forEach { row ->
                val rArr = JSONArray()
                row.forEach { cell ->
                    rArr.put(
                        JSONObject().apply {
                            put("id", cell.id)
                            put("raw", cell.rawContent)
                            put("bold", cell.bold)
                            put("italic", cell.italic)
                            put("align", cell.align.name)
                            put("bg", cell.bgColorInt)
                            put("fg", cell.textColorInt)
                            put("colSpan", cell.colSpan)
                        }
                    )
                }
                rowsArr.put(rArr)
            }
            put("rows", rowsArr)
        }
        is OfficeBlock.ImageBlock -> JSONObject().apply {
            put("type", "image")
            put("id", block.id)
            put("imageFileName", block.imageFileName)
            put("caption", block.caption)
            put("widthFraction", block.widthFraction.toDouble())
            put("align", block.align.name)
            put("isSignature", block.isSignature)
        }
        is OfficeBlock.PageBreakBlock -> JSONObject().apply {
            put("type", "page_break")
            put("id", block.id)
        }
    }

    fun blockFromJson(b: JSONObject): OfficeBlock? = when (b.optString("type")) {
        "text" -> OfficeBlock.TextBlock(
            id = b.optString("id").ifBlank { "t_${UUID.randomUUID().toString().take(8)}" },
            text = b.optString("text"),
            fontSizeSp = b.optDouble("fontSizeSp", 13.0).toFloat(),
            bold = b.optBoolean("bold"),
            italic = b.optBoolean("italic"),
            underline = b.optBoolean("underline"),
            strikethrough = b.optBoolean("strikethrough"),
            subscript = b.optBoolean("subscript"),
            superscript = b.optBoolean("superscript"),
            fontFamily = OfficeFontFamily.fromName(b.optString("fontFamily")),
            fontId = b.optString("fontId").ifBlank { "noto_serif" },
            stylePreset = OfficeTextStylePreset.fromName(b.optString("stylePreset")),
            textColorInt = b.optInt("textColorInt", 0xFF1A202C.toInt()),
            highlightColorInt = b.optInt("highlightColorInt", 0),
            paraShadingColorInt = b.optInt("paraShadingColorInt", 0),
            paraBorder = OfficeBorderStyle.fromName(b.optString("paraBorder")),
            align = OfficeAlign.fromName(b.optString("align")),
            listType = OfficeListType.fromName(b.optString("listType")),
            indentLevel = b.optInt("indentLevel", 0).coerceIn(0, 4),
            lineSpacing = b.optDouble("lineSpacing", 1.3).toFloat(),
            spaceAfterDp = b.optDouble("spaceAfterDp", 6.0).toFloat()
        )
        "table" -> {
            val cwArr = b.optJSONArray("columnWeights")
            val cw = if (cwArr != null && cwArr.length() > 0) {
                List(cwArr.length()) { idx -> cwArr.optDouble(idx, 1.0).toFloat().coerceAtLeast(0.3f) }
            } else emptyList()
            val rowsArr = b.optJSONArray("rows") ?: JSONArray()
            val rows = buildList {
                for (r in 0 until rowsArr.length()) {
                    val rArr = rowsArr.optJSONArray(r) ?: continue
                    add(
                        buildList {
                            for (c in 0 until rArr.length()) {
                                val cObj = rArr.optJSONObject(c) ?: continue
                                add(
                                    OfficeCell(
                                        id = cObj.optString("id").ifBlank { "c_${UUID.randomUUID().toString().take(8)}" },
                                        rawContent = cObj.optString("raw"),
                                        bold = cObj.optBoolean("bold"),
                                        italic = cObj.optBoolean("italic"),
                                        align = OfficeAlign.fromName(cObj.optString("align")),
                                        bgColorInt = cObj.optInt("bg", 0),
                                        textColorInt = cObj.optInt("fg", 0xFF1A202C.toInt()),
                                        colSpan = cObj.optInt("colSpan", 1).coerceAtLeast(1)
                                    )
                                )
                            }
                        }
                    )
                }
            }
            OfficeBlock.TableBlock(
                id = b.optString("id").ifBlank { "tb_${UUID.randomUUID().toString().take(8)}" },
                rows = rows.ifEmpty { defaultTableRows() },
                columnWeights = cw.ifEmpty { List(rows.firstOrNull()?.size ?: 3) { 1f } },
                showBorders = b.optBoolean("showBorders", true),
                headerRowShaded = b.optBoolean("headerRowShaded", true),
                borderColorInt = b.optInt("borderColorInt", 0xFF94A3B8.toInt()),
                fontSizeSp = b.optDouble("fontSizeSp", 11.5).toFloat()
            )
        }
        "image" -> OfficeBlock.ImageBlock(
            id = b.optString("id").ifBlank { "img_${UUID.randomUUID().toString().take(8)}" },
            imageFileName = b.optString("imageFileName"),
            caption = b.optString("caption"),
            widthFraction = b.optDouble("widthFraction", 0.55).toFloat().coerceIn(0.15f, 1f),
            align = OfficeAlign.fromName(b.optString("align")),
            isSignature = b.optBoolean("isSignature")
        )
        "page_break" -> OfficeBlock.PageBreakBlock(
            id = b.optString("id").ifBlank { "pb_${UUID.randomUUID().toString().take(8)}" }
        )
        else -> null
    }

    fun docToJson(doc: OfficeDocument): JSONObject = JSONObject().apply {
        put("id", doc.id)
        put("title", doc.title)
        put("folderName", doc.folderName)
        put("pageSize", doc.pageSize.name)
        put("orientation", doc.orientation.name)
        put("marginMm", doc.marginMm)
        put("headerText", doc.headerText)
        put("footerText", doc.footerText)
        put("watermarkText", doc.watermarkText)
        put("pageColorInt", doc.pageColorInt)
        put("pageBorderStyle", doc.pageBorderStyle.name)
        put("columnsCount", doc.columnsCount)
        put("showPageNumbers", doc.showPageNumbers)
        put("numeralMode", doc.numeralMode.name)
        put("lockPin", doc.lockPin)
        put("readOnly", doc.readOnly)
        put("updatedAtMs", doc.updatedAtMs)
        put("lastOpenedAtMs", doc.lastOpenedAtMs)
        val arr = JSONArray()
        doc.blocks.forEach { arr.put(blockToJson(it)) }
        put("blocks", arr)
    }

    fun docFromJson(obj: JSONObject): OfficeDocument {
        val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
        val blocks = buildList {
            for (i in 0 until blocksArr.length()) {
                blocksArr.optJSONObject(i)?.let { blockFromJson(it)?.let(::add) }
            }
        }
        return OfficeDocument(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            title = obj.optString("title").ifBlank { "নতুন ডকুমেন্ট" },
            folderName = obj.optString("folderName"),
            pageSize = OfficePageSize.fromName(obj.optString("pageSize")),
            orientation = OfficeOrientation.fromName(obj.optString("orientation")),
            marginMm = obj.optInt("marginMm", 18).coerceIn(8, 30),
            headerText = obj.optString("headerText"),
            footerText = obj.optString("footerText"),
            watermarkText = obj.optString("watermarkText"),
            pageColorInt = obj.optInt("pageColorInt", 0xFFFFFFFF.toInt()),
            pageBorderStyle = OfficeBorderStyle.fromName(obj.optString("pageBorderStyle")),
            columnsCount = obj.optInt("columnsCount", 1).coerceIn(1, 3),
            showPageNumbers = obj.optBoolean("showPageNumbers", true),
            numeralMode = OfficeNumeralMode.fromName(obj.optString("numeralMode")),
            lockPin = obj.optString("lockPin"),
            readOnly = obj.optBoolean("readOnly"),
            blocks = blocks.ifEmpty { listOf(OfficeBlock.TextBlock()) },
            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
            lastOpenedAtMs = obj.optLong("lastOpenedAtMs", obj.optLong("updatedAtMs", System.currentTimeMillis()))
        )
    }
}
