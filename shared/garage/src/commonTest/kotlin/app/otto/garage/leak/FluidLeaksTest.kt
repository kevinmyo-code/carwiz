package app.otto.garage.leak

import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.LeakingFluid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FluidLeaksTest {
    private val n52 = Engine.Combustion(liters = 3.0, cylinders = 6)

    private fun parts(model: String, year: Int, engine: Engine? = n52): List<Pair<String, LeakingFluid>> =
        checkedFluidLeaks.forCar(CarDetails("BMW", model, year, engine, Fuel.Gasoline)).map { it.part to it.fluid }

    @Test
    fun anN52ThreeSeriesGetsItsSpotsInCheckOrder() {
        assertEquals(
            listOf(
                "Valve cover gasket" to LeakingFluid.EngineOil,
                "Oil filter housing gasket" to LeakingFluid.EngineOil,
                "Electric water pump and thermostat" to LeakingFluid.Coolant,
            ),
            parts("328i", 2008),
        )
    }

    @Test
    fun anN52FiveSeriesGetsTheOilSpotsOnly() {
        assertEquals(listOf("Valve cover gasket" to LeakingFluid.EngineOil, "Oil filter housing gasket" to LeakingFluid.EngineOil), parts("528i", 2009))
    }

    @Test
    fun aCarOutsideTheTableGetsNoSpots() {
        assertEquals(emptyList(), parts("328i", 2014))
        assertEquals(emptyList(), checkedFluidLeaks.forCar(CarDetails("Honda", "Accord", 2016, null, null)))
        assertEquals(emptyList(), checkedFluidLeaks.forCar(CarDetails.None))
    }

    @Test
    fun aSpotThatNamesAnEngineSizeStaysSilentUntilTheEngineIsKnown() {
        assertEquals(emptyList(), parts("X3", 2008, engine = null))
        assertEquals(2, parts("X3", 2008).size)
    }

    @Test
    fun everyGuideASpotNamesIsAShippedGuide() {
        val named = checkedFluidLeaks.all.mapNotNull { it.guide }.toSet()
        assertEquals(emptySet(), named - checkedRepairGuides.all.map { it.id }.toSet())
    }

    @Test
    fun aSpotMissingWhatTheVoiceToolNeedsIsRefused() {
        val leak = FluidLeak("Water pump", LeakingFluid.Coolant, listOf(CarMatch("Jeep", setOf("Cherokee"), 1991..2001)), "Look at the weep hole.", null, "https://example.com/pump")
        listOf(
            { leak.copy(part = " ") },
            { leak.copy(cars = emptyList()) },
            { leak.copy(look = "") },
            { leak.copy(source = "http://example.com/pump") },
        ).forEach { build -> assertFailsWith<IllegalArgumentException> { build() } }
    }
}
