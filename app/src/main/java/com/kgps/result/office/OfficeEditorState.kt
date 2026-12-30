package com.kgps.result.office

/** Currently focused cell inside an [OfficeBlock.TableBlock]. */
data class SelectedTableCell(
    val tableId: String,
    val rowIdx: Int,
    val colIdx: Int
)

/** Snapshot used by the Format Painter (Copy/Paste Format). */
data class CopiedTextStyle(
    val fontSizeSp: Float,
    val fontFamily: OfficeFontFamily,
    val fontId: String,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val strikethrough: Boolean,
    val subscript: Boolean,
    val superscript: Boolean,
    val textColorInt: Int,
    val highlightColorInt: Int,
    val align: OfficeAlign,
    val lineSpacing: Float
)

/** Document statistics for Word Count & File Information screens. */
data class OfficeDocStats(
    val words: Int,
    val charsWithSpaces: Int,
    val charsNoSpaces: Int,
    val paragraphs: Int,
    val tables: Int,
    val images: Int,
    val estimatedPages: Int
)

/** Pure-Kotlin utilities for Office Studio editing, statistics, and text transforms. */
object OfficeEditorEngine {

    fun computeStats(doc: OfficeDocument): OfficeDocStats {
        var words = 0
        var chars = 0
        var charsNoSpace = 0
        var paragraphs = 0
        var tables = 0
        var images = 0
        var pageBreaks = 0

        doc.blocks.forEach { b ->
            when (b) {
                is OfficeBlock.TextBlock -> {
                    paragraphs++
                    val t = b.text
                    chars += t.length
                    charsNoSpace += t.count { !it.isWhitespace() }
                    words += t.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                }
                is OfficeBlock.TableBlock -> {
                    tables++
                    b.rows.flatten().forEach { c ->
                        val t = c.rawContent
                        chars += t.length
                        charsNoSpace += t.count { !it.isWhitespace() }
                        words += t.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                    }
                }
                is OfficeBlock.ImageBlock -> images++
                is OfficeBlock.ShapeBlock -> Unit
                is OfficeBlock.PageBreakBlock -> pageBreaks++
            }
        }
        val estimatedPages = (pageBreaks + 1).coerceAtLeast(1) + (words / 380)
        return OfficeDocStats(
            words = words,
            charsWithSpaces = chars,
            charsNoSpaces = charsNoSpace,
            paragraphs = paragraphs,
            tables = tables,
            images = images,
            estimatedPages = estimatedPages
        )
    }

    fun mapCell(
        rows: List<List<OfficeCell>>,
        rowIdx: Int,
        colIdx: Int,
        transform: (OfficeCell) -> OfficeCell
    ): List<List<OfficeCell>> = rows.mapIndexed { r, row ->
        if (r != rowIdx) row
        else row.mapIndexed { c, cell -> if (c == colIdx) transform(cell) else cell }
    }

    fun cycleTextCase(text: String): String = when {
        text.isBlank() -> text
        text == text.uppercase() -> text.lowercase()
        text == text.lowercase() -> text.split(" ").joinToString(" ") { w ->
            w.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
        else -> text.uppercase()
    }

    fun applyTextUpdate(block: OfficeBlock.TextBlock, newText: String): OfficeBlock.TextBlock {
        if (newText == block.text) return block
        val nextSpans = OfficeSpanEngine.adjustSpansOnEdit(block.spans, block.text, newText)
        return block.copy(text = newText, spans = nextSpans)
    }
}
