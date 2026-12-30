package com.kgps.result.office

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * Converts an [OfficeBlock.TextBlock]'s inline [OfficeTextSpan] ranges into a
 * Jetpack Compose [AnnotatedString] with safe UTF-16 boundary clamping.
 */
fun buildOfficeAnnotatedString(
    block: OfficeBlock.TextBlock,
    zoom: Float
): AnnotatedString {
    val text = block.text
    val safeSpans = OfficeSpanEngine.clampAndNormalize(block.spans, text.length)
    if (safeSpans.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        safeSpans.forEach { span ->
            val isLink = !span.hyperlinkUrl.isNullOrBlank()
            val showUnderline = span.underline ?: (isLink || block.underline)
            val showStrike = span.strikethrough ?: block.strikethrough
            val decoration = when {
                showUnderline && showStrike -> TextDecoration.combine(
                    listOf(TextDecoration.Underline, TextDecoration.LineThrough)
                )
                showUnderline -> TextDecoration.Underline
                showStrike -> TextDecoration.LineThrough
                else -> TextDecoration.None
            }
            val color = when {
                span.textColorInt != null -> Color(span.textColorInt)
                isLink -> Color(0xFF1D4ED8)
                else -> Color.Unspecified
            }
            val bg = when {
                span.highlightColorInt == null -> Color.Unspecified
                span.highlightColorInt == 0 -> Color.Transparent
                else -> Color(span.highlightColorInt)
            }
            addStyle(
                style = SpanStyle(
                    color = color,
                    background = bg,
                    fontSize = span.fontSizeSp?.let { (it * zoom).sp } ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                    fontFamily = span.fontId?.let { OfficeFontHelper.getComposeFontFamily(it) },
                    fontWeight = span.bold?.let { if (it) FontWeight.Bold else FontWeight.Normal },
                    fontStyle = span.italic?.let { if (it) FontStyle.Italic else FontStyle.Normal },
                    textDecoration = decoration
                ),
                start = span.start,
                end = span.end
            )
        }
    }
}
