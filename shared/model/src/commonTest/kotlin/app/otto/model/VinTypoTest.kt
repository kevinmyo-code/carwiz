package app.otto.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VinTypoTest {
    private val read = Vin.parse("1HGCM82633A004352")!!

    private fun typed(text: String) = Vin.parse(text)!!.isOneTypoFrom(read)

    @Test
    fun oneWrongCharacterIsATypo() = assertTrue(typed("1HGCM82633A004353"))

    @Test
    fun twoNeighboursSwappedAreATypo() = assertTrue(typed("1HGCM82633A004325"))

    @Test
    fun theSameVinIsNotATypo() = assertFalse(typed("1HGCM82633A004352"))

    @Test
    fun twoWrongCharactersAreAnotherVin() = assertFalse(typed("1HGCM82633A004363"))

    @Test
    fun charactersSwappedAcrossTheVinAreAnotherVin() = assertFalse(typed("2HGCM82633A004351"))
}
