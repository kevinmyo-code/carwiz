package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import kotlin.test.Test
import kotlin.test.assertEquals

class BmwClassicRepairGuidesTest {
    private fun guidesFor(model: String, year: Int, liters: Double? = null) =
        RepairGuides(BMW_CLASSIC_REPAIR_GUIDES)
            .forCar(CarDetails("BMW", model, year, liters?.let { Engine.Combustion(it, 6) }, null))
            .map { it.id }
            .toSet()

    private val everyE46Six = setOf("e46-crankcase-vent", "e46-oil-filter-housing-gasket", "e46-vanos-seals", "e46-camshaft-sensor")
    private val m54Only = setOf("e46-disa-valve", "e46-valve-cover-gasket", "e46-cooling-overhaul", "e46-spark-plugs")

    @Test
    fun anM54CarGetsEveryE46Guide() {
        assertEquals(everyE46Six + m54Only, guidesFor("330i", 2003))
        assertEquals(everyE46Six + m54Only, guidesFor("325Ci", 2006))
    }

    @Test
    fun a1999SedanGetsOnlyTheGuidesThatCoverItsEngine() {
        assertEquals(everyE46Six, guidesFor("328i", 1999))
    }

    @Test
    fun a1999CoupeGetsTheE36Guides() {
        assertEquals(setOf("e36-water-pump-thermostat", "e36-spark-plugs", "e36-valve-cover-gasket"), guidesFor("328iS", 1999))
    }

    @Test
    fun theE36M3GetsNoCoolingGuideBecauseItBleedsElsewhere() {
        assertEquals(setOf("e36-spark-plugs", "e36-valve-cover-gasket"), guidesFor("M3", 1998, 3.2))
    }

    @Test
    fun theE46M3GetsOnlyItsOwnGuide() {
        assertEquals(setOf("s54-valve-cover-gasket"), guidesFor("M3", 2004, 3.2))
    }

    @Test
    fun aFourCylinderE36AndAnE90GetNone() {
        assertEquals(emptySet(), guidesFor("318i", 1997))
        assertEquals(emptySet(), guidesFor("325i", 2006, 3.0))
    }
}
