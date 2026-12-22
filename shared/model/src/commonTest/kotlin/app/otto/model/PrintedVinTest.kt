package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PrintedVinTest {
    private fun read(vararg lines: String): String? = printedVin(lines.toList())?.value

    @Test
    fun readsTheVinAmongTheOtherLinesOfADoorSticker() {
        assertEquals("1HGCM82633A004352", read("MFD BY HONDA OF AMERICA", "GVWR 4090LBS", "1HGCM82633A004352", "TYPE: PASSENGER CAR"))
    }

    @Test
    fun readsPastALabelOnTheSameLine() {
        assertEquals("1HGCM82633A004352", read("VIN: 1HGCM82633A004352"))
        assertEquals("1HGCM82633A004352", read("VIN NO. 1HGCM82633A004352"))
        assertEquals("1HGCM82633A004352", read("V.I.N. 1HGCM82633A004352 TYPE: PASSENGER"))
    }

    @Test
    fun joinsAVinPrintedWithSpacesOrStars() {
        assertEquals("1HGCM82633A004352", read("1HGCM 82633A 004352"))
        assertEquals("1HGCM82633A004352", read("*1HGCM82633A004352*"))
    }

    @Test
    fun dropsTheImportMarkOfADoorBarcode() {
        assertEquals("1HGCM82633A004352", read("I1HGCM82633A004352"))
    }

    @Test
    fun turnsLettersThatVinsNeverUseIntoTheDigitsTheyLookLike() {
        assertEquals("1HGCM82633A004352", read("IHGCM82633AOO4352"))
    }

    @Test
    fun picksTheVinWhoseCheckDigitFits() {
        assertEquals("1HGCM82633A004352", read("1HGCM82633A004353", "1HGCM82633A004352"))
    }

    @Test
    fun takesALoneVinWithoutACheckDigit() {
        assertEquals("WVWZZZ1JZXW000001", read("VOLKSWAGEN AG", "WVWZZZ1JZXW000001"))
    }

    @Test
    fun picksNoneWhenTwoCouldBeRight() {
        assertNull(read("WVWZZZ1JZXW000001", "WVWZZZ1JZXW000002"))
    }

    @Test
    fun readsNothingFromTextWithoutAVin() {
        assertNull(read())
        assertNull(read("PASSENGERVEHICLES", "GVWR 4090LBS", "1HGCM82633A00435"))
    }
}
