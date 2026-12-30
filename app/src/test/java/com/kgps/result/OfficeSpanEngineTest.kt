package com.kgps.result

import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeDocJsonCodec
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeEditorEngine
import com.kgps.result.office.OfficeSpanEngine
import com.kgps.result.office.OfficeSpanToggle
import com.kgps.result.office.OfficeTextSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficeSpanEngineTest {

    @Test
    fun toggleBoldAndItalicMergeCleanly() {
        val text = "সরকারি প্রাথমিক বিদ্যালয়"
        var spans = emptyList<OfficeTextSpan>()
        // Bold "প্রাথমিক"
        val start = text.indexOf("প্রাথমিক")
        val end = start + "প্রাথমিক".length
        spans = OfficeSpanEngine.applyToggle(spans, text.length, start, end, OfficeSpanToggle.BOLD, baseValue = false)
        assertEquals(1, spans.size)
        assertEquals(true, spans[0].bold)

        // Italic overlapping part of the word splits cleanly into non-overlapping normalized spans
        spans = OfficeSpanEngine.applyToggle(spans, text.length, start + 2, end + 3, OfficeSpanToggle.ITALIC, baseValue = false)
        assertEquals(3, spans.size)
        assertEquals(true, spans[0].bold)
        assertNull(spans[0].italic)
        assertEquals(true, spans[1].bold)
        assertEquals(true, spans[1].italic)
        assertNull(spans[2].bold)
        assertEquals(true, spans[2].italic)

        // Toggling bold off across entire first word removes bold only
        spans = OfficeSpanEngine.applyToggle(spans, text.length, start, end, OfficeSpanToggle.BOLD, baseValue = false)
        assertTrue(spans.none { it.bold == true })
    }

    @Test
    fun adjustSpansShiftsProperlyForBengaliTypingAndDeletion() {
        val oldText = "আমাদের বিদ্যালয়ের নাম"
        val target = "বিদ্যালয়ের"
        val s = oldText.indexOf(target)
        val e = s + target.length
        val initial = listOf(OfficeTextSpan(s, e, bold = true, textColorInt = 0xFFB91C1C.toInt()))

        // Insert prefix before the styled word
        val inserted = "নতুন $oldText"
        val afterInsert = OfficeSpanEngine.adjustSpansOnEdit(initial, oldText, inserted)
        assertEquals(1, afterInsert.size)
        assertEquals(target, inserted.substring(afterInsert[0].start, afterInsert[0].end))

        // Clear range inside the word
        val cleared = OfficeSpanEngine.clearRange(afterInsert, inserted.length, afterInsert[0].start, afterInsert[0].end)
        assertTrue(cleared.isEmpty())
    }

    @Test
    fun jsonCodecRoundTripsInlineSpansAndHyperlink() {
        val text = "ওয়েবসাইট ভিজিট করুন"
        val span = OfficeTextSpan(
            start = 0,
            end = 9,
            bold = true,
            underline = true,
            textColorInt = 0xFF1D4ED8.toInt(),
            highlightColorInt = 0xFFFEF08A.toInt(),
            fontId = "kalpurush",
            fontSizeSp = 15f,
            hyperlinkUrl = "https://example.org"
        )
        val doc = OfficeDocument(
            title = "স্প্যান টেস্ট",
            blocks = listOf(OfficeBlock.TextBlock(text = text, spans = listOf(span)))
        )
        val encoded = OfficeDocJsonCodec.docToJson(doc)
        val decoded = OfficeDocJsonCodec.docFromJson(encoded)
        val tb = decoded.blocks.first() as OfficeBlock.TextBlock
        assertEquals(1, tb.spans.size)
        val out = tb.spans.first()
        assertEquals(0, out.start)
        assertEquals(9, out.end)
        assertEquals(true, out.bold)
        assertEquals("kalpurush", out.fontId)
        assertEquals("https://example.org", out.hyperlinkUrl)
    }

    @Test
    fun computeStatsCountsBengaliWordsAndParagraphs() {
        val doc = OfficeDocument(
            title = "টেস্ট",
            blocks = listOf(
                OfficeBlock.TextBlock(text = "এক দুই তিন"),
                OfficeBlock.TextBlock(text = "চার পাঁচ")
            )
        )
        val stats = OfficeEditorEngine.computeStats(doc)
        assertEquals(5, stats.words)
        assertEquals(2, stats.paragraphs)
        assertEquals(0, stats.tables)
        assertFalse(stats.estimatedPages < 1)
    }
}
