package app.otto.garage.guide

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BmwBSeriesRepairGuidesTest {
    private fun guides(model: String, year: Int, liters: Double, make: String = "BMW", trim: String? = null): List<String> =
        RepairGuides(BMW_B_SERIES_REPAIR_GUIDES)
            .forCar(CarDetails(make, model, year, Engine.Combustion(liters, null), Fuel.Gasoline, Build(trim = trim))).map { it.id }

    @Test
    fun anEarlyB58GetsEveryB58Guide() {
        val all = listOf("b58-spark-plugs-coils", "b58-oil-filter-change", "b58-turbo-clamp-oil-leak", "b58-charge-pipe")
        assertEquals(all, guides("340i", 2017, 3.0))
        assertEquals(all, guides("M240i xDrive", 2018, 3.0))
    }

    @Test
    fun aLaterB58GetsOnlyTheOilChange() {
        assertEquals(listOf("b58-oil-filter-change"), guides("M340i", 2021, 3.0))
        assertEquals(listOf("b58-oil-filter-change"), guides("X3", 2022, 3.0))
    }

    @Test
    fun aB46GetsItsOwnOilChange() {
        assertEquals(listOf("b48-oil-filter-change"), guides("330i xDrive", 2020, 2.0))
        assertEquals(emptyList(), guides("330i", 2025, 2.0))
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
