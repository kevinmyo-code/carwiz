package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JapaneseTunerRepairGuidesTest {
    private fun guidesFor(
        make: String,
        model: String,
        year: Int,
        liters: Double? = null,
        fuel: Fuel? = Fuel.Gasoline,
        induction: Induction? = null,
    ): List<String> {
        val engine = liters?.let { Engine.Combustion(it, 4, induction = induction) }
        return checkedRepairGuides.forCar(CarDetails(make, model, year, engine, fuel)).map { it.id }
    }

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
    fun eachMiataGenerationGetsItsOwnGuides() {
        assertEquals(
            listOf(
                "miata-blink-codes-1990-1993", "miata-cam-angle-sensor-o-ring", "miata-lifter-tick", "miata-power-windows",
                "miata-soft-top-and-sill-drains", "miata-spark-plugs-and-wires", "miata-gear-oil-1990-1997",
            ),
            guidesFor("Mazda", "Miata", 1992, 1.6),
        )
        assertEquals(
            listOf("miata-timing-belt-1-8", "miata-soft-top-and-sill-drains", "miata-spark-plugs-and-wires", "miata-gear-oil-1999-2005"),
            guidesFor("Mazda", "MX-5 Miata", 2003, 1.8),
        )
        assertEquals(
            listOf("mx5-nc-spark-plugs", "mx5-nc-soft-top-drains", "mx5-nc-gear-oil", "mx5-nc-throttle-body-cleaning"),
            guidesFor("Mazda", "MX-5", 2008, 2.0),
        )
        assertEquals(listOf("mx5-nd-hood-seal-power-loss", "mx5-nd-rf-roof-drains"), guidesFor("Mazda", "MX-5 Miata", 2019, 2.0))
    }

    @Test
    fun aMiataGuideStaysOffTheNextGenerationAndOtherMazdas() {
        assertFalse("miata-lifter-tick" in guidesFor("Mazda", "MX-5 Miata", 1999, 1.8))
        assertFalse("mx5-nc-throttle-body-cleaning" in guidesFor("Mazda", "MX-5", 2010, 2.0))
        assertFalse("mx5-nd-hood-seal-power-loss" in guidesFor("Mazda", "MX-5", 2021, 2.0))
        assertEquals(emptyList(), guidesFor("Mazda", "Mazda3", 2008, 2.0))
    }

    @Test
    fun aMiataGuideGivesTheStepsThatKeepTheRepairSafe() {
        fun textOf(id: String) = MIATA_REPAIR_GUIDES.plus(MIATA_GEAR_OIL_GUIDES).plus(MX5_REPAIR_GUIDES).single { it.id == id }
            .let { (it.steps + it.cautions).joinToString(" ") }

        assertTrue("until the slack is gone" in textOf("miata-power-windows"))
        assertTrue("negative battery cable" in textOf("miata-spark-plugs-and-wires"))
        assertTrue("29 to 39 foot pounds" in textOf("miata-gear-oil-1990-1997"))
        assertTrue("stability control does not work until you reset it" in textOf("mx5-nc-throttle-body-cleaning"))
    }

    @Test
    fun aTypeRGetsTheGuidesOfItsOwnEngineBeforeItsSizeIsKnown() {
        assertEquals(
            listOf(
                "honda-k20-vtec-pressure-switch",
                "honda-k20-vtc-strainer",
                "honda-k20-spark-plugs",
                "honda-k20-valve-adjustment",
                "honda-valve-cover-oil-leak",
                "honda-k-series-oil-use-check",
                "honda-k20-manual-gearbox-fluid",
                "honda-k20-clutch-bleed",
            ),
            guidesFor("Honda", "Civic Type R", 2008),
        )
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

    @Test
    fun aSwiftWithTheSizeOfASportEngineButAnotherEngineGetsNoSwiftSportGuide() {
        assertEquals(emptyList(), guidesFor("Suzuki", "Swift+", 2008, 1.6))
        assertEquals(emptyList(), guidesFor("Suzuki", "Swift", 2017, 1.4))
        assertEquals(zc33sGuides, guidesFor("Suzuki", "Swift", 2018, 1.4, induction = Induction.Turbocharged))
    }

    @Test
    fun aSwiftSportThatMayBeTheHybridGetsNoPlugOrOilGuide() {
        assertEquals(zc33sHybridGuides, guidesFor("Suzuki", "Swift Sport", 2021, 1.4, fuel = Fuel.Hybrid))
        assertEquals(zc33sHybridGuides, guidesFor("Suzuki", "Swift Sport", 2021, 1.4, fuel = null))
        assertEquals(zc33sGuides, guidesFor("Suzuki", "Swift Sport", 2019, fuel = null))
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
        "swift-sport-zc33s-recalls",
    )
    private val zc33sHybridGuides = listOf("swift-sport-zc33s-gearbox-oil", "swift-sport-zc33s-recalls")
}
