package app.otto.cartools

import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.leak.checkedFluidLeaks
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.LeakingFluid
import app.otto.voice.FluidLeakFacts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GarageFluidLeakBookTest {
    private val book = GarageFluidLeakBook(checkedFluidLeaks, checkedRepairGuides)

    private fun n52(model: String, year: Int): List<FluidLeakFacts> =
        book.forCar(CarDetails("BMW", model, year, Engine.Combustion(3.0, 6), Fuel.Gasoline))

    @Test
    fun aThreeSeriesGetsAGuideForEverySpot() {
        assertEquals(
            listOf(
                Triple("Valve cover gasket", LeakingFluid.EngineOil, "n52-valve-cover-gasket"),
                Triple("Oil filter housing gasket", LeakingFluid.EngineOil, "n52-oil-filter-housing-gasket"),
                Triple("Electric water pump and thermostat", LeakingFluid.Coolant, "n52-water-pump-thermostat"),
            ),
            n52("328i", 2008).map { Triple(it.part, it.fluid, it.guide) },
        )
        assertTrue("alternator" in n52("328i", 2008)[1].look)
    }

    @Test
    fun aSpotKeepsItsPlaceButLosesAGuideThatDoesNotFitTheCar() {
        assertEquals(
            listOf("Valve cover gasket" to null, "Oil filter housing gasket" to "n52-oil-filter-housing-gasket"),
            n52("528i", 2009).map { it.part to it.guide },
        )
    }

    @Test
    fun aCarTheTableDoesNotCoverGetsNoSpots() {
        assertEquals(emptyList(), book.forCar(CarDetails("Honda", "Accord", 2016, null, null)))
    }
}
