package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AdapterResetTest {
    private val running = mapOf("0120" to "41208002B011", "0140" to "414040000000", "010C" to "410C1AF8")
    private val searchBlocked = listOf("0100", "010C").associateWith { "SEARCHING...\rUNABLE TO CONNECT" }

    private suspend fun <T> TestScope.onReady(adapter: FakeAdapter, use: suspend CoroutineScope.(ReadyAdapter) -> T): T =
        adapter.openAdapter { start -> coroutineScope { use(assertIs<AdapterStart.Open>(start).adapter) } }

    private suspend fun ReadyAdapter.afterTheStarterBlocksTheSearch(adapter: FakeAdapter): List<Reading<Double>> {
        assertIs<Reading.Read<Double>>(live(LivePid.EngineSpeed))
        adapter.replies += searchBlocked
        return List(3) { live(LivePid.EngineSpeed) }
    }

    @Test
    fun anAdapterThatSearchesOnlyAfterAResetReadsTheCarAgain() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + running, afterReset = obdLinkCx + running)
        val reads = onReady(adapter) { ready -> ready.afterTheStarterBlocksTheSearch(adapter) }
        val notRead = Reading.NotRead.AdapterError("UNABLE TO CONNECT")
        assertEquals(listOf(notRead, notRead, Reading.Read(1726.0)), reads)
    }

    @Test
    fun aResetSendsTheSettingsAgainBeforeTheSearchAndSkipsTheRejectedOnes() = runTest {
        val adapter = FakeAdapter(backgroundScope, cheapClone + running, afterReset = cheapClone + running)
        onReady(adapter) { ready -> ready.afterTheStarterBlocksTheSearch(adapter) }
        val again = adapter.sent.drop(1).dropWhile { it != "ATZ" }
        assertEquals(listOf("ATZ", "ATE0", "ATS0", "ATH0", "ATSP0", "0100", "010C"), again)
    }

    @Test
    fun noOtherReadComesBetweenTheResetAndTheSettings() = runTest {
        val quick = AdapterSetting.entries.associate { it.command to 50.milliseconds } + ("ATZ" to 1.seconds)
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + running, afterReset = obdLinkCx + running)
        onReady(adapter) { ready ->
            adapter.delays = quick
            val reading = async { ready.afterTheStarterBlocksTheSearch(adapter) }
            delay(500.milliseconds)
            val nudging = launch { ready.nudge() }
            reading.await()
            nudging.join()
        }
        val again = adapter.sent.drop(1).dropWhile { it != "ATZ" }
        assertEquals(listOf("ATZ") + AdapterSetting.entries.map { it.command }, again.take(AdapterSetting.entries.size + 1))
    }

    @Test
    fun aLinkLetGoDuringTheResetEndsAtOnce() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + running, afterReset = obdLinkCx + running)
        val link = launch {
            onReady(adapter) { ready ->
                adapter.delays = mapOf("ATZ" to 1.seconds)
                ready.afterTheStarterBlocksTheSearch(adapter)
            }
        }
        delay(500.milliseconds)
        link.cancelAndJoin()
        assertEquals(500, testScheduler.currentTime)
        assertEquals("ATZ", adapter.sent.last())
    }

    @Test
    fun aReadCancelledDuringTheResetLeavesTheAdapterWithItsSettings() = runTest {
        val adapter = FakeAdapter(backgroundScope, obdLinkCx + running, afterReset = obdLinkCx + running)
        onReady(adapter) { ready ->
            adapter.delays = mapOf("ATZ" to 1.seconds)
            val reading = launch { ready.afterTheStarterBlocksTheSearch(adapter) }
            delay(500.milliseconds)
            reading.cancelAndJoin()
        }
        val again = adapter.sent.drop(1).dropWhile { it != "ATZ" }
        assertEquals(listOf("ATZ") + AdapterSetting.entries.map { it.command }, again)
    }
}
