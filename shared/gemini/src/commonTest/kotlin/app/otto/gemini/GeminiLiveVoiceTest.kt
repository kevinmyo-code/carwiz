package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.DailyLimitReached
import app.otto.voice.LiveEvent
import app.otto.voice.LiveSetup
import app.otto.voice.OttoTool
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiLiveVoiceTest {
    private val sockets = FakeLiveSockets()
    private val log = mutableListOf<String>()
    private val voice = GeminiLiveVoice(sockets, VoiceLog { log += it })
    private val call = LiveSetup("Otto's rules.", "Car facts.", listOf(OttoTool.SummarizeLiveData), Units.UsCustomary)

    private fun FakeLiveSocket.kinds(): List<String> = sent.map { it.keys.single() }

    private fun FakeLiveSocket.resumedFrom(): String? = sent.first().getValue("setup").jsonObject.getValue("sessionResumption").jsonObject["handle"]?.jsonPrimitive?.content

    @Test
    fun whatIsSentBeforeTheSetupCompletesWaitsForIt() {
        val connection = voice.open(call)
        connection.userStarted()
        val socket = sockets.opened.single()
        assertEquals(listOf("setup"), socket.kinds())
        socket.hearRaw("""{"setupComplete":{}}""")
        connection.userFinished()
        assertEquals(listOf("setup", "realtimeInput", "realtimeInput"), socket.kinds())
    }

    @Test
    fun aGoAwayResumesOnANewSocketFromTheLatestHandle() {
        val connection = voice.open(call)
        val first = sockets.opened.single()
        first.hearRaw("""{"setupComplete":{}}""")
        first.hearRaw("""{"sessionResumptionUpdate":{"newHandle":"h-1","resumable":true}}""")
        first.hearRaw("""{"sessionResumptionUpdate":{"newHandle":"h-2","resumable":true}}""")
        first.hearRaw("""{"goAway":{"timeLeft":"50s"}}""")
        connection.userStarted()
        val second = sockets.opened[1]
        assertTrue(first.closed)
        assertEquals("h-2", second.resumedFrom())
        assertEquals(listOf("setup"), second.kinds())
        second.hearRaw("""{"setupComplete":{}}""")
        assertEquals(listOf("setup", "realtimeInput"), second.kinds())
    }

    @Test
    fun aDroppedSocketWithAHandleResumesAndTheEventsCarryOn() = runTest {
        val connection = voice.open(call)
        val first = sockets.opened.single()
        first.hearRaw("""{"setupComplete":{}}""")
        first.hearRaw("""{"sessionResumptionUpdate":{"newHandle":"h-1","resumable":true}}""")
        first.drop(1008)
        val second = sockets.opened[1]
        assertEquals("h-1", second.resumedFrom())
        second.hearRaw("""{"serverContent":{"turnComplete":true}}""")
        assertEquals(LiveEvent.TurnDone, connection.events.first())
    }

    @Test
    fun aDroppedSocketWithNoHandleFailsTheEvents() = runTest {
        val connection = voice.open(call)
        sockets.opened.single().drop(1011)
        assertFailsWith<GeminiFailed> { connection.events.toList() }
        assertEquals(1, sockets.opened.size)
    }

    @Test
    fun aRefusedTokenFailsTheEventsWithItsCause() = runTest {
        val connection = voice.open(call)
        sockets.opened.single().refuse(DailyLimitReached())
        assertFailsWith<DailyLimitReached> { connection.events.toList() }
    }

    @Test
    fun closingClosesTheSocketAndEndsTheEvents() = runTest {
        val connection = voice.open(call)
        connection.close()
        assertTrue(sockets.opened.single().closed)
        assertEquals(emptyList(), connection.events.toList())
    }
}
