package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Units
import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuestAdapterReadTest {
    private val garage = FakeCarTools(
        results = mapOf("read_monitor_tests" to "Misfires on cylinder 3.", "summarize_live_data" to "Idle is rough.", "read_freeze_frame" to "GTI frame."),
        snapshot = gtiWithACatalystCode,
        adapter = AdapterSeen.ConnectedNow("OBDLink CX"),
        window = LiveWindow(secondsIn(0), LiveState.Starting, emptyList()),
    )
    private val issues = KnownIssues(FakeVehicleKnowledge())
    private val friendsCar = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "model" to "Pacifica", "reason" to "friend"))
    private val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
    private val misfire = CarCode("P0300", "Random/multiple cylinder misfire detected")
    private val frame = StoredFrame.Frame(
        "P0300",
        misfire.meaning,
        listOf(FrameValue("Engine speed", "rpm", 0, Measured.Value(780.0)), FrameValue("Coolant temperature", "°F", 0, Measured.Value(104.0))),
        emptyList(),
    )
    private val scan = GuestScan(
        at = Instant.parse("2026-12-14T15:00:00Z"),
        vin = lookedUp(CarDetails("Chrysler", "Pacifica", 2019, Engine.Combustion(3.6, 6), null)),
        codes = listOf(misfire),
        storedCodesRead = true,
        notRead = emptyList(),
        frame = frame,
        odometer = GuestOdometer.NotReported,
    )
    private val reads = FakeGuestReads(GuestRead.Read(scan))

    private fun tools() = CallCarTools(garage, reads, { TimeZone.UTC })

    private fun facts(tools: CarTools) = OttoBrief.facts(tools.car(), tools.adapter(), "", Recall.Off, Units.UsCustomary, TimeZone.UTC)

    private suspend fun readGuest(): CallCarTools = tools().also {
        it.run(friendsCar, issues)
        it.run(connect, issues)
    }

    @Test
    fun connectingInAGuestCallReadsTheGuestCarIntoItsFactsAndNotTheGarage() = runTest {
        val tools = tools()
        tools.run(friendsCar, issues)
        val told = tools.run(connect, issues).told
        val facts = facts(tools)
        assertTrue("nothing from the read is saved" in told && "P0300" in told, told)
        assertTrue(told.endsWith("also say what the engine was doing when P0300 set."), told)
        assertTrue("- Guest car (a friend's car, not in the garage): 2019 Chrysler Pacifica 3.6 L, decoded from its VIN; scanned just now, in this call only." in facts, facts)
        assertTrue("- Trouble codes: P0300 (Random/multiple cylinder misfire detected)." in facts, facts)
        assertTrue("- Saved freeze frame: when the car stored P0300, it recorded Engine speed 780 rpm, Coolant temperature 104 °F." in facts, facts)
        assertTrue("The adapter reads this car now, and nothing from the read is saved." in facts, facts)
        assertFalse("GTI" in facts || "P0420" in facts || "Last scan" in facts, facts)
        assertEquals(emptyList(), garage.ran)
    }

    @Test
    fun everyGuestReadPutsTheCarsOdometerInTheFacts() = runTest {
        reads.next = GuestRead.Read(scan.copy(odometer = GuestOdometer.Kilometres(98_548.0)))
        val facts = facts(readGuest())
        assertTrue("- Odometer, read from the car just now: 61235 miles.\n" in facts, facts)
        assertFalse("dashboard" in facts, facts)
    }

    @Test
    fun aGuestCarWithNoReadSaysAsTheUserSaidAndOffersTheRead() = runTest {
        val tools = tools()
        tools.run(friendsCar, issues)
        val facts = facts(tools)
        assertTrue("- Guest car (a friend's car, not in the garage): Chrysler Pacifica, as the user said; no scans." in facts, facts)
        assertTrue("call connect_adapter to read it" in facts, facts)
        assertEquals(0, reads.reads)
    }

    @Test
    fun nothingFromAGuestReadIsSaved() = runTest {
        val tools = readGuest()
        val saves = listOf(ModelEvent.ToolCall("save_car_details", mapOf("year" to "2019")), ModelEvent.ToolCall("log_service", mapOf("service" to "oil change")))
        saves.forEach { assertEquals(CallCarTools.NOT_SAVED, tools.run(it, issues).told, it.name) }
        assertEquals(emptyList(), garage.ran)
    }

    @Test
    fun aVinThatMatchesTheUsersCarSaysSoAndOffersTheSwitch() = runTest {
        reads.next = GuestRead.OwnCar(CarId("car-gti"), "GTI", listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1")))
        val tools = tools()
        tools.run(friendsCar, issues)
        val told = tools.run(connect, issues).told
        assertTrue(told.startsWith("This is the user's own GTI; offer to switch with use_garage_car."), told)
        assertTrue("P0420" in told, told)
        assertIs<CarSnapshot.Guest>(tools.car())
    }

    @Test
    fun liveDataAndMonitorTestsComeThroughTheAdapterOnceTheGuestIsRead() = runTest {
        val tools = readGuest()
        assertEquals("Misfires on cylinder 3.", tools.run(ModelEvent.ToolCall("read_monitor_tests", emptyMap()), issues).told)
        assertEquals("Idle is rough.", tools.run(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "60")), issues).told)
        assertEquals(LiveState.Starting, tools.live().state)
    }

    @Test
    fun theGuestFreezeFrameComesFromItsOwnReadNeverTheGarageCars() = runTest {
        val told = readGuest().run(ModelEvent.ToolCall("read_freeze_frame", emptyMap()), issues).told
        assertTrue("P0300" in told && "780" in told, told)
        assertTrue(garage.ran.none { it.name == "read_freeze_frame" })
    }

    @Test
    fun beforeTheGuestIsReadTheAdapterToolsReadNothing() = runTest {
        val tools = tools()
        tools.run(friendsCar, issues)
        listOf("read_freeze_frame", "read_monitor_tests").forEach {
            assertEquals(CallCarTools.NOT_READ, tools.run(ModelEvent.ToolCall(it, emptyMap()), issues).told, it)
        }
        assertEquals(CallCarTools.NOT_READ, tools.run(ModelEvent.ToolCall("code_playbook", mapOf("code" to "P0171")), issues).told)
        assertEquals(CallCarTools.NOT_READ, tools.run(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "60")), issues).told)
        assertEquals(CallCarTools.NO_PORT_TABLE, tools.run(ModelEvent.ToolCall("find_obd_port", emptyMap()), issues).told)
        assertEquals(CallCarTools.NO_GUIDES_FOR_GUEST, tools.run(ModelEvent.ToolCall("repair_guide", emptyMap()), issues).told)
        assertEquals(CallCarTools.NO_HISTORY_FOR_GUEST, tools.run(ModelEvent.ToolCall("read_drive_history", emptyMap()), issues).told)
        assertEquals(LiveState.Guest, tools.live().state)
        assertEquals(emptyList(), garage.ran)
    }

    @Test
    fun aDetailAddedAfterTheReadKeepsTheRead() = runTest {
        val tools = readGuest()
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("model" to "Pacifica", "year" to "2019")), issues)
        assertTrue("scanned just now, in this call only." in facts(tools), facts(tools))
    }

    @Test
    fun aCallStartedOnAGuestCarThatHoldsAScanBeginsWithItsFactsAndRecordsIt() = runTest {
        val guest = GuestCar(CarDetails.None, GuestReason.Other).scanned(scan)
        val tools = CallCarTools(garage, reads, { TimeZone.UTC }, start = CallCar.Guest(guest))
        val facts = facts(tools)
        assertTrue("- Guest car (another car, not in the garage): 2019 Chrysler Pacifica 3.6 L, decoded from its VIN; scanned just now, in this call only." in facts, facts)
        assertEquals(Opening.UserLeads(car = null), OpeningQuestion.opening(tools.car(), UserName.NotAsked))
        assertEquals("2019 Chrysler Pacifica (guest car)", tools.recorded())
        assertEquals(0, reads.reads)
    }

    @Test
    fun everyChangeOfCarTellsTheAdapterSideWhichCarTheCallIsOn() = runTest {
        val tools = tools()
        tools.run(friendsCar, issues)
        assertEquals(listOf("guest"), reads.moves)
        tools.run(connect, issues)
        assertEquals(listOf("guest", "guest"), reads.moves)
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("year" to "2019")), issues)
        assertEquals(listOf("guest", "guest"), reads.moves)
        tools.run(ModelEvent.ToolCall("use_garage_car", emptyMap()), issues)
        assertEquals(listOf("guest", "guest", "own car"), reads.moves)
    }

    @Test
    fun aGuestReadStoppedForThePermissionAsksOttoToReadAgainOnceAllowed() = runTest {
        listOf(SetupStop.PermissionMissing, SetupStop.PermissionInAndroidSettings, SetupStop.PermissionInIphoneSettings).forEach { stop ->
            reads.next = GuestRead.Stopped(stop)
            val tools = tools()
            tools.run(friendsCar, issues)
            val told = tools.run(connect, issues).told
            assertTrue("reconnects by itself" !in told, told)
            assertTrue("once the user says it is allowed, call connect_adapter again" in told, told)
        }
    }

    @Test
    fun aReadThatStopsSaysWhyAndWhatToDo() = runTest {
        reads.next = GuestRead.Stopped(SetupStop.CarSilent)
        val tools = tools()
        tools.run(friendsCar, issues)
        assertEquals(SetupReport.of(SetupResult.Stopped(SetupStop.CarSilent)), tools.run(connect, issues).told)
        assertTrue("no scans." in facts(tools))
    }
}
