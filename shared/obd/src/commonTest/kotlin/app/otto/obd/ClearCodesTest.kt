package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ClearCodesTest {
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
        val (cleared, sent) = cleared(obdLinkCx + ("04" to "44"))
        assertEquals(ClearReply.Accepted, cleared)
        assertEquals("04", sent.last())
    }

    @Test
    fun aCarThatRefusesTheClearIsNotCleared() = runTest {
        assertEquals(ClearReply.Refused, cleared(obdLinkCx + ("04" to "7F0422")).first)
    }

    @Test
    fun oneComputerRefusingTheClearIsARefusalEvenWhenAnotherAcksIt() = runTest {
        assertEquals(ClearReply.Refused, cleared(obdLinkCx + ("04" to "7F0422\r44")).first)
        assertEquals(ClearReply.Refused, cleared(obdLinkCx + ("04" to "44\r7F0422")).first)
    }

    @Test
    fun aComputerThatOnlyAsksForMoreTimeHasNotRefused() = runTest {
        assertEquals(ClearReply.Accepted, cleared(obdLinkCx + ("04" to "7F0478\r44")).first)
        assertEquals(ClearReply.NotAnswered(Reading.NotRead.NoData), cleared(obdLinkCx + ("04" to "7F0478")).first)
    }

    @Test
    fun aClearWithNoAnswerIsNotCleared() = runTest {
        assertEquals(ClearReply.NotAnswered(Reading.NotRead.NoData), cleared(obdLinkCx + ("04" to "NO DATA")).first)
    }

    @Test
    fun aFailedClearNeverRenegotiatesTheProtocolMidClear() = runTest {
        val replies = obdLinkCx + ("04" to "CAN ERROR")
        val (cleared, sent) = cleared(replies) { repeat(2) { live(LivePid.EngineSpeed) } }
        assertEquals(ClearReply.NotAnswered(Reading.NotRead.AdapterError("CAN ERROR")), cleared)
        assertFalse("ATPC" in sent, sent.toString())
    }
}
