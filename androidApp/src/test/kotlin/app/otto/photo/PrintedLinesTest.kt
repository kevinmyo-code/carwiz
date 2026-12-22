package app.otto.photo

import android.graphics.Rect
import app.otto.model.printedSheet
import app.otto.model.printedVin
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PrintedLinesTest {
    private fun piece(text: String, left: Int, row: Int, tilt: Int = 0) = PrintedPiece(text, Rect(left, row * 40 + tilt, left + text.length * 14, row * 40 + 30 + tilt))

    private fun options(vararg pieces: PrintedPiece) = printedSheet(printedLines(pieces.toList())).options.map { it.code to it.name }

    @Test
    fun aColumnOfCodesTakesTheNamesBesideIt() {
        val codes = arrayOf(piece("S205A", 0, 0), piece("S248A", 0, 1), piece("2TB", 0, 2))
        val names = arrayOf(piece("Automatic gearbox", 200, 0, tilt = 10), piece("Heated steering wheel", 200, 1, tilt = 10), piece("Sport automatic", 200, 2, tilt = 10))
        assertEquals(listOf("205" to "Automatic gearbox", "248" to "Heated steering wheel", "2TB" to "Sport automatic"), options(*codes, *names))
    }

    @Test
    fun codesInOneRowNeverNameEachOther() {
        assertEquals(listOf("205", "337", "3AG"), printedLines(listOf(piece("205", 0, 0), piece("337", 200, 0), piece("3AG", 400, 0))))
    }

    @Test
    fun twoColumnsOfAWindowStickerStayApart() {
        assertEquals(listOf(null to "Heated seats", null to "Twin panel moonroof"), options(piece("Heated seats", 0, 0), piece("Twin panel moonroof", 400, 0)))
    }

    @Test
    fun aVinPrintedInTwoPartsIsReadAsOne() {
        assertEquals("1FTEW1EG0GZ000000", printedVin(printedLines(listOf(piece("1FTEW1EG", 0, 0), piece("0GZ000000", 200, 0))))?.value)
    }
}
