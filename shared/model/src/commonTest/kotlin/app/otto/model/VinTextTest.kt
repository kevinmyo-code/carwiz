package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class VinTextTest {
    private val accord = VinText.Valid(Vin.parse("1HGCM82633A004352")!!)

    @Test
    fun spacesDashesDotsCommasAndLowerCaseStillReadAsTheVin() {
        listOf(
            "1HGCM82633A004352",
            " 1hgcm82633a004352\n",
            "1HG CM8 2633A 004352",
            "1 h g c m 8 2 6 3 3 a 0 0 4 3 5 2",
            "1HGCM-82633\u2013A004352",
            "1, H, G, C, M, 8, 2, 6, 3, 3, A, 0, 0, 4, 3, 5, 2.",
            "1HGCM82633\u00A0A004352\u200B",
        ).forEach { assertEquals(accord, VinText.read(it), it) }
    }

    @Test
    fun aWrongLengthSaysHowManyCharactersCameThrough() {
        assertEquals(VinText.NotAVin(16), VinText.read("1HGCM 82633 A00435"))
        assertEquals(VinText.NotAVin(18), VinText.read("1HGCM82633A0043521"))
    }

    @Test
    fun aLetterOrMarkThatNoVinHasIsNotAVinAndIsNeverDropped() {
        listOf("1HGCM82633A00435O", "1HGCM82633A00435I", "1HGCM82633A00435Q", "1HGCM82633A00435?").forEach {
            assertEquals(VinText.NotAVin(17), VinText.read(it), it)
        }
        assertEquals(VinText.NotAVin(18), VinText.read("1HGCM82633A004352?"))
    }

    @Test
    fun textWithNothingInItIsBlank() {
        listOf("", "  ", " - ").forEach { assertEquals(VinText.Blank, VinText.read(it), it) }
    }
}
