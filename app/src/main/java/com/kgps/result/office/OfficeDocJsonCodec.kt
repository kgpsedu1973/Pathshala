package com.kgps.result.office

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Pure JSON encoder/decoder for [OfficeDocument], [OfficeBlock], [OfficeCell],
 * and inline [OfficeTextSpan] ranges. Separated from file I/O for easy maintenance.
 */
object OfficeDocJsonCodec {

    fun spanToJson(span: OfficeTextSpan): JSONObject = JSONObject().apply {
        put("start", span.start)
        put("end", span.end)
        span.bold?.let { put("bold", it) }
        span.italic?.let { put("italic", it) }
        span.underline?.let { put("underline", it) }
        span.strikethrough?.let { put("strikethrough", it) }
        span.textColorInt?.let { put("fg", it) }
        span.highlightColorInt?.let { put("bg", it) }
        span.fontId?.let { put("fontId", it) }
        span.fontSizeSp?.let { put("size", it.toDouble()) }
        span.hyperlinkUrl?.let { put("link", it) }
    }

    fun spanFromJson(obj: JSONObject): OfficeTextSpan = OfficeTextSpan(
        start = obj.optInt("start", 0),
        end = obj.optInt("end", 0),
        bold = if (obj.has("bold")) obj.optBoolean("bold") else null,
        italic = if (obj.has("italic")) obj.optBoolean("italic") else null,
        underline = if (obj.has("underline")) obj.optBoolean("underline") else null,
        strikethrough = if (obj.has("strikethrough")) obj.optBoolean("strikethrough") else null,
        textColorInt = if (obj.has("fg")) obj.optInt("fg") else null,
        highlightColorInt = if (obj.has("bg")) obj.optInt("bg") else null,
        fontId = obj.optString("fontId").takeIf { it.isNotBlank() },
        fontSizeSp = if (obj.has("size")) obj.optDouble("size", 13.0).toFloat() else null,
        hyperlinkUrl = obj.optString("link").takeIf { it.isNotBlank() }
    )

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
            if (block.spans.isNotEmpty()) {
                val sArr = JSONArray()
                block.spans.forEach { sArr.put(spanToJson(it)) }
                put("spans", sArr)
            }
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
        is OfficeBlock.ShapeBlock -> JSONObject().apply {
            put("type", "shape")
            put("id", block.id)
            put("shapeType", block.shapeType.name)
            put("strokeColorInt", block.strokeColorInt)
            put("fillColorInt", block.fillColorInt)
            put("widthFraction", block.widthFraction.toDouble())
            put("heightDp", block.heightDp.toDouble())
            put("align", block.align.name)
            put("label", block.label)
        }
        is OfficeBlock.PageBreakBlock -> JSONObject().apply {
            put("type", "page_break")
            put("id", block.id)
        }
    }

    fun blockFromJson(b: JSONObject): OfficeBlock? = when (b.optString("type")) {
        "text" -> {
            val text = b.optString("text")
            val spansArr = b.optJSONArray("spans")
            val rawSpans = if (spansArr != null) {
                buildList {
                    for (i in 0 until spansArr.length()) {
                        spansArr.optJSONObject(i)?.let { add(spanFromJson(it)) }
                    }
                }
            } else emptyList()
            OfficeBlock.TextBlock(
                id = b.optString("id").ifBlank { "t_${UUID.randomUUID().toString().take(8)}" },
                text = text,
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
                spaceAfterDp = b.optDouble("spaceAfterDp", 6.0).toFloat(),
                spans = OfficeSpanEngine.clampAndNormalize(rawSpans, text.length)
            )
        }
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
        "shape" -> OfficeBlock.ShapeBlock(
            id = b.optString("id").ifBlank { "sh_${UUID.randomUUID().toString().take(8)}" },
            shapeType = OfficeShapeType.fromName(b.optString("shapeType")),
            strokeColorInt = b.optInt("strokeColorInt", 0xFF1D4ED8.toInt()),
            fillColorInt = b.optInt("fillColorInt", 0),
            widthFraction = b.optDouble("widthFraction", 0.65).toFloat().coerceIn(0.2f, 1f),
            heightDp = b.optDouble("heightDp", 44.0).toFloat().coerceIn(12f, 220f),
            align = OfficeAlign.fromName(b.optString("align")),
            label = b.optString("label")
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
        if (doc.comments.isNotEmpty()) {
            val cArr = JSONArray()
            doc.comments.forEach { cm ->
                cArr.put(
                    JSONObject().apply {
                        put("id", cm.id)
                        put("blockId", cm.blockId)
                        put("text", cm.text)
                        put("createdAtMs", cm.createdAtMs)
                    }
                )
            }
            put("comments", cArr)
        }
    }

    fun docFromJson(obj: JSONObject): OfficeDocument {
        val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
        val blocks = buildList {
            for (i in 0 until blocksArr.length()) {
                blocksArr.optJSONObject(i)?.let { blockFromJson(it)?.let(::add) }
            }
        }
        val commentsArr = obj.optJSONArray("comments")
        val comments = if (commentsArr != null) {
            buildList {
                for (i in 0 until commentsArr.length()) {
                    val o = commentsArr.optJSONObject(i) ?: continue
                    val txt = o.optString("text").trim()
                    if (txt.isNotEmpty()) {
                        add(
                            OfficeComment(
                                id = o.optString("id").ifBlank { "cm_${UUID.randomUUID().toString().take(8)}" },
                                blockId = o.optString("blockId"),
                                text = txt,
                                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        } else emptyList()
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
            comments = comments,
            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
            lastOpenedAtMs = obj.optLong("lastOpenedAtMs", obj.optLong("updatedAtMs", System.currentTimeMillis()))
        )
    }
}
