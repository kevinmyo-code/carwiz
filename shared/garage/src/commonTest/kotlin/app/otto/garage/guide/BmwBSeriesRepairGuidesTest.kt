package app.otto.garage.guide

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BmwBSeriesRepairGuidesTest {
    private fun guides(model: String, year: Int, liters: Double, make: String = "BMW", trim: String? = null): List<String> =
        RepairGuides(BMW_B_SERIES_REPAIR_GUIDES)
            .forCar(CarDetails(make, model, year, Engine.Combustion(liters, null), Fuel.Gasoline, Build(trim = trim))).map { it.id }

    @Test
    fun anEarlyB58GetsEveryB58GuideAndTheFrozenStarter() {
        val all = listOf("b58-spark-plugs-coils", "b58-oil-filter-change", "b58-turbo-clamp-oil-leak", "b58-charge-pipe", "bseries-no-start-below-freezing")
        assertEquals(all, guides("340i", 2017, 3.0))
        assertEquals(all, guides("M240i xDrive", 2018, 3.0))
    }

    @Test
    fun aLaterB58GetsTheOilChangeAndTheChecksForItsBody() {
        assertEquals(listOf("b58-oil-filter-change", "bseries-battery-goes-flat"), guides("M340i", 2021, 3.0))
        assertEquals(listOf("b58-oil-filter-change", "bseries-false-low-coolant-message"), guides("X3", 2022, 3.0))
        assertEquals(listOf("bseries-false-low-coolant-message", "bseries-battery-goes-flat"), guides("X5", 2022, 3.0))
    }

    @Test
    fun aB46GetsItsOwnOilChange() {
        assertEquals(listOf("b48-oil-filter-change"), guides("330i", 2020, 2.0))
        assertEquals(emptyList(), guides("330i", 2025, 2.0))
    }

    @Test
    fun onlyTheFirstB46GetsItsPlugGuide() {
        val plugs = "b48-spark-plugs-coils"
        assertTrue(plugs in guides("330i", 2018, 2.0))
        assertTrue(plugs in guides("X1", 2017, 2.0))
        assertFalse(plugs in guides("330i", 2019, 2.0))
        assertFalse(plugs in guides("X1", 2020, 2.0))
        assertFalse(plugs in guides("X3", 2019, 3.0))
    }

    @Test
    fun onlyTheFrontDriveBodiesGetTheEngineLinkAndTheWetFootwell() {
        val pair = listOf("bseries-engine-link-creak", "bseries-wet-passenger-footwell")
        assertEquals(pair, guides("X2", 2021, 2.0))
        assertEquals(pair, guides("M235i xDrive", 2020, 2.0))
        assertEquals(listOf("bseries-engine-link-creak"), guides("X1", 2022, 2.0))
        assertEquals(emptyList(), guides("X1", 2023, 2.0))
        assertTrue(pair.none { it in guides("X3", 2019, 2.0) })
    }

    @Test
    fun aStarterThatFreezesFitsOnlyCarsFromBeforeTheNewOne() {
        val freeze = "bseries-no-start-below-freezing"
        assertTrue(freeze in guides("Z4", 2019, 2.0))
        assertTrue(freeze in guides("X4", 2019, 3.0))
        assertFalse(freeze in guides("330i", 2020, 2.0))
        assertFalse(freeze in guides("X1", 2018, 2.0))
    }

    @Test
    fun aFlatBatteryCheckFitsOnlyCarsWithTheTransmissionSoftwareFault() {
        val flat = "bseries-battery-goes-flat"
        assertTrue(flat in guides("330i", 2021, 2.0))
        assertTrue(flat in guides("540i", 2023, 3.0))
        assertTrue(flat in guides("X3", 2021, 3.0))
        assertFalse(flat in guides("530i", 2018, 2.0))
        assertFalse(flat in guides("X5", 2020, 3.0))
        assertFalse(flat in guides("X3", 2022, 2.0))
    }

    @Test
    fun theShudderCheckNeedsAllWheelDriveWhereTheModelNameSaysSo() {
        val shudder = "bseries-xdrive-shudder-tires"
        assertTrue(shudder in guides("330i xDrive", 2020, 2.0))
        assertTrue(shudder in guides("540i xDrive", 2018, 3.0))
        assertTrue(shudder in guides("X3", 2019, 2.0))
        assertFalse(shudder in guides("330i", 2020, 2.0))
        assertFalse(shudder in guides("330i xDrive", 2018, 2.0))
        assertFalse(shudder in guides("X3", 2021, 2.0))
    }

    @Test
    fun carsWithOtherEnginesGetNone() {
        assertEquals(emptyList(), guides("328i", 2016, 2.0))
        assertEquals(emptyList(), guides("335i", 2016, 3.0))
        assertEquals(emptyList(), guides("X4", 2018, 3.0))
        assertEquals(emptyList(), guides("X3", 2020, 3.0, trim = "X3 M"))
        assertEquals(emptyList(), guides("X4", 2021, 3.0, trim = "X4 M/M Competition"))
        assertEquals(emptyList(), guides("GR Supra", 2021, 3.0, make = "Toyota"))
    }

    @Test
    fun eachGuideHasFiveToTwelveSteps() {
        BMW_B_SERIES_REPAIR_GUIDES.forEach { assertTrue(it.steps.size in 5..12, it.id) }
    }
}
