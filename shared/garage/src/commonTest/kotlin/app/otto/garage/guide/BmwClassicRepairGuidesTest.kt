package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    private val everyE36Six = setOf(
        "e36-water-pump-thermostat",
        "e36-spark-plugs",
        "e36-valve-cover-gasket",
        "e36-crankshaft-sensor",
        "e36-oil-filter-housing-gasket",
        "e36-rear-shock-mounts",
    )
    private val everyM44 = setOf("m44-water-pump-thermostat", "m44-valve-cover-gasket", "m44-spark-plugs")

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
        assertEquals(everyE36Six, guidesFor("328iS", 1999))
    }

    @Test
    fun theE36M3GetsEveryE36Guide() {
        assertEquals(everyE36Six, guidesFor("M3", 1998, 3.2))
    }

    @Test
    fun theE36CoolingGuideNamesBothVentScrews() {
        val vents = BMW_E36_REPAIR_GUIDES.single { it.id == "e36-water-pump-thermostat" }.steps.single { "vent screw" in it }
        assertTrue("beside it on the tank" in vents)
        assertTrue("oil filter lid" in vents)
    }

    @Test
    fun theBatteryComesOffBeforeTheE36CrankSensorBesideTheStarterDoes() {
        val steps = BMW_E36_SERVICE_GUIDES.single { it.id == "e36-crankshaft-sensor" }.steps
        val disconnected = steps.indexOfFirst { "disconnect the battery" in it }
        val removed = steps.indexOfFirst { "pull the sensor out" in it }
        val reconnected = steps.indexOfFirst { "reconnect the battery" in it }
        assertTrue(disconnected in 0 until removed)
        assertTrue(reconnected > removed)
    }

    @Test
    fun anE36WithTheM44GetsTheFourCylinderGuides() {
        assertEquals(everyM44 + "e36-rear-shock-mounts", guidesFor("318i", 1997))
        assertEquals(everyM44 + "e36-rear-shock-mounts", guidesFor("318iC", 1998))
    }

    @Test
    fun the318tiAndTheZ3GetNoShockMountGuideBecauseTheirRearAxleDiffers() {
        assertEquals(everyM44, guidesFor("318ti", 1999))
        assertEquals(everyM44, guidesFor("Z3", 1997, 1.9))
        assertEquals(emptySet(), guidesFor("Z3", 1997, 2.8))
    }

    @Test
    fun anE36FromBeforeObd2GetsTheBlinkCodesAndNoGuideForALaterEngine() {
        listOf("318i" to 1992, "325i" to 1992, "318iS" to 1994, "325iC" to 1994, "318iC" to 1995, "M3" to 1995).forEach { (model, year) ->
            assertEquals(setOf("e36-blink-codes", "e36-rear-shock-mounts"), guidesFor(model, year), "$year $model")
        }
        assertEquals(setOf("e36-blink-codes"), guidesFor("318ti", 1995))
    }

    @Test
    fun anE30ConvertibleFromTheSameYearsGetsNoE36Guide() {
        listOf("318iC" to 1992, "325iC" to 1993, "318iS" to 1991, "325i" to 1991).forEach { (model, year) ->
            assertEquals(emptySet(), guidesFor(model, year), "$year $model")
        }
    }

    @Test
    fun theE46M3GetsItsOwnGuidesAndTheOnesForEveryE46Body() {
        val s54Only = setOf("s54-valve-cover-gasket", "s54-rod-bearing-check", "s54-valve-clearance", "s54-spark-plugs")
        assertEquals(s54Only + everyE46, guidesFor("M3", 2004, 3.2))
    }

    @Test
    fun anE90GetsNone() {
        assertEquals(emptySet(), guidesFor("325i", 2006, 3.0))
    }
}
