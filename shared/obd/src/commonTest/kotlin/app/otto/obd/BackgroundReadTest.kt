package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundReadTest {
    private val scanned = obdLinkCx + mapOf("0902" to "NO DATA", "03" to "4300", "07" to "4700", "0A" to "4A00", "0101" to "410100076500")
    private val monitors = (1..5).associate { "06${it.hexByte()}" to "46${it.hexByte()}010A0BB800000FA0" }
    private val frameValues = mapOf("020400" to "42040033", "020500" to "4205007B", "020C00" to "420C001AF8", "020D00" to "420D0032")
    private val slowCar = scanned + monitors + frameValues + mapOf(
        "0600" to "4600F8000000",
        "020200" to "4202000301",
        "020000" to "42000058180000",
    )
    private val slow = (monitors.keys + frameValues.keys).associateWith { 1.seconds }

    private suspend fun TestScope.scanWhile(read: suspend (ReadyAdapter) -> Reading<*>) {
        val adapter = FakeAdapter(backgroundScope, slowCar, delays = slow)
        adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            coroutineScope {
                val reading = async { read(ready) }
                delay(1500.milliseconds)
                val asked = testScheduler.currentTime
                assertIs<ScanOutcome.Scanned>(ready.scan())
                val waitedMs = testScheduler.currentTime - asked
                assertTrue(waitedMs <= 600, "the scan waited $waitedMs ms behind the background read")
                assertIs<Reading.Read<*>>(reading.await())
            }
        }
    }

    @Test
    fun aScanDoesNotQueueBehindTheMonitorTestsReadInTheBackground() = runTest {
        scanWhile { it.monitorTests() }
    }

    @Test
    fun aScanDoesNotQueueBehindTheFreezeFrameReadInTheBackground() = runTest {
        scanWhile { it.freezeFrame() }
    }

    @Test
    fun theBackgroundReadFinishesAfterTheScan() = runTest {
        val adapter = FakeAdapter(backgroundScope, slowCar, delays = slow)
        val tests = adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            coroutineScope {
                val reading = async { ready.monitorTests() }
                delay(1500.milliseconds)
                ready.scan()
                reading.await()
            }
        }
        val results = assertIs<MonitorTests.Results>(assertIs<Reading.Read<MonitorTests>>(tests).value)
        assertEquals((1..5).map(::MonitorId).toSet(), results.results.keys)
        assertTrue(results.results.values.all { it is Reading.Read })
    }

    @Test
    fun aCodeReadOutsideAScanGivesTheStoredAndThePendingCodes() = runTest {
        val adapter = FakeAdapter(backgroundScope, scanned + mapOf("03" to "43010133", "07" to "47010300"))
        val (stored, pending) = adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            ready.codes(CodeKind.Stored) to ready.codes(CodeKind.Pending)
        }
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0133")!!)), stored)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0300")!!)), pending)
    }

    @Test
    fun aCodeReadWaitsForARunningScanToFinish() = runTest {
        val adapter = FakeAdapter(backgroundScope, slowCar, delays = mapOf("0101" to 1.seconds))
        adapter.openAdapter { start ->
            val ready = assertIs<AdapterStart.Open>(start).adapter
            coroutineScope {
                val scanning = async { ready.scan() }
                delay(500.milliseconds)
                assertIs<Reading.Read<*>>(ready.codes(CodeKind.Stored))
                assertTrue(scanning.isCompleted, "the code read ran in the middle of a scan")
            }
        }
    }
}
