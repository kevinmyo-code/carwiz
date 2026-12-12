package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VinTest {
    @Test
    fun parsesSeventeenCharacterVin() {
        assertEquals("1HGCM82633A004352", Vin.parse("1HGCM82633A004352")?.value)
    }

    @Test
    fun acceptsVinWithoutNorthAmericanCheckDigit() {
        assertEquals("WVWZZZ1JZXW000001", Vin.parse("WVWZZZ1JZXW000001")?.value)
    }

    @Test
    fun rejectsWrongLength() {
        assertNull(Vin.parse("1HGCM82633A00435"))
        assertNull(Vin.parse("1HGCM82633A0043521"))
    }

    @Test
    fun rejectsLettersThatVinsNeverUse() {
        assertNull(Vin.parse("1HGCM82633A00435I"))
        assertNull(Vin.parse("1HGCM82633A00435O"))
        assertNull(Vin.parse("1HGCM82633A00435Q"))
    }

    @Test
    fun rejectsLowercase() {
        assertNull(Vin.parse("1hgcm82633a004352"))
    }

    @Test
    fun printsOnlyTheLastFourCharactersSoLogsNeverHoldTheWholeVin() {
        assertEquals("VIN ending 4352", Vin.parse("1HGCM82633A004352").toString())
    }
}
