package com.kgps.result.office

import java.util.UUID

enum class OfficePageSize(val labelBn: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    LEGAL("লিগ্যাল", 612, 1008),
    LETTER("লেটার", 612, 792);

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

enum class OfficeTextStylePreset(val labelBn: String, val fontSizeSp: Float, val bold: Boolean, val italic: Boolean, val spaceAfterDp: Float) {
    NORMAL("সাধারণ", 12.5f, false, false, 6f),
    TITLE("শিরোনাম", 20f, true, false, 8f),
    HEADING1("হেডিং ১", 16f, true, false, 6f),
    HEADING2("হেডিং ২", 14f, true, false, 5f),
    QUOTE("উদ্ধৃতি", 12f, false, true, 6f);

    companion object {
        fun fromName(raw: String?): OfficeTextStylePreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

enum class OfficeBorderStyle(val labelBn: String) {
    NONE("নেই"),
    BOX("একক বর্ডার"),
    DOUBLE("ডাবল বর্ডার"),
    LEFT_ACCENT("বামে বার");

    companion object {
        fun fromName(raw: String?): OfficeBorderStyle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class OfficeShapeType(val labelBn: String) {
    LINE("সরলরেখা"),
    RECTANGLE("আয়তক্ষেত্র"),
    CIRCLE("বৃত্ত"),
    ARROW("তীর");

    companion object {
        fun fromName(raw: String?): OfficeShapeType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: RECTANGLE
    }
}

data class OfficeComment(
    val id: String = "cm_${UUID.randomUUID().toString().take(8)}",
    val blockId: String = "",
    val text: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class OfficeCell(
    val id: String = "c_${UUID.randomUUID().toString().take(8)}",
    val rawContent: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val align: OfficeAlign = OfficeAlign.CENTER,
    val bgColorInt: Int = 0,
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
        /** Bundled Bangla/English font ID from Models.kt (e.g., "kalpurush", "nikosh", "solaiman_lipi", "noto_serif"). */
        val fontId: String = "noto_serif",
        val stylePreset: OfficeTextStylePreset = OfficeTextStylePreset.NORMAL,
        val textColorInt: Int = 0xFF1A202C.toInt(),
        val highlightColorInt: Int = 0,
        val paraShadingColorInt: Int = 0,
        val paraBorder: OfficeBorderStyle = OfficeBorderStyle.NONE,
        val align: OfficeAlign = OfficeAlign.LEFT,
        val listType: OfficeListType = OfficeListType.NONE,
        val indentLevel: Int = 0,
        val lineSpacing: Float = 1.3f,
        val spaceAfterDp: Float = 6f,
        val spans: List<OfficeTextSpan> = emptyList()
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

    data class ImageBlock(
        override val id: String = "img_${UUID.randomUUID().toString().take(8)}",
        /** Filename inside `filesDir/office_docs_v1/media/`. */
        val imageFileName: String,
        val caption: String = "",
        val widthFraction: Float = 0.55f,
        val align: OfficeAlign = OfficeAlign.CENTER,
        val isSignature: Boolean = false
    ) : OfficeBlock

    data class ShapeBlock(
        override val id: String = "sh_${UUID.randomUUID().toString().take(8)}",
        val shapeType: OfficeShapeType = OfficeShapeType.RECTANGLE,
        val strokeColorInt: Int = 0xFF1D4ED8.toInt(),
        val fillColorInt: Int = 0,
        val widthFraction: Float = 0.65f,
        val heightDp: Float = 44f,
        val align: OfficeAlign = OfficeAlign.CENTER,
        val label: String = ""
    ) : OfficeBlock

    data class PageBreakBlock(
        override val id: String = "pb_${UUID.randomUUID().toString().take(8)}"
    ) : OfficeBlock
}

data class OfficeDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "নতুন ডকুমেন্ট",
    val folderName: String = "",
    val pageSize: OfficePageSize = OfficePageSize.A4,
    val orientation: OfficeOrientation = OfficeOrientation.PORTRAIT,
    val marginMm: Int = 18,
    val headerText: String = "",
    val footerText: String = "",
    val watermarkText: String = "",
    val pageColorInt: Int = 0xFFFFFFFF.toInt(),
    val pageBorderStyle: OfficeBorderStyle = OfficeBorderStyle.NONE,
    val columnsCount: Int = 1,
    val showPageNumbers: Boolean = true,
    val numeralMode: OfficeNumeralMode = OfficeNumeralMode.BENGALI,
    val lockPin: String = "",
    val readOnly: Boolean = false,
    val blocks: List<OfficeBlock> = listOf(
        OfficeBlock.TextBlock(
            text = "ডকুমেন্টের শিরোনাম",
            fontSizeSp = 18f,
            bold = true,
            align = OfficeAlign.CENTER,
            stylePreset = OfficeTextStylePreset.TITLE,
            spaceAfterDp = 8f
        ),
        OfficeBlock.TextBlock(
            text = "এখানে ট্যাপ করে লিখুন অথবা নিচের/উপরের 'ইনসার্ট' ট্যাব থেকে ফর্মুলাসহ টেবিল, ছবি বা প্রিসেট যুক্ত করুন।",
            fontSizeSp = 12.5f
        )
    ),
    val comments: List<OfficeComment> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val lastOpenedAtMs: Long = System.currentTimeMillis()
) {
    val pageWidthPt: Int
        get() = if (orientation == OfficeOrientation.PORTRAIT) pageSize.widthPt else pageSize.heightPt

    val pageHeightPt: Int
        get() = if (orientation == OfficeOrientation.PORTRAIT) pageSize.heightPt else pageSize.widthPt

    val isLocked: Boolean
        get() = lockPin.isNotBlank()
}

data class OfficeDocVersion(
    val id: String = UUID.randomUUID().toString(),
    val savedAtMs: Long = System.currentTimeMillis(),
    val label: String = "",
    val docJson: String
)

data class OfficeQuickPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String = "সাধারণ",
    val blocks: List<OfficeBlock>
)

fun defaultTableRows(rowCount: Int = 4, colCount: Int = 3): List<List<OfficeCell>> {
    val safeRows = rowCount.coerceAtLeast(1)
    val safeCols = colCount.coerceAtLeast(1)
    return List(safeRows) { r ->
        List(safeCols) { c ->
            OfficeCell(
                rawContent = if (r == 0) "কলাম ${c + 1}" else "",
                bold = r == 0,
                align = if (c == 0 && r > 0) OfficeAlign.LEFT else OfficeAlign.CENTER,
                bgColorInt = if (r == 0) 0xFFE2F1F0.toInt() else 0
            )
        }
    }
}

object OfficePalette {
    val TEXT_COLORS = listOf(
        0xFF1A202C.toInt(),
        0xFF0F766E.toInt(),
        0xFF1D4ED8.toInt(),
        0xFFB91C1C.toInt(),
        0xFF15803D.toInt(),
        0xFF6D28D9.toInt(),
        0xFFB45309.toInt()
    )

    val HIGHLIGHT_COLORS = listOf(
        0,
        0xFFFEF08A.toInt(),
        0xFFBBF7D0.toInt(),
        0xFFBFDBFE.toInt(),
        0xFFFECACA.toInt(),
        0xFFE9D5FF.toInt()
    )

    val CELL_BG_COLORS = listOf(
        0,
        0xFFE2F1F0.toInt(),
        0xFFF1F5F9.toInt(),
        0xFFFEF9C3.toInt(),
        0xFFDCFCE7.toInt(),
        0xFFDBEAFE.toInt(),
        0xFFFEE2E2.toInt()
    )

    val PAGE_BG_COLORS = listOf(
        0xFFFFFFFF.toInt(), // Pure White
        0xFFFFFBEB.toInt(), // Warm Cream
        0xFFF0FDF4.toInt(), // Soft Mint
        0xFFEFF6FF.toInt(), // Ice Blue
        0xFFF8FAFC.toInt()  // Cool Ivory
    )

    val QUICK_SYMBOLS = listOf(
        "৳", "√", "±", "×", "÷", "≈", "≠", "≤", "≥", "°", "%", "—", "•", "✓", "✗", "★", "§", "©", "®", "→", "←", "↔", "½", "¼", "¾", "²", "³"
    )
}
