package com.kgps.result.office

import java.util.UUID

enum class OfficePageSize(val labelBn: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    LEGAL("লিগ্যাল", 612, 1008);

    companion object {
        fun fromName(raw: String?): OfficePageSize =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: A4
    }
}

enum class OfficeOrientation(val labelBn: String) {
    PORTRAIT("লম্বা"),
    LANDSCAPE("আড়াআড়ি");

    companion object {
        fun fromName(raw: String?): OfficeOrientation =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PORTRAIT
    }
}

enum class OfficeAlign(val labelBn: String) {
    LEFT("বামে"),
    CENTER("মাঝে"),
    RIGHT("ডানে"),
    JUSTIFY("সমান");

    companion object {
        fun fromName(raw: String?): OfficeAlign =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LEFT
    }
}

enum class OfficeListType(val labelBn: String) {
    NONE("সাধারণ"),
    BULLET("বুলেট"),
    NUMBERED("নাম্বার");

    companion object {
        fun fromName(raw: String?): OfficeListType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class OfficeNumeralMode(val labelBn: String) {
    BENGALI("বাংলা (১২৩)"),
    ENGLISH("ইংরেজি (123)");

    companion object {
        fun fromName(raw: String?): OfficeNumeralMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BENGALI
    }
}

enum class OfficeMarginPreset(val labelBn: String, val marginMm: Int) {
    NARROW("সরু", 10),
    NORMAL("স্বাভাবিক", 18),
    WIDE("চওড়া", 26);
}

enum class OfficeFontFamily(val labelBn: String, val shortLabel: String) {
    DEFAULT("সাধারণ", "Default"),
    SANS("স্যান্স", "Sans"),
    SERIF("সেরিফ", "Serif"),
    MONO("মোনো", "Mono");

    companion object {
        fun fromName(raw: String?): OfficeFontFamily =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

data class OfficeCell(
    val id: String = "c_${UUID.randomUUID().toString().take(8)}",
    /** Plain text or an Excel-style formula beginning with '=' (e.g. '=SUM(B2:B5)'). */
    val rawContent: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val align: OfficeAlign = OfficeAlign.CENTER,
    val bgColorInt: Int = 0, // 0 = transparent / default
    val textColorInt: Int = 0xFF1A202C.toInt(),
    val colSpan: Int = 1
) {
    val isFormula: Boolean
        get() = rawContent.trimStart().startsWith("=")
}

sealed interface OfficeBlock {
    val id: String

    data class TextBlock(
        override val id: String = "t_${UUID.randomUUID().toString().take(8)}",
        val text: String = "",
        val fontSizeSp: Float = 13f,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strikethrough: Boolean = false,
        val subscript: Boolean = false,
        val superscript: Boolean = false,
        val fontFamily: OfficeFontFamily = OfficeFontFamily.DEFAULT,
        val textColorInt: Int = 0xFF1A202C.toInt(),
        val highlightColorInt: Int = 0, // 0 = none
        val align: OfficeAlign = OfficeAlign.LEFT,
        val listType: OfficeListType = OfficeListType.NONE,
        val indentLevel: Int = 0,
        val lineSpacing: Float = 1.3f,
        val spaceAfterDp: Float = 6f
    ) : OfficeBlock

    data class TableBlock(
        override val id: String = "tb_${UUID.randomUUID().toString().take(8)}",
        val rows: List<List<OfficeCell>> = defaultTableRows(),
        val columnWeights: List<Float> = listOf(1f, 1f, 1f),
        val showBorders: Boolean = true,
        val headerRowShaded: Boolean = true,
        val borderColorInt: Int = 0xFF94A3B8.toInt(),
        val fontSizeSp: Float = 11.5f
    ) : OfficeBlock {
        val rowCount: Int get() = rows.size
        val colCount: Int get() = rows.maxOfOrNull { it.size } ?: 0
    }

    data class PageBreakBlock(
        override val id: String = "pb_${UUID.randomUUID().toString().take(8)}"
    ) : OfficeBlock
}

data class OfficeDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "নতুন ডকুমেন্ট",
    val pageSize: OfficePageSize = OfficePageSize.A4,
    val orientation: OfficeOrientation = OfficeOrientation.PORTRAIT,
    val marginMm: Int = 18,
    val headerText: String = "",
    val footerText: String = "",
    val showPageNumbers: Boolean = true,
    val numeralMode: OfficeNumeralMode = OfficeNumeralMode.BENGALI,
    val blocks: List<OfficeBlock> = listOf(
        OfficeBlock.TextBlock(
            text = "ডকুমেন্টের শিরোনাম",
            fontSizeSp = 18f,
            bold = true,
            align = OfficeAlign.CENTER,
            spaceAfterDp = 8f
        ),
        OfficeBlock.TextBlock(
            text = "এখানে ট্যাপ করে লিখুন অথবা নিচের 'ইনসার্ট' ট্যাব থেকে ফর্মুলাসহ টেবিল যুক্ত করুন।",
            fontSizeSp = 12.5f
        )
    ),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val pageWidthPt: Int
        get() = if (orientation == OfficeOrientation.PORTRAIT) pageSize.widthPt else pageSize.heightPt

    val pageHeightPt: Int
        get() = if (orientation == OfficeOrientation.PORTRAIT) pageSize.heightPt else pageSize.widthPt
}

fun defaultTableRows(rowCount: Int = 4, colCount: Int = 3): List<List<OfficeCell>> {
    val safeRows = rowCount.coerceAtLeast(1)
    val safeCols = colCount.coerceAtLeast(1)
    return List(safeRows) { r ->
        List(safeCols) { c ->
            OfficeCell(
                rawContent = when {
                    r == 0 -> "কলাম ${c + 1}"
                    else -> ""
                },
                bold = r == 0,
                align = if (c == 0 && r > 0) OfficeAlign.LEFT else OfficeAlign.CENTER,
                bgColorInt = if (r == 0) 0xFFE2F1F0.toInt() else 0
            )
        }
    }
}

object OfficePalette {
    val TEXT_COLORS = listOf(
        0xFF1A202C.toInt(), // Charcoal
        0xFF0F766E.toInt(), // Teal Dark
        0xFF1D4ED8.toInt(), // Royal Blue
        0xFFB91C1C.toInt(), // Deep Red
        0xFF15803D.toInt(), // Forest Green
        0xFF6D28D9.toInt(), // Violet
        0xFFB45309.toInt()  // Amber
    )

    val HIGHLIGHT_COLORS = listOf(
        0,                  // None
        0xFFFEF08A.toInt(), // Soft Yellow
        0xFFBBF7D0.toInt(), // Mint
        0xFFBFDBFE.toInt(), // Sky
        0xFFFECACA.toInt(), // Soft Red
        0xFFE9D5FF.toInt()  // Lavender
    )

    val CELL_BG_COLORS = listOf(
        0,                  // Clear
        0xFFE2F1F0.toInt(), // Soft Teal
        0xFFF1F5F9.toInt(), // Slate Tint
        0xFFFEF9C3.toInt(), // Soft Yellow
        0xFFDCFCE7.toInt(), // Soft Green
        0xFFDBEAFE.toInt(), // Soft Blue
        0xFFFEE2E2.toInt()  // Soft Red
    )
}
