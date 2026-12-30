package com.kgps.result.office

/**
 * Character-range inline formatting span inside an [OfficeBlock.TextBlock].
 * Indices [start] (inclusive) and [end] (exclusive) are UTF-16 code-unit offsets
 * matching Jetpack Compose `TextFieldValue.selection` and `AnnotatedString`.
 * Nullable fields mean "inherit from parent TextBlock style".
 */
data class OfficeTextSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean? = null,
    val italic: Boolean? = null,
    val underline: Boolean? = null,
    val strikethrough: Boolean? = null,
    val textColorInt: Int? = null,
    val highlightColorInt: Int? = null,
    val fontId: String? = null,
    val fontSizeSp: Float? = null,
    val hyperlinkUrl: String? = null
) {
    val isEmptyStyle: Boolean
        get() = bold == null &&
            italic == null &&
            underline == null &&
            strikethrough == null &&
            textColorInt == null &&
            highlightColorInt == null &&
            fontId == null &&
            fontSizeSp == null &&
            hyperlinkUrl.isNullOrBlank()
}

enum class OfficeSpanToggle { BOLD, ITALIC, UNDERLINE, STRIKETHROUGH }

data class OfficeInlineStyleState(
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val strikethrough: Boolean,
    val textColorInt: Int,
    val highlightColorInt: Int,
    val fontId: String,
    val fontSizeSp: Float,
    val hyperlinkUrl: String?
)

/**
 * Pure-Kotlin range engine for per-word / inline rich-text formatting.
 * Handles safe clamping, range splitting/merging, toggle logic, and span
 * shifting during Bengali/English typing edits.
 */
object OfficeSpanEngine {

    fun clampAndNormalize(spans: List<OfficeTextSpan>, textLength: Int): List<OfficeTextSpan> {
        if (textLength <= 0 || spans.isEmpty()) return emptyList()
        val cleaned = spans.mapNotNull { s ->
            val st = s.start.coerceIn(0, textLength)
            val en = s.end.coerceIn(0, textLength)
            if (en <= st || s.isEmptyStyle) null
            else s.copy(start = st, end = en, hyperlinkUrl = s.hyperlinkUrl?.trim()?.takeIf { it.isNotEmpty() })
        }
        return flattenAndMerge(cleaned)
    }

    /** Toggles Bold/Italic/Underline/Strikethrough over [rawStart]..[rawEnd). */
    fun applyToggle(
        spans: List<OfficeTextSpan>,
        textLength: Int,
        rawStart: Int,
        rawEnd: Int,
        toggle: OfficeSpanToggle,
        baseValue: Boolean
    ): List<OfficeTextSpan> {
        val start = minOf(rawStart, rawEnd).coerceIn(0, textLength)
        val end = maxOf(rawStart, rawEnd).coerceIn(0, textLength)
        if (end <= start) return clampAndNormalize(spans, textLength)

        val currentAllOn = isToggleFullyOn(spans, textLength, start, end, toggle, baseValue)
        val target = !currentAllOn
        return applyPatch(spans, textLength, start, end) { s ->
            when (toggle) {
                OfficeSpanToggle.BOLD -> s.copy(bold = target)
                OfficeSpanToggle.ITALIC -> s.copy(italic = target)
                OfficeSpanToggle.UNDERLINE -> s.copy(underline = target)
                OfficeSpanToggle.STRIKETHROUGH -> s.copy(strikethrough = target)
            }
        }
    }

    fun applyStyle(
        spans: List<OfficeTextSpan>,
        textLength: Int,
        rawStart: Int,
        rawEnd: Int,
        textColorInt: Int? = null,
        highlightColorInt: Int? = null,
        fontId: String? = null,
        fontSizeSp: Float? = null,
        hyperlinkUrl: String? = null,
        clearHighlight: Boolean = false
    ): List<OfficeTextSpan> {
        val start = minOf(rawStart, rawEnd).coerceIn(0, textLength)
        val end = maxOf(rawStart, rawEnd).coerceIn(0, textLength)
        if (end <= start) return clampAndNormalize(spans, textLength)
        return applyPatch(spans, textLength, start, end) { s ->
            s.copy(
                textColorInt = textColorInt ?: s.textColorInt,
                highlightColorInt = if (clearHighlight) 0 else (highlightColorInt ?: s.highlightColorInt),
                fontId = fontId ?: s.fontId,
                fontSizeSp = fontSizeSp?.coerceIn(8f, 48f) ?: s.fontSizeSp,
                hyperlinkUrl = hyperlinkUrl?.trim()?.takeIf { it.isNotEmpty() } ?: s.hyperlinkUrl
            )
        }
    }

