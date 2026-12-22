package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import kotlin.test.Test
import kotlin.test.assertEquals

class XjAndS13RepairGuidesTest {
    private fun guidesFor(make: String, model: String, year: Int, liters: Double) =
        checkedRepairGuides.forCar(CarDetails(make, model, year, Engine.Combustion(liters, null), null)).map { it.id }.toSet()

    @Test
    fun aCherokeeGetsTheIgnitionGuideForItsOwnIgnition() {
        val distributor = guidesFor("Jeep", "Cherokee", 1999, 4.0)
        val coilRail = guidesFor("Jeep", "Cherokee", 2000, 4.0)
        assertEquals(setOf("xj-cap-rotor-plugs-wires"), distributor - coilRail)
        assertEquals(setOf("xj-coil-rail"), coilRail - distributor)
    }

    @Test
    fun onlyThe2001CherokeeReadsItsCodesWithTheKey() {
        assertEquals(setOf("xj-read-codes-with-key"), guidesFor("Jeep", "Cherokee", 2001, 4.0) - guidesFor("Jeep", "Cherokee", 2000, 4.0))
    }

    @Test
    fun aFourCylinderCherokeeGetsItsOwnEngineGuidesAndTheOnesThatFitEveryXj() {
        assertEquals(
            setOf(
                "xj-neutral-safety-switch",
                "xj-oxygen-sensor",
                "xj-steering-wobble",
                "xj-blower-resistor",
                "xj-four-plugs-cap-rotor",
                "xj-four-valve-cover",
            ),
            guidesFor("Jeep", "Cherokee", 1998, 2.5),
        )
        assertEquals(
            setOf("xj-neutral-safety-switch", "xj-oxygen-sensor", "xj-steering-wobble", "xj-flash-codes", "xj-four-plugs-cap-rotor"),
            guidesFor("Jeep", "Cherokee", 1995, 2.5),
        )
        assertEquals(emptySet(), guidesFor("Jeep", "Cherokee", 2015, 2.4))
    }

    @Test
    fun onlyA1991To1996CherokeeFlashesItsCodes() {
        val flashing = (1987..2001).filter { "xj-flash-codes" in guidesFor("Jeep", "Cherokee", it, 4.0) }
        assertEquals((1991..1996).toList(), flashing)
    }

    @Test
    fun aSixCylinderCherokeeGetsTheValveCoverVentAndFluidGuidesForItsYears() {
        val added = setOf("xj-valve-cover-gasket", "xj-crankcase-vent-hoses", "xj-aw4-fluid", "xj-blower-resistor")
        assertEquals(added, guidesFor("Jeep", "Cherokee", 1999, 4.0) intersect added)
        assertEquals(added - "xj-aw4-fluid" - "xj-blower-resistor", guidesFor("Jeep", "Cherokee", 1996, 4.0) intersect added)
        assertEquals(emptySet(), guidesFor("Jeep", "Cherokee", 1990, 4.0) intersect added)
        assertEquals(emptySet(), guidesFor("Jeep", "Grand Cherokee", 1999, 4.0) intersect added)
    }

    @Test
    fun theVentHoseGuideAsksForNoWireOrSolvent() {
        val tools = checkedRepairGuides.all.single { it.id == "xj-crankcase-vent-hoses" }.tools
        assertEquals(emptyList(), tools.filter { Regex("wire|solvent|carburetor", RegexOption.IGNORE_CASE).containsMatchIn(it) })
    }

    @Test
    fun anS13GetsTheGuidesForTheEngineInIt() {
        assertEquals(
            setOf(
                "s13-ka24e-flash-codes",
                "s13-ka24e-ignition-timing",
                "s13-ka24e-chain-rattle",
                "s13-ka24e-throttle-position-sensor",
                "s13-ka24e-idle-air-valve",
                "s13-ka24e-thermostat",
                "240sx-clutch-bleed",
            ),
            guidesFor("Nissan", "240SX", 1989, 2.4),
        )
        assertEquals(
            setOf(
                "s13-ka24de-flash-codes",
                "s13-ka24de-ignition-timing",
                "s13-ka24de-throttle-position-sensor",
                "s13-ka24de-idle-air-valve",
                "s13-ka24de-thermostat",
                "s13-ka24de-fuel-filter",
                "ka24de-upper-chain-guides",
                "240sx-clutch-bleed",
            ),
            guidesFor("Nissan", "240SX", 1992, 2.4),
        )
    }

    @Test
    fun anImportedOrSwappedS13GetsTheSr20Guides() {
        val sr20 = setOf(
            "s13-sr20-flash-codes",
            "s13-sr20det-ignition-timing",
            "s13-sr20det-coolant-bleed",
            "s13-sr20det-boost-leak",
            "s13-sr20det-coil-igniter-misfire",
            "s13-sr20-rocker-arm-check",
            "s13-sr20det-injector-seals",
        )
        assertEquals(sr20, guidesFor("Nissan", "Silvia", 1992, 2.0))
        assertEquals(sr20, guidesFor("Nissan", "180SX", 1996, 2.0))
        assertEquals(sr20, guidesFor("Nissan", "240SX", 1992, 2.0))
        assertEquals(emptySet(), guidesFor("Nissan", "Silvia", 1989, 2.0))
    }

    @Test
    fun anEarlyImportGetsTheCa18FlashCodesAndNoSr20Guide() {
        val ca18 = setOf("s13-ca18det-flash-codes")
        assertEquals(ca18, guidesFor("Nissan", "Silvia", 1989, 1.8))
        assertEquals(ca18, guidesFor("Nissan", "180SX", 1990, 1.8))
        assertEquals(ca18, guidesFor("Nissan", "200SX", 1993, 1.8))
        assertEquals(emptySet(), guidesFor("Nissan", "200SX", 1995, 1.6))
        assertEquals(emptySet(), guidesFor("Nissan", "Silvia", 1992, 1.8))
    }

    @Test
    fun anS14GetsItsOwnThrottleSensorGuideAndOnlyThe1995GetsTheCoolantBleed() {
        val s14 = setOf("ka24de-upper-chain-guides", "s14-ka24de-throttle-position-sensor", "240sx-clutch-bleed")
        assertEquals(s14 + "s14-ka24de-coolant-bleed", guidesFor("Nissan", "240SX", 1995, 2.4))
        assertEquals(s14, guidesFor("Nissan", "240SX", 1997, 2.4))
        assertEquals(emptySet(), guidesFor("Nissan", "Altima", 1997, 2.4))
    }
}
