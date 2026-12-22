package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals

class HondaKSeriesBulletinsTest {
    private fun bulletinsFor(code: String, model: String, year: Int, liters: Double): List<String?> =
        Playbooks.variantsFor(DtcCode.parse(code)!!, CarDetails("Honda", model, year, Engine.Combustion(liters, 4), Fuel.Gasoline))
            .map { it.source }.filterIsInstance<Bulletin>().map { it.number }

    @Test
    fun anElementOf2005Or2006HearsThatItsConverterMayBeGood() {
        assertEquals(listOf(2005, 2006), (2004..2011).filter { "08-002" in bulletinsFor("P0420", "Element", it, 2.4) })
    }

    @Test
    fun aProcessorCodeMeansTheBatteryOnOneHondaAndTheSparkPlugsOnAnother() {
        assertEquals(listOf("04-048"), bulletinsFor("P0606", "Accord", 2004, 2.4))
        assertEquals(listOf("A15120C"), bulletinsFor("P0606", "Civic Si", 2007, 2.0))
        assertEquals(emptyList(), bulletinsFor("P0606", "Accord", 2004, 3.0))
    }

    @Test
    fun aShiftSolenoidCodePointsToTheComputerOnlyOnTheCarsHondaNamed() {
        assertEquals(listOf("09-047"), bulletinsFor("P0962", "CR-V", 2008, 2.4))
        assertEquals(listOf("09-047"), bulletinsFor("P0971", "Civic", 2007, 1.8))
        assertEquals(emptyList(), bulletinsFor("P0962", "Civic Si", 2007, 2.0))
        assertEquals(emptyList(), bulletinsFor("P0962", "CR-V", 2009, 2.4))
    }

    @Test
    fun aRangeSwitchCodeGetsTheBulletinOfItsOwnYears() {
        assertEquals(listOf("05-058"), bulletinsFor("P0706", "CR-V", 2005, 2.4))
        assertEquals(emptyList(), bulletinsFor("P0706", "CR-V", 2006, 2.4))
    }
}
