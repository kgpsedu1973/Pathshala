package com.kgps.result

import com.kgps.result.office.OfficeCell
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeNumeralMode
import org.junit.Assert.assertEquals
import org.junit.Test

class OfficeFormulaEngineTest {

    private fun row(vararg values: String): List<OfficeCell> =
        values.map { OfficeCell(rawContent = it) }

    @Test
    fun columnLetterConversionRoundTrips() {
        assertEquals("A", OfficeFormulaEngine.colIndexToLetters(0))
        assertEquals("Z", OfficeFormulaEngine.colIndexToLetters(25))
        assertEquals("AA", OfficeFormulaEngine.colIndexToLetters(26))
        assertEquals(0, OfficeFormulaEngine.lettersToColIndex("A"))
        assertEquals(25, OfficeFormulaEngine.lettersToColIndex("z"))
        assertEquals(26, OfficeFormulaEngine.lettersToColIndex("AA"))
    }

    @Test
    fun sumAverageCountMinMaxWorkWithBanglaAndEnglishDigits() {
        val rows = listOf(
            row("আইটেম", "মান"),
            row("ক", "১০"),
            row("খ", "20"),
            row("গ", "৩০"),
            row("মোট", "=SUM(B2:B4)"),
            row("গড়", "=AVERAGE(B2:B4)"),
            row("সংখ্যা", "=COUNT(B2:B4)"),
            row("সর্বনিম্ন", "=MIN(B2:B4)"),
            row("সর্বোচ্চ", "=MAX(B2:B4)")
        )

        assertEquals("৬০", OfficeFormulaEngine.evaluateCellDisplay(rows, 4, 1, OfficeNumeralMode.BENGALI))
        assertEquals("60", OfficeFormulaEngine.evaluateCellDisplay(rows, 4, 1, OfficeNumeralMode.ENGLISH))
        assertEquals("২০", OfficeFormulaEngine.evaluateCellDisplay(rows, 5, 1, OfficeNumeralMode.BENGALI))
        assertEquals("৩", OfficeFormulaEngine.evaluateCellDisplay(rows, 6, 1, OfficeNumeralMode.BENGALI))
        assertEquals("১০", OfficeFormulaEngine.evaluateCellDisplay(rows, 7, 1, OfficeNumeralMode.BENGALI))
        assertEquals("৩০", OfficeFormulaEngine.evaluateCellDisplay(rows, 8, 1, OfficeNumeralMode.BENGALI))
    }

    @Test
    fun arithmeticPrecedenceAndIfFunctionWork() {
        val rows = listOf(
            row("পরিমাণ", "দর", "মোট", "ফলাফল"),
            row("৫", "১২", "=A2*B2", "=IF(C2>=50,\"পাস\",\"ফেল\")"),
            row("২", "১০", "=A3+B3*2", "=IF(C3>=50,\"পাস\",\"ফেল\")")
        )

        assertEquals("60", OfficeFormulaEngine.evaluateCellDisplay(rows, 1, 2, OfficeNumeralMode.ENGLISH))
        assertEquals("পাস", OfficeFormulaEngine.evaluateCellDisplay(rows, 1, 3, OfficeNumeralMode.BENGALI))
        assertEquals("22", OfficeFormulaEngine.evaluateCellDisplay(rows, 2, 2, OfficeNumeralMode.ENGLISH))
        assertEquals("ফেল", OfficeFormulaEngine.evaluateCellDisplay(rows, 2, 3, OfficeNumeralMode.BENGALI))
    }

    @Test
    fun divisionByZeroAndCircularReferenceAreGuarded() {
        val rows = listOf(
            row("=10/0", "=A2", "=B1")
        )
        assertEquals("#DIV/0", OfficeFormulaEngine.evaluateCellDisplay(rows, 0, 0, OfficeNumeralMode.ENGLISH))

        val circRows = listOf(
            row("=B1", "=A1")
        )
        assertEquals("#CIRC", OfficeFormulaEngine.evaluateCellDisplay(circRows, 0, 0, OfficeNumeralMode.ENGLISH))
    }

    @Test
    fun plainTextPassesThroughUnchanged() {
        val rows = listOf(row("সাধারণ বাংলা লেখা"))
        assertEquals("সাধারণ বাংলা লেখা", OfficeFormulaEngine.evaluateCellDisplay(rows, 0, 0, OfficeNumeralMode.BENGALI))
    }
}
