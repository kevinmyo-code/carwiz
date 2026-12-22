package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OlderCarWithNoVinTest {
    private val engineAndGearbox = obdLinkCx + mapOf(
        "ATDPN" to "A3",
        "ATPC" to "OK",
        "0100" to "4100BE3EB814\r410080008000",
        "0101" to "410102076100\r410100040000",
        "0105" to "410562",
        "0902" to "NO DATA",
        "03" to "43128112820000\r43000000000000",
        "07" to "47000000000000",
        "0A" to "NO DATA",
    )
    private val gearboxAlone = mapOf("0100" to "410080008000", "0101" to "410100040000")

    private fun TestScope.jeep(car: Map<String, String> = engineAndGearbox) =
        FakeAdapter(backgroundScope, car, delays = mapOf("0902" to 700.milliseconds), rightAfter = mapOf("0902" to gearboxAlone))

    private suspend fun <T> FakeAdapter.onReady(use: suspend CoroutineScope.(ReadyAdapter) -> T): T =
        openAdapter { start -> coroutineScope { use(assertIs<AdapterStart.Open>(start).adapter) } }

    private suspend fun CoroutineScope.liveSupportAskedDuringTheVinRead(ready: ReadyAdapter): Reading<LiveSupport> {
        ready.supportedLive()
        launch { ready.vin() }
        delay(100.milliseconds)
        return ready.supportedLive()
    }

    @Test
    fun aReadThatWaitsBehindTheUnansweredVinHearsTheEngine() = runTest {
        val support = jeep().onReady { liveSupportAskedDuringTheVinRead(it) }
        assertContains(assertIs<Reading.Read<LiveSupport>>(support).value.pids, LivePid.CoolantTemperature)
    }

    @Test
    fun aScanReadsTheEnginesCodesAndDoesNotSearchForTheCarAgain() = runTest {
        val adapter = jeep()
        val scan = assertIs<ScanOutcome.Scanned>(adapter.oneScan()).scan
        assertEquals(Reading.NotRead.NoData, scan.vin)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P1281")!!, DtcCode.parse("P1282")!!)), scan.stored)
        assertEquals(1, adapter.sent.count { it == "03" })
        assertFalse("ATPC" in adapter.sent)
    }

    @Test
    fun aNewerCarIsNotSentASpareRequest() = runTest {
        val adapter = FakeAdapter(backgroundScope, engineAndGearbox + ("ATDPN" to "A6"))
        adapter.onReady { ready ->
            ready.supportedLive()
            val before = adapter.sent.size
            assertEquals(Reading.NotRead.NoData, ready.vin())
            assertEquals(listOf("0902"), adapter.sent.drop(before))
        }
    }
}
