package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class FindObdPortToolTest {
    private val findPort = ModelEvent.ToolCall("find_obd_port", emptyMap())

    private suspend fun answer(locations: PortLocations, car: CarSnapshot) =
        OttoTool.answer(findPort, toolPorts(locations = locations, car = car), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    @Test
    fun aCheckedLocationIsGivenForTheCarsMakeModelAndYear() = runTest {
        val locations = FakePortLocations(PortLocation.Found("under the dashboard, left of the steering column, above the hood release"))
        assertEquals(
            "The OBD port on the 2019 VOLKSWAGEN Golf GTI is under the dashboard, left of the steering column, above the hood release. This location is checked.",
            answer(locations, gtiWithACatalystCode),
        )
        assertEquals(listOf(Triple("VOLKSWAGEN", "Golf GTI", 2019)), locations.asked)
    }

    @Test
    fun aCarNotInTheTableAsksForAHedgedGuessOrTheUsualSpot() = runTest {
        val said = answer(FakePortLocations(PortLocation.NotInTable), gtiWithACatalystCode)
        assertTrue(said.startsWith("The 2019 VOLKSWAGEN Golf GTI is not in the app's table of checked port locations."), said)
        assertTrue("say it with a hedge" in said, said)
        assertTrue("If you are not sure, say so and describe the usual spot: under the dashboard on the driver's side" in said, said)
        assertTrue("a flashlight helps" in said && "torch" !in said, said)
    }

    @Test
    fun aCarWithNoObd2PortIsSaidPlainlyWithWhatItHasInstead() = runTest {
        val said = answer(FakePortLocations(PortLocation.NoObd2Port("a round 20-pin plug next to the battery")), gtiWithACatalystCode)
        assertEquals(
            "The 2019 VOLKSWAGEN Golf GTI has no standard OBD-II port. Instead it has a round 20-pin plug next to the battery. " +
                "An OBD-II adapter cannot read this car. Say so plainly, and help from what the user describes.",
            said,
        )
    }

    @Test
    fun aCarWithoutItsMakeModelOrYearIsNotLookedUp() = runTest {
        val noYear = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(details = CarDetails("VOLKSWAGEN", "Golf GTI", null, null, null)))
        val said = answer(NoPortLocations, noYear)
        assertTrue(said.startsWith("Not looked up: the car's year is not known yet."), said)
        assertTrue("describe the usual spot: under the dashboard" in said, said)
    }

    @Test
    fun withNoCarEveryDetailTheLookupNeedsIsNamed() = runTest {
        assertTrue(answer(NoPortLocations, CarSnapshot.NoCar).startsWith("Not looked up: the car's make, model, and year are not known yet."))
    }
}
