package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals

class SpreadsheetTest {
    private fun line(vararg cells: String) = Spreadsheet.csv(listOf(cells.toList())).removePrefix("\uFEFF")

    @Test
    fun commasQuotesAndLineBreaksStayInTheirCell() {
        assertEquals("\"Oil, filter\",\"5\"\" hose\",\"a\nb\",plain\r\n", line("Oil, filter", "5\" hose", "a\nb", "plain"))
    }

    @Test
    fun aCellThatLooksLikeAFormulaIsText() {
        assertEquals("'=1+1,'@x,'-5,\"'=A1,B1\"\r\n", line("=1+1", "@x", "-5", "=A1,B1"))
    }

    @Test
    fun theFileOpensInExcelAsUnicode() {
        assertEquals("\uFEFFa\r\n", Spreadsheet.csv(listOf(listOf("a"))))
    }
}
