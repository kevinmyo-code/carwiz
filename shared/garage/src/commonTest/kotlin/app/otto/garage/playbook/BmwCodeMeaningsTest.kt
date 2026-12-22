package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.BmwCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BmwCodeMeaningsTest {
    private val b48 = car("330i", 2018, 2.0)
    private val n52 = car("328i", 2011, 3.0)

    private fun car(model: String, year: Int, liters: Double, make: String = "BMW") =
        CarDetails(make, model, year, Engine.Combustion(liters, null), Fuel.Gasoline)

    private fun meaning(code: String, car: CarDetails): BmwCodeMeaning = assertNotNull(BmwCodeMeanings.of(BmwCode.parse(code)!!, car), code)

    @Test
    fun aCodeThatTwoEnginesShareGivesEachCarItsOwnBulletin() {
        assertEquals(listOf("SI B12 08 18"), meaning("130108", b48).namedIn.map { it.number })
        assertEquals(listOf("SI B12 14 12"), meaning("130108", n52).namedIn.map { it.number })
        assertEquals(meaning("130108", n52).text, meaning("130108", b48).text)
    }

    @Test
    fun aCodeWhoseBulletinCoversOtherCarsKeepsItsTextAndSaysItDoesNotCoverThisOne() {
        val camSensor = meaning("164020", b48)
        assertEquals("intake camshaft sensor signal too high", camSensor.text)
        assertEquals("SI B12 14 12", camSensor.bulletinNumbers)
        assertFalse(camSensor.coversCar)
        assertTrue(meaning("164020", n52).coversCar)
    }

    @Test
    fun aCarWithNoDetailsGetsEveryBulletinNumberButNoneThatCoversIt() {
        val shared = meaning("130108", CarDetails.None)
        assertEquals("SI B12 14 12, SI B11 02 08, SI B12 08 18", shared.bulletinNumbers)
        assertFalse(shared.coversCar)
    }

    @Test
    fun aPurgeValveCodeNamesTheWarrantyThatCoversTheModelYear() {
        assertTrue("SI B01 04 19" in meaning("191C02", car("330i", 2017, 2.0)).bulletinNumbers)
        assertTrue("SI B01 04 24" in meaning("191C02", car("530i", 2017, 2.0)).bulletinNumbers)
        assertEquals("SI B01 03 24", meaning("191C02", car("M340i", 2022, 3.0)).bulletinNumbers)
        assertTrue("SI B01 02 24" in meaning("191C02", b48).bulletinNumbers)
    }

    @Test
    fun aCodeThatNamesAnotherFaultOnAnotherEngineHasNoMeaningThere() {
        val n54 = car("335i", 2008, 3.0)
        val n55 = car("335i", 2015, 3.0)
        listOf("2D55", "2D60", "2D61").forEach { assertNull(BmwCodeMeanings.of(BmwCode.parse(it)!!, n54), it) }
        assertNull(BmwCodeMeanings.of(BmwCode.parse("191C02")!!, n55))
        assertTrue(meaning("2D60", n52).coversCar)
    }

    @Test
    fun aCodeWithTwoFaultsOnTheSameEngineSaysBoth() {
        val text = meaning("2D55", n52).text
        assertTrue("VANOS" in text && "gas pedal sensor" in text, text)
    }

    @Test
    fun theVanosSolenoidBulletinCoversSixesBuiltBeforeTheGearBoltOne() {
        val n54 = car("335i", 2008, 3.0)
        assertEquals("SI B11 02 08", meaning("2A87", n54).bulletinNumbers)
        assertTrue(meaning("2A87", n54).text.startsWith("exhaust VANOS"))
        assertEquals("SI B12 14 12", meaning("2A87", car("335i", 2011, 3.0)).bulletinNumbers)
    }

    @Test
    fun aCodeNoBulletinNamesHasNoMeaning() {
        assertNull(BmwCodeMeanings.of(BmwCode.parse("480A12")!!, b48))
    }

    @Test
    fun everyBulletinCodeHasATextAndEveryTextHasABulletin() {
        assertEquals(BmwCodeMeanings.bulletins.flatMap { it.codes }.toSet(), BMW_CODE_TEXTS.keys)
    }

    @Test
    fun everyBulletinHasItsOwnNumber() {
        val numbers = BmwCodeMeanings.bulletins.map { it.number }
        assertEquals(numbers.distinct(), numbers)
    }
}
