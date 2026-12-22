package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HondaClassicRepairGuidesTest {
    private fun guidesFor(make: String, model: String, year: Int, liters: Double? = null): List<String> =
        checkedRepairGuides.forCar(CarDetails(make, model, year, liters?.let { Engine.Combustion(it, 4) }, Fuel.Gasoline)).map { it.id }

    private val eg6 = guidesFor("Honda", "Civic SiR", 1993, 1.6)
    private val ekSi = guidesFor("Honda", "Civic Si", 1999, 1.6)
    private val integra = guidesFor("Acura", "Integra", 1998, 1.8)

    @Test
    fun anEg6AndAnEkGetTheServiceGuides() {
        val service = listOf(
            "honda-classic-spark-plugs-wires",
            "honda-distributor-oil-leak",
            "honda-b-series-timing-belt",
            "honda-classic-thermostat-fan-switch",
            "honda-classic-manual-gearbox-fluid",
            "honda-classic-clutch-hydraulics",
            "honda-classic-rear-clunk",
        )
        listOf(eg6, ekSi, integra).forEach { assertEquals(service, it.filter { id -> id in service }) }
    }

    @Test
    fun aCarOfOneSizeWithTwoEngineFamiliesGetsBothValveGuides() {
        listOf(eg6, ekSi).forEach { guides ->
            assertTrue("honda-b-series-valve-adjustment" in guides)
            assertTrue("honda-d-series-valve-adjustment" in guides)
            assertFalse("integra-b18b-valve-adjustment" in guides)
        }
        assertTrue("honda-b-series-valve-adjustment" in integra)
        assertTrue("integra-b18b-valve-adjustment" in integra)
        assertFalse("honda-d-series-valve-adjustment" in integra)
    }

    @Test
    fun theVtecIntegraValveGuideStartsWithThe1994Car() {
        assertTrue("honda-b-series-valve-adjustment" in guidesFor("Acura", "Integra", 1994, 1.8))
        assertFalse("honda-b-series-valve-adjustment" in guidesFor("Acura", "Integra", 1993, 1.8))
        assertTrue("integra-b18b-valve-adjustment" in guidesFor("Acura", "Integra", 1993, 1.8))
        assertFalse("integra-b18b-valve-adjustment" in guidesFor("Acura", "Integra", 1991, 1.8))
    }

    @Test
    fun onlyACarBuiltWithAnObd2PortGetsTheSwappedComputerCheck() {
        assertTrue("honda-obd1-computer-in-obd2-car" in ekSi)
        assertFalse("honda-obd1-computer-in-obd2-car" in eg6)
        assertTrue("honda-obd1-blink-codes" in eg6)
        assertFalse("honda-obd1-computer-in-obd2-car" in guidesFor("Honda", "Civic", 2001, 1.7))
    }

    @Test
    fun bothBeltGuidesKeepThe1996CarOnTheShorterInterval() {
        HONDA_TIMING_BELT_GUIDES.forEach { assertTrue("90,000 miles on cars through 1996" in it.signs, it.id) }
    }

    @Test
    fun theSingleCamBeltGuideKeepsTheTurnByDegreesOffTheDelSol() {
        val crankBolt = HONDA_TIMING_BELT_GUIDES.first { it.id == "honda-d-series-timing-belt" }.steps.single { "90 degrees" in it }
        assertTrue("1996 to 2000 Civic" in crankBolt)
        assertTrue("any del Sol, tighten it to 134 foot pounds" in crankBolt)
    }

    @Test
    fun theNextCivicGetsNoneOfTheClassicGuides() {
        val classic = (HONDA_CLASSIC_REPAIR_GUIDES + HONDA_TIMING_BELT_GUIDES + HONDA_CLASSIC_SERVICE_GUIDES).map { it.id }
        assertEquals(emptyList(), guidesFor("Honda", "Civic", 2001, 1.7).filter { it in classic })
        assertEquals(emptyList(), guidesFor("Acura", "RSX", 2002, 2.0).filter { it in classic })
    }
}
