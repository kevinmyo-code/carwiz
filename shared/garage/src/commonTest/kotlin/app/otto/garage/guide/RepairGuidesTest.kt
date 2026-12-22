package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.RUN_OUTDOORS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepairGuidesTest {
    private fun guide(id: String, vararg cars: CarMatch) = RepairGuide(
        id = id,
        title = "Drive belt and tensioner",
        cars = cars.toList(),
        signs = "A squeal at cold start.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("T50 Torx bit"),
        parts = listOf("Drive belt"),
        steps = listOf("Take the fan shroud out.", "Fit the new belt."),
        cautions = listOf("Let the engine cool."),
        source = "https://example.com/belt",
    )

    private val n52Belt = guide("n52-belt", CarMatch("BMW", setOf("328i", "528i"), 2007..2013, liters = 3.0))
    private val cherokeeWaterPump = guide("cherokee-water-pump", CarMatch("Jeep", setOf("Cherokee"), 1987..2001))
    private val guides = RepairGuides(listOf(n52Belt, cherokeeWaterPump))

    private val n52 = Engine.Combustion(liters = 3.0, cylinders = 6)

    @Test
    fun aCarGetsTheGuidesWhoseMakeModelYearAndEngineFitIt() {
        assertEquals(listOf(n52Belt), guides.forCar(CarDetails("bmw", "328 i", 2008, n52, Fuel.Gasoline)))
        assertEquals(listOf(cherokeeWaterPump), guides.forCar(CarDetails("JEEP", "Cherokee", 1998, null, null)))
    }

    @Test
    fun aCarOutsideEveryMatchGetsNoGuide() {
        assertEquals(emptyList(), guides.forCar(CarDetails("BMW", "328i", 2014, n52, Fuel.Gasoline)))
        assertEquals(emptyList(), guides.forCar(CarDetails("BMW", "328i", 2008, Engine.Combustion(liters = 2.0, cylinders = 4), Fuel.Gasoline)))
        assertEquals(emptyList(), guides.forCar(CarDetails("Honda", "Civic", 2008, null, null)))
        assertEquals(emptyList(), guides.forCar(CarDetails.None))
    }

    @Test
    fun aGuideThatNamesAnEngineSizeStaysSilentUntilTheEngineIsKnown() {
        assertEquals(emptyList(), guides.forCar(CarDetails("BMW", "328i", 2008, null, null)))
    }

    @Test
    fun aGuideIsFoundByItsId() {
        assertEquals(cherokeeWaterPump, guides.named("cherokee-water-pump"))
        assertNull(guides.named("cherokee-fuel-pump"))
    }

    @Test
    fun twoGuidesWithOneIdAreRefused() {
        assertFailsWith<IllegalArgumentException> { RepairGuides(listOf(n52Belt, guide("n52-belt", CarMatch("BMW", setOf("X5"), 2007..2010)))) }
    }

    @Test
    fun aGuideMissingWhatTheVoiceToolNeedsIsRefused() {
        val car = CarMatch("BMW", setOf("328i"), 2007..2013)
        listOf(
            { guide("N52 Belt", car) },
            { guide("n52_belt", car) },
            { guide("n52-belt") },
            { guide("n52-belt", car).copy(title = " ") },
            { guide("n52-belt", car).copy(signs = "") },
            { guide("n52-belt", car).copy(time = "") },
            { guide("n52-belt", car).copy(steps = emptyList()) },
            { guide("n52-belt", car).copy(source = "http://example.com/belt") },
        ).forEach { build -> assertFailsWith<IllegalArgumentException> { build() } }
    }

    @Test
    fun theShippedGuidesLoadWithEveryIdOnce() {
        assertTrue(checkedRepairGuides.all.isNotEmpty())
    }

    @Test
    fun everyGuideThatRaisesTheCarWarnsAgainstWorkingUnderAJackAlone() {
        val raised = checkedRepairGuides.all.filter { guide -> guide.tools.any { "jack" in it.lowercase() } }
        assertTrue(raised.isNotEmpty())
        val warning = Regex("never .*\\bjack\\b", RegexOption.IGNORE_CASE)
        raised.forEach { guide -> assertTrue(guide.cautions.any { warning.containsMatchIn(it) }, "${guide.id} raises the car without the jack warning") }
    }

    @Test
    fun onlyAGuideThatNeverStartsTheEngineLeavesOutTheOutdoorsWarning() {
        val withoutWarning = checkedRepairGuides.all.filter { RUN_OUTDOORS !in it.cautions }
        assertTrue(withoutWarning.isNotEmpty())
        val startsTheEngine = Regex("(?<!not )\\b(start|run|warm|rev) (up )?the engine|let it idle|idle for", RegexOption.IGNORE_CASE)
        withoutWarning.forEach { guide -> assertFalse(guide.steps.any(startsTheEngine::containsMatchIn), "${guide.id} starts the engine without the outdoors warning") }
    }
}
