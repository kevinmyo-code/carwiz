package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MitsubishiRepairGuidesTest {
    private fun guides(model: String, year: Int, liters: Double? = null, turbo: Boolean = false): List<String> = checkedRepairGuides
        .forCar(CarDetails("Mitsubishi", model, year, liters?.let { Engine.Combustion(it, 4, induction = if (turbo) Induction.Turbocharged else null) }, Fuel.Gasoline))
        .map { it.id }

    private fun guide(id: String): RepairGuide = checkNotNull(checkedRepairGuides.named(id))

    @Test
    fun flashCodesAreForTheOldLancerAndNotForOnesThatSpeakObd2() {
        assertTrue("ck-lancer-flash-codes" in guides("Lancer", 1998))
        assertTrue("ck-lancer-flash-codes" in guides("Lancer CK", 2002))
        assertFalse("ck-lancer-flash-codes" in guides("Lancer", 2002))
        assertFalse("ck-lancer-flash-codes" in guides("Mirage", 1998))
        assertFalse("ck-lancer-flash-codes" in guides("Lancer Evolution", 1998))
    }

    @Test
    fun theEvoGuidesStayOffTheOldEvoAndThePlainLancer() {
        assertTrue("evo-x-sst-fluid" in guides("Evo X", 2010))
        assertEquals(emptyList(), guides("Lancer Evolution", 2006, 2.0))
        assertEquals(listOf("lancer-cvt-fluid"), guides("Lancer", 2012, 2.0))
    }

    @Test
    fun theRalliartSharesOnlyTheEvoGuidesThatFitIt() {
        val ralliart = guides("Lancer", 2010, 2.0, turbo = true)
        assertTrue("evo-x-boost-check" in ralliart)
        assertTrue("evo-x-transfer-case-oil" in ralliart)
        assertFalse("evo-x-rear-differential-oil" in ralliart)
        assertFalse("evo-x-clutch-pedal-check" in ralliart)
        assertFalse("evo-x-brake-pads" in ralliart)
    }

    @Test
    fun theFuelSmellGuideIsForTheYearsWithAFuelLeakRecall() {
        assertTrue("evo-x-fuel-smell-check" in guides("Lancer Evolution", 2009))
        assertTrue("evo-x-fuel-smell-check" in guides("Lancer Ralliart", 2014))
        assertFalse("evo-x-fuel-smell-check" in guides("Lancer Evolution", 2012))
    }

    @Test
    fun theUsMirageSharesTheOldLancerEngineGuidesExceptTheValveAdjustment() {
        val shared = listOf("ck-lancer-spark-plugs", "ck-lancer-rough-idle-check", "ck-lancer-timing-belt")
        assertEquals(shared, guides("Mirage", 1998, 1.5))
        assertEquals(shared, guides("Mirage", 2001, 1.8))
        assertEquals(emptyList(), guides("Mirage", 2015, 1.2))
        assertTrue("ck-lancer-valve-clearance" in guides("Lancer", 1998))
        assertFalse("ck-lancer-valve-clearance" in guides("Lancer", 2004, 2.0))
    }

    @Test
    fun theTimingBeltGuideStopsATwinCamEngineBeforeAnythingComesApart() {
        val belt = guide("ck-lancer-timing-belt")
        assertTrue("one camshaft" in belt.steps.first() && "stop" in belt.steps.first())
        assertTrue(belt.steps.any { "cam did move" in it && "three teeth counterclockwise" in it })
        assertTrue(belt.cautions.any { "Do not use the 76 foot-pounds" in it })
    }

    @Test
    fun theBoostCheckGivesEachCarItsOwnActuatorLimit() {
        val limit = guide("evo-x-boost-check").cautions.single { "diaphragm" in it }
        assertTrue("17 psi or more into an Evo X" in limit && "13.6 psi or more into a Ralliart" in limit)
    }

    @Test
    fun theUsMirageGetsThePlugAndTheIdleMotorTestOfItsOwnManual() {
        assertTrue(guide("ck-lancer-spark-plugs").steps.any { "BPR5EKU from 2000" in it })
        assertTrue(guide("ck-lancer-rough-idle-check").steps.first().contains("68 degrees Fahrenheit or colder"))
    }

    @Test
    fun anOutlanderGetsTheFluidGuideOfItsOwnTransmission() {
        assertEquals(listOf("outlander-2003-transmission-fluid-check"), guides("Outlander", 2005))
        assertTrue("outlander-cvt-fluid" in guides("Outlander", 2010, 2.4))
        assertFalse("outlander-cvt-fluid" in guides("Outlander", 2010, 3.0))
        assertTrue("outlander-v6-transmission-fluid-check" in guides("Outlander", 2010, 3.0))
    }

    @Test
    fun theFourCylinderOutlanderWithTheCvt8GetsItsOwnGuides() {
        val cvt8 = listOf("outlander-cvt-8-fluid", "outlander-cvt-water-hose")
        val engine = listOf("outlander-2014-spark-plugs", "outlander-pcv-valve", "outlander-maf-sensor", "outlander-purge-valve")
        assertEquals((cvt8 + engine).toSet(), guides("Outlander", 2020, 2.4).toSet())
        assertEquals(engine.toSet(), guides("Outlander", 2015, 2.4).toSet())
        assertEquals(listOf("outlander-purge-valve"), guides("Outlander", 2020, 3.0))
        assertEquals(listOf("outlander-purge-valve"), guides("Outlander", 2020))
    }
}
