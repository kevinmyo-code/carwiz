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

    private val everyE46 = setOf("e46-rear-subframe-check", "e46-blower-final-stage")
    private val everyE46Six = setOf("e46-crankcase-vent", "e46-oil-filter-housing-gasket", "e46-vanos-seals", "e46-camshaft-sensor", "e46-crankshaft-sensor") + everyE46
    private val m54Only = setOf("e46-disa-valve", "e46-valve-cover-gasket", "e46-cooling-overhaul", "e46-spark-plugs", "e46-intake-boots")
    private val sedanOnly = setOf("e46-front-window-regulator")

    @Test
    fun anM54CarGetsEveryE46GuideAndASedanTheWindowGuideToo() {
        assertEquals(everyE46Six + m54Only + sedanOnly, guidesFor("330i", 2003))
        assertEquals(everyE46Six + m54Only, guidesFor("325Ci", 2006))
    }

    @Test
    fun a1999SedanGetsOnlyTheGuidesThatCoverItsEngine() {
        assertEquals(everyE46Six + sedanOnly, guidesFor("328i", 1999))
        assertEquals(everyE46Six, guidesFor("328Ci", 2000))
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
    fun theE46M3GetsItsOwnGuidesAndTheOnesForEveryE46Body() {
        val s54Only = setOf("s54-valve-cover-gasket", "s54-rod-bearing-check", "s54-valve-clearance", "s54-spark-plugs")
        assertEquals(s54Only + everyE46, guidesFor("M3", 2004, 3.2))
    }

    @Test
    fun aFourCylinderE36AndAnE90GetNone() {
        assertEquals(emptySet(), guidesFor("318i", 1997))
        assertEquals(emptySet(), guidesFor("325i", 2006, 3.0))
    }
}
