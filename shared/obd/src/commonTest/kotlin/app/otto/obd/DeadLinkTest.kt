package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
class DeadLinkTest {
    private val car = obdLinkCx + mapOf("0120" to "41208002B011", "0140" to "414040000000", "010C" to "410C1AF8")

    private suspend fun <T> TestScope.onReady(adapter: FakeAdapter, use: suspend CoroutineScope.(ReadyAdapter) -> T): T =
        adapter.openAdapter(time = testTimeSource) { start -> coroutineScope { use(assertIs<AdapterStart.Open>(start).adapter) } }

    private suspend fun ReadyAdapter.closesWithin(wait: Duration): Boolean = withTimeoutOrNull(wait) { awaitClosed() } != null

    private suspend fun ReadyAdapter.readsUntilClosed(): Unit = try {
        while (true) {
            live(LivePid.EngineSpeed)
            delay(100.milliseconds)
        }
    } catch (_: LinkClosedException) {
        Unit
    }

    @Test
    fun aRefusedWriteEndsTheLink() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        onReady(adapter) { ready ->
            assertIs<Reading.Read<Double>>(ready.live(LivePid.EngineSpeed))
            adapter.refusesWrites = true
            assertFailsWith<LinkClosedException> { ready.live(LivePid.EngineSpeed) }
            assertTrue(ready.closesWithin(1.seconds), "a refused write left the link open")
            assertEquals(LinkEnd.BluetoothBroke, ready.awaitClosed())
        }
    }

    @Test
    fun aLinkThatEndedOnARefusedWriteSendsNothingMore() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        onReady(adapter) { ready ->
            adapter.refusesWrites = true
            assertFailsWith<LinkClosedException> { ready.live(LivePid.EngineSpeed) }
            adapter.refusesWrites = false
            val before = adapter.sent.size
            assertFailsWith<LinkClosedException> { ready.live(LivePid.EngineSpeed) }
            assertEquals(before, adapter.sent.size)
        }
    }

    @Test
    fun anAdapterThatAnswersNothingForHalfAMinuteEndsTheLink() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        onReady(adapter) { ready ->
            assertIs<Reading.Read<Double>>(ready.live(LivePid.EngineSpeed))
            adapter.silent = true
            val reading = async { ready.readsUntilClosed() }
            assertTrue(!ready.closesWithin(20.seconds), "the link was given up too early")
            assertTrue(ready.closesWithin(20.seconds), "the link was still open after 40 s with no answer")
            reading.await()
            assertEquals(LinkEnd.AdapterStoppedAnswering, ready.awaitClosed())
        }
    }

    @Test
    fun anAdapterThatAnswersLateKeepsItsLink() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        onReady(adapter) { ready ->
            assertIs<Reading.Read<Double>>(ready.live(LivePid.EngineSpeed))
            adapter.delays = mapOf("010C" to 5.5.seconds)
            val reading = async { ready.readsUntilClosed() }
            assertTrue(!ready.closesWithin(10.minutes), "an adapter that answers late lost its link")
            reading.cancel()
        }
    }

    @Test
    fun anAdapterThatPromptsOnlyWhenStoppedKeepsItsLink() = runTest {
        val adapter = FakeAdapter(backgroundScope, car)
        onReady(adapter) { ready ->
            assertIs<Reading.Read<Double>>(ready.live(LivePid.EngineSpeed))
            adapter.delays = mapOf("010C" to Duration.INFINITE)
            val reading = async { ready.readsUntilClosed() }
            assertTrue(!ready.closesWithin(10.minutes), "an adapter that still answers lost its link")
            reading.cancel()
        }
    }

    @Test
    fun aSearchThatNothingInterruptsIsNotADeadLink() = runTest {
        val adapter = FakeAdapter(backgroundScope, car, delays = mapOf("0100" to 25.seconds), stopsWhenInterrupted = false)
        onReady(adapter) { ready ->
            val reading = async { ready.readsUntilClosed() }
            assertTrue(!ready.closesWithin(35.seconds), "a slow car search ended the link")
            reading.cancel()
        }
    }
}
