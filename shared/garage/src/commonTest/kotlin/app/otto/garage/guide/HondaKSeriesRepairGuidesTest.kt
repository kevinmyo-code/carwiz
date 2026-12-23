package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HondaKSeriesRepairGuidesTest {
    private fun guidesFor(make: String, model: String, year: Int, liters: Double, cylinders: Int = 4): List<String> =
        checkedRepairGuides.forCar(CarDetails(make, model, year, Engine.Combustion(liters, cylinders), Fuel.Gasoline)).map { it.id }

    private fun yearsWith(id: String, make: String, model: String, liters: Double): List<Int> =
        (2000..2016).filter { id in guidesFor(make, model, it, liters) }

    @Test
    fun aCivicSiGetsTheK20GuidesButA18CivicDoesNot() {
        val k20Only = listOf("honda-k20-spark-plugs", "honda-k20-valve-adjustment", "honda-k20-manual-gearbox-fluid", "honda-k20-clutch-bleed", "honda-six-speed-third-gear-grind")
        assertTrue(guidesFor("Honda", "Civic Si", 2007, 2.0).containsAll(k20Only))
        assertEquals(emptyList(), guidesFor("Honda", "Civic", 2007, 1.8).filter { it in k20Only })
    }

    @Test
    fun theEngineMountCheckCoversEveryCivicInHondasBulletin() {
        assertEquals((2006..2010).toList(), yearsWith("honda-civic-side-engine-mount-check", "Honda", "Civic", 1.8))
        assertEquals((2006..2010).toList(), yearsWith("honda-civic-side-engine-mount-check", "Honda", "Civic Si", 2.0))
    }

    @Test
    fun anRsxGetsTheValveAndGearboxGuidesButNotTheCivicPlugs() {
        val rsx = guidesFor("Acura", "RSX", 2004, 2.0)
        assertTrue(rsx.containsAll(listOf("honda-k20-valve-adjustment", "honda-k20-manual-gearbox-fluid", "honda-six-speed-third-gear-grind")))
        assertFalse("honda-k20-spark-plugs" in rsx)
    }

    @Test
    fun theWideExhaustGapReachesOnlyTheK24CarsWhoseManualsGiveIt() {
        assertEquals((2003..2008).toList(), yearsWith("k24-valve-adjustment", "Honda", "CR-V", 2.4))
        assertEquals((2003..2008).toList(), yearsWith("k24-valve-adjustment", "Honda", "Element", 2.4))
        assertEquals((2003..2007).toList(), yearsWith("k24-valve-adjustment", "Honda", "Accord", 2.4))
        assertEquals(emptyList(), yearsWith("k24-valve-adjustment", "Acura", "TSX", 2.4))
    }

    @Test
    fun onlyAFourCylinderTsxOfTheBulletinYearsHearsAboutTheRattleAndTheOilUse() {
        listOf("k24-vtc-actuator", "honda-k-series-oil-use-check").forEach { id ->
            assertEquals(listOf(2009, 2010), yearsWith(id, "Acura", "TSX", 2.4), id)
            assertFalse(id in guidesFor("Acura", "TSX", 2010, 3.5, cylinders = 6), id)
        }
    }

    @Test
    fun onlyTheCrvsInHondasBulletinGetTheDifferentialGuide() {
        assertEquals((2002..2007).toList(), yearsWith("crv-rear-differential-fluid", "Honda", "CR-V", 2.4))
        assertEquals(emptyList(), yearsWith("crv-rear-differential-fluid", "Honda", "Element", 2.4))
    }
}
