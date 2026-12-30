package com.kgps.result

import com.kgps.result.office.OfficeAlign
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeCell
import com.kgps.result.office.OfficeComment
import com.kgps.result.office.OfficeDocJsonCodec
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeDocxXml
import com.kgps.result.office.OfficeShapeType
import com.kgps.result.office.OfficeTextSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class OfficeDocxRoundTripTest {

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return entries
    }

    @Test
    fun docxPackageContainsExpectedOpenXmlPartsAndMedia() {
        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val doc = OfficeDocument(
            title = "বিদ্যালয় নোটিশ",
            headerText = "সরকারি প্রাথমিক বিদ্যালয়",
            footerText = "প্রধান শিক্ষক",
            blocks = listOf(
                OfficeBlock.TextBlock(
                    text = "বিস্তারিত দেখুন অফিসিয়াল ওয়েবসাইটে",
                    align = OfficeAlign.CENTER,
                    spans = listOf(
                        OfficeTextSpan(start = 0, end = 9, bold = true, textColorInt = 0xFFB91C1C.toInt()),
                        OfficeTextSpan(start = 16, end = 24, underline = true, hyperlinkUrl = "https://example.edu.bd")
                    )
                ),
                OfficeBlock.ImageBlock(imageFileName = "logo.png", widthFraction = 0.5f),
                OfficeBlock.TableBlock(
                    rows = listOf(
                        listOf(OfficeCell(rawContent = "শ্রেণি", bold = true), OfficeCell(rawContent = "সংখ্যা", bold = true)),
                        listOf(OfficeCell(rawContent = "প্রথম"), OfficeCell(rawContent = "৪৫"))
                    )
                )
            )
        )

        val docxBytes = OfficeDocxXml.exportDocxBytes(doc) { name ->
            if (name == "logo.png") fakePng else null
        }
        val entries = readZipEntries(docxBytes)

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("word/document.xml"))
        assertTrue(entries.containsKey("word/_rels/document.xml.rels"))
        assertTrue(entries.containsKey("word/header1.xml"))
        assertTrue(entries.containsKey("word/footer1.xml"))
        assertTrue(entries.containsKey("word/media/image1.png"))

        val docXml = entries.getValue("word/document.xml").toString(Charsets.UTF_8)
        assertTrue(docXml.contains("<w:hyperlink"))
        assertTrue(docXml.contains("w:color w:val=\"B91C1C\""))
        assertTrue(docXml.contains("<w:tbl>"))
        assertTrue(docXml.contains("<a:blip"))

        val relsXml = entries.getValue("word/_rels/document.xml.rels").toString(Charsets.UTF_8)
        assertTrue(relsXml.contains("https://example.edu.bd"))
        assertTrue(relsXml.contains("media/image1.png"))
    }

    @Test
    fun docxInlineSpansAndTableRoundTrip() {
        val text = "বাংলাদেশ এবং Example লিংক"
        val doc = OfficeDocument(
            title = "রাউন্ড ট্রিপ",
            blocks = listOf(
                OfficeBlock.TextBlock(
                    text = text,
                    spans = listOf(
                        OfficeTextSpan(start = 0, end = 8, bold = true, italic = true, textColorInt = 0xFF1D4ED8.toInt()),
                        OfficeTextSpan(start = 13, end = 20, underline = true, hyperlinkUrl = "https://example.org")
                    )
                ),
                OfficeBlock.TableBlock(
                    rows = listOf(
                        listOf(OfficeCell(rawContent = "নাম", bold = true), OfficeCell(rawContent = "রোল", bold = true)),
                        listOf(OfficeCell(rawContent = "রাফি"), OfficeCell(rawContent = "০১"))
                    )
                )
            )
        )

        val bytes = OfficeDocxXml.exportDocxBytes(doc)
        val parsed = OfficeDocxXml.parseDocxBlocks(bytes)

        assertEquals(2, parsed.size)
        val tb = parsed[0] as OfficeBlock.TextBlock
        assertEquals(text, tb.text)
        assertTrue(tb.spans.any { it.bold == true && it.italic == true && it.textColorInt == 0xFF1D4ED8.toInt() })
        assertTrue(tb.spans.any { it.hyperlinkUrl == "https://example.org" })

        val tbl = parsed[1] as OfficeBlock.TableBlock
        assertEquals(2, tbl.rows.size)
        assertEquals("নাম", tbl.rows[0][0].rawContent)
        assertEquals("রাফি", tbl.rows[1][0].rawContent)
    }

    @Test
    fun jsonCodecRoundTripsShapeBlockAndComments() {
        val doc = OfficeDocument(
            title = "শেপ ও মন্তব্য",
            blocks = listOf(
                OfficeBlock.ShapeBlock(
                    shapeType = OfficeShapeType.RECTANGLE,
                    strokeColorInt = 0xFF1D4ED8.toInt(),
                    fillColorInt = 0xFFDBEAFE.toInt(),
                    label = "গুরুত্বপূর্ণ",
                    widthFraction = 0.75f,
                    heightDp = 64f,
                    align = OfficeAlign.CENTER
                )
            ),
            comments = listOf(
                OfficeComment(text = "শিরোনামটা বড় করলে ভালো হবে")
            )
        )

        val json = OfficeDocJsonCodec.docToJson(doc)
        val decoded = OfficeDocJsonCodec.docFromJson(json)

        assertEquals(1, decoded.blocks.size)
        val shape = decoded.blocks[0] as OfficeBlock.ShapeBlock
        assertEquals(OfficeShapeType.RECTANGLE, shape.shapeType)
        assertEquals("গুরুত্বপূর্ণ", shape.label)
        assertEquals(0xFF1D4ED8.toInt(), shape.strokeColorInt)
        assertEquals(0xFFDBEAFE.toInt(), shape.fillColorInt)
        assertEquals(1, decoded.comments.size)
        assertEquals("শিরোনামটা বড় করলে ভালো হবে", decoded.comments[0].text)
    }
}
