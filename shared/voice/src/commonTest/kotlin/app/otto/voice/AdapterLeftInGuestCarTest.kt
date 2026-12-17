package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class AdapterLeftInGuestCarTest {
    private val garage = FakeCarTools(
        results = mapOf("read_monitor_tests" to "GTI monitors.", "summarize_live_data" to "GTI idle.", "connect_adapter" to "Connected to the GTI."),
        snapshot = gtiWithACatalystCode,
        adapter = AdapterSeen.ConnectedNow("OBDLink CX"),
        window = LiveWindow(secondsIn(0), LiveState.Starting, emptyList()),
    )
    private val issues = KnownIssues(FakeVehicleKnowledge())
    private val reads = FakeGuestReads(GuestRead.Stopped(SetupStop.CarSilent))
    private val tools = CallCarTools(garage, reads, { TimeZone.UTC })
    private val adapterTools = listOf(
        ModelEvent.ToolCall("read_monitor_tests", emptyMap()),
        ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "60")),
        ModelEvent.ToolCall("code_playbook", mapOf("code" to "P0420")),
    )

    private suspend fun backFromTheFriendsCar(after: AdapterAfterGuest): String {
        reads.after = after
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "reason" to "friend")), issues)
        return tools.run(ModelEvent.ToolCall("use_garage_car", emptyMap()), issues).told
    }

    @Test
    fun switchingBackWhileTheAdapterSitsInTheGuestCarSaysSoAndReadsNothingFromIt() = runTest {
        val told = backFromTheFriendsCar(AdapterAfterGuest.InTheGuestCar)
        assertTrue("still plugged into the guest car" in told, told)
        adapterTools.forEach { assertEquals(CallCarTools.ADAPTER_IN_GUEST_CAR, tools.run(it, issues).told, it.name) }
        assertEquals(LiveState.InAnotherCar, tools.live().state)
        assertEquals(emptyList(), garage.ran)
    }

    @Test
    fun connectingOnTheUsersCarEndsTheRefusal() = runTest {
        backFromTheFriendsCar(AdapterAfterGuest.InTheGuestCar)
        assertEquals("Connected to the GTI.", tools.run(ModelEvent.ToolCall("connect_adapter", emptyMap()), issues).told)
        assertEquals("GTI monitors.", tools.run(adapterTools.first(), issues).told)
        assertEquals(LiveState.Starting, tools.live().state)
    }

    @Test
    fun switchingBackWithTheAdapterFreeReadsTheUsersCarAsBefore() = runTest {
        val told = backFromTheFriendsCar(AdapterAfterGuest.Free)
        assertTrue("still plugged" !in told, told)
        assertEquals("GTI monitors.", tools.run(adapterTools.first(), issues).told)
        assertEquals(LiveState.Starting, tools.live().state)
    }
}
