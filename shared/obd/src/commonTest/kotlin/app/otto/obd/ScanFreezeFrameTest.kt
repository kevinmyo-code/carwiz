package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ScanFreezeFrameTest {
    private val carWithACode = obdLinkCx + mapOf(
        "0902" to "NO DATA",
        "03" to "43010420",
        "07" to "4700",
        "0A" to "4A00",
        "0101" to "4101810775 04",
        "020200" to "4202000420",
        "020000" to "42000018000000",
        "020400" to "42040033",
        "020500" to "4205007B",
    )

    private suspend fun TestScope.scan(replies: Map<String, String>): Pair<CarScan, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val scan = (adapter.oneScan() as ScanOutcome.Scanned).scan
        return scan to adapter.sent
    }

    @Test
    fun aScanThatFindsAStoredCodeKeepsTheFrameTheCarStoredWithIt() = runTest {
        val expected = FreezeFrame.Stored(
            code = DtcCode.parse("P0420")!!,
            values = mapOf(LivePid.EngineLoad to Reading.Read(20.0), LivePid.CoolantTemperature to Reading.Read(83.0)),
            oxygenSensors = OxygenSensorLayout.Unknown,
        )
        assertEquals(Reading.Read(expected), scan(carWithACode).first.freezeFrame)
    }

    @Test
    fun aScanWithNoStoredCodeNeverAsksForAFrame() = runTest {
        val (read, sent) = scan(carWithACode + ("03" to "4300"))
        assertNull(read.freezeFrame)
        assertTrue(sent.none { it.startsWith("02") })
    }

    @Test
    fun aScanWhoseStoredCodesFailedToReadNeverAsksForAFrame() = runTest {
        val (read, sent) = scan(carWithACode + ("03" to "NO DATA"))
        assertNull(read.freezeFrame)
        assertTrue(sent.none { it.startsWith("02") })
    }

    @Test
    fun aFrameThatFailsToReadIsAFailedReadAndTheScanKeepsEverythingElse() = runTest {
        val (read, _) = scan(carWithACode + ("020200" to "NO DATA"))
        assertEquals(Reading.NotRead.NoData, read.freezeFrame)
        assertEquals(Reading.Read(listOf(DtcCode.parse("P0420")!!)), read.stored)
        assertTrue(read.readiness is Reading.Read)
    }
}
