package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JapaneseTunerRepairGuidesTest {
    private fun guidesFor(make: String, model: String, year: Int, liters: Double? = null): List<String> =
        checkedRepairGuides.forCar(CarDetails(make, model, year, liters?.let { Engine.Combustion(it, 4) }, Fuel.Gasoline)).map { it.id }

    @Test
    fun aCarTooOldForAnObd2AdapterGetsItsBlinkCodeGuide() {
        assertTrue("honda-obd1-blink-codes" in guidesFor("Honda", "Civic SiR", 1993))
        assertTrue("miata-blink-codes-1990-1993" in guidesFor("Mazda", "Miata", 1992))
        assertTrue("miata-blink-codes-1994-1995" in guidesFor("Mazda", "MX-5 Miata", 1994))
    }

    @Test
    fun anObd2CarGetsNoBlinkCodeGuide() {
        assertFalse("honda-obd1-blink-codes" in guidesFor("Honda", "Civic", 1998, 1.6))
        assertTrue(guidesFor("Mazda", "MX-5 Miata", 1999, 1.8).none { "blink-codes" in it })
    }

    @Test
    fun aTypeRGetsTheGuidesOfItsOwnEngineBeforeItsSizeIsKnown() {
        assertEquals(listOf("honda-k20-vtec-pressure-switch", "honda-k20-vtc-strainer"), guidesFor("Honda", "Civic Type R", 2008))
        assertEquals(
            listOf("honda-vtec-solenoid-gasket", "honda-distributor-igniter", "honda-idle-air-valve-cleaning"),
            guidesFor("Honda", "Civic Type R", 1998),
        )
    }

    @Test
    fun aB16CivicGetsTheTwinCamValveAdjustment() {
        assertTrue("honda-b-series-valve-adjustment" in guidesFor("Honda", "Civic SiR", 1993, 1.6))
        assertTrue("honda-b-series-valve-adjustment" in guidesFor("Honda", "Civic Si", 1999, 1.6))
        assertFalse("honda-b-series-valve-adjustment" in guidesFor("Honda", "Civic", 2008, 1.8))
    }

    @Test
    fun aSwiftSportGetsTheGuidesOfItsGeneration() {
        assertEquals(zc31sGuides, guidesFor("Suzuki", "Swift Sport", 2008))
        assertEquals(zc32sGuides, guidesFor("Suzuki", "Swift Sport", 2014))
        assertEquals(zc33sGuides, guidesFor("Suzuki", "Swift Sport", 2020))
    }

    @Test
    fun aSwiftSportFromTheYearTheEngineChangedWaitsForItsEngineSize() {
        assertEquals(emptyList(), guidesFor("Suzuki", "Swift Sport", 2017))
        assertEquals(zc32sGuides, guidesFor("Suzuki", "Swift Sport", 2017, 1.6))
        assertEquals(zc33sGuides, guidesFor("Suzuki", "Swift Sport", 2017, 1.4))
    }

    @Test
    fun aPlainSwiftGetsNoSwiftSportGuide() {
        assertEquals(emptyList(), guidesFor("Suzuki", "Swift", 2008, 1.5))
        assertEquals(emptyList(), guidesFor("Suzuki", "Swift", 2014, 1.2))
        assertEquals(emptyList(), guidesFor("Suzuki", "Swift", 2020, 1.2))
    }

    private val zc31sGuides = listOf(
        "swift-sport-zc31s-spark-plugs",
        "swift-sport-zc31s-valve-clearance",
        "swift-sport-zc31s-drive-belts",
        "swift-sport-zc31s-coolant-change",
        "swift-sport-zc31s-gearbox-oil",
    )
    private val zc32sGuides = listOf(
        "swift-sport-zc32s-spark-plugs",
        "swift-sport-zc32s-valve-clearance",
        "swift-sport-zc32s-gearbox-oil",
        "swift-sport-zc32s-cvt-trouble",
    )
    private val zc33sGuides = listOf(
        "swift-sport-zc33s-spark-plugs",
        "swift-sport-zc33s-oil-change",
        "swift-sport-zc33s-gearbox-oil",
        "swift-sport-zc33s-low-boost",
        "swift-sport-zc33s-recalls",
    )
}
