package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CallCarChoiceTest {
    private val garage = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.Never, window = LiveWindow(secondsIn(0), LiveState.Starting, emptyList()))
    private val issues = KnownIssues(FakeVehicleKnowledge())
    private val pacifica = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "model" to "Pacifica", "year" to "2019", "reason" to "friend"))
    private val backHome = ModelEvent.ToolCall("use_garage_car", emptyMap())
    private val choice = HeldCarChoice(CarPick.OwnCar)

    private fun tools(start: CallCar = CallCar.Garage) = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = start, choice = choice)

    @Test
    fun useAnotherCarPicksAnotherCarInTheSelection() = runTest {
        tools().run(pacifica, issues)
        assertEquals(CarPick.AnotherCar, choice.current())
    }

    @Test
    fun useGarageCarPicksTheGarageCarInTheSelection() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        tools.run(backHome, issues)
        assertEquals(CarPick.OwnCar, choice.current())
    }

    @Test
    fun theCallTalksAboutWhicheverCarTheSelectionHolds() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        choice.choose(CarPick.OwnCar)
        assertEquals(gtiWithACatalystCode, tools.car())
        choice.choose(CarPick.AnotherCar)
        assertEquals("2019 Chrysler Pacifica", assertIs<CarSnapshot.Guest>(tools.car()).guest.spoken)
    }

    @Test
    fun aCallStartedOnAGuestCarWhileTheGarageCarIsSelectedTalksAboutTheGarageCar() = runTest {
        assertEquals(gtiWithACatalystCode, tools(start = CallCar.Guest(GuestCar.NoDetails)).car())
    }
}
