package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CallCarToolsTest {
    private val garage = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX"), window = LiveWindow(secondsIn(0), LiveState.Starting, emptyList()))
    private val issues = KnownIssues(FakeVehicleKnowledge())
    private val pacifica = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "model" to "Pacifica", "year" to "2019", "reason" to "friend"))
    private val backHome = ModelEvent.ToolCall("use_garage_car", emptyMap())

    private fun tools(start: CallCar = CallCar.Garage) = CallCarTools(garage, start, { TimeZone.UTC })

    private fun facts(tools: CarTools) = OttoBrief.facts(tools.car(), tools.adapter(), "", Recall(emptyList(), emptyList()), Units.UsCustomary, TimeZone.UTC)

    @Test
    fun anotherCarSwapsTheCarFactsForTheGuestCarTheUserDescribed() = runTest {
        val tools = tools()
        val told = tools.run(pacifica, issues).told
        val facts = facts(tools)
        assertTrue("Guest car (a friend's car, not in the garage): 2019 Chrysler Pacifica, as the user said; no scans." in facts, facts)
        assertFalse("GTI" in facts, facts)
        assertFalse("P0420" in facts, facts)
        assertTrue("2019 Chrysler Pacifica" in told, told)
        assertEquals(CallCar.Guest(GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend)), tools.callCar.value)
    }

    @Test
    fun aDetailTheUserAddsLaterKeepsWhatTheyAlreadySaid() = runTest {
        val tools = tools()
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "reason" to "buying")), issues)
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("year" to "2019", "reason" to "buying")), issues)
        assertTrue("Guest car (a car the user may buy, not in the garage): 2019 Chrysler, as the user said; no scans." in facts(tools))
    }

    @Test
    fun aSwitchWithNoReasonSaysSoAndKeepsTheUsersCar() = runTest {
        val tools = tools()
        val told = tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "reason" to "lent")), issues).told
        assertEquals("Not switched: send reason as friend or buying, not \"lent\".", told)
        assertEquals(gtiWithACatalystCode, tools.car())
    }

    @Test
    fun backToTheGarageCarBringsItsFactsBackAndNamesIt() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        val told = tools.run(backHome, issues).told
        assertEquals("This call is about the user's own car again: GTI.", told)
        assertEquals(gtiWithACatalystCode, tools.car())
        assertTrue("P0420" in facts(tools))
    }

    @Test
    fun theAdapterToolsRefuseAGuestCarRatherThanReadTheUsersCar() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        val reads = listOf(
            ModelEvent.ToolCall("read_freeze_frame", emptyMap()),
            ModelEvent.ToolCall("read_monitor_tests", emptyMap()),
            ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "60")),
            ModelEvent.ToolCall("connect_adapter", emptyMap()),
            ModelEvent.ToolCall("find_obd_port", emptyMap()),
        )
        reads.forEach { assertEquals(CallCarTools.NOT_READ, tools.run(it, issues).told, it.name) }
        assertEquals(emptyList(), garage.ran)
        assertEquals(LiveState.Guest, tools.live().state)
        assertFalse(tools.setupDue(SetupTrigger.Allowed))
    }

    @Test
    fun nothingAboutAGuestCarIsSaved() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        val saves = listOf(
            ModelEvent.ToolCall("save_car_details", mapOf("make" to "Chrysler")),
            ModelEvent.ToolCall("log_service", mapOf("service" to "oil change")),
        )
        saves.forEach { assertEquals(ToolAnswer.Told(CallCarTools.NOT_SAVED), tools.run(it, issues), it.name) }
        assertEquals(emptyList(), garage.ran)
    }

    @Test
    fun theUsersCarStillAnswersItsOwnToolsBeforeAnySwitch() = runTest {
        val garage = FakeCarTools(results = mapOf("read_freeze_frame" to "No freeze frame is stored."), snapshot = gtiWithACatalystCode)
        val told = CallCarTools(garage, CallCar.Garage, { TimeZone.UTC }).run(ModelEvent.ToolCall("read_freeze_frame", emptyMap()), issues).told
        assertEquals("No freeze frame is stored.", told)
    }

    @Test
    fun aCallStartedOnAnotherCarGreetsWithoutNamingTheUsersCar() {
        val tools = tools(CallCar.Guest(GuestCar.Unknown))
        val opening = OpeningQuestion.opening(tools.car())
        assertEquals(Opening.UserLeads(car = null), opening)
        assertEquals(emptyList(), SpokenGreetings.followUps(opening))
        assertTrue("Guest car (another car, not in the garage): the user has not said its make, model, or year; no scans." in facts(tools))
    }

    @Test
    fun theButtonSwitchesALiveCallToAnUnknownGuestCarOnce() = runTest {
        val tools = tools()
        tools.useAnotherCar()
        assertEquals(CallCar.Guest(GuestCar.Unknown), tools.callCar.value)
        tools.run(pacifica, issues)
        tools.useAnotherCar()
        assertEquals("2019 Chrysler Pacifica", (tools.callCar.value as CallCar.Guest).car.spoken)
    }
}
