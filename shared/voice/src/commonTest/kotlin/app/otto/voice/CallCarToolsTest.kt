package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.UserName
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

    private fun tools() = CallCarTools(garage, noGuestReads, { TimeZone.UTC })

    @Test
    fun aGuestCarCallIsNotOnTheGarageCar() {
        assertFalse(CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails)).onGarageCar)
        assertTrue(tools().onGarageCar)
    }

    private fun facts(tools: CarTools) = OttoBrief.facts(tools.car(), tools.adapter(), "", Recall.Off, Units.UsCustomary, TimeZone.UTC)

    @Test
    fun anotherCarSwapsTheCarFactsForTheGuestCarTheUserDescribed() = runTest {
        val tools = tools()
        val told = tools.run(pacifica, issues).told
        val facts = facts(tools)
        assertTrue("Guest car (a friend's car, not in the garage): 2019 Chrysler Pacifica, as the user said; no scans." in facts, facts)
        assertFalse("GTI" in facts, facts)
        assertFalse("P0420" in facts, facts)
        assertTrue("2019 Chrysler Pacifica" in told, told)
        assertEquals(CarSnapshot.Guest(GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend)), tools.car())
    }

    @Test
    fun aCallThatNeverLeftTheGarageCarRemembersItForThatCar() {
        assertEquals(PastCallCar.Own(checkNotNull(gtiWithACatalystCode.id)), tools().carToRemember())
    }

    @Test
    fun aCallThatTouchedAGuestCarRemembersNothingForAnyCarEvenAfterGoingBack() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        assertEquals(PastCallCar.Guest, tools.carToRemember())
        tools.run(backHome, issues)
        assertEquals(PastCallCar.Guest, tools.carToRemember())
    }

    @Test
    fun aCallWhoseGarageCarChangesBeforeItEndsRemembersNothingForAnyCar() {
        val tools = tools()
        garage.snapshot = CarSnapshot.NoCar
        assertEquals(PastCallCar.Changed, tools.carToRemember())
    }

    @Test
    fun aFirstCarSetUpDuringTheCallRemembersTheCallForThatCar() {
        val noCar = FakeCarTools()
        val tools = CallCarTools(noCar, noGuestReads, { TimeZone.UTC })
        noCar.snapshot = gtiWithACatalystCode
        assertEquals(PastCallCar.Own(checkNotNull(gtiWithACatalystCode.id)), tools.carToRemember())
        assertEquals("GTI", tools.recorded())
    }

    @Test
    fun aCallThatMovesFromOneGarageCarToAnotherRemembersNothingForAnyCar() {
        val tools = tools()
        garage.snapshot = gtiWithACatalystCode.copy(id = CarId("another"))
        assertEquals(PastCallCar.Changed, tools.carToRemember())
    }

    @Test
    fun aCallWithNoGarageCarThroughoutHasNoCar() {
        assertEquals(PastCallCar.NoCar, CallCarTools(FakeCarTools(), noGuestReads, { TimeZone.UTC }).carToRemember())
    }

    @Test
    fun aCallThatStartsOnAGuestCarRemembersNothingForAnyCar() {
        val guest = GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend)
        assertEquals(PastCallCar.Guest, CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(guest)).carToRemember())
    }

    @Test
    fun aDetailTheUserAddsLaterKeepsWhatTheyAlreadySaid() = runTest {
        val tools = tools()
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "reason" to "buying")), issues)
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("year" to "2019", "reason" to "buying")), issues)
        assertTrue("Guest car (a car the user may buy, not in the garage): 2019 Chrysler, as the user said; no scans." in facts(tools))
    }

    @Test
    fun aSwitchWithAnUnknownReasonSaysSoAndKeepsTheUsersCar() = runTest {
        val tools = tools()
        val told = tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "reason" to "lent")), issues).told
        assertEquals("Not switched: send reason as friend, buying, or other, not \"lent\".", told)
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
    fun aGuestCarOwesNoSetup() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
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
        val told = CallCarTools(garage, noGuestReads, { TimeZone.UTC }).run(ModelEvent.ToolCall("read_freeze_frame", emptyMap()), issues).told
        assertEquals("No freeze frame is stored.", told)
    }

    @Test
    fun aGuestCarGreetsWithoutNamingTheUsersCar() {
        val opening = OpeningQuestion.opening(CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Friend)), UserName.NotAsked)
        assertEquals(Opening.UserLeads(car = null), opening)
        assertEquals(emptyList(), SpokenGreetings.followUps(opening))
    }

    @Test
    fun aDifferentGuestCarReplacesTheFirstRatherThanKeepingItsYear() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Toyota", "model" to "Camry", "reason" to "friend")), issues)
        assertEquals(CarDetails("Toyota", "Camry", null, null, null), tools.car().details)
    }

    @Test
    fun aSwitchWithNoReasonIsAnotherCarAndALaterOneKeepsTheReasonGiven() = runTest {
        val tools = tools()
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Subaru")), issues)
        assertTrue("Guest car (another car, not in the garage): Subaru, as the user said; no scans." in facts(tools), facts(tools))
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Subaru", "reason" to "buying")), issues)
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("year" to "2018")), issues)
        assertTrue("Guest car (a car the user may buy, not in the garage): 2018 Subaru, as the user said; no scans." in facts(tools), facts(tools))
    }

    @Test
    fun aCarTheUserMayBuyGetsNoVerdictOnlyFindingsAndAnInspection() = runTest {
        val tools = tools()
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Toyota", "model" to "Camry", "reason" to "buying")), issues)
        assertTrue(GuestCarFacts.NO_VERDICT in facts(tools))
        tools.run(pacifica, issues)
        assertFalse(GuestCarFacts.NO_VERDICT in facts(tools))
    }

    @Test
    fun theQuickCheckOfferIsNotMarkedOnTheGarageCarDuringAGuestCar() = runTest {
        val tools = tools()
        tools.run(pacifica, issues)
        tools.quickCheckOffered()
        assertEquals(0, garage.quickCheckOffers)
    }

    @Test
    fun theCallIsRecordedUnderTheGuestCarOnceOneWasUsed() = runTest {
        val tools = tools()
        assertEquals("GTI", tools.recorded())
        tools.run(pacifica, issues)
        tools.run(backHome, issues)
        assertEquals("2019 Chrysler Pacifica (guest car)", tools.recorded())
    }
}
