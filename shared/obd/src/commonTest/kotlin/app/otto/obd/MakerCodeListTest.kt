package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MakerCodeListTest {
    private val paragraphs = MakerCodeList.licenseParagraphs

    @Test
    fun theLicenseIsTheMitNoticeOfDtcDatabase() {
        assertEquals(listOf("MIT License", "Copyright (c) 2024 Wal33D (Waleed Judah)"), paragraphs.take(2))
        assertTrue(paragraphs.any { it.startsWith("The above copyright notice and this permission notice shall be included in all copies") }, paragraphs.toString())
        assertTrue(paragraphs.last().endsWith("OTHER DEALINGS IN THE SOFTWARE."), paragraphs.last())
    }

    @Test
    fun eachParagraphIsOneLineSoThePhoneWrapsIt() {
        assertEquals(5, paragraphs.size)
        assertTrue(paragraphs.none { '\n' in it }, paragraphs.toString())
    }
}
