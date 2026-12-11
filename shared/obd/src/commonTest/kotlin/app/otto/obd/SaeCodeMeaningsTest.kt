package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals

class SaeCodeMeaningsTest {
    private val rows = saeGenericCodesCsv.lines().filter(String::isNotBlank)

    private fun meaningOf(code: String) = SaeCodeMeanings.of(DtcCode.parse(code)!!)

    @Test
    fun listHoldsEveryGenericCodeFromTheSource() {
        assertEquals(483, rows.size)
    }

    @Test
    fun everyListedCodeDecodesToItsDescription() {
        for (row in rows) {
            val code = row.substringBefore(',')
            val text = row.substringAfter(',')
            val expected = if (text.startsWith('"')) text.removeSurrounding("\"").replace("\"\"", "\"") else text
            assertEquals(CodeMeaning.Known(expected), meaningOf(code), row)
        }
    }

    @Test
    fun quotedDescriptionKeepsItsInnerQuotes() {
        assertEquals(
            CodeMeaning.Known("Glow Plug/Heater Circuit \"A\" Malfunction"),
            meaningOf("P0381"),
        )
    }

    @Test
    fun plainDescription() {
        assertEquals(CodeMeaning.Known("Mass or Volume Air Flow Circuit Malfunction"), meaningOf("P0100"))
    }

    @Test
    fun manufacturerCodeIsUnknown() {
        assertEquals(CodeMeaning.Unknown, meaningOf("P1234"))
    }

    @Test
    fun genericCodeMissingFromTheListIsUnknown() {
        assertEquals(CodeMeaning.Unknown, meaningOf("U0100"))
    }
}