    fun clearRange(
        spans: List<OfficeTextSpan>,
        textLength: Int,
        rawStart: Int,
        rawEnd: Int
    ): List<OfficeTextSpan> {
        val start = minOf(rawStart, rawEnd).coerceIn(0, textLength)
        val end = maxOf(rawStart, rawEnd).coerceIn(0, textLength)
        if (end <= start) return clampAndNormalize(spans, textLength)
        val base = clampAndNormalize(spans, textLength)
        return flattenAndMerge(
            buildList {
                for (s in base) {
                    if (s.end <= start || s.start >= end) {
                        add(s)
                    } else {
                        if (s.start < start) add(s.copy(end = start))
                        if (s.end > end) add(s.copy(start = end))
                    }
                }
            }
        )
    }

    /**
     * Adjusts span offsets after a single edit replacing a contiguous slice of [oldText]
     * with a slice of [newText]. Preserves Bengali conjuncts cleanly at UTF-16 boundaries.
     */
    fun adjustSpansOnEdit(
        spans: List<OfficeTextSpan>,
        oldText: String,
        newText: String
    ): List<OfficeTextSpan> {
        if (spans.isEmpty() || oldText == newText) return clampAndNormalize(spans, newText.length)
        val oldLen = oldText.length
        val newLen = newText.length
        var prefix = 0
        val minLen = minOf(oldLen, newLen)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
        var oldSuffix = oldLen
        var newSuffix = newLen
        while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
            oldSuffix--
            newSuffix--
        }
        val delta = newLen - oldLen
        val shifted = spans.mapNotNull { s ->
            when {
                // Entirely before the edited slice
                s.end <= prefix -> s
                // Entirely after the edited slice
                s.start >= oldSuffix -> s.copy(start = s.start + delta, end = s.end + delta)
                // Edit happened strictly inside the span -> expand/shrink right edge
                s.start <= prefix && s.end >= oldSuffix -> {
                    val nextEnd = (s.end + delta).coerceAtLeast(s.start)
                    if (nextEnd <= s.start) null else s.copy(end = nextEnd)
                }
                // Span was strictly inside deleted/replaced region
                s.start >= prefix && s.end <= oldSuffix -> null
                // Overlap on the left of the edit
                s.start < prefix && s.end <= oldSuffix -> {
                    if (prefix <= s.start) null else s.copy(end = prefix)
                }
                // Overlap on the right of the edit
                else -> {
                    val nextStart = newSuffix
                    val nextEnd = s.end + delta
                    if (nextEnd <= nextStart) null else s.copy(start = nextStart, end = nextEnd)
                }
            }
        }
        return clampAndNormalize(shifted, newLen)
    }

    /** Computes effective style at the selection start (or caret) for toolbar active state. */
    fun activeStyleAt(
        block: OfficeBlock.TextBlock,
        selStart: Int,
        selEnd: Int
    ): OfficeInlineStyleState {
        val len = block.text.length
        val probe = minOf(selStart, selEnd).coerceIn(0, len)
        val hit = clampAndNormalize(block.spans, len).firstOrNull {
            if (selStart != selEnd) it.start <= probe && it.end > probe
            else (it.start <= probe && it.end >= probe && probe > 0)
        }
        return OfficeInlineStyleState(
            bold = hit?.bold ?: block.bold,
            italic = hit?.italic ?: block.italic,
            underline = hit?.underline ?: block.underline,
            strikethrough = hit?.strikethrough ?: block.strikethrough,
            textColorInt = hit?.textColorInt ?: block.textColorInt,
            highlightColorInt = hit?.highlightColorInt ?: block.highlightColorInt,
            fontId = hit?.fontId ?: block.fontId,
            fontSizeSp = hit?.fontSizeSp ?: block.fontSizeSp,
            hyperlinkUrl = hit?.hyperlinkUrl
        )
    }

    private fun isToggleFullyOn(
        spans: List<OfficeTextSpan>,
        textLength: Int,
        start: Int,
        end: Int,
        toggle: OfficeSpanToggle,
        baseValue: Boolean
    ): Boolean {
        val norm = clampAndNormalize(spans, textLength)
        val points = sortedSetOf(start, end).apply {
            for (s in norm) {
                if (s.start in start..end) add(s.start)
                if (s.end in start..end) add(s.end)
            }
        }.toList()
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (b <= a) continue
            val covering = norm.firstOrNull { it.start <= a && it.end >= b }
            val isOn = when (toggle) {
                OfficeSpanToggle.BOLD -> covering?.bold ?: baseValue
                OfficeSpanToggle.ITALIC -> covering?.italic ?: baseValue
                OfficeSpanToggle.UNDERLINE -> covering?.underline ?: baseValue
                OfficeSpanToggle.STRIKETHROUGH -> covering?.strikethrough ?: baseValue
            }
            if (!isOn) return false
        }
        return true
    }

    private fun applyPatch(
        spans: List<OfficeTextSpan>,
        textLength: Int,
        start: Int,
        end: Int,
        patch: (OfficeTextSpan) -> OfficeTextSpan
    ): List<OfficeTextSpan> {
        val norm = clampAndNormalize(spans, textLength)
        val boundaries = sortedSetOf(start, end).apply {
            for (s in norm) {
                add(s.start)
                add(s.end)
            }
        }.toList()
        val rebuilt = buildList {
            for (i in 0 until boundaries.size - 1) {
                val a = boundaries[i]
                val b = boundaries[i + 1]
                if (b <= a) continue
                val existing = norm.firstOrNull { it.start <= a && it.end >= b }
                val inRange = a >= start && b <= end
                val next = when {
                    inRange && existing != null -> patch(existing.copy(start = a, end = b))
                    inRange -> patch(OfficeTextSpan(start = a, end = b))
                    existing != null -> existing.copy(start = a, end = b)
                    else -> null
                }
                if (next != null && !next.isEmptyStyle) add(next)
            }
        }
        return flattenAndMerge(rebuilt)
    }

    private fun flattenAndMerge(spans: List<OfficeTextSpan>): List<OfficeTextSpan> {
        if (spans.isEmpty()) return emptyList()
        val points = sortedSetOf<Int>().apply {
            for (s in spans) {
                if (s.end > s.start) {
                    add(s.start)
                    add(s.end)
                }
            }
        }.toList()
        if (points.size < 2) return emptyList()

        val result = mutableListOf<OfficeTextSpan>()
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (b <= a) continue
            // Later spans win on overlapping attributes
            var merged: OfficeTextSpan? = null
            for (s in spans) {
                if (s.start <= a && s.end >= b) {
                    merged = if (merged == null) {
                        s.copy(start = a, end = b)
                    } else {
                        merged.copy(
                            bold = s.bold ?: merged.bold,
                            italic = s.italic ?: merged.italic,
                            underline = s.underline ?: merged.underline,
                            strikethrough = s.strikethrough ?: merged.strikethrough,
                            textColorInt = s.textColorInt ?: merged.textColorInt,
                            highlightColorInt = s.highlightColorInt ?: merged.highlightColorInt,
                            fontId = s.fontId ?: merged.fontId,
                            fontSizeSp = s.fontSizeSp ?: merged.fontSizeSp,
                            hyperlinkUrl = s.hyperlinkUrl ?: merged.hyperlinkUrl
                        )
                    }
                }
            }
            if (merged != null && !merged.isEmptyStyle) {
                val prev = result.lastOrNull()
                if (prev != null && prev.end == merged.start && prev.sameStyle(merged)) {
                    result[result.lastIndex] = prev.copy(end = merged.end)
                } else {
                    result.add(merged)
                }
            }
        }
        return result
    }

    private fun OfficeTextSpan.sameStyle(other: OfficeTextSpan): Boolean =
        bold == other.bold &&
            italic == other.italic &&
            underline == other.underline &&
            strikethrough == other.strikethrough &&
            textColorInt == other.textColorInt &&
            highlightColorInt == other.highlightColorInt &&
            fontId == other.fontId &&
            fontSizeSp == other.fontSizeSp &&
            hyperlinkUrl == other.hyperlinkUrl
}
