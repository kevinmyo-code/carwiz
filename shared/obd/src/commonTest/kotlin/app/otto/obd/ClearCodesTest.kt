package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ClearCodesTest {
    private val parked = obdLinkCx + ("010D" to "410D00")

    private suspend fun TestScope.cleared(replies: Map<String, String>, before: suspend ReadyAdapter.() -> Unit = {}): Pair<ClearReply, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val cleared = adapter.openAdapter { start ->
            val ready = (start as AdapterStart.Open).adapter
            ready.before()
            ready.clearCodes()
        }
        return cleared to adapter.sent
    }

    @Test
    fun theCarAckingServiceFourIsACleared() = runTest {
        val (cleared, sent) = cleared(parked + ("04" to "44"))
        assertEquals(ClearReply.Accepted, cleared)
        assertEquals("04", sent.last())
    }

    @Test
    fun aCarThatRefusesTheClearIsNotCleared() = runTest {
        assertEquals(ClearReply.Refused, cleared(parked + ("04" to "7F0422")).first)
    }

    @Test
    fun oneComputerRefusingTheClearIsARefusalEvenWhenAnotherAcksIt() = runTest {
        assertEquals(ClearReply.Refused, cleared(parked + ("04" to "7F0422\r44")).first)
        assertEquals(ClearReply.Refused, cleared(parked + ("04" to "44\r7F0422")).first)
    }

    @Test
    fun aComputerThatOnlyAsksForMoreTimeHasNotRefused() = runTest {
        assertEquals(ClearReply.Accepted, cleared(parked + ("04" to "7F0478\r44")).first)
        assertEquals(ClearReply.NotAnswered(Reading.NotRead.NoData), cleared(parked + ("04" to "7F0478")).first)
    }

    @Test
    fun aClearWithNoAnswerIsNotCleared() = runTest {
        assertEquals(ClearReply.NotAnswered(Reading.NotRead.NoData), cleared(parked + ("04" to "NO DATA")).first)
    }

    @Test
    fun aFailedClearNeverRenegotiatesTheProtocolMidClear() = runTest {
        val replies = parked + ("04" to "CAN ERROR")
        val (cleared, sent) = cleared(replies) { repeat(2) { live(LivePid.EngineSpeed) } }
        assertEquals(ClearReply.NotAnswered(Reading.NotRead.AdapterError("CAN ERROR")), cleared)
        assertFalse("ATPC" in sent, sent.toString())
    }

    @Test
    fun aMovingCarIsNotSentTheClear() = runTest {
        val (cleared, sent) = cleared(parked + mapOf("010D" to "410D28", "04" to "44"))
        assertEquals(ClearReply.Moving, cleared)
        assertFalse("04" in sent, sent.toString())
    }

    @Test
    fun aCarThatDoesNotGiveItsSpeedIsNotSentTheClear() = runTest {
        val (cleared, sent) = cleared(parked + mapOf("010D" to "NO DATA", "04" to "44"))
        assertEquals(ClearReply.SpeedUnknown(Reading.NotRead.NoData), cleared)
        assertFalse("04" in sent, sent.toString())
    }

    @Test
    fun aClearThatWaitedForAScanReadsTheSpeedAfterIt() = runTest {
        val adapter = FakeAdapter(backgroundScope, parked + ("04" to "44"), delays = mapOf("0101" to 3.seconds))
        val cleared = adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            coroutineScope {
                val scanning = async { ready.scan() }
                delay(500.milliseconds)
                val clearing = async { ready.clearCodes() }
                delay(1.seconds)
                adapter.replies += "010D" to "410D28"
                scanning.await()
                clearing.await()
            }
        }
        assertEquals(ClearReply.Moving, cleared)
        assertFalse("04" in adapter.sent, adapter.sent.toString())
    }

    @Test
    fun aLinkThatClosesBeforeTheClearIsSentThrowsAndOneThatClosesAfterItIsNoAnswer() = runTest {
        suspend fun clearedOn(dropsOn: String) = FakeAdapter(backgroundScope, parked + ("04" to "44"), dropsOn = dropsOn)
            .openAdapter { start -> assertIs<AdapterStart.Open>(start).adapter.clearCodes() }
        assertFailsWith<LinkClosedException> { clearedOn("010D") }
        assertIs<ClearReply.NotAnswered>(clearedOn("04"))
    }
}
