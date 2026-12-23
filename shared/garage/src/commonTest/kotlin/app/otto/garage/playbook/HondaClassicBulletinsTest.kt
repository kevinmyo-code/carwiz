package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals

class HondaClassicBulletinsTest {
    private fun bulletinsFor(code: String, year: Int): List<Bulletin> {
        val car = CarDetails("Honda", "Civic", year, Engine.Combustion(1.6, 4), Fuel.Gasoline)
        return Playbooks.variantsFor(DtcCode.parse(code)!!, car).map { it.source }.filterIsInstance<Bulletin>()
    }

    @Test
    fun aHarshShiftingCivicGetsTheLinearSolenoidBulletinInItsYears() {
        val years = (1995..2001).filter { bulletinsFor("P0730", it).any { bulletin -> bulletin.number == "00-012" } }
        assertEquals((1996..1999).toList(), years)
    }

    @Test
    fun aLockUpCodeGetsTheWrongTransmissionNoteFrom1998() {
        assertEquals(listOf<Int?>(10009028), bulletinsFor("P0740", 1998).map { it.nhtsaId })
        assertEquals(emptyList(), bulletinsFor("P0740", 1997))
    }
}
